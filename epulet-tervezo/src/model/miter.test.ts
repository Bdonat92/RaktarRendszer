import { describe, expect, it } from "vitest";
import { outlineLoops, pointInPolygon, wallFootprints } from "./geometry";
import { addNode, addWall, emptyModel } from "./mutate";
import type { WallDraft } from "./types";

const WALL: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 200,
  heightMm: 2700,
  eszkozId: null,
};

describe("mitered wall corners", () => {
  it("fills the outer corner of an L instead of leaving a square notch", () => {
    let model = emptyModel("sarok");
    model = addNode(model, 0, 0, "n0");
    model = addNode(model, 1000, 0, "n1");
    model = addNode(model, 0, 1000, "n2");
    model = addWall(model, ["n0", "n1"], { ...WALL, id: "w1" });
    model = addWall(model, ["n0", "n2"], { ...WALL, id: "w2" });

    const footprints = wallFootprints(model);
    const half = WALL.thicknessMm / 2;
    const loops = outlineLoops(footprints.map((item) => item.polygon));
    const corner = loops.flat().find((point) => Math.hypot(point.x + half, point.y + half) < 0.5);
    expect(corner).toBeTruthy();

    const loop = loops.find((item) => item.some((point) => Math.hypot(point.x + half, point.y + half) < 0.5));
    expect(loop).toBeTruthy();
    const index = loop!.findIndex((point) => Math.hypot(point.x + half, point.y + half) < 0.5);
    const prev = loop![(index - 1 + loop!.length) % loop!.length];
    const next = loop![(index + 1) % loop!.length];
    const e1 = { x: prev.x - corner!.x, y: prev.y - corner!.y };
    const e2 = { x: next.x - corner!.x, y: next.y - corner!.y };
    expect(Math.abs(e1.x * e2.x + e1.y * e2.y)).toBeLessThan(1);
    expect(Math.abs(e1.x) < 0.5 || Math.abs(e1.y) < 0.5).toBe(true);
    expect(Math.abs(e2.x) < 0.5 || Math.abs(e2.y) < 0.5).toBe(true);

    const covered = (x: number, y: number) => footprints.some((item) => pointInPolygon(x, y, item.polygon));
    expect(covered(-half + 10, -10)).toBe(true);
    expect(covered(-10, -half + 10)).toBe(true);
    expect(covered(-half * 0.8, -half * 0.2)).toBe(true);
    expect(covered(-half * 0.2, -half * 0.8)).toBe(true);
  });
});
