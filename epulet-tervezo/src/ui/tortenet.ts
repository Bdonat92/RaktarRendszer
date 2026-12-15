/**
 * Visszavonható lépések. Egy lépés a teljes terv: a szintek modellje és a helyiségnevek együtt.
 * A roomNames tábla a dokumentum része, ezért a közös pillanatképben van.
 * Legfeljebb 50 marad meg; a régebbi eldobható.
 * Új lépés a jelen állapotból indul, a korábbi újra ág elvész.
 * Üres történetnél a visszavonás és az újra ugyanaz az állapot.
 * A nézet (kóta, réteg, kamera, metszet) nem kerül a lépésbe.
 */

/** A dokumentum közös pillanatképe. A nézet mezői nem tartoznak ide. */
export interface KozosPillanat<TEpulet> {
  epulet: TEpulet;
  roomNames: Record<string, string>;
}

/** A szintek és a dokumentum helyiségnév-táblája egy állapot. Üres vagy hiányzó tábla üres névjegyzék. */
export function kozosPillanat<TEpulet>(
  epulet: TEpulet,
  roomNames?: Readonly<Record<string, string>> | null,
): KozosPillanat<TEpulet> {
  return { epulet, roomNames: { ...(roomNames ?? {}) } };
}

const MAX_LEPES = 50;

export interface Tortenet<T> {
  /** A jelen előtti állapotok, a legrégebbi elöl. */
  readonly mult: readonly T[];
  /** A most érvényes állapot. Üres történetben null. */
  readonly jelen: T | null;
  /** Visszavonás után újra elvégezhető állapotok, a legközelebbi elöl. */
  readonly jovo: readonly T[];
}

export function uresTortenet<T>(): Tortenet<T> {
  return { mult: [], jelen: null, jovo: [] };
}

export function lepes<T>(tortenet: Tortenet<T>, allapot: T): Tortenet<T> {
  const masolat = structuredClone(allapot);
  const elozo = tortenet.jelen === null ? [...tortenet.mult] : [...tortenet.mult, tortenet.jelen];
  const mult = elozo.length >= MAX_LEPES ? elozo.slice(elozo.length - (MAX_LEPES - 1)) : elozo;
  return { mult, jelen: masolat, jovo: [] };
}

export function visszavon<T>(tortenet: Tortenet<T>): Tortenet<T> {
  if (tortenet.mult.length === 0) return tortenet;
  const jelen = tortenet.mult[tortenet.mult.length - 1];
  const mult = tortenet.mult.slice(0, -1);
  const jovo = tortenet.jelen === null ? tortenet.jovo : [tortenet.jelen, ...tortenet.jovo];
  return { mult, jelen, jovo };
}

export function ujra<T>(tortenet: Tortenet<T>): Tortenet<T> {
  if (tortenet.jovo.length === 0) return tortenet;
  const jelen = tortenet.jovo[0];
  const jovo = tortenet.jovo.slice(1);
  const mult = tortenet.jelen === null ? tortenet.mult : [...tortenet.mult, tortenet.jelen];
  return { mult, jelen, jovo };
}
