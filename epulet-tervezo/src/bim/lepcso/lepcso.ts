/**
 * Egykarú, egyenes lépcső a generálkivitelezési mennyiséghez.
 * Nem része a BuildingModel sémának: önálló példány, alaprajzi helye (x, y).
 * A kar szélessége, a fellépés, a belépés és a fokszám a megadott sávba kerül.
 * A 2f+b arány csak figyelmeztet, a lépcsőt nem utasítja el.
 */

export const LEPCSO_WIDTH_MIN_MM = 600;
export const LEPCSO_WIDTH_MAX_MM = 2000;
export const LEPCSO_RISE_MIN_MM = 140;
export const LEPCSO_RISE_MAX_MM = 200;
export const LEPCSO_RUN_MIN_MM = 220;
export const LEPCSO_RUN_MAX_MM = 320;
export const LEPCSO_STEP_MIN = 3;
export const LEPCSO_STEP_MAX = 30;

/** Kényelmi sáv: 2 × fellépés + belépés, mm. A határok még jók. */
export const LEPCSO_RATIO_MIN_MM = 590;
export const LEPCSO_RATIO_MAX_MM = 650;

export const LEPCSO_DEFAULT_WIDTH_MM = 1000;
export const LEPCSO_DEFAULT_RISE_MM = 170;
export const LEPCSO_DEFAULT_RUN_MM = 270;
export const LEPCSO_DEFAULT_STEP_COUNT = 16;
export const LEPCSO_DEFAULT_ROTATION_DEG = 0;

export const LEPCSO_RATIO_WARNING =
  "A lépés aránya a 2f+b 590..650 mm sávon kívül van.";

export interface Lepcso {
  id: string;
  x: number;
  y: number;
  /** Kar szélessége, mm. */
  widthMm: number;
  /** Egy fellépés magassága, mm. */
  riseMm: number;
  /** Egy belépés mélysége, mm. */
  runMm: number;
  stepCount: number;
  /** Szabad szög, fok. Nincs 15°-os rácsra kerekítve. */
  rotationDeg: number;
}

/** Kötelező az id és a hely. A többi mező hiányában az alapérték él. */
export interface LepcsoResz {
  id: string;
  x: number;
  y: number;
  widthMm?: number;
  riseMm?: number;
  runMm?: number;
  stepCount?: number;
  rotationDeg?: number;
}

export interface LepcsoMennyiseg {
  heightMm: number;
  lengthMm: number;
  /** Vízszintes járófelület, m², 0,01-re kerekítve. */
  areaM2: number;
  db: 1;
  label: string;
  warning: string | null;
}

/**
 * Lépcső a megadott részből. A sávon kívüli méret a határra szorul,
 * a nem egész fokszám a legközelebbi egészre kerekül, majd 3..30 közé kerül.
 * Üres id, nem véges hely vagy nem véges megadott méret/szög esetén null.
 * A 2f+b arány itt nem szempont.
 */
export function createLepcso(resz: LepcsoResz): Lepcso | null {
  if (!resz || typeof resz.id !== "string" || resz.id.trim() === "") return null;
  if (!Number.isFinite(resz.x) || !Number.isFinite(resz.y)) return null;

  const widthMm = readMm(resz.widthMm, LEPCSO_DEFAULT_WIDTH_MM, LEPCSO_WIDTH_MIN_MM, LEPCSO_WIDTH_MAX_MM);
  const riseMm = readMm(resz.riseMm, LEPCSO_DEFAULT_RISE_MM, LEPCSO_RISE_MIN_MM, LEPCSO_RISE_MAX_MM);
  const runMm = readMm(resz.runMm, LEPCSO_DEFAULT_RUN_MM, LEPCSO_RUN_MIN_MM, LEPCSO_RUN_MAX_MM);
  const stepCount = readStepCount(resz.stepCount);
  const rotationDeg = resz.rotationDeg === undefined ? LEPCSO_DEFAULT_ROTATION_DEG : resz.rotationDeg;
  if (widthMm === null || riseMm === null || runMm === null || stepCount === null) return null;
  if (typeof rotationDeg !== "number" || !Number.isFinite(rotationDeg)) return null;

  return {
    id: resz.id,
    x: resz.x,
    y: resz.y,
    widthMm,
    riseMm,
    runMm,
    stepCount,
    rotationDeg,
  };
}

/**
 * Egy kar mennyisége. A magasság a fellépések összege, a hossz a belépések összege.
 * A terület a kar szélessége szorozva a vízszintes hosszal, m²-ben, két tizedesre.
 * Darab mindig 1. A 2f+b sávon kívül warning szöveg, különben null.
 */
export function lepcsoMennyiseg(lepcso: Lepcso): LepcsoMennyiseg {
  const heightMm = lepcso.riseMm * lepcso.stepCount;
  const lengthMm = lepcso.runMm * lepcso.stepCount;
  const ratio = 2 * lepcso.riseMm + lepcso.runMm;
  const outside = !(ratio >= LEPCSO_RATIO_MIN_MM && ratio <= LEPCSO_RATIO_MAX_MM);
  return {
    heightMm,
    lengthMm,
    areaM2: round2((lepcso.widthMm * lengthMm) / 1_000_000),
    db: 1,
    label: `Lépcső ${lepcso.stepCount} fok, ${lepcso.widthMm} mm`,
    warning: outside ? LEPCSO_RATIO_WARNING : null,
  };
}

function readMm(value: number | undefined, fallback: number, min: number, max: number): number | null {
  if (value === undefined) return fallback;
  if (typeof value !== "number" || !Number.isFinite(value)) return null;
  if (value < min) return min;
  if (value > max) return max;
  return value;
}

function readStepCount(value: number | undefined): number | null {
  if (value === undefined) return LEPCSO_DEFAULT_STEP_COUNT;
  if (typeof value !== "number" || !Number.isFinite(value)) return null;
  const rounded = Math.round(value);
  if (rounded < LEPCSO_STEP_MIN) return LEPCSO_STEP_MIN;
  if (rounded > LEPCSO_STEP_MAX) return LEPCSO_STEP_MAX;
  return rounded;
}

function round2(value: number): number {
  if (!Number.isFinite(value)) return 0;
  return Math.round(value * 100 + Math.sign(value) * 1e-8) / 100;
}
