import { describe, expect, it } from "vitest";
import { round2 } from "../../model/geometry";
import { withRoofs } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { Roof } from "../../model/types";
import { bimKimutatas, szakagMennyiseg, type BimKimutatas, type MennyisegEgyseg } from "./kimutatas";

const GABLE: Roof = {
  id: "t1",
  kind: "NYEREG",
  eszkozId: null,
  roomIds: [],
  pitchPermille: 300,
  eaveMm: 0,
};

function cents(value: number): number {
  return Math.round(value * 100);
}

function sampleWithGable() {
  return withRoofs(sampleModel(), [GABLE]);
}

function expectCoversLines(report: BimKimutatas): void {
  const grouped = report.helyisegek.flatMap((room) => room.csoportok);
  expect(grouped).toHaveLength(report.csoportok.length);
  for (const csoport of report.csoportok) {
    expect(grouped).toContain(csoport);
    expect(cents(csoport.quantity)).toBe(cents(csoport.lines.reduce((sum, line) => sum + line.quantity, 0)));
  }
  for (const szakag of report.szakagok) {
    for (const mertek of szakag.mertekek) {
      const raw = report.lines
        .filter((line) => line.discipline === szakag.discipline && line.unit === mertek.unit)
        .reduce((sum, line) => sum + line.quantity, 0);
      expect(cents(mertek.quantity)).toBe(cents(raw));
      expect(szakagMennyiseg(report, szakag.discipline, mertek.unit)).toBe(mertek.quantity);
    }
  }
}

describe("bim kimutatás", () => {
  it("keeps the sample totals, including the 300‰ gable", () => {
    const model = sampleWithGable();
    const report = bimKimutatas(model);
    const expectedRoof = round2(12 / Math.cos(Math.atan(0.3)));

    expect(szakagMennyiseg(report, "FALAZAT", "m2")).toBe(35.91);
    expect(szakagMennyiseg(report, "NYILASZARO", "db")).toBe(1);
    expect(szakagMennyiseg(report, "FESTES", "m2")).toBe(8.91);
    expect(szakagMennyiseg(report, "BURKOLAS", "m2")).toBe(12);
    expect(szakagMennyiseg(report, "VILLAMOS", "db")).toBe(1);
    expect(szakagMennyiseg(report, "GEPESZET", "m")).toBe(2);
    expect(szakagMennyiseg(report, "TETO", "m2")).toBe(12.53);
    expect(expectedRoof).toBe(12.53);
    expect(report.lines.filter((line) => line.discipline === "TETO")).toEqual(quantities(model).filter((line) => line.discipline === "TETO"));
    expectCoversLines(report);
  });

  it("groups the sample by the one room and leaves the water route without a room", () => {
    const report = bimKimutatas(sampleWithGable());
    const room = report.helyisegek.find((item) => item.roomName === "Helyiség 1");
    const unbound = report.helyisegek.find((item) => item.roomName === "");

    expect(room).toBeDefined();
    expect(unbound).toBeDefined();
    expect(room?.csoportok.map((item) => `${item.discipline}:${item.unit}:${item.quantity}`)).toEqual([
      "FALAZAT:m2:35.91",
      "NYILASZARO:db:1",
      "FESTES:m2:8.91",
      "BURKOLAS:m2:12",
      "VILLAMOS:db:1",
      "TETO:m2:12.53",
    ]);
    expect(unbound?.csoportok.map((item) => `${item.discipline}:${item.unit}:${item.quantity}`)).toEqual([
      "GEPESZET:m:2",
      "FALALLAPOT:m2:35.91",
      "KONSZIGNACIO:db:1",
    ]);
    expect(report.szakagok.map((item) => item.discipline)).toEqual([
      "FALAZAT",
      "NYILASZARO",
      "FESTES",
      "BURKOLAS",
      "VILLAMOS",
      "GEPESZET",
      "TETO",
    ]);
  });

  it("keeps company device ids apart and still sums the net wall area", () => {
    const model = sampleModel();
    model.walls[0].eszkozId = 11;
    model.walls[1].eszkozId = 11;
    model.walls[2].eszkozId = 22;
    model.walls[3].eszkozId = 22;
    model.openings[0].eszkozId = 4;
    model.surfaces[0].eszkozId = 5;
    model.surfaces[1].eszkozId = 6;
    model.electrical[0].eszkozId = 8;
    model.routes[0].eszkozId = 3;

    const report = bimKimutatas(model);
    const walls = report.csoportok.filter((item) => item.discipline === "FALAZAT");
    expect(walls.map((item) => ({ eszkozId: item.eszkozId, quantity: item.quantity }))).toEqual([
      { eszkozId: 11, quantity: 17.01 },
      { eszkozId: 22, quantity: 18.9 },
    ]);
    expect(szakagMennyiseg(report, "FALAZAT", "m2")).toBe(35.91);
    expect(report.csoportok.find((item) => item.discipline === "NYILASZARO")).toMatchObject({ eszkozId: 4, quantity: 1, unit: "db" });
    expect(report.csoportok.find((item) => item.discipline === "FESTES")).toMatchObject({ eszkozId: 5, quantity: 8.91, unit: "m2" });
    expect(report.csoportok.find((item) => item.discipline === "BURKOLAS")).toMatchObject({ eszkozId: 6, quantity: 12, unit: "m2" });
    expect(report.csoportok.find((item) => item.discipline === "VILLAMOS")).toMatchObject({ eszkozId: 8, quantity: 1, unit: "db" });
    expect(report.csoportok.find((item) => item.discipline === "GEPESZET")).toMatchObject({ eszkozId: 3, quantity: 2, unit: "m" });
    expectCoversLines(report);
  });

  it("uses the caller room name on every group in that room", () => {
    const model = sampleModel();
    const roomId = detectRooms(model)[0].id;
    const report = bimKimutatas(model, { [roomId]: "Konyha" });
    const named = report.helyisegek.find((item) => item.roomName === "Konyha");
    expect(named?.csoportok.length).toBeGreaterThan(0);
    expect(named?.csoportok.every((item) => item.roomName === "Konyha")).toBe(true);
    expect(report.lines.find((line) => line.discipline === "FESTES")?.roomName).toBe("Konyha");
    expect(szakagMennyiseg(report, "FESTES", "m2")).toBe(8.91);
  });

  it("does not mix metres and pieces inside one villamos total", () => {
    const model = sampleWithGable();
    model.routes.push({
      id: "p-vill",
      eszkozId: 9,
      system: "VILLAMOS",
      points: [
        { x: 0, y: 0 },
        { x: 0, y: 1500 },
      ],
    });
    const report = bimKimutatas(model);
    const villamos = report.szakagok.find((item) => item.discipline === "VILLAMOS");
    const units: MennyisegEgyseg[] = villamos?.mertekek.map((item) => item.unit) ?? [];
    expect(units).toEqual(["m", "db"]);
    expect(szakagMennyiseg(report, "VILLAMOS", "db")).toBe(1);
    expect(szakagMennyiseg(report, "VILLAMOS", "m")).toBe(1.5);
    expect(report.csoportok.find((item) => item.unit === "m" && item.discipline === "VILLAMOS")?.eszkozId).toBe(9);
    expect(szakagMennyiseg(report, "GEPESZET", "m")).toBe(2);
    expect(szakagMennyiseg(report, "TETO", "m2")).toBe(12.53);
  });
});
