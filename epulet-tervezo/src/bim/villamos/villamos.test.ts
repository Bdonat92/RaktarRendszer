import { describe, expect, it } from "vitest";
import { addNode, addRoute, addWall, emptyModel } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import type { BuildingModel, WallDraft } from "../../model/types";
import {
  ELECTRICAL_KINDS,
  WALL_FACE_SNAP_MM,
  addVillamosRoute,
  moveDevice,
  placeDevice,
  snapToWallFace,
} from "./villamos";

function box(thicknessMm = 200): BuildingModel {
  let model = emptyModel("szoba");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  const draft: WallDraft = {
    eszkozId: null,
    discipline: "FALAZAT",
    thicknessMm,
    heightMm: 2700,
  };
  model = addWall(model, ["n1", "n2"], { ...draft, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...draft, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...draft, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...draft, id: "w4" });
  return model;
}

describe("wall face snap", () => {
  it("snaps to the inner face within 200 mm and keeps the point off the centreline", () => {
    const model = box(200);
    const hit = snapToWallFace(model, 2000, 0);
    expect(WALL_FACE_SNAP_MM).toBe(200);
    expect(hit).toEqual({ x: 2000, y: 100, wallId: "w1", distanceMm: 100 });
  });

  it("snaps at exactly 200 mm and leaves a farther point where it was", () => {
    const model = box(200);
    expect(snapToWallFace(model, 2000, 300)).toMatchObject({ x: 2000, y: 100, wallId: "w1", distanceMm: 200 });
    expect(snapToWallFace(model, 2000, 301)).toBeNull();
  });

  it("uses the second segment of a polyline wall, not the centreline", () => {
    let model = emptyModel("törött fal");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 3000, 0, "n2");
    model = addNode(model, 3000, 2000, "n3");
    model = addWall(model, ["n1", "n2", "n3"], {
      id: "w1",
      eszkozId: null,
      discipline: "FALAZAT",
      thicknessMm: 80,
      heightMm: 2700,
    });
    const hit = snapToWallFace(model, 3100, 1000);
    expect(hit).toEqual({ x: 3040, y: 1000, wallId: "w1", distanceMm: 60 });
  });

  it("projects a diagonal wall onto the face 100 mm off the centreline", () => {
    let model = emptyModel("ferde");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 3000, 4000, "n2");
    model = addWall(model, ["n1", "n2"], {
      id: "w1",
      eszkozId: null,
      discipline: "FALAZAT",
      thicknessMm: 200,
      heightMm: 2700,
    });
    const hit = snapToWallFace(model, 1300, 2150);
    expect(hit).not.toBeNull();
    expect(hit!.wallId).toBe("w1");
    expect(hit!.distanceMm).toBeCloseTo(150, 5);
    expect(Math.hypot(hit!.x - 1500, hit!.y - 2000)).toBeCloseTo(100, 5);
    expect(hit!.x).toBeCloseTo(1420, 4);
    expect(hit!.y).toBeCloseTo(2060, 4);
  });
});

describe("place and move electrical devices", () => {
  it.each(ELECTRICAL_KINDS)("places %s with eszkozId on the wall face", (kind) => {
    const source = box();
    const placed = placeDevice(source, { kind, x: 2000, y: 250, eszkozId: 21, id: "e1" });
    const roomId = detectRooms(source)[0].id;
    expect(source.electrical).toHaveLength(0);
    expect(placed.electrical).toEqual([
      { id: "e1", roomId, eszkozId: 21, kind, x: 2000, y: 100 },
    ]);
  });

  it("stores a free plan point when no face is within 200 mm", () => {
    const source = box();
    const placed = placeDevice(source, { kind: "LAMPA", x: 2000, y: 1500, eszkozId: null });
    expect(placed.electrical[0]).toMatchObject({
      kind: "LAMPA",
      eszkozId: null,
      x: 2000,
      y: 1500,
      roomId: detectRooms(source)[0].id,
    });
  });

  it("does not snap a centreline click when the face is farther than 200 mm", () => {
    const placed = placeDevice(box(500), {
      kind: "SZEKRENY",
      x: 2000,
      y: 0,
      eszkozId: 4,
      id: "e1",
    });
    expect(placed.electrical[0]).toMatchObject({ kind: "SZEKRENY", eszkozId: 4, x: 2000, y: 0 });
  });

  it("keeps an explicit room id", () => {
    const placed = placeDevice(emptyModel(), {
      kind: "DUGALJ",
      x: 10,
      y: 20,
      eszkozId: 5,
      roomId: "r-sajat",
    });
    expect(placed.electrical[0]).toMatchObject({ roomId: "r-sajat", x: 10, y: 20, eszkozId: 5 });
  });

  it("rejects a non-finite point without changing the model", () => {
    const source = emptyModel();
    expect(placeDevice(source, { kind: "DUGALJ", x: Number.NaN, y: 0, eszkozId: 1 })).toBe(source);
  });

  it("updates only x and y when a device moves, including a snap", () => {
    const placed = placeDevice(box(), {
      kind: "KAPCSZO",
      x: 2000,
      y: 1500,
      eszkozId: 8,
      id: "e1",
    });
    const roomId = placed.electrical[0].roomId;
    const moved = moveDevice(placed, "e1", 2000, -40);
    expect(moved.electrical).toHaveLength(1);
    expect(moved.electrical[0]).toEqual({
      id: "e1",
      kind: "KAPCSZO",
      eszkozId: 8,
      roomId,
      x: 2000,
      y: -100,
    });
    expect(placed.electrical[0]).toMatchObject({ x: 2000, y: 1500, eszkozId: 8, roomId });
    expect(moved.walls).toHaveLength(placed.walls.length);
    expect(moved.routes).toEqual(placed.routes);
  });

  it("stores the given coordinates when the move is far from every face", () => {
    const placed = placeDevice(box(), { kind: "LAMPA", x: 2000, y: 1500, eszkozId: 2, id: "e1" });
    const withSecond = placeDevice(placed, { kind: "DUGALJ", x: 2500, y: 1500, eszkozId: 3, id: "e2" });
    const moved = moveDevice(withSecond, "e2", 1800, 1600);
    expect(moved.electrical.map((device) => device.id)).toEqual(["e1", "e2"]);
    expect(moved.electrical[0]).toEqual(withSecond.electrical[0]);
    expect(moved.electrical[1]).toMatchObject({
      id: "e2",
      kind: "DUGALJ",
      eszkozId: 3,
      x: 1800,
      y: 1600,
      roomId: withSecond.electrical[1].roomId,
    });
  });

  it("leaves the model untouched when the device is missing or the point is not finite", () => {
    const placed = placeDevice(emptyModel(), { kind: "DUGALJ", x: 1, y: 2, eszkozId: 1, id: "e1" });
    expect(moveDevice(placed, "nincs", 5, 5)).toBe(placed);
    expect(moveDevice(placed, "e1", Number.NaN, 5)).toBe(placed);
    expect(moveDevice(placed, "e1", 1, 2)).toBe(placed);
  });
});

describe("villamos polyline", () => {
  it("stores a VILLAMOS polyline with eszkozId and leaves other routes", () => {
    let model = box();
    model = addRoute(model, {
      id: "p1",
      eszkozId: null,
      system: "VIZ",
      points: [
        { x: 0, y: 0 },
        { x: 10, y: 0 },
      ],
    });
    const points = [
      { x: 100, y: 200 },
      { x: 1100, y: 200 },
      { x: 1100, y: 700 },
    ];
    const next = addVillamosRoute(model, points, 9);
    points[0].x = 999;
    expect(model.routes).toHaveLength(1);
    expect(next.routes).toHaveLength(2);
    expect(next.routes[0].system).toBe("VIZ");
    expect(next.routes[1]).toEqual({
      id: "p2",
      eszkozId: 9,
      system: "VILLAMOS",
      points: [
        { x: 100, y: 200 },
        { x: 1100, y: 200 },
        { x: 1100, y: 700 },
      ],
    });
  });

  it("does not add a route from fewer than two finite points", () => {
    const model = emptyModel();
    expect(addVillamosRoute(model, [{ x: 1, y: 1 }], 1)).toBe(model);
    expect(addVillamosRoute(model, [{ x: Number.NaN, y: 0 }, { x: 1, y: 1 }], 1)).toBe(model);
  });
});
