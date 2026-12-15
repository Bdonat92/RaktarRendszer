import { kepernyoYModellbol, modellYKepernyorol } from "./hatter";

/** Üres vagy hibás PDF. A Java kinyerő ugyanezt dobja, a felület nem omlik össze. */
export const PDF_NEM_OLVASHATO = "A PDF nem olvasható.";

/** A megjelenített bittérkép ennyi DPI-ig mehet. A tárolt előnézet ennél kisebb maradhat. */
export const MEGJELENITETT_DPI_MAX = 300;

/**
 * A vektor a rajzolt fal alatt, halványan. A csúszka ennél lejjebb viheti, fölé nem.
 */
export const PDF_VEKTOR_ALPHA = 0.42;

export interface PdfHatterSzakasz {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

export interface PdfHatterValasz {
  ok?: boolean;
  /** A lap tetejének Y-ja user space-ben. A modell y = ez mínusz a vonal y-ja. */
  lapMagassag?: number;
  /** Tárolt előnézet képpont / PDF pont. A milliméter ehhez a rácshoz igazodik. */
  pxPerPont?: number;
  message?: string;
  vonalak?: readonly PdfHatterVonal[];
}

export interface PdfHatterVonal {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

export interface PdfHatterOlvasat {
  valasz: PdfHatterValasz | null;
  hiba: string | null;
}

export type HatterRajz = "vektor" | "raszter";

/** Vonal van: éles vektor. Nincs vonal: a raszter a háttér. */
export function hatterRajz(szakaszok: readonly PdfHatterSzakasz[]): HatterRajz {
  return szakaszok.length > 0 ? "vektor" : "raszter";
}

/**
 * A kért megjelenítési DPI, legfeljebb 300. A 0 a tárolt előnézetet kéri, új raszter nélkül.
 */
export function megjelenitettDpi(kert: number): number {
  if (!Number.isFinite(kert) || kert <= 0) return 0;
  return Math.min(MEGJELENITETT_DPI_MAX, Math.floor(kert));
}

/** A tárolt előnézet útvonala, vagy a megjelenítő bittérkép, ha a DPI pozitív. */
export function hatterKepUrl(kertDpi: number): string {
  const dpi = megjelenitettDpi(kertDpi);
  return dpi > 0 ? `/api/hatter-kep?dpi=${dpi}` : "/api/hatter-kep";
}

/**
 * PDF user space, +Y felfelé. A modell y = lapmagasság mínusz a PDF y, aztán a meglévő mmPerPixel.
 * Kótaszöveget nem ad vissza: csak a szakasz két végpontja.
 */
export function pdfPontMillimeter(
  xPont: number,
  yPont: number,
  lapMagassag: number,
  pxPerPont: number,
  mmPerPixel: number,
): { x: number; y: number } | null {
  if (!(mmPerPixel > 0) || !(pxPerPont > 0) || !Number.isFinite(lapMagassag)) return null;
  if (!Number.isFinite(xPont) || !Number.isFinite(yPont)) return null;
  const x = xPont * pxPerPont * mmPerPixel;
  const y = (lapMagassag - yPont) * pxPerPont * mmPerPixel;
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  return { x, y };
}

/** A lap vonalai modell-milliméterben. Üres vagy hibás válasz: üres lista, nem dob. */
export function pdfHatterSzakaszok(
  valasz: PdfHatterValasz | null | undefined,
  mmPerPixel: number,
): PdfHatterSzakasz[] {
  if (!valasz || valasz.ok !== true) return [];
  const lapMagassag = valasz.lapMagassag;
  const pxPerPont = valasz.pxPerPont;
  if (typeof lapMagassag !== "number" || typeof pxPerPont !== "number") return [];
  if (!Array.isArray(valasz.vonalak)) return [];
  const szakaszok: PdfHatterSzakasz[] = [];
  for (const vonal of valasz.vonalak) {
    if (!vonal) continue;
    const a = pdfPontMillimeter(vonal.x1, vonal.y1, lapMagassag, pxPerPont, mmPerPixel);
    const b = pdfPontMillimeter(vonal.x2, vonal.y2, lapMagassag, pxPerPont, mmPerPixel);
    if (!a || !b) continue;
    if (a.x === b.x && a.y === b.y) continue;
    szakaszok.push({ x1: a.x, y1: a.y, x2: b.x, y2: b.y });
  }
  return szakaszok;
}

/**
 * Üres vagy nem objektum válasz a magyar hibát adja. A `message` nélküli
 * `{ok:false}` nem hiba: nincs tárolt PDF, a raszter maradhat.
 */
export function pdfHatterOlvasas(body: unknown): PdfHatterOlvasat {
  if (body == null || typeof body !== "object") {
    return { valasz: null, hiba: PDF_NEM_OLVASHATO };
  }
  const row = body as PdfHatterValasz;
  if (row.ok !== true) {
    const message = typeof row.message === "string" && row.message.trim() ? row.message : null;
    return { valasz: null, hiba: message };
  }
  return { valasz: row, hiba: null };
}

/**
 * A vászon nagyítása oda-vissza. A milliméteres pont a skálától független.
 * Háttérnél a tárolt +Y lefelé (`yDown`), háttér nélkül az előjel a hívóé.
 */
export function millimetertNagyitas(
  pont: { x: number; y: number },
  scale: number,
  yDown: boolean,
): { x: number; y: number } {
  const ox = 120;
  const oy = 340;
  const sx = ox + pont.x * scale;
  const sy = kepernyoYModellbol(oy, pont.y, scale, yDown);
  return {
    x: (sx - ox) / scale,
    y: modellYKepernyorol(oy, sy, scale, yDown),
  };
}
