/**
 * A lap nézete a kész kótázást és a faljelöltet használja.
 * Egyik sem ír falat: a lánc csak rajz, a jelölt csak lista, amíg el nem fogadják.
 */
import { MIERT_PARHUZAMOS_EL, type FalJelolt, type FalJeloltEredmeny } from "../bim/felismeres";
import { kotazas, type Kotalanc, type Kotaszelveny } from "../bim/kotazas";
import { wallSegments } from "../model/geometry";
import type { BuildingModel } from "../model/types";

/** Az összegző szám ennyivel kerül kijjebb a részméretek vonalától, milliméterben. */
const OSSZESITO_ELTOLAS_MM = 220;

export interface KotaVonal {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

export interface KotaCimke {
  x: number;
  y: number;
  text: string;
}

export interface KotaRajz {
  orientation: "H" | "V";
  line: KotaVonal;
  ticks: { x: number; y: number }[];
  labels: KotaCimke[];
}

/** Középvonal-szakaszok a kótázásnak. A modell változatlan marad. */
export function kotaRajzok(model: BuildingModel): KotaRajz[] {
  const falak = kotazhatoFalak(model);
  const chains = kotazas(falak).chains;
  if (chains.length === 0) return [];
  const kozep = sulypont(falak);
  return chains.map((chain) => chainRajz(chain, kozep));
}

export type JeloltDontes = "fal" | "nincs-eszkoz" | "nincs";

/**
 * Elfogadás csak akkor egy fal, ha van méretarányos raszter és falazó eszköz.
 * Eszköz és háttér nélkül nem keletkezik fal.
 */
export function jeloltElfogadas(vanRaszter: boolean, vanFalazoEszkoz: boolean): JeloltDontes {
  if (vanRaszter && vanFalazoEszkoz) return "fal";
  if (vanRaszter && !vanFalazoEszkoz) return "nincs-eszkoz";
  return "nincs";
}

/** A kóta nem kattintható fal. A felület ezt írja, ha számolja az elhagyottat. */
export const KOTTA_ELHAGYVA = "kotta elhagyva";

/** A sraff nem kattintható fal. A felület ezt írja, ha számolja az elhagyottat. */
export const SRAFF_ELHAGYVA = "sraff elhagyva";

export interface JeloltListaElem {
  fajta: "fal" | "helyiseg";
  falak: FalJelolt[];
  szoveg: string;
}

/** Hossz, vastagság és a megtartás oka a jobb oldali listára. */
export function jeloltSor(jelolt: FalJelolt): string {
  const hossz = hosszMm(jelolt);
  const vastagsag = Number.isFinite(jelolt.thicknessMm) ? Math.round(jelolt.thicknessMm) : 0;
  const miert = jelolt.miert?.trim() || MIERT_PARHUZAMOS_EL;
  return `${hossz} mm hosszú · ${vastagsag} mm vastag · ${miert}`;
}

/**
 * A zárt kontúr egy helyiségjelölt, a többi vonal egy fal.
 * A 40–80 mm-es pár a lista végén kérhető. A kóta és a sraff nincs a listán.
 */
export function jeloltLista(eredmeny: FalJeloltEredmeny): JeloltListaElem[] {
  const foglalt = new Set<FalJelolt>();
  const elemek: JeloltListaElem[] = [];
  for (const helyiseg of eredmeny.helyisegek) {
    if (helyiseg.falak.length < 4) continue;
    for (const fal of helyiseg.falak) foglalt.add(fal);
    elemek.push({ fajta: "helyiseg", falak: helyiseg.falak, szoveg: helyisegSor(helyiseg.falak) });
  }
  for (const fal of eredmeny.candidates) {
    if (foglalt.has(fal)) continue;
    elemek.push({ fajta: "fal", falak: [fal], szoveg: jeloltSor(fal) });
  }
  for (const fal of eredmeny.kerheto) {
    elemek.push({ fajta: "fal", falak: [fal], szoveg: jeloltSor(fal) });
  }
  return elemek;
}

/** A vászon a lista falait rajzolja. Egy helyiség falai egy csoport. */
export function jeloltRajz(
  elemek: readonly JeloltListaElem[],
  index: number,
): { falak: FalJelolt[]; index: number } {
  const falak: FalJelolt[] = [];
  let kijelolt = 0;
  elemek.forEach((elem, elemIndex) => {
    if (elemIndex === index) kijelolt = falak.length;
    for (const fal of elem.falak) falak.push({ ...fal, csoport: elemIndex });
  });
  return { falak, index: kijelolt };
}

export function elhagyottSzoveg(kotta: number, sraff: number): string {
  const resz: string[] = [];
  if (kotta > 0) resz.push(KOTTA_ELHAGYVA);
  if (sraff > 0) resz.push(SRAFF_ELHAGYVA);
  return resz.join(", ");
}

/** Üres listán a kóta és a sraff szövege. Fal ebből nem lesz. */
export function jeloltStatusz(elemek: readonly JeloltListaElem[], kotta: number, sraff: number): string {
  if (elemek.length === 0) {
    return elhagyottSzoveg(kotta, sraff) || "A rajzon nincs tengelypárhuzamos faljelölt.";
  }
  const helyisegek = elemek.filter((elem) => elem.fajta === "helyiseg").length;
  const falak = elemek.length - helyisegek;
  if (helyisegek > 0 && falak === 0) {
    const szo = helyisegek === 1 ? "1 helyiségjelölt" : `${helyisegek} helyiségjelölt`;
    return `${szo}. Az elfogadás négy falat és egy helyiséget ír a kiválasztott eszközzel.`;
  }
  if (helyisegek > 0) {
    return `${helyisegek} helyiségjelölt, ${falak} faljelölt. A helyiség elfogadása négy falat ír, a faljelölt egy falat, a kiválasztott eszközzel.`;
  }
  if (elemek.length === 1) return "1 faljelölt. Az elfogadás egy falat ír a kiválasztott eszközzel.";
  return `${elemek.length} faljelölt. Az elfogadás a kijelölt jelöltből egy falat ír.`;
}

function helyisegSor(falak: readonly FalJelolt[]): string {
  const hosszak = [...new Set(falak.map(hosszMm))].sort((a, b) => b - a);
  const vastagsag = Math.round(Math.max(...falak.map((fal) => (
    Number.isFinite(fal.thicknessMm) ? fal.thicknessMm : 0
  ))));
  return `${hosszak.join(" × ")} mm hosszú · ${vastagsag} mm vastag · ${MIERT_PARHUZAMOS_EL}`;
}

function hosszMm(jelolt: FalJelolt): number {
  return Math.round(Math.hypot(jelolt.x2 - jelolt.x1, jelolt.y2 - jelolt.y1));
}

/** RGBA sorfolytonos képből 0 = fekete, 255 = fehér. Átlátszó képpont fehér. */
export function szurkePixelek(rgba: ArrayLike<number>, count: number): Uint8Array | null {
  if (!Number.isSafeInteger(count) || count <= 0 || rgba.length < count * 4) return null;
  const pixels = new Uint8Array(count);
  for (let p = 0; p < count; p++) {
    const i = p * 4;
    const alpha = rgba[i + 3];
    if (alpha < 16) {
      pixels[p] = 255;
      continue;
    }
    pixels[p] = Math.round(rgba[i] * 0.299 + rgba[i + 1] * 0.587 + rgba[i + 2] * 0.114);
  }
  return pixels;
}

function kotazhatoFalak(model: BuildingModel): { id: string; x1: number; y1: number; x2: number; y2: number; thicknessMm: number }[] {
  const falak: { id: string; x1: number; y1: number; x2: number; y2: number; thicknessMm: number }[] = [];
  for (const wall of model.walls) {
    for (const segment of wallSegments(model, wall)) {
      falak.push({
        id: `${wall.id}:${segment.index}`,
        x1: segment.ax,
        y1: segment.ay,
        x2: segment.bx,
        y2: segment.by,
        thicknessMm: wall.thicknessMm,
      });
    }
  }
  return falak;
}

function chainRajz(chain: Kotalanc, kozep: { x: number; y: number }): KotaRajz {
  const ticks: { x: number; y: number }[] = [];
  const seen = new Set<number>();
  for (const segment of chain.segments) {
    for (const station of [segment.from, segment.to]) {
      const key = Math.round(station);
      if (seen.has(key)) continue;
      seen.add(key);
      ticks.push(allomasPont(chain, station));
    }
  }
  const labels = chain.segments.map((segment) => {
    const hely = allomasPont(chain, (segment.from + segment.to) / 2);
    if (!atfogo(segment, chain.segments)) return { ...hely, text: segment.label };
    const eltol = kifel(chain, kozep) * OSSZESITO_ELTOLAS_MM;
    if (chain.orientation === "H") return { x: hely.x, y: hely.y + eltol, text: segment.label };
    return { x: hely.x + eltol, y: hely.y, text: segment.label };
  });
  return { orientation: chain.orientation, line: { ...chain.line }, ticks, labels };
}

function allomasPont(chain: Kotalanc, station: number): { x: number; y: number } {
  return chain.orientation === "H"
    ? { x: station, y: chain.line.y1 }
    : { x: chain.line.x1, y: station };
}

function atfogo(segment: Kotaszelveny, segments: readonly Kotaszelveny[]): boolean {
  return segments.some((other) => other !== segment
    && segment.from <= other.from + 1
    && segment.to >= other.to - 1
    && segment.lengthMm > other.lengthMm + 1);
}

function kifel(chain: Kotalanc, kozep: { x: number; y: number }): 1 | -1 {
  if (chain.orientation === "H") return chain.line.y1 >= kozep.y ? 1 : -1;
  return chain.line.x1 >= kozep.x ? 1 : -1;
}

function sulypont(falak: readonly { x1: number; y1: number; x2: number; y2: number }[]): { x: number; y: number } {
  if (falak.length === 0) return { x: 0, y: 0 };
  let x = 0;
  let y = 0;
  for (const fal of falak) {
    x += fal.x1 + fal.x2;
    y += fal.y1 + fal.y2;
  }
  return { x: x / (falak.length * 2), y: y / (falak.length * 2) };
}
