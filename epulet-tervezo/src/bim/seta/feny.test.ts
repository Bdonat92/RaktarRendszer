import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { sokszogKozep } from "../nyilas/spaletta";
import { buildingDocument } from "../../model/io";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, Room } from "../../model/types";
import { disposeObject } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import { KEP_MENTES } from "../../ui/menu";
import { kozosPillanat, lepes, uresTortenet } from "../../ui/tortenet";
import { lampaFejLocalisMm } from "./feny";
import { setaCsoport } from "./jelenet";
import { setaKep, setaKepFajlnev } from "./kep";
import { setaBelepes, setaNemLepes } from "./seta";

function anyag(mesh: THREE.Object3D | undefined): THREE.MeshStandardMaterial {
  return (mesh as THREE.Mesh).material as THREE.MeshStandardMaterial;
}

function fenyesSzoba(): { model: BuildingModel; room: Room } {
  const alap = sampleModel();
  const room = detectRooms(alap)[0];
  const model: BuildingModel = {
    ...alap,
    surfaces: alap.surfaces.map((surface) => {
      if (surface.kind === "PADLO") return { ...surface, eszkozId: 8 };
      if (surface.kind === "FAL") return { ...surface, eszkozId: 9 };
      return surface;
    }),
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
    electrical: [
      ...alap.electrical.filter((device) => device.kind !== "LAMPA"),
      { id: "sw", roomId: room.id, eszkozId: null, kind: "KAPCSZO", x: 200, y: 1500, wallId: "w4" },
      { id: "fal", roomId: room.id, eszkozId: null, kind: "LAMPA", x: 4000, y: 800, wallId: "w2" },
      { id: "men", roomId: room.id, eszkozId: 23, kind: "LAMPA", x: 800, y: 1500, ceiling: true },
      { id: "men2", roomId: room.id, eszkozId: null, kind: "LAMPA", x: 3200, y: 1500, ceiling: true },
    ],
    eszkozTexturak: [
      { eszkozId: 8, textura: "csempe" },
      { eszkozId: 9, textura: "festek" },
      { eszkozId: 23, textura: "fem" },
    ],
  };
  return { model, room };
}

describe("séta fény és kép", () => {
  it("a mennyezeti lámpa a saját pontján a járófelület mintájára vet, a rúd nem fényforrás", () => {
    const { model, room } = fenyesSzoba();
    const group = setaCsoport(model, room, false, []);
    group.updateMatrixWorld(true);
    const magas = room.heightMm > 0 ? room.heightMm : 2700;
    const sav = lampaFejLocalisMm(420);
    const feny = group.getObjectByName("seta-feny-men") as THREE.SpotLight;
    const cel = group.getObjectByName("seta-feny-cel-men") as THREE.Object3D;
    const masik = group.getObjectByName("seta-feny-men2") as THREE.SpotLight;
    const padlo = group.getObjectByName("seta-padlo") as THREE.Mesh;
    const lampa = group.getObjectByName("seta-szerelveny-men") as THREE.Mesh;

    expect(feny).toBeInstanceOf(THREE.SpotLight);
    expect(feny.userData.forras).toBe("fej");
    expect(feny.userData.rudFeny).toBe(false);
    expect(feny.userData.fajta).toBe("mennyezet");
    expect(feny.castShadow).toBe(true);
    expect(feny.shadow.mapSize.x).toBeGreaterThanOrEqual(2048);
    expect(feny.shadow.radius).toBeGreaterThan(1);
    expect(feny.position.x).toBeCloseTo(800, 3);
    expect(feny.position.z).toBeCloseTo(1500, 3);
    expect(feny.position.y).toBeCloseTo(magas - 420 + sav.fejKozep, 3);
    expect(feny.position.y).toBeGreaterThan(magas - 420 + sav.rudTeteje);
    expect(masik.position.x).toBeCloseTo(3200, 3);
    expect(masik.position.x).not.toBeCloseTo(feny.position.x, 0);
    expect(cel.position.y).toBeLessThan(feny.position.y);
    expect(cel.position.x).toBeCloseTo(feny.position.x, 3);
    expect(cel.position.z).toBeCloseTo(feny.position.z, 3);

    const padloAnyag = anyag(padlo);
    expect(padloAnyag.map).toBeTruthy();
    expect(padloAnyag.userData.textura).toBe("csempe");
    expect(padlo.receiveShadow).toBe(true);
    const le = new THREE.Vector3(0, -1, 0);
    const talalat = new THREE.Raycaster(feny.position.clone(), le).intersectObject(padlo, false);
    expect(talalat.length).toBeGreaterThan(0);

    expect(lampa.userData.alak).toBe("rud-fej");
    expect(lampa.userData.rudFeny).toBe(false);
    expect(lampa.geometry).not.toBeInstanceOf(THREE.BoxGeometry);
    expect(lampa.geometry.getAttribute("position").count).toBe(16);
    expect(lampa.castShadow).toBe(false);
    const lampaAnyag = anyag(lampa);
    expect(lampaAnyag.emissive.getHex()).toBe(0);
    expect(lampaAnyag.emissiveIntensity).toBe(0);
    const szin = lampa.geometry.getAttribute("color");
    expect(szin.getX(0)).toBeLessThan(szin.getX(8));

    const butor = group.getObjectByName("seta-butor-b1") as THREE.Mesh;
    const irany = new THREE.Vector3(butor.position.x, 0, butor.position.z).sub(feny.position).normalize();
    const ut = new THREE.Raycaster(feny.position.clone(), irany).intersectObjects([butor, padlo], false);
    expect(butor.castShadow).toBe(true);
    expect(butor.receiveShadow).toBe(true);
    expect(ut[0]?.object).toBe(butor);
    expect(ut.some((hit) => hit.object === padlo)).toBe(true);

    const fal = group.children.find((node) => {
      const mesh = node as THREE.Mesh;
      return node.name.startsWith("seta-fal-") && anyag(mesh).userData.textura === "festek";
    }) as THREE.Mesh;
    expect(fal.receiveShadow).toBe(true);
    expect(fal.castShadow).toBe(true);
    expect(anyag(fal).shadowSide).toBe(THREE.FrontSide);
    const falUt = new THREE.Raycaster(
      feny.position.clone(),
      new THREE.Vector3(fal.position.x, fal.position.y, fal.position.z).sub(feny.position).normalize(),
    ).intersectObject(fal, false);
    expect(falUt.length).toBeGreaterThan(0);
    expect(group.getObjectByName("seta-kivagas-o1")?.receiveShadow).toBe(true);
    expect(group.getObjectByName("seta-kivagas-o1")?.castShadow).toBe(true);
    expect(group.getObjectByName("seta-nyilas-o1")?.castShadow).toBe(true);
    const nevek: string[] = [];
    group.traverse((node) => nevek.push(node.name));
    expect(nevek.join(" ")).not.toMatch(/gltf/i);

    disposeObject(group);
  });

  it("a fali lámpa a szoba felé világít, a dugalj és a kapcsoló nem ad fényt", () => {
    const { model, room } = fenyesSzoba();
    const group = setaCsoport(model, room, false, []);
    const feny = group.getObjectByName("seta-feny-fal") as THREE.SpotLight;
    const cel = group.getObjectByName("seta-feny-cel-fal") as THREE.Object3D;
    const kozep = sokszogKozep(room.polygon);
    expect(feny).toBeInstanceOf(THREE.SpotLight);
    expect(feny.userData.fajta).toBe("fal");
    expect(feny.userData.forras).toBe("fej");
    const dx = cel.position.x - feny.position.x;
    const dy = cel.position.y - feny.position.y;
    const dz = cel.position.z - feny.position.z;
    expect(Math.abs(dy)).toBeLessThan(1);
    expect(kozep).not.toBeNull();
    const aSzoba = dx * (kozep!.x - feny.position.x) + dz * (kozep!.y - feny.position.z);
    expect(aSzoba).toBeGreaterThan(0);
    expect(group.getObjectByName("seta-feny-e1")).toBeUndefined();
    expect(group.getObjectByName("seta-feny-sw")).toBeUndefined();
    const spotok: string[] = [];
    group.traverse((node) => {
      if (node instanceof THREE.SpotLight) spotok.push(node.name);
    });
    expect(spotok.sort()).toEqual(["seta-feny-fal", "seta-feny-men", "seta-feny-men2"]);
    disposeObject(group);
  });

  it("a minta mennyezeti lámpája a séta belmagasságán világít, a rúd nem", () => {
    const model = sampleModel();
    const room = detectRooms(model)[0];
    const lampa = model.electrical.find((device) => device.kind === "LAMPA" && device.ceiling);
    expect(lampa).toMatchObject({ id: "e2", x: 2000, y: 1500, mountMm: 2700, ceiling: true, eszkozId: null });
    expect(model.schemaVersion).toBe(1);
    const group = setaCsoport(model, room, false, []);
    group.updateMatrixWorld(true);
    const magas = room.heightMm > 0 ? room.heightMm : 2700;
    const sav = lampaFejLocalisMm(420);
    const feny = group.getObjectByName("seta-feny-e2") as THREE.SpotLight;
    const cel = group.getObjectByName("seta-feny-cel-e2") as THREE.Object3D;
    const test = group.getObjectByName("seta-szerelveny-e2") as THREE.Mesh;
    expect(feny).toBeInstanceOf(THREE.SpotLight);
    expect(feny.userData.forras).toBe("fej");
    expect(feny.userData.rudFeny).toBe(false);
    expect(feny.userData.fajta).toBe("mennyezet");
    expect(feny.position.x).toBeCloseTo(2000, 3);
    expect(feny.position.z).toBeCloseTo(1500, 3);
    expect(feny.position.y).toBeCloseTo(magas - 420 + sav.fejKozep, 3);
    expect(cel.position.y).toBeLessThan(feny.position.y);
    expect(test.userData.alak).toBe("rud-fej");
    expect(test.userData.rudFeny).toBe(false);
    disposeObject(group);
  });

  it("lámpa nélkül a szoba nem fekete", () => {
    const minta = sampleModel();
    const model = { ...minta, electrical: minta.electrical.filter((device) => device.kind !== "LAMPA") };
    const room = detectRooms(model)[0];
    const group = setaCsoport(model, room, false, []);
    const alap = group.getObjectByName("seta-alapfeny") as THREE.AmbientLight;
    const eg = group.getObjectByName("seta-egfeny") as THREE.HemisphereLight;
    expect(alap).toBeInstanceOf(THREE.AmbientLight);
    expect(alap.intensity).toBeGreaterThan(0);
    expect(alap.intensity).toBeLessThan(1);
    expect(alap.color.getHex()).not.toBe(0);
    expect(eg).toBeInstanceOf(THREE.HemisphereLight);
    expect(eg.intensity).toBeGreaterThan(0);
    expect(eg.intensity).toBeLessThan(1);
    expect(alap.intensity + eg.intensity).toBeGreaterThan(0.4);
    const padlo = anyag(group.getObjectByName("seta-padlo"));
    expect(padlo.color.getHex()).not.toBe(0);
    let db = 0;
    group.traverse((node) => {
      if ((node as THREE.SpotLight).isSpotLight || (node as THREE.PointLight).isPointLight) db += 1;
    });
    expect(db).toBe(0);
    expect(group.getObjectByName("seta-feny-e1")).toBeUndefined();
    disposeObject(group);
  });

  it("a PNG a séta kamerájának a képe, a fájlnév a helyiségből jön, a quantityLines hossza marad", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    const room = detectRooms(model)[0];
    const sorok = quantities(model);
    const nevek = { [room.id]: "Nappali" };
    const hossza = buildingDocument(model, nevek, sorok).quantityLines.length;
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, nevek));
    const kamera = setaBelepes("kijeloles", model, room, { x: 1800, y: 1200 }, 0);
    expect(kamera).not.toBeNull();
    const png = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";
    const mentett = setaKep({ kamera: kamera!, helyisegNev: "Nappali", png });

    expect(KEP_MENTES).toBe("Kép mentése");
    expect(setaKepFajlnev(room.name)).toBe("helyiseg-1.png");
    expect(mentett.fajlnev).toBe("nappali.png");
    expect(mentett.png).toBe(png);
    expect(mentett.png.startsWith("data:image/png")).toBe(true);
    expect(mentett.allas.x).toBe(kamera!.x);
    expect(mentett.allas.z).toBe(kamera!.y);
    expect(mentett.allas.y).toBe(kamera!.szemMm - kamera!.padloMm);
    expect(mentett.allas.celZ).toBeCloseTo(kamera!.y + 1, 5);
    expect(buildingDocument(model, nevek, quantities(model)).quantityLines).toHaveLength(hossza);
    expect(quantities(model)).toHaveLength(sorok.length);
    expect(setaNemLepes(tortenet)).toBe(tortenet);
    expect(JSON.stringify(model)).toBe(elotte);

    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    const svg = lapSvg({ szintNev: "Földszint", model, kotak: true });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(svg).not.toContain("data:image");
    const vonalak = [...svg.matchAll(/<line\b([^>]*)\/>/g)].map((match) => {
      const attrs: Record<string, string> = {};
      for (const attr of match[1].matchAll(/([\w:-]+)="([^"]*)"/g)) attrs[attr[1]] = attr[2];
      return {
        szerep: attrs["data-szerep"],
        x1: Number(attrs.x1),
        y1: Number(attrs.y1),
        x2: Number(attrs.x2),
        y2: Number(attrs.y2),
      };
    }).filter((vonal) => vonal.szerep === "kota");
    const vizszintes = vonalak.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = vonalak.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) {
      expect(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1)).toBeCloseTo(80, 0);
    }
    for (const vonal of fuggoleges) {
      expect(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1)).toBeCloseTo(60, 0);
    }
  });
});
