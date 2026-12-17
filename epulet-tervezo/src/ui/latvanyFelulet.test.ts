import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { buildingDocument } from "../model/io";
import { quantities } from "../model/quantities";
import { sampleModel } from "../model/sample";
import { kozosPillanat, lepes, uresTortenet } from "./tortenet";
import { MENU_SAV } from "./menu";
import { latvanyKerest, latvanyUzenet, lerakottEszkozNevek } from "./latvanyFelulet";

const TARTO =
  "A fal, az ablak, az ajtó, a tető és a helyiség kontúrja maradjon a képen ott, ahol a szín- és a mélységkép mutatja.";

function png(szelesseg: number, magassag: number, jel = "AAAA"): string {
  const bytes = new Uint8Array(24);
  bytes.set([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a], 0);
  bytes[11] = 13;
  bytes.set([0x49, 0x48, 0x44, 0x52], 12);
  bytes[16] = (szelesseg >>> 24) & 255;
  bytes[17] = (szelesseg >>> 16) & 255;
  bytes[18] = (szelesseg >>> 8) & 255;
  bytes[19] = szelesseg & 255;
  bytes[20] = (magassag >>> 24) & 255;
  bytes[21] = (magassag >>> 16) & 255;
  bytes[22] = (magassag >>> 8) & 255;
  bytes[23] = magassag & 255;
  let bin = "";
  for (const byte of bytes) bin += String.fromCharCode(byte);
  return `data:image/png;base64,${btoa(bin)}${jel}`;
}

describe("látványterv felület", () => {
  it("a menü tétele Látványterv", () => {
    const nezet = MENU_SAV.find((menu) => menu.id === "nezet");
    expect(nezet?.tetelek).toContain("Látványterv");
    expect(nezet?.tetelek.at(-1)).toBe("Látványterv");
  });

  it("séta nélkül nem készül kéréstest", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    const sorok = quantities(model);
    const hossza = buildingDocument(model, { r1: "Nappali" }, sorok).quantityLines.length;
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, { r1: "Nappali" }));
    const tortenetElotte = JSON.stringify(tortenet);

    expect(latvanyKerest({
      seta: false,
      stilus: "meleg",
      eszkozNevek: ["Fehér diszperziós festék"],
      szin: "nem-png",
      melyseg: "",
      el: "",
    })).toBeNull();

    expect(JSON.stringify(model)).toBe(elotte);
    expect(JSON.stringify(tortenet)).toBe(tortenetElotte);
    expect(quantities(model)).toEqual(sorok);
    expect(buildingDocument(model, { r1: "Nappali" }, quantities(model)).quantityLines).toHaveLength(hossza);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
  });

  it("a kérés a latvanyCsomag négy mezője, kulcs nélkül", () => {
    const model = sampleModel();
    model.walls = model.walls.map((wall, index) => (index === 0 ? { ...wall, eszkozId: 11 } : wall));
    model.surfaces = model.surfaces.map((surface) => (
      surface.id === "s1" ? { ...surface, eszkozId: 42 } : surface
    ));
    const elotte = JSON.stringify(model);
    const nevekMap = { r1: "Nappali" };
    const sorok = quantities(model);
    const hossza = buildingDocument(model, nevekMap, sorok).quantityLines.length;
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, nevekMap));
    const tortenetElotte = JSON.stringify(tortenet);
    const nevek = lerakottEszkozNevek(model, {
      11: "Falazat 300 mm",
      42: "Fehér diszperziós festék 35,91 m²",
    });
    const szin = png(128, 96, "AAAA");
    const melyseg = png(128, 96, "BBBB");
    const el = png(128, 96, "CCCC");

    const keres = latvanyKerest({
      seta: true,
      stilus: "meleg",
      napszak: "reggel",
      kornyezet: "kert",
      eszkozNevek: nevek,
      szin,
      melyseg,
      el,
    });

    expect(nevek).toEqual(["Falazat 300 mm", "Fehér diszperziós festék 35,91 m²"]);
    expect(keres).not.toBeNull();
    if (!keres) return;
    expect(Object.keys(keres)).toEqual(["szin", "melyseg", "el", "szoveg"]);
    expect(keres.szin).toBe(szin);
    expect(keres.melyseg).toBe(melyseg);
    expect(keres.el).toBe(el);
    expect(keres.szoveg.startsWith(TARTO)).toBe(true);
    expect(keres.szoveg).toContain("A stílus meleg, a napszak reggel, a környezet kert.");
    expect(keres.szoveg).toContain("Az anyag: Falazat, Fehér diszperziós festék.");
    expect(keres.szoveg).not.toMatch(/35|300|m²|\bmm\b/);
    expect(keres).not.toHaveProperty("kulcs");
    const json = JSON.parse(JSON.stringify(keres)) as Record<string, unknown>;
    expect(Object.keys(json).sort()).toEqual(["el", "melyseg", "szin", "szoveg"]);
    expect(json.kulcs).toBeUndefined();
    expect(json.modell).toBeUndefined();
    expect(json.quantityLines).toBeUndefined();

    expect(JSON.stringify(model)).toBe(elotte);
    expect(JSON.stringify(tortenet)).toBe(tortenetElotte);
    expect(quantities(model)).toEqual(sorok);
    expect(buildingDocument(model, nevekMap, quantities(model)).quantityLines).toHaveLength(hossza);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
  });

  it("a hiba JSON message mezője megy a státuszba", () => {
    expect(latvanyUzenet({ message: "Nincs látványterv-kulcs." })).toBe("Nincs látványterv-kulcs.");
    expect(latvanyUzenet({ message: "A látvány nem készült el." })).toBe("A látvány nem készült el.");
    expect(latvanyUzenet({ message: "  A látvány nem készült el.  " })).toBe("A látvány nem készült el.");
    expect(latvanyUzenet({ kulcs: "titok" })).toBeNull();
    expect(latvanyUzenet(null)).toBeNull();
  });
});
