import type { BuildingModel } from "../model/types";

/** View-only layers. Hidden objects stay in the model and in the quantity lines. */
export type ShellLayer = "falak" | "teto" | "padlo" | "nyilasok";

export interface ShellVisibility {
  falak: boolean;
  teto: boolean;
  padlo: boolean;
  nyilasok: boolean;
}

export const DEFAULT_SHELL_VISIBILITY: ShellVisibility = {
  falak: true,
  teto: true,
  padlo: true,
  nyilasok: true,
};

export function shellLayer(name: string): ShellLayer | null {
  if (name.startsWith("fal-") || name.startsWith("lepcso-") || name.startsWith("piller-")) return "falak";
  if (name.startsWith("teto-")) return "teto";
  if (name.startsWith("padlo-")) return "padlo";
  if (name.startsWith("nyilas-")) return "nyilasok";
  return null;
}

/** Services, the grid and unnamed nodes are not part of a toggle, so they stay visible. */
export function layerVisible(name: string, visibility: ShellVisibility): boolean {
  const layer = shellLayer(name);
  return layer ? visibility[layer] : true;
}

/** Tallest wall, in millimetres. The section slider runs from 0 to this height. */
export function maxWallHeightMm(model: Pick<BuildingModel, "walls">): number {
  let max = 0;
  for (const wall of model.walls) {
    if (Number.isFinite(wall.heightMm) && wall.heightMm > max) max = wall.heightMm;
  }
  return max;
}

/** Section height stays inside 0 … wall height. A non-finite value falls back to 0. */
export function clampClipHeightMm(heightMm: number, wallHeightMm: number): number {
  const max = Number.isFinite(wallHeightMm) && wallHeightMm > 0 ? wallHeightMm : 0;
  if (!Number.isFinite(heightMm) || heightMm <= 0) return 0;
  if (heightMm >= max) return max;
  return heightMm;
}

export interface SectionPlane {
  nx: 0;
  ny: -1;
  nz: 0;
  constant: number;
}

/**
 * Horizontal clip plane for the 3D view only.
 * Three.js discards points whose plane distance is negative.
 * With normal (0, -1, 0) and constant = height, that is every point above the height.
 */
export function sectionPlane(heightMm: number): SectionPlane {
  return { nx: 0, ny: -1, nz: 0, constant: heightMm };
}
