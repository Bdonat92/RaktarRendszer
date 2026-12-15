import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { padloYMm } from "../szint";
import { pointInPolygon } from "../../model/geometry";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import { kozosPillanat, lepes, uresTortenet } from "../../ui/tortenet";
import { disposeObject } from "../../ui/buildingScene";
import { setaCsoport } from "./jelenet";
import {
  NYUGODT_ALAP,
  SZEM_MAGASSAG_MM,
  belsoKontur,
  escapeCel,
  feluletSzin,
  setaAllj,
  setaBelepes,
  setaDupla,
  setaLathato,
  setaNemLepes,
  setaVissza,
  type SetaAllapot,
} from "./seta";

function lepesSzam<T>(tortenet: { mult: readonly T[]; jelen: T | null }): number {
  return tortenet.mult.length + (tortenet.jelen ? 1 : 0);
}

function falM2(model: BuildingModel): number {
  return quantities(model)
    .filter((line) => line.discipline === "FALAZAT")
    .reduce((sum, line) => sum + line.quantity, 0);
}

function nevek(root: THREE.Object3D): string[] {
  const lista: string[] = [];
  root.traverse((node) => lista.push(node.name));
  return lista;
}

describe("séta", () => {
  it("kijelölésben a 4×3 m helyiség dupla kattintása beléptet, a szem 1600 mm a padló fölött", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    const sorok = quantities(model);
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, {}));
    const szam = lepesSzam(tortenet);
    const room = detectRooms(model)[0];
    const padlo = padloYMm({ name: "Földszint" });
    const allapot: SetaAllapot = { seta: null, tool: "kijeloles" };
    const bent = setaDupla(allapot, model, room, { x: 2000, y: 1500 }, padlo);

    expect(bent.seta).not.toBeNull();
    expect(bent.tool).toBe("kijeloles");
    expect(bent.seta?.roomId).toBe(room.id);
    expect(bent.seta?.padloMm).toBe(0);
    expect(bent.seta?.szemMm).toBe(SZEM_MAGASSAG_MM);
    expect((bent.seta?.szemMm ?? 0) - (bent.seta?.padloMm ?? 0)).toBe(1600);
    expect(setaBelepes("kijeloles", model, room, { x: 2000, y: 1500 }, 3200)?.szemMm).toBe(4800);

    const kontur = belsoKontur(model, room);
    const megallt = setaAllj(kontur, bent.seta!, { x: 20000, y: bent.seta!.y });
    expect(megallt.x).toBeLessThanOrEqual(3850);
    expect(megallt.x).toBeGreaterThan(3840);
    expect(megallt.y).toBeCloseTo(1500, 0);
    expect(pointInPolygon(megallt.x, megallt.y, kontur)).toBe(true);

    const gumi = { ...bent, gumi: true };
    const vissza = setaVissza(gumi);
    expect(vissza.seta).toBeNull();
    expect(vissza.tool).toBe("kijeloles");
    expect(vissza.gumi).toBe(true);
    expect(setaNemLepes(tortenet)).toBe(tortenet);
    expect(lepesSzam(tortenet)).toBe(szam);
    expect(quantities(model)).toEqual(sorok);
    expect(falM2(model)).toBeCloseTo(35.91, 2);
    expect(model.openings).toEqual([expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 })]);
    expect(JSON.stringify(model)).toBe(elotte);
  });

  it("fal eszközben a dupla kattintás nem indít sétát, és séta nélkül az Escape a gumivonalat nem dobja el", () => {
    const model = sampleModel();
    const room = detectRooms(model)[0];
    const fal: SetaAllapot & { gumi: boolean } = { seta: null, tool: "fal", gumi: true };
    expect(setaDupla(fal, model, room, { x: 2000, y: 1500 }, 0)).toBe(fal);
    expect(setaBelepes("fal", model, room, { x: 2000, y: 1500 }, 0)).toBeNull();
    expect(setaBelepes("meret", model, room, { x: 2000, y: 1500 }, 0)).toBeNull();
    expect(setaVissza(fal)).toBe(fal);
    expect(fal.gumi).toBe(true);
    expect(escapeCel(true, true)).toBe("seta");
    expect(escapeCel(false, true)).toBe("gumi");
    expect(escapeCel(false, false)).toBe("tovabb");
  });

  it("a nézet a helyiség belseje, a lámpa rúd és fej, a kötés csak villamos rétegen, glTF nincs", () => {
    const room = detectRooms(sampleModel())[0];
    const model: BuildingModel = {
      ...sampleModel(),
      butorok: [{
        id: "b1",
        kind: "AGY",
        eszkozId: null,
        x: 2000,
        y: 1500,
        widthMm: 2000,
        depthMm: 1600,
        heightMm: 450,
        rotationDeg: 0,
      }, {
        id: "kint",
        kind: "SZEK",
        eszkozId: null,
        x: -4000,
        y: -4000,
        widthMm: 450,
        depthMm: 450,
        heightMm: 900,
        rotationDeg: 0,
      }],
      electrical: [
        ...sampleModel().electrical,
        { id: "sw", roomId: room.id, eszkozId: null, kind: "KAPCSZO", x: 100, y: 1500, wallId: "w4" },
        { id: "lp", roomId: room.id, eszkozId: null, kind: "LAMPA", x: 2000, y: 1500, ceiling: true },
      ],
      kotesek: [{ id: "k1", kapcsoloId: "sw", lampaId: "lp" }],
      surfaces: sampleModel().surfaces.map((surface) => (
        surface.kind === "FAL" ? { ...surface, eszkozId: 9 } : surface
      )),
      fodemRetegek: [{
        roomId: room.id,
        retegek: [
          { id: "aljzat", eszkozId: 3, nev: "Aljzat", thicknessMm: 60, szerep: "teherhordo" },
          { id: "lap", eszkozId: 4, nev: "Lap", thicknessMm: 8, szerep: "burkolat" },
        ],
      }],
    };
    const nelkul = setaLathato(model, room, false);
    const villamossal = setaLathato(model, room, true);
    expect(nelkul.gltf).toBe(false);
    expect(nelkul.kotesIds).toEqual([]);
    expect(villamossal.kotesIds).toEqual(["k1"]);
    expect(villamossal.lampaIds).toContain("lp");
    expect(villamossal.butorIds).toEqual(["b1"]);
    expect(villamossal.openingIds).toEqual(["o1"]);
    expect(villamossal.wallIds).toEqual(room.wallIds);

    const group = setaCsoport(model, room, true, [{ id: 9, rajzszine: 0x336699 }]);
    const lista = nevek(group);
    expect(lista.join(" ")).not.toMatch(/gltf/i);
    expect(lista.some((nev) => nev.startsWith("seta-fal-"))).toBe(true);
    expect(lista).toContain("seta-padlo");
    expect(lista).toContain("seta-mennyezet");
    expect(lista).toContain("seta-nyilas-o1");
    expect(lista).toContain("seta-butor-b1");
    expect(lista).not.toContain("seta-butor-kint");
    expect(lista).toContain("seta-kotes-k1");
    expect(lista.some((nev) => nev.startsWith("nyomvonal"))).toBe(false);

    const lampa = group.getObjectByName("seta-szerelveny-lp") as THREE.Mesh;
    expect(lampa).toBeTruthy();
    expect(lampa.userData.alak).toBe("rud-fej");
    expect(lampa.geometry).toBeInstanceOf(THREE.BufferGeometry);
    expect(lampa.geometry).not.toBeInstanceOf(THREE.BoxGeometry);
    expect(lampa.geometry.attributes.position.count).toBe(16);
    expect(group.getObjectByName("seta-feny-lp")).toBeInstanceOf(THREE.PointLight);

    const festett = lista
      .map((nev) => group.getObjectByName(nev))
      .find((node) => node?.name.startsWith("seta-fal-w1-")) as THREE.Mesh | undefined;
    expect(festett).toBeTruthy();
    expect((festett!.material as THREE.MeshStandardMaterial).color.getHex()).toBe(0x336699);
    const padlo = group.getObjectByName("seta-padlo") as THREE.Mesh;
    padlo.geometry.computeBoundingBox();
    const magassag = (padlo.geometry.boundingBox?.max.y ?? 0) - (padlo.geometry.boundingBox?.min.y ?? 0);
    expect(magassag).toBeCloseTo(8, 3);

    const csendes = setaCsoport(model, room, false, []);
    expect(nevek(csendes)).not.toContain("seta-kotes-k1");
    expect(feluletSzin(null, "FESTES", [])).toBe(NYUGODT_ALAP.FESTES);
    expect(feluletSzin(9, "BURKOLAS", [])).toBe(NYUGODT_ALAP.BURKOLAS);
    expect(falM2(sampleModel())).toBeCloseTo(35.91, 2);

    disposeObject(group);
    disposeObject(csendes);
  });
});
