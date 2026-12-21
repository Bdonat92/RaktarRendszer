import { describe, expect, it } from "vitest";
import { butorFajtaANevbol } from "../gepeszet/szerelveny";
import { groupDevices } from "../katalogus";
import { parseBuildingModel } from "../../model/io";
import { emptyModel } from "../../model/mutate";
import { sampleModel } from "../../model/sample";
import { butorCimke, butorJelenet, butorUjMeret, butorVonalrajz, ujButor } from "../../ui/butor";
import { BUTOR_DEFAULT_MM, BUTOR_KINDS, createButor, type ButorKind } from "./model/butor";
import { planSymbol } from "./jel";
import { butorHalo } from "./test3d";
import { butorMennyisegek } from "./kimutatas";

const UJ_FAJTAK = [
  "KAD",
  "SAROKKAD",
  "FALIWC",
  "ALLOWC",
  "ZUHANYZO",
  "FURDOBUTOR",
  "KEZMOSO",
  "DUPLAKEZMOSO",
  "CSAP",
] as const satisfies readonly ButorKind[];

const CIMKE: Record<(typeof UJ_FAJTAK)[number], string> = {
  KAD: "Kád",
  SAROKKAD: "Sarokkád",
  FALIWC: "Fali WC",
  ALLOWC: "Álló WC",
  ZUHANYZO: "Zuhanyzó",
  FURDOBUTOR: "Fürdőszoba tároló",
  KEZMOSO: "Kézmosó",
  DUPLAKEZMOSO: "Dupla kézmosó",
  CSAP: "Csap",
};

function dobozE(positions: readonly number[], indices: readonly number[]): boolean {
  return indices.length === 36 && positions.length === 24;
}

describe("családi ház berendezés", () => {
  it.each(UJ_FAJTAK)("%s saját alapmérettel jön létre, eszköz nélkül is", (kind) => {
    const butor = ujButor("b1", kind, 100, 200, null);
    expect(butor.kind).toBe(kind);
    expect(butor.eszkozId).toBeNull();
    expect(butor).toMatchObject(BUTOR_DEFAULT_MM[kind]);
    expect(butorCimke(kind)).toBe(CIMKE[kind]);
    expect(BUTOR_KINDS).toContain(kind);
  });

  it.each(UJ_FAJTAK)("%s 2D jele felismerhető, a 3D test nem doboz", (kind) => {
    const butor = ujButor("b1", kind, 0, 0, null);
    const jel = butorVonalrajz(butor);
    expect(jel.label.text).toBe(CIMKE[kind]);
    expect(jel.segments.length).toBeGreaterThan(4);
    expect(planSymbol(butor).segments.length).toBe(jel.segments.length);

    const halo = butorHalo(kind, butor.widthMm, butor.depthMm, butor.heightMm);
    expect(halo.indices.length).toBeGreaterThan(36);
    expect(dobozE(halo.positions, halo.indices)).toBe(false);
    const jelenet = butorJelenet(butor);
    expect(jelenet.positions).toEqual(halo.positions);
    expect(jelenet.indices).toEqual(halo.indices);
  });

  it.each(UJ_FAJTAK)("%s mérete milliméterben állítható", (kind) => {
    const butor = ujButor("b1", kind, 0, 0, null);
    const next = butorUjMeret(butor, { widthMm: 10, depthMm: 9000, heightMm: 640 });
    expect(next.widthMm).toBe(50);
    expect(next.depthMm).toBe(6000);
    expect(next.heightMm).toBe(640);
    const halo = butorHalo(kind, next.widthMm, next.depthMm, next.heightMm);
    expect(halo.indices.length).toBeGreaterThan(0);
  });

  it("a név a kád, a sarokkád, a WC, a zuhanyzó, a tároló, a kézmosó és a csap fajtáját adja", () => {
    expect(butorFajtaANevbol("Kád")).toBe("KAD");
    expect(butorFajtaANevbol("Sarokkád 140")).toBe("SAROKKAD");
    expect(butorFajtaANevbol("Fali WC")).toBe("FALIWC");
    expect(butorFajtaANevbol("Álló WC")).toBe("ALLOWC");
    expect(butorFajtaANevbol("WC")).toBe("ALLOWC");
    expect(butorFajtaANevbol("Zuhanyzó")).toBe("ZUHANYZO");
    expect(butorFajtaANevbol("Fürdőszoba tároló")).toBe("FURDOBUTOR");
    expect(butorFajtaANevbol("Kézmosó")).toBe("KEZMOSO");
    expect(butorFajtaANevbol("Dupla kézmosó")).toBe("DUPLAKEZMOSO");
    expect(butorFajtaANevbol("Csaptelep")).toBe("CSAP");
    expect(butorFajtaANevbol("Ruhásszekrény")).toBe("SZEKRENY");
    expect(butorFajtaANevbol("Ágy")).toBe("AGY");
  });

  it("a katalógus kádat és WC-t a Berendezés ágra teszi, kódból nem seedel", () => {
    const groups = groupDevices([
      { id: 1, nev: "Kád", kategoria: "Szaniter" },
      { id: 2, nev: "Fali WC", kategoria: "Szaniter" },
      { id: 3, nev: "Zuhanyzó", kategoria: "Szaniter" },
      { id: 4, nev: "Vízvezeték", kategoria: "Gépészet / Víz" },
    ]);
    expect(groups.find((group) => group.section === "Berendezés")?.items.map((item) => item.id)).toEqual([1, 2, 3]);
    expect(groups.find((group) => group.section === "Gépészet")?.items.map((item) => item.id)).toEqual([4]);
  });

  it("a mennyiség db, BERENDEZES, a választott tétel eszkozId-je megmarad", () => {
    const kad = ujButor("k1", "KAD", 0, 0, 42);
    const sorok = butorMennyisegek({ butorok: [kad] });
    expect(sorok).toEqual([
      expect.objectContaining({
        discipline: "BERENDEZES",
        unit: "db",
        quantity: 1,
        eszkozId: 42,
        label: "Berendezés Kád 1700×750",
      }),
    ]);
  });

  it("a régi terv az új fajták nélkül betölt, schemaVersion 1 marad", () => {
    const regi = sampleModel();
    expect(regi.schemaVersion).toBe(1);
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(regi)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toBeUndefined();

    const agy = createButor({ id: "agy1", kind: "AGY", x: 500, y: 800, eszkozId: null });
    expect(agy).not.toBeNull();
    if (!agy) return;
    const regiButorral = parseBuildingModel(JSON.parse(JSON.stringify({ ...emptyModel("szoba"), butorok: [agy] })));
    expect(regiButorral.ok).toBe(true);
    if (!regiButorral.ok) return;
    expect(regiButorral.model.schemaVersion).toBe(1);
    expect(regiButorral.model.butorok).toEqual([agy]);
  });

  it("az új fajták a schemaVersion 1 tervben megmaradnak", () => {
    const kad = ujButor("k1", "KAD", 1200, 800, null);
    const wc = ujButor("w1", "FALIWC", 1800, 400, 9);
    const mentett = { ...emptyModel("furdo"), butorok: [kad, wc] };
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(mentett)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toEqual([kad, wc]);
  });

  it("az ágy és a szekrény megmarad, a szekrény teste nem tömör doboz", () => {
    expect(butorCimke("AGY")).toBe("Ágy");
    expect(butorCimke("SZEKRENY")).toBe("Szekrény");
    const agy = butorHalo("AGY", 2000, 1600, 450);
    const szekreny = butorHalo("SZEKRENY", 1200, 600, 2200);
    expect(agy.indices.length).toBeGreaterThan(36);
    expect(szekreny.indices.length).toBeGreaterThan(36);
    expect(dobozE(szekreny.positions, szekreny.indices)).toBe(false);
  });
});
