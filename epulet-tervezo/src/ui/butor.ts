import { createButor, setSize, type Butor, type ButorKind } from "../bim/butor/model/butor";
import { hitButor, moveButor } from "../bim/butor/mozgatas";

export type { Butor, ButorKind };

const CIMKE: Record<ButorKind, string> = {
  AGY: "Ágy",
  KANAPE: "Kanapé",
  SZEKRENY: "Szekrény",
  LAMPATEST: "Lámpa",
  ASZTAL: "Asztal",
  SZEK: "Szék",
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

function readButor(item: unknown): Butor | null {
  if (!item || typeof item !== "object" || Array.isArray(item)) return null;
  const row = item as Partial<Butor>;
  if (typeof row.id !== "string" || typeof row.kind !== "string") return null;
  if (typeof row.x !== "number" || typeof row.y !== "number") return null;
  return createButor({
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
}
