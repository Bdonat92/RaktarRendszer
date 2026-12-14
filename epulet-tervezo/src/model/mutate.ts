import { openingFitsOnWall, openingsOverlap, wallLengthMm } from "./geometry";
import type {
  AddOpeningResult,
  BuildingModel,
  ElectricalDevice,
  OpeningDraft,
  Route,
  Surface,
  WallDraft,
} from "./types";

export function emptyModel(name = "Új épület"): BuildingModel {
  return {
    schemaVersion: 1,
    unit: "mm",
    name,
    nodes: [],
    walls: [],
    openings: [],
    surfaces: [],
    electrical: [],
    routes: [],
  };
}

export function freshId(prefix: string, ids: Iterable<string>): string {
  const used = new Set(ids);
  let n = 1;
  while (used.has(`${prefix}${n}`)) n += 1;
  return `${prefix}${n}`;
}

function cloneModel(model: BuildingModel): BuildingModel {
  return {
    schemaVersion: 1,
    unit: "mm",
    name: model.name,
    nodes: model.nodes.map((node) => ({ id: node.id, x: node.x, y: node.y })),
    walls: model.walls.map((wall) => ({
      id: wall.id,
      eszkozId: wall.eszkozId,
      discipline: wall.discipline,
      thicknessMm: wall.thicknessMm,
      heightMm: wall.heightMm,
      nodeIds: [...wall.nodeIds],
    })),
    openings: model.openings.map((opening) => ({ ...opening })),
    surfaces: model.surfaces.map((surface) => ({ ...surface })),
    electrical: model.electrical.map((device) => ({ ...device })),
    routes: model.routes.map((route) => ({
      id: route.id,
      eszkozId: route.eszkozId,
      system: route.system,
      points: route.points.map((point) => ({ x: point.x, y: point.y })),
    })),
  };
}

export function addNode(model: BuildingModel, x: number, y: number, id?: string): BuildingModel {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  if (id && model.nodes.some((node) => node.id === id)) return model;
  const next = cloneModel(model);
  next.nodes.push({ id: id ?? freshId("n", next.nodes.map((node) => node.id)), x, y });
  return next;
}

export function moveNode(model: BuildingModel, nodeId: string, x: number, y: number): BuildingModel {
  if (!model.nodes.some((node) => node.id === nodeId)) return model;
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  const next = cloneModel(model);
  next.nodes = next.nodes.map((node) => (node.id === nodeId ? { ...node, x, y } : node));
  return next;
}

export function addWall(model: BuildingModel, nodeIds: string[], draft: WallDraft): BuildingModel {
  if (nodeIds.length < 2) return model;
  if (!nodeIds.every((id) => model.nodes.some((node) => node.id === id))) return model;
  if (!(draft.thicknessMm > 0) || !(draft.heightMm > 0)) return model;
  const compact: string[] = [];
  for (const id of nodeIds) {
    if (compact[compact.length - 1] !== id) compact.push(id);
  }
  if (compact.length < 2) return model;
  const next = cloneModel(model);
  const id = draft.id && !next.walls.some((wall) => wall.id === draft.id) ? draft.id : freshId("w", next.walls.map((wall) => wall.id));
  next.walls.push({
    id,
    eszkozId: draft.eszkozId,
    discipline: draft.discipline,
    thicknessMm: draft.thicknessMm,
    heightMm: draft.heightMm,
    nodeIds: compact,
  });
  return next;
}

export function openingError(model: BuildingModel, draft: OpeningDraft, ignoreId?: string): string | null {
  if (!Number.isFinite(draft.offsetMm) || !Number.isFinite(draft.widthMm) || !Number.isFinite(draft.heightMm) || !Number.isFinite(draft.sillMm)) {
    return "A nyílás mérete szám legyen.";
  }
  if (!(draft.widthMm > 0) || !(draft.heightMm > 0)) return "A nyílás mérete legyen pozitív.";
  if (draft.sillMm < -1e-3) return "A parapet nem lehet negatív.";
  const wall = model.walls.find((item) => item.id === draft.wallId);
  if (!wall) return "Nincs ilyen fal.";
  if (draft.offsetMm < -1e-3) return "A nyílás a fal eleje elé esik.";
  const length = wallLengthMm(model, wall);
  if (draft.offsetMm + draft.widthMm > length + 1e-3) return "A nyílás túlnyúlik a falon.";
  for (const other of model.openings) {
    if (other.wallId !== wall.id) continue;
    if (ignoreId && other.id === ignoreId) continue;
    if (openingsOverlap(draft, other)) return "A nyílás átfed egy meglévőt.";
  }
  if (!openingFitsOnWall(model, wall, draft)) return "A nyílás túlnyúlik a falon.";
  return null;
}

export function addOpening(model: BuildingModel, draft: OpeningDraft): AddOpeningResult {
  const error = openingError(model, draft);
  if (error) return { ok: false, error };
  const next = cloneModel(model);
  const id = draft.id && !next.openings.some((opening) => opening.id === draft.id)
    ? draft.id
    : freshId("o", next.openings.map((opening) => opening.id));
  next.openings.push({
    id,
    wallId: draft.wallId,
    eszkozId: draft.eszkozId,
    kind: draft.kind,
    offsetMm: draft.offsetMm,
    widthMm: draft.widthMm,
    heightMm: draft.heightMm,
    sillMm: draft.sillMm,
  });
  return { ok: true, model: next };
}

export function assignSurface(model: BuildingModel, surface: Omit<Surface, "id"> & { id?: string }): BuildingModel {
  const next = cloneModel(model);
  const match = next.surfaces.findIndex(
    (item) =>
      item.roomId === surface.roomId &&
      item.kind === surface.kind &&
      item.wallId === surface.wallId &&
      item.discipline === surface.discipline,
  );
  if (match >= 0) {
    next.surfaces[match] = {
      ...next.surfaces[match],
      eszkozId: surface.eszkozId,
      wallId: surface.wallId,
    };
    return next;
  }
  const id = surface.id && !next.surfaces.some((item) => item.id === surface.id)
    ? surface.id
    : freshId("s", next.surfaces.map((item) => item.id));
  next.surfaces.push({
    id,
    roomId: surface.roomId,
    kind: surface.kind,
    wallId: surface.wallId,
    eszkozId: surface.eszkozId,
    discipline: surface.discipline,
  });
  return next;
}

export function addElectrical(
  model: BuildingModel,
  device: Omit<ElectricalDevice, "id"> & { id?: string },
): BuildingModel {
  if (!Number.isFinite(device.x) || !Number.isFinite(device.y)) return model;
  const next = cloneModel(model);
  const id = device.id && !next.electrical.some((item) => item.id === device.id)
    ? device.id
    : freshId("e", next.electrical.map((item) => item.id));
  next.electrical.push({
    id,
    roomId: device.roomId,
    eszkozId: device.eszkozId,
    kind: device.kind,
    x: device.x,
    y: device.y,
  });
  return next;
}

export function addRoute(model: BuildingModel, route: Omit<Route, "id"> & { id?: string }): BuildingModel {
  if (route.points.length < 2) return model;
  const next = cloneModel(model);
  const id = route.id && !next.routes.some((item) => item.id === route.id)
    ? route.id
    : freshId("p", next.routes.map((item) => item.id));
  next.routes.push({
    id,
    eszkozId: route.eszkozId,
    system: route.system,
    points: route.points.map((point) => ({ x: point.x, y: point.y })),
  });
  return next;
}

/**
 * Explicit snap only. Nodes within toleranceMm (default 1 mm) become one node.
 * detectRooms never does this on its own.
 */
export function snapCloseNodes(model: BuildingModel, toleranceMm = 1): BuildingModel {
  if (!(toleranceMm >= 0) || model.nodes.length < 2) return model;
  const parent = new Map<string, string>();
  for (const node of model.nodes) parent.set(node.id, node.id);
  const find = (id: string): string => {
    const current = parent.get(id);
    if (!current || current === id) return id;
    const root = find(current);
    parent.set(id, root);
    return root;
  };
  const union = (a: string, b: string) => {
    const ra = find(a);
    const rb = find(b);
    if (ra === rb) return;
    if (ra < rb) parent.set(rb, ra);
    else parent.set(ra, rb);
  };
  for (let i = 0; i < model.nodes.length; i++) {
    for (let j = i + 1; j < model.nodes.length; j++) {
      const a = model.nodes[i];
      const b = model.nodes[j];
      const dx = a.x - b.x;
      const dy = a.y - b.y;
      if (dx * dx + dy * dy <= toleranceMm * toleranceMm) union(a.id, b.id);
    }
  }
  if (model.nodes.every((node) => find(node.id) === node.id)) return model;
  const next = cloneModel(model);
  next.nodes = model.nodes.filter((node) => find(node.id) === node.id).map((node) => ({ ...node }));
  next.walls = model.walls
    .map((wall) => {
      const nodeIds: string[] = [];
      for (const id of wall.nodeIds) {
        const rep = find(id);
        if (nodeIds[nodeIds.length - 1] !== rep) nodeIds.push(rep);
      }
      return { ...wall, nodeIds };
    })
    .filter((wall) => wall.nodeIds.length >= 2);
  return next;
}
