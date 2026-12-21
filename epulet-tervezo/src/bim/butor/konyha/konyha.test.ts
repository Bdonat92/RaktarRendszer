import { describe, expect, it } from "vitest";
import { butorFajtaANevbol } from "../../gepeszet/szerelveny";
import { parseBuildingModel } from "../../../model/io";
import { emptyModel } from "../../../model/mutate";
import { sampleModel } from "../../../model/sample";
import { butorCimke, butorJelenet, butorUjMeret, butorVonalrajz, mozgatButorok, ujButor } from "../../../ui/butor";
import { MENU_SAV } from "../../../ui/menu";
import { BUTOR_DEFAULT_MM, BUTOR_KINDS, createButor, rotate } from "../model/butor";
import { butorMennyisegek } from "../kimutatas";
import { planSymbol } from "../jel";
import { butorHalo } from "../test3d";
import {
  ELSZIVO_ALJA_MM,
  FELSO_ALJA_MM,
  KONYHA_CIMKE,
  KONYHA_DEFAULT_MM,
  KONYHA_FAJTAK,
  MUNKALAP_TETO_MM,
  konyhaHalo,
  konyhaJelol,
} from "./index";

describe("konyhai fajták", () => {
  it("tíz konyhai fajta saját címkével és milliméteres alapmérettel", () => {
    expect(KONYHA_FAJTAK).toEqual([
      "ALSOSZEKRENY",
      "FELSOSZEKRENY",
      "KAMRASZEKRENY",
      "MUNKALAP",
      "MOSOGATO",
      "TUZHELY",
      "SUTO",
      "HUTO",
      "MOSOGATOGEP",
      "PARAELSZIVO",
    ]);
    expect(KONYHA_CIMKE.ALSOSZEKRENY).toBe("Alsó szekrény");
    expect(KONYHA_CIMKE.FELSOSZEKRENY).toBe("Felső szekrény");
    expect(KONYHA_CIMKE.KAMRASZEKRENY).toBe("Álló kamraszekrény");
    expect(KONYHA_CIMKE.MUNKALAP).toBe("Konyhapult");
    expect(KONYHA_CIMKE.MOSOGATO).toBe("Mosogató");
    expect(KONYHA_CIMKE.TUZHELY).toBe("Tűzhely");
    expect(KONYHA_CIMKE.SUTO).toBe("Sütő");
    expect(KONYHA_CIMKE.HUTO).toBe("Hűtő");
    expect(KONYHA_CIMKE.MOSOGATOGEP).toBe("Mosogatógép");
    expect(KONYHA_CIMKE.PARAELSZIVO).toBe("Páraelszívó");
    for (const kind of KONYHA_FAJTAK) {
      const meret = KONYHA_DEFAULT_MM[kind];
      expect(meret.widthMm).toBeGreaterThanOrEqual(50);
      expect(meret.depthMm).toBeGreaterThanOrEqual(50);
      expect(meret.heightMm).toBeGreaterThanOrEqual(50);
    }
  });

  it("a 2D jel nem puszta téglalap, a 3D test nem egyetlen doboz", () => {
    for (const kind of KONYHA_FAJTAK) {
      const meret = KONYHA_DEFAULT_MM[kind];
      const jel = konyhaJelol(kind, meret.widthMm, meret.depthMm);
      expect(jel.length, kind).toBeGreaterThan(4);
      const halo = konyhaHalo(kind, meret.widthMm, meret.depthMm, meret.heightMm);
      expect(halo.indices.length, kind).toBeGreaterThan(36);
      expect(halo.positions.length, kind).toBeGreaterThan(24);
    }
  });

  it("a felső szekrény és a páraelszívó a falon függ, a munkalap a pult magasságán ül", () => {
    const felso = konyhaHalo("FELSOSZEKRENY", 600, 350, 720);
    expect(minY(felso.positions)).toBeCloseTo(FELSO_ALJA_MM / 1000, 5);
    const elszivo = konyhaHalo("PARAELSZIVO", 600, 500, 150);
    expect(minY(elszivo.positions)).toBeCloseTo(ELSZIVO_ALJA_MM / 1000, 5);
    const lap = konyhaHalo("MUNKALAP", 1200, 600, 40);
    expect(maxY(lap.positions)).toBeCloseTo(MUNKALAP_TETO_MM / 1000, 5);
    const also = konyhaHalo("ALSOSZEKRENY", 600, 560, 850);
    expect(minY(also.positions)).toBeCloseTo(0, 5);
    const huto = konyhaHalo("HUTO", 600, 650, 1850);
    expect(minY(huto.positions)).toBeCloseTo(0, 5);
    expect(maxY(huto.positions)).toBeCloseTo(1.85, 5);
  });

  it("a konyhai fajta a modellben lerakható, méretezhető, mozgatható és forgatható", () => {
    for (const kind of KONYHA_FAJTAK) {
      expect(BUTOR_KINDS).toContain(kind);
      const butor = ujButor("k1", kind, 1000, 800, null);
      expect(butor.kind).toBe(kind);
      expect(butor).toMatchObject(BUTOR_DEFAULT_MM[kind]);
      expect(butorCimke(kind)).toBe(KONYHA_CIMKE[kind]);
      const meretezett = butorUjMeret(butor, { widthMm: 720, depthMm: 540, heightMm: 910 });
      expect(meretezett).toMatchObject({ widthMm: 720, depthMm: 540, heightMm: 910, x: 1000, y: 800 });
      const mozgatott = mozgatButorok([meretezett], ["k1"], 50, -20)[0];
      expect(mozgatott).toMatchObject({ x: 1050, y: 780, widthMm: 720 });
      expect(rotate(mozgatott, 90).rotationDeg).toBe(90);
      const created = createButor({ id: "k2", kind, x: 0, y: 0, widthMm: 10, depthMm: 9000, heightMm: 400 });
      expect(created?.widthMm).toBe(50);
      expect(created?.depthMm).toBe(6000);
    }
  });

  it("a Berendezés menü és a névfelismerés a konyhai fajtákat adja", () => {
    const tetelek = MENU_SAV.find((menu) => menu.id === "berendezes")?.tetelek ?? [];
    for (const kind of KONYHA_FAJTAK) {
      expect(tetelek).toContain(KONYHA_CIMKE[kind]);
    }
    expect(butorFajtaANevbol("Alsó konyhaszekrény")).toBe("ALSOSZEKRENY");
    expect(butorFajtaANevbol("Felső szekrény 600")).toBe("FELSOSZEKRENY");
    expect(butorFajtaANevbol("Álló kamraszekrény")).toBe("KAMRASZEKRENY");
    expect(butorFajtaANevbol("Konyhapult")).toBe("MUNKALAP");
    expect(butorFajtaANevbol("Mosogatótálca")).toBe("MOSOGATO");
    expect(butorFajtaANevbol("Beépíthető főzőlap")).toBe("TUZHELY");
    expect(butorFajtaANevbol("Sütő")).toBe("SUTO");
    expect(butorFajtaANevbol("Hűtőszekrény")).toBe("HUTO");
    expect(butorFajtaANevbol("Mosogatógép")).toBe("MOSOGATOGEP");
    expect(butorFajtaANevbol("Páraelszívó")).toBe("PARAELSZIVO");
    expect(butorFajtaANevbol("Kád")).toBe("KAD");
    expect(butorFajtaANevbol("Kézmosó")).toBe("KEZMOSO");
  });

  it("a 2D jel és a 3D nézet a konyhai testet rajzolja, a mennyiség db marad", () => {
    const huto = ujButor("h1", "HUTO", 2000, 1500, null);
    const jel = butorVonalrajz(huto);
    expect(jel.label.text).toBe("Hűtő");
    expect(jel.segments.length).toBeGreaterThan(4);
    expect(planSymbol(huto).segments.length).toBe(jel.segments.length);
    const jelenet = butorJelenet(huto);
    const halo = butorHalo("HUTO", huto.widthMm, huto.depthMm, huto.heightMm);
    expect(jelenet.positions).toEqual(halo.positions);
    expect(jelenet.indices.length).toBeGreaterThan(36);
    const sorok = butorMennyisegek({ butorok: [huto, ujButor("h2", "HUTO", 2600, 1500, null)] });
    expect(sorok).toEqual([
      expect.objectContaining({
        discipline: "BERENDEZES",
        unit: "db",
        quantity: 2,
        label: "Berendezés Hűtő 600×650",
      }),
    ]);
    const lampa = butorHalo("LAMPATEST", 200, 200, 1600);
    expect(lampa.indices).toHaveLength(72);
  });

  it("a konyhai darab a schemaVersion 1 tervben megmarad, a régi terv konyha nélkül betölt", () => {
    const huto = ujButor("h1", "HUTO", 2000, 1500, null);
    const mentett = { ...sampleModel(), butorok: [huto] };
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(mentett)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toEqual([huto]);
  });

  it("a régi terv konyhaelem nélkül, schemaVersion 1-gyel betölt", () => {
    const regi = sampleModel();
    expect(regi.schemaVersion).toBe(1);
    expect(regi.butorok).toBeUndefined();
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(regi)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toBeUndefined();
    const ures = parseBuildingModel(JSON.parse(JSON.stringify(emptyModel("üres"))));
    expect(ures.ok).toBe(true);
    if (!ures.ok) return;
    expect(ures.model.schemaVersion).toBe(1);
  });
});

function minY(positions: readonly number[]): number {
  let min = Infinity;
  for (let i = 1; i < positions.length; i += 3) min = Math.min(min, positions[i]);
  return min;
}

function maxY(positions: readonly number[]): number {
  let max = -Infinity;
  for (let i = 1; i < positions.length; i += 3) max = Math.max(max, positions[i]);
  return max;
}
