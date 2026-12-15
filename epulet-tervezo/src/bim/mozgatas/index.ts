import {
  distancePointToSegment,
  nodeMap,
  openingsOverlap,
  pointInPolygon,
  segmentFootprint,
  wallLengthMm,
  wallSegments,
} from "../../model/geometry";
import { mozgatSzerelvenyek, viszFalSzerelveny } from "../villamos/falSzerelveny";
import { freshId } from "../../model/mutate";
import { detectRooms, roomAtPoint } from "../../model/rooms";
import type { BuildingModel, Meres, Opening, Room, Tengely } from "../../model/types";

/**
 * A középvonaltól eddig (mm) a fal akkor is találat, ha a pont a vastagságon kívül van.
 * A terv kijelölése ugyanezt a 150 mm-t használja.
 */
export const WALL_HIT_MM = 150;

/**
 * Egy fal csomópontjait (dx, dy)-nal tolja. A nem mozgatott fallal közös
 * csomópontot előbb lemásolja, így a szomszéd a helyén marad.
 */
export function moveWall(model: BuildingModel, wallId: string, dx: number, dy: number): BuildingModel {
  return moveSelection(model, [wallId], dx, dy);
}

/**
 * A csomópontot (dx, dy)-nal tolja. Minden fal, amelyik ezt a csomópontot
 * használja, együtt mozog; a sarok egyben marad. Nem másol csomópontot.
 * A `model/mutate.ts` moveNode abszolút koordinátát ír — ez eltolás.
 */
export function moveNode(model: BuildingModel, nodeId: string, dx: number, dy: number): BuildingModel {
  if (!canTranslate(dx, dy)) return model;
  if (!model.nodes.some((node) => node.id === nodeId)) return model;
  const next = cloneModel(model);
  for (const node of next.nodes) {
    if (node.id !== nodeId) continue;
    node.x += dx;
    node.y += dy;
  }
  return next;
}

/**
 * A kijelölés elemeit (dx, dy)-nal mozgatja.
 * Fal: merev eltolás; a kijelölésen kívüli fallal közös csomópont lemásolódik.
 * Nyílás: a fal középvonalára vetített eltolás, a fal végein és a szomszédos
 * nyílás előtt megáll. Ha a fogadó fal is kijelölt, a nyílás a falon marad,
 * az offset nem változik.
 * Villamos pont a falon a fal síkján csúszik, a fal végén megáll.
 * A fal mozgatása a falhoz kötött jelet viszi. A mennyezeti lámpa a helyén marad.
 * Fal nélküli pont és nyomvonal: síkbeli eltolás.
 * Ismeretlen azonosító kimarad. Nulla vagy érvénytelen eltolásnál a modell maga jön vissza.
 */
export function moveSelection(
  model: BuildingModel,
  ids: readonly string[],
  dx: number,
  dy: number,
): BuildingModel {
  if (!canTranslate(dx, dy)) return model;
  const groups = classify(model, ids);
  if (groups.walls.size + groups.openings.size + groups.electrical.size + groups.routes.size === 0) {
    return model;
  }
  const next = cloneModel(model);
  const wallsChanged = translateWalls(next, groups.walls, dx, dy);
  const openingsChanged = slideOpenings(next, groups.openings, groups.walls, dx, dy);
  const electricalChanged = translateElectrical(next, groups.electrical, groups.walls, dx, dy);
  const routesChanged = translateRoutes(next, groups.routes, dx, dy);
  if (!wallsChanged && !openingsChanged && !electricalChanged && !routesChanged) return model;
  return next;
}

/**
 * Vastagság-poligon belseje, vagy a középvonaltól legfeljebb WALL_HIT_MM.
 * Közös csomópontnál a közelebbi középvonal nyer; azonos távolságnál a kisebb falazonosító.
 */
export function hitWall(
  model: BuildingModel,
  x: number,
  y: number,
): { id: string; distanceMm: number } | null {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  const nodes = nodeMap(model);
  let bestId: string | null = null;
  let bestDistance = Infinity;
  for (const wall of model.walls) {
    for (let i = 1; i < wall.nodeIds.length; i++) {
      const a = nodes.get(wall.nodeIds[i - 1]);
      const b = nodes.get(wall.nodeIds[i]);
      if (!a || !b) continue;
      const span = Math.hypot(b.x - a.x, b.y - a.y);
      if (span <= 1e-6) continue;
      const distanceMm = distancePointToSegment(x, y, a.x, a.y, b.x, b.y);
      const footprint = segmentFootprint(a.x, a.y, b.x, b.y, wall.thicknessMm);
      const inside = footprint.length >= 3 && pointInPolygon(x, y, footprint);
      if (distanceMm > WALL_HIT_MM && !inside) continue;
      const nearer = distanceMm < bestDistance - 1e-6;
      const tie = Math.abs(distanceMm - bestDistance) <= 1e-6 && (bestId === null || wall.id < bestId);
      if (nearer || tie) {
        bestDistance = distanceMm;
        bestId = wall.id;
      }
    }
  }
  return bestId === null ? null : { id: bestId, distanceMm: bestDistance };
}

/**
 * Helyiség belseje. Falra eső pontnál null, mert ott a közelebbi fal nyer.
 * A rooms paraméter a már kiszámolt helyiséglista; hiányában a modellből számol.
 */
export function hitRoom(
  model: BuildingModel,
  x: number,
  y: number,
  rooms?: readonly Room[],
): { id: string } | null {
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  if (hitWall(model, x, y)) return null;
  const room = roomAtPoint(rooms ?? detectRooms(model), x, y);
  return room ? { id: room.id } : null;
}

function canTranslate(dx: number, dy: number): boolean {
  return Number.isFinite(dx) && Number.isFinite(dy) && (dx !== 0 || dy !== 0);
}

function classify(model: BuildingModel, ids: readonly string[]) {
  const wallIds = new Set(model.walls.map((wall) => wall.id));
  const openingIds = new Set(model.openings.map((opening) => opening.id));
  const electricalIds = new Set(model.electrical.map((device) => device.id));
  const routeIds = new Set(model.routes.map((route) => route.id));
  const walls = new Set<string>();
  const openings = new Set<string>();
  const electrical = new Set<string>();
  const routes = new Set<string>();
  for (const id of ids) {
    if (wallIds.has(id)) walls.add(id);
    else if (openingIds.has(id)) openings.add(id);
    else if (electricalIds.has(id)) electrical.add(id);
    else if (routeIds.has(id)) routes.add(id);
  }
  return { walls, openings, electrical, routes };
}

function wallsByNode(model: BuildingModel): Map<string, string[]> {
  const users = new Map<string, string[]>();
  for (const wall of model.walls) {
    const seen = new Set<string>();
    for (const nodeId of wall.nodeIds) {
      if (seen.has(nodeId)) continue;
      seen.add(nodeId);
      const list = users.get(nodeId);
      if (list) list.push(wall.id);
      else users.set(nodeId, [wall.id]);
    }
  }
  return users;
}

function translateWalls(model: BuildingModel, wallIds: ReadonlySet<string>, dx: number, dy: number): boolean {
  if (wallIds.size === 0) return false;
  if (!model.walls.some((wall) => wallIds.has(wall.id))) return false;
  const users = wallsByNode(model);
  const usedIds = new Set(model.nodes.map((node) => node.id));
  const nodeById = new Map(model.nodes.map((node) => [node.id, node]));
  const replacement = new Map<string, string>();
  const seen = new Set<string>();
  let changed = false;

  for (const wall of model.walls) {
    if (!wallIds.has(wall.id)) continue;
    for (const nodeId of wall.nodeIds) {
      if (seen.has(nodeId)) continue;
      seen.add(nodeId);
      const node = nodeById.get(nodeId);
      if (!node) continue;
      const sharedOutside = (users.get(nodeId) ?? []).some((id) => !wallIds.has(id));
      if (sharedOutside) {
        const id = freshId("n", usedIds);
        usedIds.add(id);
        const created = { id, x: node.x + dx, y: node.y + dy };
        model.nodes.push(created);
        nodeById.set(id, created);
        replacement.set(nodeId, id);
      } else {
        node.x += dx;
        node.y += dy;
      }
      changed = true;
    }
  }

  if (replacement.size > 0) {
    for (const wall of model.walls) {
      if (!wallIds.has(wall.id)) continue;
      wall.nodeIds = wall.nodeIds.map((id) => replacement.get(id) ?? id);
    }
  }
  const vitt = viszFalSzerelveny(model.electrical, wallIds, dx, dy);
  if (vitt) {
    model.electrical = vitt;
    changed = true;
  }
  return changed;
}

function slideOpenings(
  model: BuildingModel,
  openingIds: ReadonlySet<string>,
  movedWallIds: ReadonlySet<string>,
  dx: number,
  dy: number,
): boolean {
  if (openingIds.size === 0) return false;
  const pending = model.openings.filter(
    (opening) => openingIds.has(opening.id) && !movedWallIds.has(opening.wallId),
  );
  if (pending.length === 0) return false;
  const byWall = new Map<string, Opening[]>();
  for (const opening of pending) {
    const list = byWall.get(opening.wallId);
    if (list) list.push(opening);
    else byWall.set(opening.wallId, [opening]);
  }

  let changed = false;
  for (const [wallId, group] of byWall) {
    const motions = group.map((opening) => ({
      opening,
      along: alongWall(model, wallId, opening, dx, dy) ?? 0,
    }));
    const sign = motions.reduce((sum, item) => sum + item.along, 0);
    motions.sort((a, b) => (sign >= 0 ? b.opening.offsetMm - a.opening.offsetMm : a.opening.offsetMm - b.opening.offsetMm));
    for (const item of motions) {
      if (Math.abs(item.along) <= 1e-9) continue;
      const offsetMm = slidOffset(model, item.opening, item.along);
      if (offsetMm === null || Math.abs(offsetMm - item.opening.offsetMm) <= 1e-6) continue;
      item.opening.offsetMm = offsetMm;
      changed = true;
    }
  }
  return changed;
}

/** A húzás középvonal menti vetülete a nyílás közepének szakaszán. */
function alongWall(
  model: BuildingModel,
  wallId: string,
  opening: Opening,
  dx: number,
  dy: number,
): number | null {
  const wall = model.walls.find((item) => item.id === wallId);
  if (!wall) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const center = opening.offsetMm + opening.widthMm / 2;
  let segment = segments[segments.length - 1];
  for (const candidate of segments) {
    if (center <= candidate.startMm + candidate.lengthMm + 1e-6) {
      segment = candidate;
      break;
    }
  }
  return (dx * (segment.bx - segment.ax) + dy * (segment.by - segment.ay)) / segment.lengthMm;
}

function slidOffset(model: BuildingModel, opening: Opening, along: number): number | null {
  const wall = model.walls.find((item) => item.id === opening.wallId);
  if (!wall) return null;
  const maxOffset = Math.max(0, wallLengthMm(model, wall) - Math.max(0, opening.widthMm));
  const desired = Math.min(maxOffset, Math.max(0, opening.offsetMm + along));
  return offsetClearOfOthers(model, opening, desired);
}

/** A nyílás a fal végén és a következő nyílás előtt megáll. Az érintkezés még szabad. */
function offsetClearOfOthers(model: BuildingModel, opening: Opening, desired: number): number {
  const hits = (value: number) => model.openings.some((other) => (
    other.id !== opening.id
    && other.wallId === opening.wallId
    && openingsOverlap({ offsetMm: value, widthMm: opening.widthMm }, other)
  ));
  if (!hits(desired)) return desired;
  if (hits(opening.offsetMm)) return opening.offsetMm;
  let lo = 0;
  let hi = 1;
  for (let step = 0; step < 18; step++) {
    const mid = (lo + hi) / 2;
    const value = opening.offsetMm + (desired - opening.offsetMm) * mid;
    if (hits(value)) hi = mid;
    else lo = mid;
  }
  return opening.offsetMm + (desired - opening.offsetMm) * lo;
}

function translateElectrical(
  model: BuildingModel,
  ids: ReadonlySet<string>,
  movedWallIds: ReadonlySet<string>,
  dx: number,
  dy: number,
): boolean {
  const listed = mozgatSzerelvenyek(model, ids, dx, dy, movedWallIds);
  if (!listed) return false;
  model.electrical = listed;
  return true;
}

function translateRoutes(model: BuildingModel, ids: ReadonlySet<string>, dx: number, dy: number): boolean {
  if (ids.size === 0) return false;
  let changed = false;
  for (const route of model.routes) {
    if (!ids.has(route.id)) continue;
    for (const point of route.points) {
      point.x += dx;
      point.y += dy;
      changed = true;
    }
  }
  return changed;
}

function cloneModel(model: BuildingModel): BuildingModel {
  const next: BuildingModel = {
    schemaVersion: 1,
    unit: "mm",
    name: model.name,
    nodes: model.nodes.map((node) => ({ id: node.id, x: node.x, y: node.y })),
    walls: model.walls.map((wall) => ({
      id: wall.id,
      eszkozId: wall.eszkozId,
      discipline: wall.discipline,
      thicknessMm: wall.thicknessMm,
      heightMm: wall.heightMm,
      nodeIds: [...wall.nodeIds],
      ...(wall.allapot === "UJ" || wall.allapot === "MEGLEVO" || wall.allapot === "BONTANDO"
        ? { allapot: wall.allapot }
        : {}),
      ...(wall.retegek ? { retegek: wall.retegek.map((reteg) => ({ ...reteg })) } : {}),
    })),
    openings: model.openings.map((opening) => ({ ...opening })),
    surfaces: model.surfaces.map((surface) => ({ ...surface })),
    electrical: model.electrical.map((device) => ({ ...device })),
    routes: model.routes.map((route) => ({
      id: route.id,
      eszkozId: route.eszkozId,
      system: route.system,
      points: route.points.map((point) => ({ x: point.x, y: point.y })),
    })),
  };
  if (model.roofs) {
    next.roofs = model.roofs.map((roof) => ({
      id: roof.id,
      kind: roof.kind,
      eszkozId: roof.eszkozId,
      roomIds: [...roof.roomIds],
      pitchPermille: roof.pitchPermille,
      eaveMm: roof.eaveMm,
    }));
  }
  if (model.butorok) {
    next.butorok = model.butorok.map((butor) => ({
      id: butor.id,
      kind: butor.kind,
      eszkozId: butor.eszkozId,
      x: butor.x,
      y: butor.y,
      widthMm: butor.widthMm,
      depthMm: butor.depthMm,
      heightMm: butor.heightMm,
      rotationDeg: butor.rotationDeg,
    }));
  }
  if (model.lepcok) {
    next.lepcok = model.lepcok.map((lepcso) => ({ ...lepcso }));
  }
  if (model.pillerek) {
    next.pillerek = model.pillerek.map((piller) => ({ ...piller }));
  }
  if (model.meresek) {
    next.meresek = model.meresek.map(copyMeres);
  }
  if (model.tengelyek) {
    next.tengelyek = model.tengelyek.map(copyTengely);
  }
  if (model.helyisegKiosztas) {
    next.helyisegKiosztas = model.helyisegKiosztas.map((sor) => ({
      roomId: sor.roomId,
      ...(typeof sor.falFestekId === "number" ? { falFestekId: sor.falFestekId } : {}),
      ...(typeof sor.mennyezetFestekId === "number" ? { mennyezetFestekId: sor.mennyezetFestekId } : {}),
      ...(typeof sor.padloBurkolatId === "number" ? { padloBurkolatId: sor.padloBurkolatId } : {}),
    }));
  }
  if (model.fodemRetegek) {
    next.fodemRetegek = model.fodemRetegek.map((sor) => ({
      roomId: sor.roomId,
      retegek: sor.retegek.map((reteg) => ({ ...reteg })),
    }));
  }
  if (model.kotesek) {
    next.kotesek = model.kotesek.map((kotes) => ({ ...kotes }));
  }
  if (model.eszkozTexturak) {
    next.eszkozTexturak = model.eszkozTexturak.map((sor) => ({ eszkozId: sor.eszkozId, textura: sor.textura }));
  }
  return next;
}

function copyTengely(tengely: Tengely): Tengely {
  return {
    id: tengely.id,
    orientation: tengely.orientation,
    positionMm: tengely.positionMm,
    label: tengely.label,
  };
}

function copyMeres(meres: Meres): Meres {
  return {
    id: meres.id,
    fajta: meres.fajta,
    pontok: meres.pontok.map((pont) => ({ x: pont.x, y: pont.y })),
  };
}
