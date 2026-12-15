/**
 * A kijelölt elem fogópontja. A húzás a méretet írja, a tulajdonság panel mezői megmaradnak.
 * Üres kijelölésnél nincs pont: a kattintás nem hagy fogót a rajzon.
 */
import { BUTOR_MAX_MM, BUTOR_MIN_MM, setSize, type Butor } from "../butor/model/butor";
import {
  LEPCSO_STEP_MAX,
  LEPCSO_STEP_MIN,
  createLepcso,
  type Lepcso,
} from "../lepcso";
import { huzNyilasSzel, type NyilasSzel } from "../nyilas/elhelyezes";
import {
  PILLER_OLDAL_MAX_MM,
  PILLER_OLDAL_MIN_MM,
  createPiller,
  type Piller,
} from "../piller";
import { wallSegments } from "../../model/geometry";
import { moveNode } from "../../model/mutate";
import type { BuildingModel, Point, Wall } from "../../model/types";

const BUTOR_MEGALL = "A bútor mérete 50 és 6000 mm között marad.";
const PILLER_MEGALL = "A pillér oldala 100 és 1500 mm között marad.";
const LEPCSO_MEGALL = "A lépcső fokszáma 3 és 30 között marad.";

/** A téglalap sarkai: bal-felső, jobb-felső, jobb-alsó, bal-alsó, a helyi tengelyen. */
const SAROK_JEL = [
  [-1, -1],
  [1, -1],
  [1, 1],
  [-1, 1],
] as const;

export type Sarok = 0 | 1 | 2 | 3;

export type Fogopont =
  | { elem: "fal"; id: string; nodeId: string; x: number; y: number }
  | { elem: "nyilas"; id: string; szel: NyilasSzel; x: number; y: number }
  | { elem: "butor"; id: string; sarok: Sarok; x: number; y: number }
  | { elem: "lepcso"; id: string; veg: NyilasSzel; x: number; y: number }
  | { elem: "piller"; id: string; sarok: Sarok | "sugar"; x: number; y: number };

export interface FogopontEredmeny {
  model: BuildingModel;
  status: string | null;
}

export interface FogopontBemenet {
  model: BuildingModel;
  wallIds: readonly string[];
  openingIds: readonly string[];
  butorok: readonly Butor[];
  butorIds: readonly string[];
  lepcok: readonly Lepcso[];
  lepcsoIds: readonly string[];
  pillerek: readonly Piller[];
  pillerIds: readonly string[];
}

/** Csak a kijelölt elemek sarkai. Üres lista, ha nincs kijelölés. */
export function fogopontok(bemenet: FogopontBemenet): Fogopont[] {
  const pontok: Fogopont[] = [];
  const falak = new Set(bemenet.wallIds);
  for (const wall of bemenet.model.walls) {
    if (falak.has(wall.id)) pontok.push(...falFogok(bemenet.model, wall));
  }
  const nyilasok = new Set(bemenet.openingIds);
  for (const opening of bemenet.model.openings) {
    if (!nyilasok.has(opening.id)) continue;
    const wall = bemenet.model.walls.find((item) => item.id === opening.wallId);
    if (!wall) continue;
    const kezdet = pontAFalon(bemenet.model, wall, opening.offsetMm);
    const veg = pontAFalon(bemenet.model, wall, opening.offsetMm + opening.widthMm);
    if (kezdet) pontok.push({ elem: "nyilas", id: opening.id, szel: "kezdet", x: kezdet.x, y: kezdet.y });
    if (veg) pontok.push({ elem: "nyilas", id: opening.id, szel: "veg", x: veg.x, y: veg.y });
  }
  const butorIds = new Set(bemenet.butorIds);
  for (const butor of bemenet.butorok) {
    if (!butorIds.has(butor.id)) continue;
    sarkok(butor.x, butor.y, butor.widthMm, butor.depthMm, butor.rotationDeg).forEach((pont, sarok) => {
      pontok.push({ elem: "butor", id: butor.id, sarok: sarok as Sarok, x: pont.x, y: pont.y });
    });
  }
  const lepcsoIds = new Set(bemenet.lepcsoIds);
  for (const lepcso of bemenet.lepcok) {
    if (!lepcsoIds.has(lepcso.id)) continue;
    const hossz = lepcso.runMm * lepcso.stepCount;
    const kezdet = vilag(lepcso, 0, -hossz / 2);
    const veg = vilag(lepcso, 0, hossz / 2);
    pontok.push({ elem: "lepcso", id: lepcso.id, veg: "kezdet", x: kezdet.x, y: kezdet.y });
    pontok.push({ elem: "lepcso", id: lepcso.id, veg: "veg", x: veg.x, y: veg.y });
  }
  const pillerIds = new Set(bemenet.pillerIds);
  for (const piller of bemenet.pillerek) {
    if (!pillerIds.has(piller.id)) continue;
    if (piller.kind === "KOR") {
      const sugar = vilag(piller, piller.widthMm / 2, 0);
      pontok.push({ elem: "piller", id: piller.id, sarok: "sugar", x: sugar.x, y: sugar.y });
      continue;
    }
    sarkok(piller.x, piller.y, piller.widthMm, piller.depthMm, piller.rotationDeg).forEach((pont, sarok) => {
      pontok.push({ elem: "piller", id: piller.id, sarok: sarok as Sarok, x: pont.x, y: pont.y });
    });
  }
  return pontok;
}

/**
 * A fogópont húzása a kiinduló modellen. A fal vastagsága, a bútor magassága
 * és a lépcső panelmezői nem innen változnak. Nem dob hibát.
 */
export function huzFogopont(
  model: BuildingModel,
  grip: Fogopont,
  x: number,
  y: number,
  dx: number,
  dy: number,
): FogopontEredmeny {
  if (grip.elem === "fal") return { model: huzFalVegpont(model, grip.id, grip.nodeId, x, y), status: null };
  if (grip.elem === "nyilas") return huzNyilasSzel(model, grip.id, grip.szel, dx, dy);
  if (grip.elem === "butor") {
    const butor = (model.butorok ?? []).find((item) => item.id === grip.id);
    if (!butor) return { model, status: null };
    const eredmeny = huzButorSarok(butor, grip.sarok, x, y);
    return { model: csereButor(model, eredmeny.butor), status: eredmeny.status };
  }
  if (grip.elem === "lepcso") {
    const lepcso = (model.lepcok ?? []).find((item) => item.id === grip.id);
    if (!lepcso) return { model, status: null };
    const eredmeny = huzLepcsoVeg(lepcso, grip.veg, x, y);
    return { model: csereLepcso(model, eredmeny.lepcso), status: eredmeny.status };
  }
  const piller = (model.pillerek ?? []).find((item) => item.id === grip.id);
  if (!piller) return { model, status: null };
  const eredmeny = grip.sarok === "sugar"
    ? huzPillerSugar(piller, x, y)
    : huzPillerSarok(piller, grip.sarok, x, y);
  return { model: cserePiller(model, eredmeny.piller), status: eredmeny.status };
}

/** A fal két végpontjának egyike mozdul. A másik vég koordinátája marad. A vastagság nem változik. */
export function huzFalVegpont(model: BuildingModel, wallId: string, nodeId: string, x: number, y: number): BuildingModel {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return model;
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall || wall.nodeIds.length < 2) return model;
  const elso = wall.nodeIds[0];
  const utolso = wall.nodeIds[wall.nodeIds.length - 1];
  if (nodeId !== elso && nodeId !== utolso) return model;
  const node = model.nodes.find((item) => item.id === nodeId);
  if (!node) return model;
  if (Math.abs(node.x - x) < 1e-6 && Math.abs(node.y - y) < 1e-6) return model;
  return moveNode(model, nodeId, x, y);
}

/** A szemközti sarok marad. A szélesség és a mélység 50..6000 mm, a magasság a panelen marad. */
export function huzButorSarok(butor: Butor, sarok: Sarok, x: number, y: number): { butor: Butor; status: string | null } {
  const valtozatlan = { butor, status: null as string | null };
  if (!Number.isFinite(x) || !Number.isFinite(y)) return valtozatlan;
  const jel = SAROK_JEL[sarok];
  if (!jel) return valtozatlan;
  const meret = meretSaroktol(butor.x, butor.y, butor.widthMm, butor.depthMm, butor.rotationDeg, jel, x, y);
  if (!meret) return valtozatlan;
  const width = korlat(meret.szeles, BUTOR_MIN_MM, BUTOR_MAX_MM);
  const depth = korlat(meret.mely, BUTOR_MIN_MM, BUTOR_MAX_MM);
  const sized = setSize(butor, width, depth, butor.heightMm);
  const center = kozepASzemkoztitol(meret.horgony, butor.rotationDeg, jel, width, depth);
  const kov = Math.abs(sized.x - center.x) < 1e-6 && Math.abs(sized.y - center.y) < 1e-6
    ? sized
    : { ...sized, x: center.x, y: center.y };
  const status = savonKivul(meret.szeles, BUTOR_MIN_MM, BUTOR_MAX_MM) || savonKivul(meret.mely, BUTOR_MIN_MM, BUTOR_MAX_MM)
    ? BUTOR_MEGALL
    : null;
  return { butor: kov, status };
}

/**
 * A kar vége a hosszt a fokszámban tartja, a belépés a saját sávjában marad.
 * A másik vég helyben marad. A panel mezői (szélesség, fellépés, belépés) nem esnek ki.
 */
export function huzLepcsoVeg(lepcso: Lepcso, veg: NyilasSzel, x: number, y: number): { lepcso: Lepcso; status: string | null } {
  const valtozatlan = { lepcso, status: null as string | null };
  if (!Number.isFinite(x) || !Number.isFinite(y)) return valtozatlan;
  const run = lepcso.runMm > 0 ? lepcso.runMm : 1;
  const hossz = lepcso.runMm * lepcso.stepCount;
  const hl = hossz / 2;
  const fixed = vilag(lepcso, 0, veg === "veg" ? -hl : hl);
  const irany = helyiY(lepcso.rotationDeg);
  const along = (x - fixed.x) * irany.x + (y - fixed.y) * irany.y;
  const celHossz = veg === "veg" ? along : -along;
  const nyers = Math.round(celHossz / run);
  if (!Number.isFinite(nyers)) return valtozatlan;
  const next = createLepcso({ ...lepcso, stepCount: nyers });
  if (!next) return valtozatlan;
  const ujHl = (next.runMm * next.stepCount) / 2;
  const center = veg === "veg"
    ? { x: fixed.x + irany.x * ujHl, y: fixed.y + irany.y * ujHl }
    : { x: fixed.x - irany.x * ujHl, y: fixed.y - irany.y * ujHl };
  const status = nyers < LEPCSO_STEP_MIN || nyers > LEPCSO_STEP_MAX ? LEPCSO_MEGALL : null;
  return { lepcso: { ...next, x: center.x, y: center.y }, status };
}

/** A téglalap szemközti sarka marad. Az oldal 100..1500 mm, a magasság a panelen marad. */
export function huzPillerSarok(piller: Piller, sarok: Sarok, x: number, y: number): { piller: Piller; status: string | null } {
  const valtozatlan = { piller, status: null as string | null };
  if (piller.kind !== "TEGLALAP" || !Number.isFinite(x) || !Number.isFinite(y)) return valtozatlan;
  const jel = SAROK_JEL[sarok];
  if (!jel) return valtozatlan;
  const meret = meretSaroktol(piller.x, piller.y, piller.widthMm, piller.depthMm, piller.rotationDeg, jel, x, y);
  if (!meret) return valtozatlan;
  const width = korlat(meret.szeles, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM);
  const depth = korlat(meret.mely, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM);
  const center = kozepASzemkoztitol(meret.horgony, piller.rotationDeg, jel, width, depth);
  const next = createPiller({
    id: piller.id,
    x: center.x,
    y: center.y,
    widthMm: width,
    depthMm: depth,
    heightMm: piller.heightMm,
    rotationDeg: piller.rotationDeg,
    kind: "TEGLALAP",
  });
  if (!next) return valtozatlan;
  const status = savonKivul(meret.szeles, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM)
    || savonKivul(meret.mely, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM)
    ? PILLER_MEGALL
    : null;
  return { piller: next, status };
}

/** A kör sugárpontja. A középpont marad, az átmérő 100..1500 mm. */
export function huzPillerSugar(piller: Piller, x: number, y: number): { piller: Piller; status: string | null } {
  const valtozatlan = { piller, status: null as string | null };
  if (piller.kind !== "KOR" || !Number.isFinite(x) || !Number.isFinite(y)) return valtozatlan;
  const nyers = Math.hypot(x - piller.x, y - piller.y) * 2;
  if (!Number.isFinite(nyers)) return valtozatlan;
  const atmero = korlat(nyers, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM);
  const next = createPiller({
    id: piller.id,
    x: piller.x,
    y: piller.y,
    widthMm: atmero,
    depthMm: atmero,
    heightMm: piller.heightMm,
    rotationDeg: piller.rotationDeg,
    kind: "KOR",
  });
  if (!next) return valtozatlan;
  const status = savonKivul(nyers, PILLER_OLDAL_MIN_MM, PILLER_OLDAL_MAX_MM) ? PILLER_MEGALL : null;
  return { piller: next, status };
}

function falFogok(model: BuildingModel, wall: Wall): Fogopont[] {
  if (wall.nodeIds.length < 2) return [];
  const ids = [wall.nodeIds[0], wall.nodeIds[wall.nodeIds.length - 1]];
  const pontok: Fogopont[] = [];
  const latott = new Set<string>();
  for (const nodeId of ids) {
    if (latott.has(nodeId)) continue;
    latott.add(nodeId);
    const node = model.nodes.find((item) => item.id === nodeId);
    if (!node) continue;
    pontok.push({ elem: "fal", id: wall.id, nodeId, x: node.x, y: node.y });
  }
  return pontok;
}

function pontAFalon(model: BuildingModel, wall: Wall, offsetMm: number): Point | null {
  const segments = wallSegments(model, wall);
  if (segments.length === 0 || !Number.isFinite(offsetMm)) return null;
  const last = segments[segments.length - 1];
  const total = last.startMm + last.lengthMm;
  const at = Math.min(total, Math.max(0, offsetMm));
  for (let index = 0; index < segments.length; index += 1) {
    const segment = segments[index];
    const end = segment.startMm + segment.lengthMm;
    if (index < segments.length - 1 && at > end + 1e-6) continue;
    const t = segment.lengthMm > 0 ? (at - segment.startMm) / segment.lengthMm : 0;
    const clamped = Math.min(1, Math.max(0, t));
    return {
      x: segment.ax + (segment.bx - segment.ax) * clamped,
      y: segment.ay + (segment.by - segment.ay) * clamped,
    };
  }
  return null;
}

function sarkok(cx: number, cy: number, width: number, depth: number, rotationDeg: number): Point[] {
  const hw = width / 2;
  const hd = depth / 2;
  return [
    vilag({ x: cx, y: cy, rotationDeg }, -hw, -hd),
    vilag({ x: cx, y: cy, rotationDeg }, hw, -hd),
    vilag({ x: cx, y: cy, rotationDeg }, hw, hd),
    vilag({ x: cx, y: cy, rotationDeg }, -hw, hd),
  ];
}

function meretSaroktol(
  cx: number,
  cy: number,
  width: number,
  depth: number,
  rotationDeg: number,
  jel: readonly [number, number],
  x: number,
  y: number,
): { szeles: number; mely: number; horgony: Point } | null {
  const [sx, sy] = jel;
  const { cos, sin } = tengely(rotationDeg);
  const horgony = vilagba(cx, cy, cos, sin, -sx * width / 2, -sy * depth / 2);
  const helyi = helyiPont(cos, sin, horgony.x, horgony.y, x, y);
  if (!Number.isFinite(helyi.x) || !Number.isFinite(helyi.y)) return null;
  return { szeles: sx * helyi.x, mely: sy * helyi.y, horgony };
}

function kozepASzemkoztitol(
  horgony: Point,
  rotationDeg: number,
  jel: readonly [number, number],
  width: number,
  depth: number,
): Point {
  const [sx, sy] = jel;
  const { cos, sin } = tengely(rotationDeg);
  const lx = -sx * width / 2;
  const ly = -sy * depth / 2;
  return {
    x: horgony.x - (lx * cos - ly * sin),
    y: horgony.y - (lx * sin + ly * cos),
  };
}

function vilag(kozep: { x: number; y: number; rotationDeg: number }, lx: number, ly: number): Point {
  const { cos, sin } = tengely(kozep.rotationDeg);
  return vilagba(kozep.x, kozep.y, cos, sin, lx, ly);
}

function vilagba(cx: number, cy: number, cos: number, sin: number, lx: number, ly: number): Point {
  return {
    x: cx + lx * cos - ly * sin,
    y: cy + lx * sin + ly * cos,
  };
}

function helyiPont(cos: number, sin: number, cx: number, cy: number, x: number, y: number): Point {
  const dx = x - cx;
  const dy = y - cy;
  return { x: dx * cos + dy * sin, y: -dx * sin + dy * cos };
}

function helyiY(rotationDeg: number): Point {
  const { sin, cos } = tengely(rotationDeg);
  return { x: -sin, y: cos };
}

function tengely(rotationDeg: number): { cos: number; sin: number } {
  const rad = (rotationDeg * Math.PI) / 180;
  return { cos: Math.cos(rad), sin: Math.sin(rad) };
}

function korlat(ertek: number, min: number, max: number): number {
  if (ertek < min) return min;
  if (ertek > max) return max;
  return ertek;
}

function savonKivul(ertek: number, min: number, max: number): boolean {
  return ertek < min - 1e-6 || ertek > max + 1e-6;
}

function csereButor(model: BuildingModel, butor: Butor): BuildingModel {
  const list = model.butorok;
  if (!list) return model;
  const index = list.findIndex((item) => item.id === butor.id);
  if (index < 0 || list[index] === butor) return model;
  const butorok = list.slice();
  butorok[index] = butor;
  return { ...model, butorok };
}

function csereLepcso(model: BuildingModel, lepcso: Lepcso): BuildingModel {
  const list = model.lepcok;
  if (!list) return model;
  const index = list.findIndex((item) => item.id === lepcso.id);
  if (index < 0 || list[index] === lepcso) return model;
  const lepcok = list.slice();
  lepcok[index] = lepcso;
  return { ...model, lepcok };
}

function cserePiller(model: BuildingModel, piller: Piller): BuildingModel {
  const list = model.pillerek;
  if (!list) return model;
  const index = list.findIndex((item) => item.id === piller.id);
  if (index < 0 || list[index] === piller) return model;
  const pillerek = list.slice();
  pillerek[index] = piller;
  return { ...model, pillerek };
}
