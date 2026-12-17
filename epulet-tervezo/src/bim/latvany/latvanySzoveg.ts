/**
 * A látványkérés szövege a FLUX.2 Max felé.
 * A modell, a quantityLines és a történet nem íródik.
 * A szöveg nem ír mennyiséget: a kapott eszköznévből a mérték kimarad.
 */

export const LATVANY_TARTO_MONDAT =
  "A fal, az ablak, az ajtó, a tető és a helyiség kontúrja maradjon a képen ott, ahol a szín- és a mélységkép mutatja.";

export const LATVANY_KULSO_MONDAT =
  "A kert, a napszak, a növény és a dekoráció csak a házon kívül változhat.";

export const LATVANY_STILUSOK = ["modern", "hagyomanyos", "meleg"] as const;
export const LATVANY_NAPSZAKOK = ["reggel", "del", "alkony"] as const;
export const LATVANY_KORNYEZETEK = ["udvar", "kert", "utca"] as const;

export type LatvanyStilus = (typeof LATVANY_STILUSOK)[number];
export type LatvanyNapszak = (typeof LATVANY_NAPSZAKOK)[number];
export type LatvanyKornyezet = (typeof LATVANY_KORNYEZETEK)[number];

export interface LatvanySzovegBemenet {
  stilus?: string | null;
  napszak?: string | null;
  kornyezet?: string | null;
  /**
   * A házon lévő eszköznevek: festék, burkolat, fal.
   * Üres vagy hiányzó lista: nincs anyagmondat.
   */
  eszkozNevek?: readonly string[] | null;
}

const STILUS_SZOVEG = new Map<LatvanyStilus, string>([
  ["modern", "modern"],
  ["hagyomanyos", "hagyományos"],
  ["meleg", "meleg"],
]);

const NAPSZAK_SZOVEG = new Map<LatvanyNapszak, string>([
  ["reggel", "reggel"],
  ["del", "dél"],
  ["alkony", "alkony"],
]);

const KORNYEZET_SZOVEG = new Map<LatvanyKornyezet, string>([
  ["udvar", "udvar"],
  ["kert", "kert"],
  ["utca", "utca"],
]);

/** Üres, ismeretlen vagy hiányzó érték: modern, dél, udvar. A tartó mondat ettől az első. */
export function latvanySzoveg(bemenet?: LatvanySzovegBemenet | null): string {
  const stilus = STILUS_SZOVEG.get(valaszt(bemenet?.stilus, LATVANY_STILUSOK, "modern")) ?? "modern";
  const napszak = NAPSZAK_SZOVEG.get(valaszt(bemenet?.napszak, LATVANY_NAPSZAKOK, "del")) ?? "dél";
  const kornyezet = KORNYEZET_SZOVEG.get(valaszt(bemenet?.kornyezet, LATVANY_KORNYEZETEK, "udvar")) ?? "udvar";
  const mondatok = [
    LATVANY_TARTO_MONDAT,
    LATVANY_KULSO_MONDAT,
    `A stílus ${stilus}, a napszak ${napszak}, a környezet ${kornyezet}.`,
  ];
  const anyag = anyagMondat(bemenet?.eszkozNevek);
  if (anyag) mondatok.push(anyag);
  return mondatok.join(" ");
}

function valaszt<T extends string>(ertek: string | null | undefined, lista: readonly T[], alap: T): T {
  const kulcs = fold(ertek);
  return lista.find((item) => item === kulcs) ?? alap;
}

function anyagMondat(nevek: readonly string[] | null | undefined): string | null {
  if (!nevek || nevek.length === 0) return null;
  const tiszta: string[] = [];
  const latott = new Set<string>();
  for (const nyers of nevek) {
    if (typeof nyers !== "string") continue;
    const nev = mennyisegNelkul(nyers);
    if (!nev || latott.has(nev)) continue;
    latott.add(nev);
    tiszta.push(nev);
  }
  if (tiszta.length === 0) return null;
  return `Az anyag: ${tiszta.join(", ")}.`;
}

/** A név marad, a kiírt mérték (m², mm, db) nem kerül a kérésbe. */
function mennyisegNelkul(nev: string): string {
  return nev
    .replace(/\d+(?:[.,]\d+)?\s*(?:m²|m³|m2|m3|mm|cm|fm|db)(?![a-z0-9])/gi, " ")
    .replace(/\d+(?:[.,]\d+)?\s*(?:négyzetméter(?:ek)?|darab)\b/gi, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function fold(value: string | null | undefined): string {
  if (typeof value !== "string") return "";
  return value
    .trim()
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "");
}
