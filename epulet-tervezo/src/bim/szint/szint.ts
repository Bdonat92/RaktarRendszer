import type { MetszetVonal } from "../metszet/metszet";
import { emptyModel, freshId } from "../../model/mutate";
import type { BuildingModel, Node, Opening, Surface, Wall } from "../../model/types";

/**
 * Storeys over schemaVersion 1 models.
 * A szint keeps the existing catalog (walls, openings, surfaces, electrical, routes, roofs).
 * Wall membership is `model.walls`; openings and wall surfaces stay with their wall.
 *
 * Visibility layers are not a second discipline catalog:
 * FAL → walls (FALAZAT and SZARAZEPITES)
 * NYILAS → openings
 * FELULET → surfaces
 * VILLAMOS → electrical, plus routes whose system is VILLAMOS
 * GEPESZET → routes whose system is VIZ, LEFOLYO, FUTES or SZELLOZES
 * TETO → roofs
 * BERENDEZES → furniture, stairs and columns
 * Nodes stay on the model as the coordinate frame. They are not a layer.
 */
export const RETEGEK = ["FAL", "NYILAS", "FELULET", "VILLAMOS", "GEPESZET", "TETO", "BERENDEZES"] as const;

export type Reteg = (typeof RETEGEK)[number];

export type RetegLathatosag = Record<Reteg, boolean>;

export const MINDEN_RETEG_LATHATO: RetegLathatosag = Object.freeze({
  FAL: true,
  NYILAS: true,
  FELULET: true,
  VILLAMOS: true,
  GEPESZET: true,
  TETO: true,
  BERENDEZES: true,
});

export interface Szint {
  id: string;
  name: string;
  elevationMm: number;
  /**
   * Optional absolute floor elevation in millimetres.
   * Missing: Földszint is 0, Emelet is 3000. schemaVersion stays 1.
   * The 3D floor sits on this height. It is not a wall field.
   */
  padloszintMm?: number;
  /**
   * Optional clear height in millimetres. Missing means 2700.
   * A typed value is clamped to 2000..6000. Wall quantities keep
   * the wall's own height.
   */
  belmagassagMm?: number;
  /**
   * Optional section lines on this storey. Missing means there is no section:
   * the 3D view keeps the height slider. schemaVersion stays 1.
   * `jel` is M1, M2 in placement order. The line is not a wall.
   */
  metszet?: MetszetVonal[];
  model: BuildingModel;
}

/** Clear height when the storey does not say otherwise. */
export const BELMAGASSAG_ALAP_MM = 2700;
export const BELMAGASSAG_MIN_MM = 2000;
export const BELMAGASSAG_MAX_MM = 6000;
/** Ground floor when `padloszintMm` is missing. */
export const PADLO_FOLDSZINT_MM = 0;
/** Upper floor when `padloszintMm` is missing. */
export const PADLO_EMELET_MM = 3000;

export interface SzintMagassagAdat {
  name?: string;
  elevationMm?: number;
  padloszintMm?: number;
  belmagassagMm?: number;
}

/**
 * Typed clear height. A missing or non-finite value stays 2700.
 * 1500 becomes 2000, 7000 becomes 6000.
 */
export function szoritBelmagassagMm(ertek: number): number {
  if (!Number.isFinite(ertek)) return BELMAGASSAG_ALAP_MM;
  if (ertek < BELMAGASSAG_MIN_MM) return BELMAGASSAG_MIN_MM;
  if (ertek > BELMAGASSAG_MAX_MM) return BELMAGASSAG_MAX_MM;
  return ertek;
}

/** Clear height of a storey. A missing field is 2700, then clamped. */
export function szintBelmagassagMm(szint: { belmagassagMm?: number } | null | undefined): number {
  const raw = szint?.belmagassagMm;
  if (typeof raw !== "number" || !Number.isFinite(raw)) return BELMAGASSAG_ALAP_MM;
  return szoritBelmagassagMm(raw);
}

/**
 * Absolute floor elevation. An explicit finite `padloszintMm` wins.
 * Missing: a storey named Földszint is 0, Emelet is 3000.
 * Any other storey keeps its finite `elevationMm`, otherwise the first
 * storey is 0 and a later one is 3000.
 */
export function szintPadloszintMm(szint: SzintMagassagAdat, index = 0): number {
  if (typeof szint.padloszintMm === "number" && Number.isFinite(szint.padloszintMm)) return szint.padloszintMm;
  const name = (szint.name ?? "").trim().toLocaleLowerCase("hu-HU");
  if (name === "földszint" || name === "foldszint") return PADLO_FOLDSZINT_MM;
  if (name === "emelet") return PADLO_EMELET_MM;
  if (typeof szint.elevationMm === "number" && Number.isFinite(szint.elevationMm)) return szint.elevationMm;
  return index > 0 ? PADLO_EMELET_MM : PADLO_FOLDSZINT_MM;
}

/** Up axis of the 3D view, in millimetres. The floor of the storey is this Y. */
export function padloYMm(szint: SzintMagassagAdat, index = 0): number {
  return szintPadloszintMm(szint, index);
}

/**
 * Wall height drawn in 3D. A positive finite wall height is kept.
 * A missing height uses the storey's clear height, and does not change the quantity.
 */
export function falMagassag3dMm(falMagassagMm: number | null | undefined, belmagassag: number): number {
  if (typeof falMagassagMm === "number" && Number.isFinite(falMagassagMm) && falMagassagMm > 0) return falMagassagMm;
  return szintBelmagassagMm({ belmagassagMm: belmagassag });
}

/** World Y of the wall top: floor plus the wall's own height, or the clear height. */
export function falTetoYMm(
  padloY: number,
  falMagassagMm: number | null | undefined,
  belmagassag: number,
): number {
  return padloY + falMagassag3dMm(falMagassagMm, belmagassag);
}

/**
 * Section slider inside the clear height. 0 is the floor.
 * The top of the slider is the clear height.
 */
export function metszetVagasMm(ertek: number, belmagassag: number): number {
  const max = szintBelmagassagMm({ belmagassagMm: belmagassag });
  if (!Number.isFinite(ertek) || ertek <= 0) return 0;
  if (ertek >= max) return max;
  return ertek;
}

/** World Y of the section plane: the storey floor plus the slider. */
export function metszetSikY(padloY: number, vagasMm: number, belmagassag: number): number {
  return padloY + metszetVagasMm(vagasMm, belmagassag);
}

/**
 * Optional floor and clear height on a stored storey.
 * A missing field is left off so an old plan still loads.
 * A finite clear height is clamped. schemaVersion is not involved.
 */
export function szintMezok(raw: { padloszintMm?: unknown; belmagassagMm?: unknown } | null | undefined): {
  padloszintMm?: number;
  belmagassagMm?: number;
} {
  const out: { padloszintMm?: number; belmagassagMm?: number } = {};
  if (!raw) return out;
  if (typeof raw.padloszintMm === "number" && Number.isFinite(raw.padloszintMm)) out.padloszintMm = raw.padloszintMm;
  if (typeof raw.belmagassagMm === "number" && Number.isFinite(raw.belmagassagMm)) {
    out.belmagassagMm = szoritBelmagassagMm(raw.belmagassagMm);
  }
  return out;
}

/**
 * Writes the floor elevation and the clear height of one storey.
 * One call is one document change. An unknown storey or a non-finite
 * number leaves the building as it is. The wall list is not edited.
 */
export function szintMagassag(
  epulet: SzintesEpulet,
  szintId: string,
  patch: { padloszintMm?: number; belmagassagMm?: number },
): SzintesEpulet {
  const index = epulet.szintek.findIndex((szint) => szint.id === szintId);
  if (index < 0) return epulet;
  const current = epulet.szintek[index];
  let padlo: number | undefined;
  let belmag: number | undefined;
  if (patch.padloszintMm !== undefined) {
    if (!Number.isFinite(patch.padloszintMm)) return epulet;
    padlo = patch.padloszintMm;
  }
  if (patch.belmagassagMm !== undefined) {
    if (!Number.isFinite(patch.belmagassagMm)) return epulet;
    belmag = szoritBelmagassagMm(patch.belmagassagMm);
  }
  if (padlo === undefined && belmag === undefined) return epulet;
  if (
    (padlo === undefined || padlo === current.padloszintMm)
    && (belmag === undefined || belmag === current.belmagassagMm)
  ) {
    return epulet;
  }
  const next = structuredClone(epulet);
  if (padlo !== undefined) next.szintek[index].padloszintMm = padlo;
  if (belmag !== undefined) next.szintek[index].belmagassagMm = belmag;
  return next;
}

export interface SzintesEpulet {
  szintek: Szint[];
}

type ElementKind = "wall" | "opening" | "surface" | "electrical" | "route" | "roof";

interface LocatedElement {
  levelIndex: number;
  kind: ElementKind;
}

interface TakenWall {
  wall: Wall;
  openings: Opening[];
  surfaces: Surface[];
  nodes: Node[];
}

/**
 * Appends a storey. `levelModel` is copied; omit it for an empty schemaVersion 1 model.
 * A blank name, a non-finite elevation or a model that is not schemaVersion 1 leaves the building unchanged.
 * Generated ids are sz1, sz2, … using the first free number.
 */
export function addLevel(
  model: SzintesEpulet,
  name: string,
  elevationMm: number,
  levelModel?: BuildingModel,
): SzintesEpulet {
  const storedName = typeof name === "string" ? name.trim() : "";
  if (!storedName || !Number.isFinite(elevationMm)) return model;
  if (levelModel && !isSchemaV1(levelModel)) return model;
  const next = structuredClone(model);
  next.szintek.push({
    id: freshId("sz", next.szintek.map((szint) => szint.id)),
    name: storedName,
    elevationMm,
    model: levelModel ? structuredClone(levelModel) : emptyModel(storedName),
  });
  return next;
}

/**
 * Moves one catalog element onto another storey.
 * A wall also takes the openings and wall surfaces that reference it, plus the nodes it needs.
 * A node still used by a remaining wall stays on the source and is copied to the target.
 * An opening, surface, device, route or roof moves on its own.
 * Unknown ids and a missing target return the same building.
 */
export function moveElementToLevel(
  model: SzintesEpulet,
  elementId: string,
  levelId: string,
): SzintesEpulet {
  if (!elementId || !levelId) return model;
  const targetIndex = model.szintek.findIndex((szint) => szint.id === levelId);
  if (targetIndex < 0) return model;
  const found = findElement(model, elementId);
  if (!found || found.levelIndex === targetIndex) return model;

  const next = structuredClone(model);
  const source = next.szintek[found.levelIndex].model;
  const target = next.szintek[targetIndex].model;
  if (!relocate(source, target, elementId, found.kind)) return model;
  return next;
}

/**
 * SchemaVersion 1 copy of one storey, with hidden layers removed.
 * The stored building is left unchanged. An unknown level yields an empty model.
 */
export function visibleElements(
  model: SzintesEpulet,
  levelId: string,
  layers: RetegLathatosag,
): BuildingModel {
  const szint = model.szintek.find((item) => item.id === levelId);
  if (!szint) return emptyModel("");
  const next = structuredClone(szint.model);
  if (!isShown(layers, "FAL")) next.walls = [];
  if (!isShown(layers, "NYILAS")) next.openings = [];
  if (!isShown(layers, "FELULET")) next.surfaces = [];
  if (!isShown(layers, "VILLAMOS")) next.electrical = [];
  next.routes = next.routes.filter((route) =>
    route.system === "VILLAMOS" ? isShown(layers, "VILLAMOS") : isShown(layers, "GEPESZET"),
  );
  if (!isShown(layers, "TETO")) delete next.roofs;
  if (!isShown(layers, "GEPESZET")) delete next.szerelvenyek;
  if (!isShown(layers, "BERENDEZES")) {
    next.butorok = [];
    next.lepcok = [];
    next.pillerek = [];
  }
  return next;
}

function isShown(layers: RetegLathatosag, reteg: Reteg): boolean {
  return !!layers && layers[reteg] === true;
}

function isSchemaV1(model: BuildingModel): boolean {
  return model.schemaVersion === 1
    && model.unit === "mm"
    && typeof model.name === "string"
    && Array.isArray(model.nodes)
    && Array.isArray(model.walls)
    && Array.isArray(model.openings)
    && Array.isArray(model.surfaces)
    && Array.isArray(model.electrical)
    && Array.isArray(model.routes)
    && (model.roofs === undefined || Array.isArray(model.roofs))
    && (model.lepcok === undefined || Array.isArray(model.lepcok))
    && (model.pillerek === undefined || Array.isArray(model.pillerek))
    && (model.meresek === undefined || Array.isArray(model.meresek))
    && (model.tengelyek === undefined || Array.isArray(model.tengelyek));
}

function findElement(model: SzintesEpulet, elementId: string): LocatedElement | null {
  for (let levelIndex = 0; levelIndex < model.szintek.length; levelIndex += 1) {
    const level = model.szintek[levelIndex].model;
    if (level.walls.some((item) => item.id === elementId)) return { levelIndex, kind: "wall" };
    if (level.openings.some((item) => item.id === elementId)) return { levelIndex, kind: "opening" };
    if (level.surfaces.some((item) => item.id === elementId)) return { levelIndex, kind: "surface" };
    if (level.electrical.some((item) => item.id === elementId)) return { levelIndex, kind: "electrical" };
    if (level.routes.some((item) => item.id === elementId)) return { levelIndex, kind: "route" };
    if ((level.roofs ?? []).some((item) => item.id === elementId)) return { levelIndex, kind: "roof" };
  }
  return null;
}

function relocate(source: BuildingModel, target: BuildingModel, elementId: string, kind: ElementKind): boolean {
  if (kind === "wall") {
    const taken = takeWall(source, elementId);
    if (!taken) return false;
    putWall(target, taken);
    return true;
  }
  if (kind === "opening") return moveRecord(source.openings, target.openings, elementId);
  if (kind === "surface") return moveRecord(source.surfaces, target.surfaces, elementId);
  if (kind === "electrical") return moveRecord(source.electrical, target.electrical, elementId);
  if (kind === "route") return moveRecord(source.routes, target.routes, elementId);
  const roofs = source.roofs ?? [];
  const index = roofs.findIndex((roof) => roof.id === elementId);
  if (index < 0) return false;
  const roof = structuredClone(roofs[index]);
  source.roofs = roofs.filter((item) => item.id !== elementId);
  const targetRoofs = target.roofs ?? [];
  if (!targetRoofs.some((item) => item.id === roof.id)) targetRoofs.push(roof);
  target.roofs = targetRoofs;
  return true;
}

function moveRecord<T extends { id: string }>(source: T[], target: T[], elementId: string): boolean {
  const index = source.findIndex((item) => item.id === elementId);
  if (index < 0) return false;
  const item = structuredClone(source[index]);
  source.splice(index, 1);
  if (!target.some((entry) => entry.id === item.id)) target.push(item);
  return true;
}

function takeWall(model: BuildingModel, wallId: string): TakenWall | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return null;
  const nodeIds = new Set(wall.nodeIds);
  const taken: TakenWall = {
    wall: structuredClone(wall),
    openings: model.openings.filter((opening) => opening.wallId === wallId).map((opening) => structuredClone(opening)),
    surfaces: model.surfaces.filter((surface) => surface.wallId === wallId).map((surface) => structuredClone(surface)),
    nodes: wall.nodeIds.flatMap((id) => {
      const node = model.nodes.find((item) => item.id === id);
      return node ? [structuredClone(node)] : [];
    }),
  };
  const openingIds = new Set(taken.openings.map((opening) => opening.id));
  const surfaceIds = new Set(taken.surfaces.map((surface) => surface.id));
  model.walls = model.walls.filter((item) => item.id !== wallId);
  model.openings = model.openings.filter((opening) => !openingIds.has(opening.id));
  model.surfaces = model.surfaces.filter((surface) => !surfaceIds.has(surface.id));
  const stillUsed = new Set(model.walls.flatMap((item) => item.nodeIds));
  model.nodes = model.nodes.filter((node) => !nodeIds.has(node.id) || stillUsed.has(node.id));
  return taken;
}

function putWall(model: BuildingModel, taken: TakenWall): void {
  for (const node of taken.nodes) {
    if (!model.nodes.some((item) => item.id === node.id)) model.nodes.push(node);
  }
  if (!model.walls.some((item) => item.id === taken.wall.id)) model.walls.push(taken.wall);
  for (const opening of taken.openings) {
    if (!model.openings.some((item) => item.id === opening.id)) model.openings.push(opening);
  }
  for (const surface of taken.surfaces) {
    if (!model.surfaces.some((item) => item.id === surface.id)) model.surfaces.push(surface);
  }
}
