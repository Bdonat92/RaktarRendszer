import {
  LATVANY_FELIRAT,
  LATVANY_KORNYEZET_CIMKE,
  LATVANY_NAPSZAK_CIMKE,
  LATVANY_STILUS_CIMKE,
} from "./latvanyFelulet";
import {
  LATVANY_KORNYEZETEK,
  LATVANY_NAPSZAKOK,
  LATVANY_STILUSOK,
  type LatvanyKornyezet,
  type LatvanyNapszak,
  type LatvanyStilus,
} from "../bim/latvany";

interface LatvanyPanelProps {
  stilus: LatvanyStilus;
  napszak: LatvanyNapszak;
  kornyezet: LatvanyKornyezet;
  kepUrl: string | null;
  onStilus: (stilus: LatvanyStilus) => void;
  onNapszak: (napszak: LatvanyNapszak) => void;
  onKornyezet: (kornyezet: LatvanyKornyezet) => void;
  onLetolt?: () => void;
}

/** Stílus, napszak, környezet. Másik érték ugyanazt a végpontot kéri. Külön módosító gomb nincs. */
export function LatvanyPanel({
  stilus,
  napszak,
  kornyezet,
  kepUrl,
  onStilus,
  onNapszak,
  onKornyezet,
  onLetolt,
}: LatvanyPanelProps) {
  return (
    <section className="room latvany-panel" aria-label="Látványterv">
      <h2>Látványterv</h2>
      <label>
        Stílus
        <select aria-label="Stílus" value={stilus} onChange={(event) => onStilus(event.target.value as LatvanyStilus)}>
          {LATVANY_STILUSOK.map((id) => (
            <option key={id} value={id}>{LATVANY_STILUS_CIMKE[id]}</option>
          ))}
        </select>
      </label>
      <label>
        Napszak
        <select aria-label="Napszak" value={napszak} onChange={(event) => onNapszak(event.target.value as LatvanyNapszak)}>
          {LATVANY_NAPSZAKOK.map((id) => (
            <option key={id} value={id}>{LATVANY_NAPSZAK_CIMKE[id]}</option>
          ))}
        </select>
      </label>
      <label>
        Környezet
        <select aria-label="Környezet" value={kornyezet} onChange={(event) => onKornyezet(event.target.value as LatvanyKornyezet)}>
          {LATVANY_KORNYEZETEK.map((id) => (
            <option key={id} value={id}>{LATVANY_KORNYEZET_CIMKE[id]}</option>
          ))}
        </select>
      </label>
      {kepUrl ? (
        <figure className="latvany-kep-keret">
          <img className="latvany-kep" src={kepUrl} alt={LATVANY_FELIRAT} />
          <figcaption className="latvany-felirat">{LATVANY_FELIRAT}</figcaption>
          {onLetolt ? (
            <button type="button" onClick={onLetolt}>Letöltés</button>
          ) : null}
        </figure>
      ) : null}
    </section>
  );
}
