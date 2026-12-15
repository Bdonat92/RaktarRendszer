/**
 * A nyílás a fal teljes vastagságán vág át. A tok a belső síktól
 * a spaletta mélységével beljebb ül, és nem lóg ki a falból.
 * A mélység opcionális a nyíláson. schemaVersion 1 marad.
 */
import type { Opening, Wall } from "../../model/types";

/** Tokvastagság, ha az eszköznek nincs pozitív vastagsagMm értéke. */
export const TOK_ALAP_MM = 70;

/** Az alap spaletta legalább ennyi, ha a fal és a tok hagy rá helyet. */
export const SPALETTA_PADLO_MM = 20;

/** A kivágás oldala sötét, hogy a mélység a halk alapfénynél is látszódjon. */
export const KIVAGAS_SZIN = 0x2a2622;

/** A falvégtől ennyivel beljebb ül a kivágás oldala, hogy ne villogjon a fallal. */
const KIVAGAS_RES_MM = 1;

export interface TokEszkoz {
  id: number;
  vastagsagMm?: number | null;
}

export interface NyilasTest {
  szerep: "tok" | "kivagas";
  x: number;
  y: number;
  z: number;
  rotY: number;
  szelesMm: number;
  magasMm: number;
  /** A tok vastagsága, vagy a kivágásnál a teljes falvastagság. */
  melyMm: number;
}

export interface KivagasGeometria {
  positions: number[];
  normals: number[];
  indices: number[];
}

/** Az eszköz vastagsagMm mezője, ha pozitív szám. A névben álló mm nem tok. */
export function eszkozVastagsagMm(
  eszkozId: number | null | undefined,
  katalogus: readonly TokEszkoz[] | undefined,
): number | null {
  if (typeof eszkozId !== "number" || !Number.isFinite(eszkozId) || !katalogus) return null;
  const sor = katalogus.find((item) => item.id === eszkozId);
  const mm = sor?.vastagsagMm;
  return typeof mm === "number" && Number.isFinite(mm) && mm > 0 ? mm : null;
}

/**
 * A tok vastagsága. Nincs eszközvastagság: 70 mm.
 * A falnál vastagabb tok a falvastagságra esik, hogy ne lógjon ki.
 */
export function tokVastagsagMm(eszkozMm: number | null | undefined, falMm: number): number {
  const kert = typeof eszkozMm === "number" && Number.isFinite(eszkozMm) && eszkozMm > 0
    ? eszkozMm
    : TOK_ALAP_MM;
  if (!(falMm > 0)) return 0;
  return Math.min(kert, falMm);
}

/** A már beírt spaletta után a toknak maradó hely. A külső síkon megáll. */
export function tokAFalonMm(tokMm: number, falMm: number, spalettaMm: number): number {
  if (!(falMm > 0)) return 0;
  const hely = Math.max(0, falMm - Math.max(0, spalettaMm));
  return Math.min(Math.max(tokMm, 0), hely);
}

/** A rétegrend utolsó pozitív rétege a belső. Réteg nélkül null: a harmad él. */
export function belsoRetegVastagsagMm(
  retegek: readonly { thicknessMm: number }[] | null | undefined,
): number | null {
  if (!retegek || retegek.length === 0) return null;
  for (let index = retegek.length - 1; index >= 0; index -= 1) {
    const mm = retegek[index]?.thicknessMm;
    if (typeof mm === "number" && Number.isFinite(mm) && mm > 0) return mm;
  }
  return null;
}

/**
 * Alap mélység a belső rétegből, különben a falharmad.
 * Legalább 20 mm, legfeljebb a fal mínusz a tok. Ha a tok majdnem a fal,
 * a plafon a 20 mm alá eshet: akkor a plafon a mélység.
 */
export function alapSpalettaMm(falMm: number, belsoMm: number | null, tokMm: number): number {
  if (!(falMm > 0)) return 0;
  const tok = Math.min(Math.max(tokMm, 0), falMm);
  const plafon = Math.max(0, falMm - tok);
  const padlo = Math.min(SPALETTA_PADLO_MM, plafon);
  const nyers = belsoMm != null && Number.isFinite(belsoMm) && belsoMm > 0 ? belsoMm : falMm / 3;
  if (!Number.isFinite(nyers)) return padlo;
  return Math.min(plafon, Math.max(padlo, nyers));
}

/** Tárolt mélység a 0…fal sávban. Mező nélkül az alap. */
export function effektivSpalettaMm(
  tarolt: number | null | undefined,
  falMm: number,
  belsoMm: number | null,
  tokMm: number,
): number {
  if (!(falMm > 0)) return 0;
  if (typeof tarolt === "number" && Number.isFinite(tarolt)) {
    return Math.min(falMm, Math.max(0, tarolt));
  }
  return alapSpalettaMm(falMm, belsoMm, tokMm);
}

/** A panelről írt szám. Nem véges érték nem írható. A sáv 0 és a falvastagság. */
export function spalettaSavMm(ertek: number, falMm: number): number | null {
  if (!Number.isFinite(ertek)) return null;
  if (!(falMm > 0)) return 0;
  return Math.round(Math.min(falMm, Math.max(0, ertek)));
}

/** A kijelölt nyílás mélysége: a tárolt mező, vagy az alap. */
export function nyitasSpalettaMm(
  wall: Pick<Wall, "thicknessMm" | "retegek">,
  opening: Pick<Opening, "spalettaMm" | "eszkozId">,
  katalogus?: readonly TokEszkoz[],
): number {
  const tok = tokVastagsagMm(eszkozVastagsagMm(opening.eszkozId, katalogus), wall.thicknessMm);
  return effektivSpalettaMm(opening.spalettaMm, wall.thicknessMm, belsoRetegVastagsagMm(wall.retegek), tok);
}

/**
 * +1, ha a belső oldal a falirány balja (a helyi +Z).
 * A pont a helyiség belseje. A középvonalon álló pont a bal oldalt kapja.
 */
export function belsoIrany(
  ax: number,
  ay: number,
  bx: number,
  by: number,
  belsoX: number,
  belsoY: number,
): 1 | -1 {
  const dx = bx - ax;
  const dy = by - ay;
  const len = Math.hypot(dx, dy);
  if (!(len > 1e-6)) return 1;
  const midX = (ax + bx) / 2;
  const midY = (ay + by) / 2;
  const dot = (belsoX - midX) * (-dy / len) + (belsoY - midY) * (dx / len);
  return dot >= 0 ? 1 : -1;
}

export function sokszogKozep(polygon: readonly { x: number; y: number }[]): { x: number; y: number } | null {
  if (polygon.length === 0) return null;
  let x = 0;
  let y = 0;
  for (const pont of polygon) {
    x += pont.x;
    y += pont.y;
  }
  return { x: x / polygon.length, y: y / polygon.length };
}

/** A tok közepe a középvonaltól, a belső síktól a spalettával és a tok felével beljebb. */
export function tokEltolasMm(falMm: number, spalettaMm: number, tokMm: number, irany: 1 | -1): number {
  const belsoSik = irany * (falMm / 2);
  return belsoSik - irany * (spalettaMm + tokMm / 2);
}

/**
 * A kivágás négy oldala a nyílás közepének helyi terében.
 * A Z a teljes falvastagság, a lapok egy milliméterrel a nyílás belsejében vannak.
 */
export function kivagasGeometria(szelesMm: number, magasMm: number, falMm: number): KivagasGeometria {
  const positions: number[] = [];
  const normals: number[] = [];
  const indices: number[] = [];
  if (!(szelesMm > 0) || !(magasMm > 0) || !(falMm > 0)) return { positions, normals, indices };
  const halfZ = falMm / 2;
  const halfX = szelesMm / 2;
  const halfY = magasMm / 2;
  const inset = Math.min(KIVAGAS_RES_MM, szelesMm / 4, magasMm / 4);
  const add = (corners: readonly (readonly [number, number, number])[], normal: readonly [number, number, number]) => {
    const base = positions.length / 3;
    for (const [x, y, z] of corners) {
      positions.push(x, y, z);
      normals.push(normal[0], normal[1], normal[2]);
    }
    indices.push(base, base + 1, base + 2, base, base + 2, base + 3);
  };
  const x0 = -halfX + inset;
  const x1 = halfX - inset;
  const y0 = -halfY + inset;
  const y1 = halfY - inset;
  add([
    [x0, y0, -halfZ],
    [x0, y0, halfZ],
    [x0, y1, halfZ],
    [x0, y1, -halfZ],
  ], [1, 0, 0]);
  add([
    [x1, y0, halfZ],
    [x1, y0, -halfZ],
    [x1, y1, -halfZ],
    [x1, y1, halfZ],
  ], [-1, 0, 0]);
  add([
    [x0, y0, -halfZ],
    [x1, y0, -halfZ],
    [x1, y0, halfZ],
    [x0, y0, halfZ],
  ], [0, 1, 0]);
  add([
    [x0, y1, halfZ],
    [x1, y1, halfZ],
    [x1, y1, -halfZ],
    [x0, y1, -halfZ],
  ], [0, -1, 0]);
  return { positions, normals, indices };
}

interface NyilasSzakasz {
  ax: number;
  ay: number;
  bx: number;
  by: number;
  startMm: number;
  lengthMm: number;
}

/**
 * A nyílás egy falszakaszra eső tokja és kivágása.
 * A tok a spalettában ül. A kivágás mélysége a fal vastagsága.
 * A tok a fallal együtt forog. Az ajtószárny a séta nézete, nem ez a test.
 */
export function nyilasTestek(
  szakasz: NyilasSzakasz,
  opening: Pick<Opening, "offsetMm" | "widthMm" | "heightMm" | "sillMm">,
  falMm: number,
  spalettaMm: number,
  tokMm: number,
  irany: 1 | -1,
): NyilasTest[] {
  const localStart = Math.max(opening.offsetMm, szakasz.startMm);
  const localEnd = Math.min(opening.offsetMm + opening.widthMm, szakasz.startMm + szakasz.lengthMm);
  const szeles = localEnd - localStart;
  const sill = Math.max(0, opening.sillMm);
  const head = sill + opening.heightMm;
  const magas = head - sill;
  if (szeles <= 0.5 || magas <= 0.5 || !(falMm > 0) || !(szakasz.lengthMm > 1e-6)) return [];
  const t = ((localStart + localEnd) / 2 - szakasz.startMm) / szakasz.lengthMm;
  const dx = szakasz.bx - szakasz.ax;
  const dz = szakasz.by - szakasz.ay;
  const cx = szakasz.ax + dx * t;
  const cz = szakasz.ay + dz * t;
  const len = Math.hypot(dx, dz);
  const ux = dx / len;
  const uz = dz / len;
  const centerY = (sill + head) / 2;
  const spaletta = Math.min(falMm, Math.max(0, spalettaMm));
  const tok = tokAFalonMm(tokMm, falMm, spaletta);
  const lista: NyilasTest[] = [];
  const hely = (helyiX: number, helyiZ: number) => falHelyiPont(cx, cz, ux, uz, helyiX, helyiZ);
  if (tok > 0.5) {
    const tokHely = hely(0, tokEltolasMm(falMm, spaletta, tok, irany));
    lista.push({
      szerep: "tok",
      x: tokHely.x,
      y: centerY,
      z: tokHely.z,
      rotY: tokHely.rotY,
      szelesMm: szeles,
      magasMm: magas,
      melyMm: tok,
    });
  }
  const kivagasHely = hely(0, 0);
  lista.push({
    szerep: "kivagas",
    x: kivagasHely.x,
    y: centerY,
    z: kivagasHely.z,
    rotY: kivagasHely.rotY,
    szelesMm: szeles,
    magasMm: magas,
    melyMm: falMm,
  });
  return lista;
}

/** Helyi X a fal mentén, helyi Z a bal oldal. A forgatás a falé, szárny nélkül. */
export function falHelyiPont(
  origoX: number,
  origoZ: number,
  iranyX: number,
  iranyZ: number,
  helyiX: number,
  helyiZ: number,
): { x: number; z: number; rotY: number } {
  const len = Math.hypot(iranyX, iranyZ);
  const ux = len > 1e-6 ? iranyX / len : 1;
  const uz = len > 1e-6 ? iranyZ / len : 0;
  return {
    x: origoX + ux * helyiX - uz * helyiZ,
    z: origoZ + uz * helyiX + ux * helyiZ,
    rotY: -Math.atan2(uz, ux),
  };
}
