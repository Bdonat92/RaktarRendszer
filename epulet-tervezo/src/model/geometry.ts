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

export interface WallFootprint {
  wallId: string;
  polygon: Point[];
}

/**
 * Layer bands inside a mitered wall quad.
 * The quad is [startLeft, endLeft, endRight, startRight]: left is the positive
 * offset from the centreline, right is the negative one. Bands run from one
 * face to the other, so they sit on both sides of the centreline.
 * An empty band list leaves the mitered wall unchanged.
 */
export function falRetegSavPoligonok(
  polygon: readonly Point[],
  savok: readonly { vastagsagMm: number; eltolasMm: number }[],
  falVastagsagMm: number,
): Point[][] {
  if (polygon.length !== 4 || !(falVastagsagMm > 0) || savok.length === 0) return [];
  const startLeft = polygon[0];
  const endLeft = polygon[1];
  const endRight = polygon[2];
  const startRight = polygon[3];
  const half = falVastagsagMm / 2;
  const out: Point[][] = [];
  for (const sav of savok) {
    const u0 = (sav.eltolasMm - sav.vastagsagMm / 2 + half) / falVastagsagMm;
    const u1 = (sav.eltolasMm + sav.vastagsagMm / 2 + half) / falVastagsagMm;
    out.push([
      pontKozott(startRight, startLeft, u0),
      pontKozott(endRight, endLeft, u0),
      pontKozott(endRight, endLeft, u1),
      pontKozott(startRight, startLeft, u1),
    ]);
  }
  return out;
}

function pontKozott(a: Point, b: Point, t: number): Point {
  return { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t };
}

interface EndRay {
  wallId: string;
  segIndex: number;
  jointId: string;
  ux: number;
  uy: number;
  nx: number;
  ny: number;
  half: number;
  angle: number;
}

/**
 * Wall footprints meet at a shared node with a miter, so an L or T joint
 * fills the outer corner instead of leaving a square notch of (thickness/2)².
 * A free end stays a square butt. Parallel joins fall back to the butt.
 */
export function wallFootprints(model: BuildingModel): WallFootprint[] {
  const nodes = nodeMap(model);
  const rays = incidentRays(model);
  const footprints: WallFootprint[] = [];
  for (const wall of model.walls) {
    const segments = wallSegments(model, wall);
    segments.forEach((segment, segIndex) => {
      const from = nodes.get(segment.fromId);
      const to = nodes.get(segment.toId);
      const fromRay = findRay(rays.get(segment.fromId), wall.id, segIndex);
      const toRay = findRay(rays.get(segment.toId), wall.id, segIndex);
      if (!from || !to || !fromRay || !toRay) return;
      const startLeft = miterCorner(fromRay, 1, rays.get(segment.fromId) ?? [], from.x, from.y);
      const startRight = miterCorner(fromRay, -1, rays.get(segment.fromId) ?? [], from.x, from.y);
      const endLeft = miterCorner(toRay, -1, rays.get(segment.toId) ?? [], to.x, to.y);
      const endRight = miterCorner(toRay, 1, rays.get(segment.toId) ?? [], to.x, to.y);
      footprints.push({
        wallId: wall.id,
        polygon: [startLeft, endLeft, endRight, startRight],
      });
    });
  }
  return footprints;
}

/** Boundary of the union: edges shared by two footprints are interior and drop out. */
export function outlineLoops(polygons: readonly Point[][]): Point[][] {
  const keyOf = (point: Point) => `${Math.round(point.x * 1000) / 1000},${Math.round(point.y * 1000) / 1000}`;
  const undirected = (a: Point, b: Point) => {
    const ka = keyOf(a);
    const kb = keyOf(b);
    return ka < kb ? `${ka}|${kb}` : `${kb}|${ka}`;
  };
  const counts = new Map<string, { a: Point; b: Point }>();
  const seen = new Map<string, number>();
  for (const polygon of polygons) {
    if (polygon.length < 2) continue;
    for (let i = 0; i < polygon.length; i++) {
      const a = polygon[i];
      const b = polygon[(i + 1) % polygon.length];
      const key = undirected(a, b);
      const next = (seen.get(key) ?? 0) + 1;
      seen.set(key, next);
      if (next === 1) counts.set(key, { a, b });
      else counts.delete(key);
    }
  }
  const adjacency = new Map<string, { point: Point; key: string }[]>();
  for (const [key, edge] of counts) {
    const link = (from: string, point: Point) => {
      const list = adjacency.get(from) ?? [];
      list.push({ point, key });
      adjacency.set(from, list);
    };
    link(keyOf(edge.a), edge.b);
    link(keyOf(edge.b), edge.a);
  }
  const unused = new Set(counts.keys());
  const loops: Point[][] = [];
  for (const start of adjacency.keys()) {
    if (!(adjacency.get(start) ?? []).some((edge) => unused.has(edge.key))) continue;
    const loop: Point[] = [];
    let current = start;
    for (let guard = 0; guard < 10000; guard++) {
      const next = (adjacency.get(current) ?? []).find((edge) => unused.has(edge.key));
      if (!next) break;
      unused.delete(next.key);
      const [x, y] = current.split(",").map(Number);
      loop.push({ x, y });
      current = keyOf(next.point);
      if (current === start) break;
    }
    if (loop.length >= 3) loops.push(loop);
  }
  return loops;
}

function incidentRays(model: BuildingModel): Map<string, EndRay[]> {
  const map = new Map<string, EndRay[]>();
  const add = (jointId: string, ux: number, uy: number, wallId: string, segIndex: number, half: number) => {
    const list = map.get(jointId) ?? [];
    list.push({
      wallId,
      segIndex,
      jointId,
      ux,
      uy,
      nx: -uy,
      ny: ux,
      half,
      angle: Math.atan2(uy, ux),
    });
    map.set(jointId, list);
  };
  for (const wall of model.walls) {
    const segments = wallSegments(model, wall);
    const half = wall.thicknessMm / 2;
    segments.forEach((segment, segIndex) => {
      const ux = (segment.bx - segment.ax) / segment.lengthMm;
      const uy = (segment.by - segment.ay) / segment.lengthMm;
      add(segment.fromId, ux, uy, wall.id, segIndex, half);
      add(segment.toId, -ux, -uy, wall.id, segIndex, half);
    });
  }
  for (const list of map.values()) {
    list.sort((a, b) => a.angle - b.angle || a.wallId.localeCompare(b.wallId) || a.segIndex - b.segIndex);
  }
  return map;
}

function findRay(rays: EndRay[] | undefined, wallId: string, segIndex: number): EndRay | undefined {
  return rays?.find((ray) => ray.wallId === wallId && ray.segIndex === segIndex);
}

function miterCorner(ray: EndRay, side: 1 | -1, rays: readonly EndRay[], jx: number, jy: number): Point {
  const butt = { x: jx + ray.nx * ray.half * side, y: jy + ray.ny * ray.half * side };
  if (rays.length < 2) return butt;
  const index = rays.findIndex((item) => item.wallId === ray.wallId && item.segIndex === ray.segIndex && sameDirection(item, ray));
  if (index < 0) return butt;
  const neighbor = side === 1
    ? rays[(index + 1) % rays.length]
    : rays[(index - 1 + rays.length) % rays.length];
  const neighborSide: 1 | -1 = side === 1 ? -1 : 1;
  return offsetIntersection(jx, jy, ray, side, neighbor, neighborSide) ?? butt;
}

function sameDirection(a: EndRay, b: EndRay): boolean {
  return Math.abs(a.ux - b.ux) < 1e-9 && Math.abs(a.uy - b.uy) < 1e-9;
}

function offsetIntersection(
  jx: number,
  jy: number,
  ray: EndRay,
  side: 1 | -1,
  neighbor: EndRay,
  neighborSide: 1 | -1,
): Point | null {
  const p1x = jx + ray.nx * ray.half * side;
  const p1y = jy + ray.ny * ray.half * side;
  const p2x = jx + neighbor.nx * neighbor.half * neighborSide;
  const p2y = jy + neighbor.ny * neighbor.half * neighborSide;
  const den = ray.ux * neighbor.uy - ray.uy * neighbor.ux;
  if (Math.abs(den) < 1e-9) return null;
  const t = ((p2x - p1x) * neighbor.uy - (p2y - p1y) * neighbor.ux) / den;
  const x = p1x + ray.ux * t;
  const y = p1y + ray.uy * t;
  const reach = Math.hypot(x - jx, y - jy);
  if (reach > Math.max(ray.half, neighbor.half) * 8) return null;
  return { x, y };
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
