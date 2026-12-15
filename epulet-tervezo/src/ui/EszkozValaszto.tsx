import { useMemo } from "react";
import { groupEszkozok, type EszkozSor } from "../model/eszkoz";

interface EszkozValasztoProps {
  eszkozok: readonly EszkozSor[];
  value: number | null;
  onChange: (id: number | null) => void;
}

/** A program eszkozok katalógusa a groupDevices szakaszai szerint. Nem kézi azonosító. */
export function EszkozValaszto({ eszkozok, value, onChange }: EszkozValasztoProps) {
  const groups = useMemo(() => groupEszkozok(eszkozok), [eszkozok]);
  const known = value != null && eszkozok.some((item) => item.id === value);
  return (
    <label className="field eszkoz-field">
      Eszköz
      <select
        aria-label="Eszköz"
        value={value == null ? "" : String(value)}
        onChange={(event) => {
          const text = event.target.value;
          onChange(text ? Number(text) : null);
        }}
      >
        <option value="">Nincs eszköz</option>
        {value != null && !known ? <option value={String(value)}>Eszköz {value}</option> : null}
        {groups.map((group) => (
          <optgroup key={group.section} label={group.section}>
            {group.items.map((item) => (
              <option key={item.id} value={item.id}>{item.name}</option>
            ))}
          </optgroup>
        ))}
      </select>
    </label>
  );
}
