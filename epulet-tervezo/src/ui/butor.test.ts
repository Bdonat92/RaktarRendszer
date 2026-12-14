import { describe, expect, it } from "vitest";
import { BUTOR_MAX_MM, BUTOR_MIN_MM } from "../bim/butor/model/butor";
import { butorHalo } from "../bim/butor/test3d";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { sugo } from "../bim/sugo";
import { buildingDocument, parseBuildingModel } from "../model/io";
import { emptyModel } from "../model/mutate";
import { sampleModel } from "../model/sample";
import {
  berendezesSorok,
  butorCimke,
  butorJelenet,
  butorSarkok,
  butorTalalat,
  butorUjMeret,
  butorVonalrajz,
  butorokAModellen,
  butorokHaHianyzik,
  lerakButor,
  mozgatButorok,
  readButorSzint,
  ujButor,
} from "./butor";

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

  it("az alaprajzi jel vonalrajz, a felirat a jel címkéje", () => {
    const agy = ujButor("b1", "AGY", 1000, 2000, 7);
    const jel = butorVonalrajz(agy);
    expect(jel.label).toEqual({ text: "Ágy", x: 1000, y: 2000, rotationDeg: 0 });
    expect(jel.segments.length).toBe(5);
    const lampa = butorVonalrajz(ujButor("l1", "LAMPATEST", 10, 20, null));
    expect(lampa.label.text).toBe("Lámpa");
    expect(lampa.segments.length).toBeGreaterThan(4);
    const szekreny = butorVonalrajz(ujButor("sz1", "SZEKRENY", 0, 0, null));
    expect(szekreny.label.text).toBe("Szekrény");
    expect(szekreny.segments.length).toBeGreaterThan(4);
  });

  it("a 3D test a halo, a terv y a Z, a lámpa nem tömör kocka", () => {
    const lampa = butorUjMeret(ujButor("l1", "LAMPATEST", 2500, 1200, null), {
      widthMm: 5000,
      depthMm: 4000,
      heightMm: 2700,
    });
    const jelenet = butorJelenet(lampa);
    const halo = butorHalo("LAMPATEST", lampa.widthMm, lampa.depthMm, lampa.heightMm);
    expect(jelenet.positions).toEqual(halo.positions);
    expect(jelenet.indices).toHaveLength(72);
    expect(jelenet.position).toEqual([2500, 0, 1200]);
    expect(jelenet.position[0] / jelenet.scale).toBeCloseTo(2.5, 6);
    expect(jelenet.position[2] / jelenet.scale).toBeCloseTo(1.2, 6);
    expect(jelenet.scale).toBe(1000);
    const span = xzSpan(jelenet.positions);
    expect(span.x).toBeLessThan(0.45);
    expect(span.z).toBeLessThan(0.45);
    expect(span.x).toBeGreaterThan(0.05);

    const agy = { ...ujButor("a1", "AGY", 1000, 2000, null), rotationDeg: 90 };
    expect(butorJelenet(agy).rotationY).toBeCloseTo(-Math.PI / 2, 6);
    expect(butorJelenet(agy).position[1]).toBe(0);
  });

  it("lerakáskor a zárt helyiség fala igazít, snap nélkül a kattintás marad", () => {
    const minta = sampleModel();
    const szekreny = ujButor("sz1", "SZEKRENY", 2000, 600, 12);
    const illesztett = lerakButor(minta, szekreny, true);
    expect(illesztett.y).toBeCloseTo(450, 6);
    expect(illesztett.x).toBe(2000);
    expect(illesztett.widthMm).toBe(szekreny.widthMm);
    expect(lerakButor(minta, szekreny, false)).toBe(szekreny);
    const ures = ujButor("a1", "AGY", 100, 200, null);
    expect(lerakButor(emptyModel("üres"), ures, true)).toBe(ures);
  });

  it("a berendezés külön db sor, a 4×3 m fal 35.91 m2 marad", () => {
    const minta = sampleModel();
    const fal = bimKimutatas(minta);
    expect(szakagMennyiseg(fal, "FALAZAT", "m2")).toBe(35.91);
    expect(szakagMennyiseg(fal, "NYILASZARO", "db")).toBe(1);
    expect(szakagMennyiseg(fal, "BURKOLAS", "m2")).toBe(12);
    const sorok = berendezesSorok([
      ujButor("a1", "AGY", 2000, 1500, null),
      ujButor("a2", "AGY", 2100, 1500, null),
    ]);
    expect(sorok).toEqual([
      expect.objectContaining({
        discipline: "BERENDEZES",
        unit: "db",
        quantity: 2,
        label: "Berendezés Ágy 2000×1600",
      }),
    ]);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(fal.szakagok.some((szakag) => szakag.discipline === "FALAZAT")).toBe(true);
    expect(sugo.butorKijelolve).toBe("A bútor mérete szerkeszthető, húzással mozgatható.");
    expect(sugo.uresTerv).toBe("Üres terv.");
  });

  it("a lerakott ágy a mentett modell butorok mezőjében marad, a fal 35.91 m2", () => {
    const minta = sampleModel();
    const agy = lerakButor(minta, ujButor("a1", "AGY", 2000, 1500, null), false);
    const mentett = butorokAModellen(minta, [agy]);
    const dokumentum = JSON.parse(JSON.stringify(buildingDocument(mentett, {}, []))) as {
      model: { butorok?: unknown };
    };
    expect(dokumentum.model.butorok).toEqual([agy]);
    const vissza = parseBuildingModel(dokumentum.model);
    expect(vissza.ok).toBe(true);
    if (vissza.ok) expect(vissza.model.butorok).toEqual([agy]);
    expect(szakagMennyiseg(bimKimutatas(mentett), "FALAZAT", "m2")).toBe(35.91);

    const regi = sampleModel();
    expect(butorokHaHianyzik(regi, [agy]).butorok).toEqual([agy]);
    expect(butorokHaHianyzik(mentett, [ujButor("b2", "SZEK", 0, 0, null)])).toBe(mentett);
    expect(butorokHaHianyzik(regi, [])).toBe(regi);
    expect(szakagMennyiseg(bimKimutatas(butorokHaHianyzik(minta, [agy])), "FALAZAT", "m2")).toBe(35.91);
  });
});

function xzSpan(positions: readonly number[]): { x: number; z: number } {
  let minX = Infinity;
  let maxX = -Infinity;
  let minZ = Infinity;
  let maxZ = -Infinity;
  for (let i = 0; i < positions.length; i += 3) {
    minX = Math.min(minX, positions[i]);
    maxX = Math.max(maxX, positions[i]);
    minZ = Math.min(minZ, positions[i + 2]);
    maxZ = Math.max(maxZ, positions[i + 2]);
  }
  return { x: maxX - minX, z: maxZ - minZ };
}
