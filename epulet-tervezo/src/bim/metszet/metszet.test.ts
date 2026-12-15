import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { addLevel, type SzintesEpulet } from "../szint";
import { emptyModel } from "../../model/mutate";
import { sampleModel } from "../../model/sample";
import { kozosPillanat, lepes, ujra, uresTortenet, visszavon, type KozosPillanat } from "../../ui/tortenet";
import { addSzintNezet, alkalmazMetszet, disposeObject } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import {
  epuletMetszet,
  metszetBalIrany,
  metszetBeolvas,
  metszetHuz,
  metszetLerak,
  metszetRajzok,
  metszetTorol,
  metszetVagoSik,
  metszetVegpont,
} from "./metszet";

describe("metszetvonal", () => {
  it("két pontból M1, a nézet a rajzolás bal oldala", () => {
    const lista = metszetLerak(undefined, { x: 0, y: 0 }, { x: 4000, y: 0 }, "mv1") ?? [];
    expect(lista).toHaveLength(1);
    expect(lista[0]).toMatchObject({ id: "mv1", x1: 0, y1: 0, x2: 4000, y2: 0, jel: "M1" });
    expect(metszetBalIrany(0, 0, 4000, 0)).toEqual({ x: 0, y: -1 });
    const rajz = metszetRajzok(lista)[0];
    expect(rajz.nyilak[0].y2).toBeLessThan(rajz.nyilak[0].y1);
    expect(rajz.jelek[0].y).toBeLessThan(0);
    expect(rajz.jel).toBe("M1");
    const tukrozott = metszetRajzok(lista, true)[0];
    expect(tukrozott).toMatchObject({ x1: 0, y1: 0, x2: 4000, y2: 0, jel: "M1" });
    expect(tukrozott.nyilak[0].y2).toBeGreaterThan(tukrozott.nyilak[0].y1);
    expect(tukrozott.jelek[0].y).toBeGreaterThan(0);
    expect(metszetLerak(lista, { x: 1, y: 1 }, { x: 1, y: 1 }, "mv2")).toBeNull();
  });

  it("a második vonal M2", () => {
    const elso = metszetLerak(undefined, { x: 0, y: 0 }, { x: 4000, y: 0 }, "mv1") ?? [];
    const ketto = metszetLerak(elso, { x: 0, y: 1500 }, { x: 0, y: 4000 }, "mv2") ?? [];
    expect(ketto.map((vonal) => vonal.jel)).toEqual(["M1", "M2"]);
    expect(metszetBalIrany(0, 1500, 0, 4000)).toEqual({ x: 1, y: 0 });
    const torolt = metszetTorol(ketto, ["mv1"]);
    expect(torolt).toHaveLength(1);
    expect(torolt[0].id).toBe("mv2");
    expect(torolt[0].jel).toBe("M1");
  });

  it("a 3D vágósík a két pont egyenesén megy, a magasság megmarad", () => {
    const sik = metszetVagoSik(0, 1000, 4000, 1000);
    expect(sik).toMatchObject({ nx: 0, ny: 0, nz: -1 });
    expect(sik!.nx * 0 + sik!.nz * 1000 + sik!.constant).toBeCloseTo(0);
    expect(sik!.nx * 4000 + sik!.nz * 1000 + sik!.constant).toBeCloseTo(0);

    const minta = sampleModel();
    const root = new THREE.Group();
    const csoport = addSzintNezet(root, {
      id: "sz1",
      padloszintMm: 0,
      belmagassagMm: 2700,
      model: minta,
      metszet: { x1: 0, y1: 1000, x2: 4000, y2: 1000 },
    });
    expect(csoport.userData.metszetVonal).toEqual({ x1: 0, y1: 1000, x2: 4000, y2: 1000 });
    alkalmazMetszet(root, true, 900);
    let anyag: THREE.Material | null = null;
    root.traverse((node) => {
      const mesh = node as THREE.Mesh;
      if (!anyag && mesh.material && !Array.isArray(mesh.material)) anyag = mesh.material;
    });
    const planes = (anyag as THREE.Material | null)?.clippingPlanes ?? [];
    expect(planes).toHaveLength(2);
    expect(planes[0].normal.y).toBeCloseTo(-1);
    expect(planes[0].constant).toBe(900);
    expect(planes[1].normal.x).toBeCloseTo(0);
    expect(planes[1].normal.y).toBeCloseTo(0);
    expect(planes[1].normal.z).toBeCloseTo(-1);
    expect(planes[1].distanceToPoint(new THREE.Vector3(0, 400, 1000))).toBeCloseTo(0);
    expect(planes[1].distanceToPoint(new THREE.Vector3(4000, 2000, 1000))).toBeCloseTo(0);
    expect(planes[1].distanceToPoint(new THREE.Vector3(0, 0, 0))).toBeGreaterThan(0);
    expect(planes[1].distanceToPoint(new THREE.Vector3(0, 0, 2000))).toBeLessThan(0);
    expect(csoport.userData.metszetNormal).toMatchObject({ x: 0, y: 0, z: -1 });
    expect(minta.schemaVersion).toBe(1);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    disposeObject(root);
  });

  it("régi modell metszet nélkül betölt, a 35,91 marad", () => {
    const minta = sampleModel();
    const epulet = addLevel(addLevel({ szintek: [] }, "Földszint", 0, minta), "Emelet", 3000);
    expect(epulet.szintek[0].metszet).toBeUndefined();
    expect(epulet.szintek[1].metszet).toBeUndefined();
    expect(metszetBeolvas(undefined)).toBeUndefined();
    expect(metszetBeolvas({ jel: "M1" })).toBeUndefined();
    expect(epulet.szintek[0].model.schemaVersion).toBe(1);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);

    const beolvasott = metszetBeolvas([
      { id: "regi", x1: 0, y1: 0, x2: 2000, y2: 0, jel: "X" },
      { id: "", x1: 0, y1: 0, x2: 10, y2: 0 },
      { id: "rossz", x1: 1, y1: 1, x2: 1, y2: 1 },
    ]);
    expect(beolvasott).toEqual([{ id: "regi", x1: 0, y1: 0, x2: 2000, y2: 0, jel: "M1" }]);

    const lerakott = metszetLerak(undefined, { x: 100, y: 200 }, { x: 800, y: 200 }, "mv1");
    const mentett = epuletMetszet(epulet, "sz1", lerakott ?? []);
    expect(mentett.szintek[0].metszet?.[0].jel).toBe("M1");
    expect(mentett.szintek[0].model).toBe(epulet.szintek[0].model);
    expect(szakagMennyiseg(bimKimutatas(mentett.szintek[0].model), "FALAZAT", "m2")).toBe(35.91);

    const svg = lapSvg({ szintNev: "Földszint", model: minta, kotak: true, metszet: mentett.szintek[0].metszet });
    expect(svg).toContain('data-szerep="metszet"');
    expect(svg).toContain('data-szerep="metszet-jel"');
    expect(svg).toContain(">M1<");
    expect(svg).toContain("1:50");

    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, emptyModel()), "Emelet", 3000);
    const hely = metszetLerak(undefined, { x: 0, y: 0 }, { x: 1000, y: 0 }, "mv1") ?? [];
    const elotte = epuletMetszet(alap, "sz1", hely) as SzintesEpulet;
    const utana = epuletMetszet(elotte, "sz1", metszetHuz(hely, ["mv1"], 250, 0)) as SzintesEpulet;
    expect(metszetVegpont(hely, "mv1", "veg", 1800, 40)[0]).toMatchObject({ x1: 0, y1: 0, x2: 1800, y2: 40, jel: "M1" });
    const tortenet = lepes(
      lepes(uresTortenet<KozosPillanat<SzintesEpulet>>(), kozosPillanat(elotte, {})),
      kozosPillanat(utana, {}),
    );
    expect(tortenet.mult).toHaveLength(1);
    expect(tortenet.jelen?.epulet.szintek[0].metszet?.[0].x1).toBe(250);
    expect(visszavon(tortenet).jelen?.epulet.szintek[0].metszet?.[0].x1).toBe(0);
    expect(ujra(visszavon(tortenet)).jelen?.epulet.szintek[0].metszet?.[0].jel).toBe("M1");
  });
});
