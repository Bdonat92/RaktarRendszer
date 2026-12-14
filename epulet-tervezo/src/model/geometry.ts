import type { BuildingModel, Opening, Point, Wall } from "./types";

/** Quantities are stored in millimetres and reported to 2 decimal places. */
export function round2(value: number): number {
  if (!Number.isFinite(value)) return 0;
  return Math.round(value * 100 + Math.sign(value) * 1e-8) / 100;
}

export function segmentLength(x1: number, y1: number, x2: number, y2: number): number {
  const dx = x2 - x1;
  const dy = y2 - y1;
  if (dx === 0) return Math.abs(dy);
  if (dy === 0) return Math.abs(dx);
  return Math.hypot(dx, dy);
}

export function nodeMap(model: BuildingModel): Map<string, Point & { id: string }> {
  return new Map(model.nodes.map((node) => [node.id, node]));
}

export function wallLengthMm(model: BuildingModel, wall: Wall): number {
  const nodes = nodeMap(model);
  let length = 0;
  for (let i = 1; i < wall.nodeIds.length; i++) {
    const a = nodes.get(wall.nodeIds[i - 1]);
    const b = nodes.get(wall.nodeIds[i]);
    if (!a || !b) continue;
    length += segmentLength(a.x, a.y, b.x, b.y);
  }
  return length;
}

export function polylineLengthMm(points: readonly Point[]): number {
  let length = 0;
  for (let i = 1; i < points.length; i++) {
    length += segmentLength(points[i - 1].x, points[i - 1].y, points[i].x, points[i].y);
  }
  return length;
}

export interface WallSegment {
  wallId: string;
  index: number;
  fromId: string;
  toId: string;
  ax: number;
  ay: number;
  bx: number;
  by: number;
  lengthMm: number;
  startMm: number;
}

export function wallSegments(model: BuildingModel, wall: Wall): WallSegment[] {
  const nodes = nodeMap(model);
  const segments: WallSegment[] = [];
  let cursor = 0;
  for (let i = 1; i < wall.nodeIds.length; i++) {
    const fromId = wall.nodeIds[i - 1];
    const toId = wall.nodeIds[i];
    const a = nodes.get(fromId);
    const b = nodes.get(toId);
    if (!a || !b) continue;
    const lengthMm = segmentLength(a.x, a.y, b.x, b.y);
    if (lengthMm <= 1e-6) continue;
    segments.push({
      wallId: wall.id,
      index: i - 1,
      fromId,
      toId,
      ax: a.x,
      ay: a.y,
      bx: b.x,
      by: b.y,
      lengthMm,
      startMm: cursor,
    });
    cursor += lengthMm;
  }
  return segments;
}

/**
 * Opening must lie fully on the wall: along the centreline and within the
 * wall height (sill + height). Touching the end or the top is allowed.
 */
export function openingFitsOnWall(
  model: BuildingModel,
  wall: Wall,
  opening: Pick<Opening, "offsetMm" | "widthMm" | "heightMm" | "sillMm">,
): boolean {
  if (!(opening.widthMm > 0) || !(opening.heightMm > 0)) return false;
  if (opening.offsetMm < -1e-3 || opening.sillMm < -1e-3) return false;
  const length = wallLengthMm(model, wall);
  if (opening.offsetMm + opening.widthMm > length + 1e-3) return false;
  return opening.sillMm + opening.heightMm <= wall.heightMm + 1e-3;
}

export function openingsOverlap(a: Pick<Opening, "offsetMm" | "widthMm">, b: Pick<Opening, "offsetMm" | "widthMm">): boolean {
  const a1 = a.offsetMm;
  const a2 = a.offsetMm + a.widthMm;
  const b1 = b.offsetMm;
  const b2 = b.offsetMm + b.widthMm;
  return a1 < b2 - 1e-3 && b1 < a2 - 1e-3;
}

export function netWallAreaM2(model: BuildingModel, wall: Wall): number {
  const grossMm2 = wallLengthMm(model, wall) * wall.heightMm;
  let cutMm2 = 0;
  for (const opening of model.openings) {
    if (opening.wallId !== wall.id) continue;
    if (!openingFitsOnWall(model, wall, opening)) continue;
    cutMm2 += opening.widthMm * opening.heightMm;
  }
  return Math.max(0, (grossMm2 - cutMm2) / 1_000_000);
}

export function signedAreaMm2(polygon: readonly Point[]): number {
  let sum = 0;
  for (let i = 0; i < polygon.length; i++) {
    const a = polygon[i];
    const b = polygon[(i + 1) % polygon.length];
    sum += a.x * b.y - b.x * a.y;
  }
  return sum / 2;
}

export function pointInPolygon(x: number, y: number, polygon: readonly Point[]): boolean {
  let inside = false;
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const a = polygon[i];
    const b = polygon[j];
    const crosses = a.y > y !== b.y > y;
    if (!crosses) continue;
    const xAtY = ((b.x - a.x) * (y - a.y)) / (b.y - a.y) + a.x;
    if (x < xAtY) inside = !inside;
  }
  return inside;
}

export function distancePointToSegment(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): number {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) return Math.hypot(px - x1, py - y1);
  let t = ((px - x1) * dx + (py - y1) * dy) / len2;
  t = Math.max(0, Math.min(1, t));
  return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
}

export function segmentFootprint(
  x1: number,
  y1: number,
  x2: number,
  y2: number,
  thicknessMm: number,
): Point[] {
  const length = segmentLength(x1, y1, x2, y2);
  if (length <= 1e-6) return [];
  const nx = -(y2 - y1) / length;
  const ny = (x2 - x1) / length;
  const half = thicknessMm / 2;
  return [
    { x: x1 + nx * half, y: y1 + ny * half },
    { x: x2 + nx * half, y: y2 + ny * half },
    { x: x2 - nx * half, y: y2 - ny * half },
    { x: x1 - nx * half, y: y1 - ny * half },
  ];
}

export interface SnapResult {
  x: number;
  y: number;
  nodeId: string | null;
}

/** Grid is 100 mm. An existing node within 150 mm wins over the grid. */
export function snapWorld(
  model: BuildingModel,
  x: number,
  y: number,
  extra: readonly { x: number; y: number; nodeId: string | null }[] = [],
): SnapResult {
  let bestX = 0;
  let bestY = 0;
  let bestId: string | null = null;
  let bestD = Infinity;
  const candidates: { x: number; y: number; nodeId: string | null }[] = [
    ...model.nodes.map((node) => ({ x: node.x, y: node.y, nodeId: node.id })),
    ...extra,
  ];
  for (const candidate of candidates) {
    const d = Math.hypot(candidate.x - x, candidate.y - y);
    if (d <= 150 && d < bestD) {
      bestD = d;
      bestX = candidate.x;
      bestY = candidate.y;
      bestId = candidate.nodeId;
    }
  }
  if (bestD <= 150) return { x: bestX, y: bestY, nodeId: bestId };
  return {
    x: Math.round(x / 100) * 100,
    y: Math.round(y / 100) * 100,
    nodeId: null,
  };
}

export function nearestWall(
  model: BuildingModel,
  x: number,
  y: number,
  slackMm = 120,
): { id: string; distanceMm: number } | null {
  let best: { id: string; distanceMm: number } | null = null;
  const nodes = nodeMap(model);
  for (const wall of model.walls) {
    const threshold = wall.thicknessMm / 2 + slackMm;
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const a = nodes.get(wall.nodeIds[i - 1]);
      const b = nodes.get(wall.nodeIds[i]);
      if (!a || !b) continue;
      const distanceMm = distancePointToSegment(x, y, a.x, a.y, b.x, b.y);
      if (distanceMm <= threshold && (!best || distanceMm < best.distanceMm)) {
        best = { id: wall.id, distanceMm };
      }
    }
  }
  return best;
}

export interface BoxPiece {
  cx: number;
  cy: number;
  cz: number;
  lengthMm: number;
  thicknessMm: number;
  heightMm: number;
  /** Rotation around vertical Y so the piece's length follows the wall. */
  rotY: number;
  discipline: Wall["discipline"];
  wallId: string;
}

/**
 * Straight wall solids with a rectangular hole cut by splitting the wall
 * into the pieces beside, below and above each opening. This is the geometry
 * the 3D view extrudes; the plan view uses the same centreline and footprint.
 */
export function wallPieces(model: BuildingModel): BoxPiece[] {
  const pieces: BoxPiece[] = [];
  for (const wall of model.walls) {
    const segments = wallSegments(model, wall);
    const openings = model.openings
      .filter((opening) => opening.wallId === wall.id && openingFitsOnWall(model, wall, opening))
      .map((opening) => ({
        start: opening.offsetMm,
        end: opening.offsetMm + opening.widthMm,
        sill: Math.max(0, opening.sillMm),
        head: Math.max(0, opening.sillMm) + opening.heightMm,
      }))
      .sort((a, b) => a.start - b.start);

    for (const segment of segments) {
      const segEnd = segment.startMm + segment.lengthMm;
      const local = openings
        .map((opening) => ({
          start: Math.max(opening.start, segment.startMm) - segment.startMm,
          end: Math.min(opening.end, segEnd) - segment.startMm,
          sill: opening.sill,
          head: opening.head,
        }))
        .filter((opening) => opening.end - opening.start > 0.5)
        .sort((a, b) => a.start - b.start);

      let cursor = 0;
      const push = (d0: number, d1: number, z0: number, z1: number) => {
        const piece = pieceOnSegment(segment, d0, d1, z0, z1, wall.thicknessMm, wall.discipline, wall.id);
        if (piece) pieces.push(piece);
      };

      for (const opening of local) {
        const start = Math.max(opening.start, cursor);
        const end = opening.end;
        if (end <= cursor) continue;
        if (start > cursor + 0.5) push(cursor, start, 0, wall.heightMm);
        if (opening.sill > 0.5) push(start, end, 0, Math.min(opening.sill, wall.heightMm));
        if (opening.head < wall.heightMm - 0.5) {
          push(start, end, Math.min(opening.head, wall.heightMm), wall.heightMm);
        }
        cursor = Math.max(cursor, end);
      }
      if (cursor < segment.lengthMm - 0.5) push(cursor, segment.lengthMm, 0, wall.heightMm);
    }
  }
  return pieces;
}

function pieceOnSegment(
  segment: WallSegment,
  d0: number,
  d1: number,
  z0: number,
  z1: number,
  thicknessMm: number,
  discipline: Wall["discipline"],
  wallId: string,
): BoxPiece | null {
  const lengthMm = d1 - d0;
  const heightMm = z1 - z0;
  if (lengthMm < 0.5 || heightMm < 0.5) return null;
  const t = (d0 + d1) / 2 / segment.lengthMm;
  const dx = segment.bx - segment.ax;
  const dz = segment.by - segment.ay;
  return {
    cx: segment.ax + dx * t,
    cy: (z0 + z1) / 2,
    cz: segment.ay + dz * t,
    lengthMm,
    thicknessMm,
    heightMm,
    rotY: -Math.atan2(dz, dx),
    discipline,
    wallId,
  };
}

export function modelBounds(model: BuildingModel): { minX: number; minY: number; maxX: number; maxY: number } | null {
  const points: Point[] = [...model.nodes];
  for (const route of model.routes) points.push(...route.points);
  for (const device of model.electrical) points.push(device);
  if (points.length === 0) return null;
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const point of points) {
    minX = Math.min(minX, point.x);
    minY = Math.min(minY, point.y);
    maxX = Math.max(maxX, point.x);
    maxY = Math.max(maxY, point.y);
  }
  return { minX, minY, maxX, maxY };
}
