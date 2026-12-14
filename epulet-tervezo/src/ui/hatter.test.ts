import { describe, expect, it } from "vitest";
import { egyesitettKeret, hatterModellKerete, mmPerPixelFromMarany } from "./hatter";

describe("drawing background scale", () => {
  it("converts centimeters per pixel to millimeters per pixel", () => {
    expect(mmPerPixelFromMarany(0.05)).toBe(0.5);
    expect(mmPerPixelFromMarany(0)).toBe(0);
    expect(mmPerPixelFromMarany(Number.NaN)).toBe(0);
  });

  it("places the image top-left at the origin and extends downward", () => {
    expect(hatterModellKerete(10, 4, 0.5)).toEqual({ minX: 0, minY: -2, maxX: 5, maxY: 0 });
    expect(hatterModellKerete(0, 4, 0.5)).toBeNull();
  });

  it("keeps the plan bounds when there is no background", () => {
    const plan = { minX: 0, minY: 0, maxX: 4000, maxY: 3000 };
    expect(egyesitettKeret(plan, null)).toEqual(plan);
    expect(egyesitettKeret(plan, hatterModellKerete(10, 4, 0.5))).toEqual({
      minX: 0,
      minY: -2,
      maxX: 4000,
      maxY: 3000,
    });
  });
});
