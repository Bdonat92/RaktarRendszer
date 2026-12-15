import type { ReactNode } from "react";

export type EszkozGomb = "kijeloles" | "fal" | "nyilaszaro" | "meret" | "tolas";

interface EszkozPalettaProps {
  aktiv: EszkozGomb | null;
  falEngedelyezve: boolean;
  onKijeloles: () => void;
  onFal: () => void;
  onNyilaszaro: () => void;
  onMeret: () => void;
  onTolas: () => void;
}

/** A mérőrajz a következő szelet. A bim/meres mappát ez a keret nem köti be. */
export function EszkozPaletta({
  aktiv,
  falEngedelyezve,
  onKijeloles,
  onFal,
  onNyilaszaro,
  onMeret,
  onTolas,
}: EszkozPalettaProps) {
  return (
    <div className="eszkoz-racs" role="toolbar" aria-label="Eszközök">
      <EszkozGombCella
        nev="Kijelölés"
        aktiv={aktiv === "kijeloles"}
        onClick={onKijeloles}
        ikon={<IkonKijeloles />}
      />
      <EszkozGombCella
        nev="Fal"
        aktiv={aktiv === "fal"}
        disabled={!falEngedelyezve}
        title={falEngedelyezve ? "Fal a kiválasztott eszközből" : "Válassz eszközt."}
        onClick={onFal}
        ikon={<IkonFal />}
      />
      <EszkozGombCella
        nev="Nyílászáró"
        aktiv={aktiv === "nyilaszaro"}
        onClick={onNyilaszaro}
        ikon={<IkonNyilaszaro />}
      />
      <EszkozGombCella
        nev="Méret"
        aktiv={aktiv === "meret"}
        title="A mérés a következő szelet."
        onClick={onMeret}
        ikon={<IkonMeret />}
      />
      <EszkozGombCella
        nev="Tolás"
        aktiv={aktiv === "tolas"}
        title="Húzd a rajzot."
        onClick={onTolas}
        ikon={<IkonTolas />}
      />
    </div>
  );
}

function EszkozGombCella({
  nev,
  aktiv,
  disabled,
  title,
  onClick,
  ikon,
}: {
  nev: string;
  aktiv: boolean;
  disabled?: boolean;
  title?: string;
  onClick: () => void;
  ikon: ReactNode;
}) {
  return (
    <button
      type="button"
      className={aktiv ? "eszkoz-gomb aktiv" : "eszkoz-gomb"}
      aria-pressed={aktiv}
      disabled={disabled}
      title={title ?? nev}
      onClick={onClick}
    >
      {ikon}
      <span>{nev}</span>
    </button>
  );
}

function IkonKijeloles() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M5 3.5l5.8 15.2 1.7-5.6 5.6-1.7L5 3.5z" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round" />
    </svg>
  );
}

function IkonFal() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 8h16v8H4z" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M9 8v8M15 8v8" stroke="currentColor" strokeWidth="1.4" />
    </svg>
  );
}

function IkonNyilaszaro() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M7 20V5h9v15" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M16 20A8 8 0 0 0 8 12" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </svg>
  );
}

function IkonMeret() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 16h16M4 13v6M20 13v6M8 16v-2M12 16v-3M16 16v-2" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
    </svg>
  );
}

function IkonTolas() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 4v16M4 12h16M12 4l-2.4 2.4M12 4l2.4 2.4M12 20l-2.4-2.4M12 20l2.4-2.4M4 12l2.4-2.4M4 12l2.4 2.4M20 12l-2.4-2.4M20 12l-2.4 2.4" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}
