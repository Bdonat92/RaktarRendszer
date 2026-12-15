/** A lebegő, dokkolható paletták helye. A localStorage ugyanezt a szerkezetet őrzi. */
export const PALETTAK = ["eszkozok", "eszkozfa", "tulajdonsagok", "mennyiseg"] as const;

export type PalettaId = (typeof PALETTAK)[number];

export type DokkHely = "bal" | "jobb" | "alul" | "lebeg";

export interface PalettaHely {
  dokk: DokkHely;
  x: number;
  y: number;
  sorrend: number;
}

export type PalettaElrendezes = Record<PalettaId, PalettaHely>;

export const PALETTA_KULCS = "epulet-palettak";

/** Eszközök balra, eszközfa alatta, tulajdonságok és mennyiség jobbra. */
export const ALAP_PALETTAK: PalettaElrendezes = {
  eszkozok: { dokk: "bal", x: 0, y: 0, sorrend: 0 },
  eszkozfa: { dokk: "bal", x: 0, y: 0, sorrend: 1 },
  tulajdonsagok: { dokk: "jobb", x: 0, y: 0, sorrend: 0 },
  mennyiseg: { dokk: "jobb", x: 0, y: 0, sorrend: 1 },
};

const DOKKOK = new Set<DokkHely>(["bal", "jobb", "alul", "lebeg"]);

const SZELE = 56;

export function palettaMasolat(allapot: PalettaElrendezes): PalettaElrendezes {
  return {
    eszkozok: { ...allapot.eszkozok },
    eszkozfa: { ...allapot.eszkozfa },
    tulajdonsagok: { ...allapot.tulajdonsagok },
    mennyiseg: { ...allapot.mennyiseg },
  };
}

/** A munkaterület pontja: a szélek dokkolnak, a közepe lebegő marad. */
export function dokkAPontbol(x: number, y: number, szelesseg: number, magassag: number): DokkHely {
  if (!(szelesseg > 0) || !(magassag > 0)) return "lebeg";
  if (x <= SZELE) return "bal";
  if (x >= szelesseg - SZELE) return "jobb";
  if (y >= magassag - SZELE) return "alul";
  return "lebeg";
}

export function palettaDokkol(
  allapot: PalettaElrendezes,
  id: PalettaId,
  dokk: DokkHely,
  x = 0,
  y = 0,
): PalettaElrendezes {
  const next = palettaMasolat(allapot);
  const tobbi = PALETTAK.filter((kulcs) => kulcs !== id && next[kulcs].dokk === dokk);
  const sorrend = dokk === "lebeg"
    ? 0
    : tobbi.reduce((max, kulcs) => Math.max(max, next[kulcs].sorrend), -1) + 1;
  next[id] = {
    dokk,
    x: dokk === "lebeg" ? Math.round(Math.max(0, x)) : 0,
    y: dokk === "lebeg" ? Math.round(Math.max(0, y)) : 0,
    sorrend,
  };
  return next;
}

export function palettaMentes(allapot: PalettaElrendezes): string {
  return JSON.stringify(palettaMasolat(allapot));
}

export function palettaVissza(szoveg: string | null | undefined): PalettaElrendezes {
  const next = palettaMasolat(ALAP_PALETTAK);
  if (!szoveg) return next;
  let raw: unknown;
  try {
    raw = JSON.parse(szoveg) as unknown;
  } catch {
    return next;
  }
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return next;
  const obj = raw as Partial<Record<PalettaId, Partial<PalettaHely>>>;
  for (const id of PALETTAK) {
    const hely = obj[id];
    if (!hely || typeof hely.dokk !== "string" || !DOKKOK.has(hely.dokk as DokkHely)) continue;
    next[id] = {
      dokk: hely.dokk as DokkHely,
      x: szamMezo(hely.x, 0),
      y: szamMezo(hely.y, 0),
      sorrend: szamMezo(hely.sorrend, ALAP_PALETTAK[id].sorrend),
    };
  }
  return next;
}

export function palettaBetolt(olvas: (kulcs: string) => string | null): PalettaElrendezes {
  try {
    return palettaVissza(olvas(PALETTA_KULCS));
  } catch {
    return palettaMasolat(ALAP_PALETTAK);
  }
}

function szamMezo(value: unknown, hiba: number): number {
  return typeof value === "number" && Number.isFinite(value) ? value : hiba;
}
