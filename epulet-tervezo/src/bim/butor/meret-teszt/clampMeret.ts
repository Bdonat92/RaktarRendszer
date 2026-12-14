/** Legkisebb megengedett bútoroldal, milliméterben. */
export const BUTOR_MERET_MIN_MM = 50;

/** Legnagyobb megengedett bútoroldal, milliméterben. */
export const BUTOR_MERET_MAX_MM = 6000;

export interface ButorMeretMm {
  widthMm: number;
  depthMm: number;
  heightMm: number;
}

/**
 * Egy oldal a 50..6000 mm tartományba esik.
 * A nem véges érték a minimumra esik, így a méret mindig tartományon belül marad.
 */
export function clampButorMm(mm: number): number {
  if (!Number.isFinite(mm) || mm < BUTOR_MERET_MIN_MM) return BUTOR_MERET_MIN_MM;
  if (mm > BUTOR_MERET_MAX_MM) return BUTOR_MERET_MAX_MM;
  return mm;
}

/** Szélesség, mélység és magasság külön-külön a 50..6000 mm tartományba esik. */
export function clampButorMeret(meret: ButorMeretMm): ButorMeretMm {
  return {
    widthMm: clampButorMm(meret.widthMm),
    depthMm: clampButorMm(meret.depthMm),
    heightMm: clampButorMm(meret.heightMm),
  };
}
