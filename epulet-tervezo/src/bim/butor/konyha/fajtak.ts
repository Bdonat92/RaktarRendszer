/**
 * Konyhai berendezésfajták. A schemaVersion 1 marad: a régi terv e fajták nélkül betölt.
 * A testet a program rajzolja, gyártói BIM objektum nincs.
 */

export const KONYHA_FAJTAK = [
  "ALSOSZEKRENY",
  "FELSOSZEKRENY",
  "KAMRASZEKRENY",
  "MUNKALAP",
  "MOSOGATO",
  "TUZHELY",
  "SUTO",
  "HUTO",
  "MOSOGATOGEP",
  "PARAELSZIVO",
] as const;

export type KonyhaFajta = (typeof KONYHA_FAJTAK)[number];

export const KONYHA_CIMKE: Record<KonyhaFajta, string> = {
  ALSOSZEKRENY: "Alsó szekrény",
  FELSOSZEKRENY: "Felső szekrény",
  KAMRASZEKRENY: "Álló kamraszekrény",
  MUNKALAP: "Konyhapult",
  MOSOGATO: "Mosogató",
  TUZHELY: "Tűzhely",
  SUTO: "Sütő",
  HUTO: "Hűtő",
  MOSOGATOGEP: "Mosogatógép",
  PARAELSZIVO: "Páraelszívó",
};

/** Szélesség × mélység × magasság, mm. A felső szekrény és a páraelszívó a falon függ. */
export const KONYHA_DEFAULT_MM: Record<KonyhaFajta, { widthMm: number; depthMm: number; heightMm: number }> = {
  ALSOSZEKRENY: { widthMm: 600, depthMm: 560, heightMm: 850 },
  FELSOSZEKRENY: { widthMm: 600, depthMm: 350, heightMm: 720 },
  KAMRASZEKRENY: { widthMm: 600, depthMm: 560, heightMm: 2100 },
  MUNKALAP: { widthMm: 1200, depthMm: 600, heightMm: 50 },
  MOSOGATO: { widthMm: 800, depthMm: 600, heightMm: 200 },
  TUZHELY: { widthMm: 600, depthMm: 600, heightMm: 850 },
  SUTO: { widthMm: 595, depthMm: 560, heightMm: 595 },
  HUTO: { widthMm: 600, depthMm: 650, heightMm: 1850 },
  MOSOGATOGEP: { widthMm: 600, depthMm: 600, heightMm: 850 },
  PARAELSZIVO: { widthMm: 600, depthMm: 500, heightMm: 150 },
};

/** Felső szekrény alja a padlótól, mm. A magasság a szekrénytesté. */
export const FELSO_ALJA_MM = 1400;

/** Páraelszívó alja a padlótól, mm. */
export const ELSZIVO_ALJA_MM = 1500;

/** Munkalap teteje a padlótól, mm. A magasság a lap vastagsága. */
export const MUNKALAP_TETO_MM = 900;

/** Mosogató pereme a padlótól, mm. A magasság a medence és a csap együtt. */
export const MOSOGATO_PEREM_MM = 900;

/** Beépített sütő alja a padlótól, mm. */
export const SUTO_ALJA_MM = 720;

export function isKonyhaFajta(value: string): value is KonyhaFajta {
  return (KONYHA_FAJTAK as readonly string[]).includes(value);
}
