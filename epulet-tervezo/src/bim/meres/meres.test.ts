import { describe, expect, it } from "vitest";
import { meresFelirat, szogFok, tavolsagMm, teruletM2, type MeresFajta, type Pont } from "./index";

function p(x: number, y: number): Pont {
  return { x, y };
}

const TEGALAP: Pont[] = [p(0, 0), p(4000, 0), p(4000, 3000), p(0, 3000)];

describe("tavolsagMm", () => {
  it("vízszintes szakasz milliméterben", () => {
    expect(tavolsagMm(p(0, 0), p(4000, 0))).toBe(4000);
  });

  it("3-4-5 átló", () => {
    expect(tavolsagMm(p(0, 0), p(3000, 4000))).toBe(5000);
  });

  it("egy tizedesre kerekít", () => {
    expect(tavolsagMm(p(0, 0), p(1, 1))).toBe(1.4);
    expect(tavolsagMm(p(0, 0), p(100, 50))).toBe(111.8);
  });

  it("iránytól független, az egybeeső pont 0", () => {
    const a = p(10, -20);
    const b = p(-30, 40);
    expect(tavolsagMm(a, b)).toBe(tavolsagMm(b, a));
    expect(tavolsagMm(a, p(10, -20))).toBe(0);
  });

  it("nem véges koordinátára null, és nem dob", () => {
    expect(() => tavolsagMm(p(Number.NaN, 0), p(1, 0))).not.toThrow();
    expect(tavolsagMm(p(Number.NaN, 0), p(1, 0))).toBeNull();
    expect(tavolsagMm(p(0, Number.POSITIVE_INFINITY), p(0, 1))).toBeNull();
  });

  it("a bemenetet nem módosítja", () => {
    const a = Object.freeze(p(0, 0));
    const b = Object.freeze(p(3000, 4000));
    expect(tavolsagMm(a, b)).toBe(5000);
    expect(a).toEqual({ x: 0, y: 0 });
    expect(b).toEqual({ x: 3000, y: 4000 });
  });
});

describe("teruletM2", () => {
  it("zárt négyszög 4×3 m = 12.00", () => {
    expect(teruletM2(TEGALAP)).toBe(12);
    expect(teruletM2([p(0, 0), p(0, 3000), p(4000, 3000), p(4000, 0)])).toBe(12);
  });

  it("a megismételt kezdőponttal is 12", () => {
    expect(teruletM2([...TEGALAP, p(0, 0)])).toBe(12);
  });

  it("két tizedes", () => {
    expect(teruletM2([p(0, 0), p(1000, 0), p(1000, 1500), p(0, 1500)])).toBe(1.5);
    expect(teruletM2([p(0, 0), p(333, 0), p(333, 333), p(0, 333)])).toBe(0.11);
  });

  it("háromnál kevesebb pont: null", () => {
    expect(teruletM2([])).toBeNull();
    expect(teruletM2([p(0, 0)])).toBeNull();
    expect(teruletM2([p(0, 0), p(4000, 0)])).toBeNull();
  });

  it("önmagát metsző alak: null, és nem dob", () => {
    const masni = [p(0, 0), p(6000, 1000), p(0, 2000), p(2000, 0)];
    expect(() => teruletM2(masni)).not.toThrow();
    expect(teruletM2(masni)).toBeNull();
    expect(teruletM2([p(0, 0), p(3000, 0), p(2000, 0), p(1000, 0)])).toBeNull();
  });

  it("homorú, de egyszerű alakot mér", () => {
    expect(teruletM2([p(0, 0), p(3000, 1000), p(0, 2000), p(1000, 1000)])).toBe(2);
  });

  it("L alakú egyszerű sokszög", () => {
    const el = [p(0, 0), p(3000, 0), p(3000, 1000), p(1000, 1000), p(1000, 2000), p(0, 2000)];
    expect(teruletM2(el)).toBe(4);
  });

  it("egyenesen fekvő három pont területe 0", () => {
    expect(teruletM2([p(0, 0), p(1000, 0), p(3000, 0)])).toBe(0);
  });

  it("nem véges koordinátára null", () => {
    expect(teruletM2([p(0, 0), p(Number.NaN, 0), p(0, 1)])).toBeNull();
  });

  it("a bemenetet nem módosítja", () => {
    const pontok = Object.freeze(TEGALAP.map((pont) => Object.freeze({ ...pont })));
    expect(teruletM2(pontok)).toBe(12);
    expect(pontok).toHaveLength(4);
    expect(pontok.map((pont) => ({ ...pont }))).toEqual(TEGALAP);
  });
});

describe("szogFok", () => {
  it("derékszög 90", () => {
    expect(szogFok(p(0, 1000), p(0, 0), p(2000, 0))).toBe(90);
  });

  it("0 és 180 között, egy tizedesre", () => {
    expect(szogFok(p(1000, 0), p(0, 0), p(1000, 0))).toBe(0);
    expect(szogFok(p(1000, 0), p(0, 0), p(1000, 1000))).toBe(45);
    expect(szogFok(p(-1000, 0), p(0, 0), p(1000, 1000))).toBe(135);
    expect(szogFok(p(-500, 0), p(0, 0), p(800, 0))).toBe(180);
    expect(szogFok(p(1000, 0), p(0, 0), p(1000, 100))).toBe(5.7);
  });

  it("a két szár felcserélve ugyanaz", () => {
    const a = p(0, 2000);
    const b = p(500, 100);
    const c = p(1800, 0);
    expect(szogFok(a, b, c)).toBe(szogFok(c, b, a));
  });

  it("egybeeső pont: null", () => {
    const kozos = p(10, 20);
    expect(szogFok(kozos, kozos, p(0, 0))).toBeNull();
    expect(szogFok(p(0, 0), p(5, 5), p(5, 5))).toBeNull();
    expect(szogFok(p(1, 1), p(1, 1), p(1, 1))).toBeNull();
  });

  it("nem véges koordinátára null, és nem dob", () => {
    expect(() => szogFok(p(0, 0), p(Number.NaN, 0), p(1, 0))).not.toThrow();
    expect(szogFok(p(0, 0), p(Number.NaN, 0), p(1, 0))).toBeNull();
  });

  it("a bemenetet nem módosítja", () => {
    const a = Object.freeze(p(0, 1000));
    const b = Object.freeze(p(0, 0));
    const c = Object.freeze(p(1000, 0));
    expect(szogFok(a, b, c)).toBe(90);
    expect(a).toEqual({ x: 0, y: 1000 });
    expect(b).toEqual({ x: 0, y: 0 });
    expect(c).toEqual({ x: 1000, y: 0 });
  });
});

describe("meresFelirat", () => {
  const fajtak: MeresFajta[] = ["tavolsag", "terulet", "szog"];

  it("a három magyar felirat", () => {
    expect(fajtak).toEqual(["tavolsag", "terulet", "szog"]);
    expect(meresFelirat("tavolsag", 4000)).toBe("4000 mm");
    expect(meresFelirat("terulet", 12)).toBe("12.00 m²");
    expect(meresFelirat("szog", 90)).toBe("90.0°");
  });

  it("a mérés eredményét ugyanígy írja", () => {
    expect(meresFelirat("tavolsag", tavolsagMm(p(0, 0), p(4000, 0)))).toBe("4000 mm");
    expect(meresFelirat("tavolsag", tavolsagMm(p(0, 0), p(3000, 4000)))).toBe("5000 mm");
    expect(meresFelirat("terulet", teruletM2(TEGALAP))).toBe("12.00 m²");
    expect(meresFelirat("szog", szogFok(p(0, 1000), p(0, 0), p(2000, 0)))).toBe("90.0°");
  });

  it("tizedes távolság, terület és szög", () => {
    expect(meresFelirat("tavolsag", 1.4)).toBe("1.4 mm");
    expect(meresFelirat("terulet", 1.5)).toBe("1.50 m²");
    expect(meresFelirat("szog", 5.7)).toBe("5.7°");
    expect(meresFelirat("szog", 0)).toBe("0.0°");
    expect(meresFelirat("terulet", 0)).toBe("0.00 m²");
    expect(meresFelirat("tavolsag", 0)).toBe("0 mm");
  });

  it("érvénytelen érték üres szöveg", () => {
    expect(meresFelirat("terulet", null)).toBe("");
    expect(meresFelirat("tavolsag", Number.NaN)).toBe("");
    expect(meresFelirat("szog", Number.POSITIVE_INFINITY)).toBe("");
  });
});
