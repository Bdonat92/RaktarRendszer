/**
 * A lap SVG mentésének az útja: blob, letöltési név, kattintás az ablakban.
 * Külső böngészőt nem nyit. A séta PNG-je ugyanezen az úton megy le.
 */
export function bongeszoLetoltes(tartalom: Blob, fajlnev: string): void {
  const url = URL.createObjectURL(tartalom);
  const link = document.createElement("a");
  link.href = url;
  link.download = fajlnev;
  document.body.appendChild(link);
  link.click();
  window.setTimeout(() => {
    link.remove();
    URL.revokeObjectURL(url);
  }, 1500);
}

/** data URL-ből blob, hogy a PNG ugyanazzal a letöltéssel menjen, mint a lap SVG. */
export function adatUrlBlob(adat: string, tipus: string): Blob {
  const vesszo = adat.indexOf(",");
  const b64 = vesszo >= 0 ? adat.slice(vesszo + 1) : adat;
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i += 1) bytes[i] = bin.charCodeAt(i);
  return new Blob([bytes], { type: tipus });
}
