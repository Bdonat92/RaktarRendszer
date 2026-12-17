/**
 * A látvány képcsomagja: szín, mélység, él. Mind data:image/png.
 * A függvény a képeket nem cseréli ki, a modellt nem érinti, kulcsot nem tesz a kérésbe.
 * A testet a Java kapja: szin, melyseg, el, szoveg.
 */

export const LATVANY_CSOMAG_HIBA = "A látvány képcsomagja nem teljes.";

export const LATVANY_MIN_PX = 64;
export const LATVANY_MAX_PX = 2048;

export interface LatvanyKepCsomag {
  szin: string;
  melyseg: string;
  el: string;
  szoveg: string;
}

/** JSON-kész kérés. Nincs benne kulcs, modell és mennyiség. */
export interface LatvanyKeres {
  szin: string;
  melyseg: string;
  el: string;
  szoveg: string;
}

const PNG_ALAIRAS = [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a];

/**
 * Ellenőrzi a három képet, és visszaadja a Java felé menő testet.
 * Hibás vagy eltérő méret, illetve nem PNG: ugyanaz a magyar hiba.
 * A visszaadott képek a kapott szövegek, újrarajzolás nélkül.
 */
export function latvanyCsomag(bemenet: LatvanyKepCsomag): LatvanyKeres {
  const szin = meret(bemenet?.szin);
  const melyseg = meret(bemenet?.melyseg);
  const el = meret(bemenet?.el);
  if (!szin || !melyseg || !el || typeof bemenet?.szoveg !== "string") {
    throw new Error(LATVANY_CSOMAG_HIBA);
  }
  if (
    szin.szelesseg !== melyseg.szelesseg
    || szin.szelesseg !== el.szelesseg
    || szin.magassag !== melyseg.magassag
    || szin.magassag !== el.magassag
    || !pxTartomany(szin.szelesseg)
    || !pxTartomany(szin.magassag)
  ) {
    throw new Error(LATVANY_CSOMAG_HIBA);
  }
  return {
    szin: bemenet.szin,
    melyseg: bemenet.melyseg,
    el: bemenet.el,
    szoveg: bemenet.szoveg,
  };
}

function pxTartomany(px: number): boolean {
  return px >= LATVANY_MIN_PX && px <= LATVANY_MAX_PX;
}

function meret(dataUrl: unknown): { szelesseg: number; magassag: number } | null {
  if (typeof dataUrl !== "string") return null;
  const talalat = /^data:image\/png;base64,([A-Za-z0-9+/=\s]+)$/.exec(dataUrl);
  if (!talalat) return null;
  const b64 = talalat[1].replace(/\s/g, "");
  if (b64.length < 32 || b64.length % 4 !== 0 || !/^[A-Za-z0-9+/]+={0,2}$/.test(b64)) return null;
  const bytes = dekodEleje(b64, 24);
  if (!bytes || bytes.length < 24) return null;
  for (let i = 0; i < PNG_ALAIRAS.length; i += 1) {
    if (bytes[i] !== PNG_ALAIRAS[i]) return null;
  }
  const hossz = u32(bytes, 8);
  const tipus = String.fromCharCode(bytes[12], bytes[13], bytes[14], bytes[15]);
  if (hossz !== 13 || tipus !== "IHDR") return null;
  const szelesseg = u32(bytes, 16);
  const magassag = u32(bytes, 20);
  if (szelesseg === null || magassag === null || szelesseg < 1 || magassag < 1) return null;
  return { szelesseg, magassag };
}

function dekodEleje(b64: string, bajt: number): Uint8Array | null {
  const karakter = Math.ceil(bajt / 3) * 4;
  try {
    const bin = atob(b64.slice(0, karakter));
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i += 1) bytes[i] = bin.charCodeAt(i);
    return bytes;
  } catch {
    return null;
  }
}

function u32(bytes: Uint8Array, offset: number): number | null {
  if (offset + 4 > bytes.length) return null;
  return bytes[offset] * 0x1000000
    + bytes[offset + 1] * 0x10000
    + bytes[offset + 2] * 0x100
    + bytes[offset + 3];
}
