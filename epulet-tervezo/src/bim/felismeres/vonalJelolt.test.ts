import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { emptyModel } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import { falKetPontbol } from "../../ui/katalogusFa";
import { elhagyottSzoveg, jeloltLista } from "../../ui/lapNezet";
import { MIERT_PARHUZAMOS_EL, falJeloltVonalak, type VonalSzakasz } from "./index";

const TEGLA = {
  id: 7,
  name: "Tégla fal",
  category: "Gipszkartonszerelés / Falazat",
  tipus: "",
  vastagsagMm: 300,
  szerep: "FAL",
};

describe("falJeloltVonalak", () => {
  it("a 4×3 m kontúr négy jelölt, egy zárt helyiség", () => {
    const vonalak = kontur4x3();
    const masolat = vonalak.map((vonal) => ({ ...vonal }));
    const eredmeny = falJeloltVonalak(vonalak);
    expect(vonalak).toEqual(masolat);
    expect(eredmeny.candidates).toHaveLength(4);
    expect(eredmeny.helyisegek).toHaveLength(1);
    expect(eredmeny.helyisegek[0].falak).toHaveLength(4);
    for (const fal of eredmeny.candidates) {
      expect(fal.miert).toBe(MIERT_PARHUZAMOS_EL);
      expect(fal.thicknessMm).toBeCloseTo(300, 6);
      expect(fal.confidence).toBeGreaterThan(0.7);
      expect(fal.confidence).toBeLessThanOrEqual(1);
    }
    const hosszak = eredmeny.candidates.map((fal) => Math.round(Math.hypot(fal.x2 - fal.x1, fal.y2 - fal.y1))).sort((a, b) => a - b);
    expect(hosszak).toEqual([3000, 3000, 4000, 4000]);

    const lista = jeloltLista(eredmeny);
    expect(lista).toHaveLength(1);
    expect(lista[0].fajta).toBe("helyiseg");
    expect(lista[0].falak).toHaveLength(4);
    expect(lista[0].szoveg).toContain("4000");
    expect(lista[0].szoveg).toContain("3000");
    expect(lista[0].szoveg).toContain("300 mm vastag");
    expect(lista[0].szoveg).toContain(MIERT_PARHUZAMOS_EL);
  });

  it("a gérbe vágott 4×3 kontúr sarkon találkozik", () => {
    const eredmeny = falJeloltVonalak(miter4x3());
    expect(eredmeny.candidates).toHaveLength(4);
    expect(eredmeny.helyisegek).toHaveLength(1);
    const falak = eredmeny.helyisegek[0].falak;
    for (const fal of falak) {
      const vegX = [fal.x1, fal.x2];
      const vegY = [fal.y1, fal.y2];
      const talal = falak.some((masik) => masik !== fal && vegX.some((x) => Math.abs(x - masik.x1) <= 1.5 || Math.abs(x - masik.x2) <= 1.5)
        && vegY.some((y) => Math.abs(y - masik.y1) <= 1.5 || Math.abs(y - masik.y2) <= 1.5));
      expect(talal).toBe(true);
    }
  });

  it("az elfogadás négy fal és egy helyiség a kiválasztott eszközzel", () => {
    const helyiseg = falJeloltVonalak(kontur4x3()).helyisegek[0];
    let model = emptyModel();
    for (const fal of helyiseg.falak) {
      const next = falKetPontbol(model, { x: fal.x1, y: fal.y1 }, { x: fal.x2, y: fal.y2 }, TEGLA);
      expect(next).not.toBe(model);
      model = next;
    }
    expect(model.walls).toHaveLength(4);
    expect(model.walls.every((wall) => wall.eszkozId === TEGLA.id)).toBe(true);
    expect(detectRooms(model)).toHaveLength(1);
    expect(falKetPontbol(emptyModel(), { x: 0, y: 0 }, { x: 4000, y: 0 }, null).walls).toHaveLength(0);
  });

  it("a kótaháló és a sraff üres jelöltlistát ad", () => {
    const eredmeny = falJeloltVonalak([...kotahalo(), ...sraff()]);
    expect(eredmeny.candidates).toEqual([]);
    expect(eredmeny.kerheto).toEqual([]);
    expect(eredmeny.helyisegek).toEqual([]);
    expect(jeloltLista(eredmeny)).toEqual([]);
    expect(eredmeny.kottaElhagyva).toBeGreaterThan(0);
    expect(eredmeny.sraffElhagyva).toBeGreaterThan(0);
    expect(elhagyottSzoveg(eredmeny.kottaElhagyva, eredmeny.sraffElhagyva)).toBe("kotta elhagyva, sraff elhagyva");
  });

  it("az ajtónyílás résénél a fal két jelölt, a rés nem fal", () => {
    const eredmeny = falJeloltVonalak(ajtoRes());
    expect(eredmeny.candidates).toHaveLength(2);
    expect(eredmeny.helyisegek).toEqual([]);
    for (const fal of eredmeny.candidates) {
      const a = Math.min(fal.x1, fal.x2);
      const b = Math.max(fal.x1, fal.x2);
      expect(b <= 1500.1 || a >= 2399.9).toBe(true);
      expect(fal.thicknessMm).toBeCloseTo(300, 6);
      expect(fal.miert).toBe(MIERT_PARHUZAMOS_EL);
    }
  });

  it("a magányos vonal, az átló, az ív és a 80 mm alatti pár nem automatikus fal", () => {
    expect(falJeloltVonalak([{ x1: 0, y1: 0, x2: 4000, y2: 0 }]).candidates).toEqual([]);
    expect(falJeloltVonalak([{ x1: 0, y1: 0, x2: 3000, y2: 2000 }]).candidates).toEqual([]);
    expect(falJeloltVonalak(ivHur()).candidates).toEqual([]);
    expect(falJeloltVonalak([
      { x1: 0, y1: 0, x2: 2000, y2: 800 },
      { x1: 2000, y1: 800, x2: 2300, y2: 800 },
    ]).candidates).toEqual([]);

    const vekony = falJeloltVonalak([
      { x1: 0, y1: 0, x2: 2000, y2: 0 },
      { x1: 0, y1: 50, x2: 2000, y2: 50 },
    ]);
    expect(vekony.candidates).toEqual([]);
    expect(vekony.kerheto).toHaveLength(1);
    expect(vekony.kerheto[0].thicknessMm).toBeCloseTo(50, 6);
    expect(jeloltLista(vekony)).toHaveLength(1);
    expect(jeloltLista(vekony)[0].szoveg).toContain(MIERT_PARHUZAMOS_EL);

    const tavol = falJeloltVonalak([
      { x1: 0, y1: 0, x2: 2000, y2: 0 },
      { x1: 0, y1: 700, x2: 2000, y2: 700 },
    ]);
    expect(tavol.candidates).toEqual([]);
    expect(tavol.kerheto).toEqual([]);

    const rovid = falJeloltVonalak([
      { x1: 0, y1: 0, x2: 300, y2: 0 },
      { x1: 0, y1: 200, x2: 300, y2: 200 },
    ]);
    expect(rovid.candidates).toEqual([]);
  });

  it("a 4×3 m mennyiség és az egy ajtó megmarad", () => {
    const minta = sampleModel();
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(minta.openings).toHaveLength(1);
    expect(minta.openings[0]).toMatchObject({ kind: "AJTO", widthMm: 900, heightMm: 2100 });
  });
});

function vonal(x1: number, y1: number, x2: number, y2: number): VonalSzakasz {
  return { x1, y1, x2, y2 };
}

/** Tompa sarok: a középvonal 4000×3000, a két él ±150 mm. */
function kontur4x3(): VonalSzakasz[] {
  const t = 150;
  const szeles = 4000;
  const magas = 3000;
  return [
    vonal(0, -t, szeles, -t),
    vonal(0, t, szeles, t),
    vonal(0, magas - t, szeles, magas - t),
    vonal(0, magas + t, szeles, magas + t),
    vonal(-t, 0, -t, magas),
    vonal(t, 0, t, magas),
    vonal(szeles - t, 0, szeles - t, magas),
    vonal(szeles + t, 0, szeles + t, magas),
  ];
}

/** Külső 4600×3600, belső 300 mm-rel beljebb. A középvonal a sarok előtt ér véget. */
function miter4x3(): VonalSzakasz[] {
  return [
    vonal(0, 0, 4600, 0),
    vonal(0, 3600, 4600, 3600),
    vonal(0, 0, 0, 3600),
    vonal(4600, 0, 4600, 3600),
    vonal(300, 300, 4300, 300),
    vonal(300, 3300, 4300, 3300),
    vonal(300, 300, 300, 3300),
    vonal(4300, 300, 4300, 3300),
  ];
}

function ajtoRes(): VonalSzakasz[] {
  return [
    vonal(0, 0, 1500, 0),
    vonal(2400, 0, 5000, 0),
    vonal(0, 300, 1500, 300),
    vonal(2400, 300, 5000, 300),
  ];
}

function kotahalo(): VonalSzakasz[] {
  const lista: VonalSzakasz[] = [];
  for (const y of [0, 500, 1000]) {
    lista.push(vonal(0, y, 4000, y));
    lista.push(vonal(0, y - 80, 0, y + 80));
    lista.push(vonal(4000, y - 80, 4000, y + 80));
    lista.push(vonal(0, y - 700, 0, y));
    lista.push(vonal(2000, y - 700, 2000, y));
    lista.push(vonal(4000, y - 700, 4000, y));
  }
  return lista;
}

function sraff(): VonalSzakasz[] {
  const lista: VonalSzakasz[] = [];
  for (let i = 0; i < 8; i++) lista.push(vonal(0, 12000 + i * 20, 2500, 12000 + i * 20));
  return lista;
}

function ivHur(): VonalSzakasz[] {
  const lista: VonalSzakasz[] = [];
  const sugar = 1500;
  for (let i = 0; i < 12; i++) {
    const a0 = (i / 12) * Math.PI;
    const a1 = ((i + 1) / 12) * Math.PI;
    lista.push(vonal(
      2000 + sugar * Math.cos(a0),
      2000 + sugar * Math.sin(a0),
      2000 + sugar * Math.cos(a1),
      2000 + sugar * Math.sin(a1),
    ));
  }
  return lista;
}
