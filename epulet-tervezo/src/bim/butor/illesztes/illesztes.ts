import { pointInPolygon, wallSegments } from "../../../model/geometry";
import { detectRooms } from "../../../model/rooms";
import type { BuildingModel, Room } from "../../../model/types";
import type { ButorTeglalap } from "../mozgatas";

/**
 * A hátél közepe eddig (mm) húzódik a legközelebbi belső falsíkra.
 * A belső sík a középvonal, fél vastagsággal a helyiség felé tolva.
 */
export const BUTOR_ILLESZTES_MM = 300;

const TIE_MM = 1e-4;
const LIMIT_EPS_MM = 1e-6;

interface FaceHit {
  x: number;
  y: number;
  distanceMm: number;
  wallId: string;
  segmentIndex: number;
  /** A középvonaltól a belső sík felé mutató egységvektor. */
  dx: number;
  dy: number;
}

/**
 * A bútor hátélét (helyi −Y, a középpont mögött depth/2-vel) a legközelebbi
 * belső falsíkra illeszti, ha a hátél közepe 300 mm-en belül van.
 * Az (x, y) a téglalap középpontja marad. A rotationDeg úgy áll, hogy a
 * mélységtengely (helyi +Y) a faltól a helyiség felé nézzen.
 * `snap: false` mellett a bútor változatlanul, ugyanaz az objektum jön vissza.
 * A szélesség, a mélység és a többi mező nem változik.
 */
export function illesztButor<T extends ButorTeglalap>(
  model: BuildingModel,
  butor: T,
  options?: { snap?: boolean },
): T {
  if (options?.snap === false) return butor;
  const back = backMidpoint(butor);
  if (!back) return butor;
  const hit = nearestInnerFace(model, back.x, back.y);
  if (!hit) return butor;

  const rotationDeg = depthRotationDeg(hit.dx, hit.dy);
  const half = butor.depthMm / 2;
  const x = hit.x + hit.dx * half;
  const y = hit.y + hit.dy * half;
  if (samePose(butor, x, y, rotationDeg)) return butor;
  return { ...butor, x, y, rotationDeg };
}

function backMidpoint(butor: ButorTeglalap): { x: number; y: number } | null {
  if (!Number.isFinite(butor.x) || !Number.isFinite(butor.y) || !Number.isFinite(butor.rotationDeg)) return null;
  if (!(butor.depthMm > 0)) return null;
  const rad = (butor.rotationDeg * Math.PI) / 180;
  const lx = -Math.sin(rad);
  const ly = Math.cos(rad);
  const half = butor.depthMm / 2;
  return { x: butor.x - lx * half, y: butor.y - ly * half };
}

/** Helyi +Y egybeesik (dx, dy)-nal: (−sin θ, cos θ) = (dx, dy). */
function depthRotationDeg(dx: number, dy: number): number {
  return wrapDeg(Math.atan2(-dx, dy) * (180 / Math.PI));
}

function nearestInnerFace(model: BuildingModel, x: number, y: number): FaceHit | null {
  const rooms = detectRooms(model);
  if (rooms.length === 0) return null;
  let best: FaceHit | null = null;
  for (const wall of model.walls) {
    if (!Number.isFinite(wall.thicknessMm) || !(wall.thicknessMm > 0)) continue;
    const half = wall.thicknessMm / 2;
    for (const segment of wallSegments(model, wall)) {
      const nx = -(segment.by - segment.ay) / segment.lengthMm;
      const ny = (segment.bx - segment.ax) / segment.lengthMm;
      for (const side of [1, -1] as const) {
        const ox = nx * side * half;
        const oy = ny * side * half;
        const midX = (segment.ax + segment.bx) / 2 + ox;
        const midY = (segment.ay + segment.by) / 2 + oy;
        if (!insideRoom(rooms, midX, midY)) continue;
        const foot = footOnSegment(
          x,
          y,
          segment.ax + ox,
          segment.ay + oy,
          segment.bx + ox,
          segment.by + oy,
        );
        if (!foot || foot.distanceMm > BUTOR_ILLESZTES_MM + LIMIT_EPS_MM) continue;
        const candidate: FaceHit = {
          x: foot.x,
          y: foot.y,
          distanceMm: foot.distanceMm,
          wallId: wall.id,
          segmentIndex: segment.index,
          dx: nx * side,
          dy: ny * side,
        };
        if (!best || preferFace(candidate, best)) best = candidate;
      }
    }
  }
  return best;
}

function insideRoom(rooms: readonly Room[], x: number, y: number): boolean {
  for (const room of rooms) {
    if (pointInPolygon(x, y, room.polygon)) return true;
  }
  return false;
}

function preferFace(next: FaceHit, current: FaceHit): boolean {
  const delta = next.distanceMm - current.distanceMm;
  if (delta < -TIE_MM) return true;
  if (delta > TIE_MM) return false;
  const wallOrder = next.wallId.localeCompare(current.wallId);
  if (wallOrder !== 0) return wallOrder < 0;
  if (next.segmentIndex !== current.segmentIndex) return next.segmentIndex < current.segmentIndex;
  return next.dx > current.dx || (next.dx === current.dx && next.dy > current.dy);
}

/** A vetület a szakaszon van; a falvégre eső, szakaszon kívüli pont nem sík. */
function footOnSegment(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { x: number; y: number; distanceMm: number } | null {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) return null;
  const t = ((px - x1) * dx + (py - y1) * dy) / len2;
  if (t < -LIMIT_EPS_MM || t > 1 + LIMIT_EPS_MM) return null;
  const clamped = t < 0 ? 0 : t > 1 ? 1 : t;
  const x = x1 + clamped * dx;
  const y = y1 + clamped * dy;
  return { x, y, distanceMm: Math.hypot(px - x, py - y) };
}

function samePose(butor: ButorTeglalap, x: number, y: number, rotationDeg: number): boolean {
  return Math.abs(butor.x - x) <= LIMIT_EPS_MM
    && Math.abs(butor.y - y) <= LIMIT_EPS_MM
    && Math.abs(wrapDeg(butor.rotationDeg) - rotationDeg) <= LIMIT_EPS_MM;
}

function wrapDeg(deg: number): number {
  const wrapped = ((deg % 360) + 360) % 360;
  return wrapped === 0 ? 0 : wrapped;
}
