import { describe, expect, it } from "vitest";
import { openingFitsOnWall } from "../../model/geometry";
import type { BuildingModel, Opening, Wall } from "../../model/types";
import {
  NYILAS_ATFED,
  NYILAS_NINCS_FAL,
  NYILAS_TULNYULIK,
  clampOpeningOffset,
  dragOpeningAlongWall,
  offsetAlongCenterline,
  overlappingOpeningOnWall,
  placeOpeningAtPoint,
  projectDragAlongWall,
} from "./elhelyezes";

function modelOf(
  nodes: { id: string; x: number; y: number }[],
  walls: { id: string; nodeIds: string[] }[],
): BuildingModel {
  return {
    schemaVersion: 1,
    unit: "mm",
    name: "nyilas",
    nodes,
    walls: walls.map((wall) => ({
      id: wall.id,
      eszkozId: null,
      discipline: "FALAZAT" as const,
      thicknessMm: 300,
      heightMm: 2700,
      nodeIds: wall.nodeIds,
    })),
    openings: [],
    surfaces: [],
    electrical: [],
    routes: [],
  };
}

function straight(): { model: BuildingModel; wall: Wall } {
  const model = modelOf(
    [
      { id: "n1", x: 0, y: 0 },
      { id: "n2", x: 4000, y: 0 },
    ],
    [{ id: "w1", nodeIds: ["n1", "n2"] }],
  );
  return { model, wall: model.walls[0] };
}

function bend(): { model: BuildingModel; wall: Wall } {
  const model = modelOf(
    [
      { id: "n1", x: 0, y: 0 },
      { id: "n2", x: 4000, y: 0 },
      { id: "n3", x: 4000, y: 2500 },
    ],
    [{ id: "w1", nodeIds: ["n1", "n2", "n3"] }],
  );
  return { model, wall: model.walls[0] };
}

function opening(fields: Pick<Opening, "id" | "offsetMm" | "widthMm"> & Partial<Opening>): Opening {
  return {
    wallId: "w1",
    eszkozId: null,
    kind: "AJTO",
    heightMm: 2100,
    sillMm: 0,
    ...fields,
  };
}

describe("offsetAlongCenterline", () => {
  it("reads the station of a plan point on a straight wall in millimetres", () => {
    const { model, wall } = straight();
    expect(offsetAlongCenterline(model, wall, { x: 1500, y: 80 })).toBe(1500);
    expect(offsetAlongCenterline(model, wall, { x: 0, y: 0 })).toBe(0);
    expect(offsetAlongCenterline(model, wall, { x: 4000, y: -20 })).toBe(4000);
  });

  it("clamps a point that falls off either end of the centreline", () => {
    const { model, wall } = straight();
    expect(offsetAlongCenterline(model, wall, { x: -500, y: 40 })).toBe(0);
    expect(offsetAlongCenterline(model, wall, { x: 5600, y: -100 })).toBe(4000);
  });

  it("follows a polyline and keeps an equal-distance tie on the earlier station", () => {
    const { model, wall } = bend();
    expect(offsetAlongCenterline(model, wall, { x: 4100, y: 800 })).toBe(4800);
    expect(offsetAlongCenterline(model, wall, { x: 2000, y: 1000 })).toBe(2000);
    expect(offsetAlongCenterline(model, wall, { x: 4000, y: 3000 })).toBe(6500);
  });

  it("measures a 3-4-5 wall from the first node, including a point off the line", () => {
    const model = modelOf(
      [
        { id: "n1", x: 0, y: 0 },
        { id: "n2", x: 3000, y: 4000 },
      ],
      [{ id: "w1", nodeIds: ["n1", "n2"] }],
    );
    const wall = model.walls[0];
    expect(offsetAlongCenterline(model, wall, { x: 1500, y: 2000 })).toBe(2500);
    expect(offsetAlongCenterline(model, wall, { x: 1420, y: 2060 })).toBe(2500);
    expect(offsetAlongCenterline(model, wall, { x: 3000, y: 4000 })).toBe(5000);
  });

  it("walks a reversed centreline from its own start", () => {
    const model = modelOf(
      [
        { id: "n1", x: 4000, y: 0 },
        { id: "n2", x: 0, y: 0 },
      ],
      [{ id: "w1", nodeIds: ["n1", "n2"] }],
    );
    const wall = model.walls[0];
    expect(offsetAlongCenterline(model, wall, { x: 1000, y: 25 })).toBe(3000);
    expect(offsetAlongCenterline(model, wall, { x: 5000, y: 10 })).toBe(0);
    expect(offsetAlongCenterline(model, wall, { x: -100, y: 0 })).toBe(4000);
  });

  it("returns null when the wall has no centreline or the point is not finite", () => {
    const model = modelOf([{ id: "n1", x: 0, y: 0 }], [{ id: "w1", nodeIds: ["n1"] }]);
    expect(offsetAlongCenterline(model, model.walls[0], { x: 10, y: 10 })).toBeNull();
    const { model: line, wall } = straight();
    expect(offsetAlongCenterline(line, wall, { x: Number.NaN, y: 0 })).toBeNull();
  });
});

describe("clampOpeningOffset", () => {
  it("keeps a 900 mm opening fully on a 4000 mm wall", () => {
    expect(clampOpeningOffset(-200, 900, 4000)).toBe(0);
    expect(clampOpeningOffset(1500, 900, 4000)).toBe(1500);
    expect(clampOpeningOffset(3500, 900, 4000)).toBe(3100);
    expect(clampOpeningOffset(3100, 900, 4000)).toBe(3100);
    expect(clampOpeningOffset(0, 4000, 4000)).toBe(0);
  });

  it("accepts a width that only touches the fit tolerance and rejects a wider one", () => {
    expect(clampOpeningOffset(50, 4000.0005, 4000)).toBe(0);
    expect(clampOpeningOffset(0, 4000.002, 4000)).toBeNull();
    expect(clampOpeningOffset(0, 0, 4000)).toBeNull();
    expect(clampOpeningOffset(0, -900, 4000)).toBeNull();
    expect(clampOpeningOffset(0, 900, 0)).toBeNull();
    expect(clampOpeningOffset(Number.NaN, 900, 4000)).toBeNull();
  });

  it("produces an offset that openingFitsOnWall accepts", () => {
    const { model, wall } = bend();
    const offsetMm = clampOpeningOffset(6400, 900, 6500);
    expect(offsetMm).toBe(5600);
    expect(openingFitsOnWall(model, wall, { offsetMm: offsetMm ?? 0, widthMm: 900, heightMm: 2100, sillMm: 0 })).toBe(true);
    expect(openingFitsOnWall(model, wall, { offsetMm: 0, widthMm: 6600, heightMm: 2100, sillMm: 0 })).toBe(false);
  });
});

describe("overlappingOpeningOnWall", () => {
  it("rejects a partial overlap and allows two openings that only touch", () => {
    const door = opening({ id: "o1", offsetMm: 0, widthMm: 900 });
    expect(overlappingOpeningOnWall({ wallId: "w1", offsetMm: 800, widthMm: 900 }, [door])).toBe("o1");
    expect(overlappingOpeningOnWall({ wallId: "w1", offsetMm: 900, widthMm: 900 }, [door])).toBeNull();
  });

  it("ignores another wall, the opening itself, and an explicit ignore id", () => {
    const door = opening({ id: "o1", offsetMm: 0, widthMm: 900 });
    const windowOnOtherWall = opening({
      id: "o2",
      wallId: "w2",
      kind: "ABLAK",
      offsetMm: 0,
      widthMm: 4000,
    });
    expect(overlappingOpeningOnWall({ wallId: "w1", offsetMm: 100, widthMm: 900 }, [windowOnOtherWall])).toBeNull();
    expect(overlappingOpeningOnWall(door, [door, windowOnOtherWall])).toBeNull();
    expect(overlappingOpeningOnWall({ wallId: "w1", offsetMm: 100, widthMm: 900 }, [door], "o1")).toBeNull();
  });

  it("returns the first overlapping opening on that wall", () => {
    const first = opening({ id: "a", offsetMm: 0, widthMm: 1000 });
    const second = opening({ id: "b", kind: "ABLAK", offsetMm: 500, widthMm: 1000 });
    expect(overlappingOpeningOnWall({ wallId: "w1", offsetMm: 100, widthMm: 900 }, [first, second])).toBe("a");
  });
});

describe("projectDragAlongWall", () => {
  it("keeps only the component along a horizontal or vertical wall", () => {
    const { model, wall } = straight();
    expect(projectDragAlongWall(model, wall, 1000, 250, -40)).toBe(250);
    expect(projectDragAlongWall(model, wall, 1000, 0, 500)).toBe(0);
    const { model: bent, wall: elbow } = bend();
    expect(projectDragAlongWall(bent, elbow, 5000, 15, -40)).toBe(-40);
    expect(projectDragAlongWall(bent, elbow, 1000, 15, -40)).toBe(15);
  });

  it("uses the outgoing direction exactly at a corner and the last segment past the end", () => {
    const { model, wall } = bend();
    expect(projectDragAlongWall(model, wall, 4000, 100, 80)).toBe(80);
    expect(projectDragAlongWall(model, wall, 99999, 80, 40)).toBe(40);
    expect(projectDragAlongWall(model, wall, -20, 40, 80)).toBe(40);
  });

  it("follows a reversed wall and a 3-4-5 diagonal in millimetres", () => {
    const reversed = modelOf(
      [
        { id: "n1", x: 4000, y: 0 },
        { id: "n2", x: 0, y: 0 },
      ],
      [{ id: "w1", nodeIds: ["n1", "n2"] }],
    );
    expect(projectDragAlongWall(reversed, reversed.walls[0], 1000, 1000, 0)).toBe(-1000);

    const diagonal = modelOf(
      [
        { id: "n1", x: 0, y: 0 },
        { id: "n2", x: 3000, y: 4000 },
      ],
      [{ id: "w1", nodeIds: ["n1", "n2"] }],
    );
    const wall = diagonal.walls[0];
    expect(projectDragAlongWall(diagonal, wall, 2500, 300, 400)).toBe(500);
    expect(projectDragAlongWall(diagonal, wall, 2500, -400, 300)).toBe(0);
  });

  it("returns 0 when there is no direction", () => {
    const model = modelOf([{ id: "n1", x: 0, y: 0 }], [{ id: "w1", nodeIds: ["n1"] }]);
    expect(projectDragAlongWall(model, model.walls[0], 0, 100, 0)).toBe(0);
    const { model: line, wall } = straight();
    expect(projectDragAlongWall(line, wall, 0, Number.NaN, 10)).toBe(0);
  });
});

describe("placeOpeningAtPoint", () => {
  it("clamps the cursor station so a 900 mm door stays on the wall", () => {
    const { model, wall } = straight();
    expect(placeOpeningAtPoint(model, wall, { x: 3900, y: 10 }, 900, [])).toEqual({ ok: true, offsetMm: 3100 });
    expect(placeOpeningAtPoint(model, wall, { x: -200, y: 0 }, 900, [])).toEqual({ ok: true, offsetMm: 0 });
    expect(placeOpeningAtPoint(model, wall, { x: 5600, y: -30 }, 900, [])).toEqual({ ok: true, offsetMm: 3100 });
  });

  it("places along a bent wall and rejects a same-wall overlap", () => {
    const { model, wall } = bend();
    const window = opening({ id: "o2", kind: "ABLAK", offsetMm: 5000, widthMm: 800, heightMm: 1200, sillMm: 900 });
    expect(placeOpeningAtPoint(model, wall, { x: 4000, y: 2400 }, 900, [])).toEqual({ ok: true, offsetMm: 5600 });
    expect(placeOpeningAtPoint(model, wall, { x: 4000, y: 1200 }, 900, [window])).toEqual({
      ok: false,
      error: NYILAS_ATFED,
    });
    expect(placeOpeningAtPoint(model, wall, { x: 900, y: 0 }, 900, [opening({ id: "o1", offsetMm: 0, widthMm: 900 })])).toEqual({
      ok: true,
      offsetMm: 900,
    });
  });

  it("rejects a door wider than the wall and a wall without a centreline", () => {
    const { model, wall } = straight();
    const snapshot = JSON.stringify(model);
    expect(placeOpeningAtPoint(model, wall, { x: 100, y: 0 }, 5000, [])).toEqual({
      ok: false,
      error: NYILAS_TULNYULIK,
    });
    const empty = modelOf([{ id: "n1", x: 0, y: 0 }], [{ id: "w1", nodeIds: ["n1"] }]);
    expect(placeOpeningAtPoint(empty, empty.walls[0], { x: 0, y: 0 }, 900, [])).toEqual({
      ok: false,
      error: NYILAS_NINCS_FAL,
    });
    expect(JSON.stringify(model)).toBe(snapshot);
  });
});

describe("dragOpeningAlongWall", () => {
  it("adds the along-wall millimetres and drops the perpendicular part", () => {
    const { model, wall } = straight();
    const door = opening({ id: "o1", offsetMm: 1000, widthMm: 900 });
    expect(dragOpeningAlongWall(model, wall, door, 100, 50, [door])).toEqual({ ok: true, offsetMm: 1100 });
    expect(dragOpeningAlongWall(model, wall, door, 0, 500, [door])).toEqual({ ok: true, offsetMm: 1000 });
  });

  it("clamps to the wall ends", () => {
    const { model, wall } = straight();
    const nearEnd = opening({ id: "o1", offsetMm: 3000, widthMm: 900 });
    const nearStart = opening({ id: "o1", offsetMm: 200, widthMm: 900 });
    expect(dragOpeningAlongWall(model, wall, nearEnd, 5000, 20, [nearEnd])).toEqual({ ok: true, offsetMm: 3100 });
    expect(dragOpeningAlongWall(model, wall, nearStart, -5000, -10, [nearStart])).toEqual({ ok: true, offsetMm: 0 });
  });

  it("rejects a slide that would land on another opening and leaves the model unchanged", () => {
    const { model, wall } = straight();
    const door = opening({ id: "o1", offsetMm: 2000, widthMm: 900 });
    const window = opening({ id: "o2", kind: "ABLAK", offsetMm: 0, widthMm: 1000, heightMm: 1200, sillMm: 900 });
    const snapshot = JSON.stringify(model);
    expect(dragOpeningAlongWall(model, wall, door, -5000, 0, [door, window])).toEqual({
      ok: false,
      error: NYILAS_ATFED,
    });
    expect(dragOpeningAlongWall(model, wall, door, 800, 0, [
      door,
      opening({ id: "o2", kind: "ABLAK", offsetMm: 2500, widthMm: 800 }),
    ])).toEqual({ ok: false, error: NYILAS_ATFED });
    expect(JSON.stringify(model)).toBe(snapshot);
  });

  it("uses the tangent at the opening centre, including the outgoing side of a corner", () => {
    const { model, wall } = bend();
    const acrossCorner = opening({ id: "o1", offsetMm: 3700, widthMm: 600 });
    const onHorizontal = opening({ id: "o2", offsetMm: 3200, widthMm: 600 });
    expect(dragOpeningAlongWall(model, wall, acrossCorner, 100, 80, [acrossCorner])).toEqual({
      ok: true,
      offsetMm: 3780,
    });
    expect(dragOpeningAlongWall(model, wall, onHorizontal, 100, 80, [onHorizontal])).toEqual({
      ok: true,
      offsetMm: 3300,
    });
  });

  it("slides a reversed wall opposite to world +x", () => {
    const model = modelOf(
      [
        { id: "n1", x: 4000, y: 0 },
        { id: "n2", x: 0, y: 0 },
      ],
      [{ id: "w1", nodeIds: ["n1", "n2"] }],
    );
    const wall = model.walls[0];
    const door = opening({ id: "o1", offsetMm: 1000, widthMm: 800 });
    expect(dragOpeningAlongWall(model, wall, door, 500, 0, [door])).toEqual({ ok: true, offsetMm: 500 });
    expect(dragOpeningAlongWall(model, wall, door, -200, 40, [door])).toEqual({ ok: true, offsetMm: 1200 });
  });

  it("does not move an opening onto a different wall", () => {
    const { model, wall } = straight();
    const door = opening({ id: "o1", wallId: "w2", offsetMm: 1000, widthMm: 900 });
    expect(dragOpeningAlongWall(model, wall, door, 100, 0, [door])).toEqual({ ok: false, error: NYILAS_NINCS_FAL });
  });
});
