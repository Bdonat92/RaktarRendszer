import { describe, expect, it } from "vitest";
import { groupDevices, type KatalogusEszkoz } from "./katalogus";

function row(id: number, nev: string, kategoria: string): KatalogusEszkoz {
  return { id, nev, kategoria };
}

describe("groupDevices", () => {
  it("groups catalog rows into the menu sections", () => {
    const list = [
      row(1, "Gipszkarton lap", "Gipszkartonszerelés"),
      row(2, "CW75 profil", "Gipszkartonszerelés / Válaszfalak"),
      row(3, "Tégla fal", "Gipszkartonszerelés / Falazat"),
      row(4, "Beltéri ajtó", "Gipszkartonszerelés / Falak"),
      row(5, "Műanyag ablak", "Nyílászáró"),
      row(6, "Fehér festék", "Gipszkartonszerelés / Festés"),
      row(7, "Csempe burkolat", "Felület / Burkolás"),
      row(8, "Mennyezeti lámpa", "Villamos"),
      row(9, "Moduláris dugalj", "Villanyszerelés / Elosztószekrény"),
      row(10, "Vízvezeték", "Gépészet / Víz"),
      row(11, "Konyhai berendezés", "Berendezés"),
      row(12, "CW75 profil", "Gipszkartonszerelés"),
      row(13, "Ismeretlen csavar", "Rögzítés"),
    ];

    const groups = groupDevices(list);

    expect(groups.map((group) => group.section)).toEqual([
      "Fal",
      "Nyílászáró",
      "Felület",
      "Villamos",
      "Gépészet",
      "Berendezés",
      "Egyéb",
    ]);
    expect(groups.map((group) => group.items.map((item) => item.id))).toEqual([
      [1, 2, 3],
      [4, 5],
      [6, 7],
      [8, 9],
      [10],
      [11],
      [12, 13],
    ]);
    expect(groups[0].items[0]).toBe(list[0]);
  });

  it("puts a lamp, a socket and a switch in Villamos before the wall section", () => {
    const list = [
      row(1, "Fali lámpa", "Falak / beltéri"),
      row(2, "Dugalj", "Falazat"),
      row(3, "Kapcsoló", "Falak"),
    ];
    expect(groupDevices(list)).toEqual([{ section: "Villamos", items: list }]);
  });

  it("puts a cable in Villamos and leaves the water pipe in Gépészet", () => {
    const list = [
      row(1, "NYM-J 3x1,5 kábel", "Villanyszerelés"),
      row(2, "Vízvezeték", "Gépészet / Víz"),
    ];
    expect(groupDevices(list).map((group) => [group.section, group.items.map((item) => item.id)])).toEqual([
      ["Villamos", [1]],
      ["Gépészet", [2]],
    ]);
  });

  it("keeps an unknown row in Egyéb and does not treat the catalog root as a wall", () => {
    const list = [row(1, "CW75 profil", "Gipszkartonszerelés")];
    expect(groupDevices(list)).toEqual([{ section: "Egyéb", items: list }]);
    expect(groupDevices([])).toEqual([]);
  });
});
