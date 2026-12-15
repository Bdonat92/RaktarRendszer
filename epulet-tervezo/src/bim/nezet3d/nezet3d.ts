import { detectRooms } from "../../model/rooms";
import type { BuildingModel, Route } from "../../model/types";

/**
 * View-only filter for the 3D scene.
 * Hidden ids stay in the model. A missing clip height means the section is off.
 * Floor ids are detected room ids: those are the slabs drawn as padlo meshes.
 * Finish surfaces are not separate solids, so they are not listed here.
 */
export type View3dLayer = "falak" | "teto" | "padlo" | "nyilasok" | "villamos" | "gepeszet";

export interface View3dVisibility {
  falak: boolean;
  teto: boolean;
  padlo: boolean;
  nyilasok: boolean;
  villamos: boolean;
  gepeszet: boolean;
}

export const DEFAULT_VIEW3D_VISIBILITY: View3dVisibility = {
  falak: true,
  teto: true,
  padlo: true,
  nyilasok: true,
  villamos: true,
  gepeszet: true,
};

/** Kept vertical band. minMm is the floor; maxMm is inside 0..max wall height. */
export interface ClipRange {
  minMm: 0;
  maxMm: number;
}

export interface DrawnView3d {
  /** Element ids to draw, in model order: walls, openings, rooms, roofs, devices, routes. */
  ids: string[];
  /** null when the section is off. The plane does not drop ids; it only limits height. */
  clip: ClipRange | null;
  /** Clamp domain for the section slider. */
  maxWallHeightMm: number;
}

/** Tallest finite wall, in millimetres. Non-finite and non-positive heights do not raise it. */
export function maxWallHeightMm(model: Pick<BuildingModel, "walls">): number {
  let max = 0;
  for (const wall of model.walls) {
    if (Number.isFinite(wall.heightMm) && wall.heightMm > max) max = wall.heightMm;
  }
  return max;
}

/**
 * Section band for a clip height in millimetres.
 * null and undefined leave the section off. Any other value is clamped to 0..wallHeightMm.
 */
export function clipRangeMm(clipHeightMm: number | null | undefined, wallHeightMm: number): ClipRange | null {
  if (clipHeightMm == null) return null;
  const max = Number.isFinite(wallHeightMm) && wallHeightMm > 0 ? wallHeightMm : 0;
  let height = clipHeightMm;
  if (!Number.isFinite(height) || height <= 0) height = 0;
  else if (height > max) height = max;
  return { minMm: 0, maxMm: height };
}

function routeLayer(system: Route["system"]): "villamos" | "gepeszet" {
  switch (system) {
    case "VILLAMOS":
      return "villamos";
    case "VIZ":
    case "LEFOLYO":
    case "FUTES":
    case "SZELLOZES":
      return "gepeszet";
    default: {
      const unknown: never = system;
      return unknown;
    }
  }
}

/**
 * Ids of elements the 3D view draws under the given layer flags.
 * clipHeightMm defaults to off. The model is not modified.
 */
export function drawnView3d(
  model: BuildingModel,
  visibility: View3dVisibility = DEFAULT_VIEW3D_VISIBILITY,
  clipHeightMm: number | null = null,
): DrawnView3d {
  const ids: string[] = [];
  if (visibility.falak) {
    for (const wall of model.walls) ids.push(wall.id);
  }
  if (visibility.nyilasok) {
    for (const opening of model.openings) ids.push(opening.id);
  }
  if (visibility.padlo) {
    for (const room of detectRooms(model)) ids.push(room.id);
  }
  if (visibility.teto) {
    for (const roof of model.roofs ?? []) ids.push(roof.id);
  }
  if (visibility.villamos) {
    for (const device of model.electrical) ids.push(device.id);
    for (const kotes of model.kotesek ?? []) ids.push(kotes.id);
  }
  for (const route of model.routes) {
    const layer = routeLayer(route.system);
    if (visibility[layer]) ids.push(route.id);
  }
  const maxHeight = maxWallHeightMm(model);
  return {
    ids,
    clip: clipRangeMm(clipHeightMm, maxHeight),
    maxWallHeightMm: maxHeight,
  };
}
