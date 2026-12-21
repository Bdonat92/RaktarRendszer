import { useEffect, useRef, useState } from "react";
import { RETEGEK, type Reteg, type RetegLathatosag } from "../bim/szint";
import type { ElectricalDevice, Route } from "../model/types";
import type { ButorKind } from "./butor";
import { butorCimke } from "./butor";
import {
  EXPORT_TETELEK,
  FAJL_TOVABBI,
  FELULET_TETELEK,
  GEPESZET_TETELEK,
  KEP_MENTES,
  MENU_SAV,
  NYILASZARO_TETELEK,
  VILLAMOS_TETELEK,
  escapeMuvelet,
  menuAllapot,
  type MenuId,
} from "./menu";

const RETEG_CIMKE: Record<Reteg, string> = {
  FAL: "Fal",
  NYILAS: "Nyílás",
  FELULET: "Felület",
  VILLAMOS: "Villamos",
  GEPESZET: "Gépészet",
  TETO: "Tető",
  BERENDEZES: "Berendezés",
};

const BERENDEZES: { kind: ButorKind; cimke: string }[] = [
  { kind: "AGY", cimke: butorCimke("AGY") },
  { kind: "KANAPE", cimke: butorCimke("KANAPE") },
  { kind: "SZEKRENY", cimke: butorCimke("SZEKRENY") },
  { kind: "LAMPATEST", cimke: butorCimke("LAMPATEST") },
  { kind: "ASZTAL", cimke: butorCimke("ASZTAL") },
  { kind: "SZEK", cimke: butorCimke("SZEK") },
  { kind: "KAD", cimke: butorCimke("KAD") },
  { kind: "SAROKKAD", cimke: butorCimke("SAROKKAD") },
  { kind: "FALIWC", cimke: butorCimke("FALIWC") },
  { kind: "ALLOWC", cimke: butorCimke("ALLOWC") },
  { kind: "ZUHANYZO", cimke: butorCimke("ZUHANYZO") },
  { kind: "FURDOBUTOR", cimke: butorCimke("FURDOBUTOR") },
  { kind: "KEZMOSO", cimke: butorCimke("KEZMOSO") },
  { kind: "DUPLAKEZMOSO", cimke: butorCimke("DUPLAKEZMOSO") },
  { kind: "CSAP", cimke: butorCimke("CSAP") },
  { kind: "ALSOSZEKRENY", cimke: butorCimke("ALSOSZEKRENY") },
  { kind: "FELSOSZEKRENY", cimke: butorCimke("FELSOSZEKRENY") },
  { kind: "KAMRASZEKRENY", cimke: butorCimke("KAMRASZEKRENY") },
  { kind: "MUNKALAP", cimke: butorCimke("MUNKALAP") },
  { kind: "MOSOGATO", cimke: butorCimke("MOSOGATO") },
  { kind: "TUZHELY", cimke: butorCimke("TUZHELY") },
  { kind: "SUTO", cimke: butorCimke("SUTO") },
  { kind: "HUTO", cimke: butorCimke("HUTO") },
  { kind: "MOSOGATOGEP", cimke: butorCimke("MOSOGATOGEP") },
  { kind: "PARAELSZIVO", cimke: butorCimke("PARAELSZIVO") },
];

type Tool = "kijeloles" | "fal" | "ajto" | "ablak" | "festes" | "burkolat" | "dugalj" | "nyomvonal" | "butor" | "szerelveny" | "lepcso" | "piller" | "tengely" | "meret" | "tolas" | "metszet";
type DeviceKind = ElectricalDevice["kind"];
type RouteSystem = Route["system"];

interface SzintGomb {
  id: string;
  name: string;
}

export interface MenuSavProps {
  status: string;
  tool: Tool;
  butorKind: ButorKind | null;
  electricalKind: DeviceKind;
  routeSystem: RouteSystem;
  szintek: readonly SzintGomb[];
  aktivSzintId: string;
  retegek: RetegLathatosag;
  mutat3d: boolean;
  kotak: boolean;
  alaprajzVan: boolean;
  rajzol: boolean;
  draftHossz: number;
  /** Nyitott fal-gumivonal: az Escape azt dobja el, a menüt nem zárja. */
  gumiAktiv: boolean;
  /** Séta vagy bemutató: az Escape a lapra lép, a gumivonalat nem dobja el. */
  setaAktiv: boolean;
  bemutato: boolean;
  /** Séta vagy bemutató: a pillanatnyi kamera PNG-je. */
  kepMentes: boolean;
  onKepMentes: () => void;
  onKijeloles: () => void;
  onFal: () => void;
  onNyilaszaro: (id: "ajto" | "ablak") => void;
  onFelulet: (id: "festes" | "burkolat") => void;
  onButor: (kind: ButorKind) => void;
  onLepcso: () => void;
  onPiller: () => void;
  onTengely: () => void;
  onVillamos: (kind: DeviceKind) => void;
  onVillamosSzakag: () => void;
  onVillamosAtvetel: () => void;
  onVillamosNyomvonal: () => void;
  onGepeszet: (system: "VIZ" | "LEFOLYO" | "FUTES" | "SZELLOZES") => void;
  onGepeszetSzakag: () => void;
  onKesz: () => void;
  onMegse: () => void;
  onAlaprajz: (file: File) => void;
  onExportJson: () => void;
  onExportGltf: () => void;
  onLapLetoltes: () => void;
  onIfcLetoltes: () => void;
  onImportJson: (file: File) => void;
  onMinta: () => void;
  onUj: () => void;
  onIllesztes: () => void;
  onTeljesKepernyo: () => void;
  onSzint: (id: string) => void;
  onReteg: (reteg: Reteg) => void;
  on3d: () => void;
  onBemutato: () => void;
  /** Séta közben látványt kér. Séta nélkül a státusz szól, kérés nem indul. */
  onLatvany: () => void;
  onVissza: () => void;
  onKotak: () => void;
  onMetszet: () => void;
  onFalJelolt: () => void;
  onVisszavon: () => void;
  onUjra: () => void;
  onMasolas: () => void;
  onTukrozes: () => void;
}

export function MenuSav(props: MenuSavProps) {
  const [nyitott, setNyitott] = useState<MenuId | null>(null);
  const [almenu, setAlmenu] = useState<string | null>(null);
  const gyoker = useRef<HTMLElement>(null);
  const alaprajzRef = useRef<HTMLInputElement>(null);
  const importRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!nyitott) return;
    const onPointer = (event: PointerEvent) => {
      if (!gyoker.current?.contains(event.target as Node)) {
        setNyitott(menuAllapot(nyitott, { tipus: "escape" }));
        setAlmenu(null);
      }
    };
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return;
      const cel = escapeMuvelet(props.gumiAktiv, props.setaAktiv);
      if (cel === "gumi" || cel === "seta") return;
      event.preventDefault();
      event.stopPropagation();
      setNyitott(menuAllapot(nyitott, { tipus: "escape" }));
      setAlmenu(null);
    };
    document.addEventListener("pointerdown", onPointer);
    window.addEventListener("keydown", onKey, true);
    return () => {
      document.removeEventListener("pointerdown", onPointer);
      window.removeEventListener("keydown", onKey, true);
    };
  }, [nyitott, props.gumiAktiv, props.setaAktiv]);

  useEffect(() => {
    if (!props.bemutato) return;
    setNyitott(null);
    setAlmenu(null);
  }, [props.bemutato]);

  function nyit(id: MenuId) {
    setNyitott(menuAllapot(nyitott, { tipus: "kattintas", id }));
    setAlmenu(null);
  }

  function allas(id: MenuId) {
    const kovetkezo = menuAllapot(nyitott, { tipus: "allas", id });
    if (kovetkezo === nyitott) return;
    setNyitott(kovetkezo);
    setAlmenu(null);
  }

  function zar() {
    setNyitott(menuAllapot(nyitott, { tipus: "tetel" }));
    setAlmenu(null);
  }

  function fajlParancs(cimke: string) {
    if (cimke === FAJL_TOVABBI[0]) props.onMinta();
    else if (cimke === FAJL_TOVABBI[1]) props.onUj();
    else props.onIllesztes();
    zar();
  }

  if (props.bemutato) {
    return (
      <header className="menu-sav" ref={gyoker}>
        <nav className="menu-sor" aria-label="Terv menü">
          <div className="menu">
            <button
              type="button"
              className={nyitott === "fajl" ? "aktiv" : ""}
              aria-expanded={nyitott === "fajl"}
              aria-haspopup="true"
              onClick={() => nyit("fajl")}
            >
              Fájl
            </button>
            {nyitott === "fajl" ? (
              <ul className="menu-lista" role="menu">
                <li>
                  <button type="button" role="menuitem" onClick={() => { props.onKepMentes(); zar(); }}>
                    {KEP_MENTES}
                  </button>
                </li>
              </ul>
            ) : null}
          </div>
        </nav>
        <button type="button" className="menu-vissza" onClick={props.onVissza}>Vissza</button>
        <span className="status">{props.status}</span>
      </header>
    );
  }

  return (
    <header className="menu-sav" ref={gyoker}>
      <span className="brand">Épület tervező</span>
      <nav className="menu-sor" aria-label="Terv menü">
        {MENU_SAV.map((menu) => (
          <div className="menu" key={menu.id} onMouseEnter={() => allas(menu.id)}>
            <button
              type="button"
              className={nyitott === menu.id ? "aktiv" : ""}
              aria-expanded={nyitott === menu.id}
              aria-haspopup="true"
              onClick={() => nyit(menu.id)}
            >
              {menu.cimke}
            </button>
            {nyitott === menu.id ? (
              <ul className="menu-lista" role="menu">
                {menu.id === "fajl" ? (
                  <>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { zar(); alaprajzRef.current?.click(); }}>
                        {menu.tetelek[0]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" aria-expanded={almenu === "export"} onClick={() => setAlmenu(almenu === "export" ? null : "export")}>
                        {menu.tetelek[1]}
                      </button>
                      {almenu === "export" ? (
                        <ul className="almenu-belul">
                          <li><button type="button" onClick={() => { props.onExportJson(); zar(); }}>{EXPORT_TETELEK[0]}</button></li>
                          <li><button type="button" onClick={() => { props.onExportGltf(); zar(); }}>{EXPORT_TETELEK[1]}</button></li>
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button type="button" role="menuitem" aria-expanded={almenu === "import"} onClick={() => setAlmenu(almenu === "import" ? null : "import")}>
                        {menu.tetelek[2]}
                      </button>
                      {almenu === "import" ? (
                        <ul className="almenu-belul">
                          <li><button type="button" onClick={() => { zar(); importRef.current?.click(); }}>{EXPORT_TETELEK[0]}</button></li>
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { props.onLapLetoltes(); zar(); }}>
                        {menu.tetelek[3]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { props.onIfcLetoltes(); zar(); }}>
                        {menu.tetelek[4]}
                      </button>
                    </li>
                    {props.kepMentes ? (
                      <li>
                        <button type="button" role="menuitem" onClick={() => { props.onKepMentes(); zar(); }}>
                          {KEP_MENTES}
                        </button>
                      </li>
                    ) : null}
                    <li className="menu-elvalaszto" role="separator" />
                    {FAJL_TOVABBI.map((cimke) => (
                      <li key={cimke}>
                        <button type="button" role="menuitem" onClick={() => fajlParancs(cimke)}>{cimke}</button>
                      </li>
                    ))}
                  </>
                ) : null}
                {menu.id === "szerkesztes" ? (
                  <>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className="menu-parancs"
                        aria-keyshortcuts="Control+Z"
                        onClick={() => { props.onVisszavon(); zar(); }}
                      >
                        <span>{menu.tetelek[0]}</span>
                        <span className="menu-billentyu">Ctrl+Z</span>
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className="menu-parancs"
                        aria-keyshortcuts="Control+Y"
                        onClick={() => { props.onUjra(); zar(); }}
                      >
                        <span>{menu.tetelek[1]}</span>
                        <span className="menu-billentyu">Ctrl+Y</span>
                      </button>
                    </li>
                    <li className="menu-elvalaszto" role="separator" />
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => { props.onMasolas(); zar(); }}
                      >
                        {menu.tetelek[2]}
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => { props.onTukrozes(); zar(); }}
                      >
                        {menu.tetelek[3]}
                      </button>
                    </li>
                  </>
                ) : null}
                {menu.id === "epites" ? (
                  <>
                    <li>
                      <button type="button" role="menuitem" className={props.tool === "kijeloles" ? "aktiv" : ""} onClick={() => { props.onKijeloles(); zar(); }}>
                        {menu.tetelek[0]}
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "fal" ? "aktiv" : ""}
                        title="Fal a katalógus fájából, két ponttal."
                        onClick={() => { props.onFal(); zar(); }}
                      >
                        {menu.tetelek[1]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" className={props.tool === "ajto" || props.tool === "ablak" ? "aktiv" : ""} aria-expanded={almenu === "nyilas"} onClick={() => setAlmenu(almenu === "nyilas" ? null : "nyilas")}>
                        {menu.tetelek[2]}
                      </button>
                      {almenu === "nyilas" ? (
                        <ul className="almenu-belul">
                          {NYILASZARO_TETELEK.map((tetel) => (
                            <li key={tetel.id}>
                              <button type="button" className={props.tool === tetel.id ? "aktiv" : ""} onClick={() => { props.onNyilaszaro(tetel.id); zar(); }}>
                                {tetel.cimke}
                              </button>
                            </li>
                          ))}
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button type="button" role="menuitem" className={props.tool === "festes" || props.tool === "burkolat" ? "aktiv" : ""} aria-expanded={almenu === "felulet"} onClick={() => setAlmenu(almenu === "felulet" ? null : "felulet")}>
                        {menu.tetelek[3]}
                      </button>
                      {almenu === "felulet" ? (
                        <ul className="almenu-belul">
                          {FELULET_TETELEK.map((tetel) => (
                            <li key={tetel.id}>
                              <button type="button" className={props.tool === tetel.id ? "aktiv" : ""} onClick={() => { props.onFelulet(tetel.id); zar(); }}>
                                {tetel.cimke}
                              </button>
                            </li>
                          ))}
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "lepcso" ? "aktiv" : ""}
                        onClick={() => { props.onLepcso(); zar(); }}
                      >
                        {menu.tetelek[4]}
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "piller" ? "aktiv" : ""}
                        onClick={() => { props.onPiller(); zar(); }}
                      >
                        {menu.tetelek[5]}
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "tengely" ? "aktiv" : ""}
                        title="Shift nélkül függőleges betű, Shift mellett vízszintes szám."
                        onClick={() => { props.onTengely(); zar(); }}
                      >
                        {menu.tetelek[6]}
                      </button>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        disabled={!props.alaprajzVan}
                        title={props.alaprajzVan ? "Faljelöltek a betöltött alaprajzról" : "Nincs betöltött alaprajz."}
                        onClick={() => { props.onFalJelolt(); zar(); }}
                      >
                        {menu.tetelek[7]}
                      </button>
                    </li>
                  </>
                ) : null}
                {menu.id === "berendezes" ? BERENDEZES.map((tetel) => (
                  <li key={tetel.kind}>
                    <button
                      type="button"
                      role="menuitem"
                      className={props.tool === "butor" && props.butorKind === tetel.kind ? "aktiv" : ""}
                      onClick={() => { props.onButor(tetel.kind); zar(); }}
                    >
                      {tetel.cimke}
                    </button>
                  </li>
                )) : null}
                {menu.id === "szakag" ? (
                  <>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "dugalj" || (props.tool === "nyomvonal" && props.routeSystem === "VILLAMOS") ? "aktiv" : ""}
                        aria-expanded={almenu === "villamos"}
                        onClick={() => { props.onVillamosSzakag(); setAlmenu(almenu === "villamos" ? null : "villamos"); }}
                      >
                        {menu.tetelek[0]}
                      </button>
                      {almenu === "villamos" ? (
                        <ul className="almenu-belul">
                          {VILLAMOS_TETELEK.map((tetel) => (
                            <li key={tetel.id}>
                              <button
                                type="button"
                                className={props.tool === "dugalj" && props.electricalKind === tetel.id ? "aktiv" : ""}
                                onClick={() => { props.onVillamos(tetel.id); zar(); }}
                              >
                                {tetel.cimke}
                              </button>
                            </li>
                          ))}
                          <li>
                            <button type="button" onClick={() => { props.onVillamosAtvetel(); zar(); }}>
                              Villamos átvétele
                            </button>
                          </li>
                          <li>
                            <button type="button" className={props.tool === "nyomvonal" && props.routeSystem === "VILLAMOS" ? "aktiv" : ""} onClick={() => { props.onVillamosNyomvonal(); zar(); }}>
                              Nyomvonal
                            </button>
                          </li>
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "szerelveny" || (props.tool === "nyomvonal" && props.routeSystem !== "VILLAMOS") ? "aktiv" : ""}
                        aria-expanded={almenu === "gepeszet"}
                        onClick={() => { props.onGepeszetSzakag(); setAlmenu(almenu === "gepeszet" ? null : "gepeszet"); }}
                      >
                        {menu.tetelek[1]}
                      </button>
                      {almenu === "gepeszet" ? (
                        <ul className="almenu-belul">
                          {GEPESZET_TETELEK.map((tetel) => (
                            <li key={tetel.id}>
                              <button
                                type="button"
                                className={props.tool === "nyomvonal" && props.routeSystem === tetel.id ? "aktiv" : ""}
                                onClick={() => { props.onGepeszet(tetel.id); zar(); }}
                              >
                                {tetel.cimke}
                              </button>
                            </li>
                          ))}
                        </ul>
                      ) : null}
                    </li>
                  </>
                ) : null}
                {menu.id === "nezet" ? (
                  <>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { props.onTeljesKepernyo(); zar(); }}>
                        {menu.tetelek[0]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" aria-expanded={almenu === "szint"} onClick={() => setAlmenu(almenu === "szint" ? null : "szint")}>
                        {menu.tetelek[1]}
                      </button>
                      {almenu === "szint" ? (
                        <ul className="almenu-belul">
                          {props.szintek.map((szint) => (
                            <li key={szint.id}>
                              <button type="button" className={szint.id === props.aktivSzintId ? "aktiv" : ""} onClick={() => { props.onSzint(szint.id); zar(); }}>
                                {szint.name}
                              </button>
                            </li>
                          ))}
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button type="button" role="menuitem" aria-expanded={almenu === "reteg"} onClick={() => setAlmenu(almenu === "reteg" ? null : "reteg")}>
                        {menu.tetelek[2]}
                      </button>
                      {almenu === "reteg" ? (
                        <ul className="almenu-belul">
                          {RETEGEK.map((reteg) => (
                            <li key={reteg}>
                              <label className="menu-jelolo">
                                <input type="checkbox" checked={props.retegek[reteg]} onChange={() => props.onReteg(reteg)} />
                                {RETEG_CIMKE[reteg]}
                              </label>
                            </li>
                          ))}
                        </ul>
                      ) : null}
                    </li>
                    <li>
                      <button type="button" role="menuitem" className={props.mutat3d ? "aktiv" : ""} aria-pressed={props.mutat3d} onClick={() => { props.on3d(); zar(); }}>
                        {menu.tetelek[3]}
                      </button>
                    </li>
                    <li>
                      <label className="menu-jelolo">
                        <input type="checkbox" checked={props.kotak} onChange={() => props.onKotak()} />
                        {menu.tetelek[4]}
                      </label>
                    </li>
                    <li>
                      <button
                        type="button"
                        role="menuitem"
                        className={props.tool === "metszet" ? "aktiv" : ""}
                        title="Két kattintás a metszetvonal két vége."
                        onClick={() => { props.onMetszet(); zar(); }}
                      >
                        {menu.tetelek[5]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { props.onBemutato(); zar(); }}>
                        {menu.tetelek[6]}
                      </button>
                    </li>
                    <li>
                      <button type="button" role="menuitem" onClick={() => { props.onLatvany(); zar(); }}>
                        {menu.tetelek[7]}
                      </button>
                    </li>
                  </>
                ) : null}
              </ul>
            ) : null}
          </div>
        ))}
      </nav>
      {props.rajzol ? (
        <div className="menu-akciok">
          <button type="button" onClick={props.onKesz} disabled={props.tool === "fal" ? props.draftHossz < 1 : props.draftHossz < 2}>Kész</button>
          <button type="button" onClick={props.onMegse} disabled={props.draftHossz === 0}>Mégse</button>
        </div>
      ) : null}
      <span className="status">{props.status}</span>
      <input
        ref={alaprajzRef}
        className="rejtett-fajl"
        type="file"
        accept="image/png,image/jpeg,.png,.jpg,.jpeg,application/pdf,.pdf"
        onChange={(event) => {
          const file = event.target.files?.[0];
          event.target.value = "";
          if (file) props.onAlaprajz(file);
        }}
      />
      <input
        ref={importRef}
        className="rejtett-fajl"
        type="file"
        accept="application/json,.json"
        onChange={(event) => {
          const file = event.target.files?.[0];
          event.target.value = "";
          if (file) props.onImportJson(file);
        }}
      />
    </header>
  );
}
