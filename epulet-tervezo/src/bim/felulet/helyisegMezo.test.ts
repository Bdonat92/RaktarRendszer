import { describe, expect, it } from "vitest";
import { addLevel } from "../szint";
import { assignFinish, innerFaceAreaM2, irHelyisegMezo } from "./felulet";
import { bimKimutatas } from "../kimutatas/kimutatas";
import { addNode, addOpening, addWall, emptyModel } from "../../model/mutate";
import { parseApiDocument, parseBuildingModel } from "../../model/io";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, QuantityLine, Room, WallDraft } from "../../model/types";
import { lapMennyisegSorok, lapSvg } from "../../ui/lap";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "../../ui/tortenet";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

const FALFESTEK = "Fehér diszperziós festék";
const MENNYEZET = "Mennyezetfesték";
const PADLO = "Tölgy svédpadló";
const MASIK_PADLO = "Csempe burkolat";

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

function sumDiscipline(lines: readonly QuantityLine[], discipline: QuantityLine["discipline"]): number {
  return lines.filter((line) => line.discipline === discipline).reduce((sum, line) => sum + line.quantity, 0);
}

const NEVEK = {
  11: "Tégla fal",
  42: FALFESTEK,
  7: MENNYEZET,
  8: PADLO,
  9: MASIK_PADLO,
};

describe("helyiség festéke és burkolata", () => {
  it("üres mező: nincs festés és nincs burkolat sor", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const ures = irHelyisegMezo(model, room, "FALFESTEK", null);
    expect(ures).toBe(model);
    expect(ures.helyisegKiosztas).toBeUndefined();
    const lines = quantities(ures, undefined, NEVEK);
    expect(lines.some((line) => line.discipline === "FESTES" || line.discipline === "BURKOLAS")).toBe(false);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
  });

  it("a falfesték a 4×3 m ajtós falán 8,91 m², a sor neve az eszköz, a falazat külön", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const falazott: BuildingModel = {
      ...model,
      walls: model.walls.map((wall) => (wall.id === "w1" ? { ...wall, eszkozId: 11 } : wall)),
    };
    const festett = assignFinish(falazott, room, { kind: "FAL", wallId: "w1" }, { eszkozId: 42, discipline: "FESTES" });
    const lines = quantities(festett, undefined, NEVEK);
    const festek = lines.filter((line) => line.discipline === "FESTES");
    expect(festek).toEqual([
      expect.objectContaining({
        label: FALFESTEK,
        eszkozId: 42,
        unit: "m2",
        quantity: 8.91,
      }),
    ]);
    expect(cents(innerFaceAreaM2(falazott, room, "w1"))).toBe(810);
    expect(cents(festek[0].quantity)).toBe(891);
    expect(festek[0].quantity).not.toBeCloseTo(8.1, 2);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
    expect(lines.filter((line) => line.discipline === "FALAZAT" && cents(line.quantity) === 891)).toEqual([
      expect.objectContaining({ eszkozId: 11, label: expect.stringContaining("w1") }),
    ]);
    expect(lines.some((line) => line.discipline === "FALAZAT" && (line.eszkozId === 42 || line.label === FALFESTEK))).toBe(false);
  });

  it("a helyiség falfestéke minden falra megy, az ajtós fal sora 8,91 m²", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const festett = irHelyisegMezo(model, room, "FALFESTEK", 42);
    expect(festett.schemaVersion).toBe(1);
    expect(festett.helyisegKiosztas).toEqual([{ roomId: room.id, falFestekId: 42 }]);
    const lines = quantities(festett, undefined, NEVEK);
    const festek = lines.filter((line) => line.discipline === "FESTES");
    expect(festek).toHaveLength(4);
    expect(festek.every((line) => line.label === FALFESTEK && line.eszkozId === 42 && line.unit === "m2")).toBe(true);
    expect(festek.map((line) => cents(line.quantity)).sort((a, b) => a - b)).toEqual([810, 810, 891, 1080]);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
    expect(cents(sumDiscipline(lines, "FESTES"))).toBe(3591);
    expect(lines.some((line) => line.discipline === "FALAZAT" && (line.eszkozId === 42 || line.label === FALFESTEK))).toBe(false);
    expect(lines.some((line) => line.discipline === "FESTES" && line.label.startsWith("Falazat"))).toBe(false);
  });

  it("mennyezetfesték és padlóburkolat 12,00 m², külön sorok", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    let next = irHelyisegMezo(model, room, "MENNYEZETFESTEK", 7);
    next = irHelyisegMezo(next, room, "PADLOBURKOLAT", 8);
    const lines = quantities(next, undefined, NEVEK);
    expect(lines.filter((line) => line.discipline === "FESTES")).toEqual([
      expect.objectContaining({ label: MENNYEZET, eszkozId: 7, unit: "m2", quantity: 12 }),
    ]);
    expect(lines.filter((line) => line.discipline === "BURKOLAS")).toEqual([
      expect.objectContaining({ label: PADLO, eszkozId: 8, unit: "m2", quantity: 12 }),
    ]);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
  });

  it("eszközcsere: a név és az eszkozId cserélődik, a m² marad", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const elso = irHelyisegMezo(model, room, "PADLOBURKOLAT", 8);
    const masodik = irHelyisegMezo(elso, room, "PADLOBURKOLAT", 9);
    const regi = quantities(elso, undefined, NEVEK).find((line) => line.discipline === "BURKOLAS");
    const uj = quantities(masodik, undefined, NEVEK).find((line) => line.discipline === "BURKOLAS");
    expect(regi).toMatchObject({ label: PADLO, eszkozId: 8, quantity: 12, unit: "m2" });
    expect(uj).toMatchObject({ label: MASIK_PADLO, eszkozId: 9, quantity: 12, unit: "m2" });
    expect(uj?.quantity).toBe(regi?.quantity);
    expect(masodik.helyisegKiosztas).toEqual([{ roomId: room.id, padloBurkolatId: 9 }]);
  });

  it("a termék padlóburkolat a mennyiséget a választott tételhez köti, a régi terv termékmező nélkül tölt", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const burkolt = irHelyisegMezo(model, room, "PADLOBURKOLAT", -4626);
    const nevek = { [-4626]: "MARAZZI TREVERKLOOK HONEY burkolat" };
    const sor = quantities(burkolt, undefined, nevek).find((line) => line.discipline === "BURKOLAS");
    expect(sor).toMatchObject({
      label: "MARAZZI TREVERKLOOK HONEY burkolat",
      eszkozId: -4626,
      quantity: 12,
      unit: "m2",
    });
    expect(burkolt.helyisegKiosztas).toEqual([{ roomId: room.id, padloBurkolatId: -4626 }]);
    expect(burkolt.schemaVersion).toBe(1);
    const vissza = parseBuildingModel(JSON.parse(JSON.stringify(burkolt)));
    expect(vissza.ok).toBe(true);
    if (!vissza.ok) return;
    expect(vissza.model.schemaVersion).toBe(1);
    expect(vissza.model.helyisegKiosztas).toEqual([{ roomId: room.id, padloBurkolatId: -4626 }]);

    const regi = parseBuildingModel({
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: model.nodes,
      walls: model.walls,
      openings: model.openings,
      surfaces: [],
      electrical: [],
      routes: [],
    });
    expect(regi.ok).toBe(true);
    if (!regi.ok) return;
    expect(regi.model.schemaVersion).toBe(1);
    expect(regi.model.helyisegKiosztas).toBeUndefined();
  });

  it("a nulla festés sor rejtve marad, a padló 12 m² megmarad", () => {
    const model = withDoor();
    const room = onlyRoom({
      ...model,
      walls: model.walls.map((wall) => ({ ...wall, heightMm: 0 })),
    });
    const lapos: BuildingModel = {
      ...model,
      walls: model.walls.map((wall) => ({ ...wall, heightMm: 0 })),
    };
    let next = irHelyisegMezo(lapos, room, "FALFESTEK", 42);
    next = irHelyisegMezo(next, room, "PADLOBURKOLAT", 8);
    const lines = quantities(next, undefined, NEVEK);
    expect(lines.some((line) => line.discipline === "FESTES")).toBe(false);
    expect(lines.find((line) => line.discipline === "BURKOLAS")).toMatchObject({
      label: PADLO,
      eszkozId: 8,
      quantity: 12,
    });
  });

  it("a lap Padló és Fal cellája az eszköz neve, üresen üres", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const ures = lapSvg({ szintNev: "Földszint", model, kotak: true, eszkozok: [{ id: 42, name: FALFESTEK }, { id: 8, name: PADLO }] });
    expect(jegyzekCellak(ures, "padlo")).toEqual([]);
    expect(jegyzekCellak(ures, "fal")).toEqual([]);

    let festett = irHelyisegMezo(model, room, "FALFESTEK", 42);
    festett = irHelyisegMezo(festett, room, "PADLOBURKOLAT", 8);
    const svg = lapSvg({
      szintNev: "Földszint",
      model: festett,
      kotak: true,
      eszkozok: [
        { id: 42, name: FALFESTEK },
        { id: 8, name: PADLO },
      ],
    });
    expect(jegyzekCellak(svg, "padlo")).toEqual([PADLO]);
    expect(jegyzekCellak(svg, "fal")).toEqual([FALFESTEK]);
    expect(jegyzekCellak(svg, "terulet")).toEqual(["12.00"]);
  });

  it("a minta lapja 1:50, 80 mm, 60 mm, Falazat 35,91 és egy ajtó, Új fal és második oldal nélkül", () => {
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
    expect(svg).not.toContain('data-lap="2"');
    expect(svg.match(/<svg\b/g)).toHaveLength(1);
    const kota = vonalak(svg, (attrs) => attrs["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);
    expect(cents(sumDiscipline(quantities(sampleModel()), "FALAZAT"))).toBe(3591);
  });

  it("régi modell a három mező nélkül betölt", () => {
    const minta = withDoor();
    const torzs: Record<string, unknown> = { ...minta };
    delete torzs.helyisegKiosztas;
    const parsed = parseApiDocument(torzs);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.helyisegKiosztas).toBeUndefined();
    expect(parsed.model.walls).toHaveLength(4);

    const csupasz = parseApiDocument({
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: minta.nodes,
      walls: minta.walls,
      openings: minta.openings,
    });
    expect(csupasz.ok).toBe(true);
    if (!csupasz.ok) return;
    expect(csupasz.model.schemaVersion).toBe(1);
    expect(csupasz.model.helyisegKiosztas).toBeUndefined();
    expect(csupasz.model.surfaces).toEqual([]);
    expect(quantities(csupasz.model).some((line) => line.discipline === "FESTES" || line.discipline === "BURKOLAS")).toBe(false);

    const rossz = parseBuildingModel({ ...minta, helyisegKiosztas: "rossz" });
    expect(rossz.ok).toBe(true);
    if (!rossz.ok) return;
    expect(rossz.model.schemaVersion).toBe(1);
    expect(rossz.model.helyisegKiosztas).toBeUndefined();
    expect(rossz.model.walls).toHaveLength(minta.walls.length);

    const room = onlyRoom(minta);
    const mentett = irHelyisegMezo(minta, room, "MENNYEZETFESTEK", 7);
    const vissza = parseBuildingModel(JSON.parse(JSON.stringify(mentett)));
    expect(vissza.ok).toBe(true);
    if (!vissza.ok) return;
    expect(vissza.model.schemaVersion).toBe(1);
    expect(vissza.model.helyisegKiosztas).toEqual([{ roomId: room.id, mennyezetFestekId: 7 }]);
    const mozgatott = addNode(mentett, 500, 500, "n9");
    expect(mozgatott.helyisegKiosztas).toEqual(mentett.helyisegKiosztas);
    expect(mozgatott.schemaVersion).toBe(1);
  });

  it("egy mező írása egy visszavonási lépés, a két szinttel és a helyiségnévvel", () => {
    const model = withDoor();
    const room = onlyRoom(model);
    const alap = addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
    const festett = irHelyisegMezo(model, room, "PADLOBURKOLAT", 8);
    const utana = {
      szintek: alap.szintek.map((szint) => (szint.name === "Földszint" ? { ...szint, model: festett } : szint)),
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
    expect(vissza.jelen?.epulet.szintek[0].model.helyisegKiosztas).toBeUndefined();
    expect(vissza.jelen?.epulet.szintek[1].model.walls).toEqual([]);
    expect(quantities(tortenet.jelen?.epulet.szintek[0].model ?? model, nevek, NEVEK).find((line) => line.discipline === "BURKOLAS")).toMatchObject({
      label: PADLO,
      eszkozId: 8,
      quantity: 12,
      roomName: "Konyha",
    });
  });
});

function jegyzekCellak(svg: string, oszlop: string): string[] {
  const blokk = svg.match(/<g\b[^>]*data-szerep="helyisegjegyzek"[\s\S]*?<\/g>/)?.[0] ?? "";
  const out: string[] = [];
  for (const match of blokk.matchAll(/<text\b([^>]*)>([^<]*)<\/text>/g)) {
    const attrs = attributumok(match[1]);
    if (attrs["data-szerep"] === "jegyzek-cella" && attrs["data-oszlop"] === oszlop) out.push(match[2]);
  }
  return out;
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

function szakaszHossz(vonal: { x1: number; y1: number; x2: number; y2: number }): number {
  return Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
}
