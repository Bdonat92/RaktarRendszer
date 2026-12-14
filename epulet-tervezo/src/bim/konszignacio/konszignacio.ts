/**
 * Nyílászáró konszignáció a generálkivitelezési kiíráshoz.
 * Tiszta függvény: a bemenetet nem módosítja, falmagasságot nem kér.
 * Azonos típus, szélesség, magasság és parapet egy sor, a darabszám összeadva.
 * A jel ajtónál A1, A2…, ablaknál AB1, AB2…, a rendezett méret sorrendjében.
 * Nem véges vagy nem pozitív szélesség és magasság, illetve nem véges vagy
 * negatív parapet kimarad, kivétel nélkül.
 */

export const NYILAS_FAJTAK = ["AJTO", "ABLAK"] as const;

export type NyilasFajta = (typeof NYILAS_FAJTAK)[number];

/** Egy nyílás a kiíráshoz. A fal és az azonosító a csoportosításban nem számít. */
export interface KonszignacioNyilas {
  id: string;
  kind: NyilasFajta;
  widthMm: number;
  heightMm: number;
  sillMm: number;
}

/** Egy konszignációs sor. A `jel` típuson belül 1-től indul. */
export interface KonszignacioSor {
  jel: string;
  kind: NyilasFajta;
  widthMm: number;
  heightMm: number;
  sillMm: number;
  db: number;
  label: string;
}

const FAJTA_REND: Record<NyilasFajta, number> = {
  AJTO: 0,
  ABLAK: 1,
};

const JEL_ELOTAG: Record<NyilasFajta, string> = {
  AJTO: "A",
  ABLAK: "AB",
};

const CIMKE: Record<NyilasFajta, string> = {
  AJTO: "Ajtó",
  ABLAK: "Ablak",
};

interface Csoport {
  kind: NyilasFajta;
  widthMm: number;
  heightMm: number;
  sillMm: number;
  db: number;
}

/** Sorok méret szerint. Üres bemenet üres tömb. Hibás nyílás kimarad. */
export function nyilaszaroKonszignacio(nyilasok: readonly KonszignacioNyilas[]): KonszignacioSor[] {
  const csoportok = new Map<string, Csoport>();

  for (const nyilas of nyilasok) {
    if (!befogadhato(nyilas)) continue;
    const kulcs = JSON.stringify([nyilas.kind, nyilas.widthMm, nyilas.heightMm, nyilas.sillMm]);
    const meglevo = csoportok.get(kulcs);
    if (meglevo) {
      meglevo.db += 1;
      continue;
    }
    csoportok.set(kulcs, {
      kind: nyilas.kind,
      widthMm: nyilas.widthMm,
      heightMm: nyilas.heightMm,
      sillMm: nyilas.sillMm,
      db: 1,
    });
  }

  const rendezett = [...csoportok.values()].sort(osszehasonlit);
  const sorszam: Record<NyilasFajta, number> = { AJTO: 0, ABLAK: 0 };
  return rendezett.map((csoport) => {
    sorszam[csoport.kind] += 1;
    return {
      jel: `${JEL_ELOTAG[csoport.kind]}${sorszam[csoport.kind]}`,
      kind: csoport.kind,
      widthMm: csoport.widthMm,
      heightMm: csoport.heightMm,
      sillMm: csoport.sillMm,
      db: csoport.db,
      label: felirat(csoport),
    };
  });
}

function befogadhato(nyilas: KonszignacioNyilas | null | undefined): nyilas is KonszignacioNyilas {
  if (nyilas == null || typeof nyilas !== "object") return false;
  if (nyilas.kind !== "AJTO" && nyilas.kind !== "ABLAK") return false;
  return pozitivMeret(nyilas.widthMm) && pozitivMeret(nyilas.heightMm) && nemNegativParapet(nyilas.sillMm);
}

function pozitivMeret(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

function nemNegativParapet(value: number): boolean {
  return Number.isFinite(value) && value >= 0;
}

/** Előbb az ajtó, aztán az ablak; azon belül szélesség, magasság, parapet. */
function osszehasonlit(a: Csoport, b: Csoport): number {
  const fajta = FAJTA_REND[a.kind] - FAJTA_REND[b.kind];
  if (fajta !== 0) return fajta;
  if (a.widthMm !== b.widthMm) return a.widthMm - b.widthMm;
  if (a.heightMm !== b.heightMm) return a.heightMm - b.heightMm;
  return a.sillMm - b.sillMm;
}

/** Ajtó: „Ajtó 900×2100”. Ablak: „Ablak 1200×1500, parapet 900”. */
function felirat(csoport: Csoport): string {
  const meret = `${csoport.widthMm}×${csoport.heightMm}`;
  if (csoport.kind === "AJTO") return `${CIMKE.AJTO} ${meret}`;
  return `${CIMKE.ABLAK} ${meret}, parapet ${csoport.sillMm}`;
}
