import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { falTetoYMm, metszetSikY, padloYMm } from "../bim/szint";
import { netWallAreaM2 } from "../model/geometry";
import { sampleModel } from "../model/sample";
import { addSzintNezet, alkalmazMetszet, disposeObject } from "./buildingScene";
import { sectionPlane } from "./viewLayers";

function vilagY(object: THREE.Object3D): number {
  const pont = new THREE.Vector3();
  object.getWorldPosition(pont);
  return pont.y;
}

function elsoPadlo(group: THREE.Object3D): THREE.Object3D {
  let talalat: THREE.Object3D | null = null;
  group.traverse((node) => {
    if (!talalat && node.name.startsWith("padlo-")) talalat = node;
  });
  if (!talalat) throw new Error("nincs padló");
  return talalat;
}

function falMeret(group: THREE.Object3D): { bottom: number; top: number; mesh: THREE.Mesh } {
  let bottom = Infinity;
  let top = -Infinity;
  let mesh: THREE.Mesh | null = null;
  group.updateMatrixWorld(true);
  group.traverse((node) => {
    const test = node as THREE.Mesh;
    if (!(test.geometry instanceof THREE.BoxGeometry) || !test.name.startsWith("fal-")) return;
    const world = new THREE.Vector3();
    test.getWorldPosition(world);
    const height = test.geometry.parameters.height;
    const also = world.y - height / 2;
    const felso = world.y + height / 2;
    if (also < bottom) bottom = also;
    if (felso > top) {
      top = felso;
      mesh = test;
    }
  });
  if (!mesh) throw new Error("nincs fal");
  return { bottom, top, mesh };
}

describe("szint magasság a 3D nézetben", () => {
  it("az emelet padlója 3 m-rel a földszint padlója fölött van", () => {
    const fold = { name: "Földszint", elevationMm: 0 };
    const emelet = { name: "Emelet", elevationMm: 3000 };
    expect(padloYMm(emelet) - padloYMm(fold)).toBe(3000);

    const minta = sampleModel();
    const root = new THREE.Group();
    const foldCsoport = addSzintNezet(root, {
      id: "sz1",
      padloszintMm: padloYMm(fold),
      belmagassagMm: 2700,
      model: minta,
    });
    const emeletCsoport = addSzintNezet(root, {
      id: "sz2",
      padloszintMm: padloYMm(emelet),
      belmagassagMm: 2700,
      model: minta,
    });
    root.updateMatrixWorld(true);

    expect(foldCsoport.position.y).toBe(0);
    expect(emeletCsoport.position.y).toBe(3000);
    expect(emeletCsoport.position.y - foldCsoport.position.y).toBe(3000);
    expect(vilagY(elsoPadlo(emeletCsoport)) - vilagY(elsoPadlo(foldCsoport))).toBeCloseTo(3000, 4);

    const foldFal = falMeret(foldCsoport);
    const emeletFal = falMeret(emeletCsoport);
    expect(foldFal.bottom).toBeCloseTo(padloYMm(fold), 3);
    expect(emeletFal.bottom).toBeCloseTo(padloYMm(emelet), 3);
    expect(emeletFal.bottom - foldFal.bottom).toBeCloseTo(3000, 3);
    expect(foldFal.top).toBeCloseTo(falTetoYMm(0, 2700, 2700), 3);
    expect(emeletFal.top).toBeCloseTo(falTetoYMm(3000, 2700, 2700), 3);

    alkalmazMetszet(root, true, 0);
    const anyag = emeletFal.mesh.material as THREE.MeshStandardMaterial;
    expect(anyag.clippingPlanes?.[0].constant).toBe(metszetSikY(3000, 0, 2700));
    alkalmazMetszet(root, true, 2700);
    expect(anyag.clippingPlanes?.[0].constant).toBe(5700);
    const spec = sectionPlane(anyag.clippingPlanes?.[0].constant ?? 0);
    const plane = new THREE.Plane(new THREE.Vector3(spec.nx, spec.ny, spec.nz), spec.constant);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 3000, 0))).toBeGreaterThan(0);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 5700, 0))).toBe(0);
    expect(plane.distanceToPoint(new THREE.Vector3(0, 5701, 0))).toBeLessThan(0);

    expect(minta.schemaVersion).toBe(1);
    expect(minta.walls.find((wall) => wall.id === "w1")?.heightMm).toBe(2700);
    expect(netWallAreaM2(minta, minta.walls[0])).toBeCloseTo(8.91, 2);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    disposeObject(root);
  });

  it("hiányzó falmagasságnál a fal teteje a belmagasság", () => {
    const minta = sampleModel();
    const hianyos = {
      ...minta,
      walls: minta.walls.map((wall) => ({ ...wall, heightMm: Number.NaN })),
    };
    const root = new THREE.Group();
    addSzintNezet(root, { id: "sz1", padloszintMm: 0, belmagassagMm: 2500, model: hianyos });
    const meret = falMeret(root);
    expect(meret.bottom).toBeCloseTo(0, 3);
    expect(meret.top).toBeCloseTo(falTetoYMm(0, Number.NaN, 2500), 3);
    expect(hianyos.walls[0].heightMm).toBeNaN();
    expect(minta.walls[0].heightMm).toBe(2700);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    disposeObject(root);
  });
});
