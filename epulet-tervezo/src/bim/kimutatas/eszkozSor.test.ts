import { describe, expect, it } from "vitest";
import { irHelyisegMezo } from "../felulet";
import { setaDupla } from "../seta/seta";
import { buildingDocument } from "../../model/io";
import { round2 } from "../../model/geometry";
import { addElectrical, addNode, addOpening, addRoute, addWall, emptyModel, setFodemRetegek, withRoofs } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, QuantityLine, WallDraft } from "../../model/types";
import { lapMennyisegSorok, lapSvg } from "../../ui/lap";
import { fodemRetegSor, type FodemReteg } from "../fodem";
import { bimKimutatas, eszkozSorok, helyisegOsszesito } from "./kimutatas";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

const BURKOLAT = "Tölgy svédpadló";
const ALJAZAT = "Aljzatbeton";
const FESTEK = "Fehér diszperziós festék";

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

function reteg(id: string, eszkozId: number, nev: string, vastagsagMm: number, szerep: string): FodemReteg {
  const kesz = fodemRetegSor({ id, eszkozId, nev, vastagsagMm, szerep });
  if (!kesz) throw new Error(id);
  return kesz.reteg;
}

function attributumok(source: string): Record<string, string> {
  const out: Record<string, string> = {};
  for (const match of source.matchAll(/([\w:-]+)="([^"]*)"/g)) out[match[1]] = match[2];
  return out;
}

function vonalak(svg: string, pred: (attrs: Record<string, string>) => boolean) {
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

describe("eszköz szerinti mennyiség", () => {
  it("a minta: Falazat 35,91, egy Ajtó 900×2100, egy nyílás, Új fal nélkül, lap 1:50", () => {
    const model = sampleModel();
    const sorok = eszkozSorok(quantities(model));
    expect(sorok.filter((line) => line.discipline === "FALAZAT")).toEqual([
      expect.objectContaining({ label: "Falazat", quantity: 35.91, unit: "m2" }),
    ]);
    expect(sorok.filter((line) => line.discipline === "KONSZIGNACIO")).toEqual([
      expect.objectContaining({ label: "Ajtó 900×2100", quantity: 1, unit: "db" }),
    ]);
    expect(sorok.filter((line) => line.discipline === "NYILASZARO")).toEqual([
      expect.objectContaining({ label: "Ajtó o1", quantity: 1, unit: "db" }),
    ]);
    expect(sorok.some((line) => line.label === "Új fal")).toBe(false);

    const lapSorok = lapMennyisegSorok(bimKimutatas(model));
    expect(lapSorok).toEqual([
      { label: "Falazat", quantity: "35.91", unit: "m²" },
      { label: "Ajtó 900×2100", quantity: "1", unit: "db" },
    ]);
    const svg = lapSvg({
      szintNev: "Földszint",
      model,
      kotak: true,
      datum: "2026-12-15",
      quantityRows: lapSorok,
    });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(svg).not.toContain("Új fal");
    expect(svg).not.toContain('data-lap="2"');
    expect(svg.match(/<svg\b/g)).toHaveLength(1);
    const kota = vonalak(svg, (attrs) => attrs["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) {
      expect(Math.abs(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1) - 80)).toBeLessThanOrEqual(1);
    }
    for (const vonal of fuggoleges) {
      expect(Math.abs(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1) - 60)).toBeLessThanOrEqual(1);
    }

    const tetos = withRoofs(sampleModel(), [{
      id: "t1",
      kind: "LAPOS",
      eszkozId: null,
      roomIds: [],
      pitchPermille: 0,
      eaveMm: 0,
    }]);
    const tetovel = eszkozSorok(quantities(tetos));
    expect(tetovel.find((line) => line.discipline === "FALAZAT")?.quantity).toBe(35.91);
    expect(tetovel.some((line) => line.discipline === "TETO" && line.quantity === 12)).toBe(true);
  });

  it("két helyiség azonos festéke egy sor, a falazat akkor is külön, ha a szám ugyanaz", () => {
    let model = rectangle();
    model = addNode(model, 2000, 0, "n5");
    model = addNode(model, 2000, 3000, "n6");
    model = addWall(model, ["n5", "n6"], { ...MASONRY, id: "w5" });
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(2);
    let festett = model;
    for (const room of rooms) festett = irHelyisegMezo(festett, room, "FALFESTEK", 42);
    const reszletes = quantities(festett, undefined, { 42: FESTEK }).filter((line) => line.discipline === "FESTES");
    expect(new Set(reszletes.map((line) => line.roomName)).size).toBe(2);
    const sorok = eszkozSorok(quantities(festett, undefined, { 42: FESTEK }));
    const festes = sorok.filter((line) => line.discipline === "FESTES");
    expect(festes).toHaveLength(1);
    expect(festes[0]).toMatchObject({
      eszkozId: 42,
      unit: "m2",
      label: FESTEK,
      quantity: round2(reszletes.reduce((sum, line) => sum + line.quantity, 0)),
    });
    expect(sorok.filter((line) => line.discipline === "FALAZAT")).toHaveLength(1);

    const azonosSzam: QuantityLine[] = [
      { discipline: "FALAZAT", roomName: "Helyiség 1", eszkozId: 11, unit: "m2", quantity: 35.91, label: "Falazat w1" },
      { discipline: "FESTES", roomName: "Helyiség 1", eszkozId: 42, unit: "m2", quantity: 20, label: FESTEK },
      { discipline: "FESTES", roomName: "Helyiség 2", eszkozId: 42, unit: "m2", quantity: 15.91, label: FESTEK },
    ];
    const egy = eszkozSorok(azonosSzam);
    expect(egy.filter((line) => line.discipline === "FESTES")).toEqual([
      expect.objectContaining({ eszkozId: 42, quantity: 35.91, unit: "m2" }),
    ]);
    expect(egy.filter((line) => line.discipline === "FALAZAT")).toEqual([
      expect.objectContaining({ eszkozId: 11, quantity: 35.91, label: "Falazat" }),
    ]);
  });

  it("a padlóburkolat és a járófelület egy 12,00 m², az aljzat külön 0,720 m³", () => {
    const model = withDoor();
    const room = detectRooms(model)[0];
    const burkolat = reteg("fr1", 8, BURKOLAT, 8, "burkolat");
    const aljzat = reteg("fr2", 3, ALJAZAT, 60, "rétegrend");
    let next = setFodemRetegek(model, room.id, [aljzat, burkolat]);
    next = irHelyisegMezo(next, room, "PADLOBURKOLAT", 8);
    const sorok = eszkozSorok(quantities(next, undefined, { 8: BURKOLAT, 3: ALJAZAT }));
    const burkolatok = sorok.filter((line) => line.eszkozId === 8 && line.unit === "m2");
    expect(burkolatok).toHaveLength(1);
    expect(burkolatok[0].quantity.toFixed(2)).toBe("12.00");
    expect(burkolatok[0]).toMatchObject({ discipline: "BURKOLAS", label: BURKOLAT });
    const aljzatSor = sorok.find((line) => line.eszkozId === 3);
    expect(aljzatSor).toMatchObject({ discipline: "RETEGRAD", unit: "m3", label: ALJAZAT });
    expect(aljzatSor?.quantity.toFixed(3)).toBe("0.720");
    expect(sorok.some((line) => line.discipline === "SZARAZEPITES")).toBe(false);
  });

  it("két azonos lámpa egy darab sor, két azonos kábel egy méter sor", () => {
    let model = rectangle();
    const room = detectRooms(model)[0];
    model = addElectrical(model, { id: "l1", roomId: room.id, eszkozId: 23, kind: "LAMPA", x: 1000, y: 1000 });
    model = addElectrical(model, { id: "l2", roomId: room.id, eszkozId: 23, kind: "LAMPA", x: 2500, y: 1000 });
    model = addRoute(model, {
      id: "c1",
      eszkozId: 31,
      system: "VILLAMOS",
      points: [{ x: 0, y: 0 }, { x: 2000, y: 0 }],
    });
    model = addRoute(model, {
      id: "c2",
      eszkozId: 31,
      system: "VILLAMOS",
      points: [{ x: 0, y: 500 }, { x: 1500, y: 500 }],
    });
    model = addRoute(model, {
      id: "g1",
      eszkozId: 32,
      system: "VIZ",
      points: [{ x: 0, y: 1000 }, { x: 2000, y: 1000 }],
    });
    model = addRoute(model, {
      id: "g2",
      eszkozId: 32,
      system: "VIZ",
      points: [{ x: 0, y: 1500 }, { x: 1000, y: 1500 }],
    });
    const nevek = { 23: "Mennyezeti lámpa", 31: "NYM-J 3x1,5 kábel", 32: "Rézcső" };
    const sorok = eszkozSorok(quantities(model, undefined, nevek));
    expect(sorok.filter((line) => line.discipline === "VILLAMOS" && line.unit === "db")).toEqual([
      expect.objectContaining({ eszkozId: 23, quantity: 2, unit: "db", label: "Mennyezeti lámpa" }),
    ]);
    expect(sorok.filter((line) => line.discipline === "VILLAMOS" && line.unit === "m")).toEqual([
      expect.objectContaining({ eszkozId: 31, quantity: 3.5, unit: "m", label: "NYM-J 3x1,5 kábel" }),
    ]);
    expect(sorok.filter((line) => line.discipline === "GEPESZET")).toEqual([
      expect.objectContaining({ eszkozId: 32, quantity: 3, unit: "m" }),
    ]);
  });

  it("a kijelölt helyiség összesítője nem növeli a quantityLines hosszát", () => {
    const model = sampleModel();
    const lines = quantities(model);
    const terv = eszkozSorok(lines);
    const nezet = helyisegOsszesito(lines, detectRooms(model)[0].name);
    const doc = buildingDocument(model, {}, terv);
    expect(nezet.length).toBeGreaterThan(0);
    expect(doc.quantityLines).toHaveLength(terv.length);
    expect(doc.quantityLines).toEqual(terv);
    expect(terv.length + nezet.length).toBeGreaterThan(doc.quantityLines.length);
  });

  it("az üres szakág sora rejtve marad, séta után a sorok száma ugyanaz", () => {
    const ures: QuantityLine[] = [
      { discipline: "FALAZAT", roomName: "", eszkozId: null, unit: "m2", quantity: 0, label: "Falazat w1" },
      { discipline: "FESTES", roomName: "Helyiség 1", eszkozId: 42, unit: "m2", quantity: 0, label: FESTEK },
      { discipline: "BURKOLAS", roomName: "Helyiség 1", eszkozId: 8, unit: "m2", quantity: 0, label: BURKOLAT },
      { discipline: "VILLAMOS", roomName: "", eszkozId: 23, unit: "db", quantity: 0, label: "Lámpa" },
      { discipline: "GEPESZET", roomName: "", eszkozId: 32, unit: "m", quantity: 0, label: "Víz nyomvonal" },
      { discipline: "FALAZAT", roomName: "Helyiség 1", eszkozId: null, unit: "m2", quantity: 35.91, label: "Falazat w2" },
    ];
    expect(eszkozSorok(ures).map((line) => line.discipline)).toEqual(["FALAZAT"]);

    const model = sampleModel();
    const elotte = eszkozSorok(quantities(model));
    const room = detectRooms(model)[0];
    setaDupla({ seta: null, tool: "kijeloles" }, model, room, { x: 2000, y: 1500 }, 0);
    expect(eszkozSorok(quantities(model))).toHaveLength(elotte.length);
    expect(eszkozSorok(quantities(model))).toEqual(elotte);
  });
});
