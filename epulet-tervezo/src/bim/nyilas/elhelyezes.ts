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

/** A nyílás széle ennél keskenyebbre nem húzható. A fal végét ez nem lépi át. */
const NYILAS_MIN_SZELLESSEG_MM = 1;

export type NyilasSzel = "kezdet" | "veg";

export interface NyilasHuzas {
  model: BuildingModel;
  /** A fal vége vagy egy másik nyílás megállította a húzást. Különben null. */
  status: string | null;
}

/**
 * A nyílás egyik fal menti szélét húzza. A másik szél marad, a nyílás a falon marad,
 * és egy másik nyílásba nem lóg. A falon túllógó húzás a státuszban megáll.
 * Nem dob hibát: hiányzó falnál vagy nem véges eltolásnál a modell változatlan.
 */
export function huzNyilasSzel(
  model: BuildingModel,
  openingId: string,
  szel: NyilasSzel,
  dx: number,
  dy: number,
): NyilasHuzas {
  const valtozatlan = { model, status: null as string | null };
  if (!Number.isFinite(dx) || !Number.isFinite(dy)) return valtozatlan;
  const opening = model.openings.find((item) => item.id === openingId);
  if (!opening) return valtozatlan;
  const wall = model.walls.find((item) => item.id === opening.wallId);
  if (!wall || wallSegments(model, wall).length === 0) return { model, status: NYILAS_NINCS_FAL };

  const falHossz = wallLengthMm(model, wall);
  const kezdet = opening.offsetMm;
  const veg = opening.offsetMm + opening.widthMm;
  const along = projectDragAlongWall(model, wall, szel === "kezdet" ? kezdet : veg, dx, dy);
  const tobbi = model.openings.filter((item) => item.id !== opening.id && item.wallId === wall.id);

  let offset = kezdet;
  let width = opening.widthMm;
  let status: string | null = null;

  if (szel === "veg") {
    let cel = veg + along;
    let maxVeg = falHossz;
    let szomszed = false;
    for (const masik of tobbi) {
      if (masik.offsetMm + masik.widthMm <= kezdet + FIT_EPS_MM) continue;
      if (masik.offsetMm >= kezdet - FIT_EPS_MM && masik.offsetMm < maxVeg) {
        maxVeg = masik.offsetMm;
        szomszed = true;
      }
    }
    if (cel > maxVeg + FIT_EPS_MM) {
      status = szomszed ? NYILAS_ATFED : NYILAS_TULNYULIK;
      cel = maxVeg;
    }
    const minVeg = kezdet + NYILAS_MIN_SZELLESSEG_MM;
    if (cel < minVeg) cel = minVeg;
    offset = kezdet;
    width = cel - kezdet;
  } else {
    let cel = kezdet + along;
    let minKezdet = 0;
    let szomszed = false;
    for (const masik of tobbi) {
      const masikVeg = masik.offsetMm + masik.widthMm;
      if (masik.offsetMm >= veg - FIT_EPS_MM) continue;
      if (masikVeg <= veg + FIT_EPS_MM && masikVeg > minKezdet) {
        minKezdet = masikVeg;
        szomszed = true;
      }
    }
    if (cel < minKezdet - FIT_EPS_MM) {
      status = szomszed ? NYILAS_ATFED : NYILAS_TULNYULIK;
      cel = minKezdet;
    }
    const maxKezdet = veg - NYILAS_MIN_SZELLESSEG_MM;
    if (cel > maxKezdet) cel = maxKezdet;
    offset = cel;
    width = veg - cel;
  }

  const clamped = clampOpeningOffset(offset, width, falHossz);
  if (clamped == null) return { model, status: status ?? NYILAS_TULNYULIK };
  offset = clamped;
  if (overlappingOpeningOnWall(
    { id: opening.id, wallId: wall.id, offsetMm: offset, widthMm: width },
    model.openings,
    opening.id,
  )) {
    return { model, status: NYILAS_ATFED };
  }
  if (Math.abs(offset - opening.offsetMm) < 1e-4 && Math.abs(width - opening.widthMm) < 1e-4) {
    return { model, status };
  }
  return {
    model: {
      ...model,
      openings: model.openings.map((item) => (
        item.id === opening.id ? { ...item, offsetMm: offset, widthMm: width } : item
      )),
    },
    status,
  };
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
