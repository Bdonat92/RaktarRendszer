import { describe, expect, it } from "vitest";
import { openingsOverlap } from "../../model/geometry";
import { addElectrical, addNode, addOpening, addRoute, addWall, emptyModel } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import { selectAtPoint } from "../../model/selection";
import type { BuildingModel, WallDraft } from "../../model/types";
import { WALL_HIT_MM, hitRoom, hitWall, moveNode, moveSelection, moveWall } from "./index";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

/** w1 vízszintes, w2 függőleges, közös sarok n2. n3 csak a szomszédé. */
function chain(): BuildingModel {
  let model = emptyModel("lánc");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  return model;
}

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

function nodeById(model: BuildingModel, id: string) {
  const node = model.nodes.find((item) => item.id === id);
  if (!node) throw new Error(id);
  return { id: node.id, x: node.x, y: node.y };
}

function wallPoint(model: BuildingModel, wallId: string, index: number) {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) throw new Error(wallId);
  const node = model.nodes.find((item) => item.id === wall.nodeIds[index]);
  if (!node) throw new Error(wall.nodeIds[index]);
  return { id: node.id, x: node.x, y: node.y };
}

describe("moveWall", () => {
  it("moves a wall by (1000, 0) and keeps the unselected neighbor's exclusive node", () => {
    const model = chain();
    const moved = moveWall(model, "w1", 1000, 0);

    expect(wallPoint(moved, "w1", 0)).toMatchObject({ x: 1000, y: 0 });
    expect(wallPoint(moved, "w1", 1)).toMatchObject({ x: 5000, y: 0 });
    expect(wallPoint(moved, "w1", 0).id).toBe("n1");
    expect(wallPoint(moved, "w1", 1).id).not.toBe("n2");

    expect(nodeById(moved, "n3")).toEqual({ id: "n3", x: 4000, y: 3000 });
    expect(wallPoint(moved, "w2", 0)).toEqual({ id: "n2", x: 4000, y: 0 });
    expect(wallPoint(moved, "w2", 1)).toEqual({ id: "n3", x: 4000, y: 3000 });
    expect(moved.walls.find((wall) => wall.id === "w2")?.nodeIds).toEqual(["n2", "n3"]);
    expect(moved.nodes).toHaveLength(4);

    expect(nodeById(model, "n1")).toEqual({ id: "n1", x: 0, y: 0 });
    expect(nodeById(model, "n2")).toEqual({ id: "n2", x: 4000, y: 0 });
    expect(nodeById(model, "n3")).toEqual({ id: "n3", x: 4000, y: 3000 });
    expect(model.walls.find((wall) => wall.id === "w1")?.nodeIds).toEqual(["n1", "n2"]);
  });

  it("shifts every node of a wall that shares none", () => {
    let model = emptyModel("törött");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addNode(model, 4000, 1000, "n3");
    model = addWall(model, ["n1", "n2", "n3"], { ...MASONRY, id: "w1" });
    const moved = moveWall(model, "w1", 1000, 0);
    expect(moved.nodes.map((node) => [node.id, node.x, node.y])).toEqual([
      ["n1", 1000, 0],
      ["n2", 3000, 0],
      ["n3", 5000, 1000],
    ]);
    expect(moved.walls[0].nodeIds).toEqual(["n1", "n2", "n3"]);
  });

  it("duplicates a shared middle node and leaves the branch", () => {
    let model = emptyModel("T");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addNode(model, 4000, 0, "n3");
    model = addNode(model, 2000, 1500, "n4");
    model = addWall(model, ["n1", "n2", "n3"], { ...MASONRY, id: "w1" });
    model = addWall(model, ["n2", "n4"], { ...MASONRY, id: "w2" });
    const moved = moveWall(model, "w1", 0, 500);
    const ids = moved.walls.find((wall) => wall.id === "w1")?.nodeIds ?? [];
    expect(ids).toHaveLength(3);
    expect(ids[0]).toBe("n1");
    expect(ids[2]).toBe("n3");
    expect(ids[1]).not.toBe("n2");
    expect(nodeById(moved, ids[1])).toMatchObject({ x: 2000, y: 500 });
    expect(nodeById(moved, "n1")).toMatchObject({ x: 0, y: 500 });
    expect(nodeById(moved, "n3")).toMatchObject({ x: 4000, y: 500 });
    expect(nodeById(moved, "n4")).toEqual({ id: "n4", x: 2000, y: 1500 });
    expect(moved.walls.find((wall) => wall.id === "w2")?.nodeIds).toEqual(["n2", "n4"]);
    expect(nodeById(moved, "n2")).toEqual({ id: "n2", x: 2000, y: 0 });
  });
});

describe("moveNode", () => {
  it("moves the shared corner and both walls follow", () => {
    const model = rectangle();
    const moved = moveNode(model, "n2", 1000, 0);
    expect(nodeById(moved, "n2")).toEqual({ id: "n2", x: 5000, y: 0 });
    expect(moved.walls.find((wall) => wall.id === "w1")?.nodeIds).toEqual(["n1", "n2"]);
    expect(moved.walls.find((wall) => wall.id === "w2")?.nodeIds).toEqual(["n2", "n3"]);
    expect(nodeById(moved, "n1")).toEqual({ id: "n1", x: 0, y: 0 });
    expect(nodeById(moved, "n3")).toEqual({ id: "n3", x: 4000, y: 3000 });
    expect(moved.nodes).toHaveLength(model.nodes.length);
    expect(detectRooms(moved)).toHaveLength(1);
  });
});

describe("moveSelection", () => {
  it("moves two joined walls as one and leaves the third corner", () => {
    let model = chain();
    model = addNode(model, 2000, 2000, "n4");
    model = addWall(model, ["n2", "n4"], { ...MASONRY, id: "w3" });
    const moved = moveSelection(model, ["w1", "w2"], 0, 1000);
    const w1End = moved.walls.find((wall) => wall.id === "w1")?.nodeIds[1];
    const w2Start = moved.walls.find((wall) => wall.id === "w2")?.nodeIds[0];
    expect(w1End).toBe(w2Start);
    expect(w1End).not.toBe("n2");
    expect(nodeById(moved, w1End ?? "")).toMatchObject({ x: 4000, y: 1000 });
    expect(nodeById(moved, "n1")).toMatchObject({ x: 0, y: 1000 });
    expect(nodeById(moved, "n3")).toEqual({ id: "n3", x: 4000, y: 4000 });
    expect(nodeById(moved, "n2")).toEqual({ id: "n2", x: 4000, y: 0 });
    expect(nodeById(moved, "n4")).toEqual({ id: "n4", x: 2000, y: 2000 });
    expect(moved.walls.find((wall) => wall.id === "w3")?.nodeIds).toEqual(["n2", "n4"]);
  });

  it("slides an opening along its wall and clamps it to the segment", () => {
    const placed = addOpening(chain(), {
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
    const along = moveSelection(placed.model, ["o1"], 1000, 250);
    expect(along.openings[0].offsetMm).toBe(1500);
    expect(nodeById(along, "n1")).toEqual({ id: "n1", x: 0, y: 0 });

    const perpendicular = moveSelection(placed.model, ["o1"], 0, 400);
    expect(perpendicular).toBe(placed.model);

    const pastStart = moveSelection(placed.model, ["o1"], -2000, 0);
    expect(pastStart.openings[0].offsetMm).toBe(0);

    const nearEnd = addOpening(chain(), {
      id: "o2",
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 3000,
      widthMm: 900,
      heightMm: 1200,
      sillMm: 900,
    });
    expect(nearEnd.ok).toBe(true);
    if (!nearEnd.ok) return;
    expect(moveSelection(nearEnd.model, ["o2"], 1000, 0).openings[0].offsetMm).toBe(3100);
  });

  it("stops an opening before it overlaps the next one", () => {
    let model = chain();
    const first = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 2000,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(first.ok).toBe(true);
    if (!first.ok) return;
    const second = addOpening(first.model, {
      id: "o2",
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 3000,
      widthMm: 900,
      heightMm: 1200,
      sillMm: 900,
    });
    expect(second.ok).toBe(true);
    if (!second.ok) return;
    const moved = moveSelection(second.model, ["o1", "o2"], 500, 0);
    const door = moved.openings.find((opening) => opening.id === "o1");
    const window = moved.openings.find((opening) => opening.id === "o2");
    expect(window?.offsetMm).toBeCloseTo(3100, 3);
    expect(door?.offsetMm).toBeCloseTo(2200, 1);
    expect(door && window && openingsOverlap(door, window)).toBe(false);
  });

  it("keeps the opening offset when its host wall is in the selection", () => {
    const placed = addOpening(chain(), {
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
    const moved = moveSelection(placed.model, ["w1", "o1"], 1000, 0);
    expect(moved.openings[0]).toMatchObject({ wallId: "w1", offsetMm: 500 });
    expect(wallPoint(moved, "w1", 0)).toMatchObject({ x: 1000, y: 0 });
    expect(wallPoint(moved, "w1", 1)).toMatchObject({ x: 5000, y: 0 });
    expect(nodeById(moved, "n3")).toEqual({ id: "n3", x: 4000, y: 3000 });
  });

  it("projects a diagonal drag onto the wall direction", () => {
    let model = emptyModel("átló");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 3000, 4000, "n2");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
    const placed = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 1000,
      widthMm: 500,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const moved = moveSelection(placed.model, ["o1"], 1000, 0);
    expect(moved.openings[0].offsetMm).toBeCloseTo(1600, 5);
  });

  it("translates electrical points and route vertices", () => {
    let model = chain();
    model = addElectrical(model, { id: "e1", roomId: null, eszkozId: null, kind: "DUGALJ", x: 200, y: 300 });
    model = addElectrical(model, { id: "e2", roomId: null, eszkozId: null, kind: "LAMPA", x: 10, y: 20 });
    model = addRoute(model, {
      id: "p1",
      eszkozId: null,
      system: "VIZ",
      points: [
        { x: 100, y: 100 },
        { x: 800, y: 100 },
      ],
    });
    model = addRoute(model, {
      id: "p2",
      eszkozId: null,
      system: "FUTES",
      points: [
        { x: 1, y: 2 },
        { x: 3, y: 4 },
      ],
    });
    const moved = moveSelection(model, ["e1", "p1", "nincs"], 100, -50);
    expect(moved.electrical.find((device) => device.id === "e1")).toMatchObject({ x: 300, y: 250 });
    expect(moved.electrical.find((device) => device.id === "e2")).toMatchObject({ x: 10, y: 20 });
    expect(moved.routes.find((route) => route.id === "p1")?.points).toEqual([
      { x: 200, y: 50 },
      { x: 900, y: 50 },
    ]);
    expect(moved.routes.find((route) => route.id === "p2")?.points).toEqual([
      { x: 1, y: 2 },
      { x: 3, y: 4 },
    ]);
    expect(nodeById(moved, "n3")).toEqual({ id: "n3", x: 4000, y: 3000 });
    expect(nodeById(model, "n1")).toEqual({ id: "n1", x: 0, y: 0 });
  });

  it("returns the same model when nothing can move", () => {
    const model = chain();
    expect(moveWall(model, "nincs", 1000, 0)).toBe(model);
    expect(moveNode(model, "nincs", 1000, 0)).toBe(model);
    expect(moveSelection(model, [], 1000, 0)).toBe(model);
    expect(moveSelection(model, ["nincs"], 1000, 0)).toBe(model);
    expect(moveWall(model, "w1", 0, 0)).toBe(model);
    expect(moveNode(model, "n2", Number.NaN, 10)).toBe(model);
  });
});

describe("hit testing", () => {
  it("picks the nearer wall at a shared node", () => {
    const model = rectangle();
    const rooms = detectRooms(model);
    expect(WALL_HIT_MM).toBe(150);
    expect(hitWall(model, 100, 40)).toEqual({ id: "w1", distanceMm: 40 });
    expect(hitWall(model, 40, 100)).toEqual({ id: "w4", distanceMm: 40 });
    expect(hitWall(model, 0, 0)?.id).toBe("w1");
    const points = [
      [100, 40],
      [40, 100],
      [0, 0],
      [2000, 140],
      [2000, 400],
      [2000, 1500],
      [-2000, -2000],
    ];
    for (const [x, y] of points) {
      const picked = selectAtPoint(model, rooms, x, y);
      const wall = hitWall(model, x, y);
      const room = hitRoom(model, x, y, rooms);
      if (picked?.kind === "wall") {
        expect(wall?.id).toBe(picked.id);
        expect(room).toBeNull();
      } else if (picked?.kind === "room") {
        expect(wall).toBeNull();
        expect(room).toEqual({ id: picked.id });
      } else {
        expect(wall).toBeNull();
        expect(room).toBeNull();
      }
    }
  });

  it("hits a thick wall inside its footprint beyond the centreline tolerance", () => {
    let model = emptyModel("vastag");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1", thicknessMm: 400 });
    expect(hitWall(model, 2000, 180)?.id).toBe("w1");
    expect(hitWall(model, 2000, 220)).toBeNull();
  });

  it("hits a thin wall within 150 mm of the centreline", () => {
    let model = emptyModel("vékony");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1", thicknessMm: 100 });
    expect(hitWall(model, 2000, 120)?.id).toBe("w1");
    expect(hitWall(model, 2000, 160)).toBeNull();
    expect(hitRoom(model, 2000, 120)).toBeNull();
  });
});
