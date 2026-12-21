import { isButorKind, type Butor, type ButorKind } from "../butor/model/butor";
import { segmentFootprint, wallLengthMm, wallSegments } from "../../model/geometry";
import type { BuildingModel, Opening, Point } from "../../model/types";

/**
 * Ütközéslista a mennyiség paletta aljára.
 * Számított lista: a modellt nem írja, nincs mentett mező, a schemaVersion 1 marad.
 * A sor nem mennyiség, nem árazás.
 * Bútor akkor ütközik, ha a befoglalója a fal vastagságába metsz.
 * A belső síkra simuló hátél (a 300 mm-es illesztés) nem ütközés.
 * Nyílás akkor ütközik, ha a fal két végén túlér, vagy a parapet és a magasság
 * nagyobb a fal magasságánál. A fal végéig érő, de túl nem nyúló nyílás nem ütközés.
 */

/** Érintés még nem metszés. Ugyanaz a tűrés, mint a nyílás falra illesztésénél. */
const ERINTES_MM = 1e-3;

const MAGANHANGZO = "aáeéiíoóöőuúüű";

const BUTOR_NEV: Record<ButorKind, string> = {
  AGY: "ágy",
  KANAPE: "kanapé",
  SZEKRENY: "szekrény",
  LAMPATEST: "lámpa",
  ASZTAL: "asztal",
  SZEK: "szék",
  KAD: "kád",
  SAROKKAD: "sarokkád",
  FALIWC: "fali WC",
  ALLOWC: "álló WC",
  ZUHANYZO: "zuhanyzó",
  FURDOBUTOR: "fürdőszoba tároló",
  KEZMOSO: "kézmosó",
  DUPLAKEZMOSO: "dupla kézmosó",
  CSAP: "csap",
  ALSOSZEKRENY: "alsó szekrény",
  FELSOSZEKRENY: "felső szekrény",
  KAMRASZEKRENY: "álló kamraszekrény",
  MUNKALAP: "konyhapult",
  MOSOGATO: "mosogató",
  TUZHELY: "tűzhely",
  SUTO: "sütő",
  HUTO: "hűtő",
  MOSOGATOGEP: "mosogatógép",
  PARAELSZIVO: "páraelszívó",
};

export interface UtkozesSor {
  id: string;
  szoveg: string;
}

/** A tervet nem módosítja. Üres modell üres lista. */
export function utkozesLista(model: BuildingModel): UtkozesSor[] {
  const sorok: UtkozesSor[] = [];
  for (const butor of model.butorok ?? []) {
    if (!butorAFalban(model, butor)) continue;
    sorok.push({
      id: `butor:${butor.id}`,
      szoveg: sorSzoveg(BUTOR_NEV[butor.kind], "falban"),
    });
  }
  for (const opening of model.openings) {
    if (!nyilasTulnyulik(model, opening)) continue;
    sorok.push({
      id: `nyilas:${opening.id}`,
      szoveg: sorSzoveg(nyilasNeve(opening), "tul"),
    });
  }
  return sorok;
}

function butorAFalban(model: BuildingModel, butor: Butor): boolean {
  if (!isButorKind(butor.kind)) return false;
  const befoglalo = butorBefoglalo(butor);
  if (!befoglalo) return false;
  for (const wall of model.walls) {
    if (!Number.isFinite(wall.thicknessMm) || !(wall.thicknessMm > 0)) continue;
    for (const segment of wallSegments(model, wall)) {
      const fal = segmentFootprint(segment.ax, segment.ay, segment.bx, segment.by, wall.thicknessMm);
      if (metszVastagsag(befoglalo, fal)) return true;
    }
  }
  return false;
}

/**
 * A nyílás a fal eleje elé vagy a vége mögé esik, illetve a parapet + magasság
 * a fal teteje fölé ér. A végpont érintése még belefér.
 */
function nyilasTulnyulik(model: BuildingModel, opening: Opening): boolean {
  if (opening.kind !== "AJTO" && opening.kind !== "ABLAK") return false;
  if (!(opening.widthMm > 0) || !(opening.heightMm > 0)) return false;
  if (!Number.isFinite(opening.offsetMm) || !Number.isFinite(opening.sillMm)) return false;
  const wall = model.walls.find((item) => item.id === opening.wallId);
  if (!wall || !Number.isFinite(wall.heightMm)) return false;
  const hossz = wallLengthMm(model, wall);
  const elejen = opening.offsetMm < -ERINTES_MM;
  const vegen = opening.offsetMm + opening.widthMm > hossz + ERINTES_MM;
  const magas = opening.sillMm + opening.heightMm > wall.heightMm + ERINTES_MM;
  return elejen || vegen || magas;
}

/** A bútor fajtája, a nyílásnál a jele, ha van, különben ajtó vagy ablak. */
function nyilasNeve(opening: Opening): string {
  const jel = olvasJel(opening);
  if (jel) return jel;
  return opening.kind === "ABLAK" ? "ablak" : "ajtó";
}

function olvasJel(opening: object): string | null {
  if (!("jel" in opening)) return null;
  const jel = (opening as { jel?: unknown }).jel;
  if (typeof jel !== "string") return null;
  const tiszt = jel.trim();
  return tiszt === "" ? null : tiszt;
}

function sorSzoveg(nev: string, fajta: "falban" | "tul"): string {
  const mondat = `${nevelo(nev)} ${nev}`;
  return fajta === "falban" ? `${mondat} a falban áll.` : `${mondat} túlnyúlik a falon.`;
}

function nevelo(nev: string): "A" | "Az" {
  const elso = nev.trim().charAt(0).toLocaleLowerCase("hu");
  return MAGANHANGZO.includes(elso) ? "Az" : "A";
}

/** Helyi +X a szélesség, helyi +Y a mélység. A forgatás azonos a bútor találatával. */
function butorBefoglalo(butor: Butor): Point[] | null {
  if (!Number.isFinite(butor.x) || !Number.isFinite(butor.y) || !Number.isFinite(butor.rotationDeg)) return null;
  if (!(butor.widthMm > 0) || !(butor.depthMm > 0)) return null;
  const rad = (butor.rotationDeg * Math.PI) / 180;
  const cos = Math.cos(rad);
  const sin = Math.sin(rad);
  const felSzeles = butor.widthMm / 2;
  const felMely = butor.depthMm / 2;
  return [
    [-felSzeles, -felMely],
    [felSzeles, -felMely],
    [felSzeles, felMely],
    [-felSzeles, felMely],
  ].map(([lx, ly]) => ({
    x: butor.x + lx * cos - ly * sin,
    y: butor.y + lx * sin + ly * cos,
  }));
}

/** Pozitív átfedés a falvastagságon. A közös él (simulás) nem metszés. */
function metszVastagsag(butor: readonly Point[], fal: readonly Point[]): boolean {
  if (butor.length < 3 || fal.length < 3) return false;
  const tengelyek = [...eltolasok(butor), ...eltolasok(fal)];
  for (const tengely of tengelyek) {
    const a = vetulet(butor, tengely);
    const b = vetulet(fal, tengely);
    const atfedes = Math.min(a.max, b.max) - Math.max(a.min, b.min);
    if (!(atfedes > ERINTES_MM)) return false;
  }
  return true;
}

function eltolasok(pontok: readonly Point[]): Point[] {
  const tengelyek: Point[] = [];
  for (let i = 0; i < pontok.length; i++) {
    const a = pontok[i];
    const b = pontok[(i + 1) % pontok.length];
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const hossz = Math.hypot(dx, dy);
    if (hossz <= 1e-9) continue;
    tengelyek.push({ x: -dy / hossz, y: dx / hossz });
  }
  return tengelyek;
}

function vetulet(pontok: readonly Point[], tengely: Point): { min: number; max: number } {
  let min = Number.POSITIVE_INFINITY;
  let max = Number.NEGATIVE_INFINITY;
  for (const pont of pontok) {
    const ertek = pont.x * tengely.x + pont.y * tengely.y;
    if (ertek < min) min = ertek;
    if (ertek > max) max = ertek;
  }
  return { min, max };
}
