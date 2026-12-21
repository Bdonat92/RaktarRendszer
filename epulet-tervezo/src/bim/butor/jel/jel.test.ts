import { describe, expect, it } from "vitest";
import { planSymbol, type ButorFajta, type PlanSymbol, type SymbolSegment } from "./index";

function bed(over: Partial<Parameters<typeof planSymbol>[0]> = {}) {
  return {
    kind: "AGY" as const,
    x: 5000,
    y: 2500,
    widthMm: 2000,
    depthMm: 1600,
    rotationDeg: 0,
    ...over,
  };
}

function item(
  kind: ButorFajta,
  over: Partial<Parameters<typeof planSymbol>[0]> = {},
) {
  return {
    kind,
    x: 0,
    y: 0,
    widthMm: 1000,
    depthMm: 600,
    rotationDeg: 0,
    ...over,
  };
}

function bounds(symbol: PlanSymbol) {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const segment of symbol.segments) {
    minX = Math.min(minX, segment.x1, segment.x2);
    minY = Math.min(minY, segment.y1, segment.y2);
    maxX = Math.max(maxX, segment.x1, segment.x2);
    maxY = Math.max(maxY, segment.y1, segment.y2);
  }
  return { minX, minY, maxX, maxY, width: maxX - minX, height: maxY - minY };
}

function hasPoint(segments: readonly SymbolSegment[], x: number, y: number, digits = 6): boolean {
  return segments.some((segment) =>
    near(segment.x1, segment.y1, x, y, digits) || near(segment.x2, segment.y2, x, y, digits),
  );
}

function near(x1: number, y1: number, x2: number, y2: number, digits: number): boolean {
  const tol = 10 ** -digits;
  return Math.abs(x1 - x2) <= tol && Math.abs(y1 - y2) <= tol;
}

describe("planSymbol", () => {
  it("a 2000x1600 bed rotated 90 degrees swaps the axis-aligned bounds", () => {
    const flat = bounds(planSymbol(bed({ rotationDeg: 0 })));
    const turned = bounds(planSymbol(bed({ rotationDeg: 90 })));

    expect(flat).toEqual({ minX: 4000, minY: 1700, maxX: 6000, maxY: 3300, width: 2000, height: 1600 });
    expect(turned.width).toBe(flat.height);
    expect(turned.height).toBe(flat.width);
    expect(turned).toEqual({ minX: 4200, minY: 1500, maxX: 5800, maxY: 3500, width: 1600, height: 2000 });
    expect((turned.minX + turned.maxX) / 2).toBe(5000);
    expect((turned.minY + turned.maxY) / 2).toBe(2500);
  });

  it("keeps the swapped box centred when the bed turns the other way", () => {
    const turned = bounds(planSymbol(bed({ rotationDeg: -90 })));
    expect(turned.width).toBe(1600);
    expect(turned.height).toBe(2000);
    expect(turned.minX).toBe(4200);
    expect(turned.maxY).toBe(3500);
  });

  it("draws a mattress rectangle and a pillow band on the back", () => {
    const symbol = planSymbol(bed({ x: 0, y: 0, rotationDeg: 0 }));
    expect(symbol.segments).toHaveLength(5);
    expect(symbol.label).toEqual({ text: "Ágy", x: 0, y: 0, rotationDeg: 0 });
    expect(symbol.segments).toContainEqual({ x1: -1000, y1: -800, x2: 1000, y2: -800 });
    expect(symbol.segments).toContainEqual({ x1: -1000, y1: -400, x2: 1000, y2: -400 });
    expect(bounds(symbol).height).toBe(1600);
  });

  it("draws a sofa seat plus a back band inside the footprint", () => {
    const symbol = planSymbol(item("KANAPE", { widthMm: 2200, depthMm: 900 }));
    expect(symbol.segments).toHaveLength(5);
    expect(symbol.label.text).toBe("Kanapé");
    expect(symbol.segments).toContainEqual({ x1: -1100, y1: -450, x2: 1100, y2: -450 });
    expect(symbol.segments).toContainEqual({ x1: -1100, y1: -250, x2: 1100, y2: -250 });
    expect(bounds(symbol)).toMatchObject({ width: 2200, height: 900 });
  });

  it("draws a wardrobe rectangle and a door swing arc past the front", () => {
    const symbol = planSymbol(item("SZEKRENY", { widthMm: 1200, depthMm: 600 }));
    expect(symbol.label.text).toBe("Szekrény");
    expect(symbol.segments).toContainEqual({ x1: 600, y1: 300, x2: -600, y2: 300 });
    expect(symbol.segments).toContainEqual({ x1: -600, y1: 300, x2: -600, y2: 900 });
    expect(symbol.segments).toContainEqual({ x1: 600, y1: 300, x2: 600, y2: 900 });
    const midX = -600 + 600 * Math.SQRT1_2;
    const midY = 300 + 600 * Math.SQRT1_2;
    expect(hasPoint(symbol.segments, midX, midY)).toBe(true);
    expect(bounds(symbol).maxY).toBe(900);
  });

  it("draws a table as a rectangle and a chair as a square", () => {
    const table = planSymbol(item("ASZTAL", { widthMm: 1400, depthMm: 800, x: 100, y: 50 }));
    expect(table.segments).toHaveLength(4);
    expect(table.label).toEqual({ text: "Asztal", x: 100, y: 50, rotationDeg: 0 });
    expect(bounds(table)).toMatchObject({ minX: -600, minY: -350, maxX: 800, maxY: 450, width: 1400, height: 800 });

    const chair = planSymbol(item("SZEK", { widthMm: 450, depthMm: 450, x: 20, y: 30 }));
    expect(chair.segments).toHaveLength(4);
    expect(chair.label.text).toBe("Szék");
    const box = bounds(chair);
    expect(box.width).toBe(450);
    expect(box.height).toBe(450);
    expect(box.width).toBe(box.height);
  });

  it("draws a lamp as a small circle around the plan point", () => {
    const symbol = planSymbol(item("LAMPATEST", { widthMm: 200, depthMm: 200, x: 10, y: 20 }));
    expect(symbol.segments).toHaveLength(24);
    expect(symbol.label.text).toBe("Lámpa");
    for (const segment of symbol.segments) {
      expect(Math.hypot(segment.x1 - 10, segment.y1 - 20)).toBeCloseTo(100, 6);
      expect(Math.hypot(segment.x2 - 10, segment.y2 - 20)).toBeCloseTo(100, 6);
    }
    expect(bounds(symbol)).toMatchObject({ minX: -90, minY: -80, maxX: 110, maxY: 120, width: 200, height: 200 });
  });

  it("rotates a 45 degree bed around its centre without moving the label", () => {
    const symbol = planSymbol(bed({ rotationDeg: 45 }));
    const box = bounds(symbol);
    expect(box.width).toBeCloseTo(1800 * Math.SQRT2, 5);
    expect(box.height).toBeCloseTo(1800 * Math.SQRT2, 5);
    expect((box.minX + box.maxX) / 2).toBeCloseTo(5000, 5);
    expect((box.minY + box.maxY) / 2).toBeCloseTo(2500, 5);
    expect(symbol.label).toEqual({ text: "Ágy", x: 5000, y: 2500, rotationDeg: 45 });
  });

  it("draws a bathtub oval, a corner tub arc, toilets, a shower and basins", () => {
    expect(planSymbol(item("KAD", { widthMm: 1700, depthMm: 750 })).label.text).toBe("Kád");
    expect(planSymbol(item("KAD", { widthMm: 1700, depthMm: 750 })).segments.length).toBeGreaterThan(4);
    expect(planSymbol(item("SAROKKAD", { widthMm: 1400, depthMm: 1400 })).label.text).toBe("Sarokkád");
    expect(planSymbol(item("FALIWC", { widthMm: 370, depthMm: 540 })).label.text).toBe("Fali WC");
    expect(planSymbol(item("ALLOWC", { widthMm: 380, depthMm: 680 })).segments.length).toBeGreaterThan(5);
    expect(planSymbol(item("ZUHANYZO", { widthMm: 900, depthMm: 900 })).label.text).toBe("Zuhanyzó");
    expect(planSymbol(item("FURDOBUTOR", { widthMm: 800, depthMm: 460 })).segments.length).toBeGreaterThan(4);
    expect(planSymbol(item("KEZMOSO", { widthMm: 600, depthMm: 480 })).label.text).toBe("Kézmosó");
    expect(planSymbol(item("DUPLAKEZMOSO", { widthMm: 1200, depthMm: 500 })).segments.length).toBeGreaterThan(
      planSymbol(item("KEZMOSO", { widthMm: 600, depthMm: 480 })).segments.length,
    );
    expect(planSymbol(item("CSAP", { widthMm: 160, depthMm: 200 })).label.text).toBe("Csap");
  });

  it("does not mutate the furniture and skips a non-positive size", () => {
    const source = bed();
    const frozen = Object.freeze({ ...source });
    planSymbol(frozen);
    expect(frozen).toEqual(source);

    const empty = planSymbol(bed({ widthMm: 0 }));
    expect(empty.segments).toEqual([]);
    expect(empty.label.text).toBe("Ágy");
    expect(empty.label.x).toBe(5000);
  });
});
