/**
 * Vektorvonalból faljelölt. A koordináta már modell-milliméter, +Y lefelé.
 * A felismerés nem ír modellt: a fal a felhasználó elfogadására születik.
 *
 * Két közeli párhuzamos él egy középvonal. 80–600 mm a fal vastagsága.
 * 40 mm alatt sraff, 40–80 mm csak a listából kérhető. A kóta magányos
 * vonal, mindkét végén rövid keresztvonással. Az ív, a mutató és az átló
 * kimarad. Négy sarkon találkozó középvonal egy helyiség, nem nyolc fal.
 */
import {
  MIERT_PARHUZAMOS_EL,
  sarokraHuz,
  uresFalJelolt,
  zartHelyisegek,
  type FalJelolt,
  type FalJeloltEredmeny,
} from "./felismeres";

export interface VonalSzakasz {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

const MIN_HOSSZ_MM = 400;
const MIN_FAL_MM = 80;
const MAX_FAL_MM = 600;
const SRAFF_MM = 40;
/** A keresztvonás és a toldalék ennyire érhet a vonalhoz. */
const ERINT_MM = 50;
/** Egymásra rajzolt él egy vonal. Ennél távolabb már másik él. */
const EGYBE_MM = 2;
/** Ennél kisebb rés ugyanaz az él. Az ajtónyílás ennél nagyobb, és szakít. */
const RES_HID_MM = 20;

interface Darab {
  horizontal: boolean;
  perp: number;
  a0: number;
  a1: number;
}

interface Sav {
  a0: number;
  a1: number;
}

interface El {
  horizontal: boolean;
  perp0: number;
  perp: number;
  db: number;
  spans: Sav[];
  intervals: Sav[];
}

/** Üres bemenet üres lista. A bemenet tömbje nem változik. */
export function falJeloltVonalak(vonalak: readonly VonalSzakasz[] | null | undefined): FalJeloltEredmeny {
  if (!vonalak || vonalak.length === 0) return uresFalJelolt();
  const pieces = darabok(vonalak);
  const kotta = kottaDarabok(pieces);
  const elek = vonalElek(kotta.megmarad);
  const sraff = sraffElek(elek);
  const szet = parosit(sraff.megmarad);
  sarokraHuz(szet.candidates);
  szet.candidates.sort(rendez);
  szet.kerheto.sort(rendez);
  return {
    candidates: szet.candidates,
    helyisegek: zartHelyisegek(szet.candidates),
    kerheto: szet.kerheto,
    kottaElhagyva: kotta.db,
    sraffElhagyva: sraff.db,
  };
}

function darabok(vonalak: readonly VonalSzakasz[]): Darab[] {
  const lista: Darab[] = [];
  for (const vonal of vonalak) {
    const darab = tengely(vonal);
    if (darab) lista.push(darab);
  }
  return lista;
}

/** Átló, mutatóvonal és ívhúr nem tengely. Azokból nem lesz faljelölt. */
function tengely(vonal: VonalSzakasz | null | undefined): Darab | null {
  if (!vonal) return null;
  const { x1, y1, x2, y2 } = vonal;
  if (!Number.isFinite(x1) || !Number.isFinite(y1) || !Number.isFinite(x2) || !Number.isFinite(y2)) return null;
  const dx = x2 - x1;
  const dy = y2 - y1;
  const adx = Math.abs(dx);
  const ady = Math.abs(dy);
  const hossz = Math.hypot(dx, dy);
  if (!(hossz > 1)) return null;
  const minor = Math.min(adx, ady);
  const major = Math.max(adx, ady);
  if (minor > Math.max(2, major * 0.02)) return null;
  if (adx >= ady) {
    return { horizontal: true, perp: (y1 + y2) / 2, a0: Math.min(x1, x2), a1: Math.max(x1, x2) };
  }
  return { horizontal: false, perp: (x1 + x2) / 2, a0: Math.min(y1, y2), a1: Math.max(y1, y2) };
}

function kottaDarabok(pieces: readonly Darab[]): { megmarad: Darab[]; db: number } {
  const rovidek = pieces.filter((darab) => hossz(darab) < MIN_HOSSZ_MM);
  const hosszak = pieces.filter((darab) => hossz(darab) >= MIN_HOSSZ_MM);
  const dimvonalak = hosszak.filter((darab) => kottaVonal(darab, rovidek));
  const kotta = new Set<Darab>(dimvonalak);
  for (const darab of rovidek) {
    if (dimvonalak.some((dim) => erint(dim, darab))) kotta.add(darab);
  }
  for (const darab of hosszak) {
    if (kotta.has(darab)) continue;
    if (!dimvonalak.some((dim) => erint(dim, darab))) continue;
    if (vanParja(darab, hosszak)) continue;
    kotta.add(darab);
  }
  return {
    megmarad: hosszak.filter((darab) => !kotta.has(darab)),
    db: kotta.size,
  };
}

/** Mindkét végén rövid merőleges kereszt. A hosszú falvég nem kereszt. */
function kottaVonal(vonal: Darab, rovidek: readonly Darab[]): boolean {
  let eleje = false;
  let vege = false;
  for (const rovid of rovidek) {
    if (rovid.horizontal === vonal.horizontal) continue;
    if (!keresztRajta(vonal, rovid)) continue;
    if (Math.abs(rovid.perp - vonal.a0) <= ERINT_MM) eleje = true;
    if (Math.abs(rovid.perp - vonal.a1) <= ERINT_MM) vege = true;
  }
  return eleje && vege;
}

function keresztRajta(hosszu: Darab, rovid: Darab): boolean {
  return hosszu.perp >= rovid.a0 - ERINT_MM && hosszu.perp <= rovid.a1 + ERINT_MM;
}

function erint(a: Darab, b: Darab): boolean {
  if (a.horizontal === b.horizontal) return false;
  const aSpan = b.perp >= a.a0 - ERINT_MM && b.perp <= a.a1 + ERINT_MM;
  const bSpan = a.perp >= b.a0 - ERINT_MM && a.perp <= b.a1 + ERINT_MM;
  return aSpan && bSpan;
}

/** A kettős falélet a kóta toldaléka nem viszi magával. */
function vanParja(darab: Darab, hosszak: readonly Darab[]): boolean {
  for (const masik of hosszak) {
    if (masik === darab || masik.horizontal !== darab.horizontal) continue;
    const dist = Math.abs(masik.perp - darab.perp);
    if (dist < MIN_FAL_MM || dist > MAX_FAL_MM) continue;
    const a0 = Math.max(darab.a0, masik.a0);
    const a1 = Math.min(darab.a1, masik.a1);
    if (a1 - a0 >= MIN_HOSSZ_MM) return true;
  }
  return false;
}

function vonalElek(darabok: readonly Darab[]): El[] {
  const sorted = [...darabok].sort((a, b) => Number(b.horizontal) - Number(a.horizontal) || a.perp - b.perp || a.a0 - b.a0);
  const lista: El[] = [];
  for (const darab of sorted) {
    let cel = lista.find((el) => el.horizontal === darab.horizontal && Math.abs(el.perp0 - darab.perp) <= EGYBE_MM);
    if (!cel) {
      cel = { horizontal: darab.horizontal, perp0: darab.perp, perp: darab.perp, db: 0, spans: [], intervals: [] };
      lista.push(cel);
    }
    cel.db += 1;
    cel.perp = (cel.perp * (cel.db - 1) + darab.perp) / cel.db;
    cel.spans.push({ a0: darab.a0, a1: darab.a1 });
  }
  for (const el of lista) el.intervals = osszevon(el.spans, RES_HID_MM);
  return lista;
}

function osszevon(spans: readonly Sav[], hid: number): Sav[] {
  const sorted = [...spans].sort((a, b) => a.a0 - b.a0 || a.a1 - b.a1);
  const out: Sav[] = [];
  for (const span of sorted) {
    const last = out[out.length - 1];
    if (last && span.a0 <= last.a1 + hid) last.a1 = Math.max(last.a1, span.a1);
    else out.push({ a0: span.a0, a1: span.a1 });
  }
  return out;
}

function sraffElek(elek: readonly El[]): { megmarad: El[]; db: number } {
  const parent = elek.map((_, index) => index);
  const find = (index: number): number => {
    let root = index;
    while (parent[root] !== root) root = parent[root];
    let cursor = index;
    while (parent[cursor] !== root) {
      const next = parent[cursor];
      parent[cursor] = root;
      cursor = next;
    }
    return root;
  };
  for (let i = 0; i < elek.length; i++) {
    for (let j = i + 1; j < elek.length; j++) {
      if (!sraffPar(elek[i], elek[j])) continue;
      const left = find(i);
      const right = find(j);
      if (left !== right) parent[right] = left;
    }
  }
  const groups = new Map<number, number[]>();
  for (let i = 0; i < elek.length; i++) {
    const root = find(i);
    const list = groups.get(root);
    if (list) list.push(i);
    else groups.set(root, [i]);
  }
  const drop = new Set<number>();
  for (const list of groups.values()) {
    if (list.length < 2) continue;
    for (const index of list) drop.add(index);
  }
  return { megmarad: elek.filter((_, index) => !drop.has(index)), db: drop.size };
}

function sraffPar(a: El, b: El): boolean {
  if (a.horizontal !== b.horizontal) return false;
  const dist = Math.abs(a.perp - b.perp);
  if (!(dist > EGYBE_MM) || dist >= SRAFF_MM) return false;
  const overlap = atfed(a, b);
  const shorter = Math.min(fedes(a), fedes(b));
  return overlap >= 100 && overlap >= shorter * 0.45;
}

function atfed(a: El, b: El): number {
  let sum = 0;
  for (const left of a.intervals) {
    for (const right of b.intervals) {
      const a0 = Math.max(left.a0, right.a0);
      const a1 = Math.min(left.a1, right.a1);
      if (a1 > a0) sum += a1 - a0;
    }
  }
  return sum;
}

function fedes(el: El): number {
  return el.intervals.reduce((sum, sav) => sum + (sav.a1 - sav.a0), 0);
}

function parosit(elek: readonly El[]): { candidates: FalJelolt[]; kerheto: FalJelolt[] } {
  const parok: { i: number; j: number; dist: number; savok: Sav[] }[] = [];
  for (let i = 0; i < elek.length; i++) {
    for (let j = i + 1; j < elek.length; j++) {
      const a = elek[i];
      const b = elek[j];
      if (a.horizontal !== b.horizontal) continue;
      const dist = Math.abs(a.perp - b.perp);
      if (dist < SRAFF_MM || dist > MAX_FAL_MM) continue;
      const savok = metszet(a.intervals, b.intervals).filter((sav) => sav.a1 - sav.a0 >= MIN_HOSSZ_MM);
      if (savok.length === 0) continue;
      parok.push({ i, j, dist, savok });
    }
  }
  parok.sort((a, b) => a.dist - b.dist || a.i - b.i || a.j - b.j);
  const used = new Array<boolean>(elek.length).fill(false);
  const candidates: FalJelolt[] = [];
  const kerheto: FalJelolt[] = [];
  for (const par of parok) {
    if (used[par.i] || used[par.j]) continue;
    used[par.i] = true;
    used[par.j] = true;
    const a = elek[par.i];
    const b = elek[par.j];
    const kozep = (a.perp + b.perp) / 2;
    const cel = par.dist >= MIN_FAL_MM ? candidates : kerheto;
    for (const sav of par.savok) {
      cel.push(a.horizontal
        ? jelolt(sav.a0, kozep, sav.a1, kozep, par.dist)
        : jelolt(kozep, sav.a0, kozep, sav.a1, par.dist));
    }
  }
  return { candidates, kerheto };
}

function metszet(a: readonly Sav[], b: readonly Sav[]): Sav[] {
  const out: Sav[] = [];
  for (const left of a) {
    for (const right of b) {
      const a0 = Math.max(left.a0, right.a0);
      const a1 = Math.min(left.a1, right.a1);
      if (a1 > a0) out.push({ a0, a1 });
    }
  }
  return out;
}

function jelolt(x1: number, y1: number, x2: number, y2: number, thicknessMm: number): FalJelolt {
  return {
    x1,
    y1,
    x2,
    y2,
    thicknessMm,
    confidence: 0.9,
    miert: MIERT_PARHUZAMOS_EL,
  };
}

function hossz(darab: Darab): number {
  return darab.a1 - darab.a0;
}

function rendez(a: FalJelolt, b: FalJelolt): number {
  return a.y1 - b.y1 || a.x1 - b.x1 || a.y2 - b.y2 || a.x2 - b.x2;
}
