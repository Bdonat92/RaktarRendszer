import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { addLevel, type SzintesEpulet } from "../szint";
import { createReteg } from "../retegrad";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { setaCsoport } from "../seta/jelenet";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "../../model/io";
import { emptyModel, irNyilasSpaletta, setFalRetegsorok } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import { addSzintNezet, disposeObject, RETEG_SZIN } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import { kozosPillanat, lepes, uresTortenet, visszavon, type KozosPillanat } from "../../ui/tortenet";
import {
  KIVAGAS_SZIN,
  alapSpalettaMm,
  belsoRetegVastagsagMm,
  nyitasSpalettaMm,
  spalettaSavMm,
  tokAFalonMm,
  tokEltolasMm,
  tokVastagsagMm,
} from "./spaletta";

function zMeret(geometry: THREE.BufferGeometry): number {
  const pos = geometry.getAttribute("position");
  let minZ = Infinity;
  let maxZ = -Infinity;
  for (let index = 0; index < pos.count; index += 1) {
    minZ = Math.min(minZ, pos.getZ(index));
    maxZ = Math.max(maxZ, pos.getZ(index));
  }
  return maxZ - minZ;
}

function anyag(mesh: THREE.Object3D | undefined): THREE.MeshStandardMaterial {
  return (mesh as THREE.Mesh).material as THREE.MeshStandardMaterial;
}

describe("spaletta", () => {
  it("300 mm-es falon a 900×2100 ajtó kivágása 300 mm, a tok 70 mm a 100 mm-es spalettában", () => {
    const model = sampleModel();
    const fal = model.walls.find((wall) => wall.id === "w1");
    if (!fal) throw new Error("fal");
    expect(fal.thicknessMm).toBe(300);
    expect(tokVastagsagMm(null, 300)).toBe(70);
    expect(alapSpalettaMm(300, null, 70)).toBe(100);
    expect(nyitasSpalettaMm(fal, model.openings[0])).toBe(100);
    expect(tokEltolasMm(300, 100, 70, 1)).toBeCloseTo(15, 4);

    const room = detectRooms(model)[0];
    const seta = setaCsoport(model, room, false, []);
    const kivagas = seta.getObjectByName("seta-kivagas-o1") as THREE.Mesh;
    const tok = seta.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    expect(kivagas).toBeTruthy();
    expect(kivagas.userData.melysegMm).toBe(300);
    expect(zMeret(kivagas.geometry)).toBeCloseTo(300, 3);
    expect(anyag(kivagas).color.getHex()).toBe(KIVAGAS_SZIN);
    expect(anyag(kivagas).color.getHex()).toBeLessThan(0xb4633a);
    const falTest = seta.children.find((node) => node.name.startsWith("seta-fal-w1-")) as THREE.Mesh;
    expect((falTest.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(300, 3);
    expect(tok).toBeTruthy();
    expect((tok.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(70, 4);
    expect((tok.geometry as THREE.BoxGeometry).parameters.width).toBeCloseTo(900, 3);
    expect((tok.geometry as THREE.BoxGeometry).parameters.height).toBeCloseTo(2100, 3);
    expect(tok.position.x).toBeCloseTo(950, 3);
    expect(tok.position.y).toBeCloseTo(1050, 3);
    expect(tok.position.z).toBeCloseTo(15, 3);
    expect(tok.rotation.y).toBeCloseTo(0, 5);

    const root = new THREE.Group();
    addSzintNezet(root, { id: "sz1", padloszintMm: 0, belmagassagMm: 2700, model });
    const harom = root.getObjectByName("fal-kivagas-o1") as THREE.Mesh;
    const tok3d = root.getObjectByName("nyilas-o1") as THREE.Mesh;
    expect(harom.userData.melysegMm).toBe(300);
    expect(zMeret(harom.geometry)).toBeCloseTo(300, 3);
    expect(anyag(harom).color.getHex()).toBe(KIVAGAS_SZIN);
    expect((tok3d.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(70, 4);
    expect(tok3d.position.z).toBeCloseTo(15, 3);
    expect(tok3d.rotation.y).toBeCloseTo(0, 5);

    disposeObject(seta);
    disposeObject(root);
  });

  it("rétegrend nélkül a harmad a 20 mm és a fal mínusz a tok között marad", () => {
    expect(alapSpalettaMm(300, null, 70)).toBe(100);
    expect(alapSpalettaMm(30, null, 70)).toBe(0);
    expect(alapSpalettaMm(80, null, 70)).toBe(10);
    expect(alapSpalettaMm(90, null, 70)).toBe(20);
    expect(tokVastagsagMm(400, 300)).toBe(300);
    expect(alapSpalettaMm(300, null, tokVastagsagMm(400, 300))).toBe(0);
    expect(tokAFalonMm(70, 300, 280)).toBe(20);
    expect(tokEltolasMm(300, 280, 20, 1)).toBeCloseTo(-140, 4);
    expect(tokVastagsagMm(250, 300)).toBe(250);
    expect(alapSpalettaMm(300, null, 250)).toBe(50);
  });

  it("rétegrendnél a belső réteg a mélység, a sávon belül", () => {
    const vekony = createReteg({ id: "b", anyag: "VAKOLAT", thicknessMm: 15 });
    const belso = createReteg({ id: "b2", anyag: "VAKOLAT", thicknessMm: 80 });
    const vastag = createReteg({ id: "b3", anyag: "TEGLA", thicknessMm: 250 });
    if (!vekony || !belso || !vastag) throw new Error("reteg");
    expect(belsoRetegVastagsagMm([vekony, belso])).toBe(80);
    expect(alapSpalettaMm(300, 80, 70)).toBe(80);
    expect(alapSpalettaMm(300, 15, 70)).toBe(20);
    expect(alapSpalettaMm(300, 250, 70)).toBe(230);
    expect(belsoRetegVastagsagMm([])).toBeNull();
    expect(belsoRetegVastagsagMm(undefined)).toBeNull();

    const retegek = [
      createReteg({ id: "k", anyag: "HOSZIGETELLES", thicknessMm: 40 }),
      createReteg({ id: "t", anyag: "TEGLA", thicknessMm: 180 }),
      belso,
    ].filter((reteg) => reteg !== null);
    let model = setFalRetegsorok(sampleModel(), "w1", retegek);
    model = {
      ...model,
      walls: model.walls.map((wall) => (wall.id === "w1" ? { ...wall, eszkozId: 11 } : wall)),
      eszkozTexturak: [{ eszkozId: 11, textura: "tegla" }],
    };
    expect(nyitasSpalettaMm(model.walls[0], model.openings[0])).toBe(80);

    const root = new THREE.Group();
    addSzintNezet(root, { id: "sz1", padloszintMm: 0, belmagassagMm: 2700, model });
    const savok: THREE.Mesh[] = [];
    root.traverse((node) => {
      const mesh = node as THREE.Mesh;
      if (mesh.userData.wallId === "w1" && mesh.name.startsWith("fal-") && mesh.geometry instanceof THREE.BoxGeometry) {
        savok.push(mesh);
      }
    });
    expect(savok.length).toBeGreaterThan(3);
    const szinek = new Set(savok.map((mesh) => anyag(mesh).color.getHex()));
    expect(szinek.has(RETEG_SZIN.HOSZIGETELLES)).toBe(true);
    expect(szinek.has(RETEG_SZIN.TEGLA)).toBe(true);
    expect(szinek.has(RETEG_SZIN.VAKOLAT)).toBe(true);
    expect(savok.every((mesh) => (mesh.geometry as THREE.BoxGeometry).parameters.depth < 300)).toBe(true);
    expect(savok.every((mesh) => anyag(mesh).userData.textura === "tegla")).toBe(true);
    expect(root.getObjectByName("fal-kivagas-o1")?.userData.melysegMm).toBe(300);
    const tok = root.getObjectByName("nyilas-o1") as THREE.Mesh;
    expect((tok.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(70, 4);
    expect(tok.position.z).toBeCloseTo(tokEltolasMm(300, 80, 70, 1), 3);

    const room = detectRooms(model)[0];
    const seta = setaCsoport(model, room, false, []);
    const setaFalak: THREE.Mesh[] = [];
    seta.traverse((node) => {
      const mesh = node as THREE.Mesh;
      if (mesh.name.startsWith("seta-fal-w1-") && mesh.geometry instanceof THREE.BoxGeometry) setaFalak.push(mesh);
    });
    expect(setaFalak).toHaveLength(savok.length);
    expect(setaFalak.some((mesh) => anyag(mesh).userData.textura === "tegla")).toBe(true);
    expect(setaFalak.every((mesh) => (mesh.geometry as THREE.BoxGeometry).parameters.depth < 300)).toBe(true);
    expect(seta.getObjectByName("seta-kivagas-o1")?.userData.melysegMm).toBe(300);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);

    disposeObject(root);
    disposeObject(seta);
  });

  it("a panelről írt érték a 0 és a falvastagság sávjában marad, a régi nyílás mező nélkül betölt", () => {
    const minta = sampleModel();
    expect(minta.openings[0].spalettaMm).toBeUndefined();
    expect(spalettaSavMm(400, 300)).toBe(300);
    expect(spalettaSavMm(-10, 300)).toBe(0);
    expect(spalettaSavMm(0, 300)).toBe(0);
    expect(spalettaSavMm(150.4, 300)).toBe(150);
    expect(spalettaSavMm(Number.NaN, 300)).toBeNull();

    const magas = irNyilasSpaletta(minta, "o1", 400);
    expect(magas.ok).toBe(true);
    if (!magas.ok) return;
    expect(magas.model).not.toBe(minta);
    expect(magas.model.openings[0].spalettaMm).toBe(300);
    expect(minta.openings[0].spalettaMm).toBeUndefined();
    expect(nyitasSpalettaMm(magas.model.walls[0], magas.model.openings[0])).toBe(300);

    const nulla = irNyilasSpaletta(minta, "o1", 0);
    expect(nulla.ok && nulla.model.openings[0].spalettaMm).toBe(0);
    const rossz = irNyilasSpaletta(minta, "o1", Number.NaN);
    expect(rossz.ok).toBe(false);
    if (rossz.ok) return;
    expect(rossz.error).toBe("A spaletta szám legyen.");
    expect(minta.openings[0].spalettaMm).toBeUndefined();
    const ugyanaz = irNyilasSpaletta(magas.model, "o1", 300);
    expect(ugyanaz.ok && ugyanaz.model).toBe(magas.model);

    const regi = {
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: minta.nodes,
      walls: minta.walls,
      openings: minta.openings.map((opening) => {
        const { spalettaMm: _elhagyva, ...regiNyilas } = opening;
        return regiNyilas;
      }),
      surfaces: minta.surfaces,
      electrical: minta.electrical,
      routes: minta.routes,
    };
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(regi)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.walls).toHaveLength(minta.walls.length);
    expect(parsed.model.openings[0].spalettaMm).toBeUndefined();
    expect(parsed.model.openings[0].widthMm).toBe(900);
    expect(nyitasSpalettaMm(parsed.model.walls[0], parsed.model.openings[0])).toBe(100);
    const api = parseApiDocument(JSON.parse(JSON.stringify(regi)));
    expect(api.ok).toBe(true);
    if (!api.ok) return;
    expect(api.model.schemaVersion).toBe(1);
    expect(api.model.openings[0].spalettaMm).toBeUndefined();

    const mentett = irNyilasSpaletta(minta, "o1", 40);
    expect(mentett.ok).toBe(true);
    if (!mentett.ok) return;
    const vissza = parseApiDocument(JSON.parse(JSON.stringify(buildingDocument(mentett.model, { r1: "Szoba" }, []))));
    expect(vissza.ok).toBe(true);
    if (!vissza.ok) return;
    expect(vissza.model.schemaVersion).toBe(1);
    expect(vissza.model.openings[0].spalettaMm).toBe(40);
    expect(vissza.roomNames).toEqual({ r1: "Szoba" });

    const hibas = parseBuildingModel({
      ...regi,
      openings: [{ ...regi.openings[0], spalettaMm: "mely" }],
    });
    expect(hibas.ok).toBe(true);
    if (!hibas.ok) return;
    expect(hibas.model.openings[0].spalettaMm).toBeUndefined();
    expect(hibas.model.schemaVersion).toBe(1);
  });

  it("egy spalettaírás egy visszavonás, a két szint és a helyiségnév együtt", () => {
    const fold = sampleModel();
    const epulet = addLevel(
      addLevel({ szintek: [] }, "Földszint", 0, fold),
      "Emelet",
      3000,
      emptyModel("Emelet"),
    );
    const irt = irNyilasSpaletta(epulet.szintek[0].model, "o1", 80);
    expect(irt.ok).toBe(true);
    if (!irt.ok) return;
    const utana = {
      szintek: [
        { ...epulet.szintek[0], model: irt.model },
        epulet.szintek[1],
      ],
    };
    const nevek = { r1: "Nappali" };
    const tortenet = lepes(
      lepes(uresTortenet<KozosPillanat<SzintesEpulet>>(), kozosPillanat(epulet, nevek)),
      kozosPillanat(utana, nevek),
    );
    expect(tortenet.mult).toHaveLength(1);
    expect(tortenet.jelen?.epulet.szintek[0].model.openings[0].spalettaMm).toBe(80);
    expect(tortenet.jelen?.roomNames).toEqual({ r1: "Nappali" });

    const vissza = visszavon(tortenet);
    expect(vissza.jelen?.roomNames).toEqual({ r1: "Nappali" });
    expect(vissza.jelen?.epulet.szintek[0].model.openings[0].spalettaMm).toBeUndefined();
    expect(vissza.jelen?.epulet.szintek[0].model.nodes).toEqual(epulet.szintek[0].model.nodes);
    expect(vissza.jelen?.epulet.szintek[1].model.walls).toEqual([]);
    expect(vissza.jelen?.epulet.szintek[1].name).toBe("Emelet");
  });

  it("a 4×3 m minta 35,91 m², egy 900×2100 ajtó, a lap 1:50, a csempe 300 mm és 0,25", () => {
    const minta = sampleModel();
    const elotte = quantities(minta);
    const irt = irNyilasSpaletta(minta, "o1", 80);
    expect(irt.ok).toBe(true);
    if (!irt.ok) return;
    expect(quantities(irt.model)).toEqual(elotte);
    expect(szakagMennyiseg(bimKimutatas(irt.model), "FALAZAT", "m2")).toBe(35.91);
    expect(irt.model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100, spalettaMm: 80 }),
    ]);
    expect(irt.model.schemaVersion).toBe(1);

    const svg = lapSvg({ szintNev: "Földszint", model: irt.model, kotak: true });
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

    const room = detectRooms(minta)[0];
    const csempes: BuildingModel = {
      ...irt.model,
      surfaces: irt.model.surfaces.map((surface) => (
        surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
      )),
      eszkozTexturak: [{ eszkozId: 8, textura: "csempe" }],
    };
    const seta = setaCsoport(csempes, room, false, [], [{ id: 8, vastagsagMm: null }]);
    const padlo = anyag(seta.getObjectByName("seta-padlo"));
    expect(padlo.roughness).toBe(0.25);
    expect(padlo.userData.ismetlesMm).toEqual({ szelesseg: 300, magassag: 300 });
    expect(seta.getObjectByName("seta-kivagas-o1")?.userData.melysegMm).toBe(300);
    const tok = seta.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    expect((tok.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(70, 4);
    expect(szakagMennyiseg(bimKimutatas(csempes), "FALAZAT", "m2")).toBe(35.91);
    disposeObject(seta);
  });

  it("az eszköz vastagsagMm értéke a tok, és a tok a falban marad", () => {
    const model = sampleModel();
    const katalogus = [{ id: 4, vastagsagMm: 90 }];
    const nyitott = { ...model.openings[0], eszkozId: 4 };
    expect(tokVastagsagMm(90, 300)).toBe(90);
    expect(nyitasSpalettaMm(model.walls[0], nyitott, katalogus)).toBe(100);
    const room = detectRooms(model)[0];
    const seta = setaCsoport(
      { ...model, openings: [nyitott] },
      room,
      false,
      [],
      katalogus,
    );
    const tok = seta.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    expect((tok.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(90, 4);
    expect(tok.position.z).toBeCloseTo(tokEltolasMm(300, 100, 90, 1), 3);
    expect(tok.rotation.y).toBeCloseTo(0, 5);

    const vastag = setaCsoport(
      { ...model, openings: [{ ...nyitott, eszkozId: 5 }] },
      room,
      false,
      [],
      [{ id: 5, vastagsagMm: 250 }],
    );
    const tok250 = vastag.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    expect((tok250.geometry as THREE.BoxGeometry).parameters.depth).toBeCloseTo(250, 4);
    expect(tok250.position.z).toBeCloseTo(tokEltolasMm(300, 50, 250, 1), 3);
    const kihuzva = tok250.position.z + 250 / 2;
    expect(kihuzva).toBeLessThanOrEqual(150 + 1e-6);
    expect(tok250.position.z - 250 / 2).toBeGreaterThanOrEqual(-150 - 1e-6);

    disposeObject(seta);
    disposeObject(vastag);
  });
});
