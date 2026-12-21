import { illesztButor } from "../bim/butor/illesztes";
import { planSymbol, type PlanSymbol } from "../bim/butor/jel";
import { butorMennyisegek, type ButorMennyisegSor } from "../bim/butor/kimutatas";
import { createButor, rotate, setSize, type Butor, type ButorKind } from "../bim/butor/model/butor";
import { hitButor, moveButor } from "../bim/butor/mozgatas";
import { butorHalo } from "../bim/butor/test3d";
import type { BuildingModel } from "../model/types";

export type { Butor, ButorKind };

const CIMKE: Record<ButorKind, string> = {
  AGY: "Ágy",
  KANAPE: "Kanapé",
  SZEKRENY: "Szekrény",
  LAMPATEST: "Lámpa",
  ASZTAL: "Asztal",
  SZEK: "Szék",
  KAD: "Kád",
  SAROKKAD: "Sarokkád",
  FALIWC: "Fali WC",
  ALLOWC: "Álló WC",
  ZUHANYZO: "Zuhanyzó",
  FURDOBUTOR: "Fürdőszoba tároló",
  KEZMOSO: "Kézmosó",
  DUPLAKEZMOSO: "Dupla kézmosó",
  CSAP: "Csap",
  ALSOSZEKRENY: "Alsó szekrény",
  FELSOSZEKRENY: "Felső szekrény",
  KAMRASZEKRENY: "Álló kamraszekrény",
  MUNKALAP: "Konyhapult",
  MOSOGATO: "Mosogató",
  TUZHELY: "Tűzhely",
  SUTO: "Sütő",
  HUTO: "Hűtő",
  MOSOGATOGEP: "Mosogatógép",
  PARAELSZIVO: "Páraelszívó",
};

export function butorCimke(kind: ButorKind): string {
  return CIMKE[kind];
}

/** A kattintás a bútor közepe. A méret a bim/butor katalógusából jön. */
export function ujButor(id: string, kind: ButorKind, x: number, y: number, eszkozId: number | null): Butor {
  const butor = createButor({ id, kind, x, y, eszkozId });
  if (!butor) {
    return {
      id,
      kind,
      eszkozId,
      x,
      y,
      widthMm: 450,
      depthMm: 450,
      heightMm: 450,
      rotationDeg: 0,
    };
  }
  return butor;
}

export function butorUjMeret(butor: Butor, meret: { widthMm: number; depthMm: number; heightMm: number }): Butor {
  return setSize(butor, meret.widthMm, meret.depthMm, meret.heightMm);
}

/** A panel abszolút szöge. A 50…6000 mm-es motort nem írja újra. */
export function butorElforgat(butor: Butor, rotationDeg: number): Butor {
  return rotate(butor, rotationDeg);
}

export function mozgatButorok(list: readonly Butor[], ids: readonly string[], dx: number, dy: number): Butor[] {
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return list.slice();
  const chosen = new Set(ids);
  return list.map((item) => (chosen.has(item.id) ? moveButor(item, dx, dy) : item));
}

/** Felülről a legutóbb lerakott bútor fogja a kattintást. */
export function butorTalalat(list: readonly Butor[], x: number, y: number): Butor | null {
  for (let i = list.length - 1; i >= 0; i--) {
    if (hitButor(list[i], x, y)) return list[i];
  }
  return null;
}

/** A téglalap sarkai, ugyanazzal a forgatással, mint a bim/butor találat. */
export function butorSarkok(butor: Butor): { x: number; y: number }[] {
  const rad = (butor.rotationDeg * Math.PI) / 180;
  const cos = Math.cos(rad);
  const sin = Math.sin(rad);
  const hw = butor.widthMm / 2;
  const hd = butor.depthMm / 2;
  return [
    [-hw, -hd],
    [hw, -hd],
    [hw, hd],
    [-hw, hd],
  ].map(([lx, ly]) => ({
    x: butor.x + lx * cos - ly * sin,
    y: butor.y + lx * sin + ly * cos,
  }));
}

export function readButorSzint(raw: unknown): Record<string, Butor[]> {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return {};
  const out: Record<string, Butor[]> = {};
  for (const [szintId, list] of Object.entries(raw)) {
    if (!szintId.trim() || !Array.isArray(list)) continue;
    const items: Butor[] = [];
    for (const item of list) {
      const butor = readButor(item);
      if (butor) items.push(butor);
    }
    if (items.length > 0) out[szintId] = items;
  }
  return out;
}

/**
 * Alaprajzi vonalrajz. A bemenet a lerakott bútor: id, kind, eszkozId,
 * x, y, widthMm, depthMm, heightMm, rotationDeg. A jel ebből a fajtát,
 * a középpontot, az alaprajzi méretet és a forgatást rajzolja.
 */
export function butorVonalrajz(butor: Butor): PlanSymbol {
  const rajz: Butor = {
    id: butor.id,
    kind: butor.kind,
    eszkozId: butor.eszkozId,
    x: butor.x,
    y: butor.y,
    widthMm: butor.widthMm,
    depthMm: butor.depthMm,
    heightMm: butor.heightMm,
    rotationDeg: butor.rotationDeg,
  };
  return planSymbol(rajz);
}

export interface ButorJelenet {
  /** butorHalo, méterben. Y felfelé, az alap y = 0. */
  positions: number[];
  indices: number[];
  /**
   * A glTF író méterben teszi le a bútort: X = x/1000, Y = 0, Z = y/1000,
   * a pozitív alaprajzi szög negatív Y-forgás. A nézet milliméteres,
   * ezért a pozíció milliméter, a háló skálája 1000.
   */
  position: [number, number, number];
  rotationY: number;
  scale: number;
}

const JELENET_SKÁLA = 1000;

/** A 3D nézet pózja. A háló a butorHalo, a terv y a Z tengely. */
export function butorJelenet(butor: Butor): ButorJelenet {
  const halo = butorHalo(butor.kind, butor.widthMm, butor.depthMm, butor.heightMm);
  return {
    positions: halo.positions,
    indices: halo.indices,
    position: [finiteOrZero(butor.x), 0, finiteOrZero(butor.y)],
    rotationY: planYaw(butor.rotationDeg),
    scale: JELENET_SKÁLA,
  };
}

/** Lerakáskor a hátél a belső falsíkra ül, ha a snap igaz és van zárt helyiség. */
export function lerakButor<T extends Butor>(model: BuildingModel, butor: T, snap: boolean): T {
  return illesztButor(model, butor, { snap });
}

/** A bútorlista a modell `butorok` mezője. A fal és a többi mező változatlan marad. */
export function butorokAModellen(model: BuildingModel, butorok: readonly Butor[]): BuildingModel {
  return {
    ...model,
    butorok: butorok.map(masolButor),
  };
}

/**
 * Betöltéskor a kész `butorok` mező érvényes, az üres lista is.
 * Ha a mező hiányzik, a már lerakott bútor kerül a modellre.
 */
export function butorokHaHianyzik(model: BuildingModel, meglevo: readonly Butor[] | undefined): BuildingModel {
  if (Object.prototype.hasOwnProperty.call(model, "butorok")) return model;
  if (!meglevo || meglevo.length === 0) return model;
  return butorokAModellen(model, meglevo);
}

/** A mennyiségpanel Berendezés blokkja. A fal- és burkolatmennyiséget nem számolja. */
export function berendezesSorok(butorok: readonly Butor[]): ButorMennyisegSor[] {
  return butorMennyisegek({
    butorok: butorok.map((butor) => ({
      id: butor.id,
      kind: butor.kind,
      eszkozId: butor.eszkozId,
      x: butor.x,
      y: butor.y,
      widthMm: butor.widthMm,
      depthMm: butor.depthMm,
      heightMm: butor.heightMm,
      rotationDeg: butor.rotationDeg,
    })),
  });
}

function masolButor(butor: Butor): Butor {
  return {
    id: butor.id,
    kind: butor.kind,
    eszkozId: butor.eszkozId,
    x: butor.x,
    y: butor.y,
    widthMm: butor.widthMm,
    depthMm: butor.depthMm,
    heightMm: butor.heightMm,
    rotationDeg: butor.rotationDeg,
    ...(butor.name ? { name: butor.name } : {}),
    ...(butor.wallId
      ? {
        wallId: butor.wallId,
        ...(typeof butor.offsetMm === "number" ? { offsetMm: butor.offsetMm } : {}),
        ...(butor.faceSide === 1 || butor.faceSide === -1 ? { faceSide: butor.faceSide } : {}),
      }
      : {}),
  };
}

function finiteOrZero(value: number): number {
  return Number.isFinite(value) ? value : 0;
}

/** Óramutató járásával ellentétes alaprajzi szög → negatív Y-forgás, radián. */
function planYaw(deg: number): number {
  if (!Number.isFinite(deg)) return 0;
  const turns = ((deg % 360) + 360) % 360;
  if (turns < 1e-8 || 360 - turns < 1e-8) return 0;
  return (-turns * Math.PI) / 180;
}

function readButor(item: unknown): Butor | null {
  if (!item || typeof item !== "object" || Array.isArray(item)) return null;
  const row = item as Partial<Butor>;
  if (typeof row.id !== "string" || typeof row.kind !== "string") return null;
  if (typeof row.x !== "number" || typeof row.y !== "number") return null;
  const butor = createButor({
    id: row.id,
    kind: row.kind as ButorKind,
    x: row.x,
    y: row.y,
    eszkozId: typeof row.eszkozId === "number" && Number.isFinite(row.eszkozId) ? row.eszkozId : null,
    widthMm: typeof row.widthMm === "number" ? row.widthMm : undefined,
    depthMm: typeof row.depthMm === "number" ? row.depthMm : undefined,
    heightMm: typeof row.heightMm === "number" ? row.heightMm : undefined,
    rotationDeg: typeof row.rotationDeg === "number" ? row.rotationDeg : undefined,
  });
  if (!butor) return null;
  const name = typeof row.name === "string" && row.name.trim() !== "" ? row.name : undefined;
  const wallId = typeof row.wallId === "string" && row.wallId.trim() !== "" ? row.wallId : undefined;
  const offsetMm = typeof row.offsetMm === "number" && Number.isFinite(row.offsetMm) ? row.offsetMm : undefined;
  const faceSide = row.faceSide === 1 || row.faceSide === -1 ? row.faceSide : undefined;
  return {
    ...butor,
    ...(name ? { name } : {}),
    ...(wallId ? { wallId, offsetMm, faceSide } : {}),
  };
}
