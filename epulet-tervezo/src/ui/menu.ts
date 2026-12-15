/** A felső menüsáv. A tető, a glTF és a JSON nem önálló gombsori társa. */
export const MENU_SAV = [
  { id: "fajl", cimke: "Fájl", tetelek: ["Alaprajz betöltése", "Export", "Import", "Lap letöltése"] },
  { id: "szerkesztes", cimke: "Szerkesztés", tetelek: ["Visszavonás", "Újra"] },
  { id: "epites", cimke: "Építés", tetelek: ["Kijelölés", "Fal", "Nyílászáró", "Felület", "Lépcső", "Pillér", "Faljelöltek a rajzról"] },
  { id: "berendezes", cimke: "Berendezés", tetelek: ["Ágy", "Kanapé", "Szekrény", "Lámpa", "Asztal", "Szék"] },
  { id: "szakag", cimke: "Szakág", tetelek: ["Villamos", "Gépészet"] },
  { id: "nezet", cimke: "Nézet", tetelek: ["Teljes képernyő", "Szint", "Rétegek", "3D", "Kóták"] },
] as const;

export type MenuId = (typeof MENU_SAV)[number]["id"];

/** Export a Fájl menüben marad: JSON és glTF. */
export const EXPORT_TETELEK = ["JSON", "glTF"] as const;

/** A fájlmenü további parancsai, nem a fő sáv gombjai. */
export const FAJL_TOVABBI = ["Minta", "Új modell", "Illesztés 1 mm"] as const;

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
] as const;

export const GEPESZET_TETELEK = [
  { id: "VIZ", cimke: "Víz" },
  { id: "LEFOLYO", cimke: "Lefolyó" },
  { id: "FUTES", cimke: "Fűtés" },
  { id: "SZELLOZES", cimke: "Szellőzés" },
] as const;
