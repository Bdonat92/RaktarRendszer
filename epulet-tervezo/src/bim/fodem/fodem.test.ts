import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { addLevel } from "../szint";
import { irHelyisegMezo } from "../felulet";
import { ifcSzoveg } from "../ifc/ifc";
import { azonosEszkozEgySor, bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { addNode, addOpening, addWall, emptyModel, setFodemRetegek } from "../../model/mutate";
import { parseBuildingModel } from "../../model/io";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, QuantityLine, Room, WallDraft } from "../../model/types";
import { lapMennyisegSorok, lapSvg } from "../../ui/lap";
import { shellGroup } from "../../ui/buildingScene";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "../../ui/tortenet";
import {
  FODEM_MAX_MM,
  FODEM_MIN_MM,
  NINCS_VASTAGSAG,
  clampFodemMm,
  fodemMennyiseg,
  fodemRetegSor,
  fodemTeherhordoMm,
  fodemVastagsagForras,
  type FodemReteg,
} from "./fodem";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

const BURKOLAT = "Tölgy svédpadló";
const ALJAZAT = "Aljzatbeton";
const FALFESTEK = "Fehér diszperziós festék";

const NEVEK = {
  8: BURKOLAT,
  3: ALJAZAT,
  42: FALFESTEK,
  11: "Tégla fal",
};

function cents(value: number): number {
  return Math.round(value * 100);
}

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
  return model;
}

function withDoor(): BuildingModel {
  const placed = addOpening(rectangle(), {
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

function reteg(
  id: string,
  eszkozId: number,
  nev: string,
  vastagsagMm: number | null,
  szerep: string | null,
): FodemReteg {
  const kesz = fodemRetegSor({ id, eszkozId, nev, vastagsagMm, szerep });
  if (!kesz) throw new Error(id);
  return kesz.reteg;
}

function fodemMelyseg(szoveg: string): number[] {
  const melysegek = [...szoveg.matchAll(/IFCEXTRUDEDAREASOLID\(#\d+,#\d+,#\d+,([^)]+)\)/g)].map((match) => match[1]);
  return melysegek
    .filter((value) => value !== "2700." && value !== "2100.")
    .map((value) => Number(value));
}

describe("födém rétegrend", () => {
  it("12,00 m² helyiség: 8 mm burkolat és 60 mm aljzat, a padlóburkolat nem duplázódik", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    expect(room.areaM2).toBe(12);
    const burkolat = reteg("fr1", 8, BURKOLAT, 8, "burkolat");
    const aljzat = reteg("fr2", 3, ALJAZAT, 60, "rétegrend");
    expect(burkolat.thicknessMm).toBe(8);
    expect(aljzat.thicknessMm).toBe(60);
    let next = setFodemRetegek(model, room.id, [aljzat, burkolat]);
    next = irHelyisegMezo(next, room, "PADLOBURKOLAT", 8);
    expect(next.schemaVersion).toBe(1);
    const lines = quantities(next, undefined, NEVEK);
    const burkolatok = lines.filter((line) => line.eszkozId === 8 && line.unit === "m2");
    expect(burkolatok).toHaveLength(1);
    expect(burkolatok[0]).toMatchObject({
      label: BURKOLAT,
      eszkozId: 8,
      unit: "m2",
      quantity: 12,
      discipline: "BURKOLAS",
    });
    expect(burkolatok[0].quantity.toFixed(2)).toBe("12.00");
    const aljzatSor = lines.find((line) => line.eszkozId === 3);
    expect(aljzatSor).toMatchObject({
      label: ALJAZAT,
      unit: "m3",
      quantity: 0.72,
      discipline: "RETEGRAD",
    });
    expect(aljzatSor?.quantity.toFixed(3)).toBe("0.720");
    expect(lines.some((line) => line.discipline === "SZARAZEPITES" && line.eszkozId === 3)).toBe(false);
    expect(cents(lines.filter((line) => line.discipline === "FALAZAT").reduce((sum, line) => sum + line.quantity, 0))).toBe(3591);
    expect(fodemMennyiseg([aljzat, burkolat], 12, 8).map((sor) => sor.eszkozId)).toEqual([3]);
  });

  it("üres lista: a régi helyiség és a régi 200 mm-es födém", () => {
    const model = sampleModel();
    expect(model.fodemRetegek).toBeUndefined();
    expect(model.schemaVersion).toBe(1);
    const regi = parseBuildingModel(JSON.parse(JSON.stringify(model)));
    expect(regi.ok).toBe(true);
    if (!regi.ok) return;
    expect(regi.model.fodemRetegek).toBeUndefined();
    expect(regi.model.schemaVersion).toBe(1);
    const csupasz = parseBuildingModel({
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: model.nodes,
      walls: model.walls,
      openings: model.openings,
      surfaces: model.surfaces,
      electrical: model.electrical,
      routes: model.routes,
    });
    expect(csupasz.ok).toBe(true);
    if (!csupasz.ok) return;
    expect(csupasz.model.fodemRetegek).toBeUndefined();
    expect(quantities(csupasz.model).some((line) => line.label === ALJAZAT)).toBe(false);
    const szoveg = ifcSzoveg(csupasz.model, "foldszint.ifc", "Földszint", 0);
    expect(fodemMelyseg(szoveg)).toEqual([200]);
    expect(szoveg).toMatch(/IFCBUILDINGSTOREY\('[^']*',#\d+,'Foldszint',/);
    const emelet = ifcSzoveg(model, "emelet.ifc", "Emelet", 3000);
    expect(emelet).toMatch(/IFCBUILDINGSTOREY\('[^']*',#\d+,'Emelet',/);
    expect(emelet).toContain(".ELEMENT.,3000.)");
    const uresLap = shellGroup(model);
    const lapok: THREE.Object3D[] = [];
    uresLap.traverse((node) => {
      if (node.name.startsWith("padlo-")) lapok.push(node);
    });
    expect(lapok).toHaveLength(1);
    expect((lapok[0] as THREE.Mesh).geometry).toBeInstanceOf(THREE.ShapeGeometry);
    uresLap.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | THREE.Material[] | undefined;
      if (Array.isArray(material)) material.forEach((item) => item.dispose());
      else material?.dispose();
    });
  });

  it("vastagság nélkül az eszköz 1 mm, a státusz szól", () => {
    const forras = fodemVastagsagForras(null);
    expect(forras).toEqual({ thicknessMm: 1, hianyzo: true });
    expect(NINCS_VASTAGSAG).toBe("Az eszköznek nincs vastagsága.");
    expect(fodemVastagsagForras(undefined).hianyzo).toBe(true);
    expect(fodemVastagsagForras(Number.NaN)).toEqual({ thicknessMm: 1, hianyzo: true });
    const kesz = fodemRetegSor({
      id: "fr-hiany",
      eszkozId: 4,
      nev: "Névtelen lemez",
      vastagsagMm: null,
      szerep: "rétegrend",
    });
    expect(kesz?.hianyzoVastagsag).toBe(true);
    expect(kesz?.reteg.thicknessMm).toBe(1);
    const model = withDoor();
    const room = onlyRoom(model);
    const next = setFodemRetegek(model, room.id, [kesz!.reteg]);
    const sor = fodemMennyiseg(next.fodemRetegek?.[0].retegek ?? [], 12, null);
    expect(sor[0]).toMatchObject({ unit: "m3", quantity: 0.012, discipline: "RETEGRAD" });
  });

  it("1–600 mm-en kívül a sor a sávban marad", () => {
    expect(FODEM_MIN_MM).toBe(1);
    expect(FODEM_MAX_MM).toBe(600);
    expect(clampFodemMm(0)).toBe(1);
    expect(clampFodemMm(-4)).toBe(1);
    expect(clampFodemMm(601)).toBe(600);
    expect(clampFodemMm(5000)).toBe(600);
    expect(clampFodemMm(Number.NaN)).toBe(1);
    expect(clampFodemMm(12.5)).toBe(12.5);
    expect(fodemVastagsagForras(0)).toEqual({ thicknessMm: 1, hianyzo: false });
    expect(fodemVastagsagForras(900).thicknessMm).toBe(600);
    const vastag = reteg("fr-vastag", 3, ALJAZAT, 900, "rétegrend");
    expect(vastag.thicknessMm).toBe(600);
    const model = withDoor();
    const room = onlyRoom(model);
    const mentett = setFodemRetegek(model, room.id, [vastag]);
    const vissza = parseBuildingModel(JSON.parse(JSON.stringify({ ...mentett, fodemRetegek: [{
      roomId: room.id,
      retegek: [{ id: "fr-ki", eszkozId: 3, nev: ALJAZAT, thicknessMm: 900, szerep: "rétegrend" }],
    }] })));
    expect(vissza.ok).toBe(true);
    if (!vissza.ok) return;
    expect(vissza.model.schemaVersion).toBe(1);
    expect(vissza.model.fodemRetegek?.[0].retegek[0].thicknessMm).toBe(600);
  });

  it("a 4×3 m minta lapja marad, a fal 35,91, réteggel sem nő", () => {
    const sorok = lapMennyisegSorok(bimKimutatas(sampleModel()));
    expect(sorok).toEqual([
      { label: "Falazat", quantity: "35.91", unit: "m²" },
      { label: "Ajtó 900×2100", quantity: "1", unit: "db" },
    ]);
    const svg = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: true,
      datum: "2026-12-15",
      quantityRows: sorok,
    });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(svg).not.toContain("Új fal");
    const kota = vonalak(svg, (attrs) => attrs["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);

    const model = sampleModel();
    const room = onlyRoom(model);
    const reteges = setFodemRetegek(model, room.id, [
      reteg("fr-a", 3, ALJAZAT, 60, "rétegrend"),
      reteg("fr-b", 8, BURKOLAT, 8, "burkolat"),
    ]);
    expect(szakagMennyiseg(bimKimutatas(reteges), "FALAZAT", "m2")).toBe(35.91);
    expect(reteges.walls).toHaveLength(4);
    expect(reteges.openings).toHaveLength(1);
    expect(reteges.openings[0]).toMatchObject({ kind: "AJTO", widthMm: 900, heightMm: 2100 });
  });

  it("a falfesték 8,91 a középvonal, azonos eszköz egy sor, a falazat külön", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const egyFal = {
      ...model,
      surfaces: [{
        id: "s1",
        roomId: room.id,
        kind: "FAL" as const,
        wallId: "w1",
        eszkozId: 42,
        discipline: "FESTES" as const,
      }],
    };
    const egySor = quantities(egyFal, undefined, NEVEK).filter((line) => line.discipline === "FESTES");
    expect(egySor).toEqual([
      expect.objectContaining({ eszkozId: 42, unit: "m2", quantity: 8.91, label: FALFESTEK }),
    ]);
    expect(egySor[0].quantity).not.toBeCloseTo(8.1, 2);

    const festett = irHelyisegMezo(model, room, "FALFESTEK", 42);
    const lines = quantities(festett, undefined, NEVEK);
    expect(lines.filter((line) => line.discipline === "FESTES").map((line) => cents(line.quantity)).sort((a, b) => a - b)).toEqual([
      810, 810, 891, 1080,
    ]);
    const report = bimKimutatas(festett, undefined, NEVEK);
    const festes = report.csoportok.filter((item) => item.discipline === "FESTES" && item.eszkozId === 42);
    expect(festes).toHaveLength(1);
    expect(festes[0].quantity).toBe(35.91);
    const osszevont = azonosEszkozEgySor(festes[0].lines);
    expect(osszevont).toHaveLength(1);
    expect(osszevont[0]).toMatchObject({ eszkozId: 42, quantity: 35.91, unit: "m2" });
    expect(szakagMennyiseg(report, "FALAZAT", "m2")).toBe(35.91);

    const dupla: QuantityLine[] = [
      { discipline: "FESTES", roomName: "Helyiség 1", eszkozId: 42, unit: "m2", quantity: 35.91, label: FALFESTEK },
      { discipline: "FESTES", roomName: "Helyiség 1", eszkozId: 42, unit: "m2", quantity: 8.91, label: FALFESTEK },
      { discipline: "FALAZAT", roomName: "Helyiség 1", eszkozId: 11, unit: "m2", quantity: 35.91, label: "Falazat w1" },
    ];
    const egy = azonosEszkozEgySor(dupla);
    expect(egy.filter((line) => line.discipline === "FESTES")).toEqual([
      expect.objectContaining({ eszkozId: 42, quantity: 35.91, unit: "m2" }),
    ]);
    expect(egy.filter((line) => line.discipline === "FALAZAT")).toEqual([
      expect.objectContaining({ eszkozId: 11, quantity: 35.91 }),
    ]);
  });

  it("a 3D a rétegeket külön testként mutatja, az IFC a teherhordó vastagságot kapja", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const reteges = setFodemRetegek(model, room.id, [
      reteg("fr-alj", 3, ALJAZAT, 60, "rétegrend"),
      reteg("fr-fodem", 5, "Vasbeton lemez", 180, "teherhordó födém"),
      reteg("fr-burkolat", 8, BURKOLAT, 8, "burkolat"),
    ]);
    expect(fodemTeherhordoMm(reteges.fodemRetegek?.[0].retegek)).toBe(180);
    const szoveg = ifcSzoveg(reteges, "foldszint.ifc", "Földszint", 0);
    expect(fodemMelyseg(szoveg)).toEqual([180]);
    expect(szoveg).toMatch(/IFCBUILDINGSTOREY\('[^']*',#\d+,'Foldszint',/);

    const csoport = shellGroup(reteges);
    const testek: THREE.Mesh[] = [];
    csoport.traverse((node) => {
      const mesh = node as THREE.Mesh;
      if (mesh.name.startsWith("padlo-") && mesh.geometry) testek.push(mesh);
    });
    expect(testek).toHaveLength(3);
    expect(testek.every((mesh) => mesh.geometry instanceof THREE.ExtrudeGeometry)).toBe(true);
    const magassag = testek.map((mesh) => mesh.position.y).sort((a, b) => a - b);
    expect(magassag[0]).toBeLessThan(magassag[1]);
    expect(magassag[1]).toBeLessThan(magassag[2]);
    csoport.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | THREE.Material[] | undefined;
      if (Array.isArray(material)) material.forEach((item) => item.dispose());
      else material?.dispose();
    });

    const csakAljzat = setFodemRetegek(model, room.id, [reteg("fr-alj", 3, ALJAZAT, 60, "rétegrend")]);
    expect(fodemTeherhordoMm(csakAljzat.fodemRetegek?.[0].retegek)).toBeNull();
    expect(fodemMelyseg(ifcSzoveg(csakAljzat))).toEqual([200]);
  });

  it("egy sor írása egy visszavonási lépés, a két szinttel és a helyiségnévvel", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
    const irt = setFodemRetegek(model, room.id, [reteg("fr1", 3, ALJAZAT, 60, "rétegrend")]);
    const utana = {
      szintek: alap.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: irt } : szint)),
    };
    const nevek = { [room.id]: "Konyha" };
    const tortenet = lepes(
      lepes(uresTortenet<ReturnType<typeof kozosPillanat<typeof alap>>>(), kozosPillanat(alap, nevek)),
      kozosPillanat(utana, nevek),
    );
    expect(tortenet.mult).toHaveLength(1);
    expect(tortenet.jovo).toEqual([]);
    const vissza = visszavon(tortenet);
    expect(vissza.jelen?.roomNames).toEqual(nevek);
    expect(vissza.jelen?.epulet.szintek).toHaveLength(2);
    expect(vissza.jelen?.epulet.szintek.map((szint) => szint.name)).toEqual(["Földszint", "Emelet"]);
    expect(vissza.jelen?.epulet.szintek[0].model.fodemRetegek).toBeUndefined();
    expect(vissza.jelen?.epulet.szintek[1].model.walls).toEqual([]);
    expect(tortenet.jelen?.epulet.szintek[0].model.fodemRetegek?.[0].retegek[0]).toMatchObject({
      eszkozId: 3,
      thicknessMm: 60,
    });
    const mozgatott = addNode(irt, 500, 500, "n9");
    expect(mozgatott.fodemRetegek).toEqual(irt.fodemRetegek);
    expect(mozgatott.schemaVersion).toBe(1);
  });
});

function szakaszHossz(vonal: { x1: number; y1: number; x2: number; y2: number }): number {
  return Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
}

function vonalak(
  svg: string,
  pred: (attrs: Record<string, string>) => boolean,
): { x1: number; y1: number; x2: number; y2: number }[] {
  const out: { x1: number; y1: number; x2: number; y2: number }[] = [];
  for (const match of svg.matchAll(/<line\b([^>]*)\/>/g)) {
    const attrs = attributumok(match[1]);
    if (!pred(attrs)) continue;
    out.push({
      x1: Number(attrs.x1),
      y1: Number(attrs.y1),
      x2: Number(attrs.x2),
      y2: Number(attrs.y2),
    });
  }
  return out;
}

function attributumok(source: string): Record<string, string> {
  const out: Record<string, string> = {};
  for (const match of source.matchAll(/([\w:-]+)="([^"]*)"/g)) out[match[1]] = match[2];
  return out;
}
