/**
 * Világos alaprajz sötét, tengelypárhuzamos vonalaiból faljelöltek.
 * A jelöltet a felhasználó fogadja el: ez a függvény nem ír modellt,
 * nem ment, és nem nyúl a felülethez.
 *
 * Koordináta: a kép bal felső sarka (0, 0), +Y lefelé, milliméter.
 * A pont a képpont közepe: (index + 0.5) × mmPerPixel.
 * Két közeli párhuzamos él egy középvonal; a vastagság a két él
 * középvonalának távolsága. Egyetlen vonal vastagsága 0, bizalma alacsonyabb.
 * Ferde vonalból nem lesz fal.
 */

export interface FalJelolt {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  thicknessMm: number;
  confidence: number;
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
}

const DEFAULT_MIN_LENGTH_MM = 400;
const DEFAULT_DARKNESS = 80;
/** Szemben álló helyiségfalak ne olvadjanak egy vastag falba. */
const MAX_WALL_THICKNESS_MM = 600;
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

export function falJelolt(input: FalJeloltBemenet): FalJeloltEredmeny {
  const raster = rasterOf(input);
  if (!raster) return { candidates: [] };

  const edges = [
    ...collectEdges(raster, true),
    ...collectEdges(raster, false),
  ];
  const candidates = pairEdges(raster, edges);
  candidates.sort(compareCandidates);
  return { candidates };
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
  if (vizszintes) {
    return { x1: along0, y1: perp, x2: along1, y2: perp, thicknessMm, confidence };
  }
  return { x1: perp, y1: along0, x2: perp, y2: along1, thicknessMm, confidence };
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
