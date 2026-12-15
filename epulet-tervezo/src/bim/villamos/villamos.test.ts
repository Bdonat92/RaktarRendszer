import { describe, expect, it } from "vitest";
import { addNode, addOpening, addRoute, addWall, emptyModel, moveWalls, translateSelection } from "../../model/mutate";
import { detectRooms } from "../../model/rooms";
import { quantities } from "../../model/quantities";
import { parseApiDocument } from "../../model/io";
import type { BuildingModel, WallDraft } from "../../model/types";
import { addLevel } from "../szint";
import { moveWall } from "../mozgatas";
import { DEFAULT_VIEW3D_VISIBILITY, drawnView3d } from "../nezet3d";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "../../ui/tortenet";
import { addBuildingServices } from "../../ui/buildingScene";
import { masolKijeloles } from "../../model/masolas";
import * as THREE from "three";
import {
  ELECTRICAL_KINDS,
  NINCS_VILLAMOS_JEL,
  WALL_FACE_SNAP_MM,
  addVillamosRoute,
  allitSzereles,
  kotKapcsoloLampa,
  lerakSzerelveny,
  moveDevice,
  placeDevice,
  snapToWallFace,
  villamosAtvetel,
} from "./villamos";

function box(thicknessMm = 200): BuildingModel {
  let model = emptyModel("szoba");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  const draft: WallDraft = {
    eszkozId: null,
    discipline: "FALAZAT",
    thicknessMm,
    heightMm: 2700,
  };
  model = addWall(model, ["n1", "n2"], { ...draft, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...draft, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...draft, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...draft, id: "w4" });
  return model;
}

describe("wall face snap", () => {
  it("snaps to the inner face within 200 mm and keeps the point off the centreline", () => {
    const model = box(200);
    const hit = snapToWallFace(model, 2000, 0);
    expect(WALL_FACE_SNAP_MM).toBe(200);
    expect(hit).toEqual({ x: 2000, y: 100, wallId: "w1", distanceMm: 100 });
  });

  it("snaps at exactly 200 mm and leaves a farther point where it was", () => {
    const model = box(200);
    expect(snapToWallFace(model, 2000, 300)).toMatchObject({ x: 2000, y: 100, wallId: "w1", distanceMm: 200 });
    expect(snapToWallFace(model, 2000, 301)).toBeNull();
  });

  it("uses the second segment of a polyline wall, not the centreline", () => {
    let model = emptyModel("törött fal");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 3000, 0, "n2");
    model = addNode(model, 3000, 2000, "n3");
    model = addWall(model, ["n1", "n2", "n3"], {
      id: "w1",
      eszkozId: null,
      discipline: "FALAZAT",
      thicknessMm: 80,
      heightMm: 2700,
    });
    const hit = snapToWallFace(model, 3100, 1000);
    expect(hit).toEqual({ x: 3040, y: 1000, wallId: "w1", distanceMm: 60 });
  });

  it("projects a diagonal wall onto the face 100 mm off the centreline", () => {
    let model = emptyModel("ferde");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 3000, 4000, "n2");
    model = addWall(model, ["n1", "n2"], {
      id: "w1",
      eszkozId: null,
      discipline: "FALAZAT",
      thicknessMm: 200,
      heightMm: 2700,
    });
    const hit = snapToWallFace(model, 1300, 2150);
    expect(hit).not.toBeNull();
    expect(hit!.wallId).toBe("w1");
    expect(hit!.distanceMm).toBeCloseTo(150, 5);
    expect(Math.hypot(hit!.x - 1500, hit!.y - 2000)).toBeCloseTo(100, 5);
    expect(hit!.x).toBeCloseTo(1420, 4);
    expect(hit!.y).toBeCloseTo(2060, 4);
  });
});

describe("place and move electrical devices", () => {
  it.each(ELECTRICAL_KINDS)("places %s with eszkozId on the wall face", (kind) => {
    const source = box();
    const placed = placeDevice(source, { kind, x: 2000, y: 250, eszkozId: 21, id: "e1" });
    const roomId = detectRooms(source)[0].id;
    expect(source.electrical).toHaveLength(0);
    expect(placed.electrical).toEqual([
      { id: "e1", roomId, eszkozId: 21, kind, x: 2000, y: 100 },
    ]);
  });

  it("stores a free plan point when no face is within 200 mm", () => {
    const source = box();
    const placed = placeDevice(source, { kind: "LAMPA", x: 2000, y: 1500, eszkozId: null });
    expect(placed.electrical[0]).toMatchObject({
      kind: "LAMPA",
      eszkozId: null,
      x: 2000,
      y: 1500,
      roomId: detectRooms(source)[0].id,
    });
  });

  it("does not snap a centreline click when the face is farther than 200 mm", () => {
    const placed = placeDevice(box(500), {
      kind: "SZEKRENY",
      x: 2000,
      y: 0,
      eszkozId: 4,
      id: "e1",
    });
    expect(placed.electrical[0]).toMatchObject({ kind: "SZEKRENY", eszkozId: 4, x: 2000, y: 0 });
  });

  it("keeps an explicit room id", () => {
    const placed = placeDevice(emptyModel(), {
      kind: "DUGALJ",
      x: 10,
      y: 20,
      eszkozId: 5,
      roomId: "r-sajat",
    });
    expect(placed.electrical[0]).toMatchObject({ roomId: "r-sajat", x: 10, y: 20, eszkozId: 5 });
  });

  it("rejects a non-finite point without changing the model", () => {
    const source = emptyModel();
    expect(placeDevice(source, { kind: "DUGALJ", x: Number.NaN, y: 0, eszkozId: 1 })).toBe(source);
  });

  it("updates only x and y when a device moves, including a snap", () => {
    const placed = placeDevice(box(), {
      kind: "KAPCSZO",
      x: 2000,
      y: 1500,
      eszkozId: 8,
      id: "e1",
    });
    const roomId = placed.electrical[0].roomId;
    const moved = moveDevice(placed, "e1", 2000, -40);
    expect(moved.electrical).toHaveLength(1);
    expect(moved.electrical[0]).toEqual({
      id: "e1",
      kind: "KAPCSZO",
      eszkozId: 8,
      roomId,
      x: 2000,
      y: -100,
    });
    expect(placed.electrical[0]).toMatchObject({ x: 2000, y: 1500, eszkozId: 8, roomId });
    expect(moved.walls).toHaveLength(placed.walls.length);
    expect(moved.routes).toEqual(placed.routes);
  });

  it("stores the given coordinates when the move is far from every face", () => {
    const placed = placeDevice(box(), { kind: "LAMPA", x: 2000, y: 1500, eszkozId: 2, id: "e1" });
    const withSecond = placeDevice(placed, { kind: "DUGALJ", x: 2500, y: 1500, eszkozId: 3, id: "e2" });
    const moved = moveDevice(withSecond, "e2", 1800, 1600);
    expect(moved.electrical.map((device) => device.id)).toEqual(["e1", "e2"]);
    expect(moved.electrical[0]).toEqual(withSecond.electrical[0]);
    expect(moved.electrical[1]).toMatchObject({
      id: "e2",
      kind: "DUGALJ",
      eszkozId: 3,
      x: 1800,
      y: 1600,
      roomId: withSecond.electrical[1].roomId,
    });
  });

  it("leaves the model untouched when the device is missing or the point is not finite", () => {
    const placed = placeDevice(emptyModel(), { kind: "DUGALJ", x: 1, y: 2, eszkozId: 1, id: "e1" });
    expect(moveDevice(placed, "nincs", 5, 5)).toBe(placed);
    expect(moveDevice(placed, "e1", Number.NaN, 5)).toBe(placed);
    expect(moveDevice(placed, "e1", 1, 2)).toBe(placed);
  });
});

describe("villamos polyline", () => {
  it("stores a VILLAMOS polyline with eszkozId and leaves other routes", () => {
    let model = box();
    model = addRoute(model, {
      id: "p1",
      eszkozId: null,
      system: "VIZ",
      points: [
        { x: 0, y: 0 },
        { x: 10, y: 0 },
      ],
    });
    const points = [
      { x: 100, y: 200 },
      { x: 1100, y: 200 },
      { x: 1100, y: 700 },
    ];
    const next = addVillamosRoute(model, points, 9);
    points[0].x = 999;
    expect(model.routes).toHaveLength(1);
    expect(next.routes).toHaveLength(2);
    expect(next.routes[0].system).toBe("VIZ");
    expect(next.routes[1]).toEqual({
      id: "p2",
      eszkozId: 9,
      system: "VILLAMOS",
      points: [
        { x: 100, y: 200 },
        { x: 1100, y: 200 },
        { x: 1100, y: 700 },
      ],
    });
  });

  it("does not add a route from fewer than two finite points", () => {
    const model = emptyModel();
    expect(addVillamosRoute(model, [{ x: 1, y: 1 }], 1)).toBe(model);
    expect(addVillamosRoute(model, [{ x: Number.NaN, y: 0 }, { x: 1, y: 1 }], 1)).toBe(model);
  });
});

const HUZAS = { wallIds: [] as string[], openingIds: [] as string[], routeIds: [] as string[] };

describe("wall fixture", () => {
  it("puts a socket on the inner face at 300 mm with the catalog device", () => {
    const next = lerakSzerelveny(box(), {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Moduláris dugalj",
      belmagassagMm: 2700,
    });
    const device = next.electrical[0];
    expect(device).toMatchObject({
      kind: "DUGALJ",
      eszkozId: 21,
      wallId: "w1",
      x: 2000,
      y: 100,
      mountMm: 300,
      faceSide: 1,
    });
    const sor = quantities(next, undefined, { 21: "Moduláris dugalj" })
      .filter((line) => line.discipline === "VILLAMOS" && line.unit === "db");
    expect(sor).toEqual([
      expect.objectContaining({
        label: "Moduláris dugalj",
        quantity: 1,
        eszkozId: 21,
        unit: "db",
      }),
    ]);
  });

  it("stops a drag at the wall end and keeps the fixture on the face", () => {
    const placed = lerakSzerelveny(box(), {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
    });
    const id = placed.electrical[0].id;
    const dragged = translateSelection(placed, { ...HUZAS, electricalIds: [id] }, 5000, 800);
    expect(dragged.electrical[0].x).toBeCloseTo(3960, 3);
    expect(dragged.electrical[0].y).toBeCloseTo(100, 3);
    expect(dragged.electrical[0].wallId).toBe("w1");
    const sideways = translateSelection(placed, { ...HUZAS, electricalIds: [id] }, 0, 500);
    expect(sideways.electrical[0]).toMatchObject({ x: 2000, y: 100 });
  });

  it("stops before a door and before another fixture, and does not land inside the opening", () => {
    const opened = addOpening(box(), {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 500,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(opened.ok).toBe(true);
    if (!opened.ok) return;
    const inDoor = lerakSzerelveny(opened.model, {
      kind: "DUGALJ",
      x: 800,
      y: 50,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
    });
    expect(inDoor.electrical[0].x).toBeCloseTo(460, 0);
    const placed = lerakSzerelveny(opened.model, {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
      id: "e-fal",
    });
    const towardDoor = translateSelection(placed, { ...HUZAS, electricalIds: ["e-fal"] }, -2000, 0);
    expect(towardDoor.electrical[0].x).toBeCloseTo(1440, 0);
    const pair = lerakSzerelveny(placed, {
      kind: "DUGALJ",
      x: 2500,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
      id: "e-masik",
    });
    const towardOther = translateSelection(pair, { ...HUZAS, electricalIds: ["e-fal"] }, 2000, 0);
    const first = towardOther.electrical.find((device) => device.id === "e-fal");
    expect(first?.x).toBeCloseTo(2420, 0);
    expect(towardOther.electrical.find((device) => device.id === "e-masik")?.x).toBeCloseTo(2500, 3);
  });

  it("uses 1100 for a switch, 2000 for a wall lamp, and the clear height for a ceiling lamp", () => {
    const model = box();
    const kapcsolo = lerakSzerelveny(model, {
      kind: "KAPCSZO",
      x: 2000,
      y: 80,
      eszkozId: 22,
      name: "Kapcsoló",
      belmagassagMm: 2700,
    });
    expect(kapcsolo.electrical[0].mountMm).toBe(1100);
    expect(kapcsolo.electrical[0].wallId).toBe("w1");
    const lampa = lerakSzerelveny(model, {
      kind: "LAMPA",
      x: 2000,
      y: 80,
      eszkozId: 23,
      name: "Fali lámpa",
      belmagassagMm: 2700,
    });
    expect(lampa.electrical[0]).toMatchObject({ wallId: "w1", mountMm: 2000 });
    expect(lampa.electrical[0].ceiling).toBeUndefined();
    const mennyezet = lerakSzerelveny(model, {
      kind: "LAMPA",
      x: 2000,
      y: 1500,
      eszkozId: 23,
      name: "Mennyezeti lámpa 450 mm",
      belmagassagMm: 2700,
    });
    expect(mennyezet.electrical[0]).toMatchObject({
      x: 2000,
      y: 1500,
      mountMm: 2700,
      ceiling: true,
    });
    expect(mennyezet.electrical[0].wallId).toBeUndefined();
    const neves = lerakSzerelveny(model, {
      kind: "DUGALJ",
      x: 1800,
      y: 80,
      eszkozId: 21,
      name: "Dugalj 450 mm",
      belmagassagMm: 2700,
    });
    expect(neves.electrical[0].mountMm).toBe(450);
  });

  it("sums two of the same device and hides an empty electrical list", () => {
    let model = box();
    model = lerakSzerelveny(model, {
      kind: "DUGALJ",
      x: 1200,
      y: 80,
      eszkozId: 21,
      name: "Moduláris dugalj",
      belmagassagMm: 2700,
    });
    model = lerakSzerelveny(model, {
      kind: "DUGALJ",
      x: 2200,
      y: 80,
      eszkozId: 21,
      name: "Moduláris dugalj",
      belmagassagMm: 2700,
    });
    const sorok = quantities(model, undefined, { 21: "Moduláris dugalj" })
      .filter((line) => line.discipline === "VILLAMOS");
    expect(sorok).toEqual([
      expect.objectContaining({ label: "Moduláris dugalj", quantity: 2, eszkozId: 21, unit: "db" }),
    ]);
    expect(quantities(box()).some((line) => line.discipline === "VILLAMOS")).toBe(false);
  });

  it("does not write without acceptance, converts accepted pixels to millimetres, and does not duplicate", () => {
    const model = box();
    const jelek = [{ id: "elem-9", kind: "DUGALJ" as const, x: 200, y: 8, name: "Dugalj", eszkozId: 21 }];
    const elutasitva = villamosAtvetel(model, jelek, 10, false, 2700);
    expect(elutasitva.irt).toBe(false);
    expect(elutasitva.model).toBe(model);
    expect(model.electrical).toEqual([]);
    const ures = villamosAtvetel(model, [], 10, true, 2700);
    expect(ures.model).toBe(model);
    expect(ures.uzenet).toBe(NINCS_VILLAMOS_JEL);
    const atvett = villamosAtvetel(model, jelek, 10, true, 2700);
    expect(atvett.irt).toBe(true);
    expect(atvett.model.electrical).toHaveLength(1);
    expect(atvett.model.electrical[0]).toMatchObject({
      x: 2000,
      y: 100,
      mountMm: 300,
      eszkozId: 21,
      forrasId: "elem-9",
      kind: "DUGALJ",
    });
    const masodik = villamosAtvetel(atvett.model, jelek, 10, true, 2700);
    expect(masodik.irt).toBe(false);
    expect(masodik.model.electrical).toHaveLength(1);
    const kozel = villamosAtvetel(atvett.model, [{ ...jelek[0], id: "elem-10" }], 10, true, 2700);
    expect(kozel.irt).toBe(false);
    expect(kozel.model).toBe(atvett.model);
  });

  it("loads an old plan without the new fields at schemaVersion 1", () => {
    const parsed = parseApiDocument({
      schemaVersion: 1,
      unit: "mm",
      name: "régi",
      nodes: [],
      walls: [],
      openings: [],
      surfaces: [],
      electrical: [{ id: "e1", roomId: null, eszkozId: null, kind: "DUGALJ", x: 10, y: 20 }],
      routes: [],
    });
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.electrical[0]).toEqual({
      id: "e1",
      roomId: null,
      eszkozId: null,
      kind: "DUGALJ",
      x: 10,
      y: 20,
    });
    expect(parsed.model.electrical[0].wallId).toBeUndefined();
    expect(parsed.model.electrical[0].mountMm).toBeUndefined();
    expect(parsed.model.kotesek).toBeUndefined();
  });

  it("clamps the mounting height from the floor to the clear height", () => {
    const placed = lerakSzerelveny(box(), {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
    });
    const id = placed.electrical[0].id;
    expect(allitSzereles(placed, id, Number.NaN, 2700)).toBe(placed);
    expect(allitSzereles(placed, id, -20, 2700).electrical[0].mountMm).toBe(0);
    expect(allitSzereles(placed, id, 4000, 2700).electrical[0].mountMm).toBe(2700);
    expect(allitSzereles(placed, id, 900, 2700).electrical[0].mountMm).toBe(900);
  });

  it("records one undo step for a placement and one for a drag, with both storeys and the room name", () => {
    const elotte = box();
    const lerakott = lerakSzerelveny(elotte, {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
    });
    const id = lerakott.electrical[0].id;
    const huzott = translateSelection(lerakott, { ...HUZAS, electricalIds: [id] }, 400, 0);
    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, elotte), "Emelet", 3000);
    const lerakottEpulet = {
      szintek: alap.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: lerakott } : szint)),
    };
    const huzottEpulet = {
      szintek: lerakottEpulet.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: huzott } : szint)),
    };
    const nevek = { r1: "Nappali" };
    const tortenet = lepes(
      lepes(
        lepes(uresTortenet<ReturnType<typeof kozosPillanat<typeof alap>>>(), kozosPillanat(alap, nevek)),
        kozosPillanat(lerakottEpulet, nevek),
      ),
      kozosPillanat(huzottEpulet, nevek),
    );
    expect(tortenet.mult).toHaveLength(2);
    const huzasElott = visszavon(tortenet);
    expect(huzasElott.jelen?.roomNames).toEqual(nevek);
    expect(huzasElott.jelen?.epulet.szintek).toHaveLength(2);
    expect(huzasElott.jelen?.epulet.szintek.map((szint) => szint.name)).toEqual(["Földszint", "Emelet"]);
    expect(huzasElott.jelen?.epulet.szintek[0].model.electrical).toHaveLength(1);
    expect(huzasElott.jelen?.epulet.szintek[0].model.electrical[0].x).toBeCloseTo(2000, 3);
    const lerakasElott = visszavon(huzasElott);
    expect(lerakasElott.jelen?.epulet.szintek[0].model.electrical).toEqual([]);
    expect(lerakasElott.jelen?.roomNames).toEqual(nevek);
    expect(lerakasElott.jelen?.epulet.szintek[1].model.walls).toEqual([]);
  });

  it("draws the lamp as a rod and a head, and the socket as a thin plate", () => {
    const lampa = lerakSzerelveny(box(), {
      kind: "LAMPA",
      x: 2000,
      y: 1500,
      eszkozId: 23,
      name: "Mennyezeti lámpa",
      belmagassagMm: 2700,
      id: "l1",
    });
    const csoport = new THREE.Group();
    addBuildingServices(csoport, lampa);
    const lampMesh = csoport.getObjectByName("szerelveny-l1") as THREE.Mesh;
    expect(lampMesh).toBeTruthy();
    expect(lampMesh.geometry).toBeInstanceOf(THREE.BufferGeometry);
    expect(lampMesh.geometry).not.toBeInstanceOf(THREE.BoxGeometry);
    const dugalj = lerakSzerelveny(box(), {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
      id: "d1",
    });
    const masik = new THREE.Group();
    addBuildingServices(masik, dugalj);
    const plate = masik.getObjectByName("szerelveny-d1") as THREE.Mesh<THREE.BoxGeometry>;
    expect(plate.geometry).toBeInstanceOf(THREE.BoxGeometry);
    expect(plate.geometry.parameters.depth).toBe(14);
    expect(plate.geometry.parameters.width).toBe(80);
    csoport.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | undefined;
      material?.dispose();
    });
    masik.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | undefined;
      material?.dispose();
    });
  });
});

const URES_MASOLAS = {
  wallIds: [] as string[],
  openingIds: [] as string[],
  butorIds: [] as string[],
  lepcsoIds: [] as string[],
  pillerIds: [] as string[],
  meresIds: [] as string[],
  tengelyIds: [] as string[],
  metszetIds: [] as string[],
};

describe("kapcsoló kötése és kézi kábel", () => {
  function kapcsoloEsLampa() {
    let model = box();
    model = lerakSzerelveny(model, {
      kind: "KAPCSZO",
      x: 1200,
      y: 80,
      eszkozId: 22,
      name: "Kapcsoló",
      belmagassagMm: 2700,
      id: "sw",
    });
    model = lerakSzerelveny(model, {
      kind: "LAMPA",
      x: 2000,
      y: 1500,
      eszkozId: 23,
      name: "Mennyezeti lámpa",
      belmagassagMm: 2700,
      id: "lp",
    });
    return model;
  }

  it("a kapcsolóról a lámpára kattintás kötést ad, kábelméter és darabszám nélkül", () => {
    const model = kapcsoloEsLampa();
    const elotte = quantities(model).filter((line) => line.discipline === "VILLAMOS");
    const kotott = kotKapcsoloLampa(model, "sw", "lp", "kt1");
    expect(kotott.kotesek).toEqual([{ id: "kt1", kapcsoloId: "sw", lampaId: "lp" }]);
    expect(kotott.electrical).toBe(model.electrical);
    expect(kotott.routes).toBe(model.routes);
    const utana = quantities(kotott).filter((line) => line.discipline === "VILLAMOS");
    expect(utana).toEqual(elotte);
    expect(utana.some((line) => line.unit === "m")).toBe(false);
    expect(utana.filter((line) => line.unit === "db").map((line) => line.quantity)).toEqual([1, 1]);
    expect(kotKapcsoloLampa(kotott, "sw", "lp")).toBe(kotott);
    expect(kotKapcsoloLampa(model, "lp", "sw")).toBe(model);
    const csoport = new THREE.Group();
    addBuildingServices(csoport, kotott);
    expect(csoport.getObjectByName("kotes-kt1")).toBeTruthy();
    expect(drawnView3d(kotott).ids).toContain("kt1");
    expect(drawnView3d(kotott, { ...DEFAULT_VIEW3D_VISIBILITY, villamos: false }).ids).not.toContain("kt1");
    csoport.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | undefined;
      material?.dispose();
    });
  });

  it("két azonos kézi kábel egy méter sor, az eszköz nevével; javasolt nyomvonal nincs", () => {
    let model = box();
    model = addVillamosRoute(model, [{ x: 0, y: 0 }, { x: 2000, y: 0 }], 31, "c1");
    model = addVillamosRoute(model, [{ x: 0, y: 500 }, { x: 1500, y: 500 }], 31, "c2");
    const sorok = quantities(model, undefined, { 31: "NYM-J 3x1,5 kábel" })
      .filter((line) => line.discipline === "VILLAMOS" && line.unit === "m");
    expect(sorok).toEqual([
      expect.objectContaining({
        label: "NYM-J 3x1,5 kábel",
        quantity: 3.5,
        eszkozId: 31,
        unit: "m",
      }),
    ]);
    expect(model.routes.filter((route) => route.system === "VILLAMOS")).toHaveLength(2);
  });

  it("a fal mozgatása viszi a fali dugaljat, a mennyezeti lámpát nem", () => {
    let model = box();
    model = lerakSzerelveny(model, {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
      id: "d1",
    });
    model = lerakSzerelveny(model, {
      kind: "LAMPA",
      x: 2000,
      y: 1500,
      eszkozId: 23,
      name: "Mennyezeti lámpa",
      belmagassagMm: 2700,
      id: "lp",
    });
    const dugalj = model.electrical.find((device) => device.id === "d1");
    const lampa = model.electrical.find((device) => device.id === "lp");
    if (!dugalj || !lampa) throw new Error("jel");
    const fal = moveWall(model, "w1", 1000, 0);
    const tobb = moveWalls(model, ["w1"], 1000, 0);
    for (const moved of [fal, tobb]) {
      expect(moved.electrical.find((device) => device.id === "d1")).toMatchObject({
        x: dugalj.x + 1000,
        y: dugalj.y,
        wallId: "w1",
      });
      expect(moved.electrical.find((device) => device.id === "lp")).toMatchObject({
        x: lampa.x,
        y: lampa.y,
        ceiling: true,
      });
    }
    expect(model.electrical.find((device) => device.id === "lp")).toMatchObject({ x: lampa.x, y: lampa.y });
  });

  it("a másolás viszi a villamos jelet, egy lépés a történetben", () => {
    const model = lerakSzerelveny(box(), {
      kind: "DUGALJ",
      x: 2000,
      y: 80,
      eszkozId: 21,
      name: "Dugalj",
      belmagassagMm: 2700,
      id: "d1",
    });
    const device = model.electrical[0];
    const ures = masolKijeloles(model, URES_MASOLAS);
    expect(ures.valtozott).toBe(false);
    expect(ures.statusz).toBe("Nincs kijelölés.");
    expect(ures.model).toBe(model);
    const eredmeny = masolKijeloles(model, { ...URES_MASOLAS, electricalIds: ["d1"] });
    expect(eredmeny.valtozott).toBe(true);
    expect(eredmeny.model.electrical).toHaveLength(2);
    expect(eredmeny.model.electrical.find((item) => item.id === "d1")).toMatchObject({ x: device.x, y: device.y });
    expect(eredmeny.model.electrical.find((item) => item.id !== "d1")).toMatchObject({
      kind: "DUGALJ",
      eszkozId: 21,
      x: device.x + 200,
      y: device.y + 200,
    });
    const fallal = masolKijeloles(model, { ...URES_MASOLAS, wallIds: ["w1"] });
    const ujFal = fallal.model.walls.find((wall) => wall.id !== "w1" && wall.id !== "w2" && wall.id !== "w3" && wall.id !== "w4");
    expect(fallal.model.electrical.filter((item) => item.wallId === "w1")).toHaveLength(1);
    expect(fallal.model.electrical.find((item) => item.wallId === ujFal?.id)).toMatchObject({
      kind: "DUGALJ",
      eszkozId: 21,
      x: device.x + 200,
      y: device.y + 200,
    });
    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
    const utana = {
      szintek: alap.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: eredmeny.model } : szint)),
    };
    const nevek = { r1: "Szoba" };
    const tortenet = lepes(
      lepes(uresTortenet<ReturnType<typeof kozosPillanat<typeof alap>>>(), kozosPillanat(alap, nevek)),
      kozosPillanat(utana, nevek),
    );
    expect(tortenet.mult).toHaveLength(1);
    const vissza = visszavon(tortenet);
    expect(vissza.jelen?.epulet.szintek).toHaveLength(2);
    expect(vissza.jelen?.epulet.szintek[0].model.electrical).toHaveLength(1);
    expect(vissza.jelen?.epulet.szintek[1].model.electrical).toEqual([]);
    expect(vissza.jelen?.roomNames).toEqual(nevek);
  });

  it("egy kötés és egy kábel egy-egy visszavonás, a két szinttel és a helyiségnévvel", () => {
    const model = kapcsoloEsLampa();
    const kotott = kotKapcsoloLampa(model, "sw", "lp");
    const kabel = addVillamosRoute(kotott, [{ x: 100, y: 100 }, { x: 1100, y: 100 }], 31);
    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
    const csere = (allapot: typeof model) => ({
      szintek: alap.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: allapot } : szint)),
    });
    const nevek = { r1: "Konyha" };
    const tortenet = lepes(
      lepes(
        lepes(uresTortenet<ReturnType<typeof kozosPillanat<typeof alap>>>(), kozosPillanat(alap, nevek)),
        kozosPillanat(csere(kotott), nevek),
      ),
      kozosPillanat(csere(kabel), nevek),
    );
    expect(tortenet.mult).toHaveLength(2);
    const kabelElott = visszavon(tortenet);
    expect(kabelElott.jelen?.epulet.szintek).toHaveLength(2);
    expect(kabelElott.jelen?.epulet.szintek[0].model.kotesek).toHaveLength(1);
    expect(kabelElott.jelen?.epulet.szintek[0].model.routes.some((route) => route.system === "VILLAMOS")).toBe(false);
    expect(kabelElott.jelen?.epulet.szintek[1].model.walls).toEqual([]);
    expect(kabelElott.jelen?.roomNames).toEqual(nevek);
    const kotElott = visszavon(kabelElott);
    expect(kotElott.jelen?.epulet.szintek[0].model.kotesek).toBeUndefined();
    expect(kotElott.jelen?.epulet.szintek).toHaveLength(2);
    expect(kotElott.jelen?.roomNames).toEqual({ r1: "Konyha" });
  });

  it("a régi terv kötés nélkül tölt, a mentett kötés schemaVersion 1", () => {
    const mentett = parseApiDocument({
      schemaVersion: 1,
      unit: "mm",
      name: "kötés",
      nodes: [],
      walls: [],
      openings: [],
      surfaces: [],
      electrical: [
        { id: "sw", roomId: null, eszkozId: 22, kind: "KAPCSZO", x: 1, y: 2 },
        { id: "lp", roomId: null, eszkozId: 23, kind: "LAMPA", x: 3, y: 4 },
      ],
      routes: [],
      kotesek: [
        { id: "kt1", kapcsoloId: "sw", lampaId: "lp" },
        { id: "", kapcsoloId: "sw", lampaId: "lp" },
      ],
    });
    expect(mentett.ok).toBe(true);
    if (!mentett.ok) return;
    expect(mentett.model.schemaVersion).toBe(1);
    expect(mentett.model.kotesek).toEqual([{ id: "kt1", kapcsoloId: "sw", lampaId: "lp" }]);
  });
});
