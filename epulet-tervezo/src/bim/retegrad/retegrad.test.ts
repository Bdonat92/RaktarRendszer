import { describe, expect, it } from "vitest";
import {
  RETEG_ANYAGOK,
  RETEG_ANYAG_NEV,
  RETEG_ELTERES_MAX_MM,
  RETEG_MAX_MM,
  RETEG_MIN_MM,
  createReteg,
  falRetegSavok,
  retegradEllenorzes,
  retegradMennyiseg,
  type Reteg,
  type RetegAnyag,
} from "./index";
import { falRetegSavPoligonok, wallFootprints } from "../../model/geometry";
import { addNode, addWall, emptyModel } from "../../model/mutate";

function reteg(anyag: RetegAnyag, thicknessMm: number, id = anyag.toLowerCase(), nev?: string): Reteg {
  const created = createReteg({ id, anyag, thicknessMm, nev });
  if (!created) throw new Error(anyag);
  return created;
}

describe("createReteg", () => {
  it("üres név az anyag magyar neve", () => {
    expect(RETEG_ANYAG_NEV).toEqual({
      VAKOLAT: "Vakolat",
      TEGLA: "Tégla",
      HOSZIGETELLES: "Hőszigetelés",
      GIPSZKARTON: "Gipszkarton",
      EGYEB: "Egyéb",
    });
    for (const anyag of RETEG_ANYAGOK) {
      expect(reteg(anyag, 20, anyag, "").nev).toBe(RETEG_ANYAG_NEV[anyag]);
      expect(reteg(anyag, 20, `${anyag}-szokoz`, "   ").nev).toBe(RETEG_ANYAG_NEV[anyag]);
      expect(createReteg({ id: anyag, anyag, thicknessMm: 20 })?.nev).toBe(RETEG_ANYAG_NEV[anyag]);
    }
  });

  it("a megadott nevet megtartja", () => {
    expect(reteg("VAKOLAT", 15, "v1", "  Belső vakolat ").nev).toBe("Belső vakolat");
  });

  it("a vastagságot 1..600 mm-re szorítja", () => {
    expect(RETEG_MIN_MM).toBe(1);
    expect(RETEG_MAX_MM).toBe(600);
    expect(reteg("TEGLA", 1).thicknessMm).toBe(1);
    expect(reteg("TEGLA", 600, "t600").thicknessMm).toBe(600);
    expect(reteg("TEGLA", 300, "t300").thicknessMm).toBe(300);
    expect(reteg("TEGLA", 12.5, "t125").thicknessMm).toBe(12.5);
    expect(reteg("VAKOLAT", 0, "v0").thicknessMm).toBe(1);
    expect(reteg("VAKOLAT", -20, "vneg").thicknessMm).toBe(1);
    expect(reteg("HOSZIGETELLES", 601, "h601").thicknessMm).toBe(600);
    expect(reteg("GIPSZKARTON", 5000, "g5000").thicknessMm).toBe(600);
    expect(reteg("EGYEB", Number.NaN, "e-nan").thicknessMm).toBe(1);
    expect(reteg("EGYEB", Number.POSITIVE_INFINITY, "e-inf").thicknessMm).toBe(1);
    expect(reteg("EGYEB", Number.NEGATIVE_INFINITY, "e-ninf").thicknessMm).toBe(1);
  });

  it("hibás anyag vagy üres id esetén null, a bemenetet nem írja", () => {
    const draft = { id: "x", anyag: "VAKOLAT" as const, thicknessMm: 15, nev: "Vakolat" };
    expect(createReteg({ ...draft, anyag: "BETON" as RetegAnyag })).toBeNull();
    expect(createReteg({ ...draft, id: "   " })).toBeNull();
    expect(createReteg({ ...draft, id: "" })).toBeNull();
    expect(draft).toEqual({ id: "x", anyag: "VAKOLAT", thicknessMm: 15, nev: "Vakolat" });
  });
});

describe("rétegrend minta: 15 + 300 + 15 mm, 10 m²", () => {
  const fal = [
    reteg("VAKOLAT", 15, "v1"),
    reteg("TEGLA", 300, "t1"),
    reteg("VAKOLAT", 15, "v2"),
  ];

  it("az összeg 330 mm, 300 mm falnál az eltérés 30 és nincs rendben", () => {
    expect(RETEG_ELTERES_MAX_MM).toBe(5);
    const eredmeny = retegradEllenorzes(fal, 300);
    expect(eredmeny).toEqual({ osszegMm: 330, elteresMm: 30, rendben: false });
  });

  it("a vakolat 0,150 m³ rétegenként, a tégla 3,000 m³, a felület 10,00 m²", () => {
    const sorok = retegradMennyiseg(fal, 10);
    expect(sorok).toEqual([
      { nev: "Vakolat", anyag: "VAKOLAT", thicknessMm: 15, areaM2: 10, volumeM3: 0.15 },
      { nev: "Tégla", anyag: "TEGLA", thicknessMm: 300, areaM2: 10, volumeM3: 3 },
      { nev: "Vakolat", anyag: "VAKOLAT", thicknessMm: 15, areaM2: 10, volumeM3: 0.15 },
    ]);
    expect(sorok.map((sor) => sor.volumeM3.toFixed(3))).toEqual(["0.150", "3.000", "0.150"]);
    expect(sorok.map((sor) => sor.areaM2.toFixed(2))).toEqual(["10.00", "10.00", "10.00"]);
  });
});

describe("retegradEllenorzes", () => {
  const fal = [reteg("TEGLA", 300, "t"), reteg("VAKOLAT", 30, "v")];

  it("5 mm-ig mindkét irányban rendben van, 6 mm-nél már nem", () => {
    expect(retegradEllenorzes(fal, 330)).toEqual({ osszegMm: 330, elteresMm: 0, rendben: true });
    expect(retegradEllenorzes(fal, 325)).toEqual({ osszegMm: 330, elteresMm: 5, rendben: true });
    expect(retegradEllenorzes(fal, 335)).toEqual({ osszegMm: 330, elteresMm: -5, rendben: true });
    expect(retegradEllenorzes(fal, 324)).toEqual({ osszegMm: 330, elteresMm: 6, rendben: false });
    expect(retegradEllenorzes(fal, 336)).toEqual({ osszegMm: 330, elteresMm: -6, rendben: false });
  });

  it("vékonyabb és vastagabb rétegösszegnél sem dob", () => {
    expect(() => retegradEllenorzes([reteg("TEGLA", 100, "vekony")], 300)).not.toThrow();
    expect(retegradEllenorzes([reteg("TEGLA", 100, "vekony")], 300)).toEqual({
      osszegMm: 100,
      elteresMm: -200,
      rendben: false,
    });
    expect(retegradEllenorzes([reteg("TEGLA", 600, "vastag")], 100)).toEqual({
      osszegMm: 600,
      elteresMm: 500,
      rendben: false,
    });
  });

  it("üres rétegrend összege 0, nem véges falvastagságnál nincs rendben", () => {
    expect(retegradEllenorzes([], 0)).toEqual({ osszegMm: 0, elteresMm: 0, rendben: true });
    expect(retegradEllenorzes([], 4).rendben).toBe(true);
    expect(retegradEllenorzes([], 6)).toEqual({ osszegMm: 0, elteresMm: -6, rendben: false });
    const hianyos = retegradEllenorzes(fal, Number.NaN);
    expect(hianyos.osszegMm).toBe(330);
    expect(hianyos.rendben).toBe(false);
    expect(Number.isNaN(hianyos.elteresMm)).toBe(true);
  });
});

describe("retegradMennyiseg", () => {
  const retegek = [
    reteg("HOSZIGETELLES", 150, "h", "Homlokzati hőszigetelés"),
    reteg("GIPSZKARTON", 12.5, "g"),
  ];

  it("minden réteg a kapott felületet kapja, a térfogat a nyers felületből számol", () => {
    const sorok = retegradMennyiseg(retegek, 10);
    expect(sorok).toEqual([
      {
        nev: "Homlokzati hőszigetelés",
        anyag: "HOSZIGETELLES",
        thicknessMm: 150,
        areaM2: 10,
        volumeM3: 1.5,
      },
      { nev: "Gipszkarton", anyag: "GIPSZKARTON", thicknessMm: 12.5, areaM2: 10, volumeM3: 0.125 },
    ]);

    const kerekitett = retegradMennyiseg([reteg("TEGLA", 600, "t600")], 1.015);
    expect(kerekitett).toEqual([
      { nev: "Tégla", anyag: "TEGLA", thicknessMm: 600, areaM2: 1.02, volumeM3: 0.609 },
    ]);
  });

  it("nulla felület nulla térfogat, a negatív és a nem véges felület üres lista", () => {
    expect(retegradMennyiseg(retegek, 0)).toEqual([
      {
        nev: "Homlokzati hőszigetelés",
        anyag: "HOSZIGETELLES",
        thicknessMm: 150,
        areaM2: 0,
        volumeM3: 0,
      },
      { nev: "Gipszkarton", anyag: "GIPSZKARTON", thicknessMm: 12.5, areaM2: 0, volumeM3: 0 },
    ]);
    expect(retegradMennyiseg(retegek, -0.01)).toEqual([]);
    expect(retegradMennyiseg(retegek, Number.NaN)).toEqual([]);
    expect(retegradMennyiseg(retegek, Number.POSITIVE_INFINITY)).toEqual([]);
    expect(retegradMennyiseg(retegek, Number.NEGATIVE_INFINITY)).toEqual([]);
    expect(retegradMennyiseg([], 10)).toEqual([]);
  });
});

describe("fal rétegsávok", () => {
  it("a 15+300+15 sáv a középvonal két oldalán, réteg nélkül nincs sáv", () => {
    const vakolat = reteg("VAKOLAT", 15, "v1");
    const tegla = reteg("TEGLA", 300, "t1");
    const belso = reteg("VAKOLAT", 15, "v2");
    const retegek = [vakolat, tegla, belso];
    const savok = falRetegSavok(300, retegek);
    expect(savok).toHaveLength(3);
    expect(savok[1].vastagsagMm / 300).toBeCloseTo(300 / 330, 6);
    expect(savok[1].eltolasMm).toBeCloseTo(0, 6);
    expect(savok[0].eltolasMm).toBeLessThan(0);
    expect(savok[2].eltolasMm).toBeGreaterThan(0);
    expect(savok.reduce((sum, sav) => sum + sav.vastagsagMm, 0)).toBeCloseTo(300, 6);
    expect(falRetegSavok(300, undefined)).toEqual([]);
    expect(falRetegSavok(300, [])).toEqual([]);

    let model = emptyModel("sav");
    model = addNode(model, 0, 0, "a");
    model = addNode(model, 2000, 0, "b");
    model = addWall(model, ["a", "b"], {
      id: "w1",
      discipline: "FALAZAT",
      thicknessMm: 300,
      heightMm: 2700,
      eszkozId: null,
    });
    const polygon = wallFootprints(model)[0]?.polygon ?? [];
    const poligonok = falRetegSavPoligonok(polygon, savok, 300);
    expect(poligonok).toHaveLength(retegek.length);
    const ys = poligonok.flat().map((point) => point.y);
    expect(Math.min(...ys)).toBeLessThan(0);
    expect(Math.max(...ys)).toBeGreaterThan(0);
    const kozep = poligonok[1].map((point) => point.y);
    expect(Math.max(...kozep) - Math.min(...kozep)).toBeCloseTo((300 * 300) / 330, 4);
    expect(falRetegSavPoligonok(polygon, [], 300)).toHaveLength(0);
  });
});
