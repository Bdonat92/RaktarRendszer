/**
 * A látványterv felülete: a séta három képe és a szöveg egy kérés.
 * A böngésző kulcsot nem küld. A modell, a quantityLines és a történet nem íródik.
 * A tartó mondat a latvanySzoveg első mondata, itt nem ismétlődik.
 */
import { latvanyCsomag, latvanySzoveg, type LatvanyKeres } from "../bim/latvany";
import type { BuildingModel } from "../model/types";

export const LATVANY_VEGPONT = "/api/latvany";

export const LATVANY_NINCS_SETA = "Előbb lépj be a helyiségbe.";

export const LATVANY_FELIRAT = "Látvány, nem a terv.";

export const LATVANY_NEM_KESZULT = "A látvány nem készült el.";

export const LATVANY_STILUS_CIMKE = {
  modern: "modern",
  hagyomanyos: "hagyományos",
  meleg: "meleg",
} as const;

export const LATVANY_NAPSZAK_CIMKE = {
  reggel: "reggel",
  del: "dél",
  alkony: "alkony",
} as const;

export const LATVANY_KORNYEZET_CIMKE = {
  udvar: "udvar",
  kert: "kert",
  utca: "utca",
} as const;

export interface LatvanyFeluletBemenet {
  /** Séta nélkül a függvény nullát ad, kéréstest nem készül. */
  seta: boolean;
  stilus?: string | null;
  napszak?: string | null;
  kornyezet?: string | null;
  eszkozNevek?: readonly string[] | null;
  szin?: string;
  melyseg?: string;
  el?: string;
}

/**
 * A Java POST teste. Séta nélkül null.
 * Sétával a latvanyCsomag négy mezője: szin, melyseg, el, szoveg. Kulcs nincs benne.
 */
export function latvanyKerest(bemenet: LatvanyFeluletBemenet | null | undefined): LatvanyKeres | null {
  if (!bemenet?.seta) return null;
  const szoveg = latvanySzoveg({
    stilus: bemenet.stilus,
    napszak: bemenet.napszak,
    kornyezet: bemenet.kornyezet,
    eszkozNevek: bemenet.eszkozNevek,
  });
  return latvanyCsomag({
    szin: bemenet.szin ?? "",
    melyseg: bemenet.melyseg ?? "",
    el: bemenet.el ?? "",
    szoveg,
  });
}

/** A hiba JSON message mezője. Üres vagy hiányzó mező: null, a hívó a kész mondatot írja. */
export function latvanyUzenet(body: unknown): string | null {
  if (!body || typeof body !== "object") return null;
  const message = (body as { message?: unknown }).message;
  if (typeof message !== "string") return null;
  const szoveg = message.trim();
  return szoveg || null;
}

/**
 * A házra lerakott eszközök nevei. A katalógusnév az eszkozId-ből jön.
 * Üres azonosító kimarad. A modell nem változik.
 */
export function lerakottEszkozNevek(
  model: BuildingModel,
  katalogus: Readonly<Record<number, string>>,
): string[] {
  const nevek: string[] = [];
  const latott = new Set<string>();
  const hozzad = (nev: string | null | undefined) => {
    if (typeof nev !== "string") return;
    const tiszta = nev.trim();
    if (!tiszta || latott.has(tiszta)) return;
    latott.add(tiszta);
    nevek.push(tiszta);
  };
  const idbol = (id: number | null | undefined) => hozzad(nevAzIdbol(id, katalogus));

  for (const wall of model.walls) idbol(wall.eszkozId);
  for (const opening of model.openings) idbol(opening.eszkozId);
  for (const surface of model.surfaces) idbol(surface.eszkozId);
  for (const device of model.electrical) idbol(device.eszkozId);
  for (const route of model.routes) idbol(route.eszkozId);
  for (const roof of model.roofs ?? []) idbol(roof.eszkozId);
  for (const butor of model.butorok ?? []) hozzad(nevAzIdbol(butor.eszkozId, katalogus) ?? butor.name);
  for (const item of model.szerelvenyek ?? []) hozzad(nevAzIdbol(item.eszkozId, katalogus) ?? item.name);
  for (const sor of model.fodemRetegek ?? []) {
    for (const reteg of sor.retegek) hozzad(nevAzIdbol(reteg.eszkozId, katalogus) ?? reteg.nev);
  }
  for (const kiosztas of model.helyisegKiosztas ?? []) {
    idbol(kiosztas.falFestekId);
    idbol(kiosztas.mennyezetFestekId);
    idbol(kiosztas.padloBurkolatId);
  }
  return nevek;
}

function nevAzIdbol(id: number | null | undefined, katalogus: Readonly<Record<number, string>>): string | null {
  if (typeof id !== "number" || !Number.isFinite(id)) return null;
  const nev = katalogus[id];
  if (typeof nev !== "string") return null;
  const tiszta = nev.trim();
  return tiszta || null;
}
