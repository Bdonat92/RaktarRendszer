import { groupEszkozok, thicknessMmOf, wallDisciplineOf, type EszkozSor } from "../model/eszkoz";
import { addPolylineWall } from "../model/mutate";
import type { BuildingModel } from "../model/types";

/** Üres keresőtalálat a fában. */
export const NINCS_TALALAT = "Nincs találat.";

/** A fában nincs olyan tétel, amiből fal rajzolható. */
export const NINCS_FALAZO = "Nincs falazó eszköz.";

/** Villamos lerakás katalógus-eszköz nélkül. Néma jel nincs. */
export const NINCS_VILLAMOS_ESZKOZ = "Nincs kiválasztott eszköz.";

/**
 * A tervező eddigi fala: a minta 300 mm-es falazata és a 2700 mm-es falmagasság.
 * A katalógusnak nincs külön magasságmezője, a vastagság a vastagsagMm.
 */
export const FAL_ALAP_VASTAGSAG_MM = 300;
export const FAL_ALAP_MAGASSAG_MM = 2700;

export interface EszkozFaAg<T extends { name: string } = EszkozSor> {
  section: string;
  items: T[];
}

export interface FalMeret {
  discipline: "FALAZAT" | "SZARAZEPITES";
  thicknessMm: number;
  heightMm: number;
  /** Igaz, ha a vastagsagMm hiányzik, és a meglévő alapérték él. */
  alap: boolean;
}

export interface FalParancs {
  eszkoz: EszkozSor | null;
  status: string;
  ag: "Fal";
}

/** A groupDevices szakaszai, a bemenet sorrendjében. Üres szakasz kimarad. */
export function eszkozFaAgak(rows: readonly EszkozSor[]): EszkozFaAg[] {
  return groupEszkozok(rows).map((group) => ({
    section: group.section,
    items: group.items.map((item) => ({ ...item })),
  }));
}

/** Névre szűr. Üres kereső a teljes fát adja. Nincs egyezés: a fa üres, az üzenet „Nincs találat.” */
export function szurEszkozFa<T extends { name: string }>(
  agak: readonly EszkozFaAg<T>[],
  kereso: string,
): { agak: EszkozFaAg<T>[]; uzenet: string | null } {
  const szoveg = fold(kereso.trim());
  if (!szoveg) {
    return {
      agak: agak.map((ag) => ({ section: ag.section, items: [...ag.items] })),
      uzenet: null,
    };
  }
  const talalat: EszkozFaAg<T>[] = [];
  for (const ag of agak) {
    const items = ag.items.filter((item) => fold(item.name).includes(szoveg));
    if (items.length > 0) talalat.push({ section: ag.section, items });
  }
  if (talalat.length === 0) return { agak: [], uzenet: NINCS_TALALAT };
  return { agak: talalat, uzenet: null };
}

/**
 * A Felület ág festéke vagy burkolata. Üres katalógusnál üres lista:
 * nincs beépített Festés vagy Burkolat gomb.
 */
export function feluletValasztek(rows: readonly EszkozSor[], fajta: "festek" | "burkolat"): EszkozSor[] {
  const ag = eszkozFaAgak(rows).find((item) => item.section === "Felület");
  if (!ag) return [];
  return ag.items.filter((item) => (fajta === "festek" ? festekEszkoz(item) : burkolatEszkoz(item)));
}

function katalogusSzoveg(eszkoz: EszkozSor): string {
  return fold(`${eszkoz.name} ${eszkoz.category} ${eszkoz.tipus} ${eszkoz.szerep ?? ""}`);
}

function festekEszkoz(eszkoz: EszkozSor): boolean {
  return /festes|festek/.test(katalogusSzoveg(eszkoz));
}

function burkolatEszkoz(eszkoz: EszkozSor): boolean {
  return /burkol|csempe/.test(katalogusSzoveg(eszkoz));
}

/** A Gépészet ág tétele. A nyomvonal menü ettől külön marad. */
export function gepeszetEszkoz(eszkoz: EszkozSor): boolean {
  return groupEszkozok([eszkoz]).some((group) => group.section === "Gépészet");
}

/** A Berendezés ág tétele. A bútorfajta a névből jön, új gomb nincs. */
export function berendezesEszkoz(eszkoz: EszkozSor): boolean {
  return groupEszkozok([eszkoz]).some((group) => group.section === "Berendezés");
}

/** A Villamos ág tétele. A lámpa, a dugalj és a kapcsoló előbb számít, mint a fal. */
export function villamosEszkoz(eszkoz: EszkozSor): boolean {
  return groupEszkozok([eszkoz]).some((group) => group.section === "Villamos");
}

/** Kábel az eszközfából. Nyomvonal, nem fali szerelvény. */
export function kabelEszkoz(eszkoz: EszkozSor): boolean {
  return /kabel/.test(fold(`${eszkoz.name} ${eszkoz.category} ${eszkoz.tipus} ${eszkoz.szerep ?? ""}`));
}

export type VillamosFajta = "DUGALJ" | "KAPCSZO" | "LAMPA" | "SZEKRENY" | "KOTODOBOZ";

function fajtaSzovegbol(text: string): VillamosFajta | null {
  if (/szekreny|lakaseloszto/.test(text)) return "SZEKRENY";
  if (/kotodoboz|kotesdoboz|elosztodoboz|falidoboz|szerelodoboz|junction|\bdoboz\b|\bkd\b/.test(text)) {
    return "KOTODOBOZ";
  }
  if (/dugalj|konnektor|schuko|dugasz|csatlakozoaljzat|\baljzat\b/.test(text)) return "DUGALJ";
  if (/lampa|vilagit|mennyezeti|falikar|csillar|spot|downlight/.test(text)) return "LAMPA";
  if (/kapcsolo|keresztkapcsol|nyomogomb|\b101\b|\b102\b|6-os|6os/.test(text)) return "KAPCSZO";
  return null;
}

/**
 * A név dönti el a jelet, a rajzoló sorrendjében: elosztó, kötődoboz, dugalj, lámpa, kapcsoló.
 * A mappa csak akkor számít, ha a név egyik jelet sem mondja. A kapcsolócsalád kapcsoló.
 * Ismeretlen villamos tétel dugalj marad, nem néma jel.
 */
export function villamosFajta(eszkoz: EszkozSor): VillamosFajta {
  return fajtaSzovegbol(fold(eszkoz.name))
    ?? fajtaSzovegbol(fold(`${eszkoz.category} ${eszkoz.tipus} ${eszkoz.szerep ?? ""}`))
    ?? "DUGALJ";
}

/**
 * A már kiválasztott villamos eszköz, vagy a kért fajta első tétele.
 * Fajta nélkül nem választ magától: nincs néma jel.
 */
export function villamosValasztas(
  rows: readonly EszkozSor[],
  kivalasztottId: number | null,
  fajta?: VillamosFajta | null,
): EszkozSor | null {
  const ag = eszkozFaAgak(rows).find((item) => item.section === "Villamos");
  if (!ag) return null;
  const jelen = ag.items.find((item) => item.id === kivalasztottId) ?? null;
  if (fajta) {
    if (jelen && villamosFajta(jelen) === fajta) return jelen;
    return ag.items.find((item) => villamosFajta(item) === fajta) ?? null;
  }
  return jelen;
}

/** A Fal ág tétele. Az ajtó, a festék és a dugalj nem az. */
export function falazoEszkoz(eszkoz: EszkozSor): boolean {
  return groupEszkozok([eszkoz]).some((group) => group.section === "Fal");
}

/**
 * A Fal parancs előválasztása. A már kiválasztott falazó eszköz marad,
 * különben a Fal ág első tétele. Ha ilyen nincs, a státusz szól, és nincs eszköz.
 */
export function falParancs(rows: readonly EszkozSor[], kivalasztottId: number | null): FalParancs {
  const fal = eszkozFaAgak(rows).find((ag) => ag.section === "Fal");
  const meglevo = fal?.items.find((item) => item.id === kivalasztottId) ?? null;
  const eszkoz = meglevo ?? fal?.items[0] ?? null;
  if (!eszkoz) return { eszkoz: null, status: NINCS_FALAZO, ag: "Fal" };
  return { eszkoz, status: falStatusz(eszkoz), ag: "Fal" };
}

/** A státusz a nevet írja. Alapértéknél a vastagságot és a magasságot is. */
export function falStatusz(eszkoz: EszkozSor): string {
  const meret = falMeret(eszkoz);
  if (!meret) return eszkoz.name;
  if (!meret.alap) return eszkoz.name;
  return `${eszkoz.name}. Vastagság ${meret.thicknessMm} mm, magasság ${meret.heightMm} mm.`;
}

/**
 * A fal mérete a katalógusból. A vastagsagMm, vagy a névben kiírt mm a vastagság,
 * a magasság a tervező 2700 mm-e. Ha vastagság nincs, a 300 / 2700 alapérték él.
 * Nem falazó eszközre null.
 */
export function falMeret(eszkoz: EszkozSor): FalMeret | null {
  if (!falazoEszkoz(eszkoz)) return null;
  const discipline = wallDisciplineOf(eszkoz) ?? "SZARAZEPITES";
  const sajat = thicknessMmOf(eszkoz);
  if (sajat != null && sajat > 0) {
    return { discipline, thicknessMm: sajat, heightMm: FAL_ALAP_MAGASSAG_MM, alap: false };
  }
  return {
    discipline,
    thicknessMm: FAL_ALAP_VASTAGSAG_MM,
    heightMm: FAL_ALAP_MAGASSAG_MM,
    alap: true,
  };
}

/**
 * Két pont, egy fal, a kiválasztott katalógus-eszköz azonosítójával.
 * A vastagság az eszközből jön. A magasság a hívóé, ha pozitív számot ad
 * (a szint belmagassága vagy a tulajdonság panel), különben a 2700 mm-es alap.
 * Eszköz nélkül, vagy nem falazó eszközzel a modell ugyanaz marad: nincs új fal.
 */
export function falKetPontbol(
  model: BuildingModel,
  a: { x: number; y: number; nodeId?: string | null },
  b: { x: number; y: number; nodeId?: string | null },
  eszkoz: EszkozSor | null,
  heightMm?: number,
): BuildingModel {
  if (!eszkoz) return model;
  const meret = falMeret(eszkoz);
  if (!meret) return model;
  const magas = typeof heightMm === "number" && Number.isFinite(heightMm) && heightMm > 0
    ? heightMm
    : meret.heightMm;
  return addPolylineWall(model, [a, b], {
    discipline: meret.discipline,
    thicknessMm: meret.thicknessMm,
    heightMm: magas,
    eszkozId: eszkoz.id,
  });
}

function fold(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}
