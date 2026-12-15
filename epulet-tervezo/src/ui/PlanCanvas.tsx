import { useEffect, useRef, useState, type MouseEvent as ReactMouseEvent, type PointerEvent as ReactPointerEvent } from "react";
import type { FalJelolt } from "../bim/felismeres";
import { epiteszOsztaly } from "../bim/stilus/epitesz";
import { fogopontok, type Fogopont } from "../bim/fogopont/fogopont";
import { meresElonezetRajz, meresFelirata, meresFeliratHelye, meresTalalat } from "../bim/meres/gesztus";
import { falRetegSavok } from "../bim/retegrad";
import { falRetegSavPoligonok, modelBounds, outlineLoops, segmentFootprint, snapWorld, wallFootprints, wallSegments } from "../model/geometry";
import { hitPlan, type DragHit } from "../model/selection";
import type { BuildingModel, Meres, Point, Room } from "../model/types";
import { szerelvenyTalalat, teglalapSarkok } from "../bim/gepeszet/szerelveny";
import { butorTalalat, butorVonalrajz, type Butor } from "./butor";
import { lepcsoRajz, lepcsoTalalat, pillerRajz, pillerTalalat, type Lepcso, type Piller } from "./szerkezet";
import { hatterModellKerete, hatterYElojel, kepernyoYModellbol, lapIllesztes, modellYKepernyorol, type HatterKeret } from "./hatter";
import { hatterRajz, PDF_VEKTOR_ALPHA, type PdfHatterSzakasz } from "./pdfHatter";
import { helyisegBelyegSorok } from "./helyisegBelyeg";
import { metszetRajzok, metszetTalalat, type MetszetVeg, type MetszetVonal } from "../bim/metszet";
import { tengelyKotak, tengelyNezetKeret, tengelyValasztas, tengelyVonalak, type TengelyVonal } from "../bim/tengely";
import { kotaRajzok, type KotaRajz } from "./lapNezet";

export interface PlanBackground {
  image: CanvasImageSource;
  widthPx: number;
  heightPx: number;
  mmPerPixel: number;
}

export interface DraftPoint {
  x: number;
  y: number;
  nodeId: string | null;
}

interface View {
  scale: number;
  ox: number;
  oy: number;
  /** Háttér alatt a tárolt +Y lefelé látszik. Háttér nélkül hamis, a minta nem fordul meg. */
  yDown: boolean;
}

export interface CalibrationUi {
  pointCount: number;
  lengthText: string;
  onLength: (value: string) => void;
  onApply: () => void;
  onCancel: () => void;
}

interface PlanCanvasProps {
  model: BuildingModel;
  rooms: Room[];
  /** A szint belmagassága. A bélyeg harmadik sora. Hiányzó érték 2700. */
  belmagassagMm?: number;
  draft: DraftPoint[];
  selectedWallIds: readonly string[];
  selectedOpeningIds: readonly string[];
  selectedElectricalIds: readonly string[];
  selectedRouteIds: readonly string[];
  selectedRoomId: string | null;
  butorok: readonly Butor[];
  selectedButorIds: readonly string[];
  selectedSzerelvenyIds?: readonly string[];
  lepcok: readonly Lepcso[];
  pillerek: readonly Piller[];
  selectedLepcsoIds: readonly string[];
  selectedPillerIds: readonly string[];
  selectedMeresIds: readonly string[];
  selectedTengelyIds: readonly string[];
  metszetek: readonly MetszetVonal[];
  selectedMetszetIds: readonly string[];
  /** A Méret eszköz vázlata: a felirat a bim/meres számítás. */
  meretVazlat: boolean;
  draftZart: boolean;
  /** A fal lánc gumivonala az utolsó pontról a kurzor felé. */
  gumi?: DraftPoint | null;
  /** A Fal eszköz: a dupla kattintás második fele nem rak szakaszt. */
  falEszkoz?: boolean;
  /** Kijelölés eszköz: a helyiség dupla kattintása sétát indít. */
  setaEszkoz?: boolean;
  dragEnabled: boolean;
  /** A tolás eszköz bal gombja a rajzot mozgatja, pontot nem rak. */
  panTool?: boolean;
  fitToken: number;
  hint: string;
  background: PlanBackground | null;
  /** PDF-vonal a milliméteres modellben. Ha van, a raszter nem a háttér. */
  pdfVonalak?: readonly PdfHatterSzakasz[];
  calibration: CalibrationUi | null;
  kotak: boolean;
  jeloltek: readonly FalJelolt[];
  jeloltIndex: number;
  onPrimary: (raw: Point, snapped: DraftPoint, shift: boolean) => void;
  onCommit: () => void;
  onFalDupla?: () => void;
  /** Igaz, ha a pont helyisége sétát indított. Más eszköz nem hívja. */
  onHelyisegDupla?: (raw: Point) => boolean;
  onMutat?: (raw: Point) => void;
  onKurzor?: (raw: Point, shift: boolean) => void;
  onDragStart: (hit: DragHit, shift: boolean) => void;
  onDragMove: (dx: number, dy: number) => void;
  onDragEnd: () => void;
  onFogopontStart: () => void;
  onFogopontMove: (grip: Fogopont, x: number, y: number, dx: number, dy: number) => void;
  onFogopontEnd: () => void;
  onButorPointerDown: (id: string, shift: boolean) => void;
  onSzerelvenyPointerDown?: (id: string, shift: boolean) => void;
  onSzerkezetPointerDown: (kind: "lepcso" | "piller", id: string, shift: boolean) => void;
  onMeresPointerDown: (id: string, shift: boolean) => void;
  onTengelyPointerDown: (id: string, shift: boolean) => void;
  onMetszetPointerDown: (id: string, shift: boolean) => void;
  onMetszetFogStart: () => void;
  onMetszetFogMove: (id: string, veg: MetszetVeg, x: number, y: number) => void;
  onMetszetFogEnd: () => void;
}

interface DragState {
  kind: "pan" | "selection" | "fogopont" | "metszet-fog";
  x: number;
  y: number;
  shift: boolean;
  fogopont?: Fogopont;
  metszetFog?: { id: string; veg: MetszetVeg; x: number; y: number };
}

export function PlanCanvas({
  model,
  rooms,
  belmagassagMm,
  draft,
  selectedWallIds,
  selectedOpeningIds,
  selectedElectricalIds,
  selectedRouteIds,
  selectedRoomId,
  butorok,
  selectedButorIds,
  selectedSzerelvenyIds = [],
  lepcok,
  pillerek,
  selectedLepcsoIds,
  selectedPillerIds,
  selectedMeresIds,
  selectedTengelyIds,
  metszetek,
  selectedMetszetIds,
  meretVazlat,
  draftZart,
  gumi = null,
  falEszkoz = false,
  setaEszkoz = false,
  dragEnabled,
  panTool = false,
  fitToken,
  hint,
  background,
  pdfVonalak = [],
  calibration,
  kotak,
  jeloltek,
  jeloltIndex,
  onPrimary,
  onCommit,
  onFalDupla,
  onHelyisegDupla,
  onMutat,
  onKurzor,
  onDragStart,
  onDragMove,
  onDragEnd,
  onFogopontStart,
  onFogopontMove,
  onFogopontEnd,
  onButorPointerDown,
  onSzerelvenyPointerDown,
  onSzerkezetPointerDown,
  onMeresPointerDown,
  onTengelyPointerDown,
  onMetszetPointerDown,
  onMetszetFogStart,
  onMetszetFogMove,
  onMetszetFogEnd,
}: PlanCanvasProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const [size, setSize] = useState({ w: 800, h: 600 });
  const [view, setView] = useState<View>({ scale: 0.08, ox: 48, oy: 520, yDown: false });
  const [opacity, setOpacity] = useState(0.9);
  const moved = useRef(false);
  const skipClick = useRef(false);
  const drag = useRef<DragState | null>(null);
  const fittedFor = useRef<{ token: number; w: number; h: number; bg: string } | null>(null);
  const viewRef = useRef(view);
  viewRef.current = view;

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const observer = new ResizeObserver(() => {
      const rect = canvas.getBoundingClientRect();
      setSize({ w: Math.max(1, rect.width), h: Math.max(1, rect.height) });
    });
    observer.observe(canvas);
    return () => observer.disconnect();
  }, []);

  const backgroundKey = background && background.mmPerPixel > 0
    ? `${background.widthPx}x${background.heightPx}@${background.mmPerPixel}`
    : "";

  useEffect(() => {
    if (size.w < 20 || size.h < 20) return;
    const previous = fittedFor.current;
    if (previous && previous.token === fitToken && previous.w === size.w && previous.h === size.h && previous.bg === backgroundKey) return;
    fittedFor.current = { token: fitToken, w: size.w, h: size.h, bg: backgroundKey };
    if (background && background.mmPerPixel > 0) {
      const frame = hatterModellKerete(background.widthPx, background.heightPx, background.mmPerPixel);
      if (frame) {
        setView({ ...lapIllesztes(frame, size.w, size.h, 28), yDown: true });
        return;
      }
    }
    const tengelyKeret = (model.tengelyek?.length ?? 0) > 0 ? tengelyNezetKeret(model) : null;
    setView(fitView(tengelyKeret ?? modelBounds(model), size.w, size.h, false));
  }, [fitToken, size.w, size.h, model, background, backgroundKey]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const onWheel = (event: WheelEvent) => {
      event.preventDefault();
      const rect = canvas.getBoundingClientRect();
      const sx = event.clientX - rect.left;
      const sy = event.clientY - rect.top;
      setView((current) => {
        const world = screenToWorld(current, sx, sy);
        const scale = Math.min(2, Math.max(0.002, current.scale * Math.exp(-event.deltaY * 0.001)));
        return {
          scale,
          ox: sx - world.x * scale,
          oy: sy - hatterYElojel(current.yDown) * world.y * scale,
          yDown: current.yDown,
        };
      });
    };
    canvas.addEventListener("wheel", onWheel, { passive: false });
    return () => canvas.removeEventListener("wheel", onWheel);
  }, []);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.floor(size.w * dpr);
    canvas.height = Math.floor(size.h * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    drawPlan(
      ctx,
      size.w,
      size.h,
      view,
      model,
      rooms,
      belmagassagMm,
      draft,
      selectedWallIds,
      selectedOpeningIds,
      selectedElectricalIds,
      selectedRouteIds,
      selectedRoomId,
      butorok,
      selectedButorIds,
      selectedSzerelvenyIds,
      lepcok,
      pillerek,
      selectedLepcsoIds,
      selectedPillerIds,
      selectedMeresIds,
      selectedTengelyIds,
      metszetek,
      selectedMetszetIds,
      meretVazlat,
      draftZart,
      gumi,
      background,
      pdfVonalak,
      opacity,
      kotak,
      jeloltek,
      jeloltIndex,
      dragEnabled,
    );
  }, [
    model,
    rooms,
    belmagassagMm,
    draft,
    selectedWallIds,
    selectedOpeningIds,
    selectedElectricalIds,
    selectedRouteIds,
    selectedRoomId,
    butorok,
    selectedButorIds,
    selectedSzerelvenyIds,
    lepcok,
    pillerek,
    selectedLepcsoIds,
    selectedPillerIds,
    selectedMeresIds,
    selectedTengelyIds,
    metszetek,
    selectedMetszetIds,
    meretVazlat,
    draftZart,
    gumi,
    view,
    size,
    background,
    pdfVonalak,
    opacity,
    kotak,
    jeloltek,
    jeloltIndex,
    dragEnabled,
  ]);

  const localPoint = (event: ReactPointerEvent<HTMLCanvasElement> | ReactMouseEvent<HTMLCanvasElement>) => {
    const rect = event.currentTarget.getBoundingClientRect();
    return { sx: event.clientX - rect.left, sy: event.clientY - rect.top };
  };

  const fogopontAKurzoron = (sx: number, sy: number): Fogopont | null => {
    if (!dragEnabled) return null;
    const pontok = fogopontok({
      model,
      wallIds: selectedWallIds,
      openingIds: selectedOpeningIds,
      butorok,
      butorIds: selectedButorIds,
      lepcok,
      lepcsoIds: selectedLepcsoIds,
      pillerek,
      pillerIds: selectedPillerIds,
    });
    let best: Fogopont | null = null;
    let bestDistance = 10;
    const current = viewRef.current;
    for (const pont of pontok) {
      const screen = worldToScreen(current, pont.x, pont.y);
      const distance = Math.hypot(screen.sx - sx, screen.sy - sy);
      if (distance <= bestDistance) {
        bestDistance = distance;
        best = pont;
      }
    }
    return best;
  };

  const metszetFogAKurzoron = (sx: number, sy: number): { id: string; veg: MetszetVeg; x: number; y: number } | null => {
    if (!dragEnabled || selectedMetszetIds.length === 0) return null;
    const valasztott = new Set(selectedMetszetIds);
    let best: { id: string; veg: MetszetVeg; x: number; y: number } | null = null;
    let bestDistance = 10;
    const current = viewRef.current;
    for (const vonal of metszetek) {
      if (!valasztott.has(vonal.id)) continue;
      for (const fog of [
        { veg: "kezdet" as const, x: vonal.x1, y: vonal.y1 },
        { veg: "veg" as const, x: vonal.x2, y: vonal.y2 },
      ]) {
        const screen = worldToScreen(current, fog.x, fog.y);
        const distance = Math.hypot(screen.sx - sx, screen.sy - sy);
        if (distance <= bestDistance) {
          bestDistance = distance;
          best = { id: vonal.id, veg: fog.veg, x: fog.x, y: fog.y };
        }
      }
    }
    return best;
  };

  return (
    <div className={`plan-wrap ${epiteszOsztaly.lap}`}>
      {background || calibration ? (
      <div className="plan-hatter">
        {background ? (
          <label>
            Háttér
            <input
              type="range"
              min={0}
              max={1}
              step={0.05}
              value={opacity}
              aria-label="Háttér"
              onChange={(event) => setOpacity(Number(event.target.value))}
            />
          </label>
        ) : null}
        {calibration ? (
          <div className="plan-kalibral">
            <span>{calibration.pointCount < 2 ? "Két pont, majd a hossz cm-ben." : "Távolság (cm)"}</span>
            <input
              inputMode="decimal"
              aria-label="Távolság centiméterben"
              value={calibration.lengthText}
              disabled={calibration.pointCount < 2}
              onChange={(event) => calibration.onLength(event.target.value)}
            />
            <button type="button" onClick={calibration.onApply} disabled={calibration.pointCount < 2}>Skála</button>
            <button type="button" onClick={calibration.onCancel}>Mégsem</button>
          </div>
        ) : null}
      </div>
      ) : null}
      <canvas
        ref={canvasRef}
        className={panTool ? "plan-canvas plan-tolas" : "plan-canvas"}
        onContextMenu={(event) => event.preventDefault()}
        onPointerDown={(event: ReactPointerEvent<HTMLCanvasElement>) => {
          moved.current = false;
          skipClick.current = false;
          const { sx, sy } = localPoint(event);
          const panning = event.button === 1 || event.button === 2 || event.altKey || (panTool && event.button === 0);
          if (panning) {
            drag.current = { kind: "pan", x: event.clientX, y: event.clientY, shift: false };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          if (event.button !== 0 || !dragEnabled) {
            drag.current = null;
            return;
          }
          const fogopont = fogopontAKurzoron(sx, sy);
          if (fogopont) {
            onFogopontStart();
            skipClick.current = true;
            drag.current = { kind: "fogopont", x: sx, y: sy, shift: false, fogopont };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const metszetFog = metszetFogAKurzoron(sx, sy);
          if (metszetFog) {
            onMetszetFogStart();
            skipClick.current = true;
            drag.current = { kind: "metszet-fog", x: sx, y: sy, shift: false, metszetFog };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const raw = screenToWorld(viewRef.current, sx, sy);
          const metszetId = metszetTalalat(metszetek, raw.x, raw.y);
          if (metszetId) {
            onMetszetPointerDown(metszetId, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const szerelveny = szerelvenyTalalat(model.szerelvenyek ?? [], raw.x, raw.y);
          if (szerelveny && onSzerelvenyPointerDown) {
            onSzerelvenyPointerDown(szerelveny.id, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const butor = butorTalalat(butorok, raw.x, raw.y);
          if (butor) {
            onButorPointerDown(butor.id, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const lepcso = lepcsoTalalat(lepcok, raw.x, raw.y);
          if (lepcso) {
            onSzerkezetPointerDown("lepcso", lepcso.id, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const piller = pillerTalalat(pillerek, raw.x, raw.y);
          if (piller) {
            onSzerkezetPointerDown("piller", piller.id, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const meresId = meresTalalat(model.meresek, raw.x, raw.y);
          if (meresId) {
            onMeresPointerDown(meresId, event.shiftKey);
            skipClick.current = true;
            drag.current = null;
            return;
          }
          const tengelyId = tengelyValasztas(model, raw.x, raw.y);
          if (tengelyId) {
            onTengelyPointerDown(tengelyId, event.shiftKey);
            skipClick.current = true;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          const hit = hitPlan(model, rooms, raw.x, raw.y);
          if (hit && hit.kind !== "room") {
            onDragStart(hit, event.shiftKey);
            skipClick.current = event.shiftKey;
            drag.current = { kind: "selection", x: sx, y: sy, shift: event.shiftKey };
            event.currentTarget.setPointerCapture(event.pointerId);
            return;
          }
          drag.current = null;
        }}
        onPointerMove={(event: ReactPointerEvent<HTMLCanvasElement>) => {
          const current = drag.current;
          if (!current) {
            const { sx, sy } = localPoint(event);
            const raw = screenToWorld(viewRef.current, sx, sy);
            if (onMutat) onMutat(raw);
            if (!falEszkoz || !onKurzor) return;
            onKurzor(raw, event.shiftKey);
            return;
          }
          if (current.kind === "pan") {
            const dx = event.clientX - current.x;
            const dy = event.clientY - current.y;
            if (Math.hypot(dx, dy) > 4) moved.current = true;
            current.x = event.clientX;
            current.y = event.clientY;
            setView((viewNow) => ({ ...viewNow, ox: viewNow.ox + dx, oy: viewNow.oy + dy }));
            return;
          }
          const { sx, sy } = localPoint(event);
          if (Math.hypot(sx - current.x, sy - current.y) > 4) moved.current = true;
          if (!moved.current) return;
          const now = screenToWorld(viewRef.current, sx, sy);
          const origin = screenToWorld(viewRef.current, current.x, current.y);
          const dx = now.x - origin.x;
          const dy = now.y - origin.y;
          if (current.kind === "metszet-fog" && current.metszetFog) {
            onMetszetFogMove(current.metszetFog.id, current.metszetFog.veg, current.metszetFog.x + dx, current.metszetFog.y + dy);
          } else if (current.kind === "fogopont" && current.fogopont) {
            onFogopontMove(current.fogopont, current.fogopont.x + dx, current.fogopont.y + dy, dx, dy);
          } else onDragMove(dx, dy);
        }}
        onPointerUp={() => {
          const kind = drag.current?.kind;
          const didMove = moved.current;
          drag.current = null;
          if (kind === "metszet-fog" && didMove) onMetszetFogEnd();
          else if (kind === "fogopont" && didMove) onFogopontEnd();
          else if (kind === "selection" && didMove) onDragEnd();
        }}
        onClick={(event) => {
          if (panTool || event.button !== 0 || moved.current || skipClick.current) return;
          if (falEszkoz && event.detail > 1) return;
          const rect = event.currentTarget.getBoundingClientRect();
          const raw = screenToWorld(view, event.clientX - rect.left, event.clientY - rect.top);
          const snapped = snapWorld(model, raw.x, raw.y, draft);
          onPrimary(raw, snapped, event.shiftKey);
        }}
        onDoubleClick={(event) => {
          event.preventDefault();
          if (falEszkoz && onFalDupla) {
            onFalDupla();
            return;
          }
          if (setaEszkoz && onHelyisegDupla) {
            const rect = event.currentTarget.getBoundingClientRect();
            const raw = screenToWorld(view, event.clientX - rect.left, event.clientY - rect.top);
            if (onHelyisegDupla(raw)) return;
          }
          onCommit();
        }}
        onPointerLeave={() => {
          if (onMutat) onMutat({ x: Number.NaN, y: Number.NaN });
        }}
      />
      <div className="hint">{hint}</div>
    </div>
  );
}

function fitView(bounds: HatterKeret | null, width: number, height: number, yDown: boolean): View {
  const box = bounds ?? { minX: -200, minY: -200, maxX: 8000, maxY: 6000 };
  const minX = box.minX - 500;
  const minY = box.minY - 500;
  const maxX = box.maxX + 500;
  const maxY = box.maxY + 500;
  const pad = 36;
  const scale = Math.min((width - pad * 2) / Math.max(maxX - minX, 1000), (height - pad * 2) / Math.max(maxY - minY, 1000));
  const cx = (minX + maxX) / 2;
  const cy = (minY + maxY) / 2;
  const sign = hatterYElojel(yDown);
  return { scale, ox: width / 2 - cx * scale, oy: height / 2 - sign * cy * scale, yDown };
}

function screenToWorld(view: View, sx: number, sy: number): Point {
  return { x: (sx - view.ox) / view.scale, y: modellYKepernyorol(view.oy, sy, view.scale, view.yDown) };
}

function worldToScreen(view: View, x: number, y: number): { sx: number; sy: number } {
  return { sx: view.ox + x * view.scale, sy: kepernyoYModellbol(view.oy, y, view.scale, view.yDown) };
}

const SHEET = "#f7f8f9";

function drawPlan(
  ctx: CanvasRenderingContext2D,
  width: number,
  height: number,
  view: View,
  model: BuildingModel,
  rooms: Room[],
  belmagassagMm: number | undefined,
  draft: DraftPoint[],
  selectedWallIds: readonly string[],
  selectedOpeningIds: readonly string[],
  selectedElectricalIds: readonly string[],
  selectedRouteIds: readonly string[],
  selectedRoomId: string | null,
  butorok: readonly Butor[],
  selectedButorIds: readonly string[],
  selectedSzerelvenyIds: readonly string[] = [],
  lepcok: readonly Lepcso[],
  pillerek: readonly Piller[],
  selectedLepcsoIds: readonly string[],
  selectedPillerIds: readonly string[],
  selectedMeresIds: readonly string[],
  selectedTengelyIds: readonly string[],
  metszetek: readonly MetszetVonal[],
  selectedMetszetIds: readonly string[],
  meretVazlat: boolean,
  draftZart: boolean,
  gumi: DraftPoint | null,
  background: PlanBackground | null,
  pdfVonalak: readonly PdfHatterSzakasz[],
  opacity: number,
  kotak: boolean,
  jeloltek: readonly FalJelolt[],
  jeloltIndex: number,
  mutatFogopont: boolean,
) {
  const selectedWalls = new Set(selectedWallIds);
  const selectedOpenings = new Set(selectedOpeningIds);
  const selectedElectrical = new Set(selectedElectricalIds);
  const selectedRoutes = new Set(selectedRouteIds);
  ctx.clearRect(0, 0, width, height);
  ctx.fillStyle = SHEET;
  ctx.fillRect(0, 0, width, height);
  drawGrid(ctx, width, height, view);
  if (hatterRajz(pdfVonalak) === "vektor") drawPdfVektor(ctx, view, pdfVonalak, opacity);
  else drawBackground(ctx, view, background, opacity);

  for (const room of rooms) {
    tracePolygon(ctx, view, room.polygon);
    ctx.fillStyle = room.id === selectedRoomId ? "rgba(29, 78, 137, 0.08)" : "rgba(90, 104, 120, 0.045)";
    ctx.fill();
  }

  const footprints = wallFootprints(model);
  for (const footprint of footprints) {
    tracePolygon(ctx, view, footprint.polygon);
    ctx.fillStyle = "#f3f1ee";
    ctx.fill();
  }
  for (const footprint of footprints) {
    if (!selectedWalls.has(footprint.wallId)) continue;
    tracePolygon(ctx, view, footprint.polygon);
    ctx.fillStyle = "rgba(29, 78, 137, 0.12)";
    ctx.fill();
  }
  ctx.lineJoin = "miter";
  ctx.lineWidth = 1.15;
  ctx.strokeStyle = "#242424";
  for (const loop of outlineLoops(footprints.map((item) => item.polygon))) {
    tracePolygon(ctx, view, loop);
    ctx.stroke();
  }
  if (selectedWalls.size > 0) {
    ctx.strokeStyle = "#1d4e89";
    ctx.lineWidth = 1.6;
    const chosen = footprints.filter((item) => selectedWalls.has(item.wallId)).map((item) => item.polygon);
    for (const loop of outlineLoops(chosen)) {
      tracePolygon(ctx, view, loop);
      ctx.stroke();
    }
  }
  drawKijeloltRetegsavok(ctx, view, model, footprints, selectedWalls);

  for (const wall of model.walls) {
    for (const opening of model.openings.filter((item) => item.wallId === wall.id)) {
      for (const segment of wallSegments(model, wall)) {
        const localStart = Math.max(opening.offsetMm, segment.startMm) - segment.startMm;
        const localEnd = Math.min(opening.offsetMm + opening.widthMm, segment.startMm + segment.lengthMm) - segment.startMm;
        if (localEnd - localStart <= 0.5) continue;
        const t0 = localStart / segment.lengthMm;
        const t1 = localEnd / segment.lengthMm;
        const cut = segmentFootprint(
          lerp(segment.ax, segment.bx, t0),
          lerp(segment.ay, segment.by, t0),
          lerp(segment.ax, segment.bx, t1),
          lerp(segment.ay, segment.by, t1),
          wall.thicknessMm + 2,
        );
        tracePolygon(ctx, view, cut);
        ctx.fillStyle = SHEET;
        ctx.fill();
        ctx.strokeStyle = selectedOpenings.has(opening.id) ? "#1d4e89" : opening.kind === "AJTO" ? "#3d4c5c" : "#5d6b78";
        ctx.lineWidth = selectedOpenings.has(opening.id) ? 2 : 1;
        ctx.stroke();
      }
    }
  }

  for (const route of model.routes) {
    if (route.points.length < 2) continue;
    ctx.beginPath();
    route.points.forEach((point, index) => {
      const screen = worldToScreen(view, point.x, point.y);
      if (index === 0) ctx.moveTo(screen.sx, screen.sy);
      else ctx.lineTo(screen.sx, screen.sy);
    });
    ctx.strokeStyle = selectedRoutes.has(route.id) ? "#1d4e89" : route.system === "VILLAMOS" ? "#b07d2a" : "#3d6f8f";
    ctx.lineWidth = selectedRoutes.has(route.id) ? 3 : 1.5;
    ctx.stroke();
  }

  for (const kotes of model.kotesek ?? []) {
    const a = model.electrical.find((device) => device.id === kotes.kapcsoloId);
    const b = model.electrical.find((device) => device.id === kotes.lampaId);
    if (!a || !b) continue;
    const sa = worldToScreen(view, a.x, a.y);
    const sb = worldToScreen(view, b.x, b.y);
    ctx.beginPath();
    ctx.moveTo(sa.sx, sa.sy);
    ctx.lineTo(sb.sx, sb.sy);
    ctx.strokeStyle = "#b07d2a";
    ctx.lineWidth = 1;
    ctx.stroke();
  }

  for (const device of model.electrical) {
    const screen = worldToScreen(view, device.x, device.y);
    ctx.beginPath();
    ctx.fillStyle = selectedElectrical.has(device.id) ? "#1d4e89" : "#2c3136";
    ctx.arc(screen.sx, screen.sy, selectedElectrical.has(device.id) ? 6 : 4.5, 0, Math.PI * 2);
    ctx.fill();
  }

  const selectedButor = new Set(selectedButorIds);
  const selectedSzerelveny = new Set(selectedSzerelvenyIds);
  for (const szerelveny of model.szerelvenyek ?? []) {
    drawSzerelveny(ctx, view, szerelveny, selectedSzerelveny.has(szerelveny.id));
  }
  for (const butor of butorok) drawButor(ctx, view, butor, selectedButor.has(butor.id));
  const selectedLepcso = new Set(selectedLepcsoIds);
  for (const lepcso of lepcok) drawLepcso(ctx, view, lepcso, selectedLepcso.has(lepcso.id));
  const selectedPiller = new Set(selectedPillerIds);
  for (const piller of pillerek) drawPiller(ctx, view, piller, selectedPiller.has(piller.id));

  for (const node of model.nodes) {
    const screen = worldToScreen(view, node.x, node.y);
    ctx.fillStyle = "#5c656e";
    ctx.fillRect(screen.sx - 1.5, screen.sy - 1.5, 3, 3);
  }

  const selectedMeres = new Set(selectedMeresIds);
  for (const meres of model.meresek ?? []) drawMeresVonal(ctx, view, meres, selectedMeres.has(meres.id));
  drawTengelyek(ctx, view, model, kotak, selectedTengelyIds);
  drawMetszetek(ctx, view, metszetek, selectedMetszetIds, mutatFogopont);

  if (draft.length > 0) {
    ctx.beginPath();
    draft.forEach((point, index) => {
      const screen = worldToScreen(view, point.x, point.y);
      if (index === 0) ctx.moveTo(screen.sx, screen.sy);
      else ctx.lineTo(screen.sx, screen.sy);
    });
    if (meretVazlat && draftZart && draft.length >= 3) {
      const elso = worldToScreen(view, draft[0].x, draft[0].y);
      ctx.lineTo(elso.sx, elso.sy);
    }
    ctx.strokeStyle = "#3d4c5c";
    ctx.setLineDash([6, 4]);
    ctx.lineWidth = 1.5;
    ctx.stroke();
    ctx.setLineDash([]);
    for (const point of draft) {
      const screen = worldToScreen(view, point.x, point.y);
      ctx.strokeStyle = "#3d4c5c";
      ctx.strokeRect(screen.sx - 4, screen.sy - 4, 8, 8);
    }
    if (meretVazlat) {
      const elonezet = meresElonezetRajz({ pontok: draft, zart: draftZart });
      if (elonezet) drawMeresFelirat(ctx, view, elonezet.felirat, elonezet.hely.x, elonezet.hely.y);
    }
  }

  if (gumi && draft.length > 0) {
    const last = draft[draft.length - 1];
    if (Math.hypot(gumi.x - last.x, gumi.y - last.y) > 0.5) {
      const a = worldToScreen(view, last.x, last.y);
      const b = worldToScreen(view, gumi.x, gumi.y);
      ctx.beginPath();
      ctx.moveTo(a.sx, a.sy);
      ctx.lineTo(b.sx, b.sy);
      ctx.strokeStyle = "#3d4c5c";
      ctx.setLineDash([6, 4]);
      ctx.lineWidth = 1.5;
      ctx.stroke();
      ctx.setLineDash([]);
      ctx.strokeRect(b.sx - 4, b.sy - 4, 8, 8);
    }
  }

  if (jeloltek.length > 0) drawJeloltek(ctx, view, jeloltek, jeloltIndex);
  if (kotak) drawKotak(ctx, view, kotaRajzok(model));
  if (mutatFogopont) {
    drawFogopontok(ctx, view, fogopontok({
      model,
      wallIds: selectedWallIds,
      openingIds: selectedOpeningIds,
      butorok,
      butorIds: selectedButorIds,
      lepcok,
      lepcsoIds: selectedLepcsoIds,
      pillerek,
      pillerIds: selectedPillerIds,
    }));
  }

  ctx.fillStyle = "#8b9198";
  ctx.font = "12px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  for (const room of rooms) {
    const center = centroid(room.polygon);
    const screen = worldToScreen(view, center.x, center.y);
    const sorok = helyisegBelyegSorok(room.name, room.areaM2, belmagassagMm);
    const koz = 14;
    const elso = -((sorok.length - 1) * koz) / 2;
    sorok.forEach((sor, index) => {
      ctx.fillText(sor, screen.sx, screen.sy + elso + index * koz);
    });
  }
  ctx.textAlign = "left";
  ctx.textBaseline = "alphabetic";
}

function drawTengelyek(
  ctx: CanvasRenderingContext2D,
  view: View,
  model: BuildingModel,
  kotak: boolean,
  selectedIds: readonly string[],
) {
  const vonalak = tengelyVonalak(model);
  if (vonalak.length === 0) return;
  const selected = new Set(selectedIds);
  ctx.save();
  ctx.lineCap = "round";
  ctx.font = "12px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  for (const vonal of vonalak) {
    const kijelolve = selected.has(vonal.id);
    const veg = kotak ? vonalAKorig(vonal) : vonal;
    const a = worldToScreen(view, veg.x1, veg.y1);
    const b = worldToScreen(view, veg.x2, veg.y2);
    ctx.beginPath();
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
    ctx.strokeStyle = kijelolve ? "#1d4e89" : "#3d4c5c";
    ctx.lineWidth = kijelolve ? 2.2 : 1.15;
    ctx.setLineDash(kijelolve ? [] : [7, 5]);
    ctx.stroke();
    ctx.setLineDash([]);
    if (!kotak || !vonal.label) continue;
    const kor = worldToScreen(view, vonal.korX, vonal.korY);
    const sugar = Math.max(vonal.korR * view.scale, 8);
    ctx.beginPath();
    ctx.arc(kor.sx, kor.sy, sugar, 0, Math.PI * 2);
    ctx.fillStyle = "#ffffff";
    ctx.fill();
    ctx.strokeStyle = kijelolve ? "#1d4e89" : "#3d4c5c";
    ctx.lineWidth = 1.2;
    ctx.stroke();
    ctx.fillStyle = "#24303a";
    ctx.fillText(vonal.label, kor.sx, kor.sy);
  }
  if (kotak) {
    ctx.setLineDash([]);
    ctx.strokeStyle = "#4d5c6a";
    ctx.fillStyle = "#24303a";
    ctx.lineWidth = 1;
    for (const kota of tengelyKotak(model)) {
      const a = worldToScreen(view, kota.x1, kota.y1);
      const b = worldToScreen(view, kota.x2, kota.y2);
      ctx.beginPath();
      ctx.moveTo(a.sx, a.sy);
      ctx.lineTo(b.sx, b.sy);
      ctx.stroke();
      const hely = worldToScreen(view, kota.labelX, kota.labelY);
      ctx.save();
      ctx.translate(hely.sx, hely.sy);
      if (kota.orientation === "V") ctx.rotate(-Math.PI / 2);
      ctx.lineWidth = 3;
      ctx.strokeStyle = SHEET;
      ctx.strokeText(kota.label, 0, 0);
      ctx.fillStyle = "#24303a";
      ctx.fillText(kota.label, 0, 0);
      ctx.restore();
    }
  }
  ctx.restore();
}

function drawMetszetek(
  ctx: CanvasRenderingContext2D,
  view: View,
  metszetek: readonly MetszetVonal[],
  selectedIds: readonly string[],
  fog: boolean,
) {
  const rajzok = metszetRajzok(metszetek, !view.yDown);
  if (rajzok.length === 0) return;
  const selected = new Set(selectedIds);
  ctx.save();
  ctx.lineCap = "round";
  ctx.lineJoin = "round";
  ctx.font = "12px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  for (const rajz of rajzok) {
    const kijelolve = selected.has(rajz.id);
    const a = worldToScreen(view, rajz.x1, rajz.y1);
    const b = worldToScreen(view, rajz.x2, rajz.y2);
    ctx.beginPath();
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
    for (const nyil of rajz.nyilak) {
      const toll = worldToScreen(view, nyil.x1, nyil.y1);
      const hegy = worldToScreen(view, nyil.x2, nyil.y2);
      ctx.moveTo(toll.sx, toll.sy);
      ctx.lineTo(hegy.sx, hegy.sy);
    }
    ctx.strokeStyle = kijelolve ? "#1d4e89" : "#7a3e3e";
    ctx.lineWidth = kijelolve ? 2.4 : 1.6;
    ctx.stroke();
    for (const hely of rajz.jelek) {
      const screen = worldToScreen(view, hely.x, hely.y);
      ctx.lineWidth = 3;
      ctx.strokeStyle = SHEET;
      ctx.strokeText(rajz.jel, screen.sx, screen.sy);
      ctx.fillStyle = "#1d4e89";
      ctx.fillText(rajz.jel, screen.sx, screen.sy);
    }
    if (fog && kijelolve) {
      ctx.fillStyle = "#1d4e89";
      ctx.fillRect(a.sx - 4, a.sy - 4, 8, 8);
      ctx.fillRect(b.sx - 4, b.sy - 4, 8, 8);
    }
  }
  ctx.restore();
}

function vonalAKorig(vonal: TengelyVonal): { x1: number; y1: number; x2: number; y2: number } {
  const hossz = Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
  if (hossz <= vonal.korR + 1) return vonal;
  if (vonal.orientation === "V") {
    const irany = Math.sign(vonal.y2 - vonal.y1) || 1;
    return { x1: vonal.x1, y1: vonal.y1 + irany * vonal.korR, x2: vonal.x2, y2: vonal.y2 };
  }
  const irany = Math.sign(vonal.x2 - vonal.x1) || 1;
  return { x1: vonal.x1 + irany * vonal.korR, y1: vonal.y1, x2: vonal.x2, y2: vonal.y2 };
}

function drawFogopontok(ctx: CanvasRenderingContext2D, view: View, pontok: readonly Fogopont[]) {
  for (const pont of pontok) {
    const screen = worldToScreen(view, pont.x, pont.y);
    ctx.fillStyle = "#1d4e89";
    ctx.fillRect(screen.sx - 4, screen.sy - 4, 8, 8);
  }
}

function drawMeresVonal(ctx: CanvasRenderingContext2D, view: View, meres: Meres, selected: boolean) {
  const pontok = meres.pontok;
  if (pontok.length < 2) return;
  ctx.beginPath();
  pontok.forEach((pont, index) => {
    const screen = worldToScreen(view, pont.x, pont.y);
    if (index === 0) ctx.moveTo(screen.sx, screen.sy);
    else ctx.lineTo(screen.sx, screen.sy);
  });
  if (meres.fajta === "terulet") ctx.closePath();
  ctx.strokeStyle = "#1d4e89";
  ctx.lineWidth = selected ? 2.6 : 1.35;
  ctx.stroke();
  const felirat = meresFelirata(meres);
  const hely = meresFeliratHelye(meres);
  if (felirat && hely) drawMeresFelirat(ctx, view, felirat, hely.x, hely.y);
}

function drawMeresFelirat(ctx: CanvasRenderingContext2D, view: View, felirat: string, x: number, y: number) {
  const screen = worldToScreen(view, x, y);
  ctx.fillStyle = "#1d4e89";
  ctx.font = "13px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillText(felirat, screen.sx, screen.sy);
}

function drawSzerelveny(
  ctx: CanvasRenderingContext2D,
  view: View,
  szerelveny: NonNullable<BuildingModel["szerelvenyek"]>[number],
  selected: boolean,
) {
  const sarkok = teglalapSarkok(szerelveny);
  if (sarkok.length < 3) return;
  ctx.beginPath();
  sarkok.forEach((pont, index) => {
    const screen = worldToScreen(view, pont.x, pont.y);
    if (index === 0) ctx.moveTo(screen.sx, screen.sy);
    else ctx.lineTo(screen.sx, screen.sy);
  });
  ctx.closePath();
  ctx.strokeStyle = selected ? "#1d4e89" : "#3d6f8f";
  ctx.lineWidth = selected ? 2.4 : 1.2;
  ctx.stroke();
}

function drawButor(ctx: CanvasRenderingContext2D, view: View, butor: Butor, selected: boolean) {
  const symbol = butorVonalrajz(butor);
  ctx.beginPath();
  ctx.lineJoin = "round";
  ctx.lineCap = "round";
  ctx.lineWidth = selected ? 1.6 : 1;
  ctx.strokeStyle = selected ? "#1d4e89" : "#3d4c5c";
  for (const segment of symbol.segments) {
    const a = worldToScreen(view, segment.x1, segment.y1);
    const b = worldToScreen(view, segment.x2, segment.y2);
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
  }
  ctx.stroke();
  const screen = worldToScreen(view, symbol.label.x, symbol.label.y);
  ctx.save();
  ctx.translate(screen.sx, screen.sy);
  const rad = (symbol.label.rotationDeg * Math.PI) / 180;
  ctx.rotate(view.yDown ? rad : -rad);
  ctx.fillStyle = "#2c3238";
  ctx.font = "12px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillText(symbol.label.text, 0, 0);
  ctx.restore();
}

function drawLepcso(ctx: CanvasRenderingContext2D, view: View, lepcso: Lepcso, selected: boolean) {
  const rajz = lepcsoRajz(lepcso);
  ctx.beginPath();
  rajz.outline.forEach((point, index) => {
    const screen = worldToScreen(view, point.x, point.y);
    if (index === 0) ctx.moveTo(screen.sx, screen.sy);
    else ctx.lineTo(screen.sx, screen.sy);
  });
  ctx.closePath();
  ctx.strokeStyle = selected ? "#1d4e89" : "#3d4c5c";
  ctx.lineWidth = selected ? 1.6 : 1;
  ctx.stroke();
  ctx.beginPath();
  for (const lepes of rajz.lepesek) {
    const a = worldToScreen(view, lepes.x1, lepes.y1);
    const b = worldToScreen(view, lepes.x2, lepes.y2);
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
  }
  ctx.stroke();
}

function drawPiller(ctx: CanvasRenderingContext2D, view: View, piller: Piller, selected: boolean) {
  const rajz = pillerRajz(piller);
  ctx.strokeStyle = selected ? "#1d4e89" : "#3d4c5c";
  ctx.lineWidth = selected ? 1.6 : 1;
  if (rajz.kind === "KOR") {
    const screen = worldToScreen(view, rajz.x, rajz.y);
    const sugar = rajz.sugarMm * view.scale;
    ctx.beginPath();
    ctx.arc(screen.sx, screen.sy, Math.max(sugar, 1), 0, Math.PI * 2);
    ctx.stroke();
    return;
  }
  ctx.beginPath();
  rajz.outline.forEach((point, index) => {
    const screen = worldToScreen(view, point.x, point.y);
    if (index === 0) ctx.moveTo(screen.sx, screen.sy);
    else ctx.lineTo(screen.sx, screen.sy);
  });
  ctx.closePath();
  ctx.stroke();
}

function drawJeloltek(
  ctx: CanvasRenderingContext2D,
  view: View,
  jeloltek: readonly FalJelolt[],
  selected: number,
) {
  ctx.save();
  ctx.lineCap = "round";
  ctx.setLineDash([5, 4]);
  const kijelolt = jeloltek[selected];
  jeloltek.forEach((jelolt, index) => {
    const aktiv = kijelolt?.csoport != null && jelolt.csoport != null
      ? jelolt.csoport === kijelolt.csoport
      : index === selected;
    const a = worldToScreen(view, jelolt.x1, jelolt.y1);
    const b = worldToScreen(view, jelolt.x2, jelolt.y2);
    ctx.globalAlpha = aktiv ? 0.85 : 0.32;
    ctx.strokeStyle = "#1d4e89";
    ctx.lineWidth = aktiv ? 2.4 : 1.3;
    ctx.beginPath();
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
    ctx.stroke();
  });
  ctx.restore();
}

function drawKotak(ctx: CanvasRenderingContext2D, view: View, rajzok: readonly KotaRajz[]) {
  if (rajzok.length === 0) return;
  ctx.save();
  ctx.lineWidth = 1;
  ctx.strokeStyle = "#4d5c6a";
  ctx.font = "12px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  for (const rajz of rajzok) {
    const a = worldToScreen(view, rajz.line.x1, rajz.line.y1);
    const b = worldToScreen(view, rajz.line.x2, rajz.line.y2);
    ctx.beginPath();
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
    ctx.stroke();
    for (const tick of rajz.ticks) {
      const screen = worldToScreen(view, tick.x, tick.y);
      ctx.beginPath();
      if (rajz.orientation === "H") {
        ctx.moveTo(screen.sx, screen.sy - 6);
        ctx.lineTo(screen.sx, screen.sy + 6);
      } else {
        ctx.moveTo(screen.sx - 6, screen.sy);
        ctx.lineTo(screen.sx + 6, screen.sy);
      }
      ctx.stroke();
    }
    for (const label of rajz.labels) {
      const screen = worldToScreen(view, label.x, label.y);
      ctx.save();
      ctx.translate(screen.sx, screen.sy);
      if (rajz.orientation === "V") ctx.rotate(-Math.PI / 2);
      ctx.lineWidth = 3;
      ctx.strokeStyle = SHEET;
      ctx.strokeText(label.text, 0, 0);
      ctx.fillStyle = "#24303a";
      ctx.fillText(label.text, 0, 0);
      ctx.restore();
    }
  }
  ctx.restore();
}

/** A vektor a falak alatt, képernyő-pixel vastagon, ezért a nagyítás éles marad. */
function drawPdfVektor(
  ctx: CanvasRenderingContext2D,
  view: View,
  vonalak: readonly PdfHatterSzakasz[],
  opacity: number,
) {
  if (!(opacity > 0)) return;
  ctx.save();
  ctx.globalAlpha = Math.min(PDF_VEKTOR_ALPHA, opacity);
  ctx.strokeStyle = "#3c4650";
  ctx.lineWidth = 1;
  ctx.lineCap = "butt";
  ctx.lineJoin = "miter";
  ctx.beginPath();
  for (const szakasz of vonalak) {
    const a = worldToScreen(view, szakasz.x1, szakasz.y1);
    const b = worldToScreen(view, szakasz.x2, szakasz.y2);
    ctx.moveTo(a.sx, a.sy);
    ctx.lineTo(b.sx, b.sy);
  }
  ctx.stroke();
  ctx.restore();
}

function drawBackground(
  ctx: CanvasRenderingContext2D,
  view: View,
  background: PlanBackground | null,
  opacity: number,
) {
  if (!background || !(opacity > 0)) return;
  const frame = hatterModellKerete(background.widthPx, background.heightPx, background.mmPerPixel);
  if (!frame) return;
  const topLeft = worldToScreen(view, frame.minX, frame.minY);
  const bottomRight = worldToScreen(view, frame.maxX, frame.maxY);
  const w = bottomRight.sx - topLeft.sx;
  const h = bottomRight.sy - topLeft.sy;
  if (!(w > 0) || !(h > 0)) return;
  ctx.save();
  ctx.globalAlpha = Math.min(1, opacity);
  ctx.imageSmoothingEnabled = true;
  ctx.drawImage(background.image, topLeft.sx, topLeft.sy, w, h);
  ctx.restore();
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t;
}

/** A kijelölt fal rétegei vékony választóvonallal, a középvonal két oldalán. */
function drawKijeloltRetegsavok(
  ctx: CanvasRenderingContext2D,
  view: View,
  model: BuildingModel,
  footprints: readonly { wallId: string; polygon: Point[] }[],
  selectedWalls: ReadonlySet<string>,
) {
  ctx.save();
  ctx.strokeStyle = "#3e4650";
  ctx.lineWidth = 0.7;
  ctx.lineJoin = "miter";
  for (const footprint of footprints) {
    if (!selectedWalls.has(footprint.wallId) || footprint.polygon.length !== 4) continue;
    const wall = model.walls.find((item) => item.id === footprint.wallId);
    if (!wall?.retegek || wall.retegek.length === 0) continue;
    const savok = falRetegSavPoligonok(footprint.polygon, falRetegSavok(wall.thicknessMm, wall.retegek), wall.thicknessMm);
    for (let i = 0; i < savok.length - 1; i += 1) {
      const sav = savok[i];
      const a = worldToScreen(view, sav[3].x, sav[3].y);
      const b = worldToScreen(view, sav[2].x, sav[2].y);
      ctx.beginPath();
      ctx.moveTo(a.sx, a.sy);
      ctx.lineTo(b.sx, b.sy);
      ctx.stroke();
    }
  }
  ctx.restore();
}

function drawGrid(ctx: CanvasRenderingContext2D, width: number, height: number, view: View) {
  const corners = [
    screenToWorld(view, 0, 0),
    screenToWorld(view, width, 0),
    screenToWorld(view, 0, height),
    screenToWorld(view, width, height),
  ];
  const minX = Math.min(...corners.map((point) => point.x));
  const maxX = Math.max(...corners.map((point) => point.x));
  const minY = Math.min(...corners.map((point) => point.y));
  const maxY = Math.max(...corners.map((point) => point.y));
  let step = 100;
  if (step * view.scale < 8) step = 500;
  if (step * view.scale < 8) step = 1000;
  if (step * view.scale < 8) step = 5000;
  ctx.beginPath();
  ctx.lineWidth = 1;
  ctx.strokeStyle = "rgba(176, 186, 196, 0.28)";
  for (let x = Math.floor(minX / step) * step; x <= maxX; x += step) {
    const screen = worldToScreen(view, x, 0);
    ctx.moveTo(screen.sx, 0);
    ctx.lineTo(screen.sx, height);
  }
  for (let y = Math.floor(minY / step) * step; y <= maxY; y += step) {
    const screen = worldToScreen(view, 0, y);
    ctx.moveTo(0, screen.sy);
    ctx.lineTo(width, screen.sy);
  }
  ctx.stroke();
  ctx.beginPath();
  ctx.strokeStyle = "rgba(150, 162, 174, 0.38)";
  const major = step >= 1000 ? step : 1000;
  for (let x = Math.floor(minX / major) * major; x <= maxX; x += major) {
    const screen = worldToScreen(view, x, 0);
    ctx.moveTo(screen.sx, 0);
    ctx.lineTo(screen.sx, height);
  }
  for (let y = Math.floor(minY / major) * major; y <= maxY; y += major) {
    const screen = worldToScreen(view, 0, y);
    ctx.moveTo(0, screen.sy);
    ctx.lineTo(width, screen.sy);
  }
  ctx.stroke();
}

function tracePolygon(ctx: CanvasRenderingContext2D, view: View, polygon: Point[]) {
  ctx.beginPath();
  polygon.forEach((point, index) => {
    const screen = worldToScreen(view, point.x, point.y);
    if (index === 0) ctx.moveTo(screen.sx, screen.sy);
    else ctx.lineTo(screen.sx, screen.sy);
  });
  ctx.closePath();
}

function centroid(polygon: Point[]): Point {
  let area = 0;
  let cx = 0;
  let cy = 0;
  for (let i = 0; i < polygon.length; i++) {
    const a = polygon[i];
    const b = polygon[(i + 1) % polygon.length];
    const cross = a.x * b.y - b.x * a.y;
    area += cross;
    cx += (a.x + b.x) * cross;
    cy += (a.y + b.y) * cross;
  }
  area *= 0.5;
  if (Math.abs(area) < 1) {
    return {
      x: polygon.reduce((sum, point) => sum + point.x, 0) / polygon.length,
      y: polygon.reduce((sum, point) => sum + point.y, 0) / polygon.length,
    };
  }
  return { x: cx / (6 * area), y: cy / (6 * area) };
}
