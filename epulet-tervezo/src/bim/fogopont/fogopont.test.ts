import { describe, expect, it } from "vitest";
import { BUTOR_MIN_MM, type Butor } from "../butor/model/butor";
import { NYILAS_ATFED, NYILAS_TULNYULIK, huzNyilasSzel } from "../nyilas/elhelyezes";
import { createLepcso } from "../lepcso";
import { createPiller } from "../piller";
import { wallLengthMm } from "../../model/geometry";
import { addNode, addOpening, addWall, emptyModel } from "../../model/mutate";
import type { WallDraft } from "../../model/types";
import { butorSarkok } from "../../ui/butor";
import {
  fogopontok,
  huzButorSarok,
  huzFalVegpont,
  huzLepcsoVeg,
  huzPillerSarok,
  huzPillerSugar,
} from "./fogopont";

const FAL: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 200,
  heightMm: 2700,
  eszkozId: null,
};

function egyenesFal() {
  let model = emptyModel("fogopont");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addWall(model, ["n1", "n2"], { ...FAL, id: "w1" });
  return model;
}

describe("fogópont", () => {
  it("a fal végpontjának eltolása a hosszt növeli, a másik vég koordinátája marad", () => {
    const model = egyenesFal();
    const elotte = model.nodes.find((node) => node.id === "n1");
    const kov = huzFalVegpont(model, "w1", "n2", 6000, 0);
    const wall = kov.walls.find((item) => item.id === "w1");
    expect(wall).toBeTruthy();
    expect(wallLengthMm(kov, wall!)).toBeCloseTo(6000);
    const masik = kov.nodes.find((node) => node.id === wall!.nodeIds[0]);
    expect(masik).toMatchObject({ x: elotte!.x, y: elotte!.y });
    expect(kov.nodes.find((node) => node.id === "n2")).toMatchObject({ x: 6000, y: 0 });
    expect(wall!.thicknessMm).toBe(200);
    expect(kov.schemaVersion).toBe(1);
  });

  it("a bútor sarok 50 mm alá húzva 50 mm-en megáll", () => {
    const butor: Butor = {
      id: "b1",
      kind: "ASZTAL",
      eszkozId: null,
      x: 0,
      y: 0,
      widthMm: 400,
      depthMm: 400,
      heightMm: 750,
      rotationDeg: 90,
    };
    const sarkok = butorSarkok(butor);
    const horgony = sarkok[0];
    const sarok = sarkok[2];
    const pointer = {
      x: horgony.x + (sarok.x - horgony.x) * (10 / 400),
      y: horgony.y + (sarok.y - horgony.y) * (10 / 400),
    };
    const kov = huzButorSarok(butor, 2, pointer.x, pointer.y);
    expect(kov.butor.widthMm).toBe(BUTOR_MIN_MM);
    expect(kov.butor.depthMm).toBe(BUTOR_MIN_MM);
    expect(kov.butor.heightMm).toBe(750);
    const uj = butorSarkok(kov.butor);
    expect(uj[0].x).toBeCloseTo(horgony.x);
    expect(uj[0].y).toBeCloseTo(horgony.y);
    expect(kov.status).toBe("A bútor mérete 50 és 6000 mm között marad.");
  });

  it("a nyílás a fal végén megáll, és nem dob hibát", () => {
    const placed = addOpening(egyenesFal(), {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 1000,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const eredmeny = huzNyilasSzel(placed.model, "o1", "veg", 10000, 0);
    const opening = eredmeny.model.openings.find((item) => item.id === "o1");
    expect(opening).toBeTruthy();
    expect(opening!.offsetMm).toBeCloseTo(1000);
    expect(opening!.offsetMm + opening!.widthMm).toBeCloseTo(4000);
    expect(opening!.heightMm).toBe(2100);
    expect(eredmeny.status).toBe(NYILAS_TULNYULIK);
    expect(eredmeny.model.schemaVersion).toBe(1);
    expect(huzNyilasSzel(placed.model, "o1", "veg", Number.NaN, 0).model).toBe(placed.model);
  });

  it("a nyílás a másik nyílás előtt megáll", () => {
    let model = egyenesFal();
    const elso = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 0,
      widthMm: 1000,
      heightMm: 2100,
      sillMm: 0,
    });
    expect(elso.ok).toBe(true);
    if (!elso.ok) return;
    model = elso.model;
    const masodik = addOpening(model, {
      id: "o2",
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 2500,
      widthMm: 500,
      heightMm: 1500,
      sillMm: 900,
    });
    expect(masodik.ok).toBe(true);
    if (!masodik.ok) return;
    const eredmeny = huzNyilasSzel(masodik.model, "o2", "kezdet", -5000, 0);
    const opening = eredmeny.model.openings.find((item) => item.id === "o2");
    expect(opening!.offsetMm).toBeCloseTo(1000);
    expect(opening!.offsetMm + opening!.widthMm).toBeCloseTo(3000);
    expect(eredmeny.status).toBe(NYILAS_ATFED);
  });

  it("kijelölés nélkül nincs fogópont", () => {
    expect(fogopontok({
      model: egyenesFal(),
      wallIds: [],
      openingIds: [],
      butorok: [],
      butorIds: [],
      lepcok: [],
      lepcsoIds: [],
      pillerek: [],
      pillerIds: [],
    })).toEqual([]);
  });

  it("a lépcső vége a fokszámot a sávban tartja, a másik vég marad", () => {
    const lepcso = createLepcso({ id: "lc", x: 0, y: 0 });
    expect(lepcso).toBeTruthy();
    if (!lepcso) return;
    const modell = { ...emptyModel("lepcso"), lepcok: [lepcso] };
    const kezdet = fogopontok({
      model: modell,
      wallIds: [],
      openingIds: [],
      butorok: [],
      butorIds: [],
      lepcok: [lepcso],
      lepcsoIds: [lepcso.id],
      pillerek: [],
      pillerIds: [],
    }).find((pont) => pont.elem === "lepcso" && pont.veg === "kezdet");
    const veg = fogopontok({
      model: modell,
      wallIds: [],
      openingIds: [],
      butorok: [],
      butorIds: [],
      lepcok: [lepcso],
      lepcsoIds: [lepcso.id],
      pillerek: [],
      pillerIds: [],
    }).find((pont) => pont.elem === "lepcso" && pont.veg === "veg");
    expect(kezdet && veg).toBeTruthy();
    const kov = huzLepcsoVeg(lepcso, "veg", veg!.x, veg!.y + lepcso.runMm);
    expect(kov.lepcso.stepCount).toBe(lepcso.stepCount + 1);
    expect(kov.lepcso.runMm).toBe(lepcso.runMm);
    expect(kov.lepcso.widthMm).toBe(lepcso.widthMm);
    const utana = { ...modell, lepcok: [kov.lepcso] };
    const ujKezdet = fogopontok({
      model: utana,
      wallIds: [],
      openingIds: [],
      butorok: [],
      butorIds: [],
      lepcok: [kov.lepcso],
      lepcsoIds: [kov.lepcso.id],
      pillerek: [],
      pillerIds: [],
    }).find((pont) => pont.elem === "lepcso" && pont.veg === "kezdet");
    expect(ujKezdet!.x).toBeCloseTo(kezdet!.x);
    expect(ujKezdet!.y).toBeCloseTo(kezdet!.y);
    const messze = huzLepcsoVeg(lepcso, "veg", veg!.x, veg!.y + 100000);
    expect(messze.lepcso.stepCount).toBe(30);
    expect(messze.status).toBe("A lépcső fokszáma 3 és 30 között marad.");
  });

  it("a pillér sarka 100 mm-en megáll, a kör sugara is", () => {
    const teglalap = createPiller({ id: "p1", x: 0, y: 0, kind: "TEGLALAP", widthMm: 300, depthMm: 300, heightMm: 2700 });
    expect(teglalap).toBeTruthy();
    if (!teglalap) return;
    const modell = { ...emptyModel("piller"), pillerek: [teglalap] };
    const sarkok = fogopontok({
      model: modell,
      wallIds: [],
      openingIds: [],
      butorok: [],
      butorIds: [],
      lepcok: [],
      lepcsoIds: [],
      pillerek: [teglalap],
      pillerIds: [teglalap.id],
    });
    const horgony = sarkok.find((pont) => pont.elem === "piller" && pont.sarok === 0);
    const sarok = sarkok.find((pont) => pont.elem === "piller" && pont.sarok === 2);
    expect(horgony && sarok).toBeTruthy();
    const pointer = {
      x: horgony!.x + (sarok!.x - horgony!.x) * (10 / 300),
      y: horgony!.y + (sarok!.y - horgony!.y) * (10 / 300),
    };
    const kov = huzPillerSarok(teglalap, 2, pointer.x, pointer.y);
    expect(kov.piller.widthMm).toBe(100);
    expect(kov.piller.depthMm).toBe(100);
    expect(kov.piller.heightMm).toBe(2700);
    const kor = createPiller({ id: "p2", x: 0, y: 0, kind: "KOR", widthMm: 300, heightMm: 2700 });
    expect(kor).toBeTruthy();
    if (!kor) return;
    const szuk = huzPillerSugar(kor, 20, 0);
    expect(szuk.piller.widthMm).toBe(100);
    expect(szuk.piller.depthMm).toBe(100);
    expect(szuk.piller.x).toBe(0);
    expect(szuk.piller.y).toBe(0);
    expect(szuk.status).toBe("A pillér oldala 100 és 1500 mm között marad.");
  });
});
