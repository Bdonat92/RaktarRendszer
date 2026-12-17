import { describe, expect, it } from "vitest";
import { eszkozAnyagId, groupEszkozok, parseEszkozLista, thicknessMmOf, wallDisciplineOf, type EszkozSor } from "./eszkoz";

function row(partial: Partial<EszkozSor> & Pick<EszkozSor, "name">): EszkozSor {
  return {
    id: 1,
    category: "Gipszkartonszerelés",
    tipus: "",
    vastagsagMm: null,
    szerep: null,
    ...partial,
  };
}

describe("device thickness and discipline", () => {
  it("uses vastagsag_mm and does not read CW75 as millimetres", () => {
    const coded = row({ name: "CW75 profil", vastagsagMm: null });
    expect(thicknessMmOf(coded)).toBeNull();
    const stored = row({ name: "CW75 profil", vastagsagMm: 75, szerep: "FAL" });
    expect(thicknessMmOf(stored)).toBe(75);
    expect(wallDisciplineOf(stored)).toBe("SZARAZEPITES");
  });

  it("reads an explicit millimetre number from the name", () => {
    const named = row({
      name: "Válaszfal 100 mm",
      category: "Gipszkartonszerelés / Válaszfalak",
    });
    expect(thicknessMmOf(named)).toBe(100);
    expect(wallDisciplineOf(named)).toBe("SZARAZEPITES");
  });

  it("keeps masonry and leaves paint on the chosen tool", () => {
    expect(wallDisciplineOf(row({
      name: "Tégla falazat 300 mm",
      category: "Gipszkartonszerelés / Falazat",
    }))).toBe("FALAZAT");
    expect(thicknessMmOf(row({ name: "Tégla falazat 300 mm" }))).toBe(300);
    expect(wallDisciplineOf(row({
      name: "Fehér festék",
      category: "Gipszkartonszerelés / Festés",
    }))).toBeNull();
  });

  it("a választó a katalógus szakaszait adja", () => {
    const rows = [
      row({ id: 1, name: "Tégla fal", category: "Gipszkartonszerelés / Falazat" }),
      row({ id: 2, name: "Beltéri ajtó", category: "Gipszkartonszerelés / Falak" }),
      row({ id: 3, name: "Válaszfal", category: "Gipszkartonszerelés / Válaszfalak" }),
      row({ id: 4, name: "Konyhabútor", category: "Berendezés" }),
      row({ id: 5, name: "Csavar", category: "Rögzítés" }),
      row({ id: 6, name: "CW75 profil", category: "Gipszkartonszerelés" }),
    ];
    const groups = groupEszkozok(rows);
    const sections = groups.map((group) => group.section);
    expect(sections).toEqual(["Fal", "Nyílászáró", "Berendezés", "Egyéb"]);
    expect(sections.indexOf("Fal")).toBeLessThan(sections.indexOf("Berendezés"));
    expect(groups.find((group) => group.section === "Nyílászáró")?.items.map((item) => item.id)).toEqual([2]);
    expect(groups.find((group) => group.section === "Fal")?.items.map((item) => item.id)).toEqual([1, 3]);
    expect(groups.find((group) => group.section === "Egyéb")?.items.map((item) => item.name)).toEqual(["Csavar", "CW75 profil"]);
  });

  it("parses the catalog payload", () => {
    const rows = parseEszkozLista({
      eszkozok: [
        { id: 4, name: "CW75", category: "Gipszkartonszerelés / Válaszfalak", tipus: "szerelt", vastagsagMm: null, szerep: "FAL" },
      ],
    });
    expect(rows).toHaveLength(1);
    expect(rows[0].id).toBe(4);
    expect(rows[0].szerep).toBe("FAL");
    expect(rows[0].rajzszine).toBeUndefined();
  });

  it("a rajzszínt csak akkor olvassa, ha a válasz adja", () => {
    const nelkul = parseEszkozLista({
      eszkozok: [{ id: 1, name: "Fehér festék", category: "Gipszkartonszerelés / Festés", tipus: "" }],
    });
    expect(nelkul[0].rajzszine).toBeUndefined();
    const szinnel = parseEszkozLista({
      eszkozok: [{ id: 2, name: "Festék", category: "Gipszkartonszerelés / Festés", tipus: "", rajzszine: "#336699" }],
    });
    expect(szinnel[0].rajzszine).toBe(0x336699);
  });

  it("a termék negatív katalógus-id-je megmarad, az anyagkép az eszközé", () => {
    const rows = parseEszkozLista({
      eszkozok: [
        { id: 8, name: "Padlóburkolat", category: "Gipszkartonszerelés", tipus: "" },
        {
          id: -4626,
          name: "MARAZZI TREVERKLOOK HONEY burkolat",
          category: "Burkolási anyagok / Hideg burkolati lapok",
          tipus: "",
          szerep: "burkolat",
          termekId: 4626,
        },
      ],
    });
    expect(rows.map((item) => item.id)).toEqual([8, -4626]);
    expect(rows[1].termekId).toBe(4626);
    expect(rows[0].termekId).toBeUndefined();
    expect(eszkozAnyagId(8)).toBe(true);
    expect(eszkozAnyagId(-4626)).toBe(false);
    expect(eszkozAnyagId(4626)).toBe(true);
  });
});
