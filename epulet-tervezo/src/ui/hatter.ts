/** mm/képpont = a rajz aktuális marany értéke (cm/képpont) × 10. */
export function mmPerPixelFromMarany(maranyCmPerPixel: number): number {
  if (!Number.isFinite(maranyCmPerPixel) || maranyCmPerPixel <= 0) return 0;
  return maranyCmPerPixel * 10;
}

/**
 * Két kattintás és egy hossz centiméterben.
 * mm/képpont = cm / képpontTávolság × 10.
 */
export function mmPerPixelFromCentimeterSpan(lengthCm: number, pixelDistance: number): number {
  if (!Number.isFinite(lengthCm) || !Number.isFinite(pixelDistance) || lengthCm <= 0 || pixelDistance <= 0) return 0;
  return (lengthCm / pixelDistance) * 10;
}

export interface HatterKeret {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

/**
 * A kép bal felső sarka a modell (0,0). 1 mm = 1/mmPerPixel képpont.
 * A modell +Y a kép tetejétől lefelé nő, ugyanúgy, ahogy a Rajz olvasó tárolja,
 * ezért a raszter a pozitív síknegyedben ül a falak alatt.
 */
export function hatterModellKerete(widthPx: number, heightPx: number, mmPerPixel: number): HatterKeret | null {
  if (!(mmPerPixel > 0) || !(widthPx > 0) || !(heightPx > 0)) return null;
  const widthMm = widthPx * mmPerPixel;
  const heightMm = heightPx * mmPerPixel;
  return { minX: 0, minY: 0, maxX: widthMm, maxY: heightMm };
}

/** Modell milliméter → képpont a kép bal felső sarkától. A +Y lefelé. */
export function modellbolKeppont(xMm: number, yMm: number, mmPerPixel: number): { x: number; y: number } | null {
  if (!(mmPerPixel > 0) || !Number.isFinite(xMm) || !Number.isFinite(yMm)) return null;
  return { x: xMm / mmPerPixel, y: yMm / mmPerPixel };
}

/**
 * A vászon képernyő-Y felfelé nő. Háttérnél a tárolt modell +Y lefelé megy, ezért a rajz és az egér előjelet cserél.
 * Háttér nélkül az előjel a régi: a pozitív mintakoordináták továbbra is felfelé látszanak.
 */
export function hatterYElojel(hatterrel: boolean): 1 | -1 {
  return hatterrel ? 1 : -1;
}

export function kepernyoYModellbol(oy: number, modelY: number, scale: number, hatterrel: boolean): number {
  return oy + hatterYElojel(hatterrel) * modelY * scale;
}

export function modellYKepernyorol(oy: number, screenY: number, scale: number, hatterrel: boolean): number {
  return (screenY - oy) / (hatterYElojel(hatterrel) * scale);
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
