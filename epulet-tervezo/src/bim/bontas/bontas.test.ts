import { describe, expect, it } from "vitest";
import { falAllapotSorok, type FalAllapot } from "./bontas";

describe("falállapot sorok", () => {
  it("10 m² új és 5 m² bontandó, a meglévő sor hiányzik", () => {
    const report = falAllapotSorok(
      [
        { id: "uj", areaM2: 10 },
        { id: "bontando", areaM2: 5 },
      ],
      { bontando: "BONTANDO" },
    );

    expect(report).toEqual({
      rows: [
        { allapot: "UJ", areaM2: 10, label: "Új fal" },
        { allapot: "BONTANDO", areaM2: 5, label: "Bontandó fal" },
      ],
    });
  });

  it("üres fallista üres rows", () => {
    expect(falAllapotSorok([], {})).toEqual({ rows: [] });
  });

  it("állapot szerint összegez, két tizedesre kerekít, és a fix sorrendet tartja", () => {
    const report = falAllapotSorok(
      [
        { id: "d", areaM2: 0.1 },
        { id: "e", areaM2: 0.2 },
        { id: "c", areaM2: 2.5 },
        { id: "a", areaM2: 1.004 },
        { id: "b", areaM2: 1.004 },
      ],
      { c: "MEGLEVO", d: "BONTANDO", e: "BONTANDO" },
    );

    expect(report.rows).toEqual([
      { allapot: "UJ", areaM2: 2.01, label: "Új fal" },
      { allapot: "MEGLEVO", areaM2: 2.5, label: "Meglévő fal" },
      { allapot: "BONTANDO", areaM2: 0.3, label: "Bontandó fal" },
    ]);
  });

  it("az ismeretlen állapotot Újként veszi, és nem dob", () => {
    const allapot = { w1: "NEM_LETEZO" } as unknown as Record<string, FalAllapot>;

    expect(() => falAllapotSorok([{ id: "w1", areaM2: 4 }, { id: "w2", areaM2: 1 }], allapot)).not.toThrow();
    expect(falAllapotSorok([{ id: "w1", areaM2: 4 }, { id: "w2", areaM2: 1 }], allapot)).toEqual({
      rows: [{ allapot: "UJ", areaM2: 5, label: "Új fal" }],
    });
  });

  it("a negatív és a nem véges területet kihagyja", () => {
    const report = falAllapotSorok(
      [
        { id: "ok", areaM2: 3 },
        { id: "neg", areaM2: -2 },
        { id: "nan", areaM2: Number.NaN },
        { id: "inf", areaM2: Number.POSITIVE_INFINITY },
        { id: "ninf", areaM2: Number.NEGATIVE_INFINITY },
      ],
      { ok: "MEGLEVO", neg: "BONTANDO", nan: "BONTANDO", inf: "UJ", ninf: "MEGLEVO" },
    );

    expect(report.rows).toEqual([{ allapot: "MEGLEVO", areaM2: 3, label: "Meglévő fal" }]);
    expect(
      falAllapotSorok(
        [
          { id: "neg", areaM2: -1 },
          { id: "nan", areaM2: Number.NaN },
        ],
        { neg: "BONTANDO" },
      ),
    ).toEqual({ rows: [] });
  });
});
