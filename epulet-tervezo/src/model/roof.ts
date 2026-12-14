import type { BuildingModel, Roof, Room } from "./types";

export interface PlanRect {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

/** Empty roomIds means every detected room. Unknown ids do not fall back to all rooms. */
export function roomsForRoof(rooms: readonly Room[], roomIds: readonly string[] | undefined): Room[] {
  if (!roomIds || roomIds.length === 0) return [...rooms];
  const wanted = new Set(roomIds);
  return rooms.filter((room) => wanted.has(room.id));
}

/**
 * Axis-aligned bounds of the room polygons, expanded by `eaveMm` on every side.
 * The rectangle is the wall-centreline polygon, not the outer face of the wall.
 */
export function roofPlanRect(rooms: readonly Room[], eaveMm: number): PlanRect | null {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const room of rooms) {
    for (const point of room.polygon) {
      minX = Math.min(minX, point.x);
      minY = Math.min(minY, point.y);
      maxX = Math.max(maxX, point.x);
      maxY = Math.max(maxY, point.y);
    }
  }
  if (!Number.isFinite(minX)) return null;
  const eave = Number.isFinite(eaveMm) && eaveMm > 0 ? eaveMm : 0;
  return { minX: minX - eave, minY: minY - eave, maxX: maxX + eave, maxY: maxY + eave };
}

/**
 * Plan area before the slope factor.
 * No overhang: sum of the selected room floor areas (an L stays an L).
 * Overhang: the expanded plan rectangle, so the eaves are one simple slab.
 */
export function roofFootprintM2(rooms: readonly Room[], eaveMm: number): number {
  if (rooms.length === 0) return 0;
  const eave = Number.isFinite(eaveMm) && eaveMm > 0 ? eaveMm : 0;
  if (eave === 0) return rooms.reduce((sum, room) => sum + room.areaM2, 0);
  const rect = roofPlanRect(rooms, eave);
  if (!rect) return 0;
  const widthMm = rect.maxX - rect.minX;
  const depthMm = rect.maxY - rect.minY;
  if (widthMm <= 0 || depthMm <= 0) return 0;
  return (widthMm * depthMm) / 1_000_000;
}

/**
 * LAPOS, and NYEREG with no positive pitch, is the footprint.
 * NYEREG divides by cos(atan(pitchPermille / 1000)): 300‰ on 12 m² is 12 / cos(atan(0.3)).
 */
export function roofAreaM2(kind: Roof["kind"], pitchPermille: number, footprintM2: number): number {
  if (!(footprintM2 > 0)) return 0;
  if (kind !== "NYEREG") return footprintM2;
  const slope = pitchPermille / 1000;
  if (!(slope > 0)) return footprintM2;
  const cos = Math.cos(Math.atan(slope));
  if (!(cos > 1e-9)) return footprintM2;
  return footprintM2 / cos;
}

export function roofSurfaceM2(rooms: readonly Room[], roof: Roof): number {
  const selected = roomsForRoof(rooms, roof.roomIds);
  return roofAreaM2(roof.kind, roof.pitchPermille, roofFootprintM2(selected, roof.eaveMm));
}

/** Top of the tallest wall around the rooms, where the roof solid starts. */
export function roofBaseMm(model: BuildingModel, rooms: readonly Room[]): number {
  let top = 0;
  for (const room of rooms) {
    top = Math.max(top, room.heightMm);
    for (const wallId of room.wallIds) {
      const height = model.walls.find((wall) => wall.id === wallId)?.heightMm;
      if (typeof height === "number") top = Math.max(top, height);
    }
  }
  return top > 0 ? top : 2700;
}
