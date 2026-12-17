import type { FalAllapot } from "../bim/bontas";
import type { Butor } from "../bim/butor/model/butor";
import type { Lepcso } from "../bim/lepcso";
import type { Piller } from "../bim/piller";
import type { FodemReteg, FodemRetegek } from "../bim/fodem";
import type { Reteg } from "../bim/retegrad";
import { mozgatSzerelvenyek, viszFalSzerelveny } from "../bim/villamos/falSzerelveny";
import { spalettaSavMm } from "../bim/nyilas/spaletta";
import { nodeMap, openingFitsOnWall, openingsOverlap, wallLengthMm, wallSegments } from "./geometry";
import type {
  AddOpeningResult,
  BuildingModel,
  ElectricalDevice,
  Opening,
  OpeningDraft,
  Meres,
  Roof,
  Tengely,
  Route,
  Surface,
  HelyisegKiosztas,
  Wall,
  WallDraft,
} from "./types";

export function emptyModel(name = "Új épület"): BuildingModel {
  return {
    schemaVersion: 1,
    unit: "mm",
    name,
    nodes: [],
    walls: [],
    openings: [],
    surfaces: [],
    electrical: [],
    routes: [],
  };
}

export function freshId(prefix: string, ids: Iterable<string>): string {
  const used = new Set(ids);
  let n = 1;
  while (used.has(`${prefix}${n}`)) n += 1;
  return `${prefix}${n}`;
}

function cloneModel(model: BuildingModel): BuildingModel {
  return {
    schemaVersion: 1,
    unit: "mm",
    name: model.name,
    nodes: model.nodes.map((node) => ({ id: node.id, x: node.x, y: node.y })),
    walls: model.walls.map(copyWall),
    openings: model.openings.map((opening) => ({ ...opening })),
    surfaces: model.surfaces.map((surface) => ({ ...surface })),
    electrical: model.electrical.map((device) => ({ ...device })),
    routes: model.routes.map((route) => ({
      id: route.id,
      eszkozId: route.eszkozId,
      system: route.system,
      points: route.points.map((point) => ({ x: point.x, y: point.y })),
    })),
    ...(model.roofs ? { roofs: model.roofs.map(copyRoof) } : {}),
    ...(model.butorok ? { butorok: model.butorok.map(copyButor) } : {}),
    ...(model.szerelvenyek ? { szerelvenyek: model.szerelvenyek.map((item) => ({ ...item })) } : {}),
    ...(model.lepcok ? { lepcok: model.lepcok.map(copyLepcso) } : {}),
    ...(model.pillerek ? { pillerek: model.pillerek.map(copyPiller) } : {}),
    ...(model.meresek ? { meresek: model.meresek.map(copyMeres) } : {}),
    ...(model.tengelyek ? { tengelyek: model.tengelyek.map(copyTengely) } : {}),
    ...(model.helyisegKiosztas ? { helyisegKiosztas: model.helyisegKiosztas.map(copyHelyisegKiosztas) } : {}),
    ...(model.fodemRetegek ? { fodemRetegek: model.fodemRetegek.map(copyFodemRetegek) } : {}),
    ...(model.kotesek ? { kotesek: model.kotesek.map((kotes) => ({ ...kotes })) } : {}),
    ...(model.eszkozTexturak ? { eszkozTexturak: model.eszkozTexturak.map((sor) => ({ ...sor })) } : {}),
  };
}

const TEXTURA_KULCSOK = new Set(["vakolat", "festek", "csempe", "parketta", "tegla", "fa", "fem"]);

/**
 * Az eszköz mintája. Üres választás sík szín. Ismeretlen kulcs nem ír és nem dob.
 * A mennyiségsorok és a schemaVersion változatlanok.
 */
export function irEszkozTextura(model: BuildingModel, eszkozId: number, textura: string | null): BuildingModel {
  if (!Number.isFinite(eszkozId)) return model;
  const ures = textura == null || textura.trim() === "";
  const kulcs = ures ? null : textura.trim().toLowerCase();
  if (kulcs != null && !TEXTURA_KULCSOK.has(kulcs)) return model;
  const next = cloneModel(model);
  const lista = (next.eszkozTexturak ?? []).filter((sor) => sor.eszkozId !== eszkozId);
  lista.push({ eszkozId, textura: kulcs });
  next.eszkozTexturak = lista;
  return next;
}

function copyFodemRetegek(sor: FodemRetegek): FodemRetegek {
  return {
    roomId: sor.roomId,
    retegek: sor.retegek.map((reteg) => ({ ...reteg })),
  };
}

function copyHelyisegKiosztas(sor: HelyisegKiosztas): HelyisegKiosztas {
  return {
    roomId: sor.roomId,
    ...(typeof sor.falFestekId === "number" ? { falFestekId: sor.falFestekId } : {}),
    ...(typeof sor.mennyezetFestekId === "number" ? { mennyezetFestekId: sor.mennyezetFestekId } : {}),
    ...(typeof sor.padloBurkolatId === "number" ? { padloBurkolatId: sor.padloBurkolatId } : {}),
    ...(sor.padloLerakas === "KOTES" || sor.padloLerakas === "HARMAD" || sor.padloLerakas === "HALO"
      ? { padloLerakas: sor.padloLerakas }
      : {}),
    ...(sor.padloLapIrany === "X" || sor.padloLapIrany === "Y" ? { padloLapIrany: sor.padloLapIrany } : {}),
  };
}

function copyTengely(tengely: Tengely): Tengely {
  return {
    id: tengely.id,
    orientation: tengely.orientation,
    positionMm: tengely.positionMm,
    label: tengely.label,
  };
}

function copyMeres(meres: Meres): Meres {
  return {
    id: meres.id,
    fajta: meres.fajta,
    pontok: meres.pontok.map((pont) => ({ x: pont.x, y: pont.y })),
  };
}

function copyWall(wall: Wall): Wall {
  return {
    id: wall.id,
    eszkozId: wall.eszkozId,
    discipline: wall.discipline,
    thicknessMm: wall.thicknessMm,
    heightMm: wall.heightMm,
    nodeIds: [...wall.nodeIds],
    ...(falAllapotMasolat(wall.allapot)),
    ...(falRetegMasolat(wall.retegek)),
  };
}

function falRetegMasolat(retegek: readonly Reteg[] | undefined): { retegek: Reteg[] } | Record<string, never> {
  if (!retegek) return {};
  return { retegek: retegek.map((reteg) => ({ ...reteg })) };
}

function falAllapotMasolat(allapot: FalAllapot | undefined): { allapot: FalAllapot } | Record<string, never> {
  if (allapot === "UJ" || allapot === "MEGLEVO" || allapot === "BONTANDO") return { allapot };
  return {};
}

function copyLepcso(lepcso: Lepcso): Lepcso {
  return { ...lepcso };
}

function copyPiller(piller: Piller): Piller {
  return { ...piller };
}

function copyButor(butor: Butor): Butor {
  return {
    id: butor.id,
    kind: butor.kind,
    eszkozId: butor.eszkozId,
    x: butor.x,
    y: butor.y,
    widthMm: butor.widthMm,
    depthMm: butor.depthMm,
    heightMm: butor.heightMm,
    rotationDeg: butor.rotationDeg,
    ...(butor.name ? { name: butor.name } : {}),
    ...(butor.wallId
      ? {
        wallId: butor.wallId,
        ...(typeof butor.offsetMm === "number" ? { offsetMm: butor.offsetMm } : {}),
        ...(butor.faceSide === 1 || butor.faceSide === -1 ? { faceSide: butor.faceSide } : {}),
      }
      : {}),
  };
}

function copyRoof(roof: Roof): Roof {
  return {
    id: roof.id,
    kind: roof.kind,
    eszkozId: roof.eszkozId,
    roomIds: [...roof.roomIds],
    pitchPermille: roof.pitchPermille,
    eaveMm: roof.eaveMm,
  };
}

/** Replaces the roof list. An empty list clears roofs without touching schemaVersion. */
export function withRoofs(model: BuildingModel, roofs: readonly Roof[]): BuildingModel {
  const next = cloneModel(model);
  next.roofs = roofs.map(copyRoof);
  return next;
}

export function addNode(model: BuildingModel, x: number, y: number, id?: string): BuildingModel {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  if (id && model.nodes.some((node) => node.id === id)) return model;
  const next = cloneModel(model);
  next.nodes.push({ id: id ?? freshId("n", next.nodes.map((node) => node.id)), x, y });
  return next;
}

/** A kijelölt fal állapota. A geometria és a többi fal változatlan. */
export function setFalAllapot(model: BuildingModel, wallId: string, allapot: FalAllapot): BuildingModel {
  if (allapot !== "UJ" && allapot !== "MEGLEVO" && allapot !== "BONTANDO") return model;
  if (!model.walls.some((wall) => wall.id === wallId)) return model;
  const next = cloneModel(model);
  next.walls = next.walls.map((wall) => (wall.id === wallId ? { ...wall, allapot } : wall));
  return next;
}

/** A fal rétegrendje. Üres lista leveszi a mezőt. A geometria nem változik. */
export function setFalRetegsorok(model: BuildingModel, wallId: string, retegek: readonly Reteg[]): BuildingModel {
  if (!model.walls.some((wall) => wall.id === wallId)) return model;
  const next = cloneModel(model);
  const stored = retegek.map((reteg) => ({ ...reteg }));
  next.walls = next.walls.map((wall) => {
    if (wall.id !== wallId) return wall;
    if (stored.length === 0) {
      const cleared = { ...wall };
      delete cleared.retegek;
      return cleared;
    }
    return { ...wall, retegek: stored };
  });
  return next;
}

/**
 * A helyiség födém rétegrendje. Üres lista leveszi a helyiség sorát.
 * A falak és a schemaVersion nem változnak. Egy hívás egy visszavonási lépés a hívónál.
 */
export function setFodemRetegek(
  model: BuildingModel,
  roomId: string,
  retegek: readonly FodemReteg[],
): BuildingModel {
  if (!roomId) return model;
  const stored = retegek.map((reteg) => ({ ...reteg, szerep: reteg.szerep ?? null }));
  const lista = (model.fodemRetegek ?? []).map(copyFodemRetegek);
  const index = lista.findIndex((sor) => sor.roomId === roomId);
  if (stored.length === 0) {
    if (index < 0) return model;
    lista.splice(index, 1);
  } else if (index >= 0) {
    lista[index] = { roomId, retegek: stored };
  } else {
    lista.push({ roomId, retegek: stored });
  }
  const next = cloneModel(model);
  if (lista.length === 0) delete next.fodemRetegek;
  else next.fodemRetegek = lista;
  return next;
}

/** One wall's device, discipline and size. Shared nodes and other walls stay put. */
export function updateWall(
  model: BuildingModel,
  wallId: string,
  patch: Partial<Pick<Wall, "eszkozId" | "discipline" | "thicknessMm" | "heightMm">>,
): BuildingModel {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return model;
  const thicknessMm = patch.thicknessMm ?? wall.thicknessMm;
  const heightMm = patch.heightMm ?? wall.heightMm;
  if (!(thicknessMm > 0) || !(heightMm > 0)) return model;
  const next = cloneModel(model);
  next.walls = next.walls.map((item) => item.id === wallId
    ? {
      ...item,
      eszkozId: patch.eszkozId === undefined ? item.eszkozId : patch.eszkozId,
      discipline: patch.discipline ?? item.discipline,
      thicknessMm,
      heightMm,
    }
    : item);
  return next;
}

/** Drops one wall, its openings and its wall surfaces. Other walls and nodes remain. */
export function deleteWall(model: BuildingModel, wallId: string): BuildingModel {
  if (!model.walls.some((wall) => wall.id === wallId)) return model;
  const next = cloneModel(model);
  next.walls = next.walls.filter((wall) => wall.id !== wallId);
  next.openings = next.openings.filter((opening) => opening.wallId !== wallId);
  next.surfaces = next.surfaces.filter((surface) => surface.wallId !== wallId);
  return next;
}

export function moveNode(model: BuildingModel, nodeId: string, x: number, y: number): BuildingModel {
  if (!model.nodes.some((node) => node.id === nodeId)) return model;
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  const next = cloneModel(model);
  next.nodes = next.nodes.map((node) => (node.id === nodeId ? { ...node, x, y } : node));
  return next;
}

export interface PlanDrag {
  wallIds: readonly string[];
  openingIds: readonly string[];
  electricalIds: readonly string[];
  routeIds: readonly string[];
}

/**
 * Translates each selected wall by the same delta. A node shared with a wall
 * that is not selected is split: the neighbour keeps the original node, and
 * the selected wall gets a new node at the moved position. Nodes used only by
 * the selection move in place, so selected walls stay joined to each other.
 */
export function moveWalls(model: BuildingModel, wallIds: readonly string[], dx: number, dy: number): BuildingModel {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return model;
  const selected = new Set(wallIds);
  const selectedWalls = model.walls.filter((wall) => selected.has(wall.id));
  if (selectedWalls.length === 0) return model;
  const users = new Map<string, string[]>();
  for (const wall of model.walls) {
    for (const nodeId of new Set(wall.nodeIds)) {
      const list = users.get(nodeId) ?? [];
      list.push(wall.id);
      users.set(nodeId, list);
    }
  }
  const next = cloneModel(model);
  const replacement = new Map<string, string>();
  for (const wall of selectedWalls) {
    for (const nodeId of wall.nodeIds) {
      if (replacement.has(nodeId)) continue;
      const node = next.nodes.find((item) => item.id === nodeId);
      if (!node) continue;
      const shared = (users.get(nodeId) ?? []).some((id) => !selected.has(id));
      if (!shared) {
        node.x += dx;
        node.y += dy;
        replacement.set(nodeId, nodeId);
        continue;
      }
      const id = freshId("n", next.nodes.map((item) => item.id));
      next.nodes.push({ id, x: node.x + dx, y: node.y + dy });
      replacement.set(nodeId, id);
    }
  }
  next.walls = next.walls.map((wall) => (
    selected.has(wall.id)
      ? { ...wall, nodeIds: wall.nodeIds.map((id) => replacement.get(id) ?? id) }
      : wall
  ));
  const vitt = viszFalSzerelveny(next.electrical, selected, dx, dy);
  if (vitt) next.electrical = vitt;
  if (next.butorok) {
    next.butorok = next.butorok.map((item) => (
      item.wallId && selected.has(item.wallId) ? { ...item, x: item.x + dx, y: item.y + dy } : item
    ));
  }
  if (next.szerelvenyek) {
    next.szerelvenyek = next.szerelvenyek.map((item) => (
      item.wallId && selected.has(item.wallId) ? { ...item, x: item.x + dx, y: item.y + dy } : item
    ));
  }
  return next;
}

/** Slides an opening along its own wall. The offset stops at the ends and at another opening. */
export function slideOpening(model: BuildingModel, openingId: string, dx: number, dy: number): BuildingModel {
  const opening = model.openings.find((item) => item.id === openingId);
  if (!opening) return model;
  const wall = model.walls.find((item) => item.id === opening.wallId);
  if (!wall) return model;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return model;
  const segment = segments.find((item) => opening.offsetMm <= item.startMm + item.lengthMm + 1e-3) ?? segments[0];
  const ux = (segment.bx - segment.ax) / segment.lengthMm;
  const uy = (segment.by - segment.ay) / segment.lengthMm;
  const length = wallLengthMm(model, wall);
  const max = Math.max(0, length - opening.widthMm);
  const desired = Math.min(max, Math.max(0, opening.offsetMm + dx * ux + dy * uy));
  const offsetMm = offsetWithoutOverlap(model, opening, desired);
  if (Math.abs(offsetMm - opening.offsetMm) < 1e-4) return model;
  const next = cloneModel(model);
  next.openings = next.openings.map((item) => (item.id === openingId ? { ...item, offsetMm } : item));
  return next;
}

function offsetWithoutOverlap(
  model: BuildingModel,
  opening: BuildingModel["openings"][number],
  desired: number,
): number {
  const hits = (value: number) => model.openings.some((other) => (
    other.id !== opening.id
    && other.wallId === opening.wallId
    && openingsOverlap({ offsetMm: value, widthMm: opening.widthMm }, other)
  ));
  if (!hits(desired)) return desired;
  if (hits(opening.offsetMm)) return opening.offsetMm;
  let lo = 0;
  let hi = 1;
  for (let step = 0; step < 18; step++) {
    const mid = (lo + hi) / 2;
    const value = opening.offsetMm + (desired - opening.offsetMm) * mid;
    if (hits(value)) hi = mid;
    else lo = mid;
  }
  return opening.offsetMm + (desired - opening.offsetMm) * lo;
}

/** Moves every selected object by the same plan delta. An opening stays on its wall. */
export function translateSelection(model: BuildingModel, drag: PlanDrag, dx: number, dy: number): BuildingModel {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return model;
  let next = moveWalls(model, drag.wallIds, dx, dy);
  const movedWalls = new Set(drag.wallIds);
  for (const id of drag.openingIds) {
    const opening = next.openings.find((item) => item.id === id);
    if (!opening || movedWalls.has(opening.wallId)) continue;
    next = slideOpening(next, id, dx, dy);
  }
  const electrical = new Set(drag.electricalIds);
  const routes = new Set(drag.routeIds);
  if (electrical.size === 0 && routes.size === 0) return next;
  const slid = mozgatSzerelvenyek(next, electrical, dx, dy, movedWalls);
  return {
    ...next,
    electrical: slid ?? next.electrical,
    routes: next.routes.map((route) => (
      routes.has(route.id)
        ? { ...route, points: route.points.map((point) => ({ x: point.x + dx, y: point.y + dy })) }
        : route
    )),
  };
}

export function deleteSelection(model: BuildingModel, drag: PlanDrag): BuildingModel {
  let next = model;
  for (const id of drag.wallIds) next = deleteWall(next, id);
  const openings = new Set(drag.openingIds);
  const electrical = new Set(drag.electricalIds);
  const routes = new Set(drag.routeIds);
  if (openings.size === 0 && electrical.size === 0 && routes.size === 0) return next;
  const cloned = next === model ? cloneModel(model) : next;
  cloned.openings = cloned.openings.filter((opening) => !openings.has(opening.id));
  cloned.electrical = cloned.electrical.filter((device) => !electrical.has(device.id));
  cloned.routes = cloned.routes.filter((route) => !routes.has(route.id));
  if (cloned.kotesek && electrical.size > 0) {
    const megvan = new Set(cloned.electrical.map((device) => device.id));
    const kotesek = cloned.kotesek.filter((kotes) => megvan.has(kotes.kapcsoloId) && megvan.has(kotes.lampaId));
    if (kotesek.length === 0) delete cloned.kotesek;
    else cloned.kotesek = kotesek;
  }
  return cloned;
}

export function addWall(model: BuildingModel, nodeIds: string[], draft: WallDraft): BuildingModel {
  if (nodeIds.length < 2) return model;
  if (!nodeIds.every((id) => model.nodes.some((node) => node.id === id))) return model;
  if (!(draft.thicknessMm > 0) || !(draft.heightMm > 0)) return model;
  const compact: string[] = [];
  for (const id of nodeIds) {
    if (compact[compact.length - 1] !== id) compact.push(id);
  }
  if (compact.length < 2) return model;
  const next = cloneModel(model);
  const id = draft.id && !next.walls.some((wall) => wall.id === draft.id) ? draft.id : freshId("w", next.walls.map((wall) => wall.id));
  next.walls.push({
    id,
    eszkozId: draft.eszkozId,
    discipline: draft.discipline,
    thicknessMm: draft.thicknessMm,
    heightMm: draft.heightMm,
    nodeIds: compact,
  });
  return splitTJunctions(next);
}

/**
 * One drawn polyline is one wall. Nodes are reused when the point already
 * carries a node id or sits on an existing node. addWall then splits any
 * host wall whose interior contains an endpoint.
 */
export function addPolylineWall(
  model: BuildingModel,
  points: readonly { x: number; y: number; nodeId?: string | null }[],
  draft: WallDraft,
): BuildingModel {
  let next = model;
  const ids: string[] = [];
  for (const point of points) {
    if (point.nodeId && next.nodes.some((node) => node.id === point.nodeId)) {
      ids.push(point.nodeId);
      continue;
    }
    const same = next.nodes.find((node) => node.x === point.x && node.y === point.y);
    if (same) {
      ids.push(same.id);
      continue;
    }
    const id = freshId("n", next.nodes.map((node) => node.id));
    next = addNode(next, point.x, point.y, id);
    ids.push(id);
  }
  const compact = ids.filter((id, index) => index === 0 || id !== ids[index - 1]);
  if (compact.length < 2) return model;
  return addWall(next, compact, draft);
}

/** An endpoint within this distance (mm) of a segment, and not of its ends, splits the host. */
const JUNCTION_MM = 1;

/**
 * When a wall endpoint lies on another wall's interior, insert that node into
 * the host centreline. Shared endpoints are already graph joints and are left
 * alone. The host keeps its id so openings and surfaces stay attached.
 */
function splitTJunctions(model: BuildingModel): BuildingModel {
  const nodes = nodeMap(model);
  let changed = false;
  const walls = model.walls.map((wall) => {
    const nodeIds = spliceJunctionNodes(wall, model.walls, nodes);
    if (nodeIds.length === wall.nodeIds.length && nodeIds.every((id, index) => id === wall.nodeIds[index])) {
      return wall;
    }
    changed = true;
    return { ...wall, nodeIds };
  });
  if (!changed) return model;
  return { ...model, walls };
}

function spliceJunctionNodes(
  wall: BuildingModel["walls"][number],
  walls: readonly BuildingModel["walls"][number][],
  nodes: ReturnType<typeof nodeMap>,
): string[] {
  const hits: string[] = [];
  for (const other of walls) {
    if (other.id === wall.id || other.nodeIds.length < 2) continue;
    for (const endpoint of [other.nodeIds[0], other.nodeIds[other.nodeIds.length - 1]]) {
      if (wall.nodeIds.includes(endpoint) || hits.includes(endpoint)) continue;
      hits.push(endpoint);
    }
  }
  if (hits.length === 0 || wall.nodeIds.length < 2) return wall.nodeIds;

  const result: string[] = [];
  for (let i = 1; i < wall.nodeIds.length; i++) {
    const fromId = wall.nodeIds[i - 1];
    const toId = wall.nodeIds[i];
    if (result.length === 0) result.push(fromId);
    const a = nodes.get(fromId);
    const b = nodes.get(toId);
    const placed: { t: number; id: string }[] = [];
    if (a && b) {
      const dx = b.x - a.x;
      const dy = b.y - a.y;
      const len2 = dx * dx + dy * dy;
      const len = Math.sqrt(len2);
      if (len > JUNCTION_MM * 2) {
        for (const id of hits) {
          if (id === fromId || id === toId || result.includes(id)) continue;
          const point = nodes.get(id);
          if (!point) continue;
          const t = ((point.x - a.x) * dx + (point.y - a.y) * dy) / len2;
          if (!(t > 0 && t < 1)) continue;
          const along = t * len;
          if (along <= JUNCTION_MM || len - along <= JUNCTION_MM) continue;
          const dist = Math.hypot(point.x - (a.x + dx * t), point.y - (a.y + dy * t));
          if (dist > JUNCTION_MM) continue;
          placed.push({ t, id });
        }
      }
    }
    placed.sort((left, right) => left.t - right.t || left.id.localeCompare(right.id));
    for (const point of placed) {
      if (result[result.length - 1] !== point.id) result.push(point.id);
    }
    if (result[result.length - 1] !== toId) result.push(toId);
  }
  return result.length >= 2 ? result : wall.nodeIds;
}

export function openingError(model: BuildingModel, draft: OpeningDraft, ignoreId?: string): string | null {
  if (!Number.isFinite(draft.offsetMm) || !Number.isFinite(draft.widthMm) || !Number.isFinite(draft.heightMm) || !Number.isFinite(draft.sillMm)) {
    return "A nyílás mérete szám legyen.";
  }
  if (!(draft.widthMm > 0) || !(draft.heightMm > 0)) return "A nyílás mérete legyen pozitív.";
  if (draft.sillMm < -1e-3) return "A parapet nem lehet negatív.";
  const wall = model.walls.find((item) => item.id === draft.wallId);
  if (!wall) return "Nincs ilyen fal.";
  if (draft.offsetMm < -1e-3) return "A nyílás a fal eleje elé esik.";
  const length = wallLengthMm(model, wall);
  if (draft.offsetMm + draft.widthMm > length + 1e-3) return "A nyílás túlnyúlik a falon.";
  if (draft.sillMm + draft.heightMm > wall.heightMm + 1e-3) return "A nyílás túlnyúlik a falon.";
  for (const other of model.openings) {
    if (other.wallId !== wall.id) continue;
    if (ignoreId && other.id === ignoreId) continue;
    if (openingsOverlap(draft, other)) return "A nyílás átfed egy meglévőt.";
  }
  if (!openingFitsOnWall(model, wall, draft)) return "A nyílás túlnyúlik a falon.";
  return null;
}

/**
 * A kijelölt nyílás mérete a tulajdonság panelről. A fal, a magasság és a
 * többi nyílás ellenőrzése az `openingError`. Hibás méretnél a modell marad.
 */
export function updateOpening(
  model: BuildingModel,
  openingId: string,
  patch: Partial<Pick<Opening, "offsetMm" | "widthMm" | "heightMm" | "sillMm" | "kind" | "eszkozId">>,
): AddOpeningResult {
  const opening = model.openings.find((item) => item.id === openingId);
  if (!opening) return { ok: false, error: "Nincs ilyen nyílás." };
  const draft: OpeningDraft = {
    id: opening.id,
    wallId: opening.wallId,
    eszkozId: patch.eszkozId === undefined ? opening.eszkozId : patch.eszkozId,
    kind: patch.kind ?? opening.kind,
    offsetMm: patch.offsetMm ?? opening.offsetMm,
    widthMm: patch.widthMm ?? opening.widthMm,
    heightMm: patch.heightMm ?? opening.heightMm,
    sillMm: patch.sillMm ?? opening.sillMm,
  };
  const error = openingError(model, draft, openingId);
  if (error) return { ok: false, error };
  const next = cloneModel(model);
  next.openings = next.openings.map((item) => (item.id === openingId
    ? {
      ...item,
      eszkozId: draft.eszkozId,
      kind: draft.kind,
      offsetMm: draft.offsetMm,
      widthMm: draft.widthMm,
      heightMm: draft.heightMm,
      sillMm: draft.sillMm,
    }
    : item));
  return { ok: true, model: next };
}

/**
 * A kijelölt nyílás spalettája a tulajdonság panelről. Egy írás egy modell.
 * A szám a 0 és a falvastagság közötti sávban marad. Hibás számnál a modell marad.
 */
export function irNyilasSpaletta(
  model: BuildingModel,
  openingId: string,
  mm: number,
): AddOpeningResult {
  const opening = model.openings.find((item) => item.id === openingId);
  if (!opening) return { ok: false, error: "Nincs ilyen nyílás." };
  const wall = model.walls.find((item) => item.id === opening.wallId);
  if (!wall) return { ok: false, error: "Nincs ilyen fal." };
  const sav = spalettaSavMm(mm, wall.thicknessMm);
  if (sav === null) return { ok: false, error: "A spaletta szám legyen." };
  if (opening.spalettaMm === sav) return { ok: true, model };
  const next = cloneModel(model);
  next.openings = next.openings.map((item) => (
    item.id === openingId ? { ...item, spalettaMm: sav } : item
  ));
  return { ok: true, model: next };
}

export function addOpening(model: BuildingModel, draft: OpeningDraft): AddOpeningResult {
  const error = openingError(model, draft);
  if (error) return { ok: false, error };
  const next = cloneModel(model);
  const id = draft.id && !next.openings.some((opening) => opening.id === draft.id)
    ? draft.id
    : freshId("o", next.openings.map((opening) => opening.id));
  next.openings.push({
    id,
    wallId: draft.wallId,
    eszkozId: draft.eszkozId,
    kind: draft.kind,
    offsetMm: draft.offsetMm,
    widthMm: draft.widthMm,
    heightMm: draft.heightMm,
    sillMm: draft.sillMm,
  });
  return { ok: true, model: next };
}

export function assignSurface(model: BuildingModel, surface: Omit<Surface, "id"> & { id?: string }): BuildingModel {
  const next = cloneModel(model);
  const match = next.surfaces.findIndex(
    (item) =>
      item.roomId === surface.roomId &&
      item.kind === surface.kind &&
      item.wallId === surface.wallId &&
      item.discipline === surface.discipline,
  );
  if (match >= 0) {
    next.surfaces[match] = {
      ...next.surfaces[match],
      eszkozId: surface.eszkozId,
      wallId: surface.wallId,
    };
    return next;
  }
  const id = surface.id && !next.surfaces.some((item) => item.id === surface.id)
    ? surface.id
    : freshId("s", next.surfaces.map((item) => item.id));
  next.surfaces.push({
    id,
    roomId: surface.roomId,
    kind: surface.kind,
    wallId: surface.wallId,
    eszkozId: surface.eszkozId,
    discipline: surface.discipline,
  });
  return next;
}

export function addElectrical(
  model: BuildingModel,
  device: Omit<ElectricalDevice, "id"> & { id?: string },
): BuildingModel {
  if (!Number.isFinite(device.x) || !Number.isFinite(device.y)) return model;
  const next = cloneModel(model);
  const id = device.id && !next.electrical.some((item) => item.id === device.id)
    ? device.id
    : freshId("e", next.electrical.map((item) => item.id));
  const stored: ElectricalDevice = {
    id,
    roomId: device.roomId,
    eszkozId: device.eszkozId,
    kind: device.kind,
    x: device.x,
    y: device.y,
  };
  if (device.wallId) stored.wallId = device.wallId;
  if (typeof device.offsetMm === "number" && Number.isFinite(device.offsetMm)) stored.offsetMm = device.offsetMm;
  if (typeof device.mountMm === "number" && Number.isFinite(device.mountMm)) stored.mountMm = device.mountMm;
  if (device.faceSide === 1 || device.faceSide === -1) stored.faceSide = device.faceSide;
  if (device.ceiling) stored.ceiling = true;
  if (device.forrasId) stored.forrasId = device.forrasId;
  next.electrical.push(stored);
  return next;
}

export function addRoute(model: BuildingModel, route: Omit<Route, "id"> & { id?: string }): BuildingModel {
  if (route.points.length < 2) return model;
  const next = cloneModel(model);
  const id = route.id && !next.routes.some((item) => item.id === route.id)
    ? route.id
    : freshId("p", next.routes.map((item) => item.id));
  next.routes.push({
    id,
    eszkozId: route.eszkozId,
    system: route.system,
    points: route.points.map((point) => ({ x: point.x, y: point.y })),
  });
  return next;
}

/**
 * Explicit snap only. Nodes within toleranceMm (default 1 mm) become one node.
 * detectRooms never does this on its own.
 */
export function snapCloseNodes(model: BuildingModel, toleranceMm = 1): BuildingModel {
  if (!(toleranceMm >= 0) || model.nodes.length < 2) return model;
  const parent = new Map<string, string>();
  for (const node of model.nodes) parent.set(node.id, node.id);
  const find = (id: string): string => {
    const current = parent.get(id);
    if (!current || current === id) return id;
    const root = find(current);
    parent.set(id, root);
    return root;
  };
  const union = (a: string, b: string) => {
    const ra = find(a);
    const rb = find(b);
    if (ra === rb) return;
    if (ra < rb) parent.set(rb, ra);
    else parent.set(ra, rb);
  };
  for (let i = 0; i < model.nodes.length; i++) {
    for (let j = i + 1; j < model.nodes.length; j++) {
      const a = model.nodes[i];
      const b = model.nodes[j];
      const dx = a.x - b.x;
      const dy = a.y - b.y;
      if (dx * dx + dy * dy <= toleranceMm * toleranceMm) union(a.id, b.id);
    }
  }
  if (model.nodes.every((node) => find(node.id) === node.id)) return model;
  const next = cloneModel(model);
  next.nodes = model.nodes.filter((node) => find(node.id) === node.id).map((node) => ({ ...node }));
  next.walls = model.walls
    .map((wall) => {
      const nodeIds: string[] = [];
      for (const id of wall.nodeIds) {
        const rep = find(id);
        if (nodeIds[nodeIds.length - 1] !== rep) nodeIds.push(rep);
      }
      return { ...wall, nodeIds };
    })
    .filter((wall) => wall.nodeIds.length >= 2);
  return next;
}
