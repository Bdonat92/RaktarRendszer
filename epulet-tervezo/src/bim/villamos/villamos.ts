import { nodeMap, pointInPolygon, segmentLength } from "../../model/geometry";
import { addElectrical, addRoute } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import type { BuildingModel, ElectricalDevice, Point, Room } from "../../model/types";

/** Snap radius from the cursor to a wall face, in plan millimetres. */
export const WALL_FACE_SNAP_MM = 200;

export const ELECTRICAL_KINDS = ["DUGALJ", "KAPCSZO", "LAMPA", "SZEKRENY"] as const;

export type ElectricalKind = (typeof ELECTRICAL_KINDS)[number];

export interface DevicePlacement {
  kind: ElectricalKind;
  x: number;
  y: number;
  eszkozId: number | null;
  id?: string;
  /**
   * When omitted, the room that contains the stored plan point is used.
   * Pass null to leave the device unassigned.
   */
  roomId?: string | null;
}

/** Closest point on a wall face (centreline offset by half the thickness). */
export interface WallFaceHit {
  x: number;
  y: number;
  wallId: string;
  distanceMm: number;
}

interface FaceCandidate {
  x: number;
  y: number;
  wallId: string;
  distanceMm: number;
  /** +1 is the left side of the centreline direction, -1 the right. */
  side: 1 | -1;
  inside: boolean;
}

/**
 * Nearest point on a wall's long face. The face is the centreline shifted by
 * half the wall thickness; end caps are not faces. Returns null when every
 * face is farther than `maxDistanceMm` (default 200).
 *
 * Equal distances prefer a face that lies inside a detected room, then the
 * smaller wall id, then the left side of the centreline.
 */
export function snapToWallFace(
  model: BuildingModel,
  x: number,
  y: number,
  maxDistanceMm: number = WALL_FACE_SNAP_MM,
): WallFaceHit | null {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  const limit = Number.isFinite(maxDistanceMm) ? maxDistanceMm : WALL_FACE_SNAP_MM;
  if (!(limit >= 0)) return null;

  const nodes = nodeMap(model);
  const rooms = detectRooms(model);
  let best: FaceCandidate | null = null;

  for (const wall of model.walls) {
    if (!Number.isFinite(wall.thicknessMm) || wall.thicknessMm < 0) continue;
    const half = wall.thicknessMm / 2;
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const a = nodes.get(wall.nodeIds[i - 1]);
      const b = nodes.get(wall.nodeIds[i]);
      if (!a || !b) continue;
      const length = segmentLength(a.x, a.y, b.x, b.y);
      if (length <= 1e-6) continue;
      const nx = -(b.y - a.y) / length;
      const ny = (b.x - a.x) / length;
      for (const side of [1, -1] as const) {
        const offset = side * half;
        const hit = closestOnSegment(
          x,
          y,
          a.x + nx * offset,
          a.y + ny * offset,
          b.x + nx * offset,
          b.y + ny * offset,
        );
        if (hit.distanceMm > limit + 1e-6) continue;
        const candidate: FaceCandidate = {
          x: hit.x,
          y: hit.y,
          wallId: wall.id,
          distanceMm: hit.distanceMm,
          side,
          inside: pointInAnyRoom(rooms, hit.x, hit.y),
        };
        if (!best || preferFace(candidate, best)) best = candidate;
      }
    }
  }

  if (!best) return null;
  return { x: best.x, y: best.y, wallId: best.wallId, distanceMm: best.distanceMm };
}

/** Plan coordinate stored on the device: the wall face when one is within 200 mm. */
export function planPoint(model: BuildingModel, x: number, y: number): Point {
  const hit = snapToWallFace(model, x, y);
  if (!hit) return { x, y };
  return { x: hit.x, y: hit.y };
}

/**
 * Adds one electrical device. The stored x,y is the snapped plan point.
 * Kind is one of DUGALJ, KAPCSZO, LAMPA, SZEKRENY. eszkozId is kept as given.
 */
export function placeDevice(model: BuildingModel, placement: DevicePlacement): BuildingModel {
  if (!isElectricalKind(placement.kind)) return model;
  if (!Number.isFinite(placement.x) || !Number.isFinite(placement.y)) return model;
  const stored = planPoint(model, placement.x, placement.y);
  const roomId = placement.roomId !== undefined
    ? placement.roomId
    : roomContaining(model, stored.x, stored.y);
  return addElectrical(model, {
    id: placement.id,
    roomId,
    eszkozId: normalizeEszkozId(placement.eszkozId),
    kind: placement.kind,
    x: stored.x,
    y: stored.y,
  });
}

/**
 * Moves one device. Only x and y change; id, kind, eszkozId and roomId stay.
 * The new coordinates still snap to a wall face within 200 mm.
 */
export function moveDevice(model: BuildingModel, deviceId: string, x: number, y: number): BuildingModel {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  const index = model.electrical.findIndex((device) => device.id === deviceId);
  if (index < 0) return model;
  const stored = planPoint(model, x, y);
  const current = model.electrical[index];
  if (current.x === stored.x && current.y === stored.y) return model;
  const electrical = model.electrical.map((device, i) =>
    i === index ? { ...device, x: stored.x, y: stored.y } : { ...device },
  );
  return copyWithElectrical(model, electrical);
}

/**
 * Polyline of system VILLAMOS. At least two finite points. The caller's
 * point list is copied; other routes on the model are left as they are.
 */
export function addVillamosRoute(
  model: BuildingModel,
  points: readonly Point[],
  eszkozId: number | null,
  id?: string,
): BuildingModel {
  if (points.length < 2) return model;
  if (points.some((point) => !Number.isFinite(point.x) || !Number.isFinite(point.y))) return model;
  return addRoute(model, {
    id,
    eszkozId: normalizeEszkozId(eszkozId),
    system: "VILLAMOS",
    points: points.map((point) => ({ x: point.x, y: point.y })),
  });
}

function isElectricalKind(kind: string): kind is ElectricalKind {
  return (ELECTRICAL_KINDS as readonly string[]).includes(kind);
}

function normalizeEszkozId(value: number | null): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function roomContaining(model: BuildingModel, x: number, y: number): string | null {
  for (const room of detectRooms(model)) {
    if (pointInPolygon(x, y, room.polygon)) return room.id;
  }
  return null;
}

function pointInAnyRoom(rooms: readonly Room[], x: number, y: number): boolean {
  for (const room of rooms) {
    if (pointInPolygon(x, y, room.polygon)) return true;
  }
  return false;
}

function preferFace(next: FaceCandidate, current: FaceCandidate): boolean {
  const delta = next.distanceMm - current.distanceMm;
  if (delta < -1e-4) return true;
  if (delta > 1e-4) return false;
  if (next.inside !== current.inside) return next.inside;
  const wallOrder = next.wallId.localeCompare(current.wallId);
  if (wallOrder !== 0) return wallOrder < 0;
  return next.side > current.side;
}

function closestOnSegment(
  px: number,
  py: number,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { x: number; y: number; distanceMm: number } {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len2 = dx * dx + dy * dy;
  if (len2 <= 1e-12) {
    return { x: x1, y: y1, distanceMm: Math.hypot(px - x1, py - y1) };
  }
  let t = ((px - x1) * dx + (py - y1) * dy) / len2;
  if (t < 0) t = 0;
  else if (t > 1) t = 1;
  const x = x1 + t * dx;
  const y = y1 + t * dy;
  return { x, y, distanceMm: Math.hypot(px - x, py - y) };
}

function copyWithElectrical(model: BuildingModel, electrical: ElectricalDevice[]): BuildingModel {
  const next: BuildingModel = {
    ...model,
    nodes: model.nodes.map((node) => ({ id: node.id, x: node.x, y: node.y })),
    walls: model.walls.map((wall) => ({ ...wall, nodeIds: [...wall.nodeIds] })),
    openings: model.openings.map((opening) => ({ ...opening })),
    surfaces: model.surfaces.map((surface) => ({ ...surface })),
    electrical,
    routes: model.routes.map((route) => ({
      ...route,
      points: route.points.map((point) => ({ x: point.x, y: point.y })),
    })),
  };
  if (model.roofs) {
    next.roofs = model.roofs.map((roof) => ({ ...roof, roomIds: [...roof.roomIds] }));
  }
  return next;
}
