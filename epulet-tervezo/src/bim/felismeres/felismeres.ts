/**
 * Világos alaprajz sötét, tengelypárhuzamos vonalaiból faljelöltek.
 * A jelöltet a felhasználó fogadja el: ez a függvény nem ír modellt,
 * nem ment, és nem nyúl a felülethez.
 *
 * Koordináta: a kép bal felső sarka (0, 0), +Y lefelé, milliméter.
 * A pont a képpont közepe: (index + 0.5) × mmPerPixel.
 * Két közeli párhuzamos él egy középvonal; a vastagság a két él
 * középvonalának távolsága. Egyetlen vonal vastagsága 0, bizalma alacsonyabb.
 * 80 mm alatt a pár nem automatikus fal, 40 mm-nél közelebbi sűrű
 * párhuzamos sraff, a végein rövid keresztvonásos magányos vonal kóta.
 * Ferde vonalból nem lesz fal. Négy sarkon találkozó középvonal egy helyiség.
 */

/** A listában megtartott faljelölt oka. */
export const MIERT_PARHUZAMOS_EL = "párhuzamos él";

export interface FalJelolt {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  thicknessMm: number;
  confidence: number;
  /** Megtartott jelölt: párhuzamos él. */
  miert?: string;
  /** A rajzon egy helyiség falai ugyanazt a számot kapják. */
  csoport?: number;
}

/** Négy, sarkon találkozó középvonal. Elfogadáskor négy fal és egy helyiség. */
export interface HelyisegJelolt {
  falak: FalJelolt[];
}

export interface FalJeloltBemenet {
  width: number;
  height: number;
  /** 0 = fekete, 255 = fehér, sorfolytonos. */
  pixels: Uint8Array | number[];
  mmPerPixel: number;
  /** Ennél rövidebb sötét szakasz nem fal. Alap: 400. */
  minLengthMm?: number;
  /** Ennél nem világosabb képpont számít sötétnek. Alap: 80. */
  darknessThreshold?: number;
}

export interface FalJeloltEredmeny {
  candidates: FalJelolt[];
  /** Négy sarkon záródó középvonal. A candidates-ben is benne vannak. */
  helyisegek: HelyisegJelolt[];
  /** 40–80 mm vastag pár. A listából kérhető, magától nem faljelölt. */
  kerheto: FalJelolt[];
  kottaElhagyva: number;
  sraffElhagyva: number;
}

const DEFAULT_MIN_LENGTH_MM = 400;
const DEFAULT_DARKNESS = 80;
/** Ennél vékonyabb pár nem automatikus fal. A 40 mm alatti sraff. */
const MIN_WALL_THICKNESS_MM = 80;
/** Szemben álló helyiségfalak ne olvadjanak egy vastag falba. */
const MAX_WALL_THICKNESS_MM = 600;
/** Sűrű, ennél közelebbi párhuzamosak sraff, nem fal. */
const HATCH_GAP_MM = 40;
/** A középvonal vége legfeljebb ennyire állhat a saroktól, és még találkozik. */
const SAROK_MM = 1.5;
/** Néhány pixelnyi raszterzaj akkor sem fal, ha a mm-skála hosszúra nyújtja. */
const MIN_NOISE_PX = 6;
/** Egy scanline-on ennyi világos képpont még ugyanaz a vonal (rasztercsipesz). */
const RASTER_GAP_PX = 2;
/** A vastag él sorai legfeljebb ennyit csúszhatnak; a ferde sáv ettől szétesik. */
const ALIGN_TOL_PX = 2;
/** A vonal melletti sor/oszlop sötét aránya efölött már nem él, hanem folt vagy átló. */
const SIDE_DARK_MAX = 0.35;
const MIN_COVERAGE = 0.6;
const GAP_DARK_MAX = 0.15;
/** A csík hossza legalább ennyiszerese a vastagságának, különben folt. */
const MIN_ASPECT = 4;

interface Raster {
  width: number;
  height: number;
  pixels: Uint8Array | number[];
  threshold: number;
  mmPerPixel: number;
  minLengthMm: number;
}

interface Run {
  a0: number;
  a1: number;
}

interface Stripe {
  seedA0: number;
  seedA1: number;
  a0: number;
  a1: number;
  p0: number;
  p1: number;
}

interface Edge {
  vizszintes: boolean;
  a0: number;
  a1: number;
  p0: number;
  p1: number;
  coverage: number;
}

export function uresFalJelolt(): FalJeloltEredmeny {
  return { candidates: [], helyisegek: [], kerheto: [], kottaElhagyva: 0, sraffElhagyva: 0 };
}

export function falJelolt(input: FalJeloltBemenet): FalJeloltEredmeny {
  const raster = rasterOf(input);
  if (!raster) return uresFalJelolt();

  const edges = [
    ...collectEdges(raster, true),
    ...collectEdges(raster, false),
  ];
  const kotta = edges.filter((edge) => dimensionEdge(raster, edge));
  const kottaNelkul = edges.filter((edge) => !kotta.includes(edge));
  const sraff = hatchMask(raster, kottaNelkul);
  const falElek = kottaNelkul.filter((_, index) => !sraff[index]);
  const nyers = pairEdges(raster, falElek);
  const candidates: FalJelolt[] = [];
  const kerheto: FalJelolt[] = [];
  for (const jelolt of nyers) {
    if (jelolt.thicknessMm > MAX_WALL_THICKNESS_MM) continue;
    if (jelolt.thicknessMm > 0 && jelolt.thicknessMm < MIN_WALL_THICKNESS_MM) {
      if (jelolt.thicknessMm >= HATCH_GAP_MM) kerheto.push(jelolt);
      continue;
    }
    candidates.push(jelolt);
  }
  sarokraHuz(candidates);
  candidates.sort(compareCandidates);
  kerheto.sort(compareCandidates);
  return {
    candidates,
    helyisegek: zartHelyisegek(candidates),
    kerheto,
    kottaElhagyva: kotta.length,
    sraffElhagyva: sraff.filter(Boolean).length,
  };
}

function rasterOf(input: FalJeloltBemenet): Raster | null {
  if (!input?.pixels) return null;
  const { width, height, pixels, mmPerPixel } = input;
  if (!Number.isSafeInteger(width) || !Number.isSafeInteger(height) || width <= 0 || height <= 0) return null;
  const cells = width * height;
  if (!Number.isSafeInteger(cells) || pixels.length < cells) return null;
  if (!Number.isFinite(mmPerPixel) || mmPerPixel <= 0) return null;
  const minLengthMm = resolveMinLength(input.minLengthMm);
  if (minLengthMm === null) return null;
  return {
    width,
    height,
    pixels,
    threshold: resolveThreshold(input.darknessThreshold),
    mmPerPixel,
    minLengthMm,
  };
}

function resolveMinLength(value: number | undefined): number | null {
  if (value === undefined) return DEFAULT_MIN_LENGTH_MM;
  if (!Number.isFinite(value) || value <= 0) return null;
  return value;
}

function resolveThreshold(value: number | undefined): number {
  if (value === undefined || !Number.isFinite(value)) return DEFAULT_DARKNESS;
  if (value < 0) return 0;
  if (value > 255) return 255;
  return value;
}

function collectEdges(raster: Raster, vizszintes: boolean): Edge[] {
  const perpCount = vizszintes ? raster.height : raster.width;
  const alongCount = vizszintes ? raster.width : raster.height;
  const open: Stripe[] = [];
  const closed: Stripe[] = [];

  for (let p = 0; p < perpCount; p++) {
    const runs = bridgedRuns(raster, vizszintes, p, alongCount);
    const used = new Array<boolean>(runs.length).fill(false);
    const next: Stripe[] = [];
    for (const stripe of open) {
      const index = matchingRun(stripe, runs, used);
      if (index < 0) {
        closed.push(stripe);
        continue;
      }
      used[index] = true;
      const run = runs[index];
      stripe.a0 = Math.max(stripe.a0, run.a0);
      stripe.a1 = Math.min(stripe.a1, run.a1);
      stripe.p1 = p;
      next.push(stripe);
    }
    for (let i = 0; i < runs.length; i++) {
      if (used[i]) continue;
      const run = runs[i];
      next.push({
        seedA0: run.a0,
        seedA1: run.a1,
        a0: run.a0,
        a1: run.a1,
        p0: p,
        p1: p,
      });
    }
    open.length = 0;
    open.push(...next);
  }
  closed.push(...open);

  const edges: Edge[] = [];
  for (const stripe of closed) {
    const edge = acceptEdge(raster, vizszintes, stripe);
    if (edge) edges.push(edge);
  }
  return edges;
}

function bridgedRuns(raster: Raster, vizszintes: boolean, perp: number, alongCount: number): Run[] {
  const raw: Run[] = [];
  let i = 0;
  while (i < alongCount) {
    if (!darkAt(raster, vizszintes, i, perp)) {
      i++;
      continue;
    }
    const a0 = i;
    while (i + 1 < alongCount && darkAt(raster, vizszintes, i + 1, perp)) i++;
    raw.push({ a0, a1: i });
    i++;
  }
  if (raw.length === 0) return raw;

  const merged: Run[] = [];
  let current = raw[0];
  for (let k = 1; k < raw.length; k++) {
    const next = raw[k];
    if (next.a0 - current.a1 - 1 <= RASTER_GAP_PX) current = { a0: current.a0, a1: next.a1 };
    else {
      merged.push(current);
      current = next;
    }
  }
  merged.push(current);
  return merged.filter((run) => runLongEnough(raster, run.a0, run.a1));
}

function matchingRun(stripe: Stripe, runs: readonly Run[], used: readonly boolean[]): number {
  let best = -1;
  let bestDist = Infinity;
  for (let i = 0; i < runs.length; i++) {
    if (used[i]) continue;
    const run = runs[i];
    if (Math.abs(run.a0 - stripe.seedA0) > ALIGN_TOL_PX) continue;
    if (Math.abs(run.a1 - stripe.seedA1) > ALIGN_TOL_PX) continue;
    const dist = Math.abs(run.a0 - stripe.a0) + Math.abs(run.a1 - stripe.a1);
    if (dist < bestDist) {
      bestDist = dist;
      best = i;
    }
  }
  return best;
}

function acceptEdge(raster: Raster, vizszintes: boolean, stripe: Stripe): Edge | null {
  const { a0, a1, p0, p1 } = stripe;
  if (!runLongEnough(raster, a0, a1)) return null;
  const along = a1 - a0 + 1;
  const perp = p1 - p0 + 1;
  if (along < perp * MIN_ASPECT) return null;
  if (lineDarkFraction(raster, vizszintes, p0 - 1, a0, a1) > SIDE_DARK_MAX) return null;
  if (lineDarkFraction(raster, vizszintes, p1 + 1, a0, a1) > SIDE_DARK_MAX) return null;
  const coverage = coverageOf(raster, vizszintes, a0, a1, p0, p1);
  if (coverage < MIN_COVERAGE) return null;
  return { vizszintes, a0, a1, p0, p1, coverage };
}

function pairEdges(raster: Raster, edges: readonly Edge[]): FalJelolt[] {
  const pairs: { i: number; j: number; dist: number }[] = [];
  for (let i = 0; i < edges.length; i++) {
    for (let j = i + 1; j < edges.length; j++) {
      const dist = pairDistancePx(raster, edges[i], edges[j]);
      if (dist === null) continue;
      pairs.push({ i, j, dist });
    }
  }
  pairs.sort((a, b) => a.dist - b.dist || a.i - b.i || a.j - b.j);

  const used = new Array<boolean>(edges.length).fill(false);
  const candidates: FalJelolt[] = [];
  for (const pair of pairs) {
    if (used[pair.i] || used[pair.j]) continue;
    used[pair.i] = true;
    used[pair.j] = true;
    candidates.push(pairedCandidate(raster, edges[pair.i], edges[pair.j]));
  }
  for (let i = 0; i < edges.length; i++) {
    if (used[i]) continue;
    candidates.push(singleCandidate(raster, edges[i]));
  }
  return candidates;
}

/** Null, ha a két él nem ugyanannak a falnak a két oldala. */
function pairDistancePx(raster: Raster, a: Edge, b: Edge): number | null {
  if (a.vizszintes !== b.vizszintes) return null;
  const separated = a.p1 < b.p0 ? { low: a, high: b } : b.p1 < a.p0 ? { low: b, high: a } : null;
  if (!separated) return null;
  if (separated.high.p0 - separated.low.p1 < 2) return null;
  const dist = Math.abs(perpCenterPx(a) - perpCenterPx(b));
  if (dist * raster.mmPerPixel > MAX_WALL_THICKNESS_MM) return null;
  const a0 = Math.max(a.a0, b.a0);
  const a1 = Math.min(a.a1, b.a1);
  if (!runLongEnough(raster, a0, a1)) return null;
  const shorter = Math.min(a.a1 - a.a0, b.a1 - b.a0) + 1;
  if (a1 - a0 + 1 < shorter * 0.65) return null;
  if (gapDarkFraction(raster, a.vizszintes, separated.low, separated.high, a0, a1) > GAP_DARK_MAX) return null;
  return dist;
}

function pairedCandidate(raster: Raster, a: Edge, b: Edge): FalJelolt {
  const a0 = Math.max(a.a0, b.a0);
  const a1 = Math.min(a.a1, b.a1);
  const center = (perpCenterPx(a) + perpCenterPx(b)) / 2;
  const thicknessMm = Math.abs(perpCenterPx(a) - perpCenterPx(b)) * raster.mmPerPixel;
  const confidence = clamp01(0.74 + 0.2 * clamp01((a.coverage + b.coverage) / 2));
  return candidateAt(raster, a.vizszintes, a0, a1, center, thicknessMm, confidence);
}

function singleCandidate(raster: Raster, edge: Edge): FalJelolt {
  const confidence = clamp01(0.34 + 0.26 * clamp01(edge.coverage));
  return candidateAt(raster, edge.vizszintes, edge.a0, edge.a1, perpCenterPx(edge), 0, confidence);
}

function candidateAt(
  raster: Raster,
  vizszintes: boolean,
  a0: number,
  a1: number,
  perpCenter: number,
  thicknessMm: number,
  confidence: number,
): FalJelolt {
  const along0 = (a0 + 0.5) * raster.mmPerPixel;
  const along1 = (a1 + 0.5) * raster.mmPerPixel;
  const perp = perpCenter * raster.mmPerPixel;
  const miert = MIERT_PARHUZAMOS_EL;
  if (vizszintes) {
    return { x1: along0, y1: perp, x2: along1, y2: perp, thicknessMm, confidence, miert };
  }
  return { x1: perp, y1: along0, x2: perp, y2: along1, thicknessMm, confidence, miert };
}

function perpCenterPx(edge: Edge): number {
  return (edge.p0 + edge.p1 + 1) / 2;
}

function runLongEnough(raster: Raster, a0: number, a1: number): boolean {
  if (a1 < a0) return false;
  if (a1 - a0 + 1 < MIN_NOISE_PX) return false;
  return (a1 - a0) * raster.mmPerPixel + 1e-9 >= raster.minLengthMm;
}

function gapDarkFraction(
  raster: Raster,
  vizszintes: boolean,
  low: Edge,
  high: Edge,
  a0: number,
  a1: number,
): number {
  let dark = 0;
  let total = 0;
  for (let p = low.p1 + 1; p <= high.p0 - 1; p++) {
    for (let a = a0; a <= a1; a++) {
      total++;
      if (darkAt(raster, vizszintes, a, p)) dark++;
    }
  }
  return total === 0 ? 1 : dark / total;
}

function coverageOf(
  raster: Raster,
  vizszintes: boolean,
  a0: number,
  a1: number,
  p0: number,
  p1: number,
): number {
  let dark = 0;
  let total = 0;
  for (let p = p0; p <= p1; p++) {
    for (let a = a0; a <= a1; a++) {
      total++;
      if (darkAt(raster, vizszintes, a, p)) dark++;
    }
  }
  return total === 0 ? 0 : dark / total;
}

function lineDarkFraction(raster: Raster, vizszintes: boolean, perp: number, a0: number, a1: number): number {
  const limit = vizszintes ? raster.height : raster.width;
  if (perp < 0 || perp >= limit || a1 < a0) return 0;
  let dark = 0;
  const span = a1 - a0 + 1;
  for (let a = a0; a <= a1; a++) {
    if (darkAt(raster, vizszintes, a, perp)) dark++;
  }
  return dark / span;
}

function darkAt(raster: Raster, vizszintes: boolean, along: number, perp: number): boolean {
  const index = vizszintes ? perp * raster.width + along : along * raster.width + perp;
  return raster.pixels[index] <= raster.threshold;
}

function compareCandidates(a: FalJelolt, b: FalJelolt): number {
  return a.y1 - b.y1 || a.x1 - b.x1 || a.y2 - b.y2 || a.x2 - b.x2;
}

function clamp01(value: number): number {
  if (value < 0) return 0;
  if (value > 1) return 1;
  return value;
}

/** Mindkét végén rövid, a vonalra merőleges sötét kereszt: kótavonal. */
function dimensionEdge(raster: Raster, edge: Edge): boolean {
  return tickAt(raster, edge, true) && tickAt(raster, edge, false);
}

function tickAt(raster: Raster, edge: Edge, atStart: boolean): boolean {
  const along = atStart ? edge.a0 : edge.a1;
  const limit = edge.vizszintes ? raster.height : raster.width;
  let p0 = edge.p0;
  let p1 = edge.p1;
  while (p0 > 0 && darkNearAlong(raster, edge.vizszintes, along, p0 - 1)) p0--;
  while (p1 + 1 < limit && darkNearAlong(raster, edge.vizszintes, along, p1 + 1)) p1++;
  const lenPx = p1 - p0 + 1;
  const thick = edge.p1 - edge.p0 + 1;
  if (lenPx < thick + 2) return false;
  const lenMm = (lenPx - 1) * raster.mmPerPixel;
  return lenMm > 0 && lenMm < raster.minLengthMm;
}

function darkNearAlong(raster: Raster, vizszintes: boolean, along: number, perp: number): boolean {
  const limit = vizszintes ? raster.width : raster.height;
  for (let delta = -1; delta <= 1; delta++) {
    const next = along + delta;
    if (next < 0 || next >= limit) continue;
    if (darkAt(raster, vizszintes, next, perp)) return true;
  }
  return false;
}

/** Sűrű, 40 mm-nél közelebbi, átfedő párhuzamosok. A lánc egy sraff. */
function hatchMask(raster: Raster, edges: readonly Edge[]): boolean[] {
  const parent = edges.map((_, index) => index);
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
  for (let i = 0; i < edges.length; i++) {
    for (let j = i + 1; j < edges.length; j++) {
      if (!hatchPair(raster, edges[i], edges[j])) continue;
      const left = find(i);
      const right = find(j);
      if (left !== right) parent[right] = left;
    }
  }
  const groups = new Map<number, number[]>();
  for (let i = 0; i < edges.length; i++) {
    const root = find(i);
    const list = groups.get(root);
    if (list) list.push(i);
    else groups.set(root, [i]);
  }
  const drop = new Array<boolean>(edges.length).fill(false);
  for (const list of groups.values()) {
    if (list.length < 2) continue;
    for (const index of list) drop[index] = true;
  }
  return drop;
}

function hatchPair(raster: Raster, a: Edge, b: Edge): boolean {
  if (a.vizszintes !== b.vizszintes) return false;
  const dist = Math.abs(perpCenterPx(a) - perpCenterPx(b)) * raster.mmPerPixel;
  if (!(dist > 0) || dist >= HATCH_GAP_MM) return false;
  const a0 = Math.max(a.a0, b.a0);
  const a1 = Math.min(a.a1, b.a1);
  const overlap = a1 - a0 + 1;
  if (overlap < 4) return false;
  const shorter = Math.min(a.a1 - a.a0, b.a1 - b.a0) + 1;
  return overlap >= shorter * 0.45;
}

/**
 * A vastag fal középvonala a sarok előtt fél vastagsággal ér véget.
 * A merőleges szomszédig húzzuk, ha az a falvastagságon belül van.
 * A 80 mm-nél vékonyabb és a nulla vastagságú vonal a helyén marad.
 */
export function sarokraHuz(falak: readonly FalJelolt[]): void {
  const vizszintes = falak.filter((fal) => Math.abs(fal.y1 - fal.y2) <= SAROK_MM);
  const fuggoleges = falak.filter((fal) => Math.abs(fal.x1 - fal.x2) <= SAROK_MM);
  for (const viz of vizszintes) {
    for (const fug of fuggoleges) huzSarok(viz, fug);
  }
}

function huzSarok(viz: FalJelolt, fug: FalJelolt): void {
  if (viz.thicknessMm < MIN_WALL_THICKNESS_MM || fug.thicknessMm < MIN_WALL_THICKNESS_MM) return;
  const tol = Math.max(viz.thicknessMm, fug.thicknessMm);
  const x = (fug.x1 + fug.x2) / 2;
  const y = (viz.y1 + viz.y2) / 2;
  const vizEleje = Math.abs(viz.x1 - x) <= Math.abs(viz.x2 - x);
  const fugEleje = Math.abs(fug.y1 - y) <= Math.abs(fug.y2 - y);
  const vx = vizEleje ? viz.x1 : viz.x2;
  const fy = fugEleje ? fug.y1 : fug.y2;
  if (Math.abs(vx - x) > tol || Math.abs(fy - y) > tol) return;
  if (Math.hypot(vx - x, fy - y) > tol * Math.SQRT2 + 1e-6) return;
  const vizMasik = vizEleje ? viz.x2 : viz.x1;
  const fugMasik = fugEleje ? fug.y2 : fug.y1;
  if (Math.abs(x - vizMasik) < DEFAULT_MIN_LENGTH_MM) return;
  if (Math.abs(y - fugMasik) < DEFAULT_MIN_LENGTH_MM) return;
  if (vizEleje) viz.x1 = x;
  else viz.x2 = x;
  if (fugEleje) fug.y1 = y;
  else fug.y2 = y;
}

/** Négy középvonal, amelyek négy sarkon találkoznak. Nyolc él helyett egy helyiség. */
export function zartHelyisegek(falak: readonly FalJelolt[]): HelyisegJelolt[] {
  const vizszintes = falak.filter((fal) => (
    Math.abs(fal.y1 - fal.y2) <= SAROK_MM && Math.abs(fal.x2 - fal.x1) >= DEFAULT_MIN_LENGTH_MM
  ));
  const fuggoleges = falak.filter((fal) => (
    Math.abs(fal.x1 - fal.x2) <= SAROK_MM && Math.abs(fal.y2 - fal.y1) >= DEFAULT_MIN_LENGTH_MM
  ));
  const foglalt = new Set<FalJelolt>();
  const helyisegek: HelyisegJelolt[] = [];
  for (let i = 0; i < vizszintes.length; i++) {
    for (let j = i + 1; j < vizszintes.length; j++) {
      for (let a = 0; a < fuggoleges.length; a++) {
        for (let b = a + 1; b < fuggoleges.length; b++) {
          const csoport = [vizszintes[i], vizszintes[j], fuggoleges[a], fuggoleges[b]];
          if (csoport.some((fal) => foglalt.has(fal))) continue;
          if (!teglalap(vizszintes[i], vizszintes[j], fuggoleges[a], fuggoleges[b])) continue;
          for (const fal of csoport) foglalt.add(fal);
          helyisegek.push({ falak: csoport });
        }
      }
    }
  }
  return helyisegek;
}

function teglalap(elso: FalJelolt, masodik: FalJelolt, bal: FalJelolt, jobb: FalJelolt): boolean {
  const y1 = (elso.y1 + elso.y2) / 2;
  const y2 = (masodik.y1 + masodik.y2) / 2;
  const x1 = (bal.x1 + bal.x2) / 2;
  const x2 = (jobb.x1 + jobb.x2) / 2;
  if (Math.abs(y1 - y2) <= SAROK_MM || Math.abs(x1 - x2) <= SAROK_MM) return false;
  return erintX(elso, x1) && erintX(elso, x2) && erintX(masodik, x1) && erintX(masodik, x2)
    && erintY(bal, y1) && erintY(bal, y2) && erintY(jobb, y1) && erintY(jobb, y2);
}

function erintX(fal: FalJelolt, x: number): boolean {
  return Math.abs(fal.x1 - x) <= SAROK_MM || Math.abs(fal.x2 - x) <= SAROK_MM;
}

function erintY(fal: FalJelolt, y: number): boolean {
  return Math.abs(fal.y1 - y) <= SAROK_MM || Math.abs(fal.y2 - y) <= SAROK_MM;
}
