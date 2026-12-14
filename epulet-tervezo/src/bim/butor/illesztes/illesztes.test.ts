import { describe, expect, it } from "vitest";
import { addNode, addWall, emptyModel } from "../../../model/mutate";
import type { BuildingModel, WallDraft } from "../../../model/types";
import type { ButorTeglalap } from "../mozgatas";
import { BUTOR_ILLESZTES_MM, illesztButor } from "./index";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

interface Szekreny extends ButorTeglalap {
  id: string;
  kind: "SZEKRENY";
  eszkozId: number | null;
  heightMm: number;
}

/** 4 m × 3 m helyiség, 300 mm-es falak. A belső sík 150 mm-re van a középvonaltól. */
function rectangle(): BuildingModel {
  let model = emptyModel("téglalap");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
  return model;
}

function wardrobe(over: Partial<Szekreny> = {}): Szekreny {
  return {
    id: "sz1",
    kind: "SZEKRENY",
    eszkozId: 12,
    x: 2000,
    y: 600,
    widthMm: 1200,
    depthMm: 600,
    heightMm: 2100,
    rotationDeg: 0,
    ...over,
  };
}

describe("wardrobe on a rectangular room", () => {
  it("snaps the back edge to the inner face and points the depth axis into the room", () => {
    const model = rectangle();
    const dropped = wardrobe();
    const placed = illesztButor(model, dropped);

    expect(BUTOR_ILLESZTES_MM).toBe(300);
    // Hátél y = 600 − 300 = 300, belső sík y = 150, rés 150 mm.
    // Középpont a síkon: 150 + 300. A déli falnál a mélység +Y, rotation 0.
    expect(placed).toMatchObject({
      id: "sz1",
      kind: "SZEKRENY",
      eszkozId: 12,
      x: 2000,
      y: 450,
      widthMm: 1200,
      depthMm: 600,
      heightMm: 2100,
      rotationDeg: 0,
    });
    expect(dropped.y).toBe(600);
    expect(placed.y).not.toBe(300);
  });

  it("aligns each wall so the depth axis faces away from that wall", () => {
    const model = rectangle();
    expect(illesztButor(model, wardrobe({ x: 1800, y: 2450, rotationDeg: 180 }))).toMatchObject({
      x: 1800,
      y: 2550,
      rotationDeg: 180,
    });
    expect(illesztButor(model, wardrobe({ x: 3470, y: 1500, rotationDeg: 90 }))).toMatchObject({
      x: 3550,
      y: 1500,
      rotationDeg: 90,
    });
    expect(illesztButor(model, wardrobe({ x: 490, y: 1600, rotationDeg: 270 }))).toMatchObject({
      x: 450,
      y: 1600,
      rotationDeg: 270,
    });
  });

  it("turns a skewed wardrobe flush when its back midpoint is within 300 mm", () => {
    const model = rectangle();
    const rad = (10 * Math.PI) / 180;
    const back = { x: 2000, y: 250 };
    const half = 300;
    const placed = illesztButor(model, wardrobe({
      x: back.x + -Math.sin(rad) * half,
      y: back.y + Math.cos(rad) * half,
      rotationDeg: 10,
    }));
    expect(placed.x).toBeCloseTo(2000, 6);
    expect(placed.y).toBeCloseTo(450, 6);
    expect(placed.rotationDeg).toBe(0);
  });

  it("snaps at exactly 300 mm and leaves a farther wardrobe where it was", () => {
    const model = rectangle();
    const onLimit = wardrobe({ y: 750 });
    const beyond = wardrobe({ y: 751 });
    expect(illesztButor(model, onLimit)).toMatchObject({ x: 2000, y: 450, rotationDeg: 0 });
    expect(illesztButor(model, beyond)).toBe(beyond);
  });

  it("keeps the same object when snap is false", () => {
    const model = rectangle();
    const dropped = wardrobe({ rotationDeg: 12 });
    expect(illesztButor(model, dropped, { snap: false })).toBe(dropped);
    expect(dropped).toMatchObject({ x: 2000, y: 600, rotationDeg: 12 });
  });

  it("does not move a wardrobe already sitting on the inner face", () => {
    const model = rectangle();
    const flush = wardrobe({ y: 450, rotationDeg: 0 });
    expect(illesztButor(model, flush)).toBe(flush);
  });

  it("uses the inner face, not the centreline, when the back sits on the centreline", () => {
    const model = rectangle();
    const placed = illesztButor(model, wardrobe({ y: 300, rotationDeg: 0 }));
    expect(placed).toMatchObject({ x: 2000, y: 450, rotationDeg: 0 });
  });

  it("breaks a corner tie toward the smaller wall id", () => {
    const model = rectangle();
    const placed = illesztButor(model, wardrobe({ x: 200, y: 500, rotationDeg: 0 }));
    expect(placed).toMatchObject({ x: 200, y: 450, rotationDeg: 0 });
  });

  it("does not snap when the wall does not close a room", () => {
    let model = emptyModel("egy fal");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
    const dropped = wardrobe({ y: 400 });
    expect(illesztButor(model, dropped)).toBe(dropped);
  });
});
