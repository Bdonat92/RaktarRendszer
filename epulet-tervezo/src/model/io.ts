import type { BuildingModel } from "./types";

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
