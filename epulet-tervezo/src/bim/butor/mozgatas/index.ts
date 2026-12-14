/**
 * Bútor alaprajzi mozgatása, élhúzása és forgatása milliméterben.
 * Az (x, y) a téglalap középpontja. A szélesség a helyi +X, a mélység a helyi +Y.
 * A pozitív rotationDeg az óramutató járásával ellentétes, a +X tengelytől.
 * 0°-nál N a +Y él (homlokzat), S a −Y (hátlap), E a +X, W a −X; az élek a bútorral forognak.
 */

export const BUTOR_MIN_MM = 50;
export const BUTOR_MAX_MM = 6000;

export type ButorEl = "N" | "E" | "S" | "W";

/** Alaprajzi téglalap. A többi mező (id, kind, heightMm) változatlanul megmarad. */
export interface ButorTeglalap {
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  rotationDeg: number;
}

const AXIS_EPS_MM = 1e-6;

/**
 * A bútort (dx, dy) milliméterrel tolja az alaprajzon. A méret és a forgatás marad.
 * Nulla vagy érvénytelen eltolásnál ugyanaz az objektum jön vissza.
 */
export function moveButor<T extends ButorTeglalap>(butor: T, dx: number, dy: number): T {
  if (!canMove(butor, dx, dy)) return butor;
  return { ...butor, x: butor.x + dx, y: butor.y + dy };
}

/**
 * A megadott élt a tervbeli (dx, dy) húzás kifelé eső vetületével mozgatja.
 * A szemközti él helyben marad, a középpont a változás felével csúszik.
 * Az élre merőleges húzás nem számít. A húzott oldal 50..6000 mm-re korlátozódik.
 * Ismeretlen él, nulla vetület vagy érvénytelen szám esetén ugyanaz az objektum jön vissza.
 */
export function resizeButor<T extends ButorTeglalap>(butor: T, edge: ButorEl, dx: number, dy: number): T {
  if (!finitePlan(butor)) return butor;
  if (!Number.isFinite(dx) || !Number.isFinite(dy)) return butor;
  const frame = edgeFrame(butor.rotationDeg, edge);
  if (!frame) return butor;
  const along = dx * frame.nx + dy * frame.ny;
  if (!Number.isFinite(along)) return butor;
  const size = butor[frame.axis];
  if (!Number.isFinite(size)) return butor;
  const nextSize = clampButorMm(size + along);
  const applied = nextSize - size;
  if (Math.abs(applied) <= AXIS_EPS_MM) return butor;
  const half = applied / 2;
  const x = butor.x + frame.nx * half;
  const y = butor.y + frame.ny * half;
  if (frame.axis === "widthMm") return { ...butor, x, y, widthMm: nextSize };
  return { ...butor, x, y, depthMm: nextSize };
}

/**
 * A forgatást `deg` fokkal növeli, és [0, 360) tartományba hajtja.
 * A középpont és a méret marad. Nulla vagy érvénytelen szög ugyanazt az objektumot adja.
 */
export function rotateButor<T extends ButorTeglalap>(butor: T, deg: number): T {
  if (!Number.isFinite(butor.rotationDeg) || !Number.isFinite(deg)) return butor;
  const turns = deg / 360;
  if (Math.abs(turns - Math.round(turns)) <= 1e-9) return butor;
  const rotationDeg = wrapDeg(butor.rotationDeg + deg);
  if (Math.abs(rotationDeg - butor.rotationDeg) <= 1e-9) return butor;
  return { ...butor, rotationDeg };
}

/**
 * Igaz, ha a pont a forgatott téglalap belsejében vagy a határán van.
 * A határ a szélesség és a mélység fele a helyi tengelyeken.
 */
export function hitButor(butor: ButorTeglalap, x: number, y: number): boolean {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return false;
  if (!finitePlan(butor)) return false;
  if (!(butor.widthMm > 0) || !(butor.depthMm > 0)) return false;
  const local = worldToLocal(butor, x, y);
  return Math.abs(local.x) <= butor.widthMm / 2 + AXIS_EPS_MM
    && Math.abs(local.y) <= butor.depthMm / 2 + AXIS_EPS_MM;
}

export function clampButorMm(mm: number): number {
  if (!Number.isFinite(mm)) return BUTOR_MIN_MM;
  return Math.min(BUTOR_MAX_MM, Math.max(BUTOR_MIN_MM, mm));
}

interface EdgeFrame {
  nx: number;
  ny: number;
  axis: "widthMm" | "depthMm";
}

function edgeFrame(rotationDeg: number, edge: ButorEl): EdgeFrame | null {
  if (!Number.isFinite(rotationDeg)) return null;
  const { ex, ey, nx, ny } = localAxes(rotationDeg);
  switch (edge) {
    case "E":
      return { nx: ex, ny: ey, axis: "widthMm" };
    case "W":
      return { nx: -ex, ny: -ey, axis: "widthMm" };
    case "N":
      return { nx, ny, axis: "depthMm" };
    case "S":
      return { nx: -nx, ny: -ny, axis: "depthMm" };
    default:
      return null;
  }
}

function localAxes(rotationDeg: number): { ex: number; ey: number; nx: number; ny: number } {
  const t = (rotationDeg * Math.PI) / 180;
  const cos = Math.cos(t);
  const sin = Math.sin(t);
  return { ex: cos, ey: sin, nx: -sin, ny: cos };
}

function worldToLocal(butor: ButorTeglalap, x: number, y: number): { x: number; y: number } {
  const { ex, ey, nx, ny } = localAxes(butor.rotationDeg);
  const dx = x - butor.x;
  const dy = y - butor.y;
  return { x: dx * ex + dy * ey, y: dx * nx + dy * ny };
}

function finitePlan(butor: ButorTeglalap): boolean {
  return Number.isFinite(butor.x)
    && Number.isFinite(butor.y)
    && Number.isFinite(butor.rotationDeg)
    && Number.isFinite(butor.widthMm)
    && Number.isFinite(butor.depthMm);
}

function canMove(butor: ButorTeglalap, dx: number, dy: number): boolean {
  return Number.isFinite(butor.x)
    && Number.isFinite(butor.y)
    && Number.isFinite(dx)
    && Number.isFinite(dy)
    && (dx !== 0 || dy !== 0);
}

function wrapDeg(deg: number): number {
  const wrapped = ((deg % 360) + 360) % 360;
  return wrapped === 0 ? 0 : wrapped;
}
