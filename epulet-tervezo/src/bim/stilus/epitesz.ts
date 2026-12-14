import "./epitesz.css";

/** Osztálynevek az epitesz.css fájlhoz. A kijelölt fal az `fal` és `falKijelolt` együtt. */
export const epiteszOsztaly = {
  lap: "epitesz-lap",
  racs: "epitesz-racs",
  fal: "epitesz-fal",
  falKijelolt: "epitesz-fal-kijelolt",
  helyisegFelirat: "epitesz-helyiseg-felirat",
} as const;

export type EpiteszOsztaly = (typeof epiteszOsztaly)[keyof typeof epiteszOsztaly];

/**
 * Falpoligon: hideg szürke kitöltés, vékony sötét kontúr.
 * A kijelölés kék kiemelés, továbbra is vékony vonallal.
 */
export const falStilus = {
  kitoltes: "#dde1e6",
  kontur: "#24292f",
  konturPx: 1,
  kijeloltKitoltes: "#c5d0e0",
  kijeloltKiemeles: "#1d4e89",
  kijeloltKonturPx: 1.5,
} as const;

export type FalStilus = typeof falStilus;
