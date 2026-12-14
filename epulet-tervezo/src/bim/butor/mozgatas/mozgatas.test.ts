import { describe, expect, it } from "vitest";
import {
  BUTOR_MAX_MM,
  BUTOR_MIN_MM,
  hitButor,
  moveButor,
  resizeButor,
  rotateButor,
  type ButorEl,
  type ButorTeglalap,
} from "./index";

interface Butor extends ButorTeglalap {
  id: string;
  kind: "AGY";
  eszkozId: number | null;
  heightMm: number;
}

function bed(over: Partial<Butor> = {}): Butor {
  return {
    id: "b1",
    kind: "AGY",
    eszkozId: 5,
    x: 1000,
    y: 2000,
    widthMm: 2000,
    depthMm: 1600,
    heightMm: 450,
    rotationDeg: 0,
    ...over,
  };
}

function localToWorld(butor: ButorTeglalap, localX: number, localY: number) {
  const t = (butor.rotationDeg * Math.PI) / 180;
  const cos = Math.cos(t);
  const sin = Math.sin(t);
  return {
    x: butor.x + localX * cos - localY * sin,
    y: butor.y + localX * sin + localY * cos,
  };
}

describe("moveButor", () => {
  it("shifts the centre in plan millimetres and keeps size, rotation and identity", () => {
    const butor = bed();
    const moved = moveButor(butor, 300, -50);
    expect(moved).toMatchObject({
      id: "b1",
      kind: "AGY",
      eszkozId: 5,
      x: 1300,
      y: 1950,
      widthMm: 2000,
      depthMm: 1600,
      heightMm: 450,
      rotationDeg: 0,
    });
    expect(butor).toMatchObject({ x: 1000, y: 2000 });
  });

  it("returns the same object when the delta cannot move it", () => {
    const butor = bed();
    expect(moveButor(butor, 0, 0)).toBe(butor);
    expect(moveButor(butor, Number.NaN, 10)).toBe(butor);
    expect(moveButor(butor, 10, Number.POSITIVE_INFINITY)).toBe(butor);
    const broken = bed({ x: Number.NaN });
    expect(moveButor(broken, 10, 0)).toBe(broken);
  });
});

describe("resizeButor", () => {
  it("grows the east edge along +X and keeps the west edge", () => {
    const butor = bed();
    const west = localToWorld(butor, -butor.widthMm / 2, 0);
    const resized = resizeButor(butor, "E", 400, 250);
    expect(resized.widthMm).toBe(2400);
    expect(resized.depthMm).toBe(1600);
    expect(resized.rotationDeg).toBe(0);
    expect(resized.x).toBe(1200);
    expect(resized.y).toBe(2000);
    expect(resized.heightMm).toBe(450);
    expect(localToWorld(resized, -resized.widthMm / 2, 0)).toEqual(west);
    expect(butor.widthMm).toBe(2000);
  });

  it("grows the west edge along −X and keeps the east edge", () => {
    const butor = bed();
    const east = localToWorld(butor, butor.widthMm / 2, 40);
    const resized = resizeButor(butor, "W", -300, 0);
    expect(resized.widthMm).toBe(2300);
    expect(resized.x).toBe(850);
    expect(localToWorld(resized, resized.widthMm / 2, 40)).toEqual(east);
  });

  it("grows north and south along depth and keeps the opposite edge", () => {
    const butor = bed();
    const south = localToWorld(butor, 10, -butor.depthMm / 2);
    const north = resizeButor(butor, "N", 80, 200);
    expect(north.depthMm).toBe(1800);
    expect(north.widthMm).toBe(2000);
    expect(north.y).toBe(2100);
    expect(north.x).toBe(1000);
    expect(localToWorld(north, 10, -north.depthMm / 2)).toEqual(south);

    const northEdge = localToWorld(butor, -20, butor.depthMm / 2);
    const southGrown = resizeButor(butor, "S", 0, -100);
    expect(southGrown.depthMm).toBe(1700);
    expect(southGrown.y).toBe(1950);
    expect(localToWorld(southGrown, -20, southGrown.depthMm / 2)).toEqual(northEdge);
  });

  it("ignores a drag tangent to the edge", () => {
    const butor = bed();
    expect(resizeButor(butor, "E", 0, 500)).toBe(butor);
    expect(resizeButor(butor, "N", 500, 0)).toBe(butor);
  });

  it("clamps a side to 50..6000 and still pins the opposite edge", () => {
    expect(BUTOR_MIN_MM).toBe(50);
    expect(BUTOR_MAX_MM).toBe(6000);
    const narrow = bed({ widthMm: 80, x: 0, y: 0 });
    const west = localToWorld(narrow, -narrow.widthMm / 2, 0);
    const shrunk = resizeButor(narrow, "E", -1000, 0);
    expect(shrunk.widthMm).toBe(50);
    expect(localToWorld(shrunk, -shrunk.widthMm / 2, 0)).toEqual(west);

    const wide = bed({ widthMm: 5900, x: 0, y: 0 });
    const pinned = localToWorld(wide, -wide.widthMm / 2, 0);
    const grown = resizeButor(wide, "E", 500, 0);
    expect(grown.widthMm).toBe(6000);
    expect(localToWorld(grown, -grown.widthMm / 2, 0)).toEqual(pinned);

    const atMin = bed({ widthMm: 50 });
    expect(resizeButor(atMin, "E", -20, 0)).toBe(atMin);
    const atMax = bed({ depthMm: 6000 });
    expect(resizeButor(atMax, "N", 0, 20)).toBe(atMax);
  });

  it("resizes a rotated edge along its outward normal", () => {
    const butor = bed({ x: 1000, y: 2000, widthMm: 800, depthMm: 400, rotationDeg: 90 });
    const west = localToWorld(butor, -butor.widthMm / 2, 0);
    const east = resizeButor(butor, "E", 30, 100);
    expect(east.widthMm).toBe(900);
    expect(east.depthMm).toBe(400);
    expect(east.x).toBeCloseTo(1000, 6);
    expect(east.y).toBeCloseTo(2050, 6);
    const pinnedWest = localToWorld(east, -east.widthMm / 2, 0);
    expect(pinnedWest.x).toBeCloseTo(west.x, 6);
    expect(pinnedWest.y).toBeCloseTo(west.y, 6);

    const south = localToWorld(butor, 0, -butor.depthMm / 2);
    const north = resizeButor(butor, "N", -80, 25);
    expect(north.depthMm).toBe(480);
    expect(north.widthMm).toBe(800);
    expect(north.x).toBeCloseTo(960, 6);
    expect(north.y).toBeCloseTo(2000, 6);
    expect(localToWorld(north, 0, -north.depthMm / 2).x).toBeCloseTo(south.x, 6);
    expect(localToWorld(north, 0, -north.depthMm / 2).y).toBeCloseTo(south.y, 6);
  });

  it("projects a diagonal drag onto the 45 degree east normal", () => {
    const butor = bed({ x: 0, y: 0, widthMm: 1000, depthMm: 400, rotationDeg: 45 });
    const west = localToWorld(butor, -500, 0);
    const resized = resizeButor(butor, "E", 100, 0);
    const along = 100 * Math.SQRT1_2;
    expect(resized.widthMm).toBeCloseTo(1000 + along, 6);
    expect(resized.depthMm).toBe(400);
    expect(resized.x).toBeCloseTo((along / 2) * Math.SQRT1_2, 6);
    expect(resized.y).toBeCloseTo((along / 2) * Math.SQRT1_2, 6);
    const pinned = localToWorld(resized, -resized.widthMm / 2, 0);
    expect(pinned.x).toBeCloseTo(west.x, 5);
    expect(pinned.y).toBeCloseTo(west.y, 5);
    expect(resizeButor(butor, "E", -100, 100).widthMm).toBeCloseTo(1000, 6);
  });

  it("returns the same object for an unknown edge or a non-finite drag", () => {
    const butor = bed();
    expect(resizeButor(butor, "Q" as ButorEl, 100, 0)).toBe(butor);
    expect(resizeButor(butor, "E", Number.NaN, 10)).toBe(butor);
    expect(resizeButor(bed({ rotationDeg: Number.NaN }), "N", 0, 10).rotationDeg).toBeNaN();
  });
});

describe("rotateButor", () => {
  it("adds degrees around the centre and wraps into [0, 360)", () => {
    const butor = bed({ rotationDeg: 20 });
    const turned = rotateButor(butor, 90);
    expect(turned.rotationDeg).toBe(110);
    expect(turned.x).toBe(1000);
    expect(turned.y).toBe(2000);
    expect(turned.widthMm).toBe(2000);
    expect(turned.depthMm).toBe(1600);
    expect(turned.heightMm).toBe(450);
    expect(butor.rotationDeg).toBe(20);
    expect(rotateButor(bed({ rotationDeg: 270 }), 180).rotationDeg).toBe(90);
    expect(rotateButor(bed(), -90).rotationDeg).toBe(270);
    expect(rotateButor(bed({ rotationDeg: 10 }), 3620).rotationDeg).toBe(30);
  });

  it("returns the same object when the angle does not change", () => {
    const butor = bed({ rotationDeg: 15 });
    expect(rotateButor(butor, 0)).toBe(butor);
    expect(rotateButor(butor, 360)).toBe(butor);
    expect(rotateButor(butor, Number.NaN)).toBe(butor);
    const upright = bed();
    expect(rotateButor(upright, 720)).toBe(upright);
  });
});

describe("hitButor", () => {
  it("hits the interior and the boundary of an axis-aligned rectangle", () => {
    const butor = bed({ x: 0, y: 0, widthMm: 200, depthMm: 100, rotationDeg: 0 });
    expect(hitButor(butor, 0, 0)).toBe(true);
    expect(hitButor(butor, 99, 49)).toBe(true);
    expect(hitButor(butor, 100, 50)).toBe(true);
    expect(hitButor(butor, 100, 0)).toBe(true);
    expect(hitButor(butor, 0, -50)).toBe(true);
    expect(hitButor(butor, 101, 0)).toBe(false);
    expect(hitButor(butor, 0, 51)).toBe(false);
    expect(hitButor(butor, -100, 50)).toBe(true);
    expect(hitButor(butor, -101, 50)).toBe(false);
  });

  it("uses the rotated rectangle, not its axis-aligned bounds", () => {
    const square = bed({ x: 0, y: 0, widthMm: 200, depthMm: 200, rotationDeg: 0 });
    expect(hitButor(square, 100, 100)).toBe(true);
    const turned = rotateButor(square, 45);
    expect(hitButor(turned, 100, 100)).toBe(false);
    const corner = localToWorld(turned, 100, 100);
    expect(hitButor(turned, corner.x, corner.y)).toBe(true);
    expect(hitButor(turned, corner.x + 2, corner.y + 2)).toBe(false);
    expect(hitButor(turned, 0, 0)).toBe(true);

    const bar = bed({ x: 0, y: 0, widthMm: 200, depthMm: 20, rotationDeg: 90 });
    expect(hitButor(bar, 0, 100)).toBe(true);
    expect(hitButor(bar, 0, 101)).toBe(false);
    expect(hitButor(bar, 10, 0)).toBe(true);
    expect(hitButor(bar, 11, 0)).toBe(false);
    expect(hitButor(bar, 100, 0)).toBe(false);
  });

  it("rejects a non-finite point and a non-positive size", () => {
    const butor = bed();
    expect(hitButor(butor, Number.NaN, 0)).toBe(false);
    expect(hitButor(butor, 0, Number.POSITIVE_INFINITY)).toBe(false);
    expect(hitButor(bed({ widthMm: 0 }), 1000, 2000)).toBe(false);
    expect(hitButor(bed({ depthMm: -10 }), 1000, 2000)).toBe(false);
  });
});
