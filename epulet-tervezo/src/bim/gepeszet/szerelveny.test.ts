import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { createButor } from "../butor/model/butor";
import { bimKimutatas, eszkozSorok, szakagMennyiseg } from "../kimutatas/kimutatas";
import { pointInPolygon } from "../../model/geometry";
import { buildingDocument, parseBuildingModel } from "../../model/io";
import { detectRooms } from "../../model/rooms";
import { quantities } from "../../model/quantities";
import { sampleModel } from "../../model/sample";
import { butorUjMeret } from "../../ui/butor";
import { addButorok, addGepeszetTestek } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import {
  NINCS_KIVALASZTOTT_ESZKOZ,
  lerakGepeszet,
  mozgatSzerelvenyLista,
} from "./szerelveny";

const RADIATOR = { id: 77, name: "Radiátor" };
const SZANITER = { id: 78, name: "WC" };

describe("gépészeti szerelvény és bútor", () => {
  it("a falra tett radiátor a falon csúszik, a végén megáll, nyílásba nem lóg", () => {
    const minta = sampleModel();
    const lerakott = lerakGepeszet(minta, { eszkoz: RADIATOR, x: 2500, y: 200, id: "rad" });
    const test = lerakott.szerelvenyek?.find((item) => item.id === "rad");
    expect(test?.wallId).toBe("w1");
    expect(test?.fajta).toBe("RADIATOR");
    const lista = lerakott.szerelvenyek ?? [];
    const balra = mozgatSzerelvenyLista(lerakott, lista, ["rad"], -20000, 0)[0];
    const jobbra = mozgatSzerelvenyLista(lerakott, lista, ["rad"], 20000, 0)[0];
    expect(balra.offsetMm).toBeCloseTo(1900, 0);
    expect(jobbra.offsetMm).toBeCloseTo(3500, 0);
    expect((balra.offsetMm ?? 0) - balra.widthMm / 2).toBeGreaterThanOrEqual(1400 - 0.1);
    expect((jobbra.offsetMm ?? 0) + jobbra.widthMm / 2).toBeLessThanOrEqual(4000 + 0.1);
  });

  it("eszköz nélkül nincs néma jel", () => {
    const minta = sampleModel();
    expect(NINCS_KIVALASZTOTT_ESZKOZ).toBe("Nincs kiválasztott eszköz.");
    expect(lerakGepeszet(minta, { eszkoz: null, x: 2500, y: 200 })).toBe(minta);
    expect(lerakGepeszet(minta, { eszkoz: { id: Number.NaN, name: "Radiátor" }, x: 2500, y: 200 })).toBe(minta);
    expect(lerakGepeszet(minta, { eszkoz: { id: 1, name: "  " }, x: 2500, y: 200 })).toBe(minta);
    expect(minta.szerelvenyek).toBeUndefined();
  });

  it("a bútor a panelről 50 mm alá nem megy, a fa a szélesség mentén ismétlődik", () => {
    const szekreny = createButor({
      id: "sz",
      kind: "SZEKRENY",
      x: 2000,
      y: 1500,
      eszkozId: 5,
      widthMm: 1800,
      depthMm: 600,
      heightMm: 2200,
    });
    expect(szekreny).not.toBeNull();
    if (!szekreny) return;
    const szuk = butorUjMeret(szekreny, { widthMm: 10, depthMm: 4, heightMm: 1 });
    expect(szuk.widthMm).toBe(50);
    expect(szuk.depthMm).toBe(50);
    expect(szuk.heightMm).toBe(50);

    const model = {
      ...sampleModel(),
      butorok: [szekreny],
      eszkozTexturak: [{ eszkozId: 5, textura: "fa" }],
    };
    const group = new THREE.Group();
    addButorok(group, [szekreny], model);
    const mesh = group.getObjectByName("butor-sz") as THREE.Mesh;
    const anyag = mesh.material as THREE.MeshStandardMaterial;
    expect(anyag.userData.textura).toBe("fa");
    expect(anyag.userData.ismetlesMm).toEqual({ szelesseg: 900, magassag: 70 });
    const position = mesh.geometry.getAttribute("position");
    const normal = mesh.geometry.getAttribute("normal");
    const uv = mesh.geometry.getAttribute("uv");
    let minU = Infinity;
    let maxU = -Infinity;
    for (let i = 0; i < position.count; i += 1) {
      const nx = Math.abs(normal.getX(i));
      const ny = Math.abs(normal.getY(i));
      const nz = Math.abs(normal.getZ(i));
      if (!(nz >= nx && nz >= ny)) continue;
      const u = uv.getX(i);
      minU = Math.min(minU, u);
      maxU = Math.max(maxU, u);
    }
    expect(maxU - minU).toBeCloseTo(szekreny.widthMm / 900, 2);

    const lampa = createButor({
      id: "lp",
      kind: "LAMPATEST",
      x: 2000,
      y: 1500,
      eszkozId: null,
      widthMm: 200,
      depthMm: 200,
      heightMm: 1600,
    });
    expect(lampa).not.toBeNull();
    if (!lampa) return;
    addButorok(group, [lampa], model);
    const lampaMesh = group.getObjectByName("butor-lp") as THREE.Mesh;
    expect(lampaMesh.geometry.getAttribute("position").count).toBeGreaterThan(8);

    group.traverse((node) => {
      const item = node as THREE.Mesh;
      item.geometry?.dispose();
      const material = item.material as THREE.Material | THREE.Material[] | undefined;
      if (Array.isArray(material)) material.forEach((entry) => entry.dispose());
      else material?.dispose();
    });
  });

  it("a radiátor a fal alatt, a szaniter a padlón áll", () => {
    const falon = lerakGepeszet(sampleModel(), { eszkoz: RADIATOR, x: 2500, y: 200, id: "rad" });
    const padlon = lerakGepeszet(falon, { eszkoz: SZANITER, x: 2000, y: 1500, id: "wc" });
    const group = new THREE.Group();
    addGepeszetTestek(group, padlon);
    const radiator = group.getObjectByName("gepeszet-rad") as THREE.Mesh;
    const wc = group.getObjectByName("gepeszet-wc") as THREE.Mesh;
    expect(radiator.userData.hely).toBe("fal-alatt");
    expect(radiator.position.y).toBeCloseTo(600 / 2, 5);
    expect(wc.userData.hely).toBe("padlo");
    expect(padlon.szerelvenyek?.find((item) => item.id === "wc")?.wallId).toBeUndefined();
    expect(wc.position.y).toBeCloseTo(400 / 2, 5);

    const faliWc = lerakGepeszet(sampleModel(), { eszkoz: SZANITER, x: 2500, y: 200, id: "fali" });
    const masik = new THREE.Group();
    addGepeszetTestek(masik, faliWc);
    const fali = masik.getObjectByName("gepeszet-fali") as THREE.Mesh;
    expect(faliWc.szerelvenyek?.[0].wallId).toBe("w1");
    expect(fali.userData.hely).toBe("padlo");
    expect(fali.position.y).toBeCloseTo(400 / 2, 5);

    group.traverse((node) => {
      const item = node as THREE.Mesh;
      item.geometry?.dispose();
      const material = item.material as THREE.Material | undefined;
      material?.dispose();
    });
    masik.traverse((node) => {
      const item = node as THREE.Mesh;
      item.geometry?.dispose();
      const material = item.material as THREE.Material | undefined;
      material?.dispose();
    });
  });

  it("a padlón álló szerelvény a helyiségben marad", () => {
    const lerakott = lerakGepeszet(sampleModel(), { eszkoz: SZANITER, x: 2000, y: 1500, id: "wc" });
    const room = detectRooms(lerakott)[0];
    const mozgatott = mozgatSzerelvenyLista(lerakott, lerakott.szerelvenyek ?? [], ["wc"], 5000, 0)[0];
    expect(pointInPolygon(mozgatott.x, mozgatott.y, room.polygon)).toBe(true);
    expect(mozgatott.x).toBeGreaterThan(2000);
  });

  it("a quantityLines egy sorral nő, a 35,91 m² és a 900×2100 ajtó marad, a lap 1:50", () => {
    const minta = sampleModel();
    const nevek = { 77: "Radiátor" };
    const elotte = buildingDocument(minta, {}, eszkozSorok(quantities(minta, {}, nevek))).quantityLines;
    const egy = lerakGepeszet(minta, { eszkoz: RADIATOR, x: 2500, y: 200, id: "rad" });
    const sorok = eszkozSorok(quantities(egy, {}, nevek));
    const doc = buildingDocument(egy, {}, sorok);
    expect(doc.quantityLines).toHaveLength(elotte.length + 1);
    expect(doc.model.schemaVersion).toBe(1);
    const darab = doc.quantityLines.find((line) => line.unit === "db" && line.eszkozId === 77);
    expect(darab).toMatchObject({ discipline: "GEPESZET", quantity: 1, label: "Radiátor", unit: "db" });
    expect(darab?.discipline).not.toBe("SZARAZEPITES");
    expect(szakagMennyiseg(bimKimutatas(egy), "FALAZAT", "m2")).toBe(35.91);
    expect(egy.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);

    const ketto = lerakGepeszet(egy, { eszkoz: RADIATOR, x: 2000, y: 1500, id: "rad2" });
    const ossze = buildingDocument(ketto, {}, eszkozSorok(quantities(ketto, {}, nevek))).quantityLines;
    expect(ossze).toHaveLength(elotte.length + 1);
    expect(ossze.find((line) => line.eszkozId === 77)).toMatchObject({ quantity: 2, label: "Radiátor", unit: "db" });

    const svg = lapSvg({ szintNev: "Földszint", model: minta, kotak: true });
    expect(svg.match(/Méretarány 1:50/g)).toHaveLength(1);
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

    const nyers = JSON.parse(JSON.stringify(minta)) as { schemaVersion: number; szerelvenyek?: unknown };
    delete nyers.szerelvenyek;
    const regi = parseBuildingModel(nyers);
    expect(regi.ok).toBe(true);
    if (regi.ok) {
      expect(regi.model.schemaVersion).toBe(1);
      expect(regi.model.szerelvenyek).toBeUndefined();
    }
  });
});
