import { describe, expect, it } from "vitest";
import {
  LEPCSO_DEFAULT_RISE_MM,
  LEPCSO_DEFAULT_ROTATION_DEG,
  LEPCSO_DEFAULT_RUN_MM,
  LEPCSO_DEFAULT_STEP_COUNT,
  LEPCSO_DEFAULT_WIDTH_MM,
  LEPCSO_RATIO_WARNING,
  createLepcso,
  lepcsoMennyiseg,
  type Lepcso,
} from "./index";

function stair(over: Partial<Lepcso> & Pick<Lepcso, "id"> = { id: "l1" }): Lepcso {
  const created = createLepcso({ x: over.x ?? 0, y: over.y ?? 0, ...over });
  if (!created) throw new Error(over.id);
  return created;
}

describe("createLepcso", () => {
  it("alapértéket ad, ha a hívó csak helyet és id-t mond", () => {
    expect(LEPCSO_DEFAULT_WIDTH_MM).toBe(1000);
    expect(LEPCSO_DEFAULT_RISE_MM).toBe(170);
    expect(LEPCSO_DEFAULT_RUN_MM).toBe(270);
    expect(LEPCSO_DEFAULT_STEP_COUNT).toBe(16);
    expect(LEPCSO_DEFAULT_ROTATION_DEG).toBe(0);
    expect(createLepcso({ id: "l1", x: 1200, y: -40 })).toEqual({
      id: "l1",
      x: 1200,
      y: -40,
      widthMm: 1000,
      riseMm: 170,
      runMm: 270,
      stepCount: 16,
      rotationDeg: 0,
    });
  });

  it("a sávon belüli méretet és a szabad szöget megtartja", () => {
    const created = createLepcso({
      id: "l2",
      x: 10,
      y: 20,
      widthMm: 900,
      riseMm: 160,
      runMm: 280,
      stepCount: 18,
      rotationDeg: 22.4,
    });
    expect(created).toEqual({
      id: "l2",
      x: 10,
      y: 20,
      widthMm: 900,
      riseMm: 160,
      runMm: 280,
      stepCount: 18,
      rotationDeg: 22.4,
    });
    expect(createLepcso({ id: "szog", x: 0, y: 0, rotationDeg: 7.5 })?.rotationDeg).toBe(7.5);
    expect(createLepcso({ id: "szog", x: 0, y: 0, rotationDeg: 370 })?.rotationDeg).toBe(370);
    expect(createLepcso({ id: "szog", x: 0, y: 0, rotationDeg: -22.5 })?.rotationDeg).toBe(-22.5);
  });

  it("a határokat megtartja, a sávon kívülit a határra szorítja", () => {
    expect(stair({ id: "min", widthMm: 600, riseMm: 140, runMm: 220, stepCount: 3 })).toMatchObject({
      widthMm: 600,
      riseMm: 140,
      runMm: 220,
      stepCount: 3,
    });
    expect(stair({ id: "max", widthMm: 2000, riseMm: 200, runMm: 320, stepCount: 30 })).toMatchObject({
      widthMm: 2000,
      riseMm: 200,
      runMm: 320,
      stepCount: 30,
    });
    expect(stair({ id: "alatt", widthMm: 599.9, riseMm: 139, runMm: 219, stepCount: 2 })).toMatchObject({
      widthMm: 600,
      riseMm: 140,
      runMm: 220,
      stepCount: 3,
    });
    expect(stair({ id: "felett", widthMm: 2000.1, riseMm: 201, runMm: 321, stepCount: 31 })).toMatchObject({
      widthMm: 2000,
      riseMm: 200,
      runMm: 320,
      stepCount: 30,
    });
  });

  it("a nem egész fokszámot kerekíti, majd a 3..30 sávba szorítja", () => {
    expect(stair({ id: "kerek", stepCount: 16.4 }).stepCount).toBe(16);
    expect(stair({ id: "kerek", stepCount: 16.5 }).stepCount).toBe(17);
    expect(stair({ id: "kerek", stepCount: 2.4 }).stepCount).toBe(3);
    expect(stair({ id: "kerek", stepCount: 30.4 }).stepCount).toBe(30);
  });

  it("a kényelmi sávon kívüli arányt is elfogad", () => {
    const created = createLepcso({ id: "meredek", x: 0, y: 0, riseMm: 140, runMm: 220 });
    expect(created).toMatchObject({ riseMm: 140, runMm: 220, stepCount: 16 });
  });

  it("üres id vagy nem véges adat nélkül nincs lépcső", () => {
    expect(createLepcso({ id: "  ", x: 0, y: 0 })).toBeNull();
    expect(createLepcso({ id: "a", x: Number.NaN, y: 0 })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: Number.POSITIVE_INFINITY })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: 0, widthMm: Number.NaN })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: 0, riseMm: Number.POSITIVE_INFINITY })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: 0, runMm: Number.NaN })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: 0, stepCount: Number.NaN })).toBeNull();
    expect(createLepcso({ id: "a", x: 0, y: 0, rotationDeg: Number.NaN })).toBeNull();
  });

  it("a bemenetet nem írja át", () => {
    const resz = { id: "l1", x: 1, y: 2, widthMm: 100, stepCount: 100 };
    const created = createLepcso(resz);
    expect(created?.widthMm).toBe(600);
    expect(created?.stepCount).toBe(30);
    expect(resz).toEqual({ id: "l1", x: 1, y: 2, widthMm: 100, stepCount: 100 });
  });
});

describe("lepcsoMennyiseg", () => {
  it("az alaplépcső 16 foka 2720 mm magas és 4,32 m²", () => {
    const mennyiseg = lepcsoMennyiseg(stair());
    expect(mennyiseg).toEqual({
      heightMm: 2720,
      lengthMm: 4320,
      areaM2: 4.32,
      db: 1,
      label: "Lépcső 16 fok, 1000 mm",
      warning: null,
    });
  });

  it("a területet 0,01 m²-re kerekíti, a darab egy kar", () => {
    const mennyiseg = lepcsoMennyiseg(stair({ id: "terulet", widthMm: 700, riseMm: 160, runMm: 250, stepCount: 3 }));
    expect(mennyiseg.heightMm).toBe(480);
    expect(mennyiseg.lengthMm).toBe(750);
    expect(mennyiseg.areaM2).toBe(0.53);
    expect(mennyiseg.db).toBe(1);
    expect(mennyiseg.label).toBe("Lépcső 3 fok, 700 mm");
  });

  it("a 2f+b 590 és 650 mm határon még nem figyelmeztet", () => {
    expect(lepcsoMennyiseg(stair({ id: "also", riseMm: 140, runMm: 310 })).warning).toBeNull();
    expect(2 * 140 + 310).toBe(590);
    expect(lepcsoMennyiseg(stair({ id: "felso", riseMm: 200, runMm: 250 })).warning).toBeNull();
    expect(2 * 200 + 250).toBe(650);
  });

  it("a sávon kívül warninget ad, a lépcső megmarad", () => {
    const lent = lepcsoMennyiseg(stair({ id: "lapos", riseMm: 140, runMm: 309 }));
    expect(2 * 140 + 309).toBe(589);
    expect(lent.warning).toBe(LEPCSO_RATIO_WARNING);
    expect(lent.warning).toBe("A lépés aránya a 2f+b 590..650 mm sávon kívül van.");
    expect(lent.db).toBe(1);

    const fent = lepcsoMennyiseg(stair({ id: "meredek", riseMm: 200, runMm: 251 }));
    expect(2 * 200 + 251).toBe(651);
    expect(fent.warning).toBe(LEPCSO_RATIO_WARNING);
    expect(fent.label).toBe("Lépcső 16 fok, 1000 mm");
  });
});
