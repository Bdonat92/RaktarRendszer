import { describe, expect, it } from "vitest";
import { addNode, addWall, deleteWall, emptyModel, updateWall } from "./mutate";
import { detectRooms } from "./rooms";
import { selectAtPoint } from "./selection";
import type { WallDraft } from "./types";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

function closedRoom() {
  let model = emptyModel("szoba");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
  return { model, rooms: detectRooms(model) };
}

describe("plan hit testing", () => {
  it("selects the nearer wall when two walls share a node", () => {
    const { model, rooms } = closedRoom();
    expect(rooms).toHaveLength(1);
    // (100, 40) is inside both corner footprints; the bottom wall is closer than the left one.
    expect(selectAtPoint(model, rooms, 100, 40)).toEqual({ kind: "wall", id: "w1" });
    expect(selectAtPoint(model, rooms, 40, 100)).toEqual({ kind: "wall", id: "w4" });
  });

  it("selects the room id inside a rectangle, not a wall", () => {
    const { model, rooms } = closedRoom();
    const hit = selectAtPoint(model, rooms, 2000, 1500);
    expect(hit).toEqual({ kind: "room", id: rooms[0].id });
    expect(hit?.kind).not.toBe("wall");
  });

  it("selects nothing outside the plan", () => {
    const { model, rooms } = closedRoom();
    expect(selectAtPoint(model, rooms, -2000, -2000)).toBeNull();
  });

  it("changes one wall of a closed room and leaves the shared nodes", () => {
    const { model } = closedRoom();
    const updated = updateWall(model, "w1", { thicknessMm: 120, heightMm: 2500, eszkozId: 9 });
    expect(updated.walls.find((wall) => wall.id === "w1")).toMatchObject({
      thicknessMm: 120,
      heightMm: 2500,
      eszkozId: 9,
    });
    expect(updated.walls.find((wall) => wall.id === "w2")?.thicknessMm).toBe(300);
    expect(updated.nodes).toEqual(model.nodes);
    const removed = deleteWall(updated, "w1");
    expect(removed.walls.map((wall) => wall.id)).toEqual(["w2", "w3", "w4"]);
    expect(removed.nodes).toEqual(model.nodes);
  });
});
