/**
 * Gépészeti szerelvény: pont vagy test a nyomvonaltól külön.
 * A VIZ, LEFOLYO, FUTES és SZELLOZES vonal a routes mezőn marad.
 * A lista opcionális. schemaVersion 1: a mező nélküli terv betölt.
 * Nincs külön bútor-tároló, és eszköz nélkül nincs lerakott jel.
 */
import { hitButor, moveButor } from "../butor/mozgatas";
import type { Butor, ButorKind } from "../butor/model/butor";
import { pointInPolygon, wallLengthMm, wallSegments } from "../../model/geometry";
import { detectRooms } from "../../model/rooms";
import type { BuildingModel, GepeszetSzerelveny, QuantityLine, Wall } from "../../model/types";
import { szerelvenyHosszMm } from "../villamos/falSzerelveny";
import { snapToWallFace } from "../villamos/villamos";

/** A panel és a lerakás ezt írja, ha nincs kiválasztott katalógus-eszköz. */
export const NINCS_KIVALASZTOTT_ESZKOZ = "Nincs kiválasztott eszköz.";

/** A kódban nincs külön gépészeti sáv, ezért ez a 50…3000 mm. */
export const SZERELVENY_MIN_MM = 50;
export const SZERELVENY_MAX_MM = 3000;

export const SZERELVENY_FAJTAK = ["RADIATOR", "SZANITER", "TEST"] as const;

export type SzerelvenyFajta = (typeof SZERELVENY_FAJTAK)[number];

export type { GepeszetSzerelveny };

const ALAP_MM: Record<SzerelvenyFajta, Pick<GepeszetSzerelveny, "widthMm" | "depthMm" | "heightMm">> = {
  RADIATOR: { widthMm: 1000, depthMm: 80, heightMm: 600 },
  SZANITER: { widthMm: 380, depthMm: 650, heightMm: 400 },
  TEST: { widthMm: 400, depthMm: 200, heightMm: 600 },
};

export interface FalTest {
  id: string;
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  rotationDeg: number;
  wallId?: string;
  offsetMm?: number;
  faceSide?: 1 | -1;
}

interface Sav {
  wallId: string;
  start: number;
  end: number;
}

export function fajtaANevbol(name: string): SzerelvenyFajta {
  const text = fold(name);
  if (/radiator/.test(text)) return "RADIATOR";
  if (/szaniter|\bwc\b|mosdo|mosogato|zuhany|bide|\bkad\b|csesze|pisso|vizelde/.test(text)) return "SZANITER";
  return "TEST";
}

/** A berendezés neve a meglévő bútorfajta. Ismeretlen név nem talál ki új fajtát. */
export function butorFajtaANevbol(name: string): ButorKind | null {
  const text = fold(name);
  if (/kanape|sofa/.test(text)) return "KANAPE";
  if (/\bagy\b|franciaagy/.test(text)) return "AGY";
  if (/mosogatogep|dishwasher/.test(text)) return "MOSOGATOGEP";
  if (/paraelszivo|elszivo|páraelszívó/.test(text)) return "PARAELSZIVO";
  if (/huto|fridge|refrigerator/.test(text)) return "HUTO";
  if (/fozolap|tuzhely|cooktop|stove/.test(text)) return "TUZHELY";
  if (/\bsuto\b|oven/.test(text)) return "SUTO";
  if (/munkalap|konyhapult|countertop/.test(text)) return "MUNKALAP";
  if (/mosogato/.test(text)) return "MOSOGATO";
  if (/kamra/.test(text)) return "KAMRASZEKRENY";
  if (/felso\s*szekreny|felsoszekreny/.test(text)) return "FELSOSZEKRENY";
  if (/also\s*szekreny|alsoszekreny|konyhaszekreny/.test(text)) return "ALSOSZEKRENY";
  if (/sarokkad|sarokk/.test(text)) return "SAROKKAD";
  if (/\bkad\b|bathtub/.test(text)) return "KAD";
  if (/fali\s*wc|faliwc|wall.?hung/.test(text)) return "FALIWC";
  if (/allo\s*wc|allowc|\bwc\b|toilet/.test(text)) return "ALLOWC";
  if (/zuhany/.test(text)) return "ZUHANYZO";
  if (/dupla\s*(kezmoso|mosdo)|double.?basin/.test(text)) return "DUPLAKEZMOSO";
  if (/kezmoso|\bmosdo\b|basin|sink/.test(text)) return "KEZMOSO";
  if (/\bcsap\b|csaptelep|faucet|mixer/.test(text)) return "CSAP";
  if (/furdoszoba|furdobutor|mosdoszekreny/.test(text)) return "FURDOBUTOR";
  if (/szekreny|wardrobe|komod|polc|ruhasszekreny/.test(text)) return "SZEKRENY";
  if (/lampatest|\blampa\b/.test(text)) return "LAMPATEST";
  if (/\basztal\b|table/.test(text)) return "ASZTAL";
  if (/\bszek\b|chair/.test(text)) return "SZEK";
  return null;
}

export function szoritSzerelvenyMm(mm: number): number | null {
  if (!Number.isFinite(mm)) return null;
  if (mm < SZERELVENY_MIN_MM) return SZERELVENY_MIN_MM;
  if (mm > SZERELVENY_MAX_MM) return SZERELVENY_MAX_MM;
  return mm;
}

export interface SzerelvenyLerakas {
  x: number;
  y: number;
  eszkoz: { id: number; name: string } | null;
  id?: string;
}

/**
 * Falra kattintva a test a fal síkjára ül. Helyiségbe kattintva a padlóra.
 * Eszköz nélkül a modell ugyanaz az objektum: néma jel nincs.
 * Se fal, se helyiség: szintén nincs új test.
 */
export function lerakGepeszet(model: BuildingModel, placement: SzerelvenyLerakas): BuildingModel {
  const eszkoz = placement.eszkoz;
  if (!eszkoz || !Number.isFinite(eszkoz.id) || eszkoz.name.trim() === "") return model;
  if (!Number.isFinite(placement.x) || !Number.isFinite(placement.y)) return model;
  const fajta = fajtaANevbol(eszkoz.name);
  const meret = ALAP_MM[fajta];
  const id = placement.id?.trim() || ujId(model);
  if ((model.szerelvenyek ?? []).some((item) => item.id === id)) return model;
  const draft: GepeszetSzerelveny = {
    id,
    eszkozId: eszkoz.id,
    name: eszkoz.name.trim(),
    fajta,
    x: placement.x,
    y: placement.y,
    widthMm: meret.widthMm,
    depthMm: meret.depthMm,
    heightMm: meret.heightMm,
    rotationDeg: 0,
  };
  const face = snapToWallFace(model, placement.x, placement.y);
  if (face) {
    const tied = kotott(model, face.wallId, face.x, face.y);
    if (!tied) return model;
    const offset = szabadKozep(model, face.wallId, tied.offsetMm, draft.widthMm, id, savok(model, model.szerelvenyek ?? [], id));
    if (offset == null) return model;
    const pose = poseAFalon(model, face.wallId, offset, tied.faceSide, draft.depthMm);
    if (!pose) return model;
    return ment(model, [...(model.szerelvenyek ?? []), {
      ...draft,
      ...pose,
      wallId: face.wallId,
      offsetMm: offset,
      faceSide: tied.faceSide,
    }]);
  }
  if (!helyisegben(model, placement.x, placement.y)) return model;
  return ment(model, [...(model.szerelvenyek ?? []), draft]);
}

/** A bútor hátlapja a fal belső síkjára ül. Ha nem fér el, null: a hívó a padlóra teheti. */
export function butorAFalra<T extends Butor>(model: BuildingModel, butor: T, x: number, y: number): T | null {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  const face = snapToWallFace(model, x, y);
  if (!face) return null;
  const tied = kotott(model, face.wallId, face.x, face.y);
  if (!tied) return null;
  const extra = [
    ...savok(model, model.szerelvenyek ?? [], butor.id),
    ...savok(model, (model.butorok ?? []).filter((item) => item.id !== butor.id), butor.id),
  ];
  const offset = szabadKozep(model, face.wallId, tied.offsetMm, butor.widthMm, butor.id, extra);
  if (offset == null) return null;
  const pose = poseAFalon(model, face.wallId, offset, tied.faceSide, butor.depthMm);
  if (!pose) return null;
  return {
    ...butor,
    ...pose,
    wallId: face.wallId,
    offsetMm: offset,
    faceSide: tied.faceSide,
  };
}

export function szerelvenyUjMeret(
  item: GepeszetSzerelveny,
  widthMm: number,
  depthMm: number,
  heightMm: number,
): GepeszetSzerelveny {
  const width = szoritSzerelvenyMm(widthMm);
  const depth = szoritSzerelvenyMm(depthMm);
  const height = szoritSzerelvenyMm(heightMm);
  if (width == null || depth == null || height == null) return item;
  if (item.widthMm === width && item.depthMm === depth && item.heightMm === height) return item;
  return { ...item, widthMm: width, depthMm: depth, heightMm: height };
}

/**
 * A kijelölt falon álló test a saját falán csúszik, a végén és a nyílás,
 * illetve a másik test előtt megáll. A padlón álló a helyiségben marad.
 * A már mozgatott fal viszi a rá kötött testet, másodszor nem tolja.
 */
export function mozgatFalTestek<T extends FalTest>(
  model: BuildingModel,
  items: readonly T[],
  ids: ReadonlySet<string>,
  dx: number,
  dy: number,
  movedWallIds: ReadonlySet<string> = new Set(),
): T[] {
  if (ids.size === 0 || !Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) {
    return items.slice();
  }
  const working = items.map((item) => ({ ...item }));
  const sliding = working.filter((item) => ids.has(item.id) && !!item.wallId && !movedWallIds.has(item.wallId));
  for (const item of working) {
    if (item.wallId && movedWallIds.has(item.wallId)) {
      item.x += dx;
      item.y += dy;
    }
  }
  const byWall = new Map<string, T[]>();
  for (const item of sliding) {
    const wallId = item.wallId;
    if (!wallId) continue;
    const list = byWall.get(wallId);
    if (list) list.push(item);
    else byWall.set(wallId, [item]);
  }
  for (const [wallId, group] of byWall) {
    const wall = model.walls.find((item) => item.id === wallId);
    if (!wall) continue;
    const sign = group.reduce((sum, item) => sum + alongWall(model, wall, item.offsetMm ?? 0, dx, dy), 0);
    group.sort((a, b) => (sign >= 0 ? (b.offsetMm ?? 0) - (a.offsetMm ?? 0) : (a.offsetMm ?? 0) - (b.offsetMm ?? 0)));
    for (const item of group) {
      const current = item.offsetMm ?? kotott(model, wallId, item.x, item.y)?.offsetMm ?? 0;
      const along = alongWall(model, wall, current, dx, dy);
      if (Math.abs(along) <= 1e-6) continue;
      const faceSide = item.faceSide ?? kotott(model, wallId, item.x, item.y)?.faceSide ?? 1;
      const blocks = akadaly(model, wallId, working, item.id);
      const nextOffset = megall(model, wall, current, current + along, item.widthMm, blocks);
      if (Math.abs(nextOffset - current) <= 1e-4) continue;
      const pose = poseAFalon(model, wallId, nextOffset, faceSide, item.depthMm);
      if (!pose) continue;
      item.offsetMm = nextOffset;
      item.faceSide = faceSide;
      item.x = pose.x;
      item.y = pose.y;
      item.rotationDeg = pose.rotationDeg;
    }
  }
  for (const item of working) {
    if (!ids.has(item.id) || item.wallId) continue;
    const moved = padlon(model, item, dx, dy);
    item.x = moved.x;
    item.y = moved.y;
  }
  return working;
}

export function mozgatButorTervben(
  model: BuildingModel,
  items: readonly Butor[],
  ids: readonly string[],
  dx: number,
  dy: number,
  movedWallIds: ReadonlySet<string> = new Set(),
): Butor[] {
  return mozgatFalTestek(model, items, new Set(ids), dx, dy, movedWallIds);
}

export function mozgatSzerelvenyLista(
  model: BuildingModel,
  items: readonly GepeszetSzerelveny[],
  ids: readonly string[],
  dx: number,
  dy: number,
  movedWallIds: ReadonlySet<string> = new Set(),
): GepeszetSzerelveny[] {
  return mozgatFalTestek(model, items, new Set(ids), dx, dy, movedWallIds);
}

export function szerelvenyTalalat(
  list: readonly GepeszetSzerelveny[],
  x: number,
  y: number,
): GepeszetSzerelveny | null {
  for (let i = list.length - 1; i >= 0; i -= 1) {
    if (hitButor(list[i], x, y)) return list[i];
  }
  return null;
}

export function teglalapSarkok(item: FalTest): { x: number; y: number }[] {
  const rad = (item.rotationDeg * Math.PI) / 180;
  const cos = Math.cos(rad);
  const sin = Math.sin(rad);
  const hw = item.widthMm / 2;
  const hd = item.depthMm / 2;
  return [
    [-hw, -hd],
    [hw, -hd],
    [hw, hd],
    [-hw, hd],
  ].map(([lx, ly]) => ({
    x: item.x + lx * cos - ly * sin,
    y: item.y + lx * sin + ly * cos,
  }));
}

/** db, az eszköz neve, ugyanaz az eszkozId egy sor. Nulla és névtelen sor nincs. */
export function gepeszetDarabSorok(
  items: readonly GepeszetSzerelveny[] | undefined,
  nevek?: Readonly<Record<number, string>>,
): QuantityLine[] {
  const groups = new Map<number, { name: string; db: number }>();
  for (const item of items ?? []) {
    if (!item || typeof item.eszkozId !== "number" || !Number.isFinite(item.eszkozId)) continue;
    const name = nevek?.[item.eszkozId]?.trim() || item.name.trim();
    if (!name) continue;
    const group = groups.get(item.eszkozId);
    if (group) group.db += 1;
    else groups.set(item.eszkozId, { name, db: 1 });
  }
  const lines: QuantityLine[] = [];
  for (const [eszkozId, group] of groups) {
    if (!(group.db > 0)) continue;
    lines.push({
      discipline: "GEPESZET",
      roomName: "",
      eszkozId,
      unit: "db",
      quantity: group.db,
      label: group.name,
    });
  }
  return lines;
}

export function olvasSzerelveny(value: unknown): GepeszetSzerelveny | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Partial<GepeszetSzerelveny>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  if (typeof raw.eszkozId !== "number" || !Number.isFinite(raw.eszkozId)) return null;
  if (typeof raw.name !== "string" || raw.name.trim() === "") return null;
  if (typeof raw.x !== "number" || typeof raw.y !== "number") return null;
  if (!Number.isFinite(raw.x) || !Number.isFinite(raw.y)) return null;
  const fajta = raw.fajta === "RADIATOR" || raw.fajta === "SZANITER" || raw.fajta === "TEST"
    ? raw.fajta
    : fajtaANevbol(raw.name);
  const width = szoritSzerelvenyMm(typeof raw.widthMm === "number" ? raw.widthMm : ALAP_MM[fajta].widthMm);
  const depth = szoritSzerelvenyMm(typeof raw.depthMm === "number" ? raw.depthMm : ALAP_MM[fajta].depthMm);
  const height = szoritSzerelvenyMm(typeof raw.heightMm === "number" ? raw.heightMm : ALAP_MM[fajta].heightMm);
  const rotation = typeof raw.rotationDeg === "number" && Number.isFinite(raw.rotationDeg) ? raw.rotationDeg : 0;
  if (width == null || depth == null || height == null) return null;
  const item: GepeszetSzerelveny = {
    id: raw.id,
    eszkozId: raw.eszkozId,
    name: raw.name.trim(),
    fajta,
    x: raw.x,
    y: raw.y,
    widthMm: width,
    depthMm: depth,
    heightMm: height,
    rotationDeg: rotation,
  };
  if (typeof raw.wallId === "string" && raw.wallId.trim() !== "") {
    item.wallId = raw.wallId;
    if (typeof raw.offsetMm === "number" && Number.isFinite(raw.offsetMm)) item.offsetMm = raw.offsetMm;
    if (raw.faceSide === 1 || raw.faceSide === -1) item.faceSide = raw.faceSide;
  }
  return item;
}

function ment(model: BuildingModel, lista: GepeszetSzerelveny[]): BuildingModel {
  return { ...model, szerelvenyek: lista.map((item) => ({ ...item })) };
}

function ujId(model: BuildingModel): string {
  const used = new Set((model.szerelvenyek ?? []).map((item) => item.id));
  let n = 1;
  while (used.has(`gs${n}`)) n += 1;
  return `gs${n}`;
}

function helyisegben(model: BuildingModel, x: number, y: number): boolean {
  return detectRooms(model).some((room) => pointInPolygon(x, y, room.polygon));
}

function kotott(
  model: BuildingModel,
  wallId: string,
  x: number,
  y: number,
): { offsetMm: number; faceSide: 1 | -1 } | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const half = Math.max(0, wall.thicknessMm) / 2;
  let best: { distance: number; offsetMm: number; faceSide: 1 | -1 } | null = null;
  for (const segment of segments) {
    if (segment.lengthMm <= 1e-6) continue;
    const ux = (segment.bx - segment.ax) / segment.lengthMm;
    const uy = (segment.by - segment.ay) / segment.lengthMm;
    const nx = -uy;
    const ny = ux;
    for (const faceSide of [1, -1] as const) {
      const hit = closest(
        x,
        y,
        segment.ax + nx * faceSide * half,
        segment.ay + ny * faceSide * half,
        segment.bx + nx * faceSide * half,
        segment.by + ny * faceSide * half,
      );
      if (!best || hit.distance < best.distance - 1e-6) {
        best = { distance: hit.distance, offsetMm: segment.startMm + hit.t * segment.lengthMm, faceSide };
      }
    }
  }
  return best;
}

function poseAFalon(
  model: BuildingModel,
  wallId: string,
  offsetMm: number,
  faceSide: 1 | -1,
  depthMm: number,
): { x: number; y: number; rotationDeg: number } | null {
  const frame = keret(model, wallId, offsetMm, faceSide);
  if (!frame) return null;
  const inset = Math.max(0, depthMm) / 2;
  return {
    x: frame.fx + frame.ix * inset,
    y: frame.fy + frame.iy * inset,
    rotationDeg: depthRotation(frame.ix, frame.iy),
  };
}

function keret(
  model: BuildingModel,
  wallId: string,
  offsetMm: number,
  faceSide: 1 | -1,
): { fx: number; fy: number; ix: number; iy: number } | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall || !Number.isFinite(offsetMm)) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const length = wallLengthMm(model, wall);
  const offset = Math.min(Math.max(0, offsetMm), length);
  let segment = segments[segments.length - 1];
  for (const candidate of segments) {
    if (offset <= candidate.startMm + candidate.lengthMm + 1e-6) {
      segment = candidate;
      break;
    }
  }
  if (segment.lengthMm <= 1e-6) return null;
  const t = Math.min(1, Math.max(0, (offset - segment.startMm) / segment.lengthMm));
  const ux = (segment.bx - segment.ax) / segment.lengthMm;
  const uy = (segment.by - segment.ay) / segment.lengthMm;
  const ix = -uy * faceSide;
  const iy = ux * faceSide;
  const half = Math.max(0, wall.thicknessMm) / 2;
  return {
    fx: segment.ax + ux * segment.lengthMm * t + ix * half,
    fy: segment.ay + uy * segment.lengthMm * t + iy * half,
    ix,
    iy,
  };
}

function depthRotation(dx: number, dy: number): number {
  const wrapped = ((Math.atan2(-dx, dy) * (180 / Math.PI)) % 360 + 360) % 360;
  return wrapped === 0 ? 0 : wrapped;
}

function szabadKozep(
  model: BuildingModel,
  wallId: string,
  desiredMm: number,
  widthMm: number,
  ignoreId: string,
  extra: readonly Sav[],
): number | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return null;
  const length = wallLengthMm(model, wall);
  if (!(length > 0)) return null;
  const half = Math.max(0, widthMm) / 2;
  const min = length <= half * 2 ? length / 2 : half;
  const max = length <= half * 2 ? length / 2 : length - half;
  const desired = Math.min(max, Math.max(min, desiredMm));
  const blocks = akadaly(model, wallId, [], ignoreId, extra);
  const blocked = (value: number) => utkozik(value, half, blocks);
  if (!blocked(desired)) return desired;
  const steps = Math.ceil(max - min);
  for (let step = 1; step <= steps; step += 1) {
    const left = desired - step;
    const right = desired + step;
    if (left >= min - 1e-6 && !blocked(left)) return left;
    if (right <= max + 1e-6 && !blocked(right)) return right;
  }
  return null;
}

function megall(
  model: BuildingModel,
  wall: Wall,
  current: number,
  desired: number,
  widthMm: number,
  blocks: readonly Sav[],
): number {
  const length = wallLengthMm(model, wall);
  const half = Math.max(0, widthMm) / 2;
  const min = length <= half * 2 ? length / 2 : half;
  const max = length <= half * 2 ? length / 2 : length - half;
  const goal = Math.min(max, Math.max(min, desired));
  if (Math.abs(goal - current) <= 1e-6) return current;
  const toward = goal > current ? 1 : -1;
  let limit = goal;
  for (const block of blocks) {
    if (block.wallId !== wall.id) continue;
    const near = block.start - half;
    const far = block.end + half;
    if (!(far > near)) continue;
    if (toward > 0) {
      if (current < near - 1e-3 && limit > near) limit = near;
    } else if (current > far + 1e-3 && limit < far) {
      limit = far;
    }
  }
  return Math.min(max, Math.max(min, limit));
}

function utkozik(center: number, half: number, blocks: readonly Sav[]): boolean {
  const start = center - half;
  const end = center + half;
  return blocks.some((block) => start < block.end - 1e-3 && block.start < end - 1e-3);
}

function akadaly(
  model: BuildingModel,
  wallId: string,
  items: readonly FalTest[],
  ignoreId: string,
  extra: readonly Sav[] = [],
): Sav[] {
  const blocks: Sav[] = extra.filter((sav) => sav.wallId === wallId);
  for (const opening of model.openings) {
    if (opening.wallId !== wallId) continue;
    blocks.push({ wallId, start: opening.offsetMm, end: opening.offsetMm + opening.widthMm });
  }
  for (const device of model.electrical) {
    if (device.wallId !== wallId || device.offsetMm == null || device.ceiling) continue;
    const half = szerelvenyHosszMm(device.kind) / 2;
    blocks.push({ wallId, start: device.offsetMm - half, end: device.offsetMm + half });
  }
  for (const item of items) {
    if (item.id === ignoreId || item.wallId !== wallId || item.offsetMm == null) continue;
    const half = Math.max(0, item.widthMm) / 2;
    blocks.push({ wallId, start: item.offsetMm - half, end: item.offsetMm + half });
  }
  for (const butor of model.butorok ?? []) {
    if (butor.id === ignoreId || butor.wallId !== wallId || butor.offsetMm == null) continue;
    if (items.some((item) => item.id === butor.id)) continue;
    const half = Math.max(0, butor.widthMm) / 2;
    blocks.push({ wallId, start: butor.offsetMm - half, end: butor.offsetMm + half });
  }
  for (const szerelveny of model.szerelvenyek ?? []) {
    if (szerelveny.id === ignoreId || szerelveny.wallId !== wallId || szerelveny.offsetMm == null) continue;
    if (items.some((item) => item.id === szerelveny.id)) continue;
    const half = Math.max(0, szerelveny.widthMm) / 2;
    blocks.push({ wallId, start: szerelveny.offsetMm - half, end: szerelveny.offsetMm + half });
  }
  return blocks;
}

function savok(model: BuildingModel, items: readonly FalTest[], ignoreId: string): Sav[] {
  const blocks: Sav[] = [];
  for (const item of items) {
    if (item.id === ignoreId || !item.wallId || item.offsetMm == null) continue;
    const half = Math.max(0, item.widthMm) / 2;
    blocks.push({ wallId: item.wallId, start: item.offsetMm - half, end: item.offsetMm + half });
  }
  void model;
  return blocks;
}

function padlon<T extends FalTest>(model: BuildingModel, item: T, dx: number, dy: number): T {
  const moved = moveButor(item, dx, dy);
  const rooms = detectRooms(model);
  const room = rooms.find((candidate) => pointInPolygon(item.x, item.y, candidate.polygon));
  if (!room) return moved;
  if (pointInPolygon(moved.x, moved.y, room.polygon)) return moved;
  let lo = 0;
  let hi = 1;
  for (let step = 0; step < 24; step += 1) {
    const mid = (lo + hi) / 2;
    const x = item.x + (moved.x - item.x) * mid;
    const y = item.y + (moved.y - item.y) * mid;
    if (pointInPolygon(x, y, room.polygon)) lo = mid;
    else hi = mid;
  }
  return { ...item, x: item.x + (moved.x - item.x) * lo, y: item.y + (moved.y - item.y) * lo };
}

function alongWall(model: BuildingModel, wall: Wall, offsetMm: number, dx: number, dy: number): number {
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return 0;
  let segment = segments[segments.length - 1];
  for (const candidate of segments) {
    if (offsetMm <= candidate.startMm + candidate.lengthMm + 1e-6) {
      segment = candidate;
      break;
    }
  }
  if (segment.lengthMm <= 1e-6) return 0;
  const ux = (segment.bx - segment.ax) / segment.lengthMm;
  const uy = (segment.by - segment.ay) / segment.lengthMm;
  return dx * ux + dy * uy;
}

function closest(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { t: number; distance: number } {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) return { t: 0, distance: Math.hypot(px - x1, py - y1) };
  let t = ((px - x1) * dx + (py - y1) * dy) / len2;
  if (t < 0) t = 0;
  else if (t > 1) t = 1;
  const x = x1 + t * dx;
  const y = y1 + t * dy;
  return { t, distance: Math.hypot(px - x, py - y) };
}

function fold(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}
