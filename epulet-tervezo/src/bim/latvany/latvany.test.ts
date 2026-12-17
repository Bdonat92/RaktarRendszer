import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { buildingDocument } from "../../model/io";
import { quantities } from "../../model/quantities";
import { sampleModel } from "../../model/sample";
import { kozosPillanat, lepes, uresTortenet } from "../../ui/tortenet";
import { LATVANY_CSOMAG_HIBA, LATVANY_MAX_PX, LATVANY_MIN_PX, latvanyCsomag } from "./latvanyCsomag";
import { latvanySzoveg } from "./latvanySzoveg";

const TARTO =
  "A fal, az ablak, az ajtó, a tető és a helyiség kontúrja maradjon a képen ott, ahol a szín- és a mélységkép mutatja.";

const KULSO =
  "A kert, a napszak, a növény és a dekoráció csak a házon kívül változhat.";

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

function azonosCsomag(szelesseg: number, magassag: number, szoveg = latvanySzoveg()) {
  return latvanyCsomag({
    szin: png(szelesseg, magassag, "AAAA"),
    melyseg: png(szelesseg, magassag, "BBBB"),
    el: png(szelesseg, magassag, "CCCC"),
    szoveg,
  });
}

describe("látvány szöveg", () => {
  it("üres stílusnál is a tartó mondat az első, utána a házon kívüli változás", () => {
    for (const stilus of ["", "   ", null, undefined, "barokk"] as const) {
      const szoveg = latvanySzoveg({ stilus, napszak: "", kornyezet: "ismeretlen" });
      expect(szoveg.startsWith(TARTO)).toBe(true);
      expect(szoveg.indexOf(TARTO)).toBe(0);
      expect(szoveg.indexOf(KULSO)).toBe(TARTO.length + 1);
      expect(szoveg).toContain("A stílus modern, a napszak dél, a környezet udvar.");
    }
    expect(latvanySzoveg().startsWith(TARTO)).toBe(true);
    expect(latvanySzoveg(null).startsWith(TARTO)).toBe(true);
  });

  it("az ismert érték megmarad, az üres stílus modern, a hangsúlyos alak is érvényes", () => {
    expect(latvanySzoveg({ stilus: "", napszak: "alkony", kornyezet: "utca" })).toContain(
      "A stílus modern, a napszak alkony, a környezet utca.",
    );
    expect(latvanySzoveg({ stilus: "hagyományos", napszak: "dél", kornyezet: "Kert" })).toContain(
      "A stílus hagyományos, a napszak dél, a környezet kert.",
    );
    expect(latvanySzoveg({ stilus: "meleg", napszak: "reggel", kornyezet: "udvar" })).toContain(
      "A stílus meleg, a napszak reggel, a környezet udvar.",
    );
  });

  it("üres eszközlista mellett nincs anyagmondat, a nevek mennyiség nélkül kerülnek be", () => {
    const ures = latvanySzoveg({ stilus: "", eszkozNevek: [] });
    expect(ures.startsWith(TARTO)).toBe(true);
    expect(ures).not.toContain("Az anyag");

    const csakMertek = latvanySzoveg({ eszkozNevek: ["35,91 m²", "  ", "1 db"] });
    expect(csakMertek.startsWith(TARTO)).toBe(true);
    expect(csakMertek).not.toContain("Az anyag");

    const szoveg = latvanySzoveg({
      eszkozNevek: [
        "Fehér diszperziós festék 35,91 m²",
        "Csempe burkolat 12.00 m2",
        "Falazat 300 mm",
        "Falazat 300 mm",
      ],
    });
    expect(szoveg.startsWith(TARTO)).toBe(true);
    expect(szoveg.indexOf("Az anyag:")).toBeGreaterThan(szoveg.indexOf("A stílus"));
    expect(szoveg).toContain("Az anyag: Fehér diszperziós festék, Csempe burkolat, Falazat.");
    expect(szoveg).not.toMatch(/35|12[.,]00|300|m²|m2|\bmm\b|\bdb\b/);
  });
});

describe("látvány csomag", () => {
  it("a három kép mérete egyezik, a kérésben nincs kulcs, a kép szövegét nem cseréli ki", () => {
    expect(LATVANY_MIN_PX).toBe(64);
    expect(LATVANY_MAX_PX).toBe(2048);
    const szoveg = latvanySzoveg({ stilus: "modern", eszkozNevek: ["Fehér festék"] });
    const szin = png(128, 96, "AAAA");
    const melyseg = png(128, 96, "BBBB");
    const el = png(128, 96, "CCCC");
    const bemenet = { szin, melyseg, el, szoveg, kulcs: "titok" };
    const keres = latvanyCsomag(bemenet);

    expect(keres.szin).toBe(szin);
    expect(keres.melyseg).toBe(melyseg);
    expect(keres.el).toBe(el);
    expect(keres.szoveg).toBe(szoveg);
    expect(keres.szin.startsWith("data:image/png")).toBe(true);
    expect(keres.melyseg.startsWith("data:image/png")).toBe(true);
    expect(keres.el.startsWith("data:image/png")).toBe(true);
    expect(Object.keys(keres)).toEqual(["szin", "melyseg", "el", "szoveg"]);
    expect(keres).not.toHaveProperty("kulcs");
    const json = JSON.parse(JSON.stringify(keres)) as Record<string, unknown>;
    expect(Object.keys(json).sort()).toEqual(["el", "melyseg", "szin", "szoveg"]);
    expect(json.kulcs).toBeUndefined();
    expect(bemenet.szin).toBe(szin);
    expect(bemenet.kulcs).toBe("titok");

    expect(azonosCsomag(64, 64).szin).toBe(png(64, 64, "AAAA"));
    expect(azonosCsomag(2048, 128).el).toBe(png(2048, 128, "CCCC"));
  });

  it("hibás méret a magyar hiba", () => {
    expect(() => azonosCsomag(63, 63)).toThrow(LATVANY_CSOMAG_HIBA);
    expect(() => azonosCsomag(2049, 2049)).toThrow("A látvány képcsomagja nem teljes.");
    expect(() => azonosCsomag(64, 63)).toThrow(LATVANY_CSOMAG_HIBA);
    expect(() => azonosCsomag(32, 128)).toThrow(LATVANY_CSOMAG_HIBA);
    const szoveg = latvanySzoveg();
    expect(() => latvanyCsomag({
      szin: png(128, 128),
      melyseg: png(128, 64),
      el: png(128, 128),
      szoveg,
    })).toThrow("A látvány képcsomagja nem teljes.");
    expect(() => latvanyCsomag({
      szin: "data:image/jpeg;base64,AAAA",
      melyseg: png(64, 64),
      el: png(64, 64),
      szoveg,
    })).toThrow(LATVANY_CSOMAG_HIBA);
    expect(() => latvanyCsomag({
      szin: png(64, 64),
      melyseg: "",
      el: png(64, 64),
      szoveg,
    })).toThrow(LATVANY_CSOMAG_HIBA);
  });
});

describe("látvány és a 4×3 m mennyiség", () => {
  it("a 35,91 m² és a quantityLines megmarad, a szöveg nem ír mennyiséget", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    const sorok = quantities(model);
    const nevek = { r1: "Nappali" };
    const hossza = buildingDocument(model, nevek, sorok).quantityLines.length;
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, nevek));
    const tortenetElotte = JSON.stringify(tortenet);
    const szoveg = latvanySzoveg({
      stilus: "",
      eszkozNevek: ["Fehér diszperziós festék", "Csempe burkolat", "Falazat"],
    });
    const csomag = latvanyCsomag({
      szin: png(64, 64, "AAAA"),
      melyseg: png(64, 64, "BBBB"),
      el: png(64, 64, "CCCC"),
      szoveg,
    });

    expect(szoveg.startsWith(TARTO)).toBe(true);
    expect(csomag.szoveg).not.toMatch(/35[.,]91|m²|m2/);
    expect(csomag).not.toHaveProperty("kulcs");
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    expect(quantities(model)).toEqual(sorok);
    expect(buildingDocument(model, nevek, quantities(model)).quantityLines).toHaveLength(hossza);
    expect(JSON.stringify(model)).toBe(elotte);
    expect(JSON.stringify(tortenet)).toBe(tortenetElotte);
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
  });
});
