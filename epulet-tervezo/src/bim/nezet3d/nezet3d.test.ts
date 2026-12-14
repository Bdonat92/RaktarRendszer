import { describe, expect, it } from "vitest";
import { addRoute, emptyModel, withRoofs } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, Roof, Route } from "../../model/types";
import {
  clipRangeMm,
  DEFAULT_VIEW3D_VISIBILITY,
  drawnView3d,
  maxWallHeightMm,
  type View3dVisibility,
} from "./nezet3d";

const ROOF: Roof = {
  id: "t1",
  kind: "NYEREG",
  eszkozId: null,
  roomIds: [],
  pitchPermille: 300,
  eaveMm: 0,
};

const MEP: Route["system"][] = ["LEFOLYO", "FUTES", "SZELLOZES"];

function hidden(layer: keyof View3dVisibility): View3dVisibility {
  return { ...DEFAULT_VIEW3D_VISIBILITY, [layer]: false };
}

function furnished(): BuildingModel {
  let model = withRoofs(sampleModel(), [ROOF]);
  model = addRoute(model, {
    id: "k1",
    eszkozId: null,
    system: "VILLAMOS",
    points: [
      { x: 0, y: 0 },
      { x: 1000, y: 0 },
    ],
  });
  MEP.forEach((system, index) => {
    model = addRoute(model, {
      id: `g${index + 1}`,
      eszkozId: null,
      system,
      points: [
        { x: 0, y: 500 },
        { x: 1000, y: 500 },
      ],
    });
  });
  return model;
}

describe("nezet3d", () => {
  it("draws every visible layer and leaves the section off by default", () => {
    const model = furnished();
    const before = JSON.stringify(model);
    const roomId = detectRooms(model)[0].id;
    const view = drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY);
    expect(view.ids).toEqual(["w1", "w2", "w3", "w4", "o1", roomId, "t1", "e1", "p1", "k1", "g1", "g2", "g3"]);
    expect(view.clip).toBeNull();
    expect(view.maxWallHeightMm).toBe(2700);
    expect(drawnView3d(model).clip).toBeNull();
    expect(JSON.stringify(model)).toBe(before);
    expect(model).not.toHaveProperty("clip");
  });

  it("hides one layer and keeps the others", () => {
    const model = furnished();
    const roomId = detectRooms(model)[0].id;
    expect(drawnView3d(model, hidden("falak")).ids).not.toContain("w1");
    expect(drawnView3d(model, hidden("falak")).ids).toContain(roomId);
    expect(drawnView3d(model, hidden("teto")).ids).not.toContain("t1");
    expect(drawnView3d(model, hidden("teto")).ids).toContain("w1");
    expect(drawnView3d(model, hidden("padlo")).ids).not.toContain(roomId);
    expect(drawnView3d(model, hidden("padlo")).ids).toContain("t1");
    expect(drawnView3d(model, hidden("nyilasok")).ids).not.toContain("o1");
    expect(drawnView3d(model, hidden("nyilasok")).ids).toContain("w1");
  });

  it("splits electrical devices and cable routes from mechanical routes", () => {
    const model = furnished();
    const electricalOff = drawnView3d(model, hidden("villamos")).ids;
    expect(electricalOff).not.toContain("e1");
    expect(electricalOff).not.toContain("k1");
    expect(electricalOff).toEqual(expect.arrayContaining(["p1", "g1", "g2", "g3", "w1"]));

    const mechanicalOff = drawnView3d(model, hidden("gepeszet")).ids;
    expect(mechanicalOff).toEqual(expect.arrayContaining(["e1", "k1", "w1"]));
    for (const id of ["p1", "g1", "g2", "g3"]) expect(mechanicalOff).not.toContain(id);
  });

  it("clamps an active section to 0..max wall height", () => {
    const model = sampleModel();
    expect(maxWallHeightMm(model)).toBe(2700);
    expect(maxWallHeightMm(emptyModel())).toBe(0);
    expect(clipRangeMm(null, 2700)).toBeNull();
    expect(clipRangeMm(undefined, 2700)).toBeNull();
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, null).clip).toBeNull();
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, -20).clip).toEqual({ minMm: 0, maxMm: 0 });
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 0).clip).toEqual({ minMm: 0, maxMm: 0 });
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 1200).clip).toEqual({ minMm: 0, maxMm: 1200 });
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 4000).clip).toEqual({ minMm: 0, maxMm: 2700 });
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, Number.NaN).clip).toEqual({ minMm: 0, maxMm: 0 });
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 100).clip).toEqual({ minMm: 0, maxMm: 100 });
    expect(drawnView3d(emptyModel(), DEFAULT_VIEW3D_VISIBILITY, 100).clip).toEqual({ minMm: 0, maxMm: 0 });
    expect(clipRangeMm(100, Number.NaN)).toEqual({ minMm: 0, maxMm: 0 });
    expect(clipRangeMm(100, 0)).toEqual({ minMm: 0, maxMm: 0 });
  });

  it("keeps element ids when the plane cuts through them", () => {
    const model = sampleModel();
    const open = drawnView3d(model);
    const cut = drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 500);
    expect(cut.ids).toEqual(open.ids);
    expect(cut.ids).toEqual(expect.arrayContaining(["w1", "o1", "e1", "p1"]));
    expect(cut.clip).toEqual({ minMm: 0, maxMm: 500 });
  });

  it("ignores non-finite wall heights when clamping", () => {
    const model = emptyModel();
    model.walls.push(
      { id: "a", eszkozId: null, discipline: "FALAZAT", thicknessMm: 100, heightMm: Number.NaN, nodeIds: [] },
      { id: "b", eszkozId: null, discipline: "FALAZAT", thicknessMm: 100, heightMm: Number.POSITIVE_INFINITY, nodeIds: [] },
      { id: "c", eszkozId: null, discipline: "FALAZAT", thicknessMm: 100, heightMm: -40, nodeIds: [] },
      { id: "d", eszkozId: null, discipline: "FALAZAT", thicknessMm: 100, heightMm: 1800, nodeIds: [] },
    );
    expect(maxWallHeightMm(model)).toBe(1800);
    expect(drawnView3d(model, DEFAULT_VIEW3D_VISIBILITY, 5000).clip).toEqual({ minMm: 0, maxMm: 1800 });
    const off: View3dVisibility = {
      falak: false,
      teto: false,
      padlo: false,
      nyilasok: false,
      villamos: false,
      gepeszet: false,
    };
    expect(drawnView3d(model, off, 900).ids).toEqual([]);
    expect(drawnView3d(model, off, 900).clip).toEqual({ minMm: 0, maxMm: 900 });
  });
});
