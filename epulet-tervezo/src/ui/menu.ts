import { escapeCel } from "../bim/seta/seta";

/** A felső menüsáv. A tető, a glTF, a JSON és az IFC nem önálló gombsori társa. */
export const MENU_SAV = [
  { id: "fajl", cimke: "Fájl", tetelek: ["Alaprajz betöltése", "Export", "Import", "Lap letöltése", "IFC letöltése"] },
  { id: "szerkesztes", cimke: "Szerkesztés", tetelek: ["Visszavonás", "Újra", "Másolás", "Tükrözés"] },
  { id: "epites", cimke: "Építés", tetelek: ["Kijelölés", "Fal", "Nyílászáró", "Felület", "Lépcső", "Pillér", "Tengely", "Faljelöltek a rajzról"] },
  { id: "berendezes", cimke: "Berendezés", tetelek: ["Ágy", "Kanapé", "Szekrény", "Lámpa", "Asztal", "Szék", "Kád", "Sarokkád", "Fali WC", "Álló WC", "Zuhanyzó", "Fürdőszoba tároló", "Kézmosó", "Dupla kézmosó", "Csap", "Alsó szekrény", "Felső szekrény", "Álló kamraszekrény", "Konyhapult", "Mosogató", "Tűzhely", "Sütő", "Hűtő", "Mosogatógép", "Páraelszívó"] },
  { id: "szakag", cimke: "Szakág", tetelek: ["Villamos", "Gépészet"] },
  { id: "nezet", cimke: "Nézet", tetelek: ["Teljes képernyő", "Szint", "Rétegek", "3D", "Kóták", "Metszetvonal", "Bemutató", "Látványterv"] },
] as const;

export type MenuId = (typeof MENU_SAV)[number]["id"];

export type MenuEsemeny =
  | { tipus: "kattintas"; id: MenuId }
  | { tipus: "allas"; id: MenuId }
  | { tipus: "escape" }
  | { tipus: "tetel" };

/**
 * Az Escape először a sétát zárja, utána a fal gumivonalát dobja el.
 * Séta közben a gumivonal megmarad. Amíg a gumivonal él, a menü és a terv ablaka nyitva marad.
 * Gumivonal nélkül a menü zárható; a terv ettől még nyitva marad.
 */
export function escapeMuvelet(gumiAktiv: boolean, setaAktiv = false): "gumi" | "seta" | "menu" {
  const cel = escapeCel(setaAktiv, gumiAktiv);
  return cel === "tovabb" ? "menu" : cel;
}

/**
 * A menü nyitott állapota.
 * Az első kattintás nyit, a második ugyanarra zár.
 * Amíg egy menü nyitva van, a szomszéd feliratra állás azt nyitja, kattintás nélkül.
 * Az Escape és a tétel csak a menüt zárja: a terv nyitva marad, mérést nem töröl.
 * Nyitott gumivonalnál a hívó az Escape-et nem adja ennek a függvénynek.
 */
export function menuAllapot(nyitott: MenuId | null, esemeny: MenuEsemeny): MenuId | null {
  if (esemeny.tipus === "escape" || esemeny.tipus === "tetel") return null;
  if (esemeny.tipus === "allas") return nyitott == null ? null : esemeny.id;
  return nyitott === esemeny.id ? null : esemeny.id;
}

/** Export a Fájl menüben marad: JSON és glTF. Az IFC külön tétel, nem árazás. */
export const EXPORT_TETELEK = ["JSON", "glTF"] as const;

/** A fájlmenü további parancsai, nem a fő sáv gombjai. */
export const FAJL_TOVABBI = ["Minta", "Új modell", "Illesztés 1 mm"] as const;

/** Séta és bemutató közben. A lap menüsora ettől nem bővül. */
export const KEP_MENTES = "Kép mentése";

export const NYILASZARO_TETELEK = [
  { id: "ajto", cimke: "Ajtó" },
  { id: "ablak", cimke: "Ablak" },
] as const;

export const FELULET_TETELEK = [
  { id: "festes", cimke: "Festés" },
  { id: "burkolat", cimke: "Burkolat" },
] as const;

export const VILLAMOS_TETELEK = [
  { id: "DUGALJ", cimke: "Dugalj" },
  { id: "KAPCSZO", cimke: "Kapcsoló" },
  { id: "LAMPA", cimke: "Lámpa" },
  { id: "SZEKRENY", cimke: "Szekrény" },
  { id: "KOTODOBOZ", cimke: "Kötődoboz" },
] as const;

export const GEPESZET_TETELEK = [
  { id: "VIZ", cimke: "Víz" },
  { id: "LEFOLYO", cimke: "Lefolyó" },
  { id: "FUTES", cimke: "Fűtés" },
  { id: "SZELLOZES", cimke: "Szellőzés" },
] as const;
