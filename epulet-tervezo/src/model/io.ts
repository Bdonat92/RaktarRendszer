import { FAL_ALLAPOTOK, type FalAllapot } from "../bim/bontas";
import { isButorKind, setSize, type Butor } from "../bim/butor/model/butor";
import { createLepcso, type Lepcso } from "../bim/lepcso";
import { createPiller, type Piller } from "../bim/piller";
import { clampFodemMm, type FodemReteg, type FodemRetegek } from "../bim/fodem";
import { createReteg, type Reteg, type RetegAnyag } from "../bim/retegrad";
import { olvasSzerelveny } from "../bim/gepeszet/szerelveny";
import { feliratoz } from "../bim/tengely";
import type { BuildingModel, ElectricalDevice, EszkozTextura, GepeszetSzerelveny, HelyisegKiosztas, Meres, QuantityLine, Roof, Tengely, VillamosKotes } from "./types";

/**
 * Background stored beside the model. Java keeps the raw JSON, so this key
 * survives a round-trip and does not change schemaVersion.
 * A large image omits `dataUrl`; the bytes live at `PUT /api/hatter-kep`.
 */
export interface HatterDokumentum {
  mmPerPixel: number;
  contentType: string;
  dataUrl?: string;
}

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
 *
 * `roofs` is optional on the model. schemaVersion stays 1. A model without
 * the field still loads. Roof quantity lines use discipline `TETO`, which the
 * Java importer skips so they are not priced as masonry.
 *
 * `butorok` is optional on the model. schemaVersion stays 1. A model without
 * the field, or with an empty list, has no furniture. An item with a missing
 * id, an unknown kind or a non-finite number is dropped. Side lengths are
 * clamped to 50..6000 mm. A piece without wallId stays put when a wall moves.
 *
 * `szerelvenyek` is optional. schemaVersion stays 1. A model without the
 * field still loads. A fixture is a body, not a VIZ / LEFOLYO / FUTES /
 * SZELLOZES polyline. A bad row is dropped. Sides are clamped to 50..3000 mm.
 *
 * `lepcok` and `pillerek` are optional the same way. A model without them
 * still loads. A bad item is dropped; sizes are clamped by the stair and
 * column libraries. Moving a wall does not move either list.
 *
 * `meresek` is optional. schemaVersion stays 1. A model without the field
 * still loads. A bad measurement is dropped; a valid one keeps its id, kind
 * and finite points. The list is not a wall and does not become a quantity
 * line. Moving a wall does not move it.
 *
 * `tengelyek` is optional. schemaVersion stays 1. A model without the field
 * still loads. A bad axis is dropped. A valid one keeps its id, H or V
 * orientation and finite `positionMm`. Labels are rewritten left-to-right
 * (A, B, C…) and top-to-bottom (1, 2, 3…, smaller y first). The list is not
 * a wall and does not become a quantity line. Moving a wall does not move it.
 *
 * `helyisegKiosztas` is optional. schemaVersion stays 1. A model without the
 * field still loads. It stores the room's wall paint, ceiling paint and floor
 * covering catalog ids. A missing id writes no quantity line. A bad list is
 * dropped. The ids are not a second price list.
 * Optional `padloLerakas` and `padloLapIrany` store the floor laying pattern
 * and the long-side direction. Missing pattern loads as a straight grid.
 * An unknown value is dropped. The fields do not change quantity or price.
 *
 * `fodemRetegek` is optional. schemaVersion stays 1. A model without the
 * field still loads with an empty floor build-up. Layers are bottom to top.
 * A bad row is dropped. Thickness is clamped to 1..600 mm. The rows are not
 * a drywall surface and do not seed a catalog.
 *
 * `allapot` is optional on a wall. Missing means Új. An unknown value becomes
 * `UJ` and the field stays on the wall.
 *
 * `retegek` is optional on a wall. schemaVersion stays 1. A model without
 * the field still loads. A bad layer is dropped. Thickness is clamped to
 * 1..600 mm by the layer library. An empty name becomes the Hungarian
 * material name. A mismatch with the wall thickness does not reject the save.
 *
 * Saved `quantityLines` also carry stairs (`LEPCSO`, m² and db), columns
 * (`PILLER`, db and m³), wall condition (`FALALLAPOT`, m²), layers
 * (`RETEGRAD`, m³ from the net wall face), furniture (`BERENDEZES`, db) and
 * the opening schedule (`KONSZIGNACIO`, db, label such as Ajtó 900×2100).
 * These are not wall area. An empty list omits the rows. Java summarizes
 * them and does not price them as drywall. schemaVersion stays 1. A document
 * without `quantityLines` is still measured from the walls.
 *
 * `kotesek` is optional. schemaVersion stays 1. A model without the field
 * still loads. A link is a view from a switch to a lamp, not a cable metre
 * and not a quantity line. A bad row is dropped.
 *
 * `eszkozTexturak` is optional. schemaVersion stays 1. A model without the
 * field still loads. It pairs a catalog device id with a texture key. The
 * planner cannot write `eszkoz_geometria`, so the choice lives here. An empty
 * list, a missing id, or an unknown key leaves the flat colour and does not
 * throw. The list is not a quantity line. A bad list is dropped.
 *
 * `spalettaMm` is optional on an opening. schemaVersion stays 1. A saved
 * opening without the field still loads with its wall and uses the default
 * reveal. A finite number stays. A bad value is dropped, not rejected.
 *
 * `hatter` is optional and sits on the wrapper, not inside the model.
 * `mmPerPixel` is millimetres per image pixel. `dataUrl` is omitted when the
 * raster was stored with `PUT /api/hatter-kep`.
 */
export interface BuildingDocument {
  model: BuildingModel;
  roomNames: Record<string, string>;
  quantityLines: QuantityLine[];
  hatter?: HatterDokumentum;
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
  const record = data as BuildingModel;
  if (Object.prototype.hasOwnProperty.call(record, "roofs")) {
    const roofs = normalizeRoofs((record as { roofs?: unknown }).roofs);
    if (roofs === undefined) delete record.roofs;
    else record.roofs = roofs;
  }
  if (Array.isArray(record.walls)) {
    normalizeFalAllapotok(record.walls);
    normalizeFalRetegsorok(record.walls);
  }
  if (Array.isArray(record.openings)) normalizeNyilasSpalettak(record.openings);
  assignButorok(record, record);
  assignSzerelvenyek(record, record);
  assignLepcsok(record, record);
  assignPillerek(record, record);
  assignMeresek(record, record);
  assignTengelyek(record, record);
  assignHelyisegKiosztas(record, record);
  assignFodemRetegek(record, record);
  assignKotesek(record, record);
  assignEszkozTexturak(record, record);
  return { ok: true, model: record };
}

export function buildingDocument(
  model: BuildingModel,
  roomNames: Readonly<Record<string, string>>,
  quantityLines: readonly QuantityLine[],
  hatter?: HatterDokumentum | null,
): BuildingDocument {
  const document: BuildingDocument = {
    model,
    roomNames: { ...roomNames },
    quantityLines: quantityLines.map((line) => ({ ...line })),
  };
  const stored = cleanHatter(hatter);
  if (stored) document.hatter = stored;
  return document;
}

/** Accepts the wrapper we PUT and a bare BuildingModel from GET. */
export function parseApiDocument(
  data: unknown,
): { ok: true; model: BuildingModel; roomNames: Record<string, string>; hatter: HatterDokumentum | null } | { ok: false; error: string } {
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
  const hatter = cleanHatter(wrapped ? root.hatter : source.hatter);
  return { ok: true, model: coerced.model, roomNames, hatter };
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
  normalizeFalAllapotok(walls);
  normalizeFalRetegsorok(walls);
  normalizeNyilasSpalettak(openings);
  const model: BuildingModel = {
    schemaVersion: 1,
    unit: "mm",
    name: typeof source.name === "string" ? source.name : "Új épület",
    nodes: nodes as BuildingModel["nodes"],
    walls: walls as BuildingModel["walls"],
    openings: openings as BuildingModel["openings"],
    surfaces: surfaces as BuildingModel["surfaces"],
    electrical: cleanElectricalList(electrical),
    routes: routes as BuildingModel["routes"],
  };
  if (Object.prototype.hasOwnProperty.call(source, "roofs")) {
    const roofs = normalizeRoofs(source.roofs);
    if (roofs !== undefined) model.roofs = roofs;
  }
  assignButorok(model, source);
  assignSzerelvenyek(model, source);
  assignLepcsok(model, source);
  assignPillerek(model, source);
  assignMeresek(model, source);
  assignTengelyek(model, source);
  assignHelyisegKiosztas(model, source);
  assignFodemRetegek(model, source);
  assignKotesek(model, source);
  assignEszkozTexturak(model, source);
  return { ok: true, model };
}

/**
 * Hiányzó mező marad hiányzó. Üres vagy hibás lista nem ír mintát.
 * Ismeretlen kulcs megmarad, a nézet sík színt ad, nem dob. schemaVersion 1.
 */
function assignEszkozTexturak(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "eszkozTexturak")) return;
  const lista = cleanEszkozTexturak((source as { eszkozTexturak?: unknown }).eszkozTexturak);
  if (!lista || lista.length === 0) {
    delete model.eszkozTexturak;
    return;
  }
  model.eszkozTexturak = lista;
}

function cleanEszkozTexturak(value: unknown): EszkozTextura[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const szerint = new Map<number, EszkozTextura>();
  for (const item of value) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const raw = item as Record<string, unknown>;
    const eszkozId = typeof raw.eszkozId === "number" ? raw.eszkozId : Number(raw.eszkozId);
    if (!Number.isFinite(eszkozId)) continue;
    if (raw.textura == null) {
      szerint.set(eszkozId, { eszkozId, textura: null });
      continue;
    }
    if (typeof raw.textura !== "string") continue;
    const kulcs = raw.textura.trim();
    szerint.set(eszkozId, { eszkozId, textura: kulcs === "" ? null : kulcs });
  }
  return [...szerint.values()];
}

/** Hiányzó mező marad hiányzó. Üres vagy hibás lista nem ír kötést. schemaVersion 1. */
function assignKotesek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "kotesek")) return;
  const lista = cleanKotesek((source as { kotesek?: unknown }).kotesek);
  if (!lista || lista.length === 0) {
    delete model.kotesek;
    return;
  }
  model.kotesek = lista;
}

function cleanKotesek(value: unknown): VillamosKotes[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lista: VillamosKotes[] = [];
  const latott = new Set<string>();
  for (const item of value) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const raw = item as Record<string, unknown>;
    const id = typeof raw.id === "string" ? raw.id.trim() : "";
    const kapcsoloId = typeof raw.kapcsoloId === "string" ? raw.kapcsoloId.trim() : "";
    const lampaId = typeof raw.lampaId === "string" ? raw.lampaId.trim() : "";
    if (!id || !kapcsoloId || !lampaId || latott.has(id)) continue;
    latott.add(id);
    lista.push({ id, kapcsoloId, lampaId });
  }
  return lista;
}

/** Missing mount fields stay missing. A bad optional field is dropped. schemaVersion stays 1. */
function cleanElectricalList(value: unknown[]): BuildingModel["electrical"] {
  const list: BuildingModel["electrical"] = [];
  for (const item of value) {
    const device = cleanElectrical(item);
    if (device) list.push(device);
  }
  return list;
}

function cleanElectrical(value: unknown): ElectricalDevice | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  const kind = raw.kind;
  if (kind !== "DUGALJ" && kind !== "KAPCSZO" && kind !== "LAMPA" && kind !== "SZEKRENY" && kind !== "KOTODOBOZ") {
    return null;
  }
  const x = typeof raw.x === "number" ? raw.x : Number(raw.x);
  const y = typeof raw.y === "number" ? raw.y : Number(raw.y);
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  const id = typeof raw.id === "string" && raw.id.trim() ? raw.id : "";
  if (!id) return null;
  const eszkozRaw = raw.eszkozId;
  const eszkozId = eszkozRaw == null || eszkozRaw === ""
    ? null
    : typeof eszkozRaw === "number" && Number.isFinite(eszkozRaw)
      ? eszkozRaw
      : Number.isFinite(Number(eszkozRaw))
        ? Number(eszkozRaw)
        : null;
  const roomId = typeof raw.roomId === "string" ? raw.roomId : null;
  const device: ElectricalDevice = { id, roomId, eszkozId, kind, x, y };
  if (typeof raw.wallId === "string" && raw.wallId.trim()) device.wallId = raw.wallId;
  if (typeof raw.offsetMm === "number" && Number.isFinite(raw.offsetMm)) device.offsetMm = raw.offsetMm;
  if (typeof raw.mountMm === "number" && Number.isFinite(raw.mountMm)) device.mountMm = raw.mountMm;
  if (raw.faceSide === 1 || raw.faceSide === -1) device.faceSide = raw.faceSide;
  if (raw.ceiling === true) device.ceiling = true;
  if (typeof raw.forrasId === "string" && raw.forrasId.trim()) device.forrasId = raw.forrasId.trim();
  return device;
}

function assignHelyisegKiosztas(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "helyisegKiosztas")) return;
  const lista = normalizeHelyisegKiosztas((source as { helyisegKiosztas?: unknown }).helyisegKiosztas);
  if (lista === undefined || lista.length === 0) delete model.helyisegKiosztas;
  else model.helyisegKiosztas = lista;
}

/** Hiányzó mező marad hiányzó: a régi terv üres födémlistával tölt. Hibás sor kiesik. */
function assignFodemRetegek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "fodemRetegek")) return;
  const lista = normalizeFodemRetegek((source as { fodemRetegek?: unknown }).fodemRetegek);
  if (!lista || lista.length === 0) delete model.fodemRetegek;
  else model.fodemRetegek = lista;
}

function normalizeFodemRetegek(value: unknown): FodemRetegek[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lista: FodemRetegek[] = [];
  for (const item of value) {
    const sor = normalizeFodemSor(item);
    if (sor) lista.push(sor);
  }
  return lista;
}

function normalizeFodemSor(value: unknown): FodemRetegek | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.roomId !== "string" || raw.roomId.trim() === "") return null;
  if (!Array.isArray(raw.retegek)) return null;
  const retegek: FodemReteg[] = [];
  for (const item of raw.retegek) {
    const reteg = normalizeFodemReteg(item);
    if (reteg) retegek.push(reteg);
  }
  if (retegek.length === 0) return null;
  return { roomId: raw.roomId, retegek };
}

function normalizeFodemReteg(value: unknown): FodemReteg | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  const eszkozId = typeof raw.eszkozId === "number" ? raw.eszkozId : Number(raw.eszkozId);
  if (!Number.isFinite(eszkozId)) return null;
  const thickness = typeof raw.thicknessMm === "number" ? raw.thicknessMm : Number(raw.thicknessMm);
  if (!Number.isFinite(thickness)) return null;
  const nev = typeof raw.nev === "string" && raw.nev.trim() !== "" ? raw.nev.trim() : "Réteg";
  const szerep = typeof raw.szerep === "string" && raw.szerep.trim() !== "" ? raw.szerep.trim() : null;
  return {
    id: raw.id.trim(),
    eszkozId,
    nev,
    thicknessMm: clampFodemMm(thickness),
    szerep,
  };
}

function normalizeHelyisegKiosztas(value: unknown): HelyisegKiosztas[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lista: HelyisegKiosztas[] = [];
  const latott = new Set<string>();
  for (const item of value) {
    const sor = normalizeHelyisegSor(item);
    if (!sor || latott.has(sor.roomId)) continue;
    latott.add(sor.roomId);
    lista.push(sor);
  }
  return lista;
}

function normalizeHelyisegSor(value: unknown): HelyisegKiosztas | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.roomId !== "string" || raw.roomId.trim() === "") return null;
  const falFestekId = optionalEszkozId(raw, "falFestekId");
  const mennyezetFestekId = optionalEszkozId(raw, "mennyezetFestekId");
  const padloBurkolatId = optionalEszkozId(raw, "padloBurkolatId");
  if (falFestekId === undefined || mennyezetFestekId === undefined || padloBurkolatId === undefined) return null;
  const sor: HelyisegKiosztas = { roomId: raw.roomId };
  if (falFestekId !== null) sor.falFestekId = falFestekId;
  if (mennyezetFestekId !== null) sor.mennyezetFestekId = mennyezetFestekId;
  if (padloBurkolatId !== null) sor.padloBurkolatId = padloBurkolatId;
  const padloLerakas = optionalLerakas(raw.padloLerakas);
  const padloLapIrany = optionalLapIrany(raw.padloLapIrany);
  if (padloLerakas) sor.padloLerakas = padloLerakas;
  if (padloLapIrany) sor.padloLapIrany = padloLapIrany;
  if (
    sor.falFestekId == null
    && sor.mennyezetFestekId == null
    && sor.padloBurkolatId == null
    && sor.padloLerakas == null
    && sor.padloLapIrany == null
  ) return null;
  return sor;
}

function optionalLerakas(value: unknown): "HALO" | "KOTES" | "HARMAD" | null {
  if (value === "HALO" || value === "KOTES" || value === "HARMAD") return value;
  return null;
}

function optionalLapIrany(value: unknown): "X" | "Y" | null {
  if (value === "X" || value === "Y") return value;
  return null;
}

/** Missing or null is empty. A non-finite value drops the room row. */
function optionalEszkozId(raw: Record<string, unknown>, kulcs: string): number | null | undefined {
  if (!Object.prototype.hasOwnProperty.call(raw, kulcs) || raw[kulcs] === null) return null;
  const value = raw[kulcs];
  if (typeof value !== "number" || !Number.isFinite(value)) return undefined;
  return value;
}

const FAL_ALLAPOT_HALMAZ: ReadonlySet<string> = new Set(FAL_ALLAPOTOK);

/** Hiányzó állapot marad hiányzó. Ismeretlen érték Új, a mező megmarad. */
function normalizeFalAllapotok(walls: unknown[]): void {
  for (const item of walls) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const wall = item as Record<string, unknown>;
    if (!Object.prototype.hasOwnProperty.call(wall, "allapot")) continue;
    if (typeof wall.allapot === "string" && FAL_ALLAPOT_HALMAZ.has(wall.allapot)) continue;
    wall.allapot = "UJ" satisfies FalAllapot;
  }
}

/** Hiányzó spaletta marad hiányzó. Nem véges szám kiesik, a nyílás betölt. */
function normalizeNyilasSpalettak(openings: unknown[]): void {
  for (const item of openings) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const opening = item as Record<string, unknown>;
    if (!Object.prototype.hasOwnProperty.call(opening, "spalettaMm")) continue;
    const value = opening.spalettaMm;
    if (typeof value === "number" && Number.isFinite(value)) continue;
    delete opening.spalettaMm;
  }
}

/** Hibás réteg kiesik. A vastagság 1..600 mm. Nem tömb mező törlődik. */
function normalizeFalRetegsorok(walls: unknown[]): void {
  for (const item of walls) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const wall = item as Record<string, unknown>;
    if (!Object.prototype.hasOwnProperty.call(wall, "retegek")) continue;
    const retegek = normalizeRetegLista(wall.retegek);
    if (retegek === undefined) delete wall.retegek;
    else wall.retegek = retegek;
  }
}

function normalizeRetegLista(value: unknown): Reteg[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const retegek: Reteg[] = [];
  for (const item of value) {
    const reteg = normalizeReteg(item);
    if (reteg) retegek.push(reteg);
  }
  return retegek;
}

function normalizeReteg(value: unknown): Reteg | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || typeof raw.thicknessMm !== "number") return null;
  const nev = typeof raw.nev === "string" ? raw.nev : undefined;
  return createReteg({
    id: raw.id,
    anyag: raw.anyag as RetegAnyag,
    thicknessMm: raw.thicknessMm,
    nev,
  });
}

function assignLepcsok(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "lepcok")) return;
  const lepcok = normalizeLepcsok((source as { lepcok?: unknown }).lepcok);
  if (lepcok === undefined) delete model.lepcok;
  else model.lepcok = lepcok;
}

function assignPillerek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "pillerek")) return;
  const pillerek = normalizePillerek((source as { pillerek?: unknown }).pillerek);
  if (pillerek === undefined) delete model.pillerek;
  else model.pillerek = pillerek;
}

function normalizeLepcsok(value: unknown): Lepcso[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lepcok: Lepcso[] = [];
  for (const item of value) {
    const lepcso = normalizeLepcso(item);
    if (lepcso) lepcok.push(lepcso);
  }
  return lepcok;
}

function normalizeLepcso(value: unknown): Lepcso | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  const x = finiteNumber(raw.x);
  const y = finiteNumber(raw.y);
  const widthMm = storedNumber(raw.widthMm);
  const riseMm = storedNumber(raw.riseMm);
  const runMm = storedNumber(raw.runMm);
  const stepCount = storedNumber(raw.stepCount);
  const rotationDeg = storedNumber(raw.rotationDeg);
  if (
    x === null
    || y === null
    || widthMm === null
    || riseMm === null
    || runMm === null
    || stepCount === null
    || rotationDeg === null
  ) {
    return null;
  }
  return createLepcso({ id: raw.id, x, y, widthMm, riseMm, runMm, stepCount, rotationDeg });
}

function normalizePillerek(value: unknown): Piller[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const pillerek: Piller[] = [];
  for (const item of value) {
    const piller = normalizePiller(item);
    if (piller) pillerek.push(piller);
  }
  return pillerek;
}

function normalizePiller(value: unknown): Piller | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  const x = finiteNumber(raw.x);
  const y = finiteNumber(raw.y);
  const widthMm = storedNumber(raw.widthMm);
  const depthMm = storedNumber(raw.depthMm);
  const heightMm = storedNumber(raw.heightMm);
  const rotationDeg = storedNumber(raw.rotationDeg);
  if (x === null || y === null || widthMm === null || depthMm === null || heightMm === null || rotationDeg === null) {
    return null;
  }
  const kind = raw.kind === "TEGLALAP" || raw.kind === "KOR" ? raw.kind : raw.kind === undefined ? undefined : null;
  if (kind === null) return null;
  return createPiller({ id: raw.id, x, y, widthMm, depthMm, heightMm, rotationDeg, kind });
}

/** Hiányzó mező az alapérték. Jelen lévő, nem véges szám kiejti az elemet. */
function storedNumber(value: unknown): number | undefined | null {
  if (value === undefined) return undefined;
  return finiteNumber(value);
}

function assignTengelyek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "tengelyek")) return;
  const tengelyek = normalizeTengelyek((source as { tengelyek?: unknown }).tengelyek);
  if (tengelyek === undefined) delete model.tengelyek;
  else model.tengelyek = tengelyek;
}

function normalizeTengelyek(value: unknown): Tengely[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const tengelyek: Tengely[] = [];
  const ids = new Set<string>();
  for (const item of value) {
    const tengely = normalizeTengely(item);
    if (!tengely || ids.has(tengely.id)) continue;
    ids.add(tengely.id);
    tengelyek.push(tengely);
  }
  return feliratoz(tengelyek);
}

function normalizeTengely(value: unknown): Tengely | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  if (raw.orientation !== "H" && raw.orientation !== "V") return null;
  if (typeof raw.positionMm !== "number" || !Number.isFinite(raw.positionMm)) return null;
  const label = typeof raw.label === "string" ? raw.label : "";
  return { id: raw.id, orientation: raw.orientation, positionMm: raw.positionMm, label };
}

function assignMeresek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "meresek")) return;
  const meresek = normalizeMeresek((source as { meresek?: unknown }).meresek);
  if (meresek === undefined) delete model.meresek;
  else model.meresek = meresek;
}

function normalizeMeresek(value: unknown): Meres[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const meresek: Meres[] = [];
  for (const item of value) {
    const meres = normalizeMeres(item);
    if (meres) meresek.push(meres);
  }
  return meresek;
}

function normalizeMeres(value: unknown): Meres | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  if (raw.fajta !== "tavolsag" && raw.fajta !== "terulet" && raw.fajta !== "szog") return null;
  if (!Array.isArray(raw.pontok)) return null;
  const pontok: { x: number; y: number }[] = [];
  for (const pont of raw.pontok) {
    if (!pont || typeof pont !== "object" || Array.isArray(pont)) return null;
    const hely = pont as Record<string, unknown>;
    if (typeof hely.x !== "number" || typeof hely.y !== "number") return null;
    if (!Number.isFinite(hely.x) || !Number.isFinite(hely.y)) return null;
    pontok.push({ x: hely.x, y: hely.y });
  }
  if (raw.fajta === "tavolsag" && pontok.length < 2) return null;
  if ((raw.fajta === "terulet" || raw.fajta === "szog") && pontok.length < 3) return null;
  return { id: raw.id, fajta: raw.fajta, pontok };
}

function assignButorok(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "butorok")) return;
  const butorok = normalizeButorok((source as { butorok?: unknown }).butorok);
  if (butorok === undefined) delete model.butorok;
  else model.butorok = butorok;
}

function normalizeButorok(value: unknown): Butor[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const butorok: Butor[] = [];
  for (const item of value) {
    const butor = normalizeButor(item);
    if (butor) butorok.push(butor);
  }
  return butorok;
}

function normalizeButor(value: unknown): Butor | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  if (typeof raw.id !== "string" || raw.id.trim() === "") return null;
  if (typeof raw.kind !== "string" || !isButorKind(raw.kind)) return null;
  const eszkozId = readStoredEszkozId(raw.eszkozId);
  if (eszkozId === undefined) return null;
  const x = finiteNumber(raw.x);
  const y = finiteNumber(raw.y);
  const widthMm = finiteNumber(raw.widthMm);
  const depthMm = finiteNumber(raw.depthMm);
  const heightMm = finiteNumber(raw.heightMm);
  const rotationDeg = finiteNumber(raw.rotationDeg);
  if (
    x === null
    || y === null
    || widthMm === null
    || depthMm === null
    || heightMm === null
    || rotationDeg === null
  ) {
    return null;
  }
  const butor = setSize(
    { id: raw.id, kind: raw.kind, eszkozId, x, y, widthMm, depthMm, heightMm, rotationDeg },
    widthMm,
    depthMm,
    heightMm,
  );
  if (typeof raw.name === "string" && raw.name.trim() !== "") butor.name = raw.name.trim();
  if (typeof raw.wallId === "string" && raw.wallId.trim() !== "") {
    butor.wallId = raw.wallId;
    if (typeof raw.offsetMm === "number" && Number.isFinite(raw.offsetMm)) butor.offsetMm = raw.offsetMm;
    if (raw.faceSide === 1 || raw.faceSide === -1) butor.faceSide = raw.faceSide;
  }
  return butor;
}

function assignSzerelvenyek(model: BuildingModel, source: object): void {
  if (!Object.prototype.hasOwnProperty.call(source, "szerelvenyek")) return;
  const lista = normalizeSzerelvenyek((source as { szerelvenyek?: unknown }).szerelvenyek);
  if (lista === undefined) delete model.szerelvenyek;
  else model.szerelvenyek = lista;
}

function normalizeSzerelvenyek(value: unknown): GepeszetSzerelveny[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lista: GepeszetSzerelveny[] = [];
  for (const item of value) {
    const szerelveny = olvasSzerelveny(item);
    if (szerelveny) lista.push(szerelveny);
  }
  return lista;
}

function readStoredEszkozId(value: unknown): number | null | undefined {
  if (value === undefined || value === null) return null;
  if (typeof value === "number" && Number.isFinite(value)) return value;
  return undefined;
}

function finiteNumber(value: unknown): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function normalizeRoofs(value: unknown): Roof[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const roofs: Roof[] = [];
  for (const item of value) {
    const roof = normalizeRoof(item);
    if (roof) roofs.push(roof);
  }
  return roofs;
}

function normalizeRoof(value: unknown): Roof | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const roof = value as Partial<Roof>;
  if (typeof roof.id !== "string" || roof.id.trim() === "") return null;
  if (roof.kind !== "LAPOS" && roof.kind !== "NYEREG") return null;
  const eszkozId = typeof roof.eszkozId === "number" && Number.isFinite(roof.eszkozId) ? roof.eszkozId : null;
  const roomIds = Array.isArray(roof.roomIds) ? roof.roomIds.filter((id): id is string => typeof id === "string") : [];
  const pitchPermille = typeof roof.pitchPermille === "number" && Number.isFinite(roof.pitchPermille) ? roof.pitchPermille : 0;
  const eaveMm = typeof roof.eaveMm === "number" && Number.isFinite(roof.eaveMm) ? roof.eaveMm : 0;
  return { id: roof.id, kind: roof.kind, eszkozId, roomIds, pitchPermille, eaveMm };
}

function arrayOrEmpty(value: unknown): unknown[] | null {
  if (value === undefined) return [];
  if (Array.isArray(value)) return value;
  return null;
}

export function cleanHatter(value: unknown): HatterDokumentum | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const raw = value as Record<string, unknown>;
  const mmPerPixel = typeof raw.mmPerPixel === "number" ? raw.mmPerPixel : Number.NaN;
  if (!Number.isFinite(mmPerPixel) || mmPerPixel <= 0) return null;
  const contentType = typeof raw.contentType === "string" && raw.contentType.trim()
    ? raw.contentType.trim()
    : "image/png";
  const dataUrl = typeof raw.dataUrl === "string" && raw.dataUrl.startsWith("data:image/")
    ? raw.dataUrl
    : undefined;
  return dataUrl ? { mmPerPixel, contentType, dataUrl } : { mmPerPixel, contentType };
}

function readNameMap(value: unknown): Record<string, string> {
  if (!value || typeof value !== "object" || Array.isArray(value)) return {};
  const names: Record<string, string> = {};
  for (const [key, item] of Object.entries(value)) {
    if (typeof item === "string") names[key] = item;
  }
  return names;
}
