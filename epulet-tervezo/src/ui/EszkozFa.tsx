import { useMemo, useState } from "react";
import type { EszkozSor } from "../model/eszkoz";
import { eszkozFaAgak, szurEszkozFa } from "./katalogusFa";

interface EszkozFaProps {
  eszkozok: readonly EszkozSor[];
  value: number | null;
  nyitott: ReadonlySet<string>;
  onChange: (id: number) => void;
  onAg: (section: string) => void;
}

/** A katalógus nyitható fája. Nincs beépített falazó gomb: a tétel a program eszköze. */
export function EszkozFa({ eszkozok, value, nyitott, onChange, onAg }: EszkozFaProps) {
  const [kereso, setKereso] = useState("");
  const agak = useMemo(() => eszkozFaAgak(eszkozok), [eszkozok]);
  const talalat = useMemo(() => szurEszkozFa(agak, kereso), [agak, kereso]);
  const szures = kereso.trim().length > 0;

  return (
    <div className="eszkoz-fa">
      <label className="field eszkoz-field">
        Keresés
        <input
          aria-label="Keresés"
          value={kereso}
          onChange={(event) => setKereso(event.target.value)}
        />
      </label>
      {talalat.uzenet ? <p>{talalat.uzenet}</p> : null}
      {talalat.agak.length > 0 ? (
        <ul role="tree" aria-label="Eszközfa">
          {talalat.agak.map((ag) => {
            const nyitva = szures || nyitott.has(ag.section);
            return (
              <li key={ag.section} role="treeitem" aria-expanded={nyitva}>
                <button type="button" onClick={() => onAg(ag.section)}>
                  {nyitva ? "▾" : "▸"} {ag.section}
                </button>
                {nyitva ? (
                  <ul role="group" className="fa-level">
                    {ag.items.map((item) => (
                      <li key={item.id} role="none">
                        <button
                          type="button"
                          role="treeitem"
                          aria-selected={item.id === value}
                          className={item.id === value ? "aktiv" : ""}
                          onClick={() => onChange(item.id)}
                        >
                          {item.name}
                        </button>
                      </li>
                    ))}
                  </ul>
                ) : null}
              </li>
            );
          })}
        </ul>
      ) : null}
    </div>
  );
}
