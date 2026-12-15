import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { createLepcso } from "../bim/lepcso";
import { moveWall } from "../bim/mozgatas";
import { createPiller } from "../bim/piller";
import { metszetLerak } from "../bim/metszet";
import { createReteg, falRetegSavok, retegradMennyiseg } from "../bim/retegrad";
import { falRetegSavPoligonok, netWallAreaM2, wallFootprints } from "../model/geometry";
import { buildingDocument, parseApiDocument } from "../model/io";
import { addNode, addWall, emptyModel, setFalRetegsorok } from "../model/mutate";
import { sampleModel } from "../model/sample";
import { addSzintNezet, addSzerkezet3d, alkalmazMetszet, disposeObject, RETEG_SZIN } from "./buildingScene";
import { falAllapotMennyiseg, falRetegMennyiseg, falRetegPanel, ujLepcso } from "./szerkezet";
import { sectionPlane } from "./viewLayers";

function worldExtent(mesh: THREE.Mesh): { bottom: number; top: number } {
  const world = new THREE.Vector3();
  const scale = new THREE.Vector3();
  mesh.getWorldPosition(world);
  mesh.getWorldScale(scale);
  const height = (mesh.geometry as unknown as { parameters: { height: number } }).parameters.height;
  const half = (height * scale.y) / 2;
  return { bottom: world.y - half, top: world.y + half };
}

describe("lépcső és pillér a 3D nézetben, falréteg a panelen", () => {
  it("a 16 fokos alaplépcső 16 fellépés, a Ø300 pillér henger, a metszet ugyanaz", () => {
    const lepcso = ujLepcso("lc1", 1200, 800);
    if (!lepcso) throw new Error("lepcso");
    expect(lepcso.stepCount).toBe(16);
    const kor = createPiller({ id: "pl1", x: 400, y: 500, kind: "KOR", widthMm: 300 });
    if (!kor) throw new Error("piller");
    expect(kor.kind).toBe("KOR");
    expect(kor.widthMm).toBe(300);

    const root = new THREE.Group();
    addSzerkezet3d(root, [lepcso], [kor]);
    root.updateMatrixWorld(true);

    const boxes: THREE.Mesh[] = [];
    const cylinders: THREE.Mesh[] = [];
    root.traverse((node) => {
      const mesh = node as THREE.Mesh;
      if (mesh.geometry instanceof THREE.BoxGeometry) boxes.push(mesh);
      if (mesh.geometry instanceof THREE.CylinderGeometry) cylinders.push(mesh);
    });
    expect(boxes).toHaveLength(16);
    expect(root.getObjectByName("lepcso-lc1-fok-15")).toBeTruthy();
    expect(cylinders).toHaveLength(1);

    const henger = cylinders[0].geometry as THREE.CylinderGeometry;
    expect(henger.parameters.radiusTop).toBeCloseTo(0.15, 6);
    expect(henger.parameters.radiusBottom).toBeCloseTo(0.15, 6);

    const holder = root.getObjectByName("lepcso-lc1");
    expect(holder?.position.x).toBe(1200);
    expect(holder?.position.y).toBe(0);
    expect(holder?.position.z).toBe(800);
    expect(holder?.scale.x).toBe(1000);

    const elso = root.getObjectByName("lepcso-lc1-fok-0") as THREE.Mesh;
    const utolso = root.getObjectByName("lepcso-lc1-fok-15") as THREE.Mesh;
    const elsoMeret = elso.geometry as THREE.BoxGeometry;
    expect(elsoMeret.parameters.width).toBeCloseTo(lepcso.widthMm / 1000, 6);
    expect(elsoMeret.parameters.height).toBeCloseTo(lepcso.riseMm / 1000, 6);
    expect(elsoMeret.parameters.depth).toBeCloseTo(lepcso.runMm / 1000, 6);
    const lepcsoMagassag = worldExtent(utolso);
    const lepcsoTalp = worldExtent(elso);
    expect(lepcsoTalp.bottom).toBeCloseTo(0, 4);
    expect(lepcsoMagassag.top).toBeCloseTo(lepcso.stepCount * lepcso.riseMm, 3);

    const pillerMagassag = worldExtent(cylinders[0]);
    expect(pillerMagassag.bottom).toBeCloseTo(0, 4);
    expect(pillerMagassag.top).toBeCloseTo(kor.heightMm, 3);

    const spec = sectionPlane(1000);
    const plane = new THREE.Plane(new THREE.Vector3(spec.nx, spec.ny, spec.nz), spec.constant);
    expect(plane.distanceToPoint(new THREE.Vector3(1200, lepcsoMagassag.top, 800))).toBeLessThan(0);
    expect(plane.distanceToPoint(new THREE.Vector3(1200, lepcsoTalp.bottom, 800))).toBeGreaterThan(0);
    expect(plane.distanceToPoint(new THREE.Vector3(400, pillerMagassag.top, 500))).toBeLessThan(0);
    expect(plane.distanceToPoint(new THREE.Vector3(400, pillerMagassag.bottom, 500))).toBeGreaterThan(0);

    const forgatott = createLepcso({ id: "lc90", x: 10, y: 20, rotationDeg: 90 });
    if (!forgatott) throw new Error("forgatott");
    const irany = new THREE.Group();
    addSzerkezet3d(irany, [forgatott], []);
    expect(irany.getObjectByName("lepcso-lc90")?.rotation.y).toBeCloseTo(-Math.PI / 2, 6);
    expect(irany.getObjectByName("lepcso-lc90")?.position.z).toBe(20);

    disposeObject(root);
    disposeObject(irany);
  });

  it("a 15+300+15 réteg 300 mm falnál nincs rendben, az eltérés a panel adatában van", () => {
    const retegek = [
      createReteg({ id: "v1", anyag: "VAKOLAT", thicknessMm: 15 }),
      createReteg({ id: "t1", anyag: "TEGLA", thicknessMm: 300 }),
      createReteg({ id: "v2", anyag: "VAKOLAT", thicknessMm: 15 }),
    ];
    if (retegek.some((reteg) => !reteg)) throw new Error("reteg");
    const kesz = retegek.filter((reteg) => reteg !== null);
    const panel = falRetegPanel({ thicknessMm: 300, retegek: kesz });
    expect(panel.rendben).toBe(false);
    expect(panel.elteresMm).toBe(30);
    expect(panel.osszegMm).toBe(330);
    expect(panel.retegek.map((reteg) => reteg.nev)).toEqual(["Vakolat", "Tégla", "Vakolat"]);

    const minta = sampleModel();
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(falRetegMennyiseg(minta)).toEqual([]);

    const reteges = setFalRetegsorok(minta, "w1", kesz);
    expect(szakagMennyiseg(bimKimutatas(reteges), "FALAZAT", "m2")).toBe(35.91);
    const allapotOsszeg = Math.round(falAllapotMennyiseg(reteges).reduce((sum, sor) => sum + sor.areaM2, 0) * 100) / 100;
    expect(allapotOsszeg).toBe(35.91);
    expect(allapotOsszeg).not.toBe(35.91 * 2);

    const fal = reteges.walls.find((wall) => wall.id === "w1");
    if (!fal?.retegek) throw new Error("fal");
    const sorok = falRetegMennyiseg(reteges);
    const terulet = netWallAreaM2(reteges, fal);
    expect(terulet).toBeCloseTo(8.91, 2);
    expect(sorok.map(({ id, ...sor }) => sor)).toEqual(retegradMennyiseg(fal.retegek, terulet));
    expect(sorok.every((sor) => sor.areaM2 === 8.91)).toBe(true);
    expect(sorok.reduce((sum, sor) => sum + sor.areaM2, 0)).not.toBe(35.91);
    expect(sorok.reduce((sum, sor) => sum + sor.areaM2, 0)).not.toBe(35.91 * 2);

    const mentett = parseApiDocument(JSON.parse(JSON.stringify(buildingDocument(reteges, {}, []))));
    expect(mentett.ok).toBe(true);
    if (!mentett.ok) return;
    expect(mentett.model.schemaVersion).toBe(1);
    expect(mentett.model.walls.find((wall) => wall.id === "w1")?.retegek).toEqual(kesz);
    expect(mentett.model.walls.filter((wall) => wall.id !== "w1").every((wall) => wall.retegek === undefined)).toBe(true);
    expect(moveWall(mentett.model, "w1", 200, 0).walls.find((wall) => wall.id === "w1")?.retegek).toEqual(kesz);
    expect(szakagMennyiseg(bimKimutatas(mentett.model), "FALAZAT", "m2")).toBe(35.91);
  });

  it("a régi modell réteg nélkül betölt, a coerce a hibás réteget eldobja és a vastagságot szorítja", () => {
    const regi = parseApiDocument(JSON.parse(JSON.stringify(sampleModel())));
    expect(regi.ok).toBe(true);
    if (!regi.ok) return;
    expect(regi.model.schemaVersion).toBe(1);
    expect(regi.model.walls.every((wall) => wall.retegek === undefined)).toBe(true);

    const forras = sampleModel();
    const raw = {
      ...forras,
      walls: forras.walls.map((wall, index) => {
        if (index === 0) {
          return {
            ...wall,
            retegek: [
              { id: "v1", anyag: "VAKOLAT", thicknessMm: 0, nev: "" },
              { id: "rossz", anyag: "BETON", thicknessMm: 100 },
              { id: "   ", anyag: "TEGLA", thicknessMm: 300 },
              { id: "t1", anyag: "TEGLA", thicknessMm: 900, nev: "Tégla" },
              { anyag: "GIPSZKARTON", thicknessMm: 12 },
            ],
          };
        }
        if (index === 1) return { ...wall, retegek: "rossz" };
        return wall;
      }),
    };
    const parsed = parseApiDocument(raw);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.walls[0].retegek).toEqual([
      { id: "v1", nev: "Vakolat", thicknessMm: 1, anyag: "VAKOLAT" },
      { id: "t1", nev: "Tégla", thicknessMm: 600, anyag: "TEGLA" },
    ]);
    expect(parsed.model.walls[1].retegek).toBeUndefined();
    expect(parsed.model.walls[2].retegek).toBeUndefined();
    expect(szakagMennyiseg(bimKimutatas(parsed.model), "FALAZAT", "m2")).toBe(35.91);
  });

  it("a 15+300+15 fal három 3D test, a réteg nélküli egy, a 2D sávok a rétegek", () => {
    const retegek = [
      createReteg({ id: "v1", anyag: "VAKOLAT", thicknessMm: 15 }),
      createReteg({ id: "t1", anyag: "TEGLA", thicknessMm: 300 }),
      createReteg({ id: "v2", anyag: "VAKOLAT", thicknessMm: 15 }),
    ];
    if (retegek.some((reteg) => !reteg)) throw new Error("reteg");
    const kesz = retegek.filter((reteg) => reteg !== null);

    let model = emptyModel("reteges fal");
    model = addNode(model, 0, 0, "a");
    model = addNode(model, 2000, 0, "b");
    model = addNode(model, 2000, 1500, "c");
    model = addWall(model, ["a", "b"], {
      id: "w1",
      discipline: "FALAZAT",
      thicknessMm: 300,
      heightMm: 2700,
      eszkozId: null,
    });
    model = addWall(model, ["b", "c"], {
      id: "w2",
      discipline: "FALAZAT",
      thicknessMm: 300,
      heightMm: 2700,
      eszkozId: null,
    });
    model = setFalRetegsorok(model, "w1", kesz);

    const m1 = metszetLerak(undefined, { x: 1000, y: -400 }, { x: 1000, y: 1800 }, "mv1");
    expect(m1?.[0].jel).toBe("M1");
    const root = new THREE.Group();
    addSzintNezet(root, {
      id: "sz1",
      padloszintMm: 0,
      belmagassagMm: 2700,
      model,
      metszet: m1?.[0],
    });
    root.updateMatrixWorld(true);
    alkalmazMetszet(root, true, 1200);

    const falTestek = (wallId: string) => {
      const lista: THREE.Mesh[] = [];
      root.traverse((node) => {
        const mesh = node as THREE.Mesh;
        if (mesh.userData.wallId === wallId && mesh.geometry instanceof THREE.BoxGeometry) lista.push(mesh);
      });
      return lista;
    };
    const harom = falTestek("w1");
    const egy = falTestek("w2");
    expect(harom).toHaveLength(3);
    expect(egy).toHaveLength(1);

    const melyseg = (mesh: THREE.Mesh) => (mesh.geometry as THREE.BoxGeometry).parameters.depth;
    const melysegek = harom.map(melyseg);
    const teljes = melysegek.reduce((sum, depth) => sum + depth, 0);
    expect(teljes).toBeCloseTo(300, 4);
    expect(melysegek[1] / teljes).toBeCloseTo(300 / 330, 6);
    expect(harom[0].position.z).toBeLessThan(0);
    expect(harom[2].position.z).toBeGreaterThan(0);
    expect(harom[1].position.z).toBeCloseTo(0, 4);
    const szin = (mesh: THREE.Mesh) => (mesh.material as THREE.MeshStandardMaterial).color.getHex();
    expect(szin(harom[0])).toBe(RETEG_SZIN.VAKOLAT);
    expect(szin(harom[1])).toBe(RETEG_SZIN.TEGLA);
    expect(szin(harom[2])).toBe(RETEG_SZIN.VAKOLAT);
    expect(melyseg(egy[0])).toBeCloseTo(300, 4);
    expect(szin(egy[0])).toBe(0xb4633a);

    for (const mesh of harom) {
      const anyag = mesh.material as THREE.MeshStandardMaterial;
      expect(anyag.clippingPlanes).toHaveLength(2);
      expect(anyag.clippingPlanes?.some((plane) => Math.abs(plane.normal.y) < 1e-8)).toBe(true);
    }
    expect(harom[0].material).not.toBe(harom[1].material);

    const lapon = wallFootprints(model).find((footprint) => footprint.wallId === "w1");
    const savok = falRetegSavPoligonok(lapon?.polygon ?? [], falRetegSavok(300, kesz), 300);
    expect(savok).toHaveLength(kesz.length);
    const ys = savok.flat().map((point) => point.y);
    expect(Math.min(...ys)).toBeLessThan(0);
    expect(Math.max(...ys)).toBeGreaterThan(0);
    const sima = wallFootprints(model).find((footprint) => footprint.wallId === "w2");
    expect(falRetegSavPoligonok(sima?.polygon ?? [], falRetegSavok(300, undefined), 300)).toHaveLength(0);

    expect(szakagMennyiseg(bimKimutatas(sampleModel()), "FALAZAT", "m2")).toBe(35.91);
    expect(model.schemaVersion).toBe(1);
    disposeObject(root);
  });
});
