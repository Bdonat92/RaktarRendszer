import { describe, expect, it } from "vitest";
import { BUTOR_DEFAULT_MM, BUTOR_MAX_MM, BUTOR_MIN_MM } from "../model";
import { clampButorMeret, clampButorMm } from "./clampMeret";

const MERET_KULCSOK = ["widthMm", "depthMm", "heightMm"] as const;

describe("bútor alapméret tábla", () => {
  it("a modell exportált alapmérete a 50..6000 tartományban van", () => {
    expect(Object.keys(BUTOR_DEFAULT_MM).sort()).toEqual([
      "AGY",
      "ALLOWC",
      "ALSOSZEKRENY",
      "ASZTAL",
      "CSAP",
      "DUPLAKEZMOSO",
      "FALIWC",
      "FELSOSZEKRENY",
      "FURDOBUTOR",
      "HUTO",
      "KAD",
      "KAMRASZEKRENY",
      "KANAPE",
      "KEZMOSO",
      "LAMPATEST",
      "MOSOGATO",
      "MOSOGATOGEP",
      "MUNKALAP",
      "PARAELSZIVO",
      "SAROKKAD",
      "SUTO",
      "SZEK",
      "SZEKRENY",
      "TUZHELY",
      "ZUHANYZO",
    ]);
    expect(BUTOR_MIN_MM).toBe(50);
    expect(BUTOR_MAX_MM).toBe(6000);
    for (const meret of Object.values(BUTOR_DEFAULT_MM)) {
      for (const kulcs of MERET_KULCSOK) {
        const oldal = meret[kulcs];
        expect(oldal).toBeGreaterThanOrEqual(BUTOR_MIN_MM);
        expect(oldal).toBeLessThanOrEqual(BUTOR_MAX_MM);
        expect(clampButorMm(oldal)).toBe(oldal);
      }
      expect(clampButorMeret(meret)).toEqual(meret);
    }
  });
});

describe("clampButorMm 50..6000", () => {
  it("a határokat helyben hagyja", () => {
    expect(clampButorMm(50)).toBe(50);
    expect(clampButorMm(6000)).toBe(6000);
    expect(clampButorMm(1200)).toBe(1200);
  });

  it("a tartomány alatti oldalt 50 mm-re emeli", () => {
    expect(clampButorMm(49)).toBe(50);
    expect(clampButorMm(0)).toBe(50);
    expect(clampButorMm(-200)).toBe(50);
  });

  it("a tartomány feletti oldalt 6000 mm-re vágja", () => {
    expect(clampButorMm(6001)).toBe(6000);
    expect(clampButorMm(10000)).toBe(6000);
  });

  it("a nem véges értéket 50 mm-re cseréli", () => {
    expect(clampButorMm(Number.NaN)).toBe(50);
    expect(clampButorMm(Number.POSITIVE_INFINITY)).toBe(50);
    expect(clampButorMm(Number.NEGATIVE_INFINITY)).toBe(50);
  });

  it("a három oldalt egymástól függetlenül vágja, az eredeti objektumot nem írja", () => {
    const eredeti = { widthMm: 10, depthMm: 7000, heightMm: 800 };
    expect(clampButorMeret(eredeti)).toEqual({ widthMm: 50, depthMm: 6000, heightMm: 800 });
    expect(eredeti).toEqual({ widthMm: 10, depthMm: 7000, heightMm: 800 });
  });
});
