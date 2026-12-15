/**
 * Tiszta mérés a terv koordinátáján. A koordináta milliméter.
 * Nem fal és nem mennyiségkimutatás: csak pontok közötti távolság, terület és szög.
 * A bemenetet nem módosítja.
 */

/** Tervkoordináta milliméterben. A mező csak olvasható: a mérés nem írja. */
export interface Pont {
  readonly x: number;
  readonly y: number;
}

export type MeresFajta = "tavolsag" | "terulet" | "szog";

/** Ennél közelebbi pont egybeesik. A terv millimétere mellett ez már nem külön hely. */
const EPS = 1e-6;

/** Két pont távolsága milliméterben, egy tizedesre kerekítve. */
export function tavolsagMm(a: Pont, b: Pont): number | null {
  if (!pontJo(a) || !pontJo(b)) return null;
  return kerek(Math.hypot(b.x - a.x, b.y - a.y), 1);
}

/**
 * Zárt sokszög területe négyzetméterben, két tizedesre.
 * A gyűrű zárása magától értetődik; a megismételt kezdőpont nem kell.
 * Háromnál kevesebb pont, vagy önmagát metsző alak: null. Nem dob.
 */
export function teruletM2(pontok: readonly Pont[]): number | null {
  if (!Array.isArray(pontok) || pontok.length < 3) return null;
  const gyuru = zartGyuru(pontok);
  if (!gyuru) return null;
  if (onmetszes(gyuru)) return null;

  let sum = 0;
  for (let i = 0; i < gyuru.length; i++) {
    const a = gyuru[i];
    const b = gyuru[(i + 1) % gyuru.length];
    sum += a.x * b.y - b.x * a.y;
  }
  return kerek(Math.abs(sum) / 2 / 1_000_000, 2);
}

/** A b csúcsnál bezárt szög fokban, egy tizedesre, 0 és 180 között. Egybeeső pont: null. */
export function szogFok(a: Pont, b: Pont, c: Pont): number | null {
  if (!pontJo(a) || !pontJo(b) || !pontJo(c)) return null;
  const ux = a.x - b.x;
  const uy = a.y - b.y;
  const vx = c.x - b.x;
  const vy = c.y - b.y;
  const lu = Math.hypot(ux, uy);
  const lv = Math.hypot(vx, vy);
  if (lu <= EPS || lv <= EPS) return null;

  const cos = (ux * vx + uy * vy) / (lu * lv);
  const hatar = Math.min(1, Math.max(-1, cos));
  const fok = (Math.acos(hatar) * 180) / Math.PI;
  return korlat(kerek(fok, 1), 0, 180);
}

/**
 * Magyar felirat.
 * Távolság: "4000 mm" (egész milliméternél tizedes nélkül). Terület: "12.00 m²". Szög: "90.0°".
 * Érvénytelen értékre üres szöveg. A 0 mérték érvényes.
 */
export function meresFelirat(kind: MeresFajta, value: number | null): string {
  if (typeof value !== "number" || !Number.isFinite(value)) return "";
  if (kind === "tavolsag") return `${egeszVagyTized(value)} mm`;
  if (kind === "terulet") return `${kerek(value, 2).toFixed(2)} m²`;
  if (kind === "szog") return `${kerek(value, 1).toFixed(1)}°`;
  return "";
}

function kerek(value: number, tizedes: number): number {
  const skala = 10 ** tizedes;
  const igazitas = Math.sign(value) * 1e-8;
  return Math.round(value * skala + igazitas) / skala;
}

function egeszVagyTized(value: number): string {
  const szoveg = kerek(value, 1).toFixed(1);
  return szoveg.endsWith(".0") ? szoveg.slice(0, -2) : szoveg;
}

function korlat(value: number, min: number, max: number): number {
  if (value < min) return min;
  if (value > max) return max;
  return value;
}

function pontJo(pont: Pont | null | undefined): pont is Pont {
  return !!pont && Number.isFinite(pont.x) && Number.isFinite(pont.y);
}

function azonos(a: Pont, b: Pont): boolean {
  return Math.abs(a.x - b.x) <= EPS && Math.abs(a.y - b.y) <= EPS;
}

/** Másolat. Egymás utáni ismétlést és a lezáró kezdőpontot elhagyja. */
function zartGyuru(pontok: readonly Pont[]): Pont[] | null {
  const ki: Pont[] = [];
  for (const pont of pontok) {
    if (!pontJo(pont)) return null;
    const elozo = ki[ki.length - 1];
    if (elozo && azonos(elozo, pont)) continue;
    ki.push({ x: pont.x, y: pont.y });
  }
  if (ki.length >= 2 && azonos(ki[0], ki[ki.length - 1])) ki.pop();
  if (ki.length < 3) return null;
  return ki;
}

function onmetszes(gyuru: readonly Pont[]): boolean {
  const n = gyuru.length;
  for (let i = 0; i < n; i++) {
    const a = gyuru[i];
    const b = gyuru[(i + 1) % n];
    const szomszed = new Set<number>([(i + 1) % n, (i + n - 1) % n]);
    for (let j = i + 1; j < n; j++) {
      if (szomszed.has(j)) continue;
      const c = gyuru[j];
      const d = gyuru[(j + 1) % n];
      if (szakaszMetszi(a, b, c, d)) return true;
    }
  }
  return false;
}

function elojel(ertek: number): -1 | 0 | 1 {
  if (ertek > EPS) return 1;
  if (ertek < -EPS) return -1;
  return 0;
}

function forog(a: Pont, b: Pont, c: Pont): number {
  return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
}

function pontASzakaszon(p: Pont, a: Pont, b: Pont): boolean {
  if (elojel(forog(a, b, p)) !== 0) return false;
  return (
    p.x >= Math.min(a.x, b.x) - EPS &&
    p.x <= Math.max(a.x, b.x) + EPS &&
    p.y >= Math.min(a.y, b.y) - EPS &&
    p.y <= Math.max(a.y, b.y) + EPS
  );
}

/** Valódi keresztezés, átfedés, vagy nem szomszédos él érintése. A közös végpontot a hívó kihagyja. */
function szakaszMetszi(a: Pont, b: Pont, c: Pont, d: Pont): boolean {
  const s1 = elojel(forog(a, b, c));
  const s2 = elojel(forog(a, b, d));
  const s3 = elojel(forog(c, d, a));
  const s4 = elojel(forog(c, d, b));
  if (s1 !== 0 && s2 !== 0 && s3 !== 0 && s4 !== 0) return s1 !== s2 && s3 !== s4;
  if (s1 === 0 && pontASzakaszon(c, a, b)) return true;
  if (s2 === 0 && pontASzakaszon(d, a, b)) return true;
  if (s3 === 0 && pontASzakaszon(a, c, d)) return true;
  if (s4 === 0 && pontASzakaszon(b, c, d)) return true;
  return false;
}
