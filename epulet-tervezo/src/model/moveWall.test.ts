import { describe, expect, it } from "vitest";
import { addNode, addWall, emptyModel, moveWalls } from "./mutate";
import type { WallDraft } from "./types";

const WALL: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 200,
  heightMm: 2700,
  eszkozId: null,
};

describe("moving a wall", () => {
  it("shifts both endpoints by 1000 mm and leaves the neighbour's exclusive node", () => {
    let model = emptyModel("elmozditas");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addNode(model, 2000, 1500, "n3");
    model = addWall(model, ["n1", "n2"], { ...WALL, id: "w1" });
    model = addWall(model, ["n2", "n3"], { ...WALL, id: "w2" });

    const moved = moveWalls(model, ["w1"], 1000, 0);
    const wall = moved.walls.find((item) => item.id === "w1");
    const neighbour = moved.walls.find((item) => item.id === "w2");
    expect(wall).toBeTruthy();
    expect(neighbour).toBeTruthy();
    const start = moved.nodes.find((node) => node.id === wall!.nodeIds[0]);
    const end = moved.nodes.find((node) => node.id === wall!.nodeIds[1]);
    expect(start).toMatchObject({ x: 1000, y: 0 });
    expect(end).toMatchObject({ x: 3000, y: 0 });

    const shared = moved.nodes.find((node) => node.id === neighbour!.nodeIds[0]);
    const exclusive = moved.nodes.find((node) => node.id === "n3");
    expect(neighbour!.nodeIds[1]).toBe("n3");
    expect(shared).toMatchObject({ x: 2000, y: 0 });
    expect(exclusive).toMatchObject({ x: 2000, y: 1500 });
  });
});
