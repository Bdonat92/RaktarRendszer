import { freshId } from "../../model/mutate";
import { openingFitsOnWall, segmentLength, signedAreaMm2, wallSegments } from "../../model/geometry";
import type { BuildingModel, Opening, Point, Room, Surface, Wall } from "../../model/types";

/** Finish stored on one room face. Drywall (SZARAZEPITES) is not a finish. */
export type FinishDiscipline = "FESTES" | "BURKOLAS";

export type FinishTarget =
  | { kind: "FAL"; wallId: string }
  | { kind: "PADLO" | "MENNYEZET" };

export interface FinishDevice {
  eszkozId: number | null;
  discipline: FinishDiscipline;
}

const POINT_EPS_MM = 1e-3;
const SPAN_EPS_MM = 0.5;

interface SegmentRef {
  wallId: string;
  halfMm: number;
  ax: number;
  ay: number;
  bx: number;
  by: number;
  lengthMm: number;
  startMm: number;
}

interface RoomEdge {
  ax: number;
  ay: number;
  bx: number;
  by: number;
  lengthMm: number;
  halfMm: number;
  wallId: string | null;
  /** Centreline position of the polygon start point along the matched wall. */
  alongStartMm: number | null;
  reversed: boolean;
}

interface OffsetLine {
  x: number;
  y: number;
  dx: number;
  dy: number;
}

interface InnerSpan {
  t0: number;
  t1: number;
  lengthMm: number;
}

/**
 * Clear internal area of one wall inside a detected room, in m².
 *
 * The room polygon is the wall centreline. Each edge is offset into the room
 * by half the thickness of that wall, so the measured length is the inner
 * face rather than the centreline. Openings are deducted only on the overlap
 * with that inner span, and only up to the room height.
 * A wall that does not bound the room contributes 0.
 */
export function innerFaceAreaM2(model: BuildingModel, room: Room, wallId: string): number {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall || !room.wallIds.includes(wallId) || room.polygon.length < 3) return 0;
  const heightMm = faceHeightMm(room, wall);
  if (heightMm <= 0) return 0;
  if (Math.abs(signedAreaMm2(room.polygon)) <= 1) return 0;

  const edges = bindRoomEdges(model, room);
  if (edges.length < 3) return 0;
  const ccw = signedAreaMm2(room.polygon) > 0;

  let grossMm2 = 0;
  const intervals: { startMm: number; endMm: number }[] = [];
  for (let i = 0; i < edges.length; i++) {
    const edge = edges[i];
    if (edge.wallId !== wallId || edge.alongStartMm === null || !(edge.lengthMm > SPAN_EPS_MM)) continue;
    const span = innerSpan(edges, i, ccw);
    if (!span) continue;
    grossMm2 += span.lengthMm * heightMm;
    const interval = spanOnWall(edge, span);
    if (interval) intervals.push(interval);
  }

  let cutMm2 = 0;
  for (const opening of model.openings) {
    if (opening.wallId !== wallId || !openingFitsOnWall(model, wall, opening)) continue;
    const verticalMm = verticalOverlapMm(opening, heightMm);
    if (verticalMm <= 0) continue;
    const openingStart = opening.offsetMm;
    const openingEnd = opening.offsetMm + opening.widthMm;
    for (const interval of intervals) {
      const overlap = Math.min(interval.endMm, openingEnd) - Math.max(interval.startMm, openingStart);
      if (overlap > 0) cutMm2 += overlap * verticalMm;
    }
  }

  return Math.max(0, grossMm2 - cutMm2) / 1_000_000;
}

/**
 * Assigns one finish device to a single wall face, the floor, or the ceiling.
 * Returns a new model. Every other face stays, including its device and discipline.
 * Painting or tiling the same face again replaces only that finish.
 */
export function assignFinish(
  model: BuildingModel,
  room: Room,
  target: FinishTarget,
  device: FinishDevice,
): BuildingModel {
  if (device.discipline !== "FESTES" && device.discipline !== "BURKOLAS") return model;
  if (device.eszkozId !== null && !Number.isFinite(device.eszkozId)) return model;
  const wallId = target.kind === "FAL" ? target.wallId : null;
  if (wallId !== null && !room.wallIds.includes(wallId)) return model;

  const onThisFace = (surface: Surface) =>
    surface.roomId === room.id &&
    surface.kind === target.kind &&
    surface.wallId === wallId &&
    (surface.discipline === "FESTES" || surface.discipline === "BURKOLAS");

  const previous = model.surfaces.find(onThisFace);
  const nextSurface: Surface = {
    id: previous?.id ?? freshId("s", model.surfaces.map((surface) => surface.id)),
    roomId: room.id,
    kind: target.kind,
    wallId,
    eszkozId: device.eszkozId,
    discipline: device.discipline,
  };

  let written = false;
  const surfaces: Surface[] = [];
  for (const surface of model.surfaces) {
    if (!onThisFace(surface)) {
      surfaces.push({ ...surface });
      continue;
    }
    if (!written) surfaces.push(nextSurface);
    written = true;
  }
  if (!written) surfaces.push(nextSurface);
  return { ...model, surfaces };
}

function faceHeightMm(room: Room, wall: Wall): number {
  if (!Number.isFinite(room.heightMm) || !Number.isFinite(wall.heightMm)) return 0;
  const heightMm = Math.min(room.heightMm, wall.heightMm);
  return heightMm > 0 ? heightMm : 0;
}

function verticalOverlapMm(opening: Opening, heightMm: number): number {
  const top = Math.min(heightMm, opening.sillMm + opening.heightMm);
  const bottom = Math.max(0, opening.sillMm);
  return top - bottom;
}

function bindRoomEdges(model: BuildingModel, room: Room): RoomEdge[] {
  const segments: SegmentRef[] = [];
  for (const wall of model.walls) {
    const halfMm = Number.isFinite(wall.thicknessMm) && wall.thicknessMm > 0 ? wall.thicknessMm / 2 : 0;
    for (const segment of wallSegments(model, wall)) {
      segments.push({
        wallId: wall.id,
        halfMm,
        ax: segment.ax,
        ay: segment.ay,
        bx: segment.bx,
        by: segment.by,
        lengthMm: segment.lengthMm,
        startMm: segment.startMm,
      });
    }
  }

  const edges: RoomEdge[] = [];
  for (let i = 0; i < room.polygon.length; i++) {
    const a = room.polygon[i];
    const b = room.polygon[(i + 1) % room.polygon.length];
    const lengthMm = segmentLength(a.x, a.y, b.x, b.y);
    const match = matchSegment(segments, room.wallIds, a, b);
    edges.push({
      ax: a.x,
      ay: a.y,
      bx: b.x,
      by: b.y,
      lengthMm,
      halfMm: match?.halfMm ?? 0,
      wallId: match?.wallId ?? null,
      alongStartMm: match ? (match.reversed ? match.startMm + match.lengthMm : match.startMm) : null,
      reversed: match?.reversed ?? false,
    });
  }
  return edges;
}

function matchSegment(
  segments: readonly SegmentRef[],
  wallIds: readonly string[],
  a: Point,
  b: Point,
): (SegmentRef & { reversed: boolean }) | null {
  let fallback: (SegmentRef & { reversed: boolean }) | null = null;
  for (const segment of segments) {
    const forward = near(segment.ax, segment.ay, a.x, a.y) && near(segment.bx, segment.by, b.x, b.y);
    const reversed = near(segment.ax, segment.ay, b.x, b.y) && near(segment.bx, segment.by, a.x, a.y);
    if (!forward && !reversed) continue;
    const hit = { ...segment, reversed };
    if (wallIds.includes(segment.wallId)) return hit;
    fallback = hit;
  }
  return fallback;
}

function innerSpan(edges: readonly RoomEdge[], index: number, ccw: boolean): InnerSpan | null {
  const edge = edges[index];
  const previous = edges[(index - 1 + edges.length) % edges.length];
  const next = edges[(index + 1) % edges.length];
  const line = offsetLine(edge, ccw);
  if (!line) return null;
  const t0 = intersectFraction(line, offsetLine(previous, ccw)) ?? 0;
  const t1 = intersectFraction(line, offsetLine(next, ccw)) ?? 1;
  if (!Number.isFinite(t0) || !Number.isFinite(t1) || !(t1 > t0)) return null;
  const lengthMm = (t1 - t0) * edge.lengthMm;
  if (lengthMm <= SPAN_EPS_MM) return null;
  return { t0, t1, lengthMm };
}

function offsetLine(edge: RoomEdge, ccw: boolean): OffsetLine | null {
  if (!(edge.lengthMm > 1e-6)) return null;
  const dx = edge.bx - edge.ax;
  const dy = edge.by - edge.ay;
  const nx = (ccw ? -dy : dy) / edge.lengthMm;
  const ny = (ccw ? dx : -dx) / edge.lengthMm;
  return {
    x: edge.ax + nx * edge.halfMm,
    y: edge.ay + ny * edge.halfMm,
    dx,
    dy,
  };
}

/** Fraction along `first` where the two offset lines meet. Null when they are parallel. */
function intersectFraction(first: OffsetLine | null, second: OffsetLine | null): number | null {
  if (!first || !second) return null;
  const cross = first.dx * second.dy - first.dy * second.dx;
  const scale = Math.hypot(first.dx, first.dy) * Math.hypot(second.dx, second.dy);
  if (!(scale > 0) || Math.abs(cross) <= 1e-9 * scale) return null;
  const ox = second.x - first.x;
  const oy = second.y - first.y;
  return (ox * second.dy - oy * second.dx) / cross;
}

function spanOnWall(edge: RoomEdge, span: InnerSpan): { startMm: number; endMm: number } | null {
  if (edge.alongStartMm === null) return null;
  const position = (t: number) =>
    edge.reversed ? edge.alongStartMm! - t * edge.lengthMm : edge.alongStartMm! + t * edge.lengthMm;
  const startMm = Math.min(position(span.t0), position(span.t1));
  const endMm = Math.max(position(span.t0), position(span.t1));
  if (endMm - startMm <= SPAN_EPS_MM) return null;
  return { startMm, endMm };
}

function near(ax: number, ay: number, bx: number, by: number): boolean {
  return Math.abs(ax - bx) <= POINT_EPS_MM && Math.abs(ay - by) <= POINT_EPS_MM;
}
