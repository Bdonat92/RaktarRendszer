import type { BuildingModel, QuantityLine } from "./types";

/**
 * PUT `/api/model` body.
 *
 * `EpuletTervezoKapu` keeps the raw JSON text after `EpuletMennyiseg.ellenoriz`
 * (any JSON object). Quote import (`importSorok`) uses `quantityLines` when
 * that array is present, including paint, tile and `roomName`. A GET may be
 * this wrapper or a bare BuildingModel (the Java empty document is the latter).
 *
 * `roomNames` is optional and is not a BuildingModel field. It maps a room id
 * (see `roomIdForWalls`) to the name typed in the planner. Java does not
 * re-serialize the body, so the field survives a round-trip. The same names
 * are copied onto each quantity line's `roomName` for the quote.
 */
export interface BuildingDocument {
  model: BuildingModel;
  roomNames: Record<string, string>;
  quantityLines: QuantityLine[];
}

export function parseBuildingModel(data: unknown): { ok: true; model: BuildingModel } | { ok: false; error: string } {
  if (!data || typeof data !== "object") return { ok: false, error: "A fájl nem objektum." };
  const model = data as Partial<BuildingModel>;
  if (model.schemaVersion !== 1) return { ok: false, error: "Csak a schemaVersion 1 támogatott." };
  if (model.unit !== "mm") return { ok: false, error: "A mértékegység mm kell legyen." };
  if (typeof model.name !== "string") return { ok: false, error: "Hiányzik a modell neve." };
  if (!Array.isArray(model.nodes) || !Array.isArray(model.walls) || !Array.isArray(model.openings)) {
    return { ok: false, error: "Hiányos modell." };
  }
  if (!Array.isArray(model.surfaces) || !Array.isArray(model.electrical) || !Array.isArray(model.routes)) {
    return { ok: false, error: "Hiányos modell." };
  }
  return { ok: true, model: model as BuildingModel };
}

export function buildingDocument(
  model: BuildingModel,
  roomNames: Readonly<Record<string, string>>,
  quantityLines: readonly QuantityLine[],
): BuildingDocument {
  return {
    model,
    roomNames: { ...roomNames },
    quantityLines: quantityLines.map((line) => ({ ...line })),
  };
}

/** Accepts the wrapper we PUT and a bare BuildingModel from GET. */
export function parseApiDocument(
  data: unknown,
): { ok: true; model: BuildingModel; roomNames: Record<string, string> } | { ok: false; error: string } {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    return { ok: false, error: "A fájl nem objektum." };
  }
  const root = data as Record<string, unknown>;
  const wrapped = isModelRecord(root.model);
  const source = wrapped ? root.model as Record<string, unknown> : root;
  const coerced = coerceModel(source);
  if (!coerced.ok) return coerced;
  const roomNames = {
    ...readNameMap(source.roomNames),
    ...(wrapped ? readNameMap(root.roomNames) : {}),
  };
  return { ok: true, model: coerced.model, roomNames };
}

function isModelRecord(value: unknown): value is Record<string, unknown> {
  if (!value || typeof value !== "object" || Array.isArray(value)) return false;
  const model = value as Record<string, unknown>;
  return model.schemaVersion === 1 || Array.isArray(model.walls) || Array.isArray(model.nodes);
}

function coerceModel(source: Record<string, unknown>): { ok: true; model: BuildingModel } | { ok: false; error: string } {
  if (source.schemaVersion !== 1) return { ok: false, error: "Csak a schemaVersion 1 támogatott." };
  if (source.unit !== undefined && source.unit !== "mm") return { ok: false, error: "A mértékegység mm kell legyen." };
  if (source.name !== undefined && typeof source.name !== "string") return { ok: false, error: "Hiányzik a modell neve." };
  const nodes = arrayOrEmpty(source.nodes);
  const walls = arrayOrEmpty(source.walls);
  const openings = arrayOrEmpty(source.openings);
  const surfaces = arrayOrEmpty(source.surfaces);
  const electrical = arrayOrEmpty(source.electrical);
  const routes = arrayOrEmpty(source.routes);
  if (!nodes || !walls || !openings || !surfaces || !electrical || !routes) {
    return { ok: false, error: "Hiányos modell." };
  }
  return {
    ok: true,
    model: {
      schemaVersion: 1,
      unit: "mm",
      name: typeof source.name === "string" ? source.name : "Új épület",
      nodes: nodes as BuildingModel["nodes"],
      walls: walls as BuildingModel["walls"],
      openings: openings as BuildingModel["openings"],
      surfaces: surfaces as BuildingModel["surfaces"],
      electrical: electrical as BuildingModel["electrical"],
      routes: routes as BuildingModel["routes"],
    },
  };
}

function arrayOrEmpty(value: unknown): unknown[] | null {
  if (value === undefined) return [];
  if (Array.isArray(value)) return value;
  return null;
}

function readNameMap(value: unknown): Record<string, string> {
  if (!value || typeof value !== "object" || Array.isArray(value)) return {};
  const names: Record<string, string> = {};
  for (const [key, item] of Object.entries(value)) {
    if (typeof item === "string") names[key] = item;
  }
  return names;
}
