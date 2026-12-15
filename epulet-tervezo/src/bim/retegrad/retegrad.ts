/**
 * Falrétegrend: vakolat, tégla, hőszigetelés, gipszkarton.
 * Az összvastagság a fal vastagságához mérhető. A mennyiség a kapott falfelületből számol,
 * minden rétegre ugyanazzal a számmal. A nyílás levonása a hívó dolga.
 * A közös épületsémát ez a modul nem bővíti.
 */

export const RETEG_ANYAGOK = ["VAKOLAT", "TEGLA", "HOSZIGETELLES", "GIPSZKARTON", "EGYEB"] as const;

export type RetegAnyag = (typeof RETEG_ANYAGOK)[number];

export interface Reteg {
  id: string;
  nev: string;
  thicknessMm: number;
  anyag: RetegAnyag;
}

export interface RetegDraft {
  id: string;
  anyag: RetegAnyag;
  thicknessMm: number;
  nev?: string;
}

export interface RetegEllenorzes {
  osszegMm: number;
  elteresMm: number;
  rendben: boolean;
}

export interface RetegMennyisegSor {
  nev: string;
  anyag: RetegAnyag;
  thicknessMm: number;
  areaM2: number;
  volumeM3: number;
}

/** Egy réteg sávja a fal vastagságában, a középvonal két oldalán. */
export interface FalRetegSav {
  anyag: RetegAnyag;
  vastagsagMm: number;
  /** Előjeles eltolás a középvonaltól, mm. Negatív az egyik oldal, pozitív a másik. */
  eltolasMm: number;
}

/** Üres név helyére kerülő magyar anyagmegnevezés. */
export const RETEG_ANYAG_NEV: Record<RetegAnyag, string> = {
  VAKOLAT: "Vakolat",
  TEGLA: "Tégla",
  HOSZIGETELLES: "Hőszigetelés",
  GIPSZKARTON: "Gipszkarton",
  EGYEB: "Egyéb",
};

export const RETEG_MIN_MM = 1;
export const RETEG_MAX_MM = 600;

/** A rétegösszeg és a falvastagság eltérése eddig még rendben van. */
export const RETEG_ELTERES_MAX_MM = 5;

const ANYAG_HALMAZ: ReadonlySet<string> = new Set(RETEG_ANYAGOK);

export function isRetegAnyag(value: unknown): value is RetegAnyag {
  return typeof value === "string" && ANYAG_HALMAZ.has(value);
}

/**
 * Réteg 1..600 mm vastagsággal. A sávon kívüli és a nem véges vastagság a határra esik.
 * Üres név az anyag magyar neve. Hibás anyag vagy üres id esetén null, nem dob.
 */
export function createReteg(draft: RetegDraft): Reteg | null {
  if (!draft || typeof draft !== "object") return null;
  if (!isRetegAnyag(draft.anyag)) return null;
  if (typeof draft.id !== "string" || draft.id.trim() === "") return null;
  const nev = typeof draft.nev === "string" ? draft.nev.trim() : "";
  return {
    id: draft.id,
    nev: nev === "" ? RETEG_ANYAG_NEV[draft.anyag] : nev,
    thicknessMm: clampThicknessMm(draft.thicknessMm),
    anyag: draft.anyag,
  };
}

/**
 * A rétegek milliméter-összege a fal vastagságához képest.
 * Az eltérés a rétegösszeg mínusz a fal: a rétegek lehetnek vastagabbak vagy vékonyabbak.
 * `rendben` igaz, ha az eltérés abszolút értéke legfeljebb 5 mm. Nem dob.
 */
export function retegradEllenorzes(retegek: readonly Reteg[], falVastagsagMm: number): RetegEllenorzes {
  const osszegMm = sumThicknessMm(retegek);
  if (!Number.isFinite(falVastagsagMm)) {
    return { osszegMm, elteresMm: Number.NaN, rendben: false };
  }
  const elteresMm = osszegMm - falVastagsagMm;
  return {
    osszegMm,
    elteresMm,
    rendben: Math.abs(elteresMm) <= RETEG_ELTERES_MAX_MM,
  };
}

/**
 * Rétegenkénti felület és térfogat. Az `areaM2` a kapott falfelület, minden rétegre ugyanaz.
 * A kimeneti felület 2 tizedes, a térfogat a kapott felületből számol és 3 tizedes.
 * Nem véges vagy negatív felületnél üres a lista.
 */
export function retegradMennyiseg(retegek: readonly Reteg[], areaM2: number): RetegMennyisegSor[] {
  if (!Number.isFinite(areaM2) || areaM2 < 0) return [];
  const areaOut = roundPlaces(areaM2, 2);
  const rows: RetegMennyisegSor[] = [];
  for (const reteg of retegek) {
    if (!isRetegAnyag(reteg?.anyag) || !Number.isFinite(reteg.thicknessMm)) continue;
    rows.push({
      nev: reteg.nev,
      anyag: reteg.anyag,
      thicknessMm: reteg.thicknessMm,
      areaM2: areaOut,
      volumeM3: roundPlaces((areaM2 * reteg.thicknessMm) / 1000, 3),
    });
  }
  return rows;
}

/**
 * A fal vastagságát a rétegek arányában sávokra osztja.
 * A sávok összege a fal vastagsága, akkor is, ha a rétegösszeg eltér tőle.
 * Réteg nélkül üres: a hívó a régi, egy testű falat rajzolja.
 */
export function falRetegSavok(falVastagsagMm: number, retegek: readonly Reteg[] | undefined): FalRetegSav[] {
  if (!retegek || retegek.length === 0) return [];
  if (!Number.isFinite(falVastagsagMm) || !(falVastagsagMm > 0)) return [];
  const sorok = retegek.filter(
    (reteg) => isRetegAnyag(reteg?.anyag) && Number.isFinite(reteg.thicknessMm) && reteg.thicknessMm > 0,
  );
  if (sorok.length === 0) return [];
  const osszeg = sorok.reduce((sum, reteg) => sum + reteg.thicknessMm, 0);
  if (!(osszeg > 0)) return [];
  const half = falVastagsagMm / 2;
  let cursor = -half;
  const savok: FalRetegSav[] = [];
  sorok.forEach((reteg, index) => {
    const szeles = index === sorok.length - 1
      ? Math.max(0, half - cursor)
      : (falVastagsagMm * reteg.thicknessMm) / osszeg;
    savok.push({
      anyag: reteg.anyag,
      vastagsagMm: szeles,
      eltolasMm: cursor + szeles / 2,
    });
    cursor += szeles;
  });
  return savok;
}

function clampThicknessMm(mm: number): number {
  if (!Number.isFinite(mm) || mm < RETEG_MIN_MM) return RETEG_MIN_MM;
  if (mm > RETEG_MAX_MM) return RETEG_MAX_MM;
  return mm;
}

function sumThicknessMm(retegek: readonly Reteg[]): number {
  let sum = 0;
  for (const reteg of retegek) {
    if (reteg && Number.isFinite(reteg.thicknessMm)) sum += reteg.thicknessMm;
  }
  return sum;
}

function roundPlaces(value: number, places: number): number {
  if (!Number.isFinite(value)) return 0;
  const factor = 10 ** places;
  return Math.round(value * factor + Math.sign(value) * 1e-8) / factor;
}
