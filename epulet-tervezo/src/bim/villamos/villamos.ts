import {
  falKotes,
  pontAFalon,
  szabadOffsetMm,
  szerelesiMagassagMm,
  szoritMagassagMm,
} from "./falSzerelveny";
import { nodeMap, pointInPolygon, segmentLength } from "../../model/geometry";
import { addElectrical, addRoute, freshId } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import type { EszkozSor } from "../../model/eszkoz";
import type { BuildingModel, ElectricalDevice, Point, Room } from "../../model/types";
import { villamosEszkoz, villamosFajta, villamosValasztas } from "../../ui/katalogusFa";

export {
  DUGALJ_MAGASSAG_MM,
  FALI_LAMPA_MAGASSAG_MM,
  KAPCSZO_MAGASSAG_MM,
  alapMagassagMm,
  magassagANevbol,
  mozgatSzerelvenyek,
  szerelesiMagassagMm,
  szerelvenyHosszMm,
} from "./falSzerelveny";

/** Snap radius from the cursor to a wall face, in plan millimetres. */
export const WALL_FACE_SNAP_MM = 200;

export const ELECTRICAL_KINDS = ["DUGALJ", "KAPCSZO", "LAMPA", "SZEKRENY", "KOTODOBOZ"] as const;

export type ElectricalKind = (typeof ELECTRICAL_KINDS)[number];

export interface DevicePlacement {
  kind: ElectricalKind;
  x: number;
  y: number;
  eszkozId: number | null;
  id?: string;
  /**
   * When omitted, the room that contains the stored plan point is used.
   * Pass null to leave the device unassigned.
   */
  roomId?: string | null;
}

/** Closest point on a wall face (centreline offset by half the thickness). */
export interface WallFaceHit {
  x: number;
  y: number;
  wallId: string;
  distanceMm: number;
}

interface FaceCandidate {
  x: number;
  y: number;
  wallId: string;
  distanceMm: number;
  /** +1 is the left side of the centreline direction, -1 the right. */
  side: 1 | -1;
  inside: boolean;
}

/**
 * Nearest point on a wall's long face. The face is the centreline shifted by
 * half the wall thickness; end caps are not faces. Returns null when every
 * face is farther than `maxDistanceMm` (default 200).
 *
 * Equal distances prefer a face that lies inside a detected room, then the
 * smaller wall id, then the left side of the centreline.
 */
export function snapToWallFace(
  model: BuildingModel,
  x: number,
  y: number,
  maxDistanceMm: number = WALL_FACE_SNAP_MM,
): WallFaceHit | null {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  const limit = Number.isFinite(maxDistanceMm) ? maxDistanceMm : WALL_FACE_SNAP_MM;
  if (!(limit >= 0)) return null;

  const nodes = nodeMap(model);
  const rooms = detectRooms(model);
  let best: FaceCandidate | null = null;

  for (const wall of model.walls) {
    if (!Number.isFinite(wall.thicknessMm) || wall.thicknessMm < 0) continue;
    const half = wall.thicknessMm / 2;
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const a = nodes.get(wall.nodeIds[i - 1]);
      const b = nodes.get(wall.nodeIds[i]);
      if (!a || !b) continue;
      const length = segmentLength(a.x, a.y, b.x, b.y);
      if (length <= 1e-6) continue;
      const nx = -(b.y - a.y) / length;
      const ny = (b.x - a.x) / length;
      for (const side of [1, -1] as const) {
        const offset = side * half;
        const hit = closestOnSegment(
          x,
          y,
          a.x + nx * offset,
          a.y + ny * offset,
          b.x + nx * offset,
          b.y + ny * offset,
        );
        if (hit.distanceMm > limit + 1e-6) continue;
        const candidate: FaceCandidate = {
          x: hit.x,
          y: hit.y,
          wallId: wall.id,
          distanceMm: hit.distanceMm,
          side,
          inside: pointInAnyRoom(rooms, hit.x, hit.y),
        };
        if (!best || preferFace(candidate, best)) best = candidate;
      }
    }
  }

  if (!best) return null;
  return { x: best.x, y: best.y, wallId: best.wallId, distanceMm: best.distanceMm };
}

/** Plan coordinate stored on the device: the wall face when one is within 200 mm. */
export function planPoint(model: BuildingModel, x: number, y: number): Point {
  const hit = snapToWallFace(model, x, y);
  if (!hit) return { x, y };
  return { x: hit.x, y: hit.y };
}

/**
 * Adds one electrical device. The stored x,y is the snapped plan point.
 * Kind is one of DUGALJ, KAPCSZO, LAMPA, SZEKRENY. eszkozId is kept as given.
 */
export function placeDevice(model: BuildingModel, placement: DevicePlacement): BuildingModel {
  if (!isElectricalKind(placement.kind)) return model;
  if (!Number.isFinite(placement.x) || !Number.isFinite(placement.y)) return model;
  const stored = planPoint(model, placement.x, placement.y);
  const roomId = placement.roomId !== undefined
    ? placement.roomId
    : roomContaining(model, stored.x, stored.y);
  return addElectrical(model, {
    id: placement.id,
    roomId,
    eszkozId: normalizeEszkozId(placement.eszkozId),
    kind: placement.kind,
    x: stored.x,
    y: stored.y,
  });
}

/**
 * Moves one device. Only x and y change; id, kind, eszkozId and roomId stay.
 * The new coordinates still snap to a wall face within 200 mm.
 */
export const NINCS_VILLAMOS_JEL = "A régi tervben nincs villamos jel.";

/** A jel átjön, de a Villamos ágban nincs hozzá eszköz. */
export const NINCS_VILLAMOS_ESZKOZ_JEL = "Nincs villamos eszköz ehhez a jelhez.";

const DOBOZ_MAGASSAG_MM = 300;

export interface SzerelvenyLerakas {
  kind: ElectricalKind;
  x: number;
  y: number;
  eszkozId: number | null;
  name?: string | null;
  belmagassagMm?: number;
  /** When set, this height wins over the name and the kind default. */
  mountMm?: number;
  id?: string;
  forrasId?: string;
}

/**
 * Places one catalog fixture. A click within 200 mm of a wall sits on the
 * inner face. A lamp clicked inside the room, away from the wall, is a
 * ceiling lamp at the clear height. The mounting height is stored on the
 * same electrical point.
 */
export function lerakSzerelveny(model: BuildingModel, placement: SzerelvenyLerakas): BuildingModel {
  if (!isElectricalKind(placement.kind)) return model;
  if (!Number.isFinite(placement.x) || !Number.isFinite(placement.y)) return model;
  const hit = snapToWallFace(model, placement.x, placement.y);
  const inside = roomContaining(model, placement.x, placement.y);
  const ceiling = placement.kind === "LAMPA" && !hit && inside != null;
  let x = placement.x;
  let y = placement.y;
  let wallId: string | undefined;
  let offsetMm: number | undefined;
  let faceSide: 1 | -1 | undefined;
  if (hit && !ceiling) {
    const tied = falKotes(model, hit.wallId, hit.x, hit.y);
    if (!tied) return model;
    const offset = szabadOffsetMm(model, hit.wallId, tied.offsetMm, placement.kind);
    if (offset == null) return model;
    const point = pontAFalon(model, hit.wallId, offset, tied.faceSide);
    if (!point) return model;
    x = point.x;
    y = point.y;
    wallId = hit.wallId;
    offsetMm = offset;
    faceSide = tied.faceSide;
  }
  const mount = placement.mountMm != null && Number.isFinite(placement.mountMm)
    ? szoritMagassagMm(placement.mountMm, placement.belmagassagMm ?? 2700) ?? szerelesiMagassagMm(
      placement.kind,
      placement.name,
      placement.belmagassagMm ?? 2700,
      ceiling,
    )
    : szerelesiMagassagMm(placement.kind, placement.name, placement.belmagassagMm ?? 2700, ceiling);
  const roomId = roomContaining(model, x, y) ?? inside;
  return addElectrical(model, {
    id: placement.id,
    roomId,
    eszkozId: normalizeEszkozId(placement.eszkozId),
    kind: placement.kind,
    x,
    y,
    wallId,
    offsetMm,
    mountMm: mount,
    faceSide,
    ceiling: ceiling ? true : undefined,
    forrasId: placement.forrasId,
  });
}

/** Writes the mounting height. 0 is the floor, the clear height is the top. */
export function allitSzereles(
  model: BuildingModel,
  deviceId: string,
  mountMm: number,
  belmagassagMm: number,
): BuildingModel {
  const height = szoritMagassagMm(mountMm, belmagassagMm);
  if (height == null) return model;
  const index = model.electrical.findIndex((device) => device.id === deviceId);
  if (index < 0) return model;
  if (model.electrical[index].mountMm === height) return model;
  const electrical = model.electrical.map((device, i) => (
    i === index ? { ...device, mountMm: height } : { ...device }
  ));
  return copyWithElectrical(model, electrical);
}

export interface RegiVillamosJel {
  id: string;
  kind: ElectricalKind;
  /** Stored drawing pixels. Millimetres are pixel × mmPerPixel. */
  x: number;
  y: number;
  name?: string;
  eszkozId?: number | null;
  mountMm?: number;
}

export interface VillamosAtvetel {
  model: BuildingModel;
  irt: boolean;
  uzenet: string;
}

/**
 * Copies old Nyomvonal symbols into the electrical list, in millimetres.
 * Without acceptance the model is the same object. An empty list does not write.
 * A symbol already stored under the same source id is not added again.
 */
export function villamosAtvetel(
  model: BuildingModel,
  jelek: readonly RegiVillamosJel[],
  mmPerPixel: number,
  elfogad: boolean,
  belmagassagMm = 2700,
  katalogus: readonly EszkozSor[] = [],
): VillamosAtvetel {
  if (!elfogad) {
    return { model, irt: false, uzenet: "A villamos átvétele nem történt meg." };
  }
  const hasznos = jelek.filter((jel) => (
    isElectricalKind(jel.kind)
    && typeof jel.id === "string"
    && jel.id.trim() !== ""
    && Number.isFinite(jel.x)
    && Number.isFinite(jel.y)
  ));
  if (hasznos.length === 0 || !(mmPerPixel > 0)) {
    return { model, irt: false, uzenet: NINCS_VILLAMOS_JEL };
  }
  let next = model;
  let db = 0;
  let hiany = false;
  const nevek: string[] = [];
  for (const jel of hasznos) {
    const forrasId = jel.id.trim();
    if (next.electrical.some((device) => device.forrasId === forrasId)) continue;
    const x = jel.x * mmPerPixel;
    const y = jel.y * mmPerPixel;
    const hit = snapToWallFace(next, x, y);
    const cel = hit ?? { x, y };
    const marBenne = next.electrical.some((device) => (
      device.kind === jel.kind && Math.hypot(device.x - cel.x, device.y - cel.y) <= 30
    ));
    if (marBenne) continue;
    const eszkoz = eszkozAJelhez(katalogus, jel);
    const placed = lerakSzerelveny(next, {
      kind: jel.kind,
      x,
      y,
      eszkozId: eszkoz.id,
      name: jel.name,
      belmagassagMm,
      mountMm: atveteliMagassag(jel),
      forrasId,
    });
    if (placed === next) continue;
    next = placed;
    db += 1;
    if (eszkoz.id == null) hiany = true;
    else if (eszkoz.elsoNev && !nevek.includes(eszkoz.elsoNev)) nevek.push(eszkoz.elsoNev);
  }
  if (db === 0) {
    return { model, irt: false, uzenet: "A jelek már a tervben vannak." };
  }
  if (hiany) {
    return { model: next, irt: true, uzenet: NINCS_VILLAMOS_ESZKOZ_JEL };
  }
  const megnevezes = nevek.length > 0 ? ` ${nevek.join(", ")}.` : "";
  return { model: next, irt: true, uzenet: `${db} villamos jel milliméterben a tervre került.${megnevezes}` };
}

export function olvasVillamosJelek(data: unknown): { jelek: RegiVillamosJel[]; mmPerPixel: number } {
  if (!data || typeof data !== "object" || Array.isArray(data)) return { jelek: [], mmPerPixel: 0 };
  const root = data as { jelek?: unknown; mmPerPixel?: unknown };
  const mmPerPixel = typeof root.mmPerPixel === "number" && root.mmPerPixel > 0 ? root.mmPerPixel : 0;
  if (!Array.isArray(root.jelek)) return { jelek: [], mmPerPixel };
  const jelek: RegiVillamosJel[] = [];
  for (const item of root.jelek) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const row = item as Record<string, unknown>;
    const kind = row.kind;
    if (typeof kind !== "string" || !isElectricalKind(kind)) continue;
    const x = typeof row.x === "number" ? row.x : Number(row.x);
    const y = typeof row.y === "number" ? row.y : Number(row.y);
    if (!Number.isFinite(x) || !Number.isFinite(y)) continue;
    const id = typeof row.id === "string" && row.id.trim() ? row.id.trim() : String(row.id ?? "");
    if (!id) continue;
    const name = typeof row.nev === "string" ? row.nev : typeof row.name === "string" ? row.name : undefined;
    const eszkozRaw = row.eszkozId;
    const eszkozId = typeof eszkozRaw === "number" && Number.isFinite(eszkozRaw) ? eszkozRaw : null;
    const mountRaw = row.mountMm;
    const mountMm = typeof mountRaw === "number" && Number.isFinite(mountRaw) ? mountRaw : undefined;
    jelek.push({ id, kind, x, y, name, eszkozId, mountMm });
  }
  return { jelek, mmPerPixel };
}

export function moveDevice(model: BuildingModel, deviceId: string, x: number, y: number): BuildingModel {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  const index = model.electrical.findIndex((device) => device.id === deviceId);
  if (index < 0) return model;
  const stored = planPoint(model, x, y);
  const current = model.electrical[index];
  if (current.x === stored.x && current.y === stored.y) return model;
  const electrical = model.electrical.map((device, i) =>
    i === index ? { ...device, x: stored.x, y: stored.y } : { ...device },
  );
  return copyWithElectrical(model, electrical);
}

/**
 * Polyline of system VILLAMOS. At least two finite points. The caller's
 * point list is copied; other routes on the model are left as they are.
 */
export function addVillamosRoute(
  model: BuildingModel,
  points: readonly Point[],
  eszkozId: number | null,
  id?: string,
): BuildingModel {
  if (points.length < 2) return model;
  if (points.some((point) => !Number.isFinite(point.x) || !Number.isFinite(point.y))) return model;
  return addRoute(model, {
    id,
    eszkozId: normalizeEszkozId(eszkozId),
    system: "VILLAMOS",
    points: points.map((point) => ({ x: point.x, y: point.y })),
  });
}

/**
 * View line from a selected switch to a lamp. Not a cable, so the piece
 * counts and the quantity lines stay as they are. The same pair is not stored twice.
 */
export function kotKapcsoloLampa(
  model: BuildingModel,
  kapcsoloId: string,
  lampaId: string,
  id?: string,
): BuildingModel {
  const kapcsolo = model.electrical.find((device) => device.id === kapcsoloId);
  const lampa = model.electrical.find((device) => device.id === lampaId);
  if (!kapcsolo || kapcsolo.kind !== "KAPCSZO") return model;
  if (!lampa || lampa.kind !== "LAMPA") return model;
  if (kapcsolo.id === lampa.id) return model;
  const meglevo = model.kotesek ?? [];
  if (meglevo.some((kotes) => kotes.kapcsoloId === kapcsolo.id && kotes.lampaId === lampa.id)) return model;
  const hasznalt = new Set(meglevo.map((kotes) => kotes.id));
  const kotesId = id && !hasznalt.has(id) ? id : freshId("k", hasznalt);
  return {
    ...model,
    kotesek: [
      ...meglevo.map((kotes) => ({ ...kotes })),
      { id: kotesId, kapcsoloId: kapcsolo.id, lampaId: lampa.id },
    ],
  };
}

function atveteliMagassag(jel: RegiVillamosJel): number | undefined {
  if (jel.kind !== "SZEKRENY" && jel.kind !== "KOTODOBOZ") return undefined;
  if (typeof jel.mountMm === "number" && Number.isFinite(jel.mountMm) && jel.mountMm > 0) return jel.mountMm;
  return DOBOZ_MAGASSAG_MM;
}

function eszkozAJelhez(
  rows: readonly EszkozSor[],
  jel: RegiVillamosJel,
): { id: number | null; elsoNev: string | null } {
  const adott = normalizeEszkozId(jel.eszkozId ?? null);
  if (adott != null) return { id: adott, elsoNev: null };
  const nev = foldNev(jel.name ?? "");
  const ag = rows.filter((row) => villamosEszkoz(row));
  if (nev) {
    const sajat = ag.find((row) => foldNev(row.name) === nev);
    if (sajat) return { id: sajat.id, elsoNev: null };
  }
  const elso = villamosValasztas(rows, null, jel.kind);
  if (elso && villamosFajta(elso) === jel.kind) return { id: elso.id, elsoNev: elso.name };
  return { id: null, elsoNev: null };
}

function foldNev(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").trim();
}

function isElectricalKind(kind: string): kind is ElectricalKind {
  return (ELECTRICAL_KINDS as readonly string[]).includes(kind);
}

function normalizeEszkozId(value: number | null): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function roomContaining(model: BuildingModel, x: number, y: number): string | null {
  for (const room of detectRooms(model)) {
    if (pointInPolygon(x, y, room.polygon)) return room.id;
  }
  return null;
}

function pointInAnyRoom(rooms: readonly Room[], x: number, y: number): boolean {
  for (const room of rooms) {
    if (pointInPolygon(x, y, room.polygon)) return true;
  }
  return false;
}

function preferFace(next: FaceCandidate, current: FaceCandidate): boolean {
  const delta = next.distanceMm - current.distanceMm;
  if (delta < -1e-4) return true;
  if (delta > 1e-4) return false;
  if (next.inside !== current.inside) return next.inside;
  const wallOrder = next.wallId.localeCompare(current.wallId);
  if (wallOrder !== 0) return wallOrder < 0;
  return next.side > current.side;
}

function closestOnSegment(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { x: number; y: number; distanceMm: number } {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) {
    return { x: x1, y: y1, distanceMm: Math.hypot(px - x1, py - y1) };
  }
  let t = ((px - x1) * dx + (py - y1) * dy) / len2;
  if (t < 0) t = 0;
  else if (t > 1) t = 1;
  const x = x1 + t * dx;
  const y = y1 + t * dy;
  return { x, y, distanceMm: Math.hypot(px - x, py - y) };
}

function copyWithElectrical(model: BuildingModel, electrical: ElectricalDevice[]): BuildingModel {
  const next: BuildingModel = {
    ...model,
    nodes: model.nodes.map((node) => ({ id: node.id, x: node.x, y: node.y })),
    walls: model.walls.map((wall) => ({ ...wall, nodeIds: [...wall.nodeIds] })),
    openings: model.openings.map((opening) => ({ ...opening })),
    surfaces: model.surfaces.map((surface) => ({ ...surface })),
    electrical,
    routes: model.routes.map((route) => ({
      ...route,
      points: route.points.map((point) => ({ x: point.x, y: point.y })),
    })),
  };
  if (model.roofs) {
    next.roofs = model.roofs.map((roof) => ({ ...roof, roomIds: [...roof.roomIds] }));
  }
  return next;
}
