import { describe, expect, it } from "vitest";
import {
  PILLER_ALAP_MM,
  PILLER_KINDS,
  PILLER_MAGASSAG_MAX_MM,
  PILLER_MAGASSAG_MIN_MM,
  PILLER_OLDAL_MAX_MM,
  PILLER_OLDAL_MIN_MM,
  createPiller,
  isPiller,
  pillerMennyiseg,
  pillerOsszes,
  type Piller,
  type PillerKind,
} from "./index";

function alap(over: Partial<Piller> & { id?: string } = {}): Piller {
  return {
    id: "p1",
    x: 0,
    y: 0,
    widthMm: PILLER_ALAP_MM.widthMm,
    depthMm: PILLER_ALAP_MM.depthMm,
    heightMm: PILLER_ALAP_MM.heightMm,
    rotationDeg: 0,
    kind: "TEGLALAP",
    ...over,
  };
}

describe("createPiller", () => {
  it("alapból 300×300×2700 téglalap, origóban, 0 fokkal", () => {
    expect(PILLER_KINDS).toEqual(["TEGLALAP", "KOR"]);
    expect(PILLER_ALAP_MM).toEqual({ widthMm: 300, depthMm: 300, heightMm: 2700 });
    const piller = createPiller({ id: "p1", x: 10, y: 20 });
    expect(piller).toEqual({
      id: "p1",
      x: 10,
      y: 20,
      widthMm: 300,
      depthMm: 300,
      heightMm: 2700,
      rotationDeg: 0,
      kind: "TEGLALAP",
    });
  });

  it("oldalt és magasságot a sávba szorítja, a hely és a szög megmarad", () => {
    expect(PILLER_OLDAL_MIN_MM).toBe(100);
    expect(PILLER_OLDAL_MAX_MM).toBe(1500);
    expect(PILLER_MAGASSAG_MIN_MM).toBe(200);
    expect(PILLER_MAGASSAG_MAX_MM).toBe(12000);
    const draft = { id: "p2", x: 4, y: 5, widthMm: 50, depthMm: 2000, heightMm: 100, rotationDeg: 33 };
    const piller = createPiller(draft);
    expect(piller).toEqual({
      id: "p2",
      x: 4,
      y: 5,
      widthMm: 100,
      depthMm: 1500,
      heightMm: 200,
      rotationDeg: 33,
      kind: "TEGLALAP",
    });
    expect(draft.widthMm).toBe(50);
  });

  it("a határokat megtartja", () => {
    expect(
      createPiller({
        id: "hatar",
        x: 0,
        y: 0,
        widthMm: 100,
        depthMm: 1500,
        heightMm: 200,
      }),
    ).toMatchObject({ widthMm: 100, depthMm: 1500, heightMm: 200 });
    expect(
      createPiller({
        id: "hatar2",
        x: 0,
        y: 0,
        widthMm: 1500,
        depthMm: 100,
        heightMm: 12000,
      }),
    ).toMatchObject({ widthMm: 1500, depthMm: 100, heightMm: 12000 });
  });

  it("téglalapnál a két oldal külön marad", () => {
    expect(createPiller({ id: "t", x: 1, y: 2, widthMm: 400, depthMm: 250, heightMm: 3000 })).toMatchObject({
      kind: "TEGLALAP",
      widthMm: 400,
      depthMm: 250,
      heightMm: 3000,
    });
  });

  it("körnél a widthMm az átmérő, a depthMm ugyanaz lesz", () => {
    const piller = createPiller({
      id: "k",
      x: 1,
      y: 2,
      kind: "KOR",
      widthMm: 500,
      depthMm: 800,
      heightMm: 3000,
      rotationDeg: 15,
    });
    expect(piller).toEqual({
      id: "k",
      x: 1,
      y: 2,
      widthMm: 500,
      depthMm: 500,
      heightMm: 3000,
      rotationDeg: 15,
      kind: "KOR",
    });
    expect(piller?.widthMm).toBe(piller?.depthMm);
  });

  it("körnél a hiányzó átmérő a depthMm, különben 300", () => {
    expect(createPiller({ id: "k1", x: 0, y: 0, kind: "KOR", depthMm: 400 })?.widthMm).toBe(400);
    expect(createPiller({ id: "k1", x: 0, y: 0, kind: "KOR", depthMm: 400 })?.depthMm).toBe(400);
    const alapKor = createPiller({ id: "k0", x: 0, y: 0, kind: "KOR" });
    expect(alapKor).toMatchObject({ widthMm: 300, depthMm: 300, heightMm: 2700, kind: "KOR" });
  });

  it("a körátmérőt és a túl magas oszlopot is szorítja", () => {
    expect(createPiller({ id: "k", x: 0, y: 0, kind: "KOR", widthMm: 80, heightMm: 20000 })).toMatchObject({
      widthMm: 100,
      depthMm: 100,
      heightMm: 12000,
      kind: "KOR",
    });
    expect(createPiller({ id: "k", x: 0, y: 0, kind: "KOR", widthMm: 1600 })).toMatchObject({
      widthMm: 1500,
      depthMm: 1500,
    });
  });

  it("hibás id, fajta vagy nem véges szám nélkül nincs pillér", () => {
    expect(createPiller({ id: "  ", x: 0, y: 0 })).toBeNull();
    expect(createPiller({ id: "p", x: Number.NaN, y: 0 })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: Number.POSITIVE_INFINITY })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: 0, kind: "GERENDA" as PillerKind })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: 0, widthMm: Number.NaN })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: 0, heightMm: Number.NaN })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: 0, rotationDeg: Number.NaN })).toBeNull();
    expect(createPiller({ id: "p", x: 0, y: 0, kind: "KOR", widthMm: Number.NaN, depthMm: 400 })).toBeNull();
  });
});

describe("pillerMennyiseg", () => {
  it("téglalap alapterülete és térfogata 3 tizedes szám", () => {
    const mennyiseg = pillerMennyiseg(alap());
    expect(mennyiseg).toEqual({
      db: 1,
      footprintM2: 0.09,
      volumeM3: 0.243,
      label: "Pillér 300×300",
    });
    expect(typeof mennyiseg.footprintM2).toBe("number");
    expect(typeof mennyiseg.volumeM3).toBe("number");
  });

  it("a téglalap alapterülete szélesség × mélység, a hely és a szög nem számít", () => {
    const piller = alap({ id: "sz", x: 9000, y: -20, widthMm: 1000, depthMm: 400, heightMm: 3000, rotationDeg: 90 });
    expect(pillerMennyiseg(piller)).toEqual({
      db: 1,
      footprintM2: 0.4,
      volumeM3: 1.2,
      label: "Pillér 1000×400",
    });
  });

  it("a térfogat a már kerekített alapterületből számol", () => {
    const mennyiseg = pillerMennyiseg(alap({ widthMm: 100, depthMm: 336, heightMm: 250 }));
    expect(mennyiseg.footprintM2).toBe(0.034);
    expect(mennyiseg.volumeM3).toBe(0.009);
    expect(mennyiseg.label).toBe("Pillér 100×336");
  });

  it("kör alapterülete az átmérőből, a címke Ø", () => {
    const kor = createPiller({ id: "k", x: 0, y: 0, kind: "KOR", widthMm: 300, heightMm: 2700 });
    expect(kor).not.toBeNull();
    const mennyiseg = pillerMennyiseg(kor!);
    expect(mennyiseg.db).toBe(1);
    expect(mennyiseg.footprintM2).toBe(0.071);
    expect(mennyiseg.volumeM3).toBe(0.192);
    expect(mennyiseg.label).toBe("Pillér Ø300");
    expect(typeof mennyiseg.footprintM2).toBe("number");
    expect(typeof mennyiseg.volumeM3).toBe("number");
  });

  it("a kör a widthMm átmérőt használja", () => {
    const mennyiseg = pillerMennyiseg(alap({ kind: "KOR", widthMm: 400, depthMm: 400, heightMm: 1000 }));
    expect(mennyiseg.footprintM2).toBe(0.126);
    expect(mennyiseg.volumeM3).toBe(0.126);
    expect(mennyiseg.label).toBe("Pillér Ø400");
  });
});

describe("pillerOsszes", () => {
  it("két pillér térfogatát adja össze", () => {
    const teglalap = createPiller({ id: "t", x: 0, y: 0 });
    const kor = createPiller({ id: "k", x: 1, y: 1, kind: "KOR", widthMm: 300 });
    expect(teglalap && kor && isPiller(teglalap) && isPiller(kor)).toBe(true);
    expect(pillerOsszes([teglalap, kor])).toEqual({ db: 2, volumeM3: 0.435 });
  });

  it("a hibás elemet kihagyja", () => {
    const jo = alap();
    const masik = alap({ id: "p2", widthMm: 400, depthMm: 400, heightMm: 2700 });
    const rosszKor = alap({ id: "rossz", kind: "KOR", widthMm: 300, depthMm: 400 });
    const savonKivul = alap({ id: "sav", widthMm: 99 });
    const lista = [
      null,
      undefined,
      "p",
      {},
      jo,
      { ...jo, kind: "GERENDA" },
      { ...jo, heightMm: Number.NaN },
      { ...jo, id: "  " },
      rosszKor,
      savonKivul,
      alap({ id: "magas", heightMm: 12001 }),
      masik,
    ];
    const egy = pillerMennyiseg(jo).volumeM3;
    const ketto = pillerMennyiseg(masik).volumeM3;
    expect(pillerOsszes(lista)).toEqual({ db: 2, volumeM3: Math.round((egy + ketto) * 1000) / 1000 });
    expect(isPiller(rosszKor)).toBe(false);
    expect(isPiller(savonKivul)).toBe(false);
  });

  it("üres és hiányzó lista nulla", () => {
    expect(pillerOsszes([])).toEqual({ db: 0, volumeM3: 0 });
    expect(pillerOsszes(null)).toEqual({ db: 0, volumeM3: 0 });
    expect(pillerOsszes([null, { kind: "TEGLALAP" }])).toEqual({ db: 0, volumeM3: 0 });
  });

  it("a határon lévő pillér beleszámít", () => {
    const hatar = createPiller({ id: "h", x: 0, y: 0, widthMm: 100, depthMm: 100, heightMm: 200 });
    expect(hatar && isPiller(hatar)).toBe(true);
    expect(pillerOsszes([hatar])).toEqual({ db: 1, volumeM3: 0.002 });
  });
});
