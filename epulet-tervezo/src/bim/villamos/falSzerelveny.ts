import { wallLengthMm, wallSegments } from "../../model/geometry";
import type { BuildingModel, ElectricalDevice, Point, Wall } from "../../model/types";
import type { ElectricalKind } from "./villamos";

/** Mounting height from the floor when the device name does not say otherwise. */
export const DUGALJ_MAGASSAG_MM = 300;
export const KAPCSZO_MAGASSAG_MM = 1100;
export const FALI_LAMPA_MAGASSAG_MM = 2000;
export const SZEKRENY_MAGASSAG_MM = 1400;
export const KOTODOBOZ_MAGASSAG_MM = 300;

/** Along-wall body. The symbol stops before the wall end and before an opening. */
export function szerelvenyHosszMm(kind: ElectricalKind): number {
  if (kind === "SZEKRENY") return 360;
  if (kind === "LAMPA") return 160;
  return 80;
}

export function alapMagassagMm(kind: ElectricalKind): number {
  switch (kind) {
    case "DUGALJ":
      return DUGALJ_MAGASSAG_MM;
    case "KAPCSZO":
      return KAPCSZO_MAGASSAG_MM;
    case "LAMPA":
      return FALI_LAMPA_MAGASSAG_MM;
    case "SZEKRENY":
      return SZEKRENY_MAGASSAG_MM;
    case "KOTODOBOZ":
      return KOTODOBOZ_MAGASSAG_MM;
    default: {
      const unknown: never = kind;
      return unknown;
    }
  }
}

/** Millimetres written in the catalog name. Anything else is not a height. */
export function magassagANevbol(name: string | null | undefined): number | null {
  if (!name) return null;
  const match = name.match(/(\d+(?:[.,]\d+)?)\s*mm\b/i);
  if (!match) return null;
  const value = Number(match[1].replace(",", "."));
  return Number.isFinite(value) && value >= 0 ? value : null;
}

/**
 * Height from the floor, clamped to 0 … clear height.
 * A ceiling lamp uses the clear height. A name with millimetres wins over the kind default.
 */
export function szerelesiMagassagMm(
  kind: ElectricalKind,
  name: string | null | undefined,
  belmagassagMm: number,
  ceiling: boolean,
): number {
  const max = Number.isFinite(belmagassagMm) && belmagassagMm > 0 ? belmagassagMm : 2700;
  if (ceiling) return max;
  const said = magassagANevbol(name);
  const raw = said ?? alapMagassagMm(kind);
  if (raw < 0) return 0;
  if (raw > max) return max;
  return raw;
}

export function szoritMagassagMm(value: number, belmagassagMm: number): number | null {
  if (!Number.isFinite(value)) return null;
  const max = Number.isFinite(belmagassagMm) && belmagassagMm > 0 ? belmagassagMm : 2700;
  if (value < 0) return 0;
  if (value > max) return max;
  return value;
}

export interface FalKotes {
  wallId: string;
  offsetMm: number;
  faceSide: 1 | -1;
  x: number;
  y: number;
}

/** The face point's distance from the wall start, and which side of the centreline it sits on. */
export function falKotes(model: BuildingModel, wallId: string, x: number, y: number): FalKotes | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall || !Number.isFinite(x) || !Number.isFinite(y)) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const half = Math.max(0, wall.thicknessMm) / 2;
  let best: { distance: number; offsetMm: number; faceSide: 1 | -1; x: number; y: number } | null = null;
  for (const segment of segments) {
    if (segment.lengthMm <= 1e-6) continue;
    const ux = (segment.bx - segment.ax) / segment.lengthMm;
    const uy = (segment.by - segment.ay) / segment.lengthMm;
    const nx = -uy;
    const ny = ux;
    for (const faceSide of [1, -1] as const) {
      const ax = segment.ax + nx * faceSide * half;
      const ay = segment.ay + ny * faceSide * half;
      const bx = segment.bx + nx * faceSide * half;
      const by = segment.by + ny * faceSide * half;
      const hit = closestOnSegment(x, y, ax, ay, bx, by);
      if (!best || hit.distance < best.distance - 1e-6) {
        best = {
          distance: hit.distance,
          offsetMm: segment.startMm + hit.t * segment.lengthMm,
          faceSide,
          x: hit.x,
          y: hit.y,
        };
      }
    }
  }
  if (!best) return null;
  return { wallId, offsetMm: best.offsetMm, faceSide: best.faceSide, x: best.x, y: best.y };
}

export function pontAFalon(
  model: BuildingModel,
  wallId: string,
  offsetMm: number,
  faceSide: 1 | -1,
): Point | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall || !Number.isFinite(offsetMm)) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const length = segments.reduce((sum, segment) => sum + segment.lengthMm, 0);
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
  const half = Math.max(0, wall.thicknessMm) / 2;
  return {
    x: segment.ax + ux * segment.lengthMm * t + (-uy) * faceSide * half,
    y: segment.ay + uy * segment.lengthMm * t + ux * faceSide * half,
  };
}

/**
 * The wall translation carries every symbol tied to that wall.
 * A ceiling lamp, and a symbol with no wall, stays where it is.
 * Returns null when nothing on those walls moves.
 */
export function viszFalSzerelveny(
  devices: readonly ElectricalDevice[],
  wallIds: ReadonlySet<string>,
  dx: number,
  dy: number,
): ElectricalDevice[] | null {
  if (wallIds.size === 0 || !Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return null;
  let changed = false;
  const next = devices.map((device) => {
    if (device.ceiling || !device.wallId || !wallIds.has(device.wallId)) return device;
    changed = true;
    return { ...device, x: device.x + dx, y: device.y + dy };
  });
  return changed ? next : null;
}

/**
 * Slides a selected wall fixture along its own face. A selected symbol with
 * no wall, and a selected ceiling lamp, shifts in plan. A symbol whose wall
 * is already moving is left to {@link viszFalSzerelveny}, so it is not shifted
 * twice. The wall fixture stops at the wall ends and before an opening.
 * Returns null when nothing moves.
 */
export function mozgatSzerelvenyek(
  model: BuildingModel,
  ids: ReadonlySet<string>,
  dx: number,
  dy: number,
  movedWallIds: ReadonlySet<string> = new Set(),
): ElectricalDevice[] | null {
  if (ids.size === 0 || !Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return null;
  const working = model.electrical.map((device) => ({ ...device }));
  const sliding = working.filter((device) => (
    ids.has(device.id) && !!device.wallId && !device.ceiling && !movedWallIds.has(device.wallId)
  ));
  const loose = working.filter((device) => ids.has(device.id) && (!device.wallId || !!device.ceiling));
  let changed = false;
  for (const device of loose) {
    device.x += dx;
    device.y += dy;
    changed = true;
  }
  const byWall = new Map<string, ElectricalDevice[]>();
  for (const device of sliding) {
    const wallId = device.wallId;
    if (!wallId) continue;
    const list = byWall.get(wallId);
    if (list) list.push(device);
    else byWall.set(wallId, [device]);
  }
  for (const [wallId, group] of byWall) {
    const wall = model.walls.find((item) => item.id === wallId);
    if (!wall) continue;
    const sign = group.reduce((sum, device) => sum + alongWall(model, wall, device.offsetMm ?? 0, dx, dy), 0);
    group.sort((a, b) => (sign >= 0 ? (b.offsetMm ?? 0) - (a.offsetMm ?? 0) : (a.offsetMm ?? 0) - (b.offsetMm ?? 0)));
    for (const device of group) {
      const current = device.offsetMm ?? falKotes(model, wallId, device.x, device.y)?.offsetMm ?? 0;
      const along = alongWall(model, wall, current, dx, dy);
      if (Math.abs(along) <= 1e-6) continue;
      const faceSide = device.faceSide ?? falKotes(model, wallId, device.x, device.y)?.faceSide ?? 1;
      const nextOffset = megallOffset(model, working, device, current, current + along);
      if (Math.abs(nextOffset - current) <= 1e-4) continue;
      const point = pontAFalon(model, wallId, nextOffset, faceSide);
      if (!point) continue;
      device.offsetMm = nextOffset;
      device.faceSide = faceSide;
      device.x = point.x;
      device.y = point.y;
      changed = true;
    }
  }
  return changed ? working : null;
}

/** Nearest centre that keeps the body on the wall and clear of openings and fixtures. */
export function szabadOffsetMm(
  model: BuildingModel,
  wallId: string,
  desiredMm: number,
  kind: ElectricalKind,
  ignoreId?: string,
): number | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return null;
  const length = wallLengthMm(model, wall);
  if (!(length > 0)) return null;
  const half = szerelvenyHosszMm(kind) / 2;
  const min = length <= half * 2 ? length / 2 : half;
  const max = length <= half * 2 ? length / 2 : length - half;
  const desired = Math.min(max, Math.max(min, desiredMm));
  const blocked = (value: number) => utkozik(model, wallId, value, kind, ignoreId);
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

function megallOffset(
  model: BuildingModel,
  devices: readonly ElectricalDevice[],
  device: ElectricalDevice,
  current: number,
  desired: number,
): number {
  const wallId = device.wallId;
  if (!wallId) return current;
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return current;
  const length = wallLengthMm(model, wall);
  const half = szerelvenyHosszMm(device.kind) / 2;
  const min = length <= half * 2 ? length / 2 : half;
  const max = length <= half * 2 ? length / 2 : length - half;
  const goal = Math.min(max, Math.max(min, desired));
  if (Math.abs(goal - current) <= 1e-6) return current;
  if (utkozikEszkozok(model, devices, device, current)) return current;
  const toward = goal > current ? 1 : -1;
  let limit = goal;
  const consider = (obsStart: number, obsEnd: number) => {
    const near = obsStart - half + 1e-3;
    const far = obsEnd + half - 1e-3;
    if (!(far > near)) return;
    if (toward > 0) {
      if (current < near && limit > near) limit = near;
    } else if (current > far && limit < far) {
      limit = far;
    }
  };
  for (const opening of model.openings) {
    if (opening.wallId !== wallId) continue;
    consider(opening.offsetMm, opening.offsetMm + opening.widthMm);
  }
  for (const other of devices) {
    if (other.id === device.id || other.wallId !== wallId || other.offsetMm == null) continue;
    const otherHalf = szerelvenyHosszMm(other.kind) / 2;
    consider(other.offsetMm - otherHalf, other.offsetMm + otherHalf);
  }
  return Math.min(max, Math.max(min, limit));
}

function utkozik(
  model: BuildingModel,
  wallId: string,
  center: number,
  kind: ElectricalKind,
  ignoreId?: string,
): boolean {
  const half = szerelvenyHosszMm(kind) / 2;
  const start = center - half;
  const end = center + half;
  for (const opening of model.openings) {
    if (opening.wallId !== wallId) continue;
    if (start < opening.offsetMm + opening.widthMm - 1e-3 && opening.offsetMm < end - 1e-3) return true;
  }
  for (const other of model.electrical) {
    if (other.id === ignoreId || other.wallId !== wallId || other.offsetMm == null) continue;
    const otherHalf = szerelvenyHosszMm(other.kind) / 2;
    if (start < other.offsetMm + otherHalf - 1e-3 && other.offsetMm - otherHalf < end - 1e-3) return true;
  }
  return false;
}

function utkozikEszkozok(
  model: BuildingModel,
  devices: readonly ElectricalDevice[],
  device: ElectricalDevice,
  center: number,
): boolean {
  const wallId = device.wallId;
  if (!wallId) return false;
  const half = szerelvenyHosszMm(device.kind) / 2;
  const start = center - half;
  const end = center + half;
  for (const opening of model.openings) {
    if (opening.wallId !== wallId) continue;
    if (start < opening.offsetMm + opening.widthMm - 1e-3 && opening.offsetMm < end - 1e-3) return true;
  }
  for (const other of devices) {
    if (other.id === device.id || other.wallId !== wallId || other.offsetMm == null) continue;
    const otherHalf = szerelvenyHosszMm(other.kind) / 2;
    if (start < other.offsetMm + otherHalf - 1e-3 && other.offsetMm - otherHalf < end - 1e-3) return true;
  }
  return false;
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

function closestOnSegment(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { x: number; y: number; t: number; distance: number } {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) {
    return { x: x1, y: y1, t: 0, distance: Math.hypot(px - x1, py - y1) };
  }
  let t = ((px - x1) * dx + (py - y1) * dy) / len2;
  if (t < 0) t = 0;
  else if (t > 1) t = 1;
  const x = x1 + t * dx;
  const y = y1 + t * dy;
  return { x, y, t, distance: Math.hypot(px - x, py - y) };
}
