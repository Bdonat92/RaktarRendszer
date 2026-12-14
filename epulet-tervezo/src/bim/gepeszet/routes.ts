import { polylineLengthMm, round2 } from "../../model/geometry";
import type { BuildingModel, Point, Route } from "../../model/types";

/**
 * Plumbing, drainage, heating and ventilation polylines on BuildingModel.routes.
 * Each route stands alone: shared vertices and crossings are not recorded.
 * Coordinates stay in millimetres; routeLengthM reports metres.
 */
export const MEP_SYSTEMS = ["VIZ", "LEFOLYO", "FUTES", "SZELLOZES"] as const;

export type MepSystem = (typeof MEP_SYSTEMS)[number];

/** BuildingModel route limited to the four MEP systems. */
export type MepRoute = Route & { system: MepSystem };

const MEP_SYSTEM_SET: ReadonlySet<string> = new Set(MEP_SYSTEMS);

export function isMepSystem(system: Route["system"]): system is MepSystem {
  return MEP_SYSTEM_SET.has(system);
}

export function isMepRoute(route: Route): route is MepRoute {
  return isMepSystem(route.system);
}

export function mepRoutes(model: BuildingModel): MepRoute[] {
  return model.routes.filter(isMepRoute).map(copyRoute);
}

export function mepRoute(input: {
  id: string;
  eszkozId: number | null;
  system: MepSystem;
  points?: readonly Point[];
}): MepRoute {
  return {
    id: input.id,
    eszkozId: input.eszkozId,
    system: input.system,
    points: (input.points ?? []).filter(isFinitePoint).map(copyPoint),
  };
}

/** Appends one plan point. A non-finite coordinate leaves the route unchanged. */
export function addPoint(route: MepRoute, point: Point): MepRoute {
  if (!isFinitePoint(point)) return route;
  return {
    id: route.id,
    eszkozId: route.eszkozId,
    system: route.system,
    points: [...route.points.map(copyPoint), copyPoint(point)],
  };
}

/** Shifts every point of the route by the same delta. Length is unchanged. */
export function moveRoute(route: MepRoute, dx: number, dy: number): MepRoute {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return route;
  return {
    id: route.id,
    eszkozId: route.eszkozId,
    system: route.system,
    points: route.points.map((point) => ({ x: point.x + dx, y: point.y + dy })),
  };
}

/** Polyline length in metres, rounded to 2 decimal places. */
export function routeLengthM(route: Pick<Route, "points">): number {
  return round2(polylineLengthMm(route.points) / 1000);
}

/** Inserts or replaces one MEP route. A VILLAMOS route with the same id is left as it is. */
export function withMepRoute(model: BuildingModel, route: MepRoute): BuildingModel {
  const stored = copyRoute(route);
  const index = model.routes.findIndex((item) => item.id === stored.id);
  if (index >= 0 && !isMepRoute(model.routes[index])) return model;
  const routes = model.routes.slice();
  if (index >= 0) routes[index] = stored;
  else routes.push(stored);
  return { ...model, routes };
}

export function addRoutePoint(model: BuildingModel, routeId: string, point: Point): BuildingModel {
  return mapMepRoute(model, routeId, (route) => addPoint(route, point));
}

export function moveRouteOnModel(model: BuildingModel, routeId: string, dx: number, dy: number): BuildingModel {
  return mapMepRoute(model, routeId, (route) => moveRoute(route, dx, dy));
}

function mapMepRoute(
  model: BuildingModel,
  routeId: string,
  update: (route: MepRoute) => MepRoute,
): BuildingModel {
  const index = model.routes.findIndex((route) => route.id === routeId);
  if (index < 0) return model;
  const current = model.routes[index];
  if (!isMepRoute(current)) return model;
  const nextRoute = update(current);
  if (nextRoute === current) return model;
  const routes = model.routes.slice();
  routes[index] = copyRoute(nextRoute);
  return { ...model, routes };
}

function isFinitePoint(point: Point): boolean {
  return Number.isFinite(point.x) && Number.isFinite(point.y);
}

function copyPoint(point: Point): Point {
  return { x: point.x, y: point.y };
}

function copyRoute(route: MepRoute): MepRoute {
  return {
    id: route.id,
    eszkozId: route.eszkozId,
    system: route.system,
    points: route.points.map(copyPoint),
  };
}
