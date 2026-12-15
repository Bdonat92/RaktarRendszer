import { describe, expect, it } from "vitest";
import { addNode, addWall, emptyModel } from "../model/mutate";
import { sampleModel } from "../model/sample";
import { elhagyottSzoveg, jeloltElfogadas, jeloltSor, kotaRajzok, szurkePixelek } from "./lapNezet";

describe("kóták a lapon", () => {
  it("a 4000×3000 minta kótája 4000 és 3000, a felirat a szakaszon van", () => {
    const model = sampleModel();
    const falak = model.walls.length;
    const rajzok = kotaRajzok(model);
    expect(model.walls).toHaveLength(falak);

    const szovegek = rajzok.flatMap((rajz) => rajz.labels.map((label) => label.text));
    expect(szovegek.filter((text) => text === "4000").length).toBeGreaterThan(0);
    expect(szovegek.filter((text) => text === "3000").length).toBeGreaterThan(0);

    for (const rajz of rajzok) {
      for (const label of rajz.labels) {
        if (rajz.orientation === "H") {
          expect(Math.abs(label.y - rajz.line.y1)).toBeLessThanOrEqual(1);
          expect(label.x).toBeGreaterThanOrEqual(Math.min(rajz.line.x1, rajz.line.x2) - 1);
          expect(label.x).toBeLessThanOrEqual(Math.max(rajz.line.x1, rajz.line.x2) + 1);
        } else {
          expect(Math.abs(label.x - rajz.line.x1)).toBeLessThanOrEqual(1);
          expect(label.y).toBeGreaterThanOrEqual(Math.min(rajz.line.y1, rajz.line.y2) - 1);
          expect(label.y).toBeLessThanOrEqual(Math.max(rajz.line.y1, rajz.line.y2) + 1);
        }
      }
    }
  });

  it("üres terven nincs kóta, két egyenes fal összegzője kijjebb áll", () => {
    expect(kotaRajzok(emptyModel())).toEqual([]);

    let model = emptyModel();
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addNode(model, 4000, 0, "n3");
    model = addWall(model, ["n1", "n2"], { discipline: "FALAZAT", thicknessMm: 300, heightMm: 2700, eszkozId: null, id: "w1" });
    model = addWall(model, ["n2", "n3"], { discipline: "FALAZAT", thicknessMm: 300, heightMm: 2700, eszkozId: null, id: "w2" });
    const rajz = kotaRajzok(model).find((item) => item.orientation === "H");
    expect(rajz).toBeDefined();
    if (!rajz) return;
    const reszek = rajz.labels.filter((label) => label.text === "2000");
    const osszeg = rajz.labels.find((label) => label.text === "4000");
    expect(reszek.length).toBeGreaterThan(0);
    expect(osszeg).toBeDefined();
    if (!osszeg) return;
    for (const resz of reszek) expect(Math.abs(resz.y - rajz.line.y1)).toBeLessThanOrEqual(1);
    expect(Math.abs(osszeg.y - rajz.line.y1)).toBeGreaterThan(100);
  });
});

describe("faljelölt elfogadása", () => {
  it("eszköz és háttér nélkül nem fal, egy jelölt sora hossz vastagság bizalom", () => {
    expect(jeloltElfogadas(false, false)).toBe("nincs");
    expect(jeloltElfogadas(false, true)).toBe("nincs");
    expect(jeloltElfogadas(true, false)).toBe("nincs-eszkoz");
    expect(jeloltElfogadas(true, true)).toBe("fal");
    expect(jeloltSor({
      x1: 0,
      y1: 0,
      x2: 4000,
      y2: 0,
      thicknessMm: 300.4,
      confidence: 0.94,
    })).toBe("4000 mm hosszú · 300 mm vastag · párhuzamos él");
    expect(elhagyottSzoveg(2, 0)).toBe("kotta elhagyva");
    expect(elhagyottSzoveg(0, 4)).toBe("sraff elhagyva");
    expect(elhagyottSzoveg(1, 1)).toBe("kotta elhagyva, sraff elhagyva");
    expect(elhagyottSzoveg(0, 0)).toBe("");
  });
});

describe("alaprajz szürkeítése", () => {
  it("a fekete fekete, a fehér fehér, az átlátszó nem sötét vonal", () => {
    expect(szurkePixelek([0, 0, 0, 255, 255, 255, 255, 255, 0, 0, 0, 0], 3)).toEqual(new Uint8Array([0, 255, 255]));
    expect(szurkePixelek([0, 0, 0, 255], 2)).toBeNull();
    expect(szurkePixelek([], 0)).toBeNull();
  });
});
