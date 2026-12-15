import {
  Children,
  cloneElement,
  isValidElement,
  useRef,
  useState,
  type CSSProperties,
  type PointerEvent as ReactPointerEvent,
  type ReactElement,
  type ReactNode,
} from "react";
import {
  dokkAPontbol,
  palettaDokkol,
  type DokkHely,
  type PalettaElrendezes,
  type PalettaId,
} from "./paletta";

export interface PalettaProps {
  id: PalettaId;
  cim: string;
  children: ReactNode;
  dokk?: DokkHely;
  style?: CSSProperties;
  huzva?: boolean;
  csukva?: boolean;
  onCsuk?: () => void;
  onFej?: (event: ReactPointerEvent<HTMLElement>) => void;
}

export function Paletta({ id, cim, children, dokk, style, huzva, csukva, onCsuk, onFej }: PalettaProps) {
  const osztaly = [
    "paletta",
    dokk === "lebeg" ? "lebeg" : "",
    id === "eszkozok" ? "paletta-eszkozok" : "",
    huzva ? "paletta-huzott" : "",
    csukva ? "csukva" : "",
  ].filter(Boolean).join(" ");
  return (
    <section className={osztaly} aria-label={cim} style={style} data-paletta={id}>
      <header className="paletta-fej" onPointerDown={onFej} title="Húzd balra, jobbra, alulra vagy lebegőnek">
        <span>{cim}</span>
        <button
          type="button"
          className="paletta-csuk"
          aria-expanded={!csukva}
          aria-label={csukva ? "Kinyitás" : "Becsukás"}
          onPointerDown={(event) => event.stopPropagation()}
          onClick={onCsuk}
        >
          {csukva ? "▸" : "▾"}
        </button>
      </header>
      {csukva ? null : <div className="paletta-test">{children}</div>}
    </section>
  );
}

interface Huzas {
  id: PalettaId;
  left: number;
  top: number;
  width: number;
}

export function PalettaTer({
  elrendezes,
  onElrendezes,
  children,
}: {
  elrendezes: PalettaElrendezes;
  onElrendezes: (kovetkezo: PalettaElrendezes) => void;
  children: ReactNode;
}) {
  const munkaRef = useRef<HTMLDivElement>(null);
  const [huzas, setHuzas] = useState<Huzas | null>(null);
  const [cel, setCel] = useState<DokkHely | null>(null);

  function huzasKezd(event: ReactPointerEvent<HTMLElement>, id: PalettaId) {
    if (event.button !== 0) return;
    const fej = event.currentTarget;
    const keret = fej.closest(".paletta");
    const munka = munkaRef.current;
    if (!(keret instanceof HTMLElement) || !munka) return;
    event.preventDefault();
    const doboz = keret.getBoundingClientRect();
    const eltolX = event.clientX - doboz.left;
    const eltolY = event.clientY - doboz.top;
    const szelesseg = doboz.width;
    const startX = event.clientX;
    const startY = event.clientY;
    fej.setPointerCapture(event.pointerId);
    let mozgott = false;

    const mozog = (ev: PointerEvent) => {
      if (!mozgott && Math.hypot(ev.clientX - startX, ev.clientY - startY) < 4) return;
      mozgott = true;
      const friss = munka.getBoundingClientRect();
      setCel(dokkCel(ev.clientX, ev.clientY, keret, friss));
      setHuzas({ id, left: ev.clientX - eltolX, top: ev.clientY - eltolY, width: szelesseg });
    };
    const fel = (ev: PointerEvent) => {
      fej.removeEventListener("pointermove", mozog);
      fej.removeEventListener("pointerup", fel);
      fej.removeEventListener("pointercancel", fel);
      setHuzas(null);
      setCel(null);
      if (!mozgott) return;
      const friss = munka.getBoundingClientRect();
      const dokk = dokkCel(ev.clientX, ev.clientY, keret, friss);
      onElrendezes(palettaDokkol(
        elrendezes,
        id,
        dokk,
        ev.clientX - friss.left - eltolX,
        ev.clientY - friss.top - eltolY,
      ));
    };
    fej.addEventListener("pointermove", mozog);
    fej.addEventListener("pointerup", fel);
    fej.addEventListener("pointercancel", fel);
  }

  const csoport: Record<DokkHely, ReactElement[]> = { bal: [], jobb: [], alul: [], lebeg: [] };
  const rajz: ReactNode[] = [];
  const nezet: ReactNode[] = [];

  Children.forEach(children, (child) => {
    if (!isValidElement(child)) return;
    if (child.type === Paletta) {
      const id = (child.props as PalettaProps).id;
      const hely = elrendezes[id];
      const style: CSSProperties | undefined = huzas?.id === id
        ? { position: "fixed", left: huzas.left, top: huzas.top, width: huzas.width, zIndex: 60, margin: 0 }
        : hely.dokk === "lebeg"
          ? { left: hely.x, top: hely.y }
          : undefined;
      csoport[hely.dokk].push(cloneElement(child, {
        dokk: hely.dokk,
        style,
        huzva: huzas?.id === id,
        onFej: (event: ReactPointerEvent<HTMLElement>) => huzasKezd(event, id),
      }));
      return;
    }
    if (child.type === "div" && nezetOsztaly(child.props)) nezet.push(child);
    else rajz.push(child);
  });

  function rendez(dokk: DokkHely): ReactElement[] {
    return csoport[dokk].slice().sort((a, b) => (
      elrendezes[(a.props as PalettaProps).id].sorrend - elrendezes[(b.props as PalettaProps).id].sorrend
    ));
  }

  return (
    <div className={huzas ? "munka huz" : "munka"} ref={munkaRef}>
      {dokkSav("bal", "dokk-bal", rendez("bal"), cel)}
      <div className="rajz">{rajz}</div>
      {dokkSav("jobb", "dokk-jobb", rendez("jobb"), cel)}
      {dokkSav("alul", "dokk-alul", rendez("alul"), cel)}
      {nezet}
      <div className="lebeg-retegg">{rendez("lebeg")}</div>
    </div>
  );
}

function dokkSav(dokk: DokkHely, osztaly: string, lista: ReactElement[], cel: DokkHely | null) {
  const ures = lista.length === 0;
  return (
    <div
      className={`dokk ${osztaly}${ures ? " dokk-ures" : ""}${cel === dokk ? " dokk-cel" : ""}`}
      data-dokk={dokk}
    >
      {lista}
    </div>
  );
}

function nezetOsztaly(props: unknown): boolean {
  if (!props || typeof props !== "object" || !("className" in props)) return false;
  const osztaly = (props as { className?: unknown }).className;
  return typeof osztaly === "string" && osztaly.split(/\s+/).includes("view-wrap");
}

function dokkCel(clientX: number, clientY: number, sajat: HTMLElement, origin: DOMRect): DokkHely {
  for (const el of document.elementsFromPoint(clientX, clientY)) {
    if (sajat.contains(el)) continue;
    const zona = el.closest("[data-dokk]");
    if (!(zona instanceof HTMLElement) || sajat.contains(zona)) continue;
    const jel = zona.dataset.dokk;
    if (jel === "bal" || jel === "jobb" || jel === "alul") return jel;
  }
  return dokkAPontbol(clientX - origin.left, clientY - origin.top, origin.width, origin.height);
}
