/**
 * Helyiség födém rétegrendje a katalógus eszközeiből.
 * A sorok alulról felfelé állnak, az utolsó a járófelület.
 * A vastagság sávja a falréteg 1..600 mm-e. A fal rétegrendjét ez a modul nem írja.
 * schemaVersion 1. Üres vagy hiányzó lista: a régi helyiség és a régi födém.
 */

import { RETEG_MAX_MM, RETEG_MIN_MM } from "../retegrad";

export const FODEM_MIN_MM = RETEG_MIN_MM;
export const FODEM_MAX_MM = RETEG_MAX_MM;

/** A katalógus-eszközön nincs vastagsagMm szám. A sor ilyenkor 1 mm. */
export const NINCS_VASTAGSAG = "Az eszköznek nincs vastagsága.";

export interface FodemReteg {
  id: string;
  eszkozId: number;
  nev: string;
  thicknessMm: number;
  /** A katalógus szerepe a sor írásakor. Üres: nincs szerep. */
  szerep: string | null;
}

/** Egy helyiség rétegei. Az első a legalsó, az utolsó a járófelület. */
export interface FodemRetegek {
  roomId: string;
  retegek: FodemReteg[];
}

export interface FodemRetegDraft {
  id: string;
  eszkozId: number;
  nev: string;
  /** Az eszköz vastagsagMm mezője. Szám nélkül a sor 1 mm, és a státusz szól. */
  vastagsagMm: number | null;
  szerep?: string | null;
}

export interface FodemMennyisegSor {
  id: string;
  eszkozId: number;
  nev: string;
  thicknessMm: number;
  unit: "m2" | "m3";
  quantity: number;
  /** Nem szárazépítés: a rétegrend sora nem gipszkarton felület. */
  discipline: "FESTES" | "BURKOLAS" | "RETEGRAD";
}

export type FodemRetegCsoport = "burkolat" | "felulet" | "teherhordo" | "retegrad";

/**
 * Vastagság a katalógus vastagsagMm mezőjéből.
 * Nincs véges szám: 1 mm, és a hívó a hiány státuszát írja.
 * Van szám: 1..600 mm-re szorítva, hiány nélkül.
 */
export function fodemVastagsagForras(vastagsagMm: number | null | undefined): { thicknessMm: number; hianyzo: boolean } {
  if (typeof vastagsagMm !== "number" || !Number.isFinite(vastagsagMm)) {
    return { thicknessMm: FODEM_MIN_MM, hianyzo: true };
  }
  return { thicknessMm: clampFodemMm(vastagsagMm), hianyzo: false };
}

/** A soron beírt vastagság. A sávon kívül és a nem véges szám a határon marad. */
export function clampFodemMm(mm: number): number {
  if (!Number.isFinite(mm) || mm < FODEM_MIN_MM) return FODEM_MIN_MM;
  if (mm > FODEM_MAX_MM) return FODEM_MAX_MM;
  return mm;
}

/**
 * Új sor. Hibás id vagy eszközazonosító: null, nem dob.
 * A vastagság a forrásból jön, a név üresen „Réteg”.
 */
export function fodemRetegSor(draft: FodemRetegDraft): { reteg: FodemReteg; hianyzoVastagsag: boolean } | null {
  if (!draft || typeof draft !== "object") return null;
  if (typeof draft.id !== "string" || draft.id.trim() === "") return null;
  if (typeof draft.eszkozId !== "number" || !Number.isFinite(draft.eszkozId)) return null;
  const forras = fodemVastagsagForras(draft.vastagsagMm);
  const nev = typeof draft.nev === "string" ? draft.nev.trim() : "";
  const szerep = typeof draft.szerep === "string" && draft.szerep.trim() !== "" ? draft.szerep.trim() : null;
  return {
    reteg: {
      id: draft.id.trim(),
      eszkozId: draft.eszkozId,
      nev: nev === "" ? "Réteg" : nev,
      thicknessMm: forras.thicknessMm,
      szerep,
    },
    hianyzoVastagsag: forras.hianyzo,
  };
}

export function fodemRetegekOf(lista: readonly FodemRetegek[] | undefined, roomId: string): FodemReteg[] {
  const sor = lista?.find((item) => item.roomId === roomId);
  return (sor?.retegek ?? []).map((reteg) => ({ ...reteg }));
}

/**
 * Rétegrend, födém és teherhordó: m³. Felület, festék és burkolat: m².
 * Ismeretlen szerep a födém tömege, m³, nem felület.
 */
export function fodemRetegCsoport(szerep: string | null | undefined): FodemRetegCsoport {
  const s = fold(szerep ?? "");
  if (/burkol/.test(s)) return "burkolat";
  if (/felulet|festek/.test(s)) return "felulet";
  if (/teherhordo/.test(s) || /fodem/.test(s)) return "teherhordo";
  return "retegrad";
}

/**
 * A teherhordó réteg millimétere, alulról az első ilyen sor.
 * Nincs teherhordó réteg: null, a hívó a régi 200 mm-es födémet írja.
 */
export function fodemTeherhordoMm(retegek: readonly FodemReteg[] | undefined): number | null {
  if (!retegek || retegek.length === 0) return null;
  const sor = retegek.find((reteg) => fodemRetegCsoport(reteg.szerep) === "teherhordo" && reteg.thicknessMm > 0);
  return sor ? sor.thicknessMm : null;
}

/**
 * Mennyiség a helyiség területéből és a sor vastagságából.
 * A legfelső sor a járófelület. Ha az ugyanaz az eszköz, mint a padlóburkolat,
 * nem lesz második mennyiség.
 * m² a terület 2 tizedese. m³ a nyers terület és a vastagság szorzata, 3 tizedes.
 */
export function fodemMennyiseg(
  retegek: readonly FodemReteg[],
  areaM2: number,
  padloBurkolatId: number | null,
): FodemMennyisegSor[] {
  if (!Number.isFinite(areaM2) || areaM2 < 0 || retegek.length === 0) return [];
  const area = roundPlaces(areaM2, 2);
  const rows: FodemMennyisegSor[] = [];
  retegek.forEach((reteg, index) => {
    const teteje = index === retegek.length - 1;
    if (teteje && padloBurkolatId != null && reteg.eszkozId === padloBurkolatId) return;
    if (!Number.isFinite(reteg.thicknessMm) || !Number.isFinite(reteg.eszkozId)) return;
    const csoport = fodemRetegCsoport(reteg.szerep);
    const unit = csoport === "burkolat" || csoport === "felulet" ? "m2" : "m3";
    const quantity = unit === "m2"
      ? area
      : roundPlaces((areaM2 * reteg.thicknessMm) / 1000, 3);
    if (!(quantity > 0)) return;
    rows.push({
      id: reteg.id,
      eszkozId: reteg.eszkozId,
      nev: reteg.nev,
      thicknessMm: reteg.thicknessMm,
      unit,
      quantity,
      discipline: szakag(csoport),
    });
  });
  return rows;
}

function szakag(csoport: FodemRetegCsoport): FodemMennyisegSor["discipline"] {
  if (csoport === "burkolat") return "BURKOLAS";
  if (csoport === "felulet") return "FESTES";
  return "RETEGRAD";
}

function fold(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}

function roundPlaces(value: number, places: number): number {
  if (!Number.isFinite(value)) return 0;
  const factor = 10 ** places;
  return Math.round(value * factor + Math.sign(value) * 1e-8) / factor;
}
