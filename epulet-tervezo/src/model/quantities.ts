import { falAllapotSorok, type FalAllapot } from "../bim/bontas";
import { butorMennyisegek } from "../bim/butor/kimutatas";
import { gepeszetDarabSorok } from "../bim/gepeszet/szerelveny";
import { nyilaszaroKonszignacio } from "../bim/konszignacio";
import { lepcsoMennyiseg } from "../bim/lepcso";
import { pillerOsszes } from "../bim/piller";
import { fodemMennyiseg, fodemRetegekOf } from "../bim/fodem";
import { helyisegMezoEszkozId } from "../bim/felulet";
import { retegradMennyiseg } from "../bim/retegrad";
import { netWallAreaM2, polylineLengthMm, round2 } from "./geometry";
import { roofSurfaceM2, roomsForRoof } from "./roof";
import { detectRooms } from "./rooms";
import type { BuildingModel, QuantityLine, Room } from "./types";

const DEVICE_LABEL: Record<BuildingModel["electrical"][number]["kind"], string> = {
  DUGALJ: "Dugalj",
  KAPCSZO: "Kapcsoló",
  LAMPA: "Lámpa",
  SZEKRENY: "Szekrény",
  KOTODOBOZ: "Kötődoboz",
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

export function quantities(
  model: BuildingModel,
  names?: Readonly<Record<string, string>>,
  eszkozNevek?: Readonly<Record<number, string>>,
): QuantityLine[] {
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
    const quantity = round2(area);
    const festekVagyBurkolat = surface.discipline === "FESTES" || surface.discipline === "BURKOLAS";
    if (festekVagyBurkolat && !(quantity > 0)) continue;
    const katalogusNev = festekVagyBurkolat && surface.eszkozId != null
      ? eszkozNevek?.[surface.eszkozId]?.trim() ?? ""
      : "";
    lines.push({
      discipline: surface.discipline,
      roomName: room ? roomLabel(room, names) : "",
      eszkozId: surface.eszkozId,
      unit: "m2",
      quantity,
      label: katalogusNev || `${SURFACE_LABEL[surface.discipline]} ${surface.id} (${where})`,
    });
  }

  const villamosCsoport = new Map<string, BuildingModel["electrical"]>();
  for (const device of model.electrical) {
    const key = device.eszkozId != null ? `id:${device.eszkozId}` : `fajta:${device.kind}`;
    const list = villamosCsoport.get(key);
    if (list) list.push(device);
    else villamosCsoport.set(key, [device]);
  }
  for (const group of villamosCsoport.values()) {
    if (group.length === 0) continue;
    const first = group[0];
    const katalogusNev = first.eszkozId != null ? eszkozNevek?.[first.eszkozId]?.trim() ?? "" : "";
    const label = katalogusNev
      || (group.length === 1 ? `${DEVICE_LABEL[first.kind]} ${first.id}` : DEVICE_LABEL[first.kind]);
    const roomNames = new Set<string>();
    for (const device of group) {
      const room = device.roomId ? rooms.find((item) => item.id === device.roomId) : undefined;
      if (room) roomNames.add(roomLabel(room, names));
    }
    lines.push({
      discipline: "VILLAMOS",
      roomName: [...roomNames].join(", "),
      eszkozId: first.eszkozId,
      unit: "db",
      quantity: group.length,
      label,
    });
  }

  const villamosMm = new Map<string, { mm: number; ids: string[]; eszkozId: number | null }>();
  for (const route of model.routes) {
    if (route.system !== "VILLAMOS") continue;
    const mm = polylineLengthMm(route.points);
    if (!(mm > 0)) continue;
    const key = route.eszkozId != null ? `id:${route.eszkozId}` : "ures";
    const group = villamosMm.get(key);
    if (group) {
      group.mm += mm;
      group.ids.push(route.id);
    } else {
      villamosMm.set(key, { mm, ids: [route.id], eszkozId: route.eszkozId });
    }
  }
  const kiirtVillamos = new Set<string>();
  for (const route of model.routes) {
    const mm = polylineLengthMm(route.points);
    if (route.system === "VILLAMOS") {
      const key = route.eszkozId != null ? `id:${route.eszkozId}` : "ures";
      if (kiirtVillamos.has(key)) continue;
      const group = villamosMm.get(key);
      if (!group) continue;
      kiirtVillamos.add(key);
      const quantity = round2(group.mm / 1000);
      if (!(quantity > 0)) continue;
      const nev = group.eszkozId != null ? eszkozNevek?.[group.eszkozId]?.trim() ?? "" : "";
      const label = nev || (group.ids.length === 1 ? `${ROUTE_LABEL.VILLAMOS} ${group.ids[0]}` : ROUTE_LABEL.VILLAMOS);
      lines.push({
        discipline: "VILLAMOS",
        roomName: "",
        eszkozId: group.eszkozId,
        unit: "m",
        quantity,
        label,
      });
      continue;
    }
    const quantity = round2(mm / 1000);
    if (!(quantity > 0)) continue;
    lines.push({
      discipline: "GEPESZET",
      roomName: "",
      eszkozId: route.eszkozId,
      unit: "m",
      quantity,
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

  // A panelen már látszó generálkivitelezői sorok. Nem adják hozzá a fal m²-t.
  // Üres lista vagy hiányzó mező: a sor kimarad.
  for (const lepcso of model.lepcok ?? []) {
    const menny = lepcsoMennyiseg(lepcso);
    lines.push(sor("LEPCSO", "m2", menny.areaM2, menny.label));
    lines.push(sor("LEPCSO", "db", menny.db, menny.label));
  }

  const pillerek = pillerOsszes(model.pillerek);
  if (pillerek.db > 0) {
    lines.push(sor("PILLER", "db", pillerek.db, "Pillér"));
    if (pillerek.volumeM3 > 0) {
      lines.push(sor("PILLER", "m3", pillerek.volumeM3, "Pillér"));
    }
  }

  const allapot: Record<string, FalAllapot> = {};
  const falTeruletek = model.walls.map((wall) => {
    if (wall.allapot) allapot[wall.id] = wall.allapot;
    return { id: wall.id, areaM2: round2(netWallAreaM2(model, wall)) };
  });
  for (const row of falAllapotSorok(falTeruletek, allapot).rows) {
    lines.push(sor("FALALLAPOT", "m2", row.areaM2, row.label));
  }

  for (const wall of model.walls) {
    if (!wall.retegek || wall.retegek.length === 0) continue;
    const areaM2 = netWallAreaM2(model, wall);
    const roomName = roomsForWall(rooms, wall.id, names);
    for (const reteg of retegradMennyiseg(wall.retegek, areaM2)) {
      if (!(reteg.volumeM3 > 0)) continue;
      lines.push({
        discipline: "RETEGRAD",
        roomName,
        eszkozId: wall.eszkozId,
        unit: "m3",
        quantity: reteg.volumeM3,
        label: `${reteg.nev} ${reteg.thicknessMm} mm`,
      });
    }
  }

  for (const room of rooms) {
    const retegek = fodemRetegekOf(model.fodemRetegek, room.id);
    if (retegek.length === 0) continue;
    const padloId = helyisegMezoEszkozId(model, room.id, "PADLOBURKOLAT");
    const roomName = roomLabel(room, names);
    for (const reteg of fodemMennyiseg(retegek, room.areaM2, padloId)) {
      const katalogusNev = eszkozNevek?.[reteg.eszkozId]?.trim() ?? "";
      lines.push({
        discipline: reteg.discipline,
        roomName,
        eszkozId: reteg.eszkozId,
        unit: reteg.unit,
        quantity: reteg.quantity,
        label: katalogusNev || reteg.nev,
      });
    }
  }

  for (const butor of butorMennyisegek({ butorok: model.butorok })) {
    const katalogusNev = butor.eszkozId != null ? eszkozNevek?.[butor.eszkozId]?.trim() ?? "" : "";
    lines.push({
      discipline: butor.discipline,
      roomName: butor.roomName,
      eszkozId: butor.eszkozId,
      unit: butor.unit,
      quantity: butor.quantity,
      label: katalogusNev || butor.label,
    });
  }

  for (const sor of gepeszetDarabSorok(model.szerelvenyek, eszkozNevek)) {
    if (!(sor.quantity > 0)) continue;
    lines.push(sor);
  }

  for (const konszig of nyilaszaroKonszignacio(model.openings)) {
    lines.push(sor("KONSZIGNACIO", "db", konszig.db, konszig.label));
  }

  return lines;
}

function sor(
  discipline: QuantityLine["discipline"],
  unit: QuantityLine["unit"],
  quantity: number,
  label: string,
): QuantityLine {
  return { discipline, roomName: "", eszkozId: null, unit, quantity, label };
}
