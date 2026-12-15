import { describe, expect, it } from "vitest";
import { EXPORT_TETELEK, FAJL_TOVABBI, MENU_SAV } from "./menu";

describe("menüsáv", () => {
  it("a fő sáv a kért magyar menüket adja", () => {
    expect(MENU_SAV.map((menu) => menu.cimke)).toEqual(["Fájl", "Szerkesztés", "Építés", "Berendezés", "Szakág", "Nézet"]);
    expect(MENU_SAV.map((menu) => [...menu.tetelek])).toEqual([
      ["Alaprajz betöltése", "Export", "Import", "Lap letöltése"],
      ["Visszavonás", "Újra"],
      ["Kijelölés", "Fal", "Nyílászáró", "Felület", "Lépcső", "Pillér", "Faljelöltek a rajzról"],
      ["Ágy", "Kanapé", "Szekrény", "Lámpa", "Asztal", "Szék"],
      ["Villamos", "Gépészet"],
      ["Teljes képernyő", "Szint", "Rétegek", "3D", "Kóták"],
    ]);
  });

  it("a tető, a glTF és a JSON nem a fő sáv társgombja", () => {
    const fosav = MENU_SAV.flatMap((menu) => [menu.cimke, ...menu.tetelek]).join(" ");
    expect(fosav).not.toMatch(/Falazott|Szárazépítés|glTF|JSON|Lapostető|Nyeregtető/);
    expect(EXPORT_TETELEK).toEqual(["JSON", "glTF"]);
    expect(FAJL_TOVABBI).toEqual(["Minta", "Új modell", "Illesztés 1 mm"]);
  });
});
