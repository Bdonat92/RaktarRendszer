import { describe, expect, it } from "vitest";
import { addNode, addOpening, addWall, emptyModel } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import type { BuildingModel, Room, WallDraft } from "../../model/types";
import { assignFinish, innerFaceAreaM2 } from "./felulet";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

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

function onlyRoom(model: BuildingModel): Room {
  const rooms = detectRooms(model);
  expect(rooms).toHaveLength(1);
  return rooms[0];
}

describe("inner face area", () => {
  it("measures the clear inner face and deducts an opening only where it overlaps", () => {
    const placed = addOpening(rectangle(), {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 500,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const room = onlyRoom(placed.model);

    // 300 mm walls: long inner face 3700 mm, short 2700 mm, height 2700 mm.
    // Door 900×2100 sits fully on the inner span: 9.99 − 1.89 = 8.10.
    expect(innerFaceAreaM2(placed.model, room, "w1")).toBeCloseTo(8.1, 6);
    expect(innerFaceAreaM2(placed.model, room, "w2")).toBeCloseTo(7.29, 6);
    expect(innerFaceAreaM2(placed.model, room, "w3")).toBeCloseTo(9.99, 6);
    expect(innerFaceAreaM2(placed.model, room, "w4")).toBeCloseTo(7.29, 6);
    expect(innerFaceAreaM2(placed.model, room, "nincs")).toBe(0);
  });

  it("keeps the part of a corner door that falls inside the adjoining wall", () => {
    const placed = addOpening(rectangle(), {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 0,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const room = onlyRoom(placed.model);
    // Inner span starts at 150 mm, so only 750 mm of the 900 mm door is on this face.
    expect(innerFaceAreaM2(placed.model, room, "w1")).toBeCloseTo(8.415, 6);
    expect(innerFaceAreaM2(placed.model, room, "w2")).toBeCloseTo(7.29, 6);
  });

  it("ignores the part of an opening that leaves the room on a longer wall", () => {
    let model = emptyModel("csonk");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addNode(model, 8000, 0, "n5");
    model = addNode(model, 4000, 3000, "n3");
    model = addNode(model, 0, 3000, "n4");
    model = addWall(model, ["n1", "n2", "n5"], { ...MASONRY, id: "w1" });
    model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
    model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
    model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
    const room = onlyRoom(model);

    const outside = addOpening(model, {
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 4500,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(outside.ok).toBe(true);
    if (!outside.ok) return;
    expect(innerFaceAreaM2(outside.model, room, "w1")).toBeCloseTo(9.99, 6);

    const straddling = addOpening(model, {
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 3300,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(straddling.ok).toBe(true);
    if (!straddling.ok) return;
    // Inner span ends at 3850 mm, so 550 mm of the 900 mm door is on this face.
    expect(innerFaceAreaM2(straddling.model, room, "w1")).toBeCloseTo(8.835, 6);
  });

  it("uses the adjoining wall thickness at each corner", () => {
    let model = emptyModel("vegyes");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addNode(model, 4000, 3000, "n3");
    model = addNode(model, 0, 3000, "n4");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1", thicknessMm: 300 });
    model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2", thicknessMm: 100 });
    model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3", thicknessMm: 300 });
    model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4", thicknessMm: 100 });
    const room = onlyRoom(model);
    // South face loses half of the 100 mm end walls: 3900 × 2700 mm.
    expect(innerFaceAreaM2(model, room, "w1")).toBeCloseTo(10.53, 6);
    // East face loses half of the 300 mm side walls: 2700 × 2700 mm.
    expect(innerFaceAreaM2(model, room, "w2")).toBeCloseTo(7.29, 6);
  });
});

describe("finish assignment", () => {
  it("paints three walls, tiles one wall, and keeps the floor separate", () => {
    const source = rectangle();
    const snapshot = JSON.stringify(source);
    const room = onlyRoom(source);
    const paint = { eszkozId: 5, discipline: "FESTES" as const };
    const tile = { eszkozId: 8, discipline: "BURKOLAS" as const };

    let model = assignFinish(source, room, { kind: "FAL", wallId: "w1" }, paint);
    model = assignFinish(model, room, { kind: "FAL", wallId: "w2" }, paint);
    model = assignFinish(model, room, { kind: "FAL", wallId: "w3" }, paint);
    model = assignFinish(model, room, { kind: "FAL", wallId: "w4" }, tile);
    model = assignFinish(model, room, { kind: "PADLO" }, { eszkozId: 4, discipline: "BURKOLAS" });

    expect(JSON.stringify(source)).toBe(snapshot);
    expect(
      model.surfaces
        .filter((surface) => surface.kind === "FAL" && surface.discipline === "FESTES")
        .map((surface) => surface.wallId)
        .sort(),
    ).toEqual(["w1", "w2", "w3"]);
    expect(model.surfaces.find((surface) => surface.wallId === "w4")).toMatchObject({
      kind: "FAL",
      discipline: "BURKOLAS",
      eszkozId: 8,
      roomId: room.id,
    });
    expect(model.surfaces.filter((surface) => surface.kind === "PADLO")).toEqual([
      expect.objectContaining({ eszkozId: 4, discipline: "BURKOLAS", wallId: null, roomId: room.id }),
    ]);
    expect(model.surfaces.some((surface) => surface.kind === "MENNYEZET")).toBe(false);

    const ceiling = assignFinish(model, room, { kind: "MENNYEZET" }, { eszkozId: 6, discipline: "FESTES" });
    expect(ceiling.surfaces.filter((surface) => surface.kind !== "MENNYEZET")).toEqual(model.surfaces);
    expect(ceiling.surfaces.find((surface) => surface.kind === "MENNYEZET")).toMatchObject({
      eszkozId: 6,
      discipline: "FESTES",
      wallId: null,
    });

    const retiled = assignFinish(model, room, { kind: "FAL", wallId: "w2" }, { eszkozId: 9, discipline: "BURKOLAS" });
    expect(retiled.surfaces.find((surface) => surface.wallId === "w1")).toMatchObject({ discipline: "FESTES", eszkozId: 5 });
    expect(retiled.surfaces.find((surface) => surface.wallId === "w2")).toMatchObject({ discipline: "BURKOLAS", eszkozId: 9 });
    expect(retiled.surfaces.find((surface) => surface.wallId === "w3")).toMatchObject({ discipline: "FESTES", eszkozId: 5 });
    expect(retiled.surfaces.find((surface) => surface.wallId === "w4")).toMatchObject({ discipline: "BURKOLAS", eszkozId: 8 });
    expect(retiled.surfaces.find((surface) => surface.kind === "PADLO")).toMatchObject({ eszkozId: 4, discipline: "BURKOLAS" });
    expect(retiled.surfaces.filter((surface) => surface.wallId === "w2")).toHaveLength(1);
  });

  it("paints one side of a shared wall and leaves the other room alone", () => {
    let model = emptyModel("kettő");
    const nodes: [string, number, number][] = [
      ["n1", 0, 0],
      ["n2", 4000, 0],
      ["n3", 8000, 0],
      ["n4", 8000, 3000],
      ["n5", 4000, 3000],
      ["n6", 0, 3000],
    ];
    for (const [id, x, y] of nodes) model = addNode(model, x, y, id);
    const walls: [string, string, string][] = [
      ["w1", "n1", "n2"],
      ["w2", "n2", "n3"],
      ["w3", "n3", "n4"],
      ["w4", "n4", "n5"],
      ["w5", "n2", "n5"],
      ["w6", "n5", "n6"],
      ["w7", "n6", "n1"],
    ];
    for (const [id, a, b] of walls) model = addWall(model, [a, b], { ...MASONRY, id });
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(2);
    const left = rooms.find((item) => item.polygon.some((point) => point.x === 0));
    const right = rooms.find((item) => item.polygon.every((point) => point.x >= 3999));
    expect(left).toBeTruthy();
    expect(right).toBeTruthy();
    if (!left || !right) return;

    expect(innerFaceAreaM2(model, left, "w5")).toBeCloseTo(7.29, 6);
    expect(innerFaceAreaM2(model, right, "w5")).toBeCloseTo(7.29, 6);

    const painted = assignFinish(model, left, { kind: "FAL", wallId: "w5" }, { eszkozId: 5, discipline: "FESTES" });
    const tiled = assignFinish(painted, right, { kind: "FAL", wallId: "w5" }, { eszkozId: 8, discipline: "BURKOLAS" });
    expect(tiled.surfaces).toHaveLength(2);
    expect(tiled.surfaces.find((surface) => surface.roomId === left.id)).toMatchObject({
      discipline: "FESTES",
      eszkozId: 5,
      wallId: "w5",
    });
    expect(tiled.surfaces.find((surface) => surface.roomId === right.id)).toMatchObject({
      discipline: "BURKOLAS",
      eszkozId: 8,
      wallId: "w5",
    });
  });

  it("does not paint a wall that is outside the room", () => {
    const model = rectangle();
    const room = onlyRoom(model);
    const next = assignFinish(model, room, { kind: "FAL", wallId: "w9" }, { eszkozId: 5, discipline: "FESTES" });
    expect(next).toBe(model);
    expect(next.surfaces).toHaveLength(0);
  });

  it("leaves a drywall layer on the same wall when a finish is assigned", () => {
    const room = onlyRoom(rectangle());
    const withLining: BuildingModel = {
      ...rectangle(),
      surfaces: [
        {
          id: "s9",
          roomId: room.id,
          kind: "FAL",
          wallId: "w1",
          eszkozId: 2,
          discipline: "SZARAZEPITES",
        },
      ],
    };
    const painted = assignFinish(withLining, room, { kind: "FAL", wallId: "w1" }, { eszkozId: 5, discipline: "FESTES" });
    expect(painted.surfaces).toEqual([
      expect.objectContaining({ id: "s9", discipline: "SZARAZEPITES", eszkozId: 2 }),
      expect.objectContaining({ discipline: "FESTES", eszkozId: 5, wallId: "w1" }),
    ]);
  });
});
