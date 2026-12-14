import { distancePointToSegment, nodeMap, pointInPolygon, segmentFootprint, wallSegments } from "./geometry";
import { roomAtPoint } from "./rooms";
import type { BuildingModel, Room } from "./types";

/** A fal középvonalától eddig, vagy a vastagság poligonján belül, a fal a találat. */
export const WALL_HIT_MM = 150;

export type PlanHit =
  | { kind: "wall"; id: string }
  | { kind: "room"; id: string }
  | null;

export type DragHit =
  | { kind: "opening"; id: string }
  | { kind: "electrical"; id: string }
  | { kind: "route"; id: string }
  | { kind: "wall"; id: string }
  | { kind: "room"; id: string }
  | null;

/**
 * Egy kattintás egy falat vagy egy helyiséget választ.
 * A fal akkor is egyedül jelölődik ki, ha csomópontot oszt a szomszéddal:
 * a közelebbi középvonal nyer. A helyiség belseje csak akkor terület, ha
 * egyik fal sem esik a találati sávba.
 */
export function selectAtPoint(
  model: BuildingModel,
  rooms: readonly Room[],
  x: number,
  y: number,
): PlanHit {
  const wallId = nearerWall(model, x, y);
  if (wallId) return { kind: "wall", id: wallId };
  const room = roomAtPoint(rooms, x, y);
  if (room) return { kind: "room", id: room.id };
  return null;
}

/**
 * Kijelölés húzáshoz. A nyílás a saját falán, a szerelvény a pontján,
 * a nyomvonal a vonalán fogható. A fal a középvonalon marad az erősebb találat,
 * ha a kattintás közelebb van hozzá, mint a nyomvonalhoz.
 */
export function hitPlan(
  model: BuildingModel,
  rooms: readonly Room[],
  x: number,
  y: number,
): DragHit {
  const openingId = openingAt(model, x, y);
  if (openingId) return { kind: "opening", id: openingId };
  const electricalId = nearestId(model.electrical.map((device) => ({ id: device.id, x: device.x, y: device.y })), x, y, 160);
  if (electricalId) return { kind: "electrical", id: electricalId };
  const wall = nearerWallDetail(model, x, y);
  const route = nearestRoute(model, x, y);
  if (route && (!wall || route.distanceMm + 20 < wall.distanceMm)) return { kind: "route", id: route.id };
  if (wall) return { kind: "wall", id: wall.id };
  const room = roomAtPoint(rooms, x, y);
  if (room) return { kind: "room", id: room.id };
  return null;
}

function openingAt(model: BuildingModel, x: number, y: number): string | null {
  let best: string | null = null;
  let bestDistance = Infinity;
  for (const opening of model.openings) {
    const wall = model.walls.find((item) => item.id === opening.wallId);
    if (!wall) continue;
    for (const segment of wallSegments(model, wall)) {
      const localStart = Math.max(opening.offsetMm, segment.startMm) - segment.startMm;
      const localEnd = Math.min(opening.offsetMm + opening.widthMm, segment.startMm + segment.lengthMm) - segment.startMm;
      if (localEnd - localStart <= 0.5) continue;
      const t0 = localStart / segment.lengthMm;
      const t1 = localEnd / segment.lengthMm;
      const footprint = segmentFootprint(
        segment.ax + (segment.bx - segment.ax) * t0,
        segment.ay + (segment.by - segment.ay) * t0,
        segment.ax + (segment.bx - segment.ax) * t1,
        segment.ay + (segment.by - segment.ay) * t1,
        wall.thicknessMm,
      );
      if (footprint.length < 3 || !pointInPolygon(x, y, footprint)) continue;
      const mid = (t0 + t1) / 2;
      const distance = Math.hypot(
        x - (segment.ax + (segment.bx - segment.ax) * mid),
        y - (segment.ay + (segment.by - segment.ay) * mid),
      );
      if (distance < bestDistance) {
        bestDistance = distance;
        best = opening.id;
      }
    }
  }
  return best;
}

function nearerWallDetail(model: BuildingModel, x: number, y: number): { id: string; distanceMm: number } | null {
  const id = nearerWall(model, x, y);
  if (!id) return null;
  const nodes = nodeMap(model);
  const wall = model.walls.find((item) => item.id === id);
  if (!wall) return null;
  let distanceMm = Infinity;
  for (let i = 1; i < wall.nodeIds.length; i++) {
    const a = nodes.get(wall.nodeIds[i - 1]);
    const b = nodes.get(wall.nodeIds[i]);
    if (!a || !b) continue;
    distanceMm = Math.min(distanceMm, distancePointToSegment(x, y, a.x, a.y, b.x, b.y));
  }
  return { id, distanceMm };
}

function nearestRoute(model: BuildingModel, x: number, y: number): { id: string; distanceMm: number } | null {
  let best: { id: string; distanceMm: number } | null = null;
  for (const route of model.routes) {
    for (let i = 1; i < route.points.length; i++) {
      const a = route.points[i - 1];
      const b = route.points[i];
      const distanceMm = distancePointToSegment(x, y, a.x, a.y, b.x, b.y);
      if (distanceMm <= 140 && (!best || distanceMm < best.distanceMm)) best = { id: route.id, distanceMm };
    }
  }
  return best;
}

function nearestId(points: readonly { id: string; x: number; y: number }[], x: number, y: number, limit: number): string | null {
  let best: string | null = null;
  let bestDistance = limit;
  for (const point of points) {
    const distance = Math.hypot(point.x - x, point.y - y);
    if (distance <= bestDistance) {
      bestDistance = distance;
      best = point.id;
    }
  }
  return best;
}

function nearerWall(model: BuildingModel, x: number, y: number): string | null {
  const nodes = nodeMap(model);
  let bestId: string | null = null;
  let bestDistance = Infinity;
  for (const wall of model.walls) {
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const a = nodes.get(wall.nodeIds[i - 1]);
      const b = nodes.get(wall.nodeIds[i]);
      if (!a || !b) continue;
      const span = Math.hypot(b.x - a.x, b.y - a.y);
      if (span <= 1e-6) continue;
      const distance = distancePointToSegment(x, y, a.x, a.y, b.x, b.y);
      const footprint = segmentFootprint(a.x, a.y, b.x, b.y, wall.thicknessMm);
      const inside = footprint.length >= 3 && pointInPolygon(x, y, footprint);
      if (distance > WALL_HIT_MM && !inside) continue;
      const nearer = distance < bestDistance - 1e-6;
      const tie = Math.abs(distance - bestDistance) <= 1e-6 && (bestId === null || wall.id < bestId);
      if (nearer || tie) {
        bestDistance = distance;
        bestId = wall.id;
      }
    }
  }
  return bestId;
}
