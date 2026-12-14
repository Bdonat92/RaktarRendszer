/**
 * Generálkivitelezési pillér a közös BuildingModel sémán kívül.
 * Méret milliméterben. A mennyiség egy darab, alapterület (m²) és betontérfogat (m³).
 * Körpillérnél a widthMm az átmérő; létrehozás után a depthMm ugyanaz az érték.
 */

export const PILLER_KINDS = ["TEGLALAP", "KOR"] as const;

export type PillerKind = (typeof PILLER_KINDS)[number];

/** Oldalhossz és körátmérő, mm. */
export const PILLER_OLDAL_MIN_MM = 100;
export const PILLER_OLDAL_MAX_MM = 1500;

/** Pillérmagasság, mm. */
export const PILLER_MAGASSAG_MIN_MM = 200;
export const PILLER_MAGASSAG_MAX_MM = 12000;

/** Alaprajzi téglalap pillér: 300 × 300 × 2700 mm. */
export const PILLER_ALAP_MM = {
  widthMm: 300,
  depthMm: 300,
  heightMm: 2700,
} as const;

export interface Piller {
  id: string;
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  heightMm: number;
  rotationDeg: number;
  kind: PillerKind;
}

export interface PillerDraft {
  id: string;
  x: number;
  y: number;
  widthMm?: number;
  depthMm?: number;
  heightMm?: number;
  rotationDeg?: number;
  kind?: PillerKind;
}

export interface PillerMennyiseg {
  db: 1;
  footprintM2: number;
  volumeM3: number;
  label: string;
}

export interface PillerOsszeg {
  db: number;
  volumeM3: number;
}

const MM2_PER_M2 = 1e6;

/**
 * Katalógusméret, ha a draft nem ad oldalt vagy magasságot.
 * A megadott oldal és az átmérő 100..1500 mm, a magasság 200..12000 mm.
 * Körnél a widthMm az átmérő, a depthMm létrehozás után ugyanaz.
 * Hibás id, fajta vagy nem véges szám esetén null.
 */
export function createPiller(draft: PillerDraft): Piller | null {
  if (draft === null || typeof draft !== "object") return null;
  if (typeof draft.id !== "string" || draft.id.trim() === "") return null;
  if (!Number.isFinite(draft.x) || !Number.isFinite(draft.y)) return null;
  const kind = readKind(draft.kind);
  if (!kind) return null;
  const rotationDeg = draft.rotationDeg ?? 0;
  if (!Number.isFinite(rotationDeg)) return null;

  const heightSource = draft.heightMm ?? PILLER_ALAP_MM.heightMm;
  if (!Number.isFinite(heightSource)) return null;
  const heightMm = clampMagassag(heightSource);

  let widthMm: number;
  let depthMm: number;
  if (kind === "KOR") {
    const diameterSource = draft.widthMm ?? draft.depthMm ?? PILLER_ALAP_MM.widthMm;
    if (!Number.isFinite(diameterSource)) return null;
    const diameter = clampOldal(diameterSource);
    widthMm = diameter;
    depthMm = diameter;
  } else {
    const widthSource = draft.widthMm ?? PILLER_ALAP_MM.widthMm;
    const depthSource = draft.depthMm ?? PILLER_ALAP_MM.depthMm;
    if (!Number.isFinite(widthSource) || !Number.isFinite(depthSource)) return null;
    widthMm = clampOldal(widthSource);
    depthMm = clampOldal(depthSource);
  }

  return {
    id: draft.id,
    x: draft.x,
    y: draft.y,
    widthMm,
    depthMm,
    heightMm,
    rotationDeg,
    kind,
  };
}

/**
 * Egy pillér: 1 db, alapterület m², betontérfogat m³.
 * Téglalap: szélesség × mélység. Kör: π·(átmérő/2)², az átmérő a widthMm.
 * A térfogat a 3 tizedesre kerekített alapterület × magasság (m).
 * Mindkét mennyiség szám, 3 tizedesre kerekítve.
 */
export function pillerMennyiseg(p: Piller): PillerMennyiseg {
  if (p.kind !== "TEGLALAP" && p.kind !== "KOR") {
    return { db: 1, footprintM2: 0, volumeM3: 0, label: "Pillér" };
  }
  if (!Number.isFinite(p.widthMm) || !Number.isFinite(p.depthMm) || !Number.isFinite(p.heightMm)) {
    return { db: 1, footprintM2: 0, volumeM3: 0, label: "Pillér" };
  }

  const rawFootprintM2 =
    p.kind === "KOR" ? (Math.PI * (p.widthMm / 2) ** 2) / MM2_PER_M2 : (p.widthMm * p.depthMm) / MM2_PER_M2;
  const footprintM2 = round3(rawFootprintM2);
  const volumeM3 = round3(footprintM2 * (p.heightMm / 1000));
  return { db: 1, footprintM2, volumeM3, label: pillerLabel(p) };
}

/**
 * Lista összege: darabszám és betontérfogat m³.
 * A nem pillér, a sávon kívüli és a körnél eltérő átmérőjű elem kimarad.
 */
export function pillerOsszes(lista: readonly unknown[] | null | undefined): PillerOsszeg {
  if (!Array.isArray(lista) || lista.length === 0) return { db: 0, volumeM3: 0 };
  let db = 0;
  let volumeM3 = 0;
  for (const item of lista) {
    if (!isPiller(item)) continue;
    db += 1;
    volumeM3 += pillerMennyiseg(item).volumeM3;
  }
  return { db, volumeM3: round3(volumeM3) };
}

/** Kész, sávon belüli pillér. Körnél a két átmérő megegyezik. */
export function isPiller(value: unknown): value is Piller {
  if (value === null || typeof value !== "object") return false;
  const p = value as Partial<Piller>;
  if (typeof p.id !== "string" || p.id.trim() === "") return false;
  if (p.kind !== "TEGLALAP" && p.kind !== "KOR") return false;
  if (!Number.isFinite(p.x) || !Number.isFinite(p.y) || !Number.isFinite(p.rotationDeg)) return false;
  const widthMm = p.widthMm;
  const depthMm = p.depthMm;
  const heightMm = p.heightMm;
  if (typeof widthMm !== "number" || typeof depthMm !== "number" || typeof heightMm !== "number") return false;
  if (!Number.isFinite(widthMm) || !Number.isFinite(depthMm) || !Number.isFinite(heightMm)) return false;
  if (!oldalASavban(widthMm) || !oldalASavban(depthMm) || !magassagASavban(heightMm)) return false;
  if (p.kind === "KOR" && widthMm !== depthMm) return false;
  return true;
}

function readKind(kind: unknown): PillerKind | null {
  if (kind === undefined) return "TEGLALAP";
  if (kind === "TEGLALAP" || kind === "KOR") return kind;
  return null;
}

function clampOldal(mm: number): number {
  if (mm < PILLER_OLDAL_MIN_MM) return PILLER_OLDAL_MIN_MM;
  if (mm > PILLER_OLDAL_MAX_MM) return PILLER_OLDAL_MAX_MM;
  return mm;
}

function clampMagassag(mm: number): number {
  if (mm < PILLER_MAGASSAG_MIN_MM) return PILLER_MAGASSAG_MIN_MM;
  if (mm > PILLER_MAGASSAG_MAX_MM) return PILLER_MAGASSAG_MAX_MM;
  return mm;
}

function oldalASavban(mm: number): boolean {
  return mm >= PILLER_OLDAL_MIN_MM && mm <= PILLER_OLDAL_MAX_MM;
}

function magassagASavban(mm: number): boolean {
  return mm >= PILLER_MAGASSAG_MIN_MM && mm <= PILLER_MAGASSAG_MAX_MM;
}

function pillerLabel(p: Pick<Piller, "kind" | "widthMm" | "depthMm">): string {
  if (p.kind === "KOR") return `Pillér Ø${formatMm(p.widthMm)}`;
  return `Pillér ${formatMm(p.widthMm)}×${formatMm(p.depthMm)}`;
}

function formatMm(mm: number): string {
  return Number.isInteger(mm) ? mm.toFixed(0) : String(mm);
}

function round3(value: number): number {
  if (!Number.isFinite(value)) return 0;
  return Math.round(value * 1000 + Math.sign(value) * 1e-8) / 1000;
}
