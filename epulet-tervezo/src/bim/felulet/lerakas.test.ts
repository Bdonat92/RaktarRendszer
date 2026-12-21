import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { irHelyisegMezo } from "./felulet";
import {
  irPadloLerakas,
  lerakasKisOldalTengely,
  lerakasMeret,
  lerakasMintaUv,
  lerakasSorEltolas,
  padloLerakas,
} from "./lerakas";
import { setaCsoport } from "../seta/jelenet";
import { anyagKepBeallit, anyagKepTorol } from "../textura/anyagKep";
import { addNode, addOpening, addWall, emptyModel } from "../../model/mutate";
import { parseBuildingModel } from "../../model/io";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, Room, WallDraft } from "../../model/types";
import { disposeObject, shellGroup } from "../../ui/buildingScene";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

function rectangle(): BuildingModel {
  let model = emptyModel("téglalap");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
  const placed = addOpening(model, {
    id: "o1",
    wallId: "w1",
    eszkozId: null,
    kind: "AJTO",
    offsetMm: 500,
    widthMm: 900,
    heightMm: 2100,
    sillMm: 0,
  });
  if (!placed.ok) throw new Error(placed.error);
  return placed.model;
}

function onlyRoom(model: BuildingModel): Room {
  const rooms = detectRooms(model);
  expect(rooms).toHaveLength(1);
  return rooms[0];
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

function csempesPadlo(model: BuildingModel): BuildingModel {
  const room = onlyRoom(model);
  return {
    ...irHelyisegMezo(model, room, "PADLOBURKOLAT", 8),
    eszkozTexturak: [{ eszkozId: 8, textura: "csempe" }],
  };
}

describe("padló lerakása", () => {
  it("a kötés fél lappal tolja a sort, a mennyiség marad", () => {
    expect(lerakasSorEltolas("KOTES", 0)).toBe(0);
    expect(lerakasSorEltolas("KOTES", 1)).toBe(0.5);
    expect(lerakasSorEltolas("KOTES", 2)).toBe(0);
    expect(lerakasMintaUv(1.2, 1.4, "KOTES")).toEqual({ u: 1.2, v: 1.9 });

    const alap = rectangle();
    const room = onlyRoom(alap);
    const burkolt = csempesPadlo(alap);
    const elotte = quantities(burkolt);
    const kotott = irPadloLerakas(burkolt, room.id, { minta: "KOTES" });
    expect(quantities(kotott)).toEqual(elotte);
    expect(kotott.schemaVersion).toBe(1);
    expect(kotott.helyisegKiosztas).toEqual([
      { roomId: room.id, padloBurkolatId: 8, padloLerakas: "KOTES" },
    ]);

    const seta = setaCsoport(kotott, room, false, []);
    const padlo = seta.getObjectByName("seta-padlo") as THREE.Mesh;
    const anyag = padlo.material as THREE.MeshStandardMaterial;
    expect(anyag.userData.lerakas).toBe("KOTES");
    expect(typeof anyag.onBeforeCompile).toBe("function");
    const shader = {
      uniforms: {},
      vertexShader: "",
      fragmentShader: "#include <map_fragment>\n#include <normal_fragment_maps>",
    };
    anyag.onBeforeCompile(shader as never, null as never);
    expect(shader.fragmentShader).toContain("lerakasUv.y += mod(floor(lerakasUv.x), 2.0) * 0.5");
    expect(shader.fragmentShader).toContain("texture2D( map, lerakasUv )");

    const haz = shellGroup(kotott);
    const lap = haz.getObjectByName(`padlo-${room.id}`) as THREE.Mesh;
    expect((lap.material as THREE.MeshStandardMaterial).userData.lerakas).toBe("KOTES");

    disposeObject(seta);
    disposeObject(haz);
  });

  it("az 1/3 eltolás harmadonként lép, a régi terv hálóval tölt", () => {
    expect(lerakasSorEltolas("HARMAD", 0)).toBe(0);
    expect(lerakasSorEltolas("HARMAD", 1)).toBeCloseTo(1 / 3, 10);
    expect(lerakasSorEltolas("HARMAD", 2)).toBeCloseTo(2 / 3, 10);
    expect(lerakasSorEltolas("HARMAD", 3)).toBe(0);
    expect(lerakasMintaUv(1, 2.1, "HARMAD").v).toBeCloseTo(2.1 + 1 / 3, 10);
    expect(lerakasMintaUv(1, 2.1, "HARMAD").u).toBe(1);

    const alap = rectangle();
    const room = onlyRoom(alap);
    const harmad = irPadloLerakas(csempesPadlo(alap), room.id, { minta: "HARMAD" });
    const seta = setaCsoport(harmad, room, false, []);
    const padlo = seta.getObjectByName("seta-padlo") as THREE.Mesh;
    const anyag = padlo.material as THREE.MeshStandardMaterial;
    expect(anyag.userData.lerakas).toBe("HARMAD");
    const shader = {
      uniforms: {},
      vertexShader: "",
      fragmentShader: "#include <map_fragment>\n#include <normal_fragment_maps>",
    };
    anyag.onBeforeCompile(shader as never, null as never);
    expect(shader.fragmentShader).toContain("lerakasUv.y += mod(floor(lerakasUv.x), 3.0)");
    disposeObject(seta);

    const regi = parseBuildingModel({
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: alap.nodes,
      walls: alap.walls,
      openings: alap.openings,
      surfaces: [],
      electrical: [],
      routes: [],
      helyisegKiosztas: [{ roomId: room.id, padloBurkolatId: 8 }],
    });
    expect(regi.ok).toBe(true);
    if (!regi.ok) return;
    expect(regi.model.schemaVersion).toBe(1);
    expect(padloLerakas(regi.model, room.id)).toEqual({ minta: "HALO", irany: null });
    expect(regi.model.helyisegKiosztas?.[0].padloLerakas).toBeUndefined();

    const rossz = parseBuildingModel({
      ...JSON.parse(JSON.stringify(alap)),
      helyisegKiosztas: [{ roomId: room.id, padloBurkolatId: 8, padloLerakas: "ATLOS", padloLapIrany: "Z" }],
    });
    expect(rossz.ok).toBe(true);
    if (!rossz.ok) return;
    expect(rossz.model.schemaVersion).toBe(1);
    expect(padloLerakas(rossz.model, room.id)).toEqual({ minta: "HALO", irany: null });
  });

  it("a lap iránya a 900 mm-es oldalt az X vagy az Y tengelyre fordítja", () => {
    const adat = new Uint8Array([180, 140, 90, 255]);
    const kep = new THREE.DataTexture(adat, 1, 1);
    kep.needsUpdate = true;
    anyagKepBeallit(8, kep, { szelessegMm: 150, magassagMm: 900 });
    try {
      const alap = sampleModel();
      const room = detectRooms(alap)[0];
      const burkolt: BuildingModel = {
        ...alap,
        surfaces: alap.surfaces.map((surface) => (
          surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
        )),
      };
      const xIrany = irPadloLerakas(burkolt, room.id, { irany: "X" });
      expect(xIrany.surfaces.find((surface) => surface.kind === "PADLO")?.eszkozId).toBe(8);
      const yIrany = irPadloLerakas(burkolt, room.id, { irany: "Y" });
      expect(quantities(xIrany)).toEqual(quantities(burkolt));
      expect(xIrany.helyisegKiosztas).toEqual([{ roomId: room.id, padloLapIrany: "X" }]);

      const setaX = setaCsoport(xIrany, room, false, []);
      const padloX = setaX.getObjectByName("seta-padlo") as THREE.Mesh;
      const anyagX = padloX.material as THREE.MeshStandardMaterial;
      expect(anyagX.userData.lapIrany).toBe("X");
      expect(anyagX.userData.ismetlesMm).toEqual({ szelesseg: 900, magassag: 150 });
      const uvX = felsoCsucsok(padloX);
      expect(uvX.length).toBeGreaterThan(2);
      for (const pont of uvX) {
        expect(pont.u).toBeCloseTo(pont.x / 900, 3);
        expect(pont.v).toBeCloseTo(pont.z / 150, 3);
      }

      const hazX = shellGroup(xIrany);
      const lapX = hazX.getObjectByName(`padlo-${room.id}`) as THREE.Mesh;
      expect((lapX.material as THREE.MeshStandardMaterial).userData.ismetlesMm).toEqual({
        szelesseg: 900,
        magassag: 150,
      });
      for (const pont of felsoCsucsok(lapX)) {
        expect(pont.u).toBeCloseTo(pont.x / 900, 3);
        expect(pont.v).toBeCloseTo(pont.z / 150, 3);
      }

      const setaY = setaCsoport(yIrany, room, false, []);
      const padloY = setaY.getObjectByName("seta-padlo") as THREE.Mesh;
      expect((padloY.material as THREE.MeshStandardMaterial).userData.ismetlesMm).toEqual({
        szelesseg: 150,
        magassag: 900,
      });
      for (const pont of felsoCsucsok(padloY)) {
        expect(pont.u).toBeCloseTo(pont.x / 150, 3);
        expect(pont.v).toBeCloseTo(pont.z / 900, 3);
      }

      const vissza = parseBuildingModel(JSON.parse(JSON.stringify(xIrany)));
      expect(vissza.ok).toBe(true);
      if (!vissza.ok) return;
      expect(vissza.model.schemaVersion).toBe(1);
      expect(padloLerakas(vissza.model, room.id).irany).toBe("X");

      disposeObject(setaX);
      disposeObject(hazX);
      disposeObject(setaY);
    } finally {
      anyagKepTorol(8);
    }
  });

  it("a kötés és az 1/3 a kis oldalon lépő sort tolja, mindkét lapiránynál", () => {
    const xMeret = lerakasMeret(150, 900, "X");
    const yMeret = lerakasMeret(150, 900, "Y");
    expect(xMeret).toEqual({ szelessegMm: 900, magassagMm: 150 });
    expect(yMeret).toEqual({ szelessegMm: 150, magassagMm: 900 });
    expect(lerakasKisOldalTengely(xMeret.szelessegMm, xMeret.magassagMm)).toBe("V");
    expect(lerakasKisOldalTengely(yMeret.szelessegMm, yMeret.magassagMm)).toBe("U");

    expect(lerakasMintaUv(1.4, 1.2, "KOTES", xMeret)).toEqual({ u: 1.9, v: 1.2 });
    expect(lerakasMintaUv(1.2, 1.4, "KOTES", yMeret)).toEqual({ u: 1.2, v: 1.9 });
    expect(lerakasMintaUv(2.1, 1, "HARMAD", xMeret).u).toBeCloseTo(2.1 + 1 / 3, 10);
    expect(lerakasMintaUv(2.1, 1, "HARMAD", xMeret).v).toBe(1);
    expect(lerakasMintaUv(1, 2.1, "HARMAD", yMeret).v).toBeCloseTo(2.1 + 1 / 3, 10);
    expect(lerakasMintaUv(1, 2.1, "HARMAD", yMeret).u).toBe(1);
    expect(lerakasMintaUv(0.3, 0.4, "HALO", xMeret)).toEqual({ u: 0.3, v: 0.4 });
    expect(lerakasMintaUv(0.3, 0.4, "HALO", yMeret)).toEqual({ u: 0.3, v: 0.4 });
    expect(lerakasMintaUv(1.5, 0.2, "HARMAD", yMeret).v - lerakasMintaUv(0.5, 0.2, "HARMAD", yMeret).v).toBeCloseTo(1 / 3, 10);
    expect(lerakasMintaUv(0.2, 1.5, "HARMAD", xMeret).u - lerakasMintaUv(0.2, 0.5, "HARMAD", xMeret).u).toBeCloseTo(1 / 3, 10);

    const adat = new Uint8Array([180, 140, 90, 255]);
    const kep = new THREE.DataTexture(adat, 1, 1);
    kep.needsUpdate = true;
    anyagKepBeallit(8, kep, { szelessegMm: 150, magassagMm: 900 });
    try {
      const alap = rectangle();
      const room = onlyRoom(alap);
      const burkolt = csempesPadlo(alap);
      const elotte = quantities(burkolt);

      const esetek: { minta: "KOTES" | "HARMAD"; irany: "X" | "Y"; kis: "x" | "y"; hosszu: "x" | "y"; period: string; lepes: string }[] = [
        { minta: "KOTES", irany: "X", kis: "y", hosszu: "x", period: "2.0", lepes: "0.5" },
        { minta: "KOTES", irany: "Y", kis: "x", hosszu: "y", period: "2.0", lepes: "0.5" },
        { minta: "HARMAD", irany: "X", kis: "y", hosszu: "x", period: "3.0", lepes: `${1 / 3}` },
        { minta: "HARMAD", irany: "Y", kis: "x", hosszu: "y", period: "3.0", lepes: `${1 / 3}` },
      ];

      for (const eset of esetek) {
        const modell = irPadloLerakas(burkolt, room.id, { minta: eset.minta, irany: eset.irany });
        expect(quantities(modell)).toEqual(elotte);
        expect(modell.schemaVersion).toBe(1);

        const seta = setaCsoport(modell, room, false, []);
        const padlo = seta.getObjectByName("seta-padlo") as THREE.Mesh;
        const anyag = padlo.material as THREE.MeshStandardMaterial;
        expect(anyag.userData.lerakas).toBe(eset.minta);
        expect(anyag.userData.lerakasTengely).toBe(eset.kis === "y" ? "V" : "U");
        const shader = {
          uniforms: {},
          vertexShader: "",
          fragmentShader: "#include <map_fragment>\n#include <normal_fragment_maps>",
        };
        anyag.onBeforeCompile(shader as never, null as never);
        expect(shader.fragmentShader).toContain(
          `lerakasUv.${eset.hosszu} += mod(floor(lerakasUv.${eset.kis}), ${eset.period}) * ${eset.lepes}`,
        );
        expect(shader.fragmentShader).not.toContain(
          `lerakasUv.${eset.kis} += mod(floor(lerakasUv.${eset.hosszu})`,
        );

        const haz = shellGroup(modell);
        const lap = haz.getObjectByName(`padlo-${room.id}`) as THREE.Mesh;
        const hazAnyag = lap.material as THREE.MeshStandardMaterial;
        expect(hazAnyag.userData.lerakas).toBe(eset.minta);
        expect(hazAnyag.userData.lerakasTengely).toBe(anyag.userData.lerakasTengely);
        const hazShader = {
          uniforms: {},
          vertexShader: "",
          fragmentShader: "#include <map_fragment>\n#include <normal_fragment_maps>",
        };
        hazAnyag.onBeforeCompile(hazShader as never, null as never);
        expect(hazShader.fragmentShader).toContain(
          `lerakasUv.${eset.hosszu} += mod(floor(lerakasUv.${eset.kis}), ${eset.period}) * ${eset.lepes}`,
        );

        disposeObject(seta);
        disposeObject(haz);
      }

      const halo = irPadloLerakas(burkolt, room.id, { minta: "HALO", irany: "X" });
      const setaHalo = setaCsoport(halo, room, false, []);
      const padloHalo = setaHalo.getObjectByName("seta-padlo") as THREE.Mesh;
      const haloAnyag = padloHalo.material as THREE.MeshStandardMaterial;
      expect(haloAnyag.userData.lerakas).toBe("HALO");
      expect(haloAnyag.userData.lerakasTengely).toBeNull();
      expect(haloAnyag.onBeforeCompile.length).toBe(0);
      const hazHalo = shellGroup(halo);
      const lapHalo = hazHalo.getObjectByName(`padlo-${room.id}`) as THREE.Mesh;
      expect((lapHalo.material as THREE.MeshStandardMaterial).userData.lerakas).toBe("HALO");
      expect((lapHalo.material as THREE.MeshStandardMaterial).onBeforeCompile.length).toBe(0);
      disposeObject(setaHalo);
      disposeObject(hazHalo);
    } finally {
      anyagKepTorol(8);
    }
  });
});
