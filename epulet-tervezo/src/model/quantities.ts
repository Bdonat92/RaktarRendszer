import { netWallAreaM2, polylineLengthMm, round2 } from "./geometry";
import { roofSurfaceM2, roomsForRoof } from "./roof";
import { detectRooms } from "./rooms";
import type { BuildingModel, QuantityLine, Room } from "./types";

const DEVICE_LABEL: Record<BuildingModel["electrical"][number]["kind"], string> = {
  DUGALJ: "Dugalj",
  KAPCSZO: "Kapcsoló",
  LAMPA: "Lámpa",
  SZEKRENY: "Szekrény",
};

const ROUTE_LABEL: Record<BuildingModel["routes"][number]["system"], string> = {
  VILLAMOS: "Villamos nyomvonal",
  VIZ: "Víz nyomvonal",
  LEFOLYO: "Lefolyó nyomvonal",
  FUTES: "Fűtés nyomvonal",
  SZELLOZES: "Szellőzés nyomvonal",
};

const SURFACE_LABEL: Record<BuildingModel["surfaces"][number]["discipline"], string> = {
  FESTES: "Festés",
  BURKOLAS: "Burkolás",
  SZARAZEPITES: "Szárazépítés felület",
};

function roomLabel(room: Room, names?: Readonly<Record<string, string>>): string {
  const custom = names?.[room.id];
  if (custom && custom.trim()) return custom.trim();
  return room.name;
}

function roomsForWall(rooms: readonly Room[], wallId: string, names?: Readonly<Record<string, string>>): string {
  return rooms
    .filter((room) => room.wallIds.includes(wallId))
    .map((room) => roomLabel(room, names))
    .join(", ");
}

export function quantities(model: BuildingModel, names?: Readonly<Record<string, string>>): QuantityLine[] {
  const rooms = detectRooms(model);
  const lines: QuantityLine[] = [];

  for (const wall of model.walls) {
    const kind = wall.discipline === "FALAZAT" ? "Falazat" : "Szárazépítés";
    lines.push({
      discipline: wall.discipline,
      roomName: roomsForWall(rooms, wall.id, names),
      eszkozId: wall.eszkozId,
      unit: "m2",
      quantity: round2(netWallAreaM2(model, wall)),
      label: `${kind} ${wall.id}`,
    });
  }

  for (const opening of model.openings) {
    const wall = model.walls.find((item) => item.id === opening.wallId);
    lines.push({
      discipline: "NYILASZARO",
      roomName: wall ? roomsForWall(rooms, wall.id, names) : "",
      eszkozId: opening.eszkozId,
      unit: "db",
      quantity: 1,
      label: `${opening.kind === "AJTO" ? "Ajtó" : "Ablak"} ${opening.id}`,
    });
  }

  for (const surface of model.surfaces) {
    const room = rooms.find((item) => item.id === surface.roomId);
    let area: number | null = null;
    let where = "";
    if (surface.kind === "PADLO" || surface.kind === "MENNYEZET") {
      if (!room) continue;
      area = room.areaM2;
      where = surface.kind === "PADLO" ? "padló" : "mennyezet";
    } else if (surface.kind === "FAL" && surface.wallId) {
      const wall = model.walls.find((item) => item.id === surface.wallId);
      if (!wall) continue;
      area = netWallAreaM2(model, wall);
      where = wall.id;
    }
    if (area === null) continue;
    lines.push({
      discipline: surface.discipline,
      roomName: room ? roomLabel(room, names) : "",
      eszkozId: surface.eszkozId,
      unit: "m2",
      quantity: round2(area),
      label: `${SURFACE_LABEL[surface.discipline]} ${surface.id} (${where})`,
    });
  }

  for (const device of model.electrical) {
    const room = device.roomId ? rooms.find((item) => item.id === device.roomId) : undefined;
    lines.push({
      discipline: "VILLAMOS",
      roomName: room ? roomLabel(room, names) : "",
      eszkozId: device.eszkozId,
      unit: "db",
      quantity: 1,
      label: `${DEVICE_LABEL[device.kind]} ${device.id}`,
    });
  }

  for (const route of model.routes) {
    lines.push({
      discipline: route.system === "VILLAMOS" ? "VILLAMOS" : "GEPESZET",
      roomName: "",
      eszkozId: route.eszkozId,
      unit: "m",
      quantity: round2(polylineLengthMm(route.points) / 1000),
      label: `${ROUTE_LABEL[route.system]} ${route.id}`,
    });
  }

  for (const roof of model.roofs ?? []) {
    if (roof.kind !== "LAPOS" && roof.kind !== "NYEREG") continue;
    const selected = roomsForRoof(rooms, roof.roomIds);
    lines.push({
      discipline: "TETO",
      roomName: selected.map((room) => roomLabel(room, names)).join(", "),
      eszkozId: roof.eszkozId,
      unit: "m2",
      quantity: round2(roofSurfaceM2(rooms, roof)),
      label: `Tető ${roof.id}`,
    });
  }

  return lines;
}
