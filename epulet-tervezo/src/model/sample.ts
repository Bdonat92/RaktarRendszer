import { lerakSzerelveny } from "../bim/villamos/villamos";
import { detectRooms } from "./rooms";
import { addElectrical, addNode, addOpening, addRoute, addWall, assignSurface, emptyModel } from "./mutate";
import type { BuildingModel } from "./types";

const MASONRY = {
  discipline: "FALAZAT" as const,
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

/**
 * 4 m × 3 m room, 900×2100 door on the south wall, that wall painted,
 * floor tiled, one socket, one ceiling lamp, one 2 m water route.
 */
export function sampleModel(): BuildingModel {
  let model = emptyModel("Minta 4×3 m");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
  model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
  const door = addOpening(model, {
    id: "o1",
    wallId: "w1",
    eszkozId: null,
    kind: "AJTO",
    offsetMm: 500,
    widthMm: 900,
    heightMm: 2100,
    sillMm: 0,
  });
  if (!door.ok) throw new Error(door.error);
  model = door.model;
  const rooms = detectRooms(model);
  if (rooms.length !== 1) throw new Error("A minta helyisége nem záródott.");
  model = assignSurface(model, {
    id: "s1",
    roomId: rooms[0].id,
    kind: "FAL",
    wallId: "w1",
    eszkozId: null,
    discipline: "FESTES",
  });
  model = assignSurface(model, {
    id: "s2",
    roomId: rooms[0].id,
    kind: "PADLO",
    wallId: null,
    eszkozId: null,
    discipline: "BURKOLAS",
  });
  model = addElectrical(model, {
    id: "e1",
    roomId: rooms[0].id,
    eszkozId: null,
    kind: "DUGALJ",
    x: 2000,
    y: 1500,
  });
  const vanMennyezetiLampa = model.electrical.some((device) => device.kind === "LAMPA" && device.ceiling);
  if (!vanMennyezetiLampa) {
    const lampaval = lerakSzerelveny(model, {
      id: "e2",
      kind: "LAMPA",
      x: 2000,
      y: 1500,
      eszkozId: null,
      name: "Mennyezeti lámpa",
      belmagassagMm: 2700,
    });
    if (lampaval === model) throw new Error("A minta mennyezeti lámpája nem került a szobába.");
    model = lampaval;
  }
  model = addRoute(model, {
    id: "p1",
    eszkozId: null,
    system: "VIZ",
    points: [
      { x: 1000, y: 1000 },
      { x: 3000, y: 1000 },
    ],
  });
  return model;
}
