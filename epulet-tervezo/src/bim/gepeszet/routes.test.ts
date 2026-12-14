import { describe, expect, it } from "vitest";
import { emptyModel } from "../../model/mutate";
import type { BuildingModel, Route } from "../../model/types";
import {
  MEP_SYSTEMS,
  addPoint,
  isMepSystem,
  mepRoute,
  moveRoute,
  moveRouteOnModel,
  routeLengthM,
  withMepRoute,
} from "./routes";

describe("MEP routes", () => {
  it("measures a 3-point route in metres and moves it by (1000, 0)", () => {
    let route = mepRoute({ id: "viz-1", eszkozId: 12, system: "VIZ" });
    route = addPoint(route, { x: 0, y: 0 });
    route = addPoint(route, { x: 1000, y: 0 });
    route = addPoint(route, { x: 4000, y: 4000 });

    expect(route.points).toHaveLength(3);
    expect(routeLengthM(route)).toBe(6);
    expect(route.eszkozId).toBe(12);

    const moved = moveRoute(route, 1000, 0);
    expect(moved.points).toEqual([
      { x: 1000, y: 0 },
      { x: 2000, y: 0 },
      { x: 5000, y: 4000 },
    ]);
    expect(routeLengthM(moved)).toBe(6);
    expect(moved.eszkozId).toBe(12);
    expect(moved.system).toBe("VIZ");
    expect(route.points[0]).toEqual({ x: 0, y: 0 });
  });

  it("keeps only the route fields for every MEP system", () => {
    for (const system of MEP_SYSTEMS) {
      const route = mepRoute({
        id: system,
        eszkozId: null,
        system,
        points: [
          { x: 0, y: 0 },
          { x: 2000, y: 0 },
          { x: 2000, y: 500 },
        ],
      });
      expect(routeLengthM(route)).toBe(2.5);
      expect(Object.keys(route).sort()).toEqual(["eszkozId", "id", "points", "system"]);
      const stored: Route = route;
      expect(stored.system).toBe(system);
    }
    expect(isMepSystem("VILLAMOS")).toBe(false);
  });

  it("writes the route onto the model and leaves a VILLAMOS route in place", () => {
    const route = mepRoute({
      id: "fut-1",
      eszkozId: 7,
      system: "FUTES",
      points: [
        { x: 0, y: 100 },
        { x: 0, y: 1100 },
        { x: 800, y: 1100 },
      ],
    });
    const electrical: Route = {
      id: "vill-1",
      eszkozId: 1,
      system: "VILLAMOS",
      points: [
        { x: 0, y: 0 },
        { x: 500, y: 0 },
      ],
    };
    const model: BuildingModel = {
      ...emptyModel("gepeszet"),
      routes: [electrical],
    };
    const stored = withMepRoute(model, route);
    const moved = moveRouteOnModel(stored, "fut-1", 1000, 0);

    expect(routeLengthM(route)).toBe(1.8);
    expect(moved.routes).toHaveLength(2);
    expect(moved.routes[0].points[0]).toEqual({ x: 0, y: 0 });
    expect(moved.routes[1]).toMatchObject({
      id: "fut-1",
      eszkozId: 7,
      system: "FUTES",
      points: [
        { x: 1000, y: 100 },
        { x: 1000, y: 1100 },
        { x: 1800, y: 1100 },
      ],
    });
    expect(stored.routes[1].points[0]).toEqual({ x: 0, y: 100 });
    expect(moveRouteOnModel(model, "vill-1", 1000, 0)).toBe(model);
  });
});
