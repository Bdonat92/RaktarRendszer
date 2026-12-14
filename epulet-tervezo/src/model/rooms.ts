import { nodeMap, pointInPolygon, segmentLength, signedAreaMm2 } from "./geometry";
import type { BuildingModel, Point, Room } from "./types";

interface HalfEdge {
  wallId: string;
  seg: number;
  from: string;
  to: string;
  angle: number;
}

/**
 * Room id is a FNV-1a hash of the sorted unique bounding wall ids, so the same
 * topology keeps the same id after a reload.
 */
export function roomIdForWalls(wallIds: readonly string[]): string {
  const key = [...new Set(wallIds)].sort().join("|");
  let hash = 0x811c9dc5;
  for (let i = 0; i < key.length; i++) {
    hash ^= key.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return `r${(hash >>> 0).toString(16).padStart(8, "0")}`;
}

/**
 * Closed faces of the wall-centreline graph. Shared node ids join walls.
 * A gap is not a room. The clockwise outer walk is discarded.
 * Endpoint coordinates are not fuzzy-matched; 1 mm snap is explicit elsewhere.
 */
export function detectRooms(model: BuildingModel): Room[] {
  const nodes = nodeMap(model);
  const outgoing = new Map<string, HalfEdge[]>();
  const ensure = (id: string) => {
    let list = outgoing.get(id);
    if (!list) {
      list = [];
      outgoing.set(id, list);
    }
    return list;
  };

  for (const wall of model.walls) {
    let seg = 0;
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const from = wall.nodeIds[i - 1];
      const to = wall.nodeIds[i];
      const a = nodes.get(from);
      const b = nodes.get(to);
      if (!a || !b || from === to) continue;
      const length = segmentLength(a.x, a.y, b.x, b.y);
      if (length <= 1e-6) continue;
      ensure(from).push({
        wallId: wall.id,
        seg,
        from,
        to,
        angle: Math.atan2(b.y - a.y, b.x - a.x),
      });
      ensure(to).push({
        wallId: wall.id,
        seg,
        from: to,
        to: from,
        angle: Math.atan2(a.y - b.y, a.x - b.x),
      });
      seg += 1;
    }
  }

  for (const list of outgoing.values()) {
    list.sort((a, b) => a.angle - b.angle || a.wallId.localeCompare(b.wallId) || a.seg - b.seg);
  }

  const edgeKey = (edge: HalfEdge) => `${edge.wallId}#${edge.seg}#${edge.from}>${edge.to}`;
  const used = new Set<string>();
  const faces: { polygon: Point[]; wallIds: string[]; area: number }[] = [];

  const nextEdge = (edge: HalfEdge): HalfEdge | null => {
    const outs = outgoing.get(edge.to);
    if (!outs || outs.length === 0) return null;
    const index = outs.findIndex(
      (candidate) => candidate.wallId === edge.wallId && candidate.seg === edge.seg && candidate.to === edge.from,
    );
    if (index < 0) return null;
    return outs[(index - 1 + outs.length) % outs.length];
  };

  const directed: HalfEdge[] = [];
  for (const list of outgoing.values()) {
    for (const edge of list) directed.push(edge);
  }

  for (const start of directed) {
    if (used.has(edgeKey(start))) continue;
    const startKey = edgeKey(start);
    const startNode = nodes.get(start.from);
    if (!startNode) continue;
    const polygon: Point[] = [{ x: startNode.x, y: startNode.y }];
    const wallIds: string[] = [];
    let current = start;
    let closed = false;
    for (let step = 0; step < 10000; step++) {
      const key = edgeKey(current);
      if (step > 0 && key === startKey) {
        closed = true;
        break;
      }
      if (used.has(key)) break;
      used.add(key);
      const nextNode = nodes.get(current.to);
      if (!nextNode) break;
      polygon.push({ x: nextNode.x, y: nextNode.y });
      wallIds.push(current.wallId);
      const nxt = nextEdge(current);
      if (!nxt) break;
      current = nxt;
    }
    if (!closed || polygon.length < 4) continue;
    polygon.pop();
    if (polygon.length < 3) continue;
    const area = signedAreaMm2(polygon);
    if (area <= 1) continue;
    faces.push({ polygon: rotateToMin(polygon), wallIds: [...new Set(wallIds)], area });
  }

  faces.sort((a, b) => a.polygon[0].x - b.polygon[0].x || a.polygon[0].y - b.polygon[0].y || a.wallIds.join().localeCompare(b.wallIds.join()));

  return faces.map((face, index) => {
    const heights = face.wallIds
      .map((id) => model.walls.find((wall) => wall.id === id)?.heightMm)
      .filter((height): height is number => typeof height === "number");
    let perimeterMm = 0;
    for (let i = 0; i < face.polygon.length; i++) {
      const a = face.polygon[i];
      const b = face.polygon[(i + 1) % face.polygon.length];
      perimeterMm += segmentLength(a.x, a.y, b.x, b.y);
    }
    return {
      id: roomIdForWalls(face.wallIds),
      name: `Helyiség ${index + 1}`,
      heightMm: heights.length > 0 ? Math.min(...heights) : 2700,
      areaM2: face.area / 1_000_000,
      perimeterM: perimeterMm / 1000,
      polygon: face.polygon,
      wallIds: face.wallIds,
    };
  });
}

function rotateToMin(polygon: Point[]): Point[] {
  let best = 0;
  for (let i = 1; i < polygon.length; i++) {
    const point = polygon[i];
    const current = polygon[best];
    if (point.x < current.x - 1e-9 || (Math.abs(point.x - current.x) <= 1e-9 && point.y < current.y)) {
      best = i;
    }
  }
  return polygon.slice(best).concat(polygon.slice(0, best));
}

export function roomAtPoint(rooms: readonly Room[], x: number, y: number): Room | null {
  for (const room of rooms) {
    if (pointInPolygon(x, y, room.polygon)) return room;
  }
  return null;
}
