import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { createButor } from "../butor/model/butor";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { lerakGepeszet } from "../gepeszet/szerelveny";
import { KIVAGAS_SZIN } from "../nyilas/spaletta";
import { createReteg } from "../retegrad";
import { buildingDocument } from "../../model/io";
import { setFalRetegsorok } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import { disposeObject } from "../../ui/buildingScene";
import { lapMennyisegSorok, lapSvg } from "../../ui/lap";
import { KEP_MENTES, MENU_SAV } from "../../ui/menu";
import { kozosPillanat, lepes, uresTortenet } from "../../ui/tortenet";
import { setaCsoport } from "./jelenet";
import { setaKep } from "./kep";
import { setaBelepes, setaNemLepes } from "./seta";
import { SZARNY_NYITOTT_RAD, SZARNY_VASTAGSAG_MM } from "./szarny";

function anyag(mesh: THREE.Object3D | undefined): THREE.MeshStandardMaterial {
  return (mesh as THREE.Mesh).material as THREE.MeshStandardMaterial;
}

function nevek(root: THREE.Object3D): string[] {
  const lista: string[] = [];
  root.traverse((node) => lista.push(node.name));
  return lista;
}

function falSavok(group: THREE.Object3D, wallId: string): THREE.Mesh[] {
  const lista: THREE.Mesh[] = [];
  group.traverse((node) => {
    if (node instanceof THREE.Mesh && node.name.startsWith(`seta-fal-${wallId}-`)) lista.push(node);
  });
  return lista;
}

function tavol(mesh: THREE.Mesh, x: number, z: number): number {
  return Math.hypot(mesh.position.x - x, mesh.position.z - z);
}

function kotaVonalak(svg: string): { x1: number; y1: number; x2: number; y2: number }[] {
  return [...svg.matchAll(/<line\b([^>]*)\/>/g)].map((match) => {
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
}

/**
 * A 4×3 m minta, kiegészítve azzal, amit a séta együtt mutat.
 * A nyitott szárny nem a modellen van: a nézet készlete.
 */
function berendezettSzoba(): { model: BuildingModel; roomId: string } {
  const alap = sampleModel();
  const roomId = detectRooms(alap)[0].id;
  const hoszigeteles = createReteg({ id: "k", anyag: "HOSZIGETELLES", thicknessMm: 40 });
  const tegla = createReteg({ id: "t", anyag: "TEGLA", thicknessMm: 180 });
  const vakolat = createReteg({ id: "v", anyag: "VAKOLAT", thicknessMm: 80 });
  if (!hoszigeteles || !tegla || !vakolat) throw new Error("réteg");
  const reteges = setFalRetegsorok(alap, "w2", [hoszigeteles, tegla, vakolat]);
  const asztal = createButor({
    id: "b1",
    kind: "ASZTAL",
    eszkozId: 15,
    x: 800,
    y: 800,
    widthMm: 1200,
    depthMm: 800,
    heightMm: 750,
  });
  if (!asztal) throw new Error("bútor");
  const modell: BuildingModel = {
    ...reteges,
    walls: reteges.walls.map((wall) => (wall.id === "w2" ? { ...wall, eszkozId: 11 } : wall)),
    surfaces: [
      ...reteges.surfaces.map((surface) => (
        surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
      )),
      {
        id: "s-w2",
        roomId,
        kind: "FAL",
        wallId: "w2",
        eszkozId: 9,
        discipline: "FESTES",
      },
    ],
    electrical: [
      ...reteges.electrical.map((device) => (
        device.id === "e1" ? { ...device, eszkozId: 21 } : device
      )),
      { id: "sw", roomId, eszkozId: 22, kind: "KAPCSZO", x: 200, y: 1500, wallId: "w4" },
      { id: "lp", roomId, eszkozId: 23, kind: "LAMPA", x: 3000, y: 2200, ceiling: true },
    ],
    butorok: [asztal],
    eszkozTexturak: [
      { eszkozId: 8, textura: "csempe" },
      { eszkozId: 9, textura: "festek" },
      { eszkozId: 11, textura: "tegla" },
      { eszkozId: 15, textura: "fa" },
      { eszkozId: 21, textura: "fem" },
      { eszkozId: 23, textura: "fem" },
      { eszkozId: 77, textura: "fem" },
    ],
  };
  const lerakott = lerakGepeszet(modell, { eszkoz: { id: 77, name: "Radiátor" }, x: 2500, y: 80, id: "rad" });
  return { model: lerakott, roomId };
}

describe("séta egy helyiségben", () => {
  it("a 4×3 m séta együtt adja a kivágást, a 90 fokos ajtót, a csempét és a lámpa fényét", () => {
    const { model, roomId } = berendezettSzoba();
    const elotte = JSON.stringify(model);
    const room = detectRooms(model)[0];
    expect(room.id).toBe(roomId);
    const sorok = quantities(model);
    const nevekMap = { [room.id]: "Nappali" };
    const hossza = buildingDocument(model, nevekMap, sorok).quantityLines.length;
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, nevekMap));

    const group = setaCsoport(model, room, false, [], undefined, new Set(["o1"]));
    group.updateMatrixWorld(true);

    const kivagas = group.getObjectByName("seta-kivagas-o1") as THREE.Mesh;
    expect(kivagas.userData.melysegMm).toBe(300);
    expect(kivagas.receiveShadow).toBe(true);
    expect(kivagas.castShadow).toBe(true);
    const kivagasAnyag = anyag(kivagas);
    expect(kivagasAnyag.color.getHex()).toBe(KIVAGAS_SZIN);
    expect(kivagasAnyag.roughness).toBe(1);
    expect(kivagasAnyag.color.getHex()).toBeLessThan(0xb4633a);

    const tok = group.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    const szarny = group.getObjectByName("seta-szarny-lap-o1") as THREE.Mesh;
    const pant = group.getObjectByName("seta-szarny-o1") as THREE.Object3D;
    expect((szarny.geometry as THREE.BoxGeometry).parameters.depth).toBe(SZARNY_VASTAGSAG_MM);
    expect(pant.userData.nyitva).toBe(true);
    expect(pant.rotation.y).toBeCloseTo(tok.rotation.y - SZARNY_NYITOTT_RAD, 5);
    const kozep = szarny.getWorldPosition(new THREE.Vector3());
    expect(kozep.x).toBeCloseTo(520, 3);
    expect(kozep.y).toBeCloseTo(1050, 3);
    expect(kozep.z).toBeCloseTo(500, 3);
    expect(kozep.z).toBeGreaterThan(150);

    const padlo = group.getObjectByName("seta-padlo") as THREE.Mesh;
    const padloAnyag = anyag(padlo);
    expect(padloAnyag.userData.textura).toBe("csempe");
    expect(padloAnyag.roughness).toBe(0.25);
    expect(padloAnyag.userData.ismetlesMm).toEqual({ szelesseg: 300, magassag: 300 });
    expect(padlo.receiveShadow).toBe(true);
    const pos = padlo.geometry.getAttribute("position");
    const normal = padlo.geometry.getAttribute("normal");
    const uv = padlo.geometry.getAttribute("uv");
    let felso = 0;
    for (let i = 0; i < pos.count; i += 1) {
      if (Math.abs(normal.getY(i)) < 0.9) continue;
      expect(uv.getX(i)).toBeCloseTo(pos.getX(i) / 300, 3);
      expect(uv.getY(i)).toBeCloseTo(pos.getZ(i) / 300, 3);
      felso += 1;
    }
    expect(felso).toBeGreaterThan(2);

    const savok = falSavok(group, "w2");
    expect(savok.length).toBe(3);
    const melysegek = savok.map((mesh) => (mesh.geometry as THREE.BoxGeometry).parameters.depth);
    expect(melysegek.every((mm) => mm < 300)).toBe(true);
    expect(melysegek.reduce((sum, mm) => sum + mm, 0)).toBeCloseTo(300, 1);
    const belso = savok.reduce((a, b) => (tavol(a, 2000, 1500) <= tavol(b, 2000, 1500) ? a : b));
    const kulso = savok.reduce((a, b) => (tavol(a, 2000, 1500) >= tavol(b, 2000, 1500) ? a : b));
    expect(anyag(belso).userData.textura).toBe("festek");
    expect(anyag(kulso).userData.textura).toBe("tegla");
    expect(belso).not.toBe(kulso);

    const feny = group.getObjectByName("seta-feny-lp") as THREE.SpotLight;
    const lampa = group.getObjectByName("seta-szerelveny-lp") as THREE.Mesh;
    expect(feny).toBeInstanceOf(THREE.SpotLight);
    expect(feny.intensity).toBeGreaterThan(0);
    expect(feny.userData.forras).toBe("fej");
    expect(feny.userData.rudFeny).toBe(false);
    expect(feny.castShadow).toBe(true);
    expect(group.getObjectByName("seta-egfeny")).toBeInstanceOf(THREE.HemisphereLight);
    const le = new THREE.Vector3(0, -1, 0);
    const talalat = new THREE.Raycaster(feny.position.clone(), le).intersectObject(padlo, false);
    expect(talalat.length).toBeGreaterThan(0);
    expect(lampa.userData.alak).toBe("rud-fej");
    expect(lampa.userData.rudFeny).toBe(false);
    expect(anyag(lampa).emissive.getHex()).toBe(0);
    expect(anyag(lampa).emissiveIntensity).toBe(0);
    const szin = lampa.geometry.getAttribute("color");
    expect(szin.getX(0)).toBeLessThan(szin.getX(8));
    expect(anyag(lampa).userData.textura).toBe("fem");

    const dugalj = group.getObjectByName("seta-szerelveny-e1") as THREE.Mesh;
    const kapcsolo = group.getObjectByName("seta-szerelveny-sw") as THREE.Mesh;
    expect(dugalj.geometry).toBeInstanceOf(THREE.BoxGeometry);
    expect(kapcsolo.geometry).toBeInstanceOf(THREE.BoxGeometry);
    expect(anyag(dugalj).userData.textura).toBe("fem");
    expect(group.getObjectByName("seta-feny-e1")).toBeUndefined();
    expect(group.getObjectByName("seta-feny-sw")).toBeUndefined();

    const butor = group.getObjectByName("seta-butor-b1") as THREE.Mesh;
    expect(butor).toBeTruthy();
    expect(anyag(butor).userData.textura).toBe("fa");
    expect(butor.castShadow).toBe(true);
    const fal = falSavok(group, "w2")[0];
    expect(fal.castShadow).toBe(true);
    expect(fal.receiveShadow).toBe(true);
    const radiator = group.getObjectByName("gepeszet-rad") as THREE.Mesh;
    expect(radiator).toBeTruthy();
    expect(radiator.userData.fajta).toBe("RADIATOR");
    expect(radiator.castShadow).toBe(true);
    expect(radiator.receiveShadow).toBe(true);
    expect(anyag(radiator).userData.textura).toBe("fem");
    expect(nevek(group).join(" ")).not.toMatch(/gltf/i);

    const nelkul: BuildingModel = { ...model, butorok: undefined, szerelvenyek: undefined };
    const csupasz = setaCsoport(nelkul, room, false, [], undefined, new Set(["o1"]));
    expect(nevek(csupasz).some((nev) => nev.startsWith("seta-butor-"))).toBe(false);
    expect(nevek(csupasz).some((nev) => nev.startsWith("gepeszet-"))).toBe(false);
    expect(csupasz.getObjectByName("seta-szerelveny-e1")).toBeTruthy();
    expect(csupasz.getObjectByName("seta-kivagas-o1")?.userData.melysegMm).toBe(300);
    expect(csupasz.getObjectByName("seta-feny-lp")).toBeInstanceOf(THREE.SpotLight);

    const kamera = setaBelepes("kijeloles", model, room, { x: 2000, y: 1500 }, 0);
    expect(kamera).not.toBeNull();
    const png = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";
    const mentett = setaKep({ kamera: kamera!, helyisegNev: "Nappali", png });
    expect(MENU_SAV.find((menu) => menu.id === "nezet")?.tetelek).toContain("Bemutató");
    expect(KEP_MENTES).toBe("Kép mentése");
    expect(mentett.fajlnev).toBe("nappali.png");
    expect(mentett.png).toBe(png);
    expect(mentett.png.startsWith("data:image/png")).toBe(true);
    expect(mentett.allas.x).toBe(kamera!.x);
    expect(mentett.allas.z).toBe(kamera!.y);

    expect(buildingDocument(model, nevekMap, quantities(model)).quantityLines).toHaveLength(hossza);
    expect(quantities(model)).toHaveLength(sorok.length);
    expect(quantities(model)).toEqual(sorok);
    expect(setaNemLepes(tortenet)).toBe(tortenet);
    expect(JSON.stringify(model)).toBe(elotte);
    expect(JSON.stringify(model)).not.toMatch(/haszon|kedvezm|oradij|óradíj/i);

    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    expect(quantities(model).filter((line) => line.discipline === "NYILASZARO")).toHaveLength(1);
    expect(quantities(model).filter((line) => line.discipline === "KONSZIGNACIO")).toEqual([
      expect.objectContaining({ label: "Ajtó 900×2100", quantity: 1, unit: "db" }),
    ]);
    const lapSorok = lapMennyisegSorok(bimKimutatas(model));
    expect(lapSorok.find((sor) => sor.label === "Falazat")).toEqual({ label: "Falazat", quantity: "35.91", unit: "m²" });
    expect(lapSorok.find((sor) => sor.label === "Ajtó 900×2100")).toEqual({ label: "Ajtó 900×2100", quantity: "1", unit: "db" });
    expect(lapSorok.find((sor) => sor.label === "Új fal")).toBeUndefined();

    const minta = sampleModel();
    const mintaSorok = lapMennyisegSorok(bimKimutatas(minta));
    expect(mintaSorok).toEqual([
      { label: "Falazat", quantity: "35.91", unit: "m²" },
      { label: "Ajtó 900×2100", quantity: "1", unit: "db" },
    ]);
    const svg = lapSvg({ szintNev: "Földszint", model: minta, kotak: true, quantityRows: mintaSorok });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(svg).not.toContain("data:image");
    expect(svg).not.toContain('data-lap="2"');
    expect(svg).toContain("Falazat");
    expect(svg).toContain("35.91");
    expect(svg).toContain("Ajtó 900×2100");
    expect(svg).not.toContain("Új fal");
    const vonalak = kotaVonalak(svg);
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

    disposeObject(group);
    disposeObject(csupasz);
  });
});
