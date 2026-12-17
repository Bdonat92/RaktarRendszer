import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { quantities } from "../model/quantities";
import { sampleModel } from "../model/sample";
import type { BuildingModel } from "../model/types";
import {
  addSzintNezet,
  disposeObject,
  igazitNapArnyekot,
  NEZET3D_ALAPFENY_ERO,
  NEZET3D_NAP_NEV,
  NEZET3D_TALAJ_NEV,
  nezet3dFenyek,
  nezet3dTalaj,
} from "./buildingScene";

function butorosMinta(): BuildingModel {
  const alap = sampleModel();
  return {
    ...alap,
    butorok: [{
      id: "b1",
      kind: "ASZTAL",
      eszkozId: null,
      x: 2000,
      y: 1500,
      widthMm: 1200,
      depthMm: 800,
      heightMm: 750,
      rotationDeg: 0,
    }],
  };
}

describe("3D nézet árnyék", () => {
  it("a nap árnyékot vet, a fal a bútor és a padló fogad, a kitöltés nem hagy fekete foltot", () => {
    const model = butorosMinta();
    const elotte = JSON.stringify(model);
    const fenyek = nezet3dFenyek();
    const nap = fenyek.getObjectByName(NEZET3D_NAP_NEV) as THREE.DirectionalLight;
    const alap = fenyek.getObjectByName("nezet3d-alapfeny") as THREE.AmbientLight;
    const eg = fenyek.getObjectByName("nezet3d-egfeny") as THREE.HemisphereLight;
    const talaj = nezet3dTalaj();

    expect(nap).toBeInstanceOf(THREE.DirectionalLight);
    expect(nap.castShadow).toBe(true);
    expect(nap.shadow.mapSize.x).toBeGreaterThanOrEqual(2048);
    expect(alap.intensity).toBe(NEZET3D_ALAPFENY_ERO);
    expect(alap.intensity).toBeGreaterThan(0);
    expect(eg).toBeInstanceOf(THREE.HemisphereLight);
    expect(eg.intensity).toBeGreaterThan(0);
    expect(alap.intensity + eg.intensity).toBeGreaterThan(0.5);
    expect(talaj.name).toBe(NEZET3D_TALAJ_NEV);
    expect(talaj.receiveShadow).toBe(true);
    expect(talaj.castShadow).toBe(false);

    const root = new THREE.Group();
    addSzintNezet(root, { id: "sz1", padloszintMm: 0, belmagassagMm: 2700, model });
    igazitNapArnyekot(nap, root);

    const fal = root.getObjectByName("fal-w1-0") as THREE.Mesh;
    let padloMesh: THREE.Mesh | null = null;
    root.traverse((node) => {
      if (!padloMesh && node.name.startsWith("padlo-")) padloMesh = node as THREE.Mesh;
    });
    const butor = root.getObjectByName("butor-b1") as THREE.Mesh;
    const nyilas = root.getObjectByName("nyilas-o1") as THREE.Mesh;

    expect(fal).toBeTruthy();
    expect(fal.castShadow).toBe(true);
    expect(fal.receiveShadow).toBe(true);
    expect((fal.material as THREE.MeshStandardMaterial).shadowSide).toBe(THREE.DoubleSide);
    expect(padloMesh).toBeTruthy();
    expect(padloMesh!.receiveShadow).toBe(true);
    expect(butor).toBeTruthy();
    expect(butor.castShadow).toBe(true);
    expect(butor.receiveShadow).toBe(true);
    expect(nyilas).toBeTruthy();
    expect(nyilas.castShadow).toBe(true);
    expect(nyilas.receiveShadow).toBe(true);

    expect(nap.shadow.camera.right - nap.shadow.camera.left).toBeGreaterThan(4000);
    expect(nap.shadow.camera.far).toBeGreaterThan(nap.shadow.camera.near);

    const napIrany = nap.position.clone().sub(nap.target.position).normalize();
    const falTalalat = new THREE.Raycaster(
      fal.position.clone().add(napIrany.clone().multiplyScalar(4000)),
      napIrany.clone().negate(),
    ).intersectObject(fal, false);
    expect(falTalalat.length).toBeGreaterThan(0);

    const minta = sampleModel();
    const mintaNezet = new THREE.Group();
    addSzintNezet(mintaNezet, { id: "minta", padloszintMm: 0, belmagassagMm: 2700, model: minta });
    const mintaFeny = mintaNezet.getObjectByName("nezet3d-feny-e2") as THREE.SpotLight;
    const mintaCel = mintaNezet.getObjectByName("nezet3d-feny-cel-e2") as THREE.Object3D;
    const mintaLampa = mintaNezet.getObjectByName("szerelveny-e2") as THREE.Mesh;
    expect(minta.electrical.some((device) => device.id === "e2" && device.ceiling)).toBe(true);
    expect(mintaFeny).toBeInstanceOf(THREE.SpotLight);
    expect(mintaFeny.userData.forras).toBe("fej");
    expect(mintaFeny.userData.rudFeny).toBe(false);
    expect(mintaFeny.userData.fajta).toBe("mennyezet");
    expect(mintaFeny.intensity).toBeGreaterThan(0);
    expect(mintaFeny.position.x).toBeCloseTo(2000, 3);
    expect(mintaFeny.position.z).toBeCloseTo(1500, 3);
    expect(mintaCel.position.y).toBeLessThan(mintaFeny.position.y);
    expect(mintaLampa.userData.alak).toBe("rud-fej");
    expect(mintaLampa.castShadow).toBe(false);

    expect(model.schemaVersion).toBe(1);
    expect(JSON.stringify(model)).toBe(elotte);
    expect(quantities(model).filter((line) => line.discipline === "FALAZAT").reduce((sum, line) => sum + line.quantity, 0)).toBeCloseTo(35.91, 2);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);

    disposeObject(root);
    disposeObject(mintaNezet);
    disposeObject(fenyek);
    disposeObject(talaj);
  });
});
