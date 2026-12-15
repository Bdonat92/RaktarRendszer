import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { tengelyLerak } from "../bim/tengely";
import { pointInPolygon, wallFootprints } from "../model/geometry";
import { addNode, emptyModel } from "../model/mutate";
import { detectRooms } from "../model/rooms";
import { sampleModel } from "../model/sample";
import type { BuildingModel } from "../model/types";
import { lapSvg } from "./lap";
import { helyisegBelyegSorok } from "./helyisegBelyeg";
import { falKetPontbol } from "./katalogusFa";
import { escapeMuvelet } from "./menu";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "./tortenet";
import {
  duplaVisszavon,
  falCelPont,
  falCsomopont,
  falLancBefejez,
  falLancIndit,
  falLancKattintas,
  falMagassagMm,
  type FalLanc,
  type FalPont,
} from "./falLanc";

const TEGEL = {
  id: 7,
  name: "Tégla fal",
  category: "Gipszkartonszerelés / Falazat",
  tipus: "",
  vastagsagMm: 300,
  szerep: "FAL" as const,
};

const SAROK: FalPont[] = [
  { x: 0, y: 0, nodeId: null },
  { x: 4000, y: 0, nodeId: null },
  { x: 4000, y: 3000, nodeId: null },
  { x: 0, y: 3000, nodeId: null },
  { x: 20, y: 10, nodeId: null },
];

function epit(magassag = 2700) {
  let model = emptyModel();
  let lanc: FalLanc | null = null;
  const elotte: BuildingModel[] = [];
  for (const pont of SAROK) {
    const cel = falCelPont(model, pont.x, pont.y, lanc, false);
    if (!lanc) {
      lanc = falLancIndit(cel);
      continue;
    }
    const kov = falLancKattintas(lanc, cel);
    expect(kov.szakasz).not.toBeNull();
    if (!kov.szakasz) return { model, lanc, elotte };
    const next = falKetPontbol(model, kov.szakasz.a, kov.szakasz.b, TEGEL, magassag);
    expect(next).not.toBe(model);
    elotte.push(model);
    model = next;
    lanc = kov.lanc
      ? {
          ...kov.lanc,
          kezdo: falCsomopont(model, kov.lanc.kezdo),
          utolso: falCsomopont(model, kov.lanc.utolso),
        }
      : null;
  }
  return { model, lanc, elotte };
}

describe("fal lánc", () => {
  it("négy kattintás és a kezdőpont zárása: négy fal, egy helyiség, 12.00 m²", () => {
    const { model, lanc } = epit();
    expect(lanc).toBeNull();
    expect(model.walls).toHaveLength(4);
    expect(model.walls.every((wall) => wall.eszkozId === TEGEL.id && wall.thicknessMm === 300 && wall.heightMm === 2700)).toBe(true);
    for (let i = 0; i < 4; i += 1) {
      const fal = model.walls[i];
      const szomszed = model.walls[(i + 1) % 4];
      expect(fal.nodeIds[fal.nodeIds.length - 1]).toBe(szomszed.nodeIds[0]);
      expect(fal.nodeIds[0]).not.toBe(fal.nodeIds[fal.nodeIds.length - 1]);
    }
    const szobak = detectRooms(model);
    expect(szobak).toHaveLength(1);
    expect(szobak[0].areaM2).toBeCloseTo(12, 2);
    expect(helyisegBelyegSorok(szobak[0].name, szobak[0].areaM2, 2700)).toEqual([
      "Helyiség 1",
      "12.00 m²",
      "2700 mm",
    ]);
    const footprints = wallFootprints(model);
    const fed = (x: number, y: number) => footprints.some((item) => pointInPolygon(x, y, item.polygon));
    expect(fed(-140, -10)).toBe(true);
    expect(fed(-10, -140)).toBe(true);
  });

  it("a visszavonás az utolsó szakaszt veszi le, a helyiség kinyílik", () => {
    const { model, elotte } = epit();
    const emelet = emptyModel("Emelet");
    const nevek = { r1: "Szoba" };
    const epulet = (fold: BuildingModel) => ({
      szintek: [
        { id: "sz1", name: "Földszint", model: fold },
        { id: "sz2", name: "Emelet", model: emelet },
      ],
    });
    type Pillanat = ReturnType<typeof kozosPillanat<ReturnType<typeof epulet>>>;
    let tortenet = lepes(uresTortenet<Pillanat>(), kozosPillanat(epulet(elotte[0]), nevek));
    for (let i = 1; i < elotte.length; i += 1) tortenet = lepes(tortenet, kozosPillanat(epulet(elotte[i]), nevek));
    tortenet = lepes(tortenet, kozosPillanat(epulet(model), nevek));
    expect(tortenet.mult.length).toBe(elotte.length);
    const vissza = visszavon(tortenet);
    expect(vissza.jelen).not.toBeNull();
    if (!vissza.jelen) return;
    const fold = vissza.jelen.epulet.szintek[0].model;
    expect(fold.walls).toHaveLength(3);
    expect(detectRooms(fold)).toHaveLength(0);
    expect(vissza.jelen.roomNames).toEqual({ r1: "Szoba" });
    expect(vissza.jelen.epulet.szintek[1].model.walls).toEqual([]);
    expect(vissza.jelen.epulet.szintek).toHaveLength(2);
  });

  it("nulla hosszú szakasz nincs, eszköz nélkül nincs néma vonal", () => {
    const indul = falLancIndit({ x: 0, y: 0, nodeId: null });
    expect(falLancKattintas(indul, falCelPont(emptyModel(), 20, 10, indul, false)).szakasz).toBeNull();
    expect(falLancKattintas(indul, { x: 0, y: 0, nodeId: null }).szakasz).toBeNull();
    expect(falLancBefejez()).toEqual({ szakasz: null, lanc: null, zart: false });
    const model = emptyModel();
    expect(falKetPontbol(model, { x: 0, y: 0 }, { x: 4000, y: 0 }, null)).toBe(model);
    expect(model.walls).toHaveLength(0);
  });

  it("a derékszög bekapcsolt, a Shift egy szakaszra feloldja", () => {
    const lanc = falLancIndit({ x: 0, y: 0, nodeId: null });
    expect(falCelPont(emptyModel(), 3800, 900, lanc, false)).toMatchObject({ x: 3800, y: 0 });
    expect(falCelPont(emptyModel(), 3800, 900, lanc, true)).toMatchObject({ x: 3800, y: 900 });
  });

  it("csomópontra, tengelyre és a saját kezdőpontra fog", () => {
    const csomopont = addNode(emptyModel(), 4000, 3000, "n9");
    const lanc = falLancIndit({ x: 0, y: 0, nodeId: "n1" });
    expect(falCelPont(csomopont, 4080, 2920, lanc, false)).toEqual({ x: 4000, y: 3000, nodeId: "n9" });

    const tengely = tengelyLerak(emptyModel(), { x: 4000, y: 0 }, false, "t1");
    const nyitott = { kezdo: { x: 0, y: 0, nodeId: "n1" }, utolso: { x: 0, y: 0, nodeId: "n1" }, szakasz: false };
    expect(falCelPont(tengely, 4120, 800, nyitott, true)).toMatchObject({ x: 4000, y: 800 });

    const vissza = {
      kezdo: { x: 0, y: 0, nodeId: "n1" },
      utolso: { x: 0, y: 3000, nodeId: "n4" },
      szakasz: true,
    };
    const zaro = falCelPont(emptyModel(), 40, 30, vissza, false);
    expect(zaro).toMatchObject({ x: 0, y: 0, nodeId: "n1" });
    const lepes = falLancKattintas(vissza, zaro);
    expect(lepes.zart).toBe(true);
    expect(lepes.lanc).toBeNull();
    expect(lepes.szakasz?.a).toEqual(vissza.utolso);
    expect(lepes.szakasz?.b).toEqual(vissza.kezdo);
  });

  it("a magasság a belmagasság, a panel felülírja, a minta fala 2700 mm marad", () => {
    expect(falMagassagMm(3000, "")).toBe(3000);
    expect(falMagassagMm(3000, "  ")).toBe(3000);
    expect(falMagassagMm(2700, "3200")).toBe(3200);
    expect(falMagassagMm(2700, "abc")).toBe(2700);
    const magas = falKetPontbol(emptyModel(), { x: 0, y: 0 }, { x: 1000, y: 0 }, TEGEL, falMagassagMm(3000, ""));
    expect(magas.walls[0]).toMatchObject({ thicknessMm: 300, heightMm: 3000, eszkozId: 7 });
    const minta = sampleModel();
    expect(minta.walls.every((wall) => wall.heightMm === 2700)).toBe(true);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(minta.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    expect(duplaVisszavon(true, 400)).toBe(true);
    expect(duplaVisszavon(true, 700)).toBe(false);
    expect(duplaVisszavon(false, 10)).toBe(false);
    expect(escapeMuvelet(true)).toBe("gumi");
    expect(escapeMuvelet(false)).toBe("menu");
  });

  it("a minta lapja Méretarány 1:50, a 4000 mm 80 mm, a 3000 mm 60 mm", () => {
    const svg = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: true });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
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
