import { describe, expect, it } from "vitest";
import {
  egyesitettKeret,
  hatterYElojel,
  kepernyoYModellbol,
  modellbolKeppont,
  hatterModellKerete,
  lapIllesztes,
  mmPerPixelFromCentimeterSpan,
  mmPerPixelFromMarany,
} from "./hatter";

describe("drawing background scale", () => {
  it("converts centimeters per pixel to millimeters per pixel", () => {
    expect(mmPerPixelFromMarany(0.05)).toBe(0.5);
    expect(mmPerPixelFromMarany(0)).toBe(0);
    expect(mmPerPixelFromMarany(Number.NaN)).toBe(0);
  });

  it("scales two clicks and a centimetre length to millimetres per pixel", () => {
    expect(mmPerPixelFromCentimeterSpan(100, 200)).toBe(5);
    expect(mmPerPixelFromCentimeterSpan(50, 100)).toBe(5);
    expect(mmPerPixelFromCentimeterSpan(0, 100)).toBe(0);
    expect(mmPerPixelFromCentimeterSpan(100, 0)).toBe(0);
  });

  it("places the image top-left at the origin and extends downward in +Y", () => {
    expect(hatterModellKerete(10, 4, 0.5)).toEqual({ minX: 0, minY: 0, maxX: 5, maxY: 2 });
    expect(hatterModellKerete(0, 4, 0.5)).toBeNull();
  });

  it("keeps the plan bounds when there is no background", () => {
    const plan = { minX: 0, minY: 0, maxX: 4000, maxY: 3000 };
    expect(egyesitettKeret(plan, null)).toEqual(plan);
    expect(egyesitettKeret(plan, hatterModellKerete(10, 4, 0.5))).toEqual(plan);
  });

  it("fits the sheet into the view with a small margin", () => {
    const frame = hatterModellKerete(1000, 500, 1);
    expect(frame).toEqual({ minX: 0, minY: 0, maxX: 1000, maxY: 500 });
    const view = lapIllesztes(frame!, 800, 600, 20);
    expect(1000 * view.scale).toBeCloseTo(760, 5);
    expect(view.ox).toBeCloseTo(20, 5);
    const bottom = view.oy + 500 * view.scale;
    expect(view.oy).toBeCloseTo(600 - bottom, 5);
    expect(view.oy).toBeGreaterThan(20);
  });

  it("maps 1000 mm along +Y to 2000 image pixels downward, not negative canvas space", () => {
    expect(modellbolKeppont(0, 1000, 0.5)).toEqual({ x: 0, y: 2000 });
    const frame = hatterModellKerete(2, 4000, 0.5);
    expect(frame).toEqual({ minX: 0, minY: 0, maxX: 1, maxY: 2000 });
    const top = kepernyoYModellbol(80, 0, 1, true);
    expect(kepernyoYModellbol(80, 1000, 1, true) - top).toBe(1000);
    expect(hatterYElojel(true)).toBe(1);
    expect(kepernyoYModellbol(80, 3000, 1, false)).toBeLessThan(kepernyoYModellbol(80, 0, 1, false));
  });
});
