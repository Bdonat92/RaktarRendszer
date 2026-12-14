import { distancePointToSegment, nodeMap, pointInPolygon, segmentFootprint } from "./geometry";
import { roomAtPoint } from "./rooms";
import type { BuildingModel, Room } from "./types";

/** A fal középvonalától eddig, vagy a vastagság poligonján belül, a fal a találat. */
export const WALL_HIT_MM = 150;

export type PlanHit =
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
