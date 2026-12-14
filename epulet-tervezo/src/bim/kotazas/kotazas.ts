/**
 * Építészeti kótalánc a falak külső oldalán, milliméterben.
 * A bemenet a terv középvonala. A függvény tiszta: nem ment, nem rajzol, a falakat nem módosítja.
 */

/** A kótavonal ennyivel van a külső falsíkon túl, ha a hívó nem ad másikat. */
export const KOTA_ELTOLAS_MM = 400;

/** Csomópont-egyezés és a kért mérési tűrés. */
const TOLERANCIA_MM = 1;

export interface KotazhatoFal {
  id: string;
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  thicknessMm: number;
}

/**
 * H láncnál `from` és `to` az x, V láncnál az y, a terv milliméterében.
 * A felirat kerekített milliméter, ezres tagolás nélkül.
 * Ha a láncban köztes csomópont van, az utolsó szegmens a két vég közötti összeg.
 */
export interface Kotaszelveny {
  from: number;
  to: number;
  lengthMm: number;
  label: string;
}

export interface KotalancVonal {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

export interface Kotalanc {
  orientation: "H" | "V";
  segments: Kotaszelveny[];
  line: KotalancVonal;
}

export interface KotazasEredmeny {
  chains: Kotalanc[];
}

interface Pont {
  x: number;
  y: number;
}

interface FalDarab {
  orientation: "H" | "V";
  axis: number;
  a: number;
  b: number;
  half: number;
}

/**
 * Kótaláncok a falak külső oldalán.
 *
 * A vonal a középvonaltól `vastagság / 2 + offsetMm` távolságra fut, a külső oldalon.
 * A külső oldal a zárt kontúr külseje. Ha mindkét oldal kívül (vagy belül) van,
 * a többi faltól el mutató irány a mérvadó. Ha a tömeg is a tengelyen ül,
 * a növekvő állomás bal normálisa dönt. A +Y előjelét a függvény nem köti le:
 * a merőlegest a szakasz irányából forgatja.
 *
 * Összeérő, egy egyenesbe eső falak egy lánc részméretei. Köztes csomópontnál
 * a számok nem olvadnak össze; a lánc végein külön összegző szegmens áll.
 * Ferde fal kimarad.
 */
export function kotazas(walls: readonly KotazhatoFal[], offsetMm = KOTA_ELTOLAS_MM): KotazasEredmeny {
  const offset = Number.isFinite(offsetMm) ? offsetMm : KOTA_ELTOLAS_MM;
  const darabok: FalDarab[] = [];
  for (const wall of walls) {
    const darab = darabba(wall);
    if (darab) darabok.push(darab);
  }
  if (darabok.length === 0) return { chains: [] };

  const elek = egyediElek(darabok);
  const kozep = sulypont(vegpontok(darabok));
  const chains = [
    ...lancokIranybol("H", darabok, elek, kozep, offset),
    ...lancokIranybol("V", darabok, elek, kozep, offset),
  ];
  chains.sort(lancRendezes);
  return { chains };
}

function darabba(wall: KotazhatoFal): FalDarab | null {
  const x1 = wall.x1;
  const y1 = wall.y1;
  const x2 = wall.x2;
  const y2 = wall.y2;
  if (!Number.isFinite(x1) || !Number.isFinite(y1) || !Number.isFinite(x2) || !Number.isFinite(y2)) return null;

  const adx = Math.abs(x2 - x1);
  const ady = Math.abs(y2 - y1);
  let orientation: "H" | "V";
  if (ady <= TOLERANCIA_MM && adx > TOLERANCIA_MM) orientation = "H";
  else if (adx <= TOLERANCIA_MM && ady > TOLERANCIA_MM) orientation = "V";
  else return null;

  const axis = orientation === "H" ? (y1 + y2) / 2 : (x1 + x2) / 2;
  const a = orientation === "H" ? Math.min(x1, x2) : Math.min(y1, y2);
  const b = orientation === "H" ? Math.max(x1, x2) : Math.max(y1, y2);
  if (b - a <= TOLERANCIA_MM) return null;

  const thickness = Number.isFinite(wall.thicknessMm) && wall.thicknessMm > 0 ? wall.thicknessMm : 0;
  return { orientation, axis, a, b, half: thickness / 2 };
}

function lancokIranybol(
  orientation: "H" | "V",
  darabok: readonly FalDarab[],
  elek: readonly Pont[],
  kozep: Pont,
  offset: number,
): Kotalanc[] {
  const azonos = darabok.filter((darab) => darab.orientation === orientation);
  const lancok: Kotalanc[] = [];
  for (const csoport of tengelyCsoportok(azonos)) {
    for (const futam of erintoFutamok(csoport)) {
      const lanc = lancEpites(orientation, futam, elek, kozep, offset);
      if (lanc) lancok.push(lanc);
    }
  }
  return lancok;
}

function lancEpites(
  orientation: "H" | "V",
  darabok: readonly FalDarab[],
  elek: readonly Pont[],
  kozep: Pont,
  offset: number,
): Kotalanc | null {
  const reszek: Kotaszelveny[] = [];
  const allomas = allomasok(darabok);
  for (let i = 0; i < allomas.length - 1; i++) {
    const from = allomas[i];
    const to = allomas[i + 1];
    if (!fedett(darabok, from, to)) continue;
    const lengthMm = Math.round(to - from);
    if (lengthMm <= 0) continue;
    reszek.push({ from, to, lengthMm, label: String(lengthMm) });
  }
  if (reszek.length === 0) return null;

  const start = reszek[0].from;
  const end = reszek[reszek.length - 1].to;
  if (reszek.length >= 2 && osszefuggo(reszek)) {
    const lengthMm = Math.round(end - start);
    reszek.push({ from: start, to: end, lengthMm, label: String(lengthMm) });
  }

  let half = 0;
  let axis = 0;
  for (const darab of darabok) {
    half = Math.max(half, darab.half);
    axis += darab.axis;
  }
  axis /= darabok.length;

  const elojel = kulsoElojeles(orientation, axis, start, end, elek, kozep);
  const vonal = axis + elojel * (half + offset);
  const line =
    orientation === "H"
      ? { x1: start, y1: vonal, x2: end, y2: vonal }
      : { x1: vonal, y1: start, x2: vonal, y2: end };

  return { orientation, segments: reszek, line };
}

function tengelyCsoportok(darabok: readonly FalDarab[]): FalDarab[][] {
  const rendezett = [...darabok].sort((a, b) => a.axis - b.axis);
  const csoportok: FalDarab[][] = [];
  for (const darab of rendezett) {
    const utolso = csoportok[csoportok.length - 1];
    if (utolso && Math.abs(darab.axis - utolso[0].axis) <= TOLERANCIA_MM) utolso.push(darab);
    else csoportok.push([darab]);
  }
  return csoportok;
}

function erintoFutamok(darabok: readonly FalDarab[]): FalDarab[][] {
  const rendezett = [...darabok].sort((a, b) => a.a - b.a || a.b - b.b);
  const futamok: FalDarab[][] = [];
  let aktualis: FalDarab[] = [];
  let veg = -Infinity;
  for (const darab of rendezett) {
    if (aktualis.length === 0 || darab.a <= veg + TOLERANCIA_MM) {
      aktualis.push(darab);
      veg = Math.max(veg, darab.b);
    } else {
      futamok.push(aktualis);
      aktualis = [darab];
      veg = darab.b;
    }
  }
  if (aktualis.length > 0) futamok.push(aktualis);
  return futamok;
}

function allomasok(darabok: readonly FalDarab[]): number[] {
  const ertekek = darabok.flatMap((darab) => [darab.a, darab.b]).sort((a, b) => a - b);
  const ki: number[] = [];
  for (const ertek of ertekek) {
    const utolso = ki[ki.length - 1];
    if (utolso === undefined || ertek - utolso > TOLERANCIA_MM) ki.push(ertek);
  }
  return ki;
}

function fedett(darabok: readonly FalDarab[], from: number, to: number): boolean {
  return darabok.some((darab) => darab.a <= from + TOLERANCIA_MM && darab.b >= to - TOLERANCIA_MM);
}

function osszefuggo(reszek: readonly Kotaszelveny[]): boolean {
  for (let i = 1; i < reszek.length; i++) {
    if (Math.abs(reszek[i].from - reszek[i - 1].to) > TOLERANCIA_MM) return false;
  }
  return true;
}

/**
 * +1 a pozitív merőleges (+Y vízszintes falnál, +X függőlegesnél).
 * A zárt kontúr belseje felé nem megy a kóta. Döntetlennél a súlypont,
 * majd a növekvő állomás bal normálisa.
 */
function kulsoElojeles(
  orientation: "H" | "V",
  axis: number,
  start: number,
  end: number,
  elek: readonly Pont[],
  kozep: Pont,
): 1 | -1 {
  const kozepAllomas = (start + end) / 2;
  const x = orientation === "H" ? kozepAllomas : axis;
  const y = orientation === "H" ? axis : kozepAllomas;
  const plusX = orientation === "H" ? x : x + TOLERANCIA_MM;
  const plusY = orientation === "H" ? y + TOLERANCIA_MM : y;
  const minusX = orientation === "H" ? x : x - TOLERANCIA_MM;
  const minusY = orientation === "H" ? y - TOLERANCIA_MM : y;
  const plusBelul = pontBelul(plusX, plusY, elek);
  const minusBelul = pontBelul(minusX, minusY, elek);
  if (plusBelul !== minusBelul) return plusBelul ? -1 : 1;

  const tav = orientation === "H" ? y - kozep.y : x - kozep.x;
  if (Math.abs(tav) > TOLERANCIA_MM) return tav > 0 ? 1 : -1;
  return orientation === "H" ? 1 : -1;
}

function pontBelul(x: number, y: number, elek: readonly Pont[]): boolean {
  let belul = false;
  for (let i = 0; i < elek.length; i += 2) {
    const a = elek[i];
    const b = elek[i + 1];
    if (!a || !b) continue;
    const keresztez = a.y > y !== b.y > y;
    if (!keresztez) continue;
    const xAgy = ((b.x - a.x) * (y - a.y)) / (b.y - a.y) + a.x;
    if (x < xAgy) belul = !belul;
  }
  return belul;
}

function egyediElek(darabok: readonly FalDarab[]): Pont[] {
  const elek: Pont[] = [];
  for (const darab of darabok) {
    const a = tengelyPont(darab, darab.a);
    const b = tengelyPont(darab, darab.b);
    const vanMar = elek.some((_, index) => {
      if (index % 2 !== 0) return false;
      const megvanA = elek[index];
      const megvanB = elek[index + 1];
      return megvanA !== undefined && megvanB !== undefined && ugyanazAzEl(megvanA, megvanB, a, b);
    });
    if (vanMar) continue;
    elek.push(a, b);
  }
  return elek;
}

function ugyanazAzEl(a1: Pont, b1: Pont, a2: Pont, b2: Pont): boolean {
  const egyenes = kozel(a1, a2) && kozel(b1, b2);
  const forditott = kozel(a1, b2) && kozel(b1, a2);
  return egyenes || forditott;
}

function kozel(a: Pont, b: Pont): boolean {
  return Math.abs(a.x - b.x) <= TOLERANCIA_MM && Math.abs(a.y - b.y) <= TOLERANCIA_MM;
}

function tengelyPont(darab: FalDarab, allomas: number): Pont {
  return darab.orientation === "H" ? { x: allomas, y: darab.axis } : { x: darab.axis, y: allomas };
}

function vegpontok(darabok: readonly FalDarab[]): Pont[] {
  const pontok: Pont[] = [];
  for (const darab of darabok) {
    const kezdo = tengelyPont(darab, darab.a);
    const veg = tengelyPont(darab, darab.b);
    hozzaad(pontok, kezdo.x, kezdo.y);
    hozzaad(pontok, veg.x, veg.y);
  }
  return pontok;
}

function hozzaad(pontok: Pont[], x: number, y: number): void {
  if (pontok.some((pont) => Math.abs(pont.x - x) <= TOLERANCIA_MM && Math.abs(pont.y - y) <= TOLERANCIA_MM)) return;
  pontok.push({ x, y });
}

function sulypont(pontok: readonly Pont[]): Pont {
  if (pontok.length === 0) return { x: 0, y: 0 };
  let x = 0;
  let y = 0;
  for (const pont of pontok) {
    x += pont.x;
    y += pont.y;
  }
  return { x: x / pontok.length, y: y / pontok.length };
}

function lancRendezes(a: Kotalanc, b: Kotalanc): number {
  if (a.orientation !== b.orientation) return a.orientation === "H" ? -1 : 1;
  const aMeroleges = a.orientation === "H" ? a.line.y1 : a.line.x1;
  const bMeroleges = b.orientation === "H" ? b.line.y1 : b.line.x1;
  if (aMeroleges !== bMeroleges) return aMeroleges - bMeroleges;
  const aKezd = a.orientation === "H" ? a.line.x1 : a.line.y1;
  const bKezd = b.orientation === "H" ? b.line.x1 : b.line.y1;
  return aKezd - bKezd;
}
