/**
 * Bútor a schemaVersion 1 modellen, milliméterben.
 * A `butorok` mező opcionális: a lista nélküli modell továbbra is 1-es séma.
 */

import { KONYHA_DEFAULT_MM, KONYHA_FAJTAK } from "../konyha/fajtak";

export const BUTOR_KINDS = [
  "AGY",
  "KANAPE",
  "SZEKRENY",
  "LAMPATEST",
  "ASZTAL",
  "SZEK",
  "KAD",
  "SAROKKAD",
  "FALIWC",
  "ALLOWC",
  "ZUHANYZO",
  "FURDOBUTOR",
  "KEZMOSO",
  "DUPLAKEZMOSO",
  "CSAP",
  ...KONYHA_FAJTAK,
] as const;

export type ButorKind = (typeof BUTOR_KINDS)[number];

export interface Butor {
  id: string;
  kind: ButorKind;
  eszkozId: number | null;
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  heightMm: number;
  rotationDeg: number;
  /**
   * Optional catalog name. schemaVersion stays 1: a saved piece without
   * this field still loads, and the kind label is used instead.
   */
  name?: string;
  /**
   * Optional wall binding. schemaVersion stays 1. A missing wallId means
   * the piece stands on the floor. `offsetMm` is the centre along the wall.
   */
  wallId?: string;
  offsetMm?: number;
  faceSide?: 1 | -1;
}

/** Szélesség × mélység × magasság, mm. */
export const BUTOR_DEFAULT_MM: Record<ButorKind, Pick<Butor, "widthMm" | "depthMm" | "heightMm">> = {
  AGY: { widthMm: 2000, depthMm: 1600, heightMm: 450 },
  KANAPE: { widthMm: 2200, depthMm: 900, heightMm: 850 },
  SZEKRENY: { widthMm: 1200, depthMm: 600, heightMm: 2200 },
  LAMPATEST: { widthMm: 200, depthMm: 200, heightMm: 1600 },
  ASZTAL: { widthMm: 1400, depthMm: 800, heightMm: 750 },
  SZEK: { widthMm: 450, depthMm: 450, heightMm: 900 },
  KAD: { widthMm: 1700, depthMm: 750, heightMm: 580 },
  SAROKKAD: { widthMm: 1400, depthMm: 1400, heightMm: 580 },
  FALIWC: { widthMm: 370, depthMm: 540, heightMm: 400 },
  ALLOWC: { widthMm: 380, depthMm: 680, heightMm: 800 },
  ZUHANYZO: { widthMm: 900, depthMm: 900, heightMm: 2000 },
  FURDOBUTOR: { widthMm: 800, depthMm: 460, heightMm: 850 },
  KEZMOSO: { widthMm: 600, depthMm: 480, heightMm: 850 },
  DUPLAKEZMOSO: { widthMm: 1200, depthMm: 500, heightMm: 850 },
  CSAP: { widthMm: 160, depthMm: 200, heightMm: 280 },
  ...KONYHA_DEFAULT_MM,
};

export const BUTOR_MIN_MM = 50;
export const BUTOR_MAX_MM = 6000;

/** Forgatás rács, ha a hívó kéri. Enélkül a szög szabad. */
export const BUTOR_SNAP_DEG = 15;

export interface ButorDraft {
  id: string;
  kind: ButorKind;
  x: number;
  y: number;
  eszkozId?: number | null;
  widthMm?: number;
  depthMm?: number;
  heightMm?: number;
  rotationDeg?: number;
}

/**
 * Katalógusméret, (x, y), eszkozId alapból null, forgatás 0.
 * A megadott oldalhosszak a 50..6000 mm sávba kerülnek. Hibás adatnál null.
 */
export function createButor(draft: ButorDraft): Butor | null {
  if (!isButorKind(draft.kind)) return null;
  if (typeof draft.id !== "string" || draft.id.trim() === "") return null;
  if (!Number.isFinite(draft.x) || !Number.isFinite(draft.y)) return null;
  const eszkozId = readEszkozId(draft.eszkozId);
  if (eszkozId === undefined) return null;
  const size = BUTOR_DEFAULT_MM[draft.kind];
  const widthMm = draft.widthMm ?? size.widthMm;
  const depthMm = draft.depthMm ?? size.depthMm;
  const heightMm = draft.heightMm ?? size.heightMm;
  const rotationDeg = draft.rotationDeg ?? 0;
  if (!Number.isFinite(widthMm) || !Number.isFinite(depthMm) || !Number.isFinite(heightMm)) return null;
  if (!Number.isFinite(rotationDeg)) return null;
  return setSize(
    {
      id: draft.id,
      kind: draft.kind,
      eszkozId,
      x: draft.x,
      y: draft.y,
      widthMm: size.widthMm,
      depthMm: size.depthMm,
      heightMm: size.heightMm,
      rotationDeg,
    },
    widthMm,
    depthMm,
    heightMm,
  );
}

/**
 * Mindhárom oldalt a 50..6000 mm sávba szorítja. Nem véges oldalnál a bútor változatlan.
 * A másik mező (hely, szög, fajta, eszköz) megmarad.
 */
export function setSize(butor: Butor, widthMm: number, depthMm: number, heightMm: number): Butor {
  const width = clampSide(widthMm);
  const depth = clampSide(depthMm);
  const height = clampSide(heightMm);
  if (width === null || depth === null || height === null) return butor;
  if (butor.widthMm === width && butor.depthMm === depth && butor.heightMm === height) return butor;
  return { ...copyButor(butor), widthMm: width, depthMm: depth, heightMm: height };
}

/**
 * A `rotationDeg` mezőt erre a szögre állítja (nem hozzáad).
 * `snap` igaznál a legközelebbi 15°-os többszörös; különben a megadott szög marad.
 * Nem véges szögnél a bútor változatlan. A szög nincs 0..360-ra tekerve.
 */
export function rotate(butor: Butor, rotationDeg: number, snap = false): Butor {
  if (!Number.isFinite(rotationDeg)) return butor;
  const next = snap ? snapDeg(rotationDeg) : rotationDeg;
  if (butor.rotationDeg === next) return butor;
  return { ...copyButor(butor), rotationDeg: next };
}

/** schemaVersion 1 modell, opcionális `butorok` listával. A mező hiányozhat. */
export type PlacedModel<T> = T & { schemaVersion: 1; butorok?: Butor[] };

/**
 * A bútort a `butorok` lista végére másolja.
 * A mező hiányozhat: ilyenkor új tömb készül, a schemaVersion 1 marad.
 * Hibás bútor, idegen séma vagy foglalt id esetén a modell ugyanaz az objektum.
 */
export function place<T extends { schemaVersion: 1; butorok?: readonly Butor[] }>(
  model: T,
  butor: Butor,
): PlacedModel<T> {
  if (model.schemaVersion !== 1) return model as PlacedModel<T>;
  const stored = readButor(butor);
  if (!stored) return model as PlacedModel<T>;
  const existing = model.butorok;
  if (existing !== undefined && !Array.isArray(existing)) return model as PlacedModel<T>;
  if ((existing ?? []).some((item) => item?.id === stored.id)) return model as PlacedModel<T>;

  const next = structuredClone(model) as PlacedModel<T>;
  const list = Array.isArray(next.butorok) ? [...next.butorok] : [];
  list.push(stored);
  next.butorok = list;
  next.schemaVersion = 1;
  return next;
}

export function isButorKind(value: string): value is ButorKind {
  return (BUTOR_KINDS as readonly string[]).includes(value);
}

function readEszkozId(value: number | null | undefined): number | null | undefined {
  if (value === undefined || value === null) return null;
  if (typeof value === "number" && Number.isFinite(value)) return value;
  return undefined;
}

function readButor(value: Butor): Butor | null {
  if (!value || typeof value !== "object") return null;
  if (typeof value.id !== "string" || value.id.trim() === "") return null;
  if (!isButorKind(value.kind)) return null;
  const eszkozId = readEszkozId(value.eszkozId);
  if (eszkozId === undefined || value.eszkozId === undefined) return null;
  if (!Number.isFinite(value.x) || !Number.isFinite(value.y)) return null;
  if (!Number.isFinite(value.widthMm) || !Number.isFinite(value.depthMm) || !Number.isFinite(value.heightMm)) {
    return null;
  }
  if (!Number.isFinite(value.rotationDeg)) return null;
  return copyButor({ ...value, id: value.id, eszkozId });
}

function copyButor(butor: Butor): Butor {
  const name = typeof butor.name === "string" && butor.name.trim() !== "" ? butor.name : undefined;
  return {
    id: butor.id,
    kind: butor.kind,
    eszkozId: butor.eszkozId,
    x: butor.x,
    y: butor.y,
    widthMm: butor.widthMm,
    depthMm: butor.depthMm,
    heightMm: butor.heightMm,
    rotationDeg: butor.rotationDeg,
    ...(name ? { name } : {}),
    ...(butor.wallId
      ? {
        wallId: butor.wallId,
        ...(typeof butor.offsetMm === "number" ? { offsetMm: butor.offsetMm } : {}),
        ...(butor.faceSide === 1 || butor.faceSide === -1 ? { faceSide: butor.faceSide } : {}),
      }
      : {}),
  };
}

function clampSide(mm: number): number | null {
  if (!Number.isFinite(mm)) return null;
  if (mm < BUTOR_MIN_MM) return BUTOR_MIN_MM;
  if (mm > BUTOR_MAX_MM) return BUTOR_MAX_MM;
  return mm;
}

function snapDeg(degrees: number): number {
  const snapped = Math.round(degrees / BUTOR_SNAP_DEG) * BUTOR_SNAP_DEG;
  return snapped === 0 ? 0 : snapped;
}
