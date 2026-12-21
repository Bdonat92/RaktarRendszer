import { describe, expect, it } from "vitest";
import { EXPORT_TETELEK, FAJL_TOVABBI, MENU_SAV, escapeMuvelet, menuAllapot } from "./menu";

describe("menüsáv", () => {
  it("a fő sáv a kért magyar menüket adja", () => {
    expect(MENU_SAV.map((menu) => menu.cimke)).toEqual(["Fájl", "Szerkesztés", "Építés", "Berendezés", "Szakág", "Nézet"]);
    expect(MENU_SAV.map((menu) => [...menu.tetelek])).toEqual([
      ["Alaprajz betöltése", "Export", "Import", "Lap letöltése", "IFC letöltése"],
      ["Visszavonás", "Újra", "Másolás", "Tükrözés"],
      ["Kijelölés", "Fal", "Nyílászáró", "Felület", "Lépcső", "Pillér", "Tengely", "Faljelöltek a rajzról"],
      ["Ágy", "Kanapé", "Szekrény", "Lámpa", "Asztal", "Szék", "Kád", "Sarokkád", "Fali WC", "Álló WC", "Zuhanyzó", "Fürdőszoba tároló", "Kézmosó", "Dupla kézmosó", "Csap", "Alsó szekrény", "Felső szekrény", "Álló kamraszekrény", "Konyhapult", "Mosogató", "Tűzhely", "Sütő", "Hűtő", "Mosogatógép", "Páraelszívó"],
      ["Villamos", "Gépészet"],
      ["Teljes képernyő", "Szint", "Rétegek", "3D", "Kóták", "Metszetvonal", "Bemutató", "Látványterv"],
    ]);
  });

  it("a tető, a glTF és a JSON nem a fő sáv társgombja", () => {
    const fosav = MENU_SAV.flatMap((menu) => [menu.cimke, ...menu.tetelek]).join(" ");
    expect(fosav).not.toMatch(/Falazott|Szárazépítés|glTF|JSON|Lapostető|Nyeregtető/);
    expect(EXPORT_TETELEK).toEqual(["JSON", "glTF"]);
    expect(FAJL_TOVABBI).toEqual(["Minta", "Új modell", "Illesztés 1 mm"]);
  });

  it("nyitott menünél a szomszéd feliratra állás a másik menüt nyitja", () => {
    expect(menuAllapot(null, { tipus: "allas", id: "szerkesztes" })).toBeNull();
    const nyitva = menuAllapot(null, { tipus: "kattintas", id: "fajl" });
    expect(nyitva).toBe("fajl");
    expect(menuAllapot(nyitva, { tipus: "allas", id: "szerkesztes" })).toBe("szerkesztes");
    expect(menuAllapot("szerkesztes", { tipus: "allas", id: "epites" })).toBe("epites");
    expect(menuAllapot("epites", { tipus: "kattintas", id: "epites" })).toBeNull();
  });

  it("az Escape nyitott menüt bezár", () => {
    expect(menuAllapot("nezet", { tipus: "escape" })).toBeNull();
    expect(menuAllapot("fajl", { tipus: "tetel" })).toBeNull();
    expect(menuAllapot(null, { tipus: "escape" })).toBeNull();
  });

  it("gumivonalnál az Escape a menüt nem zárja", () => {
    expect(escapeMuvelet(true)).toBe("gumi");
    expect(escapeMuvelet(false)).toBe("menu");
    expect(menuAllapot("epites", { tipus: "escape" })).toBeNull();
  });

  it("séta közben az Escape a menüt és a gumivonalat nem eszi meg", () => {
    expect(escapeMuvelet(false, true)).toBe("seta");
    expect(escapeMuvelet(true, true)).toBe("seta");
    expect(escapeMuvelet(true, false)).toBe("gumi");
  });
});
