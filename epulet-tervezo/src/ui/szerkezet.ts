/**
 * Lépcső, pillér és falállapot a terven.
 * A méret a bim/lepcso, bim/piller és bim/bontas könyvtárból jön.
 * A fal mozgatása ezeket a listákat nem viszi magával.
 */
import { falAllapotSorok, type FalAllapot, type FalAllapotSor } from "../bim/bontas";
import { createLepcso, lepcsoMennyiseg, type Lepcso } from "../bim/lepcso";
import { createPiller, pillerOsszes, type Piller, type PillerKind, type PillerOsszeg } from "../bim/piller";
import { retegradEllenorzes, retegradMennyiseg, type Reteg, type RetegMennyisegSor } from "../bim/retegrad";
import { netWallAreaM2, round2 } from "../model/geometry";
import type { BuildingModel, Point, Wall } from "../model/types";

export type { Lepcso, Piller, PillerKind };

export interface LepcsoSor {
  id: string;
  label: string;
  areaM2: number;
  warning: string | null;
}

export interface PdfVonal {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

/** A helyi `/api/pdf-vonalak` válasz. A vonal PDF user space, +Y felfelé. */
export interface PdfVonalValasz {
  ok?: boolean;
  /** A lap tetejének Y-ja user space-ben. A képernyő y = ez mínusz a vonal y-ja. */
  lapMagassag?: number;
  /** Raszter képpont / PDF pont. A 110 DPI-s PNG ezzel illeszkedik. */
  pxPerPont?: number;
  vonalak?: readonly PdfVonal[];
}

/** A kattintás a lépcső közepe. A méret a könyvtár alapja, a sávon belül. */
export function ujLepcso(id: string, x: number, y: number): Lepcso | null {
  return createLepcso({ id, x, y });
}

/** A kattintás a pillér közepe. Alapból 300×300×2700 téglalap. */
export function ujPiller(id: string, x: number, y: number): Piller | null {
  return createPiller({ id, x, y });
}

export function lepcokAModellen(model: BuildingModel, lepcok: readonly Lepcso[]): BuildingModel {
  return { ...model, lepcok: lepcok.map((item) => ({ ...item })) };
}

export function pillerekAModellen(model: BuildingModel, pillerek: readonly Piller[]): BuildingModel {
  return { ...model, pillerek: pillerek.map((item) => ({ ...item })) };
}

export function mozgatLepcsok(list: readonly Lepcso[], ids: readonly string[], dx: number, dy: number): Lepcso[] {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return list.slice();
  const chosen = new Set(ids);
  return list.map((item) => (chosen.has(item.id) ? { ...item, x: item.x + dx, y: item.y + dy } : item));
}

export function mozgatPillerek(list: readonly Piller[], ids: readonly string[], dx: number, dy: number): Piller[] {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return list.slice();
  const chosen = new Set(ids);
  return list.map((item) => (chosen.has(item.id) ? { ...item, x: item.x + dx, y: item.y + dy } : item));
}

/** Felülről a legutóbb lerakott lépcső fogja a kattintást. */
export function lepcsoTalalat(list: readonly Lepcso[], x: number, y: number): Lepcso | null {
  for (let i = list.length - 1; i >= 0; i--) {
    const lepcso = list[i];
    if (talalatTeglalap(lepcso.x, lepcso.y, lepcso.widthMm, lepcsoHossz(lepcso), lepcso.rotationDeg, x, y)) {
      return lepcso;
    }
  }
  return null;
}

function lepcsoHossz(lepcso: Lepcso): number {
  return lepcso.runMm * lepcso.stepCount;
}

/** Felülről a legutóbb lerakott pillér fogja a kattintást. Körnél a widthMm az átmérő. */
export function pillerTalalat(list: readonly Piller[], x: number, y: number): Piller | null {
  for (let i = list.length - 1; i >= 0; i--) {
    const piller = list[i];
    if (piller.kind === "KOR") {
      if (Math.hypot(x - piller.x, y - piller.y) <= piller.widthMm / 2) return piller;
      continue;
    }
    if (talalatTeglalap(piller.x, piller.y, piller.widthMm, piller.depthMm, piller.rotationDeg, x, y)) return piller;
  }
  return null;
}

export interface LepcsoRajz {
  outline: Point[];
  lepesek: { x1: number; y1: number; x2: number; y2: number }[];
}

export function lepcsoRajz(lepcso: Lepcso): LepcsoRajz {
  const hossz = lepcsoHossz(lepcso);
  const hw = lepcso.widthMm / 2;
  const hl = hossz / 2;
  const outline = [
    forgat(lepcso, -hw, -hl),
    forgat(lepcso, hw, -hl),
    forgat(lepcso, hw, hl),
    forgat(lepcso, -hw, hl),
  ];
  const lepesek: LepcsoRajz["lepesek"] = [];
  for (let i = 1; i < lepcso.stepCount; i++) {
    const y = -hl + i * lepcso.runMm;
    const a = forgat(lepcso, -hw, y);
    const b = forgat(lepcso, hw, y);
    lepesek.push({ x1: a.x, y1: a.y, x2: b.x, y2: b.y });
  }
  return { outline, lepesek };
}

export type PillerRajz =
  | { kind: "TEGLALAP"; outline: Point[] }
  | { kind: "KOR"; x: number; y: number; sugarMm: number };

export function pillerRajz(piller: Piller): PillerRajz {
  if (piller.kind === "KOR") {
    return { kind: "KOR", x: piller.x, y: piller.y, sugarMm: piller.widthMm / 2 };
  }
  const hw = piller.widthMm / 2;
  const hd = piller.depthMm / 2;
  return {
    kind: "TEGLALAP",
    outline: [
      forgat(piller, -hw, -hd),
      forgat(piller, hw, -hd),
      forgat(piller, hw, hd),
      forgat(piller, -hw, hd),
    ],
  };
}

/** A mennyiségpanel Lépcsők blokkja. A fal m²-t nem számolja. */
export function lepcsoSorok(lepcok: readonly Lepcso[]): LepcsoSor[] {
  return lepcok.map((lepcso) => {
    const menny = lepcsoMennyiseg(lepcso);
    return { id: lepcso.id, label: menny.label, areaM2: menny.areaM2, warning: menny.warning };
  });
}

/** A mennyiségpanel Pillérek blokkja: darab és m³. */
export function pillerOsszeg(pillerek: readonly Piller[]): PillerOsszeg {
  return pillerOsszes(pillerek);
}

export interface FalRetegPanelAdat {
  retegek: Reteg[];
  osszegMm: number;
  elteresMm: number;
  rendben: boolean;
}

export interface FalRetegSor extends RetegMennyisegSor {
  id: string;
}

/**
 * A kijelölt fal jobb panelje. Az eltérés a retegradEllenorzes mezője.
 * A rendben hamis sor attól még menthető: ez az adat csak kiírja.
 */
export function falRetegPanel(wall: Pick<Wall, "thicknessMm" | "retegek">): FalRetegPanelAdat {
  const retegek = (wall.retegek ?? []).map((reteg) => ({ ...reteg }));
  const ellenorzes = retegradEllenorzes(retegek, wall.thicknessMm);
  return { retegek, osszegMm: ellenorzes.osszegMm, elteresMm: ellenorzes.elteresMm, rendben: ellenorzes.rendben };
}

/**
 * A kijelölt szint falainak rétegei. A felület a nettó falfelület
 * (a nyílás már le van vonva). A térfogat areaM2 × vastagság.
 * A falazat m² összegét nem számolja újra.
 */
export function falRetegMennyiseg(model: BuildingModel): FalRetegSor[] {
  const rows: FalRetegSor[] = [];
  for (const wall of model.walls) {
    if (!wall.retegek || wall.retegek.length === 0) continue;
    const areaM2 = netWallAreaM2(model, wall);
    for (const reteg of wall.retegek) {
      const sor = retegradMennyiseg([reteg], areaM2)[0];
      if (!sor) continue;
      rows.push({ id: `${wall.id}:${reteg.id}`, ...sor });
    }
  }
  return rows;
}

/**
 * A falak nettó területe állapotonként. A nulla sor kimarad.
 * Hiányzó állapot Új. Az összeg a nettó falterület, nem egy második teljes összeg.
 */
export function falAllapotMennyiseg(model: BuildingModel): FalAllapotSor[] {
  const allapot: Record<string, FalAllapot> = {};
  const falak = model.walls.map((wall) => {
    if (wall.allapot) allapot[wall.id] = wall.allapot;
    return { id: wall.id, areaM2: round2(netWallAreaM2(model, wall)) };
  });
  return falAllapotSorok(falak, allapot).rows;
}

/**
 * PDF user space +Y felfelé. Képernyő y = lapmagasság mínusz y,
 * pontból a raszter képpontjába, aztán a meglévő mmPerPixel.
 * Nincs válasz vagy üres lista: üres, a raszteres út ettől még megmarad.
 */
export function pdfVonalJeloltek(
  valasz: PdfVonalValasz | null | undefined,
  mmPerPixel: number,
): { x1: number; y1: number; x2: number; y2: number; thicknessMm: number; confidence: number }[] {
  if (!valasz || valasz.ok !== true) return [];
  const lapMagassag = valasz.lapMagassag;
  const pxPerPont = valasz.pxPerPont;
  if (
    !(mmPerPixel > 0)
    || typeof lapMagassag !== "number"
    || !Number.isFinite(lapMagassag)
    || typeof pxPerPont !== "number"
    || !(pxPerPont > 0)
  ) {
    return [];
  }
  if (!Array.isArray(valasz.vonalak)) return [];
  const jeloltek: { x1: number; y1: number; x2: number; y2: number; thicknessMm: number; confidence: number }[] = [];
  for (const vonal of valasz.vonalak) {
    if (!vonal) continue;
    const x1 = modellMm(vonal.x1, pxPerPont, mmPerPixel);
    const y1 = modellMm(lapMagassag - vonal.y1, pxPerPont, mmPerPixel);
    const x2 = modellMm(vonal.x2, pxPerPont, mmPerPixel);
    const y2 = modellMm(lapMagassag - vonal.y2, pxPerPont, mmPerPixel);
    if (x1 === null || y1 === null || x2 === null || y2 === null) continue;
    if (Math.hypot(x2 - x1, y2 - y1) < 1) continue;
    jeloltek.push({ x1, y1, x2, y2, thicknessMm: 0, confidence: 1 });
  }
  return jeloltek;
}

function modellMm(pont: number, pxPerPont: number, mmPerPixel: number): number | null {
  if (!Number.isFinite(pont)) return null;
  const mm = pont * pxPerPont * mmPerPixel;
  return Number.isFinite(mm) ? mm : null;
}

function talalatTeglalap(
  cx: number,
  cy: number,
  widthMm: number,
  depthMm: number,
  rotationDeg: number,
  x: number,
  y: number,
): boolean {
  const helyi = vissza(cx, cy, rotationDeg, x, y);
  return Math.abs(helyi.x) <= widthMm / 2 && Math.abs(helyi.y) <= depthMm / 2;
}

function forgat(kozep: { x: number; y: number; rotationDeg: number }, lx: number, ly: number): Point {
  const rad = (kozep.rotationDeg * Math.PI) / 180;
  const cos = Math.cos(rad);
  const sin = Math.sin(rad);
  return {
    x: kozep.x + lx * cos - ly * sin,
    y: kozep.y + lx * sin + ly * cos,
  };
}

function vissza(cx: number, cy: number, rotationDeg: number, x: number, y: number): Point {
  const rad = (rotationDeg * Math.PI) / 180;
  const cos = Math.cos(rad);
  const sin = Math.sin(rad);
  const dx = x - cx;
  const dy = y - cy;
  return { x: dx * cos + dy * sin, y: -dx * sin + dy * cos };
}
