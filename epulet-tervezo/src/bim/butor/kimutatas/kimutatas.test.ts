import { describe, expect, it } from "vitest";
import { butorMennyisegek, type KimutathatoButor } from "./kimutatas";

function butor(partial: Pick<KimutathatoButor, "id" | "kind"> & Partial<KimutathatoButor>): KimutathatoButor {
  const defaults: Record<KimutathatoButor["kind"], [number, number, number]> = {
    AGY: [2000, 1600, 450],
    KANAPE: [2200, 900, 850],
    SZEKRENY: [1200, 600, 2200],
    LAMPATEST: [200, 200, 1600],
    ASZTAL: [1400, 800, 750],
    SZEK: [450, 450, 900],
    KAD: [1700, 750, 580],
    SAROKKAD: [1400, 1400, 580],
    FALIWC: [370, 540, 400],
    ALLOWC: [380, 680, 800],
    ZUHANYZO: [900, 900, 2000],
    FURDOBUTOR: [800, 460, 850],
    KEZMOSO: [600, 480, 850],
    DUPLAKEZMOSO: [1200, 500, 850],
    CSAP: [160, 200, 280],
    ALSOSZEKRENY: [600, 560, 850],
    FELSOSZEKRENY: [600, 350, 720],
    KAMRASZEKRENY: [600, 560, 2100],
    MUNKALAP: [1200, 600, 50],
    MOSOGATO: [800, 600, 200],
    TUZHELY: [600, 600, 850],
    SUTO: [595, 560, 595],
    HUTO: [600, 650, 1850],
    MOSOGATOGEP: [600, 600, 850],
    PARAELSZIVO: [600, 500, 150],
  };
  const [widthMm, depthMm, heightMm] = defaults[partial.kind];
  return {
    eszkozId: null,
    x: 0,
    y: 0,
    widthMm,
    depthMm,
    heightMm,
    rotationDeg: 0,
    ...partial,
  };
}

describe("bútor mennyiség", () => {
  it("two beds and one sofa → 2 and 1", () => {
    const lines = butorMennyisegek({
      butorok: [
        butor({ id: "k1", kind: "KANAPE" }),
        butor({ id: "a1", kind: "AGY" }),
        butor({ id: "a2", kind: "AGY" }),
      ],
    });

    expect(lines.map((line) => line.quantity)).toEqual([2, 1]);
    expect(lines[0]).toMatchObject({
      discipline: "BERENDEZES",
      unit: "db",
      quantity: 2,
      eszkozId: null,
      roomName: "",
      label: "Berendezés Ágy 2000×1600",
    });
    expect(lines[1]).toMatchObject({
      discipline: "BERENDEZES",
      unit: "db",
      quantity: 1,
      label: "Berendezés Kanapé 2200×900",
    });
  });

  it("keeps eszkozId only when every item of the kind shares it", () => {
    const shared = butorMennyisegek({
      butorok: [
        butor({ id: "a1", kind: "AGY", eszkozId: 7 }),
        butor({ id: "a2", kind: "AGY", eszkozId: 7 }),
      ],
    });
    const mixed = butorMennyisegek({
      butorok: [
        butor({ id: "a1", kind: "AGY", eszkozId: 7 }),
        butor({ id: "a2", kind: "AGY", eszkozId: 8 }),
        butor({ id: "s1", kind: "SZEK", eszkozId: null }),
        butor({ id: "s2", kind: "SZEK", eszkozId: 3 }),
      ],
    });

    expect(shared[0]?.eszkozId).toBe(7);
    expect(mixed.find((line) => line.label.startsWith("Berendezés Ágy"))?.eszkozId).toBeNull();
    expect(mixed.find((line) => line.label.startsWith("Berendezés Szék"))?.eszkozId).toBeNull();
  });

  it("drops the size note when the same kind has two footprints", () => {
    const lines = butorMennyisegek({
      butorok: [
        butor({ id: "a1", kind: "AGY", widthMm: 2000, depthMm: 1600 }),
        butor({ id: "a2", kind: "AGY", widthMm: 1800, depthMm: 1400 }),
      ],
    });
    expect(lines).toEqual([
      expect.objectContaining({ quantity: 2, unit: "db", label: "Berendezés Ágy" }),
    ]);
  });

  it("returns no lines when butorok is missing or empty", () => {
    expect(butorMennyisegek({})).toEqual([]);
    expect(butorMennyisegek({ butorok: null })).toEqual([]);
    expect(butorMennyisegek({ butorok: [] })).toEqual([]);
  });
});
