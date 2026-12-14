import { nyilaszaroKonszignacio, type KonszignacioSor } from "../bim/konszignacio";
import type { Opening } from "../model/types";

/**
 * A mennyiségpanel Nyílászárók blokkja a már lerakott nyílásokból.
 * A falmennyiséget és a modell `butorok` mezőjét nem számolja.
 * Nyílás nélkül üres lista.
 */
export function nyilaszaroPanelSorok(
  openings: readonly Pick<Opening, "id" | "kind" | "widthMm" | "heightMm" | "sillMm">[],
): KonszignacioSor[] {
  return nyilaszaroKonszignacio(
    openings.map((opening) => ({
      id: opening.id,
      kind: opening.kind,
      widthMm: opening.widthMm,
      heightMm: opening.heightMm,
      sillMm: opening.sillMm,
    })),
  );
}
