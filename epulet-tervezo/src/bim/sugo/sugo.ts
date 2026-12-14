/** Rövid súgó a terv állapota szerint. A felület ezekből választ. */
export const sugo = {
  uresTerv: "Üres terv.",
  nincsEszkoz: "Nincs kiválasztott eszköz.",
  butorKijelolve: "A bútor mérete szerkeszthető, húzással mozgatható.",
  helyisegZarva: "A helyiség zárva.",
} as const;

export type SugoKulcs = keyof typeof sugo;
