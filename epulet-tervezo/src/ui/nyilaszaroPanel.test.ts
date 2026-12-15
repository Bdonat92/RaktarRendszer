import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { emptyModel } from "../model/mutate";
import { sampleModel } from "../model/sample";
import { MENU_SAV } from "./menu";
import { jeloltElfogadas } from "./lapNezet";
import { nyilaszaroPanelSorok } from "./nyilaszaroPanel";

describe("nyílászáró panel", () => {
  it("a 4×3 m minta ajtaja A1, a fal 35.91 m2 marad", () => {
    const minta = sampleModel();
    expect(nyilaszaroPanelSorok(minta.openings)).toEqual([
      {
        jel: "A1",
        kind: "AJTO",
        widthMm: 900,
        heightMm: 2100,
        sillMm: 0,
        db: 1,
        label: "Ajtó 900×2100",
      },
    ]);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(minta.butorok).toBeUndefined();
    expect(nyilaszaroPanelSorok(emptyModel().openings)).toEqual([]);
  });

  it("a lerakott ajtó és ablak jele A1 és AB1, a bemenet változatlan", () => {
    const nyilasok = [
      { id: "ab", kind: "ABLAK" as const, widthMm: 1200, heightMm: 1500, sillMm: 900 },
      { id: "a2", kind: "AJTO" as const, widthMm: 900, heightMm: 2100, sillMm: 0 },
      { id: "a1", kind: "AJTO" as const, widthMm: 900, heightMm: 2100, sillMm: 0 },
    ];
    const masolat = nyilasok.map((item) => ({ ...item }));

    expect(nyilaszaroPanelSorok(nyilasok)).toEqual([
      {
        jel: "A1",
        kind: "AJTO",
        widthMm: 900,
        heightMm: 2100,
        sillMm: 0,
        db: 2,
        label: "Ajtó 900×2100",
      },
      {
        jel: "AB1",
        kind: "ABLAK",
        widthMm: 1200,
        heightMm: 1500,
        sillMm: 900,
        db: 1,
        label: "Ablak 1200×1500, parapet 900",
      },
    ]);
    expect(nyilasok).toEqual(masolat);
  });

  it("a menüsáv és a faljelölt elfogadása a helyén marad", () => {
    expect(MENU_SAV.map((menu) => menu.cimke)).toEqual(["Fájl", "Szerkesztés", "Építés", "Berendezés", "Szakág", "Nézet"]);
    expect(MENU_SAV.find((menu) => menu.id === "nezet")?.tetelek).toContain("Kóták");
    expect(MENU_SAV.flatMap((menu) => [...menu.tetelek])).not.toContain("Nyílászárók");
    expect(jeloltElfogadas(true, true)).toBe("fal");
  });
});
