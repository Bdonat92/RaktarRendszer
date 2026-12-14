import { openingsOverlap, wallLengthMm, wallSegments, type WallSegment } from "../../model/geometry";
import type { BuildingModel, Opening, Point, Wall } from "../../model/types";

/** Same centreline slack as `openingFitsOnWall`: touching the wall end is still on the wall. */
const FIT_EPS_MM = 1e-3;

/** Equal perpendicular distances within this band count as a tie; the earlier station wins. */
const TIE_MM = 1e-6;

export const NYILAS_TULNYULIK = "A nyílás túlnyúlik a falon.";
export const NYILAS_ATFED = "A nyílás átfed egy meglévőt.";
export const NYILAS_NINCS_FAL = "Nincs ilyen fal.";

export type NyilasHiba = typeof NYILAS_TULNYULIK | typeof NYILAS_ATFED | typeof NYILAS_NINCS_FAL;

export type NyilasHelyEredmeny =
  | { ok: true; offsetMm: number }
  | { ok: false; error: NyilasHiba };

/**
 * Station in millimetres along the wall centreline, measured from the first node
 * in `wall.nodeIds`. The plan point is dropped onto the nearest segment; past
 * either end the station clamps to 0 or the wall length. Null when the wall has
 * no centreline. Distance from the wall is not a hit test.
 */
export function offsetAlongCenterline(model: BuildingModel, wall: Wall, point: Point): number | null {
  if (!Number.isFinite(point.x) || !Number.isFinite(point.y)) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  let bestOffset = 0;
  let bestDistance = Infinity;
  for (const segment of segments) {
    const hit = stationOnSegment(segment, point.x, point.y);
    const nearer = hit.distanceMm < bestDistance - TIE_MM;
    const tieEarlier = Math.abs(hit.distanceMm - bestDistance) <= TIE_MM && hit.offsetMm < bestOffset;
    if (nearer || tieEarlier) {
      bestDistance = hit.distanceMm;
      bestOffset = hit.offsetMm;
    }
  }
  return bestOffset;
}

/**
 * Moves `offsetMm` so the opening `[offset, offset + width]` lies on `[0, wallLength]`.
 * Touching either end is allowed. Null when the width is not positive or longer than
 * the wall by more than {@link FIT_EPS_MM}.
 */
export function clampOpeningOffset(offsetMm: number, widthMm: number, wallLengthMm: number): number | null {
  if (!Number.isFinite(offsetMm) || !Number.isFinite(widthMm) || !Number.isFinite(wallLengthMm)) return null;
  if (!(widthMm > 0) || !(wallLengthMm > 0)) return null;
  if (widthMm > wallLengthMm + FIT_EPS_MM) return null;
  const maxOffset = Math.max(0, wallLengthMm - widthMm);
  return Math.min(maxOffset, Math.max(0, offsetMm));
}

/**
 * First opening on the same wall whose centreline interval overlaps the candidate.
 * Touching endpoints is not an overlap (same rule as `openingsOverlap`). Openings on
 * other walls are ignored. The candidate's own id, and `ignoreId`, are skipped so a
 * move can be checked against the remaining openings.
 */
export function overlappingOpeningOnWall(
  candidate: Pick<Opening, "wallId" | "offsetMm" | "widthMm"> & { id?: string },
  openings: readonly Pick<Opening, "id" | "wallId" | "offsetMm" | "widthMm">[],
  ignoreId?: string,
): string | null {
  for (const other of openings) {
    if (other.wallId !== candidate.wallId) continue;
    if (candidate.id && other.id === candidate.id) continue;
    if (ignoreId && other.id === ignoreId) continue;
    if (openingsOverlap(candidate, other)) return other.id;
  }
  return null;
}

/**
 * Signed millimetres of a plan drag `(dx, dy)` along the wall tangent at `atOffsetMm`.
 * Positive follows `nodeIds`. At a vertex the outgoing segment is used; the far end
 * uses the last segment. Perpendicular motion is 0. An empty wall or a non-finite
 * delta yields 0.
 */
export function projectDragAlongWall(
  model: BuildingModel,
  wall: Wall,
  atOffsetMm: number,
  dx: number,
  dy: number,
): number {
  if (!Number.isFinite(dx) || !Number.isFinite(dy)) return 0;
  const segment = segmentAtOffset(wallSegments(model, wall), atOffsetMm);
  if (!segment || !(segment.lengthMm > 0)) return 0;
  const along = dx * (segment.bx - segment.ax) + dy * (segment.by - segment.ay);
  return along / segment.lengthMm;
}

/**
 * Places an opening so its start (`offsetMm`) is the plan point's centreline station,
 * then clamps it onto the wall and rejects a same-wall overlap. To centre the opening
 * on the cursor, subtract `widthMm / 2` from the station before `clampOpeningOffset`.
 */
export function placeOpeningAtPoint(
  model: BuildingModel,
  wall: Wall,
  point: Point,
  widthMm: number,
  openings: readonly Pick<Opening, "id" | "wallId" | "offsetMm" | "widthMm">[],
  ignoreId?: string,
): NyilasHelyEredmeny {
  const station = offsetAlongCenterline(model, wall, point);
  if (station == null) return { ok: false, error: NYILAS_NINCS_FAL };
  return acceptOffset(model, wall, station, widthMm, openings, ignoreId);
}

/**
 * Slides an existing opening by the plan drag. The tangent is taken at the opening's
 * centre, the new start is clamped onto the wall, and an overlap with another opening
 * on this wall is rejected.
 */
export function dragOpeningAlongWall(
  model: BuildingModel,
  wall: Wall,
  opening: Pick<Opening, "id" | "wallId" | "offsetMm" | "widthMm">,
  dx: number,
  dy: number,
  openings: readonly Pick<Opening, "id" | "wallId" | "offsetMm" | "widthMm">[],
): NyilasHelyEredmeny {
  if (opening.wallId !== wall.id) return { ok: false, error: NYILAS_NINCS_FAL };
  if (wallSegments(model, wall).length === 0) return { ok: false, error: NYILAS_NINCS_FAL };
  const along = projectDragAlongWall(model, wall, opening.offsetMm + opening.widthMm / 2, dx, dy);
  return acceptOffset(model, wall, opening.offsetMm + along, opening.widthMm, openings, opening.id);
}

function acceptOffset(
  model: BuildingModel,
  wall: Wall,
  offsetMm: number,
  widthMm: number,
  openings: readonly Pick<Opening, "id" | "wallId" | "offsetMm" | "widthMm">[],
  ignoreId?: string,
): NyilasHelyEredmeny {
  const clamped = clampOpeningOffset(offsetMm, widthMm, wallLengthMm(model, wall));
  if (clamped == null) return { ok: false, error: NYILAS_TULNYULIK };
  const overlappingId = overlappingOpeningOnWall(
    { id: ignoreId, wallId: wall.id, offsetMm: clamped, widthMm },
    openings,
    ignoreId,
  );
  if (overlappingId) return { ok: false, error: NYILAS_ATFED };
  return { ok: true, offsetMm: clamped };
}

function stationOnSegment(segment: WallSegment, x: number, y: number): { offsetMm: number; distanceMm: number } {
  const dx = segment.bx - segment.ax;
  const dy = segment.by - segment.ay;
  const len2 = dx * dx + dy * dy;
  let t = 0;
  if (len2 > 1e-12) {
    t = ((x - segment.ax) * dx + (y - segment.ay) * dy) / len2;
    if (t < 0) t = 0;
    else if (t > 1) t = 1;
  }
  const footX = segment.ax + t * dx;
  const footY = segment.ay + t * dy;
  return {
    offsetMm: segment.startMm + t * segment.lengthMm,
    distanceMm: Math.hypot(x - footX, y - footY),
  };
}

function segmentAtOffset(segments: readonly WallSegment[], offsetMm: number): WallSegment | null {
  if (segments.length === 0) return null;
  const last = segments[segments.length - 1];
  const total = last.startMm + last.lengthMm;
  const raw = Number.isFinite(offsetMm) ? offsetMm : 0;
  const at = Math.min(total, Math.max(0, raw));
  for (let index = 0; index < segments.length - 1; index++) {
    const segment = segments[index];
    if (at < segment.startMm + segment.lengthMm - 1e-9) return segment;
  }
  return last;
}
