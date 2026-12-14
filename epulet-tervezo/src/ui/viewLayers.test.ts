import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { emptyModel } from "../model/mutate";
import { sampleModel } from "../model/sample";
import {
  clampClipHeightMm,
  DEFAULT_SHELL_VISIBILITY,
  layerVisible,
  maxWallHeightMm,
  sectionPlane,
  type ShellVisibility,
} from "./viewLayers";

function hidden(layer: keyof ShellVisibility): ShellVisibility {
  return { ...DEFAULT_SHELL_VISIBILITY, [layer]: false };
}

describe("3d view layers", () => {
  it("clamps the section height to the wall range", () => {
    expect(maxWallHeightMm(sampleModel())).toBe(2700);
    expect(maxWallHeightMm(emptyModel())).toBe(0);
    expect(clampClipHeightMm(-20, 2700)).toBe(0);
    expect(clampClipHeightMm(0, 2700)).toBe(0);
    expect(clampClipHeightMm(1200, 2700)).toBe(1200);
    expect(clampClipHeightMm(4000, 2700)).toBe(2700);
    expect(clampClipHeightMm(Number.NaN, 2700)).toBe(0);
    expect(clampClipHeightMm(100, Number.NaN)).toBe(0);
    expect(clampClipHeightMm(100, 0)).toBe(0);
  });

  it("clips geometry above the plane and keeps the plane out of the model", () => {
    const model = sampleModel();
    const before = JSON.stringify(model);
    const spec = sectionPlane(clampClipHeightMm(1500, maxWallHeightMm(model)));
    const plane = new THREE.Plane(new THREE.Vector3(spec.nx, spec.ny, spec.nz), spec.constant);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 1499, 0))).toBeGreaterThan(0);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 1500, 0))).toBe(0);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 1501, 0))).toBeLessThan(0);
    expect(JSON.stringify(model)).toBe(before);
    expect(model).not.toHaveProperty("clip");
  });

  it("hides one shell layer and leaves services visible", () => {
    expect(layerVisible("fal-w1-0", hidden("falak"))).toBe(false);
    expect(layerVisible("teto-t1", hidden("falak"))).toBe(true);
    expect(layerVisible("teto-t1", hidden("teto"))).toBe(false);
    expect(layerVisible("padlo-r1", hidden("padlo"))).toBe(false);
    expect(layerVisible("nyilas-o1", hidden("nyilasok"))).toBe(false);
    expect(layerVisible("nyilas-o1-1", hidden("nyilasok"))).toBe(false);
    expect(layerVisible("szerelveny-e1", hidden("falak"))).toBe(true);
    expect(layerVisible("nyomvonal-p1", hidden("nyilasok"))).toBe(true);
    expect(layerVisible("fal-w1-0", DEFAULT_SHELL_VISIBILITY)).toBe(true);
    expect(layerVisible("lepcso-lc1", hidden("falak"))).toBe(false);
    expect(layerVisible("lepcso-lc1-fok-0", hidden("falak"))).toBe(false);
    expect(layerVisible("piller-pl1-henger", hidden("falak"))).toBe(false);
    expect(layerVisible("lepcso-lc1", DEFAULT_SHELL_VISIBILITY)).toBe(true);
    expect(layerVisible("piller-pl1", hidden("teto"))).toBe(true);
  });
});