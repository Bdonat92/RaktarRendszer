import { describe, expect, it } from "vitest";
import { falJelolt, type FalJelolt } from "./index";

const TOL_PX = 3;

describe("falJelolt", () => {
  it("üres és majdnem fehér képen nem ad jelöltet", () => {
    expect(falJelolt({
      width: 32,
      height: 24,
      pixels: new Uint8Array(32 * 24).fill(255),
      mmPerPixel: 10,
    }).candidates).toEqual([]);

    expect(falJelolt({
      width: 32,
      height: 24,
      pixels: new Uint8Array(32 * 24).fill(90),
      mmPerPixel: 10,
    }).candidates).toEqual([]);

    const dotted = new Uint8Array(32 * 24).fill(255);
    dotted[3] = 0;
    dotted[40] = 0;
    dotted[80] = 10;
    expect(falJelolt({ width: 32, height: 24, pixels: dotted, mmPerPixel: 10 }).candidates).toEqual([]);
  });

  it("érvénytelen bemeneten üres listát ad", () => {
    const pixels = new Uint8Array(16).fill(0);
    expect(falJelolt({ width: 4, height: 4, pixels, mmPerPixel: 0 }).candidates).toEqual([]);
    expect(falJelolt({ width: 4, height: 4, pixels, mmPerPixel: -2 }).candidates).toEqual([]);
    expect(falJelolt({ width: 0, height: 4, pixels, mmPerPixel: 10 }).candidates).toEqual([]);
    expect(falJelolt({ width: 8, height: 8, pixels, mmPerPixel: 10 }).candidates).toEqual([]);
  });

  it("a pár pixelnyi zaj nem fal, még ha a mm-skála hosszúra nyújtja is", () => {
    const pixels = blank(80, 40);
    for (let x = 10; x < 14; x++) pixels[12 * 80 + x] = 0;
    pixels[2] = 0;
    pixels[70] = 0;
    pixels[200] = 0;
    expect(falJelolt({ width: 80, height: 40, pixels, mmPerPixel: 10 }).candidates).toEqual([]);
    expect(falJelolt({ width: 80, height: 40, pixels, mmPerPixel: 250 }).candidates).toEqual([]);
  });

  it("a téglalap négy oldalát jelöli, a végpont a szakaszon van", () => {
    const width = 210;
    const height = 190;
    const mm = 10;
    const pixels = blank(width, height);
    hLine(pixels, width, 20, 180, 30);
    hLine(pixels, width, 20, 180, 150);
    vLine(pixels, width, 20, 30, 150);
    vLine(pixels, width, 180, 30, 150);
    const before = Uint8Array.from(pixels);

    const eredmeny = falJelolt({ width, height, pixels, mmPerPixel: mm });
    const { candidates } = eredmeny;
    expect(pixels).toEqual(before);
    expect(candidates).toHaveLength(4);
    expect(eredmeny.helyisegek).toHaveLength(1);
    expect(eredmeny.helyisegek[0].falak).toHaveLength(4);

    const pool = [...candidates];
    const top = take(pool, 20, 30, 180, 30, mm);
    const bottom = take(pool, 20, 150, 180, 150, mm);
    const left = take(pool, 20, 30, 20, 150, mm);
    const right = take(pool, 180, 30, 180, 150, mm);
    expect(pool).toEqual([]);

    for (const candidate of [top, bottom, left, right]) {
      expect(candidate.thicknessMm).toBe(0);
      expect(candidate.confidence).toBeGreaterThan(0);
      expect(candidate.confidence).toBeLessThan(0.7);
      expect(candidate.x1 === candidate.x2 || candidate.y1 === candidate.y2).toBe(true);
    }
    expect(bottom.y1).toBeGreaterThan(top.y1);
    expect(right.x1).toBeGreaterThan(left.x1);
  });

  it("két párhuzamos él egy középvonal, a vastagság az élek távolsága", () => {
    const width = 160;
    const height = 80;
    const mm = 10;
    const pixels = blank(width, height);
    hLine(pixels, width, 10, 120, 40);
    hLine(pixels, width, 10, 120, 55);

    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: mm });
    expect(candidates).toHaveLength(1);
    const candidate = candidates[0];
    const yA = 40.5 * mm;
    const yB = 55.5 * mm;
    expect(candidate.thicknessMm).toBeCloseTo(Math.abs(yB - yA), 6);
    expect(candidate.y1).toBeCloseTo((yA + yB) / 2, 6);
    expect(candidate.y2).toBeCloseTo((yA + yB) / 2, 6);
    expect(candidate.x1).toBeCloseTo(10.5 * mm, 6);
    expect(candidate.x2).toBeCloseTo(120.5 * mm, 6);
    expect(candidate.confidence).toBeGreaterThan(0.7);
    expect(candidate.confidence).toBeLessThanOrEqual(1);
  });

  it("függőleges kettős él is egy középvonal", () => {
    const width = 80;
    const height = 160;
    const mm = 8;
    const pixels = blank(width, height);
    vLine(pixels, width, 30, 12, 120);
    vLine(pixels, width, 42, 12, 120);

    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: mm });
    expect(candidates).toHaveLength(1);
    const candidate = candidates[0];
    const xA = 30.5 * mm;
    const xB = 42.5 * mm;
    expect(candidate.thicknessMm).toBeCloseTo(Math.abs(xB - xA), 6);
    expect(candidate.x1).toBeCloseTo((xA + xB) / 2, 6);
    expect(candidate.x2).toBeCloseTo((xA + xB) / 2, 6);
    expect(candidate.y1).toBeCloseTo(12.5 * mm, 6);
    expect(candidate.y2).toBeCloseTo(120.5 * mm, 6);
    expect(candidate.confidence).toBeGreaterThan(0.7);
  });

  it("egy vonal vastagsága 0, a bizalma alacsonyabb", () => {
    const width = 160;
    const height = 40;
    const mm = 10;
    const pixels = blank(width, height);
    hLine(pixels, width, 10, 120, 16);
    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: mm });
    expect(candidates).toHaveLength(1);
    expect(candidates[0].thicknessMm).toBe(0);
    expect(candidates[0].confidence).toBeGreaterThan(0);
    expect(candidates[0].confidence).toBeLessThan(0.7);
    expect(candidates[0].y1).toBeCloseTo(16.5 * mm, 6);
    expect(candidates[0].y2).toBeCloseTo(16.5 * mm, 6);
    expect(candidates[0].x1).toBeCloseTo(10.5 * mm, 6);
    expect(candidates[0].x2).toBeCloseTo(120.5 * mm, 6);
  });

  it("a vastag, kitöltött csík egy jelölt marad", () => {
    const width = 140;
    const height = 80;
    const pixels = blank(width, height);
    for (let y = 40; y <= 47; y++) hLine(pixels, width, 10, 90, y);
    const { candidates } = falJelolt({ width: width, height, pixels, mmPerPixel: 10 });
    expect(candidates).toHaveLength(1);
    expect(candidates[0].thicknessMm).toBe(0);
    expect(candidates[0].y1).toBeCloseTo(44 * 10, 6);
    expect(candidates[0].confidence).toBeLessThan(0.7);
  });

  it("a távoli párhuzamos vonalak külön falak, nulla vastagsággal", () => {
    const width = 160;
    const height = 140;
    const pixels = blank(width, height);
    hLine(pixels, width, 10, 120, 10);
    hLine(pixels, width, 10, 120, 90);
    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(candidates).toHaveLength(2);
    for (const candidate of candidates) {
      expect(candidate.thicknessMm).toBe(0);
      expect(candidate.confidence).toBeLessThan(0.7);
    }
  });

  it("ferde vonalból és vastag átlós sávból nem lesz fal", () => {
    const width = 180;
    const height = 180;
    const thin = blank(width, height);
    for (let i = 0; i < 100; i++) thin[(20 + i) * width + (20 + i)] = 0;
    expect(falJelolt({ width, height, pixels: thin, mmPerPixel: 10 }).candidates).toEqual([]);

    const thick = blank(width, height);
    for (let i = 0; i < 100; i++) {
      for (let t = 0; t < 55; t++) {
        const x = 8 + i + t;
        const y = 8 + i;
        if (x < width && y < height) thick[y * width + x] = 0;
      }
    }
    const slanted = falJelolt({ width, height, pixels: thick, mmPerPixel: 10 }).candidates;
    expect(slanted).toEqual([]);
  });

  it("a bizalom 0 és 1 között van", () => {
    const width = 160;
    const height = 80;
    const pixels = blank(width, height);
    hLine(pixels, width, 8, 140, 20);
    hLine(pixels, width, 8, 140, 36);
    vLine(pixels, width, 8, 20, 70);
    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(candidates.length).toBeGreaterThan(0);
    for (const candidate of candidates) {
      expect(candidate.confidence).toBeGreaterThan(0);
      expect(candidate.confidence).toBeLessThanOrEqual(1);
    }
  });

  it("a darknessThreshold a világosszürke vonalat kihagyja", () => {
    const width = 100;
    const height = 30;
    const pixels = blank(width, height, 255);
    hLine(pixels, width, 5, 70, 12, 100);
    const input = { width, height, pixels, mmPerPixel: 10 };
    expect(falJelolt(input).candidates).toEqual([]);
    expect(falJelolt({ ...input, darknessThreshold: 100 }).candidates).toHaveLength(1);
    hLine(pixels, width, 5, 70, 12, 80);
    expect(falJelolt(input).candidates).toHaveLength(1);
    hLine(pixels, width, 5, 70, 12, 81);
    expect(falJelolt(input).candidates).toEqual([]);
  });

  it("a minLengthMm a rövid szakaszt kihagyja, a hosszabbat megtartja", () => {
    const width = 80;
    const height = 20;
    const pixels = blank(width, height);
    hLine(pixels, width, 4, 28, 8);
    const input = { width, height, pixels, mmPerPixel: 10 };
    expect(falJelolt(input).candidates).toEqual([]);
    expect(falJelolt({ ...input, minLengthMm: 200 }).candidates).toHaveLength(1);
  });

  it("number[] képponttömböt is elfogad", () => {
    const width = 80;
    const height = 20;
    const pixels = new Array<number>(width * height).fill(255);
    for (let x = 4; x <= 60; x++) pixels[8 * width + x] = 0;
    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(candidates).toHaveLength(1);
    expect(candidates[0].thicknessMm).toBe(0);
  });

  it("a kótavonal mindkét végén rövid kereszttel nem jelölt", () => {
    const width = 120;
    const height = 40;
    const pixels = blank(width, height);
    hLine(pixels, width, 10, 90, 20);
    vLine(pixels, width, 10, 16, 24);
    vLine(pixels, width, 90, 16, 24);
    const eredmeny = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(eredmeny.candidates).toEqual([]);
    expect(eredmeny.kottaElhagyva).toBeGreaterThan(0);
  });

  it("a 40 mm-nél sűrűbb párhuzamos sraff, nem fal", () => {
    const width = 100;
    const height = 40;
    const pixels = blank(width, height);
    for (const y of [8, 10, 12, 14, 16]) hLine(pixels, width, 4, 80, y);
    const eredmeny = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(eredmeny.candidates).toEqual([]);
    expect(eredmeny.sraffElhagyva).toBeGreaterThan(0);
  });

  it("a két képpontnál nagyobb rés két jelöltre szakítja a falat", () => {
    const width = 130;
    const height = 40;
    const pixels = blank(width, height);
    for (const y of [10, 25]) {
      hLine(pixels, width, 5, 50, y);
      hLine(pixels, width, 54, 110, y);
    }
    const { candidates } = falJelolt({ width, height, pixels, mmPerPixel: 10 });
    expect(candidates).toHaveLength(2);
    for (const candidate of candidates) {
      const a = Math.min(candidate.x1, candidate.x2);
      const b = Math.max(candidate.x1, candidate.x2);
      const gap = a < 51 * 10 && b > 53 * 10;
      expect(gap).toBe(false);
    }
  });
});

function blank(width: number, height: number, value = 255): Uint8Array {
  return new Uint8Array(width * height).fill(value);
}

function hLine(pixels: Uint8Array, width: number, x0: number, x1: number, y: number, value = 0): void {
  for (let x = x0; x <= x1; x++) pixels[y * width + x] = value;
}

function vLine(pixels: Uint8Array, width: number, x: number, y0: number, y1: number, value = 0): void {
  for (let y = y0; y <= y1; y++) pixels[y * width + x] = value;
}

function take(pool: FalJelolt[], x1: number, y1: number, x2: number, y2: number, mm: number): FalJelolt {
  const index = pool.findIndex((candidate) => nearSegment(candidate, x1, y1, x2, y2, mm));
  expect(index, `nincs jelölt a (${x1},${y1})-(${x2},${y2}) szakaszon`).toBeGreaterThanOrEqual(0);
  return pool.splice(index, 1)[0];
}

function nearSegment(candidate: FalJelolt, x1: number, y1: number, x2: number, y2: number, mm: number): boolean {
  const forward = nearPoint(candidate.x1, candidate.y1, x1, y1, mm) && nearPoint(candidate.x2, candidate.y2, x2, y2, mm);
  const reverse = nearPoint(candidate.x1, candidate.y1, x2, y2, mm) && nearPoint(candidate.x2, candidate.y2, x1, y1, mm);
  return forward || reverse;
}

function nearPoint(mx: number, my: number, px: number, py: number, mm: number): boolean {
  const dx = mx / mm - px;
  const dy = my / mm - py;
  return dx * dx + dy * dy <= TOL_PX * TOL_PX;
}
