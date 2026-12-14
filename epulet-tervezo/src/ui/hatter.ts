/** mm/képpont = a rajz aktuális marany értéke (cm/képpont) × 10. */
export function mmPerPixelFromMarany(maranyCmPerPixel: number): number {
  if (!Number.isFinite(maranyCmPerPixel) || maranyCmPerPixel <= 0) return 0;
  return maranyCmPerPixel * 10;
}

export interface HatterKeret {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

/** A kép bal felső sarka a modell (0,0); 1 mm = 1/mmPerPixel képpont, a kép Y lefelé (a vászon Y felfelé nő, ezért a kép a negatív Y-ba esik). */
export function hatterModellKerete(widthPx: number, heightPx: number, mmPerPixel: number): HatterKeret | null {
  if (!(mmPerPixel > 0) || !(widthPx > 0) || !(heightPx > 0)) return null;
  const widthMm = widthPx * mmPerPixel;
  const heightMm = heightPx * mmPerPixel;
  return { minX: 0, minY: -heightMm, maxX: widthMm, maxY: 0 };
}

export function egyesitettKeret(a: HatterKeret | null, b: HatterKeret | null): HatterKeret | null {
  if (!a) return b;
  if (!b) return a;
  return {
    minX: Math.min(a.minX, b.minX),
    minY: Math.min(a.minY, b.minY),
    maxX: Math.max(a.maxX, b.maxX),
    maxY: Math.max(a.maxY, b.maxY),
  };
}
