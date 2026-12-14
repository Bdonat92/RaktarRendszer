/**
 * Nyomtatható alaprajzlap. Tiszta függvény: a modell milliméteréből SVG szöveg,
 * a háttér rasztere és a mennyiség nélkül.
 */
import { planSymbol } from "../bim/butor/jel";
import { sugo } from "../bim/sugo";
import { segmentFootprint, wallFootprints, wallSegments } from "../model/geometry";
import { detectRooms } from "../model/rooms";
import type { BuildingModel, Opening, Point, Wall } from "../model/types";
import { kotaRajzok } from "./lapNezet";
import { lepcsoRajz, pillerRajz } from "./szerkezet";

const LAP_SZELES = 297;
const LAP_MAGAS = 210;
const KERET = 6;
const RAJZ_X = 12;
const RAJZ_Y = 18;
const RAJZ_W = LAP_SZELES - 24;
const RAJZ_H = LAP_MAGAS - 30;

const VONAL = "#2a2a2a";
const FAL = "#3a3a3a";
const KOTA = "#4d5c6a";
const KERET_SZIN = "#b0b0b0";

export interface LapBemenet {
  szintNev: string;
  model: BuildingModel;
  /** Nézet → Kóták. Kikapcsolva a kótafeliratok nem kerülnek a lapra. */
  kotak: boolean;
  /** Háttérkalibráció. A kép maga nem kerül a lapra. */
  mmPerPixel?: number | null;
  roomNames?: Readonly<Record<string, string>>;
}

interface Transzform {
  s: number;
  ox: number;
  oy: number;
}

interface Keret {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

type Elem =
  | { tipus: "polygon"; pontok: Point[]; fill: string; stroke: string | null; vastagsag: number; attrs: string }
  | { tipus: "vonal"; a: Point; b: Point; stroke: string; vastagsag: number; attrs: string }
  | { tipus: "iv"; sarka: Point; zart: Point; nyitott: Point; borites: Point[]; attrs: string }
  | { tipus: "kor"; c: Point; r: number; attrs: string }
  | { tipus: "jel"; c: Point; orientation: "H" | "V" }
  | { tipus: "szoveg"; c: Point; text: string; meret: number; horgony: "middle" | "start"; forgatas: number; attrs: string; halo: boolean };

/** A szint nevéből fájlnév, például Földszint → foldszint-lap.svg. */
export function lapFajlnev(szintNev: string): string {
  const slug = szintNev
    .toLowerCase()
    .replace(/á/g, "a")
    .replace(/é/g, "e")
    .replace(/í/g, "i")
    .replace(/ó|ö|ő/g, "o")
    .replace(/ú|ü|ű/g, "u")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  return `${slug || "szint"}-lap.svg`;
}

/** Fehér lap, keret, felirat és a modell vonalrajza. A raszter kimarad. */
export function lapSvg(input: LapBemenet): string {
  const elemek = gyujt(input);
  const keret = hatar(elemek);
  const tr = keret ? illeszt(keret) : null;
  const cim = `${szintCim(input.szintNev)} · ${meretarany(input.mmPerPixel)}`;
  const sorok = [
    `<svg xmlns="http://www.w3.org/2000/svg" width="${LAP_SZELES}mm" height="${LAP_MAGAS}mm" viewBox="0 0 ${LAP_SZELES} ${LAP_MAGAS}" font-family="sans-serif">`,
    `<rect width="${LAP_SZELES}" height="${LAP_MAGAS}" fill="#ffffff"/>`,
    `<rect x="${KERET}" y="${KERET}" width="${szam(LAP_SZELES - KERET * 2)}" height="${szam(LAP_MAGAS - KERET * 2)}" fill="none" stroke="${KERET_SZIN}" stroke-width="0.35"/>`,
    `<text x="12" y="12" font-size="3.4" fill="#24303a">${xml(cim)}</text>`,
  ];
  if (tr) sorok.push(...elemek.map((elem) => rajzol(elem, tr)));
  if (tervUres(input.model)) {
    sorok.push(
      `<text x="${LAP_SZELES / 2}" y="${LAP_MAGAS / 2}" text-anchor="middle" font-size="4.2" fill="#5c656e" data-szerep="ures">${xml(sugo.uresTerv)}</text>`,
    );
  }
  sorok.push("</svg>");
  return sorok.join("");
}

function tervUres(model: BuildingModel): boolean {
  return model.walls.length === 0
    && model.openings.length === 0
    && (model.butorok?.length ?? 0) === 0
    && (model.lepcok?.length ?? 0) === 0
    && (model.pillerek?.length ?? 0) === 0;
}

function szintCim(nev: string): string {
  const cim = nev.trim();
  return cim || "Szint";
}

function meretarany(mmPerPixel: number | null | undefined): string {
  if (typeof mmPerPixel !== "number" || !Number.isFinite(mmPerPixel) || !(mmPerPixel > 0)) {
    return "Méretarány a terv millimétere.";
  }
  return `Méretarány: ${szam(mmPerPixel)} mm/képpont`;
}

function gyujt(input: LapBemenet): Elem[] {
  const { model } = input;
  const elemek: Elem[] = [];
  for (const footprint of wallFootprints(model)) {
    if (footprint.polygon.length < 3) continue;
    elemek.push({
      tipus: "polygon",
      pontok: footprint.polygon,
      fill: FAL,
      stroke: null,
      vastagsag: 0,
      attrs: `data-szerep="fal" data-fal="${xml(footprint.wallId)}"`,
    });
  }
  for (const wall of model.walls) {
    for (const opening of model.openings) {
      if (opening.wallId !== wall.id) continue;
      nyilas(elemek, model, wall, opening);
    }
  }
  for (const lepcso of model.lepcok ?? []) {
    if (!Number.isFinite(lepcso.x) || !Number.isFinite(lepcso.y) || !(lepcso.stepCount > 0)) continue;
    const rajz = lepcsoRajz(lepcso);
    if (rajz.outline.length >= 3) {
      elemek.push({
        tipus: "polygon",
        pontok: rajz.outline,
        fill: "none",
        stroke: VONAL,
        vastagsag: 0.35,
        attrs: `data-szerep="lepcso" data-lepcso="${xml(lepcso.id)}"`,
      });
    }
    for (const lepes of rajz.lepesek) {
      elemek.push({
        tipus: "vonal",
        a: { x: lepes.x1, y: lepes.y1 },
        b: { x: lepes.x2, y: lepes.y2 },
        stroke: VONAL,
        vastagsag: 0.3,
        attrs: `data-szerep="lepcso-fok" data-lepcso="${xml(lepcso.id)}"`,
      });
    }
  }
  for (const piller of model.pillerek ?? []) {
    if (!Number.isFinite(piller.x) || !Number.isFinite(piller.y)) continue;
    const rajz = pillerRajz(piller);
    if (rajz.kind === "KOR") {
      if (!(rajz.sugarMm > 0)) continue;
      elemek.push({
        tipus: "kor",
        c: { x: rajz.x, y: rajz.y },
        r: rajz.sugarMm,
        attrs: `data-szerep="piller" data-piller="${xml(piller.id)}" data-fajta="kor"`,
      });
      continue;
    }
    if (rajz.outline.length < 3) continue;
    elemek.push({
      tipus: "polygon",
      pontok: rajz.outline,
      fill: "none",
      stroke: VONAL,
      vastagsag: 0.4,
      attrs: `data-szerep="piller" data-piller="${xml(piller.id)}" data-fajta="teglalap"`,
    });
  }
  for (const butor of model.butorok ?? []) {
    const jel = planSymbol(butor);
    const azonosito = xml(butor.id);
    if (butor.kind === "LAMPATEST" && jel.segments.length > 0) {
      const elso = jel.segments[0];
      const sugar = Math.hypot(elso.x1 - jel.label.x, elso.y1 - jel.label.y);
      if (sugar > 0) {
        elemek.push({
          tipus: "kor",
          c: { x: jel.label.x, y: jel.label.y },
          r: sugar,
          attrs: `data-szerep="butor" data-butor="${azonosito}" data-fajta="kor"`,
        });
      }
    } else {
      for (const szakasz of jel.segments) {
        elemek.push({
          tipus: "vonal",
          a: { x: szakasz.x1, y: szakasz.y1 },
          b: { x: szakasz.x2, y: szakasz.y2 },
          stroke: VONAL,
          vastagsag: 0.3,
          attrs: `data-szerep="butor" data-butor="${azonosito}"`,
        });
      }
    }
    if (jel.label.text) {
      elemek.push({
        tipus: "szoveg",
        c: { x: jel.label.x, y: jel.label.y },
        text: jel.label.text,
        meret: 2.6,
        horgony: "middle",
        forgatas: jel.label.rotationDeg,
        attrs: `data-szerep="butor-felirat" data-butor="${azonosito}"`,
        halo: false,
      });
    }
  }
  const szobak = detectRooms(model);
  for (const szoba of szobak) {
    if (szoba.polygon.length < 3 || !Number.isFinite(szoba.areaM2)) continue;
    const nev = input.roomNames?.[szoba.id]?.trim() || szoba.name;
    const kozep = sulypont(szoba.polygon);
    elemek.push({
      tipus: "szoveg",
      c: kozep,
      text: `${nev} ${szoba.areaM2.toFixed(2)} m²`,
      meret: 3.2,
      horgony: "middle",
      forgatas: 0,
      attrs: `data-szerep="helyiseg" data-helyiseg="${xml(szoba.id)}"`,
      halo: false,
    });
  }
  if (input.kotak) {
    for (const rajz of kotaRajzok(model)) {
      elemek.push({
        tipus: "vonal",
        a: { x: rajz.line.x1, y: rajz.line.y1 },
        b: { x: rajz.line.x2, y: rajz.line.y2 },
        stroke: KOTA,
        vastagsag: 0.25,
        attrs: `data-szerep="kota"`,
      });
      for (const tick of rajz.ticks) {
        elemek.push({ tipus: "jel", c: { x: tick.x, y: tick.y }, orientation: rajz.orientation });
      }
      for (const label of rajz.labels) {
        elemek.push({
          tipus: "szoveg",
          c: { x: label.x, y: label.y },
          text: label.text,
          meret: 2.8,
          horgony: "middle",
          forgatas: rajz.orientation === "V" ? -90 : 0,
          attrs: `data-szerep="kota"`,
          halo: true,
        });
      }
    }
  }
  return elemek;
}

function nyilas(elemek: Elem[], model: BuildingModel, wall: Wall, opening: Opening): void {
  const fajta = opening.kind === "AJTO" ? "ajto" : "ablak";
  for (const segment of wallSegments(model, wall)) {
    const localStart = Math.max(opening.offsetMm, segment.startMm) - segment.startMm;
    const localEnd = Math.min(opening.offsetMm + opening.widthMm, segment.startMm + segment.lengthMm) - segment.startMm;
    if (localEnd - localStart <= 0.5) continue;
    const t0 = localStart / segment.lengthMm;
    const t1 = localEnd / segment.lengthMm;
    const x0 = lerp(segment.ax, segment.bx, t0);
    const y0 = lerp(segment.ay, segment.by, t0);
    const x1 = lerp(segment.ax, segment.bx, t1);
    const y1 = lerp(segment.ay, segment.by, t1);
    const hossz = Math.hypot(x1 - x0, y1 - y0);
    if (hossz <= 0.5) continue;
    const res = segmentFootprint(x0, y0, x1, y1, wall.thicknessMm + 2);
    if (res.length >= 3) {
      elemek.push({
        tipus: "polygon",
        pontok: res,
        fill: "#ffffff",
        stroke: null,
        vastagsag: 0,
        attrs: `data-szerep="nyilas" data-fal="${xml(wall.id)}" data-nyilas="${xml(opening.id)}" data-fajta="${fajta}"`,
      });
    }
    const ux = (x1 - x0) / hossz;
    const uy = (y1 - y0) / hossz;
    const nx = -uy;
    const ny = ux;
    if (opening.kind === "AJTO") {
      const zart = { x: x1, y: y1 };
      const nyitott = { x: x0 + nx * hossz, y: y0 + ny * hossz };
      elemek.push({
        tipus: "iv",
        sarka: { x: x0, y: y0 },
        zart,
        nyitott,
        borites: ivBorites({ x: x0, y: y0 }, ux, uy, nx, ny, hossz),
        attrs: `data-szerep="ajto-iv" data-fal="${xml(wall.id)}" data-nyilas="${xml(opening.id)}" data-fajta="ajto"`,
      });
      continue;
    }
    const el = Math.min(Math.max(wall.thicknessMm * 0.22, 1), Math.max(wall.thicknessMm / 2 - 1, 1));
    elemek.push(parhuzamos(x0, y0, x1, y1, nx * el, ny * el, wall.id, opening.id));
    elemek.push(parhuzamos(x0, y0, x1, y1, -nx * el, -ny * el, wall.id, opening.id));
  }
}

function parhuzamos(
  x0: number,
  y0: number,
  x1: number,
  y1: number,
  dx: number,
  dy: number,
  wallId: string,
  openingId: string,
): Elem {
  return {
    tipus: "vonal",
    a: { x: x0 + dx, y: y0 + dy },
    b: { x: x1 + dx, y: y1 + dy },
    stroke: VONAL,
    vastagsag: 0.3,
    attrs: `data-szerep="ablak" data-fal="${xml(wallId)}" data-nyilas="${xml(openingId)}" data-fajta="ablak"`,
  };
}

function ivBorites(sarka: Point, ux: number, uy: number, nx: number, ny: number, sugar: number): Point[] {
  const pontok: Point[] = [];
  for (let i = 0; i <= 8; i++) {
    const t = i / 8;
    const c = Math.cos((t * Math.PI) / 2);
    const s = Math.sin((t * Math.PI) / 2);
    pontok.push({
      x: sarka.x + (c * ux + s * nx) * sugar,
      y: sarka.y + (c * uy + s * ny) * sugar,
    });
  }
  pontok.push(sarka);
  return pontok;
}

function hatar(elemek: Elem[]): Keret | null {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  const hozza = (p: Point) => {
    if (!Number.isFinite(p.x) || !Number.isFinite(p.y)) return;
    minX = Math.min(minX, p.x);
    minY = Math.min(minY, p.y);
    maxX = Math.max(maxX, p.x);
    maxY = Math.max(maxY, p.y);
  };
  for (const elem of elemek) {
    if (elem.tipus === "polygon") elem.pontok.forEach(hozza);
    else if (elem.tipus === "vonal") {
      hozza(elem.a);
      hozza(elem.b);
    } else if (elem.tipus === "iv") elem.borites.forEach(hozza);
    else if (elem.tipus === "kor") {
      hozza({ x: elem.c.x - elem.r, y: elem.c.y - elem.r });
      hozza({ x: elem.c.x + elem.r, y: elem.c.y + elem.r });
    } else hozza(elem.c);
  }
  if (!Number.isFinite(minX) || !Number.isFinite(minY)) return null;
  const span = Math.max(maxX - minX, maxY - minY, 1);
  const pad = span * 0.08;
  return { minX: minX - pad, minY: minY - pad, maxX: maxX + pad, maxY: maxY + pad };
}

function illeszt(keret: Keret): Transzform {
  const szeles = Math.max(keret.maxX - keret.minX, 1);
  const magas = Math.max(keret.maxY - keret.minY, 1);
  const s = Math.min(RAJZ_W / szeles, RAJZ_H / magas);
  return {
    s,
    ox: RAJZ_X + (RAJZ_W - szeles * s) / 2 - keret.minX * s,
    oy: RAJZ_Y + (RAJZ_H - magas * s) / 2 - keret.minY * s,
  };
}

function rajzol(elem: Elem, tr: Transzform): string {
  if (elem.tipus === "polygon") {
    const points = elem.pontok.map((p) => koordinata(tr, p)).join(" ");
    const stroke = elem.stroke
      ? ` fill="${elem.fill}" stroke="${elem.stroke}" stroke-width="${szam(elem.vastagsag)}"`
      : ` fill="${elem.fill}"`;
    return `<polygon ${elem.attrs} points="${points}"${stroke}/>`;
  }
  if (elem.tipus === "vonal") {
    const a = hely(tr, elem.a);
    const b = hely(tr, elem.b);
    return `<line ${elem.attrs} x1="${szam(a.x)}" y1="${szam(a.y)}" x2="${szam(b.x)}" y2="${szam(b.y)}" stroke="${elem.stroke}" stroke-width="${szam(elem.vastagsag)}"/>`;
  }
  if (elem.tipus === "iv") {
    const zart = hely(tr, elem.zart);
    const nyitott = hely(tr, elem.nyitott);
    const sarka = hely(tr, elem.sarka);
    const sugar = Math.hypot(zart.x - sarka.x, zart.y - sarka.y);
    const r = szam(sugar);
    return `<path ${elem.attrs} d="M ${szam(zart.x)} ${szam(zart.y)} A ${r} ${r} 0 0 1 ${szam(nyitott.x)} ${szam(nyitott.y)} M ${szam(sarka.x)} ${szam(sarka.y)} L ${szam(nyitott.x)} ${szam(nyitott.y)}" fill="none" stroke="${VONAL}" stroke-width="0.35"/>`;
  }
  if (elem.tipus === "kor") {
    const c = hely(tr, elem.c);
    return `<circle ${elem.attrs} cx="${szam(c.x)}" cy="${szam(c.y)}" r="${szam(elem.r * tr.s)}" fill="none" stroke="${VONAL}" stroke-width="0.35"/>`;
  }
  if (elem.tipus === "jel") {
    const c = hely(tr, elem.c);
    const fel = 1.3;
    const x1 = elem.orientation === "H" ? c.x : c.x - fel;
    const x2 = elem.orientation === "H" ? c.x : c.x + fel;
    const y1 = elem.orientation === "H" ? c.y - fel : c.y;
    const y2 = elem.orientation === "H" ? c.y + fel : c.y;
    return `<line data-szerep="kota-jel" x1="${szam(x1)}" y1="${szam(y1)}" x2="${szam(x2)}" y2="${szam(y2)}" stroke="${KOTA}" stroke-width="0.25"/>`;
  }
  const c = hely(tr, elem.c);
  const forgat = elem.forgatas
    ? ` transform="rotate(${szam(elem.forgatas)} ${szam(c.x)} ${szam(c.y)})"`
    : "";
  const halo = elem.halo ? ` stroke="#ffffff" stroke-width="0.5" paint-order="stroke"` : "";
  return `<text ${elem.attrs} x="${szam(c.x)}" y="${szam(c.y)}" text-anchor="${elem.horgony}" font-size="${szam(elem.meret)}" fill="#24303a"${halo}${forgat}>${xml(elem.text)}</text>`;
}

function koordinata(tr: Transzform, p: Point): string {
  const q = hely(tr, p);
  return `${szam(q.x)},${szam(q.y)}`;
}

function hely(tr: Transzform, p: Point): Point {
  return { x: tr.ox + p.x * tr.s, y: tr.oy + p.y * tr.s };
}

function sulypont(polygon: readonly Point[]): Point {
  let x = 0;
  let y = 0;
  for (const pont of polygon) {
    x += pont.x;
    y += pont.y;
  }
  const n = polygon.length || 1;
  return { x: x / n, y: y / n };
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t;
}

function szam(value: number): string {
  if (!Number.isFinite(value)) return "0";
  const rounded = Math.round(value * 100) / 100;
  if (rounded === 0) return "0";
  return rounded.toFixed(2).replace(/\.?0+$/, "");
}

function xml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}
