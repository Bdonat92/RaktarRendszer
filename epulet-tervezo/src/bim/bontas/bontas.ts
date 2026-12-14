/**
 * Falállapot a generálkivitelezés mennyiségéhez.
 * A fal geometriája nem változik: a bemenet kész terület, id szerint.
 * Az összeg állapotonként külön sor. Hiányzó vagy ismeretlen állapot Új.
 * Negatív vagy nem véges terület kimarad az összegből.
 */

export const FAL_ALLAPOTOK = ["UJ", "MEGLEVO", "BONTANDO"] as const;

export type FalAllapot = (typeof FAL_ALLAPOTOK)[number];

export interface FalTerulet {
  id: string;
  areaM2: number;
}

export interface FalAllapotSor {
  allapot: FalAllapot;
  areaM2: number;
  label: string;
}

export interface FalAllapotKimutatas {
  rows: FalAllapotSor[];
}

const CIMKE: Record<FalAllapot, string> = {
  UJ: "Új fal",
  MEGLEVO: "Meglévő fal",
  BONTANDO: "Bontandó fal",
};

const ALLAPOT_HALMAZ: ReadonlySet<string> = new Set(FAL_ALLAPOTOK);

export function falAllapotSorok(
  falak: readonly FalTerulet[],
  allapot: Readonly<Record<string, FalAllapot>>,
): FalAllapotKimutatas {
  const osszeg: Record<FalAllapot, number> = { UJ: 0, MEGLEVO: 0, BONTANDO: 0 };

  for (const fal of falak) {
    const terulet = hasznalhatoTerulet(fal.areaM2);
    if (terulet === null) continue;
    const kulcs = allapotKulcs(allapot[fal.id]);
    osszeg[kulcs] += terulet;
  }

  const rows: FalAllapotSor[] = [];
  for (const key of FAL_ALLAPOTOK) {
    const areaM2 = kerek2(osszeg[key]);
    if (areaM2 === 0) continue;
    rows.push({ allapot: key, areaM2, label: CIMKE[key] });
  }
  return { rows };
}

function allapotKulcs(value: unknown): FalAllapot {
  return typeof value === "string" && ALLAPOT_HALMAZ.has(value) ? (value as FalAllapot) : "UJ";
}

function hasznalhatoTerulet(value: unknown): number | null {
  if (typeof value !== "number" || !Number.isFinite(value) || value < 0) return null;
  return value;
}

/** Az összeg két tizedesre. A nulla és a nem véges eredmény 0, a sor kimarad. */
function kerek2(value: number): number {
  if (!Number.isFinite(value) || value <= 0) return 0;
  return Math.round(value * 100 + 1e-8) / 100;
}
