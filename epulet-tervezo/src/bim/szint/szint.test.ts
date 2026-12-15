import { describe, expect, it } from "vitest";
import { createButor } from "../butor/model";
import { createLepcso } from "../lepcso";
import { createPiller } from "../piller";
import { addNode, addRoute, addWall, emptyModel, withRoofs } from "../../model/mutate";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import {
  addLevel,
  MINDEN_RETEG_LATHATO,
  moveElementToLevel,
  RETEGEK,
  visibleElements,
  type Reteg,
  type RetegLathatosag,
  type SzintesEpulet,
} from "./szint";

function hide(reteg: Reteg): RetegLathatosag {
  return { ...MINDEN_RETEG_LATHATO, [reteg]: false };
}

function furnished(): BuildingModel {
  const withPower = addRoute(sampleModel(), {
    id: "p-vill",
    eszkozId: null,
    system: "VILLAMOS",
    points: [
      { x: 0, y: 0 },
      { x: 1000, y: 0 },
    ],
  });
  return withRoofs(withPower, [{
    id: "t1",
    kind: "LAPOS",
    eszkozId: null,
    roomIds: [],
    pitchPermille: 0,
    eaveMm: 0,
  }]);
}

function twoWalls(): BuildingModel {
  let model = emptyModel("csonk");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 1000, 0, "n2");
  model = addNode(model, 2000, 0, "n3");
  model = addWall(model, ["n1", "n2"], {
    id: "wa",
    eszkozId: null,
    discipline: "FALAZAT",
    thicknessMm: 100,
    heightMm: 2700,
  });
  model = addWall(model, ["n2", "n3"], {
    id: "wb",
    eszkozId: null,
    discipline: "FALAZAT",
    thicknessMm: 100,
    heightMm: 2700,
  });
  return model;
}

function ground(model: BuildingModel = furnished()): SzintesEpulet {
  return addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
}

describe("BIM szintek és rétegek", () => {
  it("adds storeys on the schemaVersion 1 catalog", () => {
    expect(RETEGEK).toEqual(["FAL", "NYILAS", "FELULET", "VILLAMOS", "GEPESZET", "TETO", "BERENDEZES"]);
    const source = sampleModel();
    const before = structuredClone(source);
    const base: SzintesEpulet = { szintek: [] };
    expect(addLevel(base, " ", 0)).toBe(base);
    expect(addLevel(base, "Pince", Number.NaN)).toBe(base);
    expect(addLevel(base, "Pince", 0, { ...emptyModel(), walls: undefined as unknown as BuildingModel["walls"] })).toBe(base);

    const placed = addLevel(base, "  Pince ", -2700, source);
    source.walls.pop();
    expect(source.walls).toHaveLength(before.walls.length - 1);
    expect(placed.szintek).toHaveLength(1);
    expect(placed.szintek[0]).toMatchObject({ id: "sz1", name: "Pince", elevationMm: -2700 });
    expect(placed.szintek[0].model.schemaVersion).toBe(1);
    expect(placed.szintek[0].model.unit).toBe("mm");
    expect(placed.szintek[0].model.walls).toHaveLength(before.walls.length);
    expect(base.szintek).toEqual([]);

    const both = addLevel(placed, "Földszint", 0);
    expect(both.szintek.map((szint) => szint.id)).toEqual(["sz1", "sz2"]);
    expect(both.szintek[1].model).toMatchObject({ schemaVersion: 1, unit: "mm", name: "Földszint", walls: [] });
    expect(placed.szintek).toHaveLength(1);
  });

  it("moves a wall with its openings and wall surfaces", () => {
    const building = ground();
    const snapshot = structuredClone(building);
    const moved = moveElementToLevel(building, "w1", "sz2");

    expect(building).toEqual(snapshot);
    expect(moved).not.toBe(building);
    expect(moved.szintek[0].model.walls.map((wall) => wall.id)).toEqual(["w2", "w3", "w4"]);
    expect(moved.szintek[0].model.openings).toEqual([]);
    expect(moved.szintek[0].model.surfaces.map((surface) => surface.id)).toEqual(["s2"]);
    expect(moved.szintek[0].model.electrical.map((device) => device.id)).toEqual(["e1"]);
    expect(moved.szintek[0].model.routes.map((route) => route.id)).toEqual(["p1", "p-vill"]);
    expect(moved.szintek[0].model.nodes.map((node) => node.id)).toEqual(["n1", "n2", "n3", "n4"]);

    expect(moved.szintek[1].model.walls.map((wall) => wall.id)).toEqual(["w1"]);
    expect(moved.szintek[1].model.openings.map((opening) => opening.id)).toEqual(["o1"]);
    expect(moved.szintek[1].model.surfaces.map((surface) => surface.id)).toEqual(["s1"]);
    expect(moved.szintek[1].model.nodes.map((node) => node.id)).toEqual(["n1", "n2"]);
    expect(moved.szintek[0].model.schemaVersion).toBe(1);
    expect(moved.szintek[1].model.schemaVersion).toBe(1);

    moved.szintek[1].model.walls[0].heightMm = 1;
    expect(building.szintek[0].model.walls.find((wall) => wall.id === "w1")?.heightMm).toBe(2700);
  });

  it("drops a node the remaining walls no longer use", () => {
    const building = addLevel(addLevel({ szintek: [] }, "Földszint", 0, twoWalls()), "Emelet", 3000);
    const moved = moveElementToLevel(building, "wa", "sz2");
    expect(moved.szintek[0].model.walls.map((wall) => wall.id)).toEqual(["wb"]);
    expect(moved.szintek[0].model.nodes.map((node) => node.id)).toEqual(["n2", "n3"]);
    expect(moved.szintek[1].model.walls.map((wall) => wall.id)).toEqual(["wa"]);
    expect(moved.szintek[1].model.nodes.map((node) => node.id)).toEqual(["n1", "n2"]);
  });

  it("moves an opening, a loose surface, services and a roof without taking the wall", () => {
    let building = ground();
    building = moveElementToLevel(building, "o1", "sz2");
    building = moveElementToLevel(building, "s2", "sz2");
    building = moveElementToLevel(building, "e1", "sz2");
    building = moveElementToLevel(building, "p1", "sz2");
    building = moveElementToLevel(building, "p-vill", "sz2");
    building = moveElementToLevel(building, "t1", "sz2");

    expect(building.szintek[0].model.walls.map((wall) => wall.id)).toEqual(["w1", "w2", "w3", "w4"]);
    expect(building.szintek[0].model.openings).toEqual([]);
    expect(building.szintek[0].model.surfaces.map((surface) => surface.id)).toEqual(["s1"]);
    expect(building.szintek[0].model.electrical).toEqual([]);
    expect(building.szintek[0].model.routes).toEqual([]);
    expect(building.szintek[0].model.roofs).toEqual([]);

    expect(building.szintek[1].model.walls).toEqual([]);
    expect(building.szintek[1].model.openings.map((opening) => opening.id)).toEqual(["o1"]);
    expect(building.szintek[1].model.surfaces.map((surface) => surface.id)).toEqual(["s2"]);
    expect(building.szintek[1].model.electrical.map((device) => device.id)).toEqual(["e1"]);
    expect(building.szintek[1].model.routes.map((route) => route.system)).toEqual(["VIZ", "VILLAMOS"]);
    expect(building.szintek[1].model.roofs?.map((roof) => roof.id)).toEqual(["t1"]);
  });

  it("leaves the building in place when the element or the level is unknown", () => {
    const building = ground();
    expect(moveElementToLevel(building, "w1", "sz1")).toBe(building);
    expect(moveElementToLevel(building, "n1", "sz2")).toBe(building);
    expect(moveElementToLevel(building, "nincs", "sz2")).toBe(building);
    expect(moveElementToLevel(building, "w1", "nincs")).toBe(building);
  });

  it("shows one storey and hides each layer without changing the stored model", () => {
    const building = ground();
    const snapshot = structuredClone(building);
    const upper = visibleElements(building, "sz2", MINDEN_RETEG_LATHATO);
    expect(upper.walls).toEqual([]);
    expect(upper.schemaVersion).toBe(1);

    const shown = visibleElements(building, "sz1", MINDEN_RETEG_LATHATO);
    expect(shown.schemaVersion).toBe(1);
    expect(shown.unit).toBe("mm");
    expect(shown.walls.map((wall) => wall.id)).toEqual(["w1", "w2", "w3", "w4"]);
    expect(shown.openings.map((opening) => opening.id)).toEqual(["o1"]);
    expect(shown.surfaces.map((surface) => surface.id)).toEqual(["s1", "s2"]);
    expect(shown.electrical.map((device) => device.id)).toEqual(["e1"]);
    expect(shown.routes.map((route) => route.id)).toEqual(["p1", "p-vill"]);
    expect(shown.roofs?.map((roof) => roof.id)).toEqual(["t1"]);
    expect(shown.nodes).toHaveLength(4);

    expect(visibleElements(building, "sz1", hide("FAL")).walls).toEqual([]);
    expect(visibleElements(building, "sz1", hide("FAL")).nodes).toHaveLength(4);
    expect(visibleElements(building, "sz1", hide("FAL")).openings.map((opening) => opening.id)).toEqual(["o1"]);
    expect(visibleElements(building, "sz1", hide("NYILAS")).openings).toEqual([]);
    expect(visibleElements(building, "sz1", hide("NYILAS")).walls).toHaveLength(4);
    expect(visibleElements(building, "sz1", hide("FELULET")).surfaces).toEqual([]);
    expect(visibleElements(building, "sz1", hide("VILLAMOS")).electrical).toEqual([]);
    expect(visibleElements(building, "sz1", hide("VILLAMOS")).routes.map((route) => route.system)).toEqual(["VIZ"]);
    expect(visibleElements(building, "sz1", hide("GEPESZET")).routes.map((route) => route.system)).toEqual(["VILLAMOS"]);
    expect(visibleElements(building, "sz1", hide("GEPESZET")).electrical.map((device) => device.id)).toEqual(["e1"]);
    expect(visibleElements(building, "sz1", hide("TETO")).roofs).toBeUndefined();

    const agy = createButor({ id: "agy1", kind: "AGY", x: 1000, y: 1000 });
    const lepcso = createLepcso({ id: "lc1", x: 500, y: 500, stepCount: 4 });
    const piller = createPiller({ id: "pl1", x: 300, y: 300, kind: "TEGLALAP" });
    expect(agy && lepcso && piller).toBeTruthy();
    if (!agy || !lepcso || !piller) return;
    const butorozott = ground({ ...sampleModel(), butorok: [agy], lepcok: [lepcso], pillerek: [piller] });
    const butorElotte = structuredClone(butorozott);
    const rejtettBerendezes = visibleElements(butorozott, "sz1", hide("BERENDEZES"));
    expect(rejtettBerendezes.butorok).toEqual([]);
    expect(rejtettBerendezes.lepcok).toEqual([]);
    expect(rejtettBerendezes.pillerek).toEqual([]);
    expect(rejtettBerendezes.walls).toHaveLength(4);
    const lathatoBerendezes = visibleElements(butorozott, "sz1", MINDEN_RETEG_LATHATO);
    expect(lathatoBerendezes.butorok?.map((item) => item.id)).toEqual(["agy1"]);
    expect(lathatoBerendezes.lepcok?.map((item) => item.id)).toEqual(["lc1"]);
    expect(lathatoBerendezes.pillerek?.map((item) => item.id)).toEqual(["pl1"]);
    expect(butorozott).toEqual(butorElotte);

    const none = Object.fromEntries(RETEGEK.map((reteg) => [reteg, false])) as RetegLathatosag;
    const hidden = visibleElements(building, "sz1", none);
    expect(hidden.walls).toEqual([]);
    expect(hidden.openings).toEqual([]);
    expect(hidden.surfaces).toEqual([]);
    expect(hidden.electrical).toEqual([]);
    expect(hidden.routes).toEqual([]);
    expect(hidden.roofs).toBeUndefined();

    const missing = visibleElements(building, "nincs", MINDEN_RETEG_LATHATO);
    expect(missing).toMatchObject({ schemaVersion: 1, unit: "mm", name: "", walls: [], openings: [] });
    expect(building).toEqual(snapshot);

    shown.walls.pop();
    expect(building.szintek[0].model.walls).toHaveLength(4);
  });
});
