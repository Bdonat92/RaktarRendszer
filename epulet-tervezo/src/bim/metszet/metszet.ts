/**
 * Metszetvonal a szinten. A hely milliméter, a terv +Y lefelé.
 * A vágósík függőleges, a két pont egyenesén megy.
 * A nézet a rajzolás bal oldala: a vonal irányában balra.
 * A jel M1, M2 a lerakás sorrendje. A mező hiányozhat.
 */

import { distancePointToSegment } from "../../model/geometry";

/** A vonal ennyire közelről fogható. */
export const METSZET_TALALAT_MM = 160;

/** A nyíl hossza a végponttól, a nézet irányában. */
const NYIL_HOSSZ_MM = 650;
const NYIL_FEJ_MM = 200;
const NYIL_SZARNY_MM = 90;
const JEL_TOVABB_MM = 240;

export const METSZET_STATUSZ =
  "Metszetvonal: két kattintás a vonal két vége. A nyíl a rajzolás bal oldala.";

export interface MetszetVonal {
  id: string;
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  jel: string;
}

export type MetszetVeg = "kezdet" | "veg";

/** A 3D vágósík. A normál a nézet felé mutat, a sík a két ponton megy. */
export interface MetszetSik {
  nx: number;
  ny: 0;
  nz: number;
  constant: number;
}

export interface MetszetSzakasz {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

export interface MetszetRajz {
  id: string;
  jel: string;
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  nyilak: MetszetSzakasz[];
  jelek: { x: number; y: number }[];
}

/**
 * A rajzolás bal oldala, egységvektor a terv síkján.
 * +Y lefelé: (dx, dy) balra (dy, -dx). Vízszintes +X-nél ez a -Y.
 */
export function metszetBalIrany(
  x1: number,
  y1: number,
  x2: number,
  y2: number,
): { x: number; y: number } | null {
  if (!szam(x1) || !szam(y1) || !szam(x2) || !szam(y2)) return null;
  const dx = x2 - x1;
  const dy = y2 - y1;
  const hossz = Math.hypot(dx, dy);
  if (!(hossz > 1)) return null;
  return { x: elojelNelkul(dy / hossz), y: elojelNelkul(-dx / hossz) };
}

/**
 * Függőleges vágósík a két pont egyenesén.
 * A terv X a világ X, a terv Y a világ Z. A normál Y-ja 0, és a bal oldal felé néz.
 * Three.js a negatív oldalát vágja, ezért a megtartott rész a nézet iránya.
 */
export function metszetVagoSik(x1: number, y1: number, x2: number, y2: number): MetszetSik | null {
  const bal = metszetBalIrany(x1, y1, x2, y2);
  if (!bal) return null;
  return {
    nx: bal.x,
    ny: 0,
    nz: bal.y,
    constant: -(bal.x * x1 + bal.y * y1),
  };
}

/** 0 → M1, 1 → M2. A sorrend a lista sorrendje. */
export function metszetJel(index: number): string {
  const n = Number.isInteger(index) && index >= 0 ? index + 1 : 1;
  return `M${n}`;
}

/** Két pont, egy vonal a lista végére. Egybeeső pont vagy üres azonosító: null. */
export function metszetLerak(
  lista: readonly MetszetVonal[] | undefined,
  a: { x: number; y: number },
  b: { x: number; y: number },
  id: string,
): MetszetVonal[] | null {
  if (!metszetBalIrany(a?.x, a?.y, b?.x, b?.y)) return null;
  const tiszta = typeof id === "string" ? id.trim() : "";
  if (!tiszta) return null;
  const meglevo = lista ?? [];
  if (meglevo.some((vonal) => vonal.id === tiszta)) return null;
  const uj: MetszetVonal = { id: tiszta, x1: a.x, y1: a.y, x2: b.x, y2: b.y, jel: "" };
  return feliratoz([...meglevo, uj]);
}

/** A kijelölt vonalak mindkét vége együtt mozog. A másik végpontpáros marad. */
export function metszetHuz(
  lista: readonly MetszetVonal[] | undefined,
  ids: readonly string[],
  dx: number,
  dy: number,
): MetszetVonal[] {
  const meglevo = lista ?? [];
  if (ids.length === 0 || !szam(dx) || !szam(dy) || (dx === 0 && dy === 0)) return [...meglevo];
  const valasztott = new Set(ids);
  let valtozott = false;
  const leptetett = meglevo.map((vonal) => {
    if (!valasztott.has(vonal.id)) return vonal;
    const kov = { ...vonal, x1: vonal.x1 + dx, y1: vonal.y1 + dy, x2: vonal.x2 + dx, y2: vonal.y2 + dy };
    if (!metszetBalIrany(kov.x1, kov.y1, kov.x2, kov.y2)) return vonal;
    valtozott = true;
    return kov;
  });
  return valtozott ? feliratoz(leptetett) : [...meglevo];
}

/** Egy végpont. A másik vég helyben marad. Túl rövid vonal nem mozdul. */
export function metszetVegpont(
  lista: readonly MetszetVonal[] | undefined,
  id: string,
  veg: MetszetVeg,
  x: number,
  y: number,
): MetszetVonal[] {
  const meglevo = lista ?? [];
  if (!szam(x) || !szam(y)) return [...meglevo];
  let valtozott = false;
  const leptetett = meglevo.map((vonal) => {
    if (vonal.id !== id) return vonal;
    const kov = veg === "kezdet"
      ? { ...vonal, x1: x, y1: y }
      : { ...vonal, x2: x, y2: y };
    if (!metszetBalIrany(kov.x1, kov.y1, kov.x2, kov.y2)) return vonal;
    if (kov.x1 === vonal.x1 && kov.y1 === vonal.y1 && kov.x2 === vonal.x2 && kov.y2 === vonal.y2) return vonal;
    valtozott = true;
    return kov;
  });
  return valtozott ? feliratoz(leptetett) : [...meglevo];
}

/** Törlés után a megmaradó vonalak jele újra M1, M2 a sorrendben. */
export function metszetTorol(lista: readonly MetszetVonal[] | undefined, ids: readonly string[]): MetszetVonal[] {
  const meglevo = lista ?? [];
  if (ids.length === 0) return [...meglevo];
  const eldob = new Set(ids);
  const maradt = meglevo.filter((vonal) => !eldob.has(vonal.id));
  if (maradt.length === meglevo.length) return [...meglevo];
  return feliratoz(maradt);
}

/** A legközelebbi vonal, ha a kattintás a sávban van. */
export function metszetTalalat(
  lista: readonly MetszetVonal[] | undefined,
  x: number,
  y: number,
): string | null {
  if (!szam(x) || !szam(y)) return null;
  let best: string | null = null;
  let bestDistance = METSZET_TALALAT_MM;
  for (const vonal of lista ?? []) {
    const distance = distancePointToSegment(x, y, vonal.x1, vonal.y1, vonal.x2, vonal.y2);
    if (distance <= bestDistance) {
      bestDistance = distance;
      best = vonal.id;
    }
  }
  return best;
}

/**
 * A 3D ezt a vonalat vágja. Kijelölésnél a kijelölt, különben az első.
 * Nincs vonal: null, a csúszka egyedül marad.
 */
export function metszetAktiv(
  lista: readonly MetszetVonal[] | undefined,
  kijelolt: readonly string[] = [],
): MetszetVonal | null {
  const meglevo = lista ?? [];
  if (meglevo.length === 0) return null;
  for (const id of kijelolt) {
    const talalat = meglevo.find((vonal) => vonal.id === id);
    if (talalat) return talalat;
  }
  return meglevo[0];
}

/**
 * A lap és a vászon: a vonal, a nyilak és a jel a két végnél.
 * A nyilTukor csak a háttér nélküli vászon glifje: ott a +Y felfelé látszik,
 * ezért a nyíl a látott bal oldalra fordul. A mentett végpontok nem cserélődnek.
 */
export function metszetRajzok(lista: readonly MetszetVonal[] | undefined, nyilTukor = false): MetszetRajz[] {
  const rajzok: MetszetRajz[] = [];
  for (const vonal of lista ?? []) {
    const bal = metszetBalIrany(vonal.x1, vonal.y1, vonal.x2, vonal.y2);
    if (!bal) continue;
    const oldal = nyilTukor ? { x: elojelNelkul(-bal.x), y: elojelNelkul(-bal.y) } : bal;
    const dx = vonal.x2 - vonal.x1;
    const dy = vonal.y2 - vonal.y1;
    const hossz = Math.hypot(dx, dy);
    const irany = { x: dx / hossz, y: dy / hossz };
    rajzok.push({
      id: vonal.id,
      jel: vonal.jel,
      x1: vonal.x1,
      y1: vonal.y1,
      x2: vonal.x2,
      y2: vonal.y2,
      nyilak: [...nyil(vonal.x1, vonal.y1, oldal, irany), ...nyil(vonal.x2, vonal.y2, oldal, irany)],
      jelek: [jelHely(vonal.x1, vonal.y1, oldal), jelHely(vonal.x2, vonal.y2, oldal)],
    });
  }
  return rajzok;
}

/**
 * Mentett mező. Hiányzó vagy rossz lista kimarad, a régi szint betölt.
 * A hibás tétel kiesik. A jel a megmaradó sorrendből M1, M2.
 */
export function metszetBeolvas(value: unknown): MetszetVonal[] | undefined {
  if (!Array.isArray(value)) return undefined;
  const lista: MetszetVonal[] = [];
  const latott = new Set<string>();
  for (const item of value) {
    const vonal = vonalANyersbol(item);
    if (!vonal || latott.has(vonal.id)) continue;
    latott.add(vonal.id);
    lista.push(vonal);
  }
  if (lista.length === 0) return undefined;
  return feliratoz(lista);
}

/** A szint metszete. Üres lista leveszi a mezőt, hogy a régi alak megmaradjon. */
export function epuletMetszet<T extends { id: string; metszet?: MetszetVonal[] }>(
  epulet: { szintek: T[] },
  szintId: string,
  lista: readonly MetszetVonal[],
): { szintek: T[] } {
  let valtozott = false;
  const szintek = epulet.szintek.map((szint) => {
    if (szint.id !== szintId) return szint;
    const kov = metszetCsere(szint, lista);
    if (kov !== szint) valtozott = true;
    return kov;
  });
  return valtozott ? { ...epulet, szintek } : epulet;
}

function metszetCsere<T extends { metszet?: MetszetVonal[] }>(szint: T, lista: readonly MetszetVonal[]): T {
  const kov = lista.length === 0 ? undefined : feliratoz(lista);
  const regi = szint.metszet;
  if (regi === undefined && kov === undefined) return szint;
  if (regi && kov && ugyanaz(regi, kov)) return szint;
  if (!kov) {
    const next = { ...szint };
    delete next.metszet;
    return next;
  }
  return { ...szint, metszet: kov };
}

function feliratoz(lista: readonly MetszetVonal[]): MetszetVonal[] {
  return lista.map((vonal, index) => {
    const jel = metszetJel(index);
    return jel === vonal.jel ? vonal : { ...vonal, jel };
  });
}

function nyil(
  x: number,
  y: number,
  bal: { x: number; y: number },
  irany: { x: number; y: number },
): MetszetSzakasz[] {
  const hegy = { x: x + bal.x * NYIL_HOSSZ_MM, y: y + bal.y * NYIL_HOSSZ_MM };
  const to = { x: hegy.x - bal.x * NYIL_FEJ_MM, y: hegy.y - bal.y * NYIL_FEJ_MM };
  return [
    { x1: x, y1: y, x2: hegy.x, y2: hegy.y },
    {
      x1: hegy.x,
      y1: hegy.y,
      x2: to.x + irany.x * NYIL_SZARNY_MM,
      y2: to.y + irany.y * NYIL_SZARNY_MM,
    },
    {
      x1: hegy.x,
      y1: hegy.y,
      x2: to.x - irany.x * NYIL_SZARNY_MM,
      y2: to.y - irany.y * NYIL_SZARNY_MM,
    },
  ];
}

function jelHely(x: number, y: number, bal: { x: number; y: number }): { x: number; y: number } {
  const tav = NYIL_HOSSZ_MM + JEL_TOVABB_MM;
  return { x: x + bal.x * tav, y: y + bal.y * tav };
}

function vonalANyersbol(item: unknown): MetszetVonal | null {
  if (!item || typeof item !== "object" || Array.isArray(item)) return null;
  const row = item as Partial<MetszetVonal>;
  if (typeof row.id !== "string" || !row.id.trim()) return null;
  if (!metszetBalIrany(row.x1 ?? Number.NaN, row.y1 ?? Number.NaN, row.x2 ?? Number.NaN, row.y2 ?? Number.NaN)) return null;
  return {
    id: row.id.trim(),
    x1: row.x1 as number,
    y1: row.y1 as number,
    x2: row.x2 as number,
    y2: row.y2 as number,
    jel: "",
  };
}

function ugyanaz(a: readonly MetszetVonal[], b: readonly MetszetVonal[]): boolean {
  if (a.length !== b.length) return false;
  return a.every((vonal, index) => {
    const masik = b[index];
    return vonal.id === masik.id
      && vonal.jel === masik.jel
      && vonal.x1 === masik.x1
      && vonal.y1 === masik.y1
      && vonal.x2 === masik.x2
      && vonal.y2 === masik.y2;
  });
}

/** A -0 a sík egyenletében ugyanaz, a teszt és a felirat +0-t kap. */
function elojelNelkul(value: number): number {
  return value === 0 ? 0 : value;
}

function szam(value: unknown): value is number {
  return typeof value === "number" && Number.isFinite(value);
}
