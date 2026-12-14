import { describe, expect, it } from "vitest";
import { parseEszkozLista, thicknessMmOf, wallDisciplineOf, type EszkozSor } from "./eszkoz";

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

  it("parses the catalog payload", () => {
    const rows = parseEszkozLista({
      eszkozok: [
        { id: 4, name: "CW75", category: "Gipszkartonszerelés / Válaszfalak", tipus: "szerelt", vastagsagMm: null, szerep: "FAL" },
      ],
    });
    expect(rows).toHaveLength(1);
    expect(rows[0].id).toBe(4);
    expect(rows[0].szerep).toBe("FAL");
  });
});
