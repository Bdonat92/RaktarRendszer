import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { moveNode } from "../mozgatas";
import { setaCsoport } from "../seta/jelenet";
import { parseEszkozLista } from "../../model/eszkoz";
import { parseApiDocument, parseBuildingModel } from "../../model/io";
import { irEszkozTextura } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, Room } from "../../model/types";
import { disposeObject, shellGroup } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import { texturaEszkozre, texturaMinta } from "./textura";

function csempesModell(): { model: BuildingModel; room: Room } {
  const alap = sampleModel();
  const room = detectRooms(alap)[0];
  const model: BuildingModel = {
    ...alap,
    surfaces: alap.surfaces.map((surface) => (
      surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
    )),
    butorok: [{
      id: "b1",
      kind: "ASZTAL",
      eszkozId: 15,
      x: 2000,
      y: 1500,
      widthMm: 1200,
      depthMm: 800,
      heightMm: 750,
      rotationDeg: 0,
    }],
    electrical: [
      ...alap.electrical,
      { id: "lp", roomId: room.id, eszkozId: 23, kind: "LAMPA", x: 2000, y: 1500, ceiling: true },
    ],
    eszkozTexturak: [
      { eszkozId: 8, textura: "csempe" },
      { eszkozId: 15, textura: "fa" },
      { eszkozId: 23, textura: "fem" },
    ],
  };
  return { model, room };
}

function anyag(mesh: THREE.Object3D | undefined): THREE.MeshStandardMaterial {
  return (mesh as THREE.Mesh).material as THREE.MeshStandardMaterial;
}

function felsoCsucsok(mesh: THREE.Mesh): { x: number; z: number; u: number; v: number }[] {
  const pos = mesh.geometry.getAttribute("position");
  const normal = mesh.geometry.getAttribute("normal");
  const uv = mesh.geometry.getAttribute("uv");
  const lista: { x: number; z: number; u: number; v: number }[] = [];
  for (let i = 0; i < pos.count; i += 1) {
    if (Math.abs(normal.getY(i)) < 0.9) continue;
    lista.push({ x: pos.getX(i), z: pos.getZ(i), u: uv.getX(i), v: uv.getY(i) });
  }
  return lista;
}

describe("eszköz textúra", () => {
  it("csempe kulccsal a járófelület 300 mm-es rács, érdesség 0,25", () => {
    const { model, room } = csempesModell();
    const seta = setaCsoport(model, room, false, []);
    const padlo = seta.getObjectByName("seta-padlo") as THREE.Mesh;
    const setaAnyag = anyag(padlo);
    expect(setaAnyag.roughness).toBe(0.25);
    expect(setaAnyag.userData.ismetlesMm).toEqual({ szelesseg: 300, magassag: 300 });
    expect(setaAnyag.map).toBeTruthy();
    expect(setaAnyag.normalMap).toBeTruthy();
    expect(setaAnyag.map?.wrapS).toBe(THREE.RepeatWrapping);
    const setaUv = felsoCsucsok(padlo);
    expect(setaUv.length).toBeGreaterThan(2);
    for (const pont of setaUv) {
      expect(pont.u).toBeCloseTo(pont.x / 300, 3);
      expect(pont.v).toBeCloseTo(pont.z / 300, 3);
    }

    const haz = shellGroup(model);
    const lap = haz.getObjectByName(`padlo-${room.id}`) as THREE.Mesh;
    const lapAnyag = anyag(lap);
    expect(lapAnyag.roughness).toBe(0.25);
    expect(lapAnyag.userData.ismetlesMm).toEqual({ szelesseg: 300, magassag: 300 });
    const lapUv = felsoCsucsok(lap);
    expect(lapUv.length).toBeGreaterThan(2);
    for (const pont of lapUv) {
      expect(pont.u).toBeCloseTo(pont.x / 300, 3);
      expect(pont.v).toBeCloseTo(pont.z / 300, 3);
    }

    const asztal = seta.getObjectByName("seta-butor-b1") as THREE.Mesh;
    expect(anyag(asztal).roughness).toBe(0.5);
    expect(anyag(asztal).userData.textura).toBe("fa");
    const lampa = seta.getObjectByName("seta-szerelveny-lp") as THREE.Mesh;
    expect(lampa.userData.alak).toBe("rud-fej");
    expect(lampa.geometry).not.toBeInstanceOf(THREE.BoxGeometry);
    expect(anyag(lampa).roughness).toBeCloseTo(0.3, 5);
    expect(anyag(lampa).metalness).toBeGreaterThan(0.2);
    expect(anyag(lampa).metalness).toBeLessThan(0.8);
    expect(seta.getObjectByName("seta-feny-lp")).toBeInstanceOf(THREE.SpotLight);
    const nevek: string[] = [];
    seta.traverse((node) => nevek.push(node.name));
    expect(nevek.join(" ")).not.toMatch(/gltf/i);

    expect(texturaMinta("festek").erdesseg).toBeCloseTo(0.9, 5);
    expect(texturaMinta("festek").femesseg).toBe(0);
    expect(texturaMinta("vakolat").erdesseg).toBeCloseTo(0.85, 5);
    expect(texturaMinta("parketta")).toMatchObject({ szelessegMm: 180, magassagMm: 1200, erdesseg: 0.45 });
    expect(texturaMinta("tegla")).toMatchObject({ szelessegMm: 250, magassagMm: 65, erdesseg: 0.8 });

    disposeObject(seta);
    disposeObject(haz);
  });

  it("kulcs nélkül és ismeretlen kulccsal sík szín, nem dob", () => {
    const alap = sampleModel();
    const room = detectRooms(alap)[0];
    const ures = setaCsoport(alap, room, false, []);
    const sima = anyag(ures.getObjectByName("seta-padlo"));
    expect(sima.map).toBeFalsy();
    expect(sima.roughness).toBeCloseTo(0.86, 5);
    expect(sima.userData.textura).toBeUndefined();

    const idegen: BuildingModel = {
      ...alap,
      surfaces: alap.surfaces.map((surface) => (
        surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
      )),
      eszkozTexturak: [{ eszkozId: 8, textura: "marvany" }],
    };
    expect(texturaEszkozre(idegen, 8)).toBeNull();
    const csoport = setaCsoport(idegen, room, false, []);
    const padlo = anyag(csoport.getObjectByName("seta-padlo"));
    expect(padlo.map).toBeFalsy();
    expect(padlo.roughness).toBeCloseTo(0.86, 5);
    expect(irEszkozTextura(alap, 8, "marvany")).toBe(alap);

    disposeObject(ures);
    disposeObject(csoport);
  });

  it("a régi modell a mező nélkül tölt, a schemaVersion 1", () => {
    const regi = {
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: [],
      walls: [],
      openings: [],
      surfaces: [],
      electrical: [],
      routes: [],
    };
    const parsed = parseBuildingModel(regi);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.eszkozTexturak).toBeUndefined();
    const api = parseApiDocument(regi);
    expect(api.ok).toBe(true);
    if (!api.ok) return;
    expect(api.model.eszkozTexturak).toBeUndefined();
    expect(api.model.schemaVersion).toBe(1);

    const mentett = irEszkozTextura(sampleModel(), 8, "csempe");
    const vissza = parseBuildingModel(JSON.parse(JSON.stringify(mentett)));
    expect(vissza.ok).toBe(true);
    if (!vissza.ok) return;
    expect(vissza.model.schemaVersion).toBe(1);
    expect(vissza.model.eszkozTexturak).toEqual([{ eszkozId: 8, textura: "csempe" }]);
    const uresLista = parseBuildingModel({ ...regi, eszkozTexturak: [] });
    expect(uresLista.ok).toBe(true);
    if (!uresLista.ok) return;
    expect(uresLista.model.eszkozTexturak).toBeUndefined();

    const katalogus = parseEszkozLista({
      eszkozok: [{ id: 8, name: "Csempe", category: "Burkolás", tipus: "", textura: "csempe" }],
    });
    expect(katalogus[0].textura).toBe("csempe");
    expect(texturaEszkozre(sampleModel(), 8, katalogus)).toBe("csempe");
    expect(texturaEszkozre({ eszkozTexturak: [{ eszkozId: 8, textura: null }] }, 8, katalogus)).toBeNull();
    expect(texturaEszkozre(sampleModel(), -8, katalogus)).toBeNull();
    expect(texturaEszkozre({ eszkozTexturak: [{ eszkozId: 8, textura: "csempe" }] }, -8, katalogus)).toBeNull();
  });

  it("a 4×3 m minta 35,91 m², egy 900×2100 ajtó, a lap 1:50, 80 mm és 60 mm", () => {
    const minta = sampleModel();
    const elotte = quantities(minta);
    const utana = irEszkozTextura(minta, 8, "csempe");
    const masodik = irEszkozTextura(utana, 9, "festek");
    expect(quantities(utana)).toEqual(elotte);
    expect(quantities(masodik)).toHaveLength(elotte.length);
    expect(masodik.eszkozTexturak).toEqual([
      { eszkozId: 8, textura: "csempe" },
      { eszkozId: 9, textura: "festek" },
    ]);
    expect(masodik.schemaVersion).toBe(1);
    expect(szakagMennyiseg(bimKimutatas(masodik), "FALAZAT", "m2")).toBe(35.91);
    expect(masodik.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    const mozgatott = moveNode(masodik, "n1", 20, 0);
    expect(mozgatott.eszkozTexturak).toEqual(masodik.eszkozTexturak);

    const svg = lapSvg({ szintNev: "Földszint", model: masodik, kotak: true });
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
