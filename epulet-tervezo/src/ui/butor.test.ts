import { describe, expect, it } from "vitest";
import { BUTOR_MAX_MM, BUTOR_MIN_MM } from "../bim/butor/model/butor";
import { butorCimke, butorSarkok, butorTalalat, butorUjMeret, mozgatButorok, readButorSzint, ujButor } from "./butor";

describe("butor", () => {
  it("a kattintás közepére teszi az ágyat", () => {
    const agy = ujButor("b1", "AGY", 1000, 2000, 7);
    expect(agy).toMatchObject({
      id: "b1",
      kind: "AGY",
      eszkozId: 7,
      x: 1000,
      y: 2000,
      rotationDeg: 0,
    });
    expect(agy.widthMm).toBeGreaterThan(0);
    expect(butorCimke("AGY")).toBe("Ágy");
    expect(butorTalalat([agy], 1000, 2000)?.id).toBe("b1");
    expect(butorTalalat([agy], 1000 + agy.widthMm, 2000)).toBeNull();
  });

  it("a méret milliméterben a 50 és 6000 közötti tartományba esik", () => {
    const szek = ujButor("b2", "SZEK", 0, 0, null);
    const next = butorUjMeret(szek, { widthMm: 10, depthMm: 9000, heightMm: 820 });
    expect(next.widthMm).toBe(BUTOR_MIN_MM);
    expect(next.depthMm).toBe(BUTOR_MAX_MM);
    expect(next.heightMm).toBe(820);
    expect(next.x).toBe(0);
  });

  it("a húzás csak a kijelölt bútort viszi", () => {
    const agy = ujButor("b1", "AGY", 0, 0, null);
    const asztal = ujButor("b2", "ASZTAL", 4000, 1000, null);
    const moved = mozgatButorok([agy, asztal], ["b2"], 100, -50);
    expect(moved[0]).toEqual(agy);
    expect(moved[1].x).toBe(4100);
    expect(moved[1].y).toBe(950);
  });

  it("az elforgatott téglalap a saját tengelyén fogható", () => {
    const asztal = { ...ujButor("b3", "ASZTAL", 0, 0, null), rotationDeg: 90, widthMm: 1000, depthMm: 200 };
    expect(butorTalalat([asztal], 0, 400)?.id).toBe("b3");
    expect(butorTalalat([asztal], 400, 0)).toBeNull();
    const sarkok = butorSarkok(asztal);
    expect(sarkok).toHaveLength(4);
    expect(sarkok[1].x).toBeCloseTo(100, 6);
    expect(sarkok[1].y).toBeCloseTo(500, 6);
  });

  it("a tárolt lista csak ép bútort olvas vissza", () => {
    const stored = readButorSzint({
      s1: [
        { id: "b1", kind: "KANAPE", eszkozId: null, x: 10, y: 20, widthMm: 2100, depthMm: 900, heightMm: 800, rotationDeg: 0 },
        { id: "", kind: "AGY" },
      ],
    });
    expect(stored.s1).toHaveLength(1);
    expect(stored.s1[0].kind).toBe("KANAPE");
  });
});
