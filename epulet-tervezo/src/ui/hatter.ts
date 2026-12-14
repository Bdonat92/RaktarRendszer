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

/**
 * A lap kitölti a munkaterületet, kis margóval. A kép bal felső sarka továbbra is (0, 0),
 * a +Y lefelé, a mm/képpont nem változik. A nézet ezt a keretet követi, nem a távoli modellpontokat.
 */
export function lapIllesztes(
  frame: HatterKeret,
  width: number,
  height: number,
  marginPx = 24,
): { scale: number; ox: number; oy: number } {
  const spanX = Math.max(frame.maxX - frame.minX, 1);
  const spanY = Math.max(frame.maxY - frame.minY, 1);
  const innerW = Math.max(1, width - marginPx * 2);
  const innerH = Math.max(1, height - marginPx * 2);
  const scale = Math.min(innerW / spanX, innerH / spanY);
  const cx = (frame.minX + frame.maxX) / 2;
  const cy = (frame.minY + frame.maxY) / 2;
  return {
    scale,
    ox: width / 2 - cx * scale,
    oy: height / 2 - cy * scale,
  };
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
