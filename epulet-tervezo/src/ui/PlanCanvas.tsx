import { useEffect, useRef, useState, type MouseEvent as ReactMouseEvent, type PointerEvent as ReactPointerEvent } from "react";
import { modelBounds, segmentFootprint, snapWorld, wallSegments } from "../model/geometry";
import type { BuildingModel, Point, Room } from "../model/types";
import { egyesitettKeret, hatterModellKerete, hatterYElojel, kepernyoYModellbol, modellYKepernyorol, type HatterKeret } from "./hatter";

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
  draft: DraftPoint[];
  selectedWallId: string | null;
  selectedRoomId: string | null;
  fitToken: number;
  hint: string;
  background: PlanBackground | null;
  calibration: CalibrationUi | null;
  onLoadPlan: (file: File) => void;
  onPrimary: (raw: Point, snapped: DraftPoint) => void;
  onCommit: () => void;
}

export function PlanCanvas({
  model,
  rooms,
  draft,
  selectedWallId,
  selectedRoomId,
  fitToken,
  hint,
  background,
  calibration,
  onLoadPlan,
  onPrimary,
  onCommit,
}: PlanCanvasProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const [size, setSize] = useState({ w: 800, h: 600 });
  const [view, setView] = useState<View>({ scale: 0.08, ox: 48, oy: 520, yDown: false });
  const [opacity, setOpacity] = useState(0.55);
  const moved = useRef(false);
  const pan = useRef<{ x: number; y: number; panning: boolean } | null>(null);
  const fittedFor = useRef<{ token: number; w: number; h: number; bg: string } | null>(null);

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
    const imageBox = background ? hatterModellKerete(background.widthPx, background.heightPx, background.mmPerPixel) : null;
    setView(fitView(egyesitettKeret(modelBounds(model), imageBox), size.w, size.h, imageBox != null));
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
    drawPlan(ctx, size.w, size.h, view, model, rooms, draft, selectedWallId, selectedRoomId, background, opacity);
  }, [model, rooms, draft, selectedWallId, selectedRoomId, view, size, background, opacity]);

  const eventPoint = (event: ReactMouseEvent<HTMLCanvasElement>) => {
    const rect = event.currentTarget.getBoundingClientRect();
    const sx = event.clientX - rect.left;
    const sy = event.clientY - rect.top;
    const raw = screenToWorld(view, sx, sy);
    const snapped = snapWorld(model, raw.x, raw.y, draft);
    return { raw, snapped };
  };

  return (
    <div className="plan-wrap">
      <div className="plan-hatter">
        <label className="file-button">
          Alaprajz betöltése
          <input
            type="file"
            accept="image/png,image/jpeg,.png,.jpg,.jpeg,application/pdf,.pdf"
            onChange={(event) => {
              const file = event.target.files?.[0];
              event.target.value = "";
              if (file) onLoadPlan(file);
            }}
          />
        </label>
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
      <canvas
        ref={canvasRef}
        className="plan-canvas"
        onContextMenu={(event) => event.preventDefault()}
        onPointerDown={(event: ReactPointerEvent<HTMLCanvasElement>) => {
          moved.current = false;
          const panning = event.button === 1 || event.button === 2 || event.altKey;
          pan.current = { x: event.clientX, y: event.clientY, panning };
          if (panning) event.currentTarget.setPointerCapture(event.pointerId);
        }}
        onPointerMove={(event: ReactPointerEvent<HTMLCanvasElement>) => {
          if (!pan.current) return;
          const dx = event.clientX - pan.current.x;
          const dy = event.clientY - pan.current.y;
          if (Math.hypot(dx, dy) > 4) moved.current = true;
          if (!pan.current.panning) return;
          pan.current = { ...pan.current, x: event.clientX, y: event.clientY };
          setView((current) => ({ ...current, ox: current.ox + dx, oy: current.oy + dy }));
        }}
        onPointerUp={() => {
          pan.current = null;
        }}
        onClick={(event) => {
          if (event.button !== 0 || moved.current) return;
          const point = eventPoint(event);
          onPrimary(point.raw, point.snapped);
        }}
        onDoubleClick={(event) => {
          event.preventDefault();
          onCommit();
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

function drawPlan(
  ctx: CanvasRenderingContext2D,
  width: number,
  height: number,
  view: View,
  model: BuildingModel,
  rooms: Room[],
  draft: DraftPoint[],
  selectedWallId: string | null,
  selectedRoomId: string | null,
  background: PlanBackground | null,
  opacity: number,
) {
  ctx.clearRect(0, 0, width, height);
  ctx.fillStyle = "#efe6d6";
  ctx.fillRect(0, 0, width, height);
  drawBackground(ctx, view, background, opacity);
  drawGrid(ctx, width, height, view);

  for (const room of rooms) {
    tracePolygon(ctx, view, room.polygon);
    ctx.fillStyle = room.id === selectedRoomId ? "rgba(29, 78, 137, 0.28)" : "rgba(120, 144, 110, 0.16)";
    ctx.fill();
    if (room.id === selectedRoomId) {
      ctx.strokeStyle = "#1d4e89";
      ctx.lineWidth = 2;
      ctx.stroke();
    }
  }

  for (const wall of model.walls) {
    const selected = wall.id === selectedWallId;
    for (const segment of wallSegments(model, wall)) {
      const footprint = segmentFootprint(segment.ax, segment.ay, segment.bx, segment.by, wall.thicknessMm);
      tracePolygon(ctx, view, footprint);
      ctx.fillStyle = wall.discipline === "FALAZAT" ? "rgba(176, 98, 58, 0.9)" : "rgba(176, 190, 198, 0.95)";
      ctx.fill();
      ctx.strokeStyle = selected ? "#1d4e89" : "rgba(60, 42, 32, 0.45)";
      ctx.lineWidth = selected ? 2 : 1;
      ctx.stroke();
    }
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
          wall.thicknessMm + 8,
        );
        tracePolygon(ctx, view, cut);
        ctx.fillStyle = "#efe6d6";
        ctx.fill();
        ctx.strokeStyle = opening.kind === "AJTO" ? "#1d4e89" : "#2f6f4e";
        ctx.lineWidth = 1.5;
        ctx.stroke();
      }
    }
  }

  ctx.lineWidth = 2;
  for (const route of model.routes) {
    if (route.points.length < 2) continue;
    ctx.beginPath();
    route.points.forEach((point, index) => {
      const screen = worldToScreen(view, point.x, point.y);
      if (index === 0) ctx.moveTo(screen.sx, screen.sy);
      else ctx.lineTo(screen.sx, screen.sy);
    });
    ctx.strokeStyle = route.system === "VILLAMOS" ? "#c47b00" : "#2a6f97";
    ctx.stroke();
  }

  for (const device of model.electrical) {
    const screen = worldToScreen(view, device.x, device.y);
    ctx.beginPath();
    ctx.fillStyle = "#241f1b";
    ctx.arc(screen.sx, screen.sy, 5, 0, Math.PI * 2);
    ctx.fill();
  }

  for (const node of model.nodes) {
    const screen = worldToScreen(view, node.x, node.y);
    ctx.fillStyle = "#241f1b";
    ctx.fillRect(screen.sx - 2.5, screen.sy - 2.5, 5, 5);
  }

  if (draft.length > 0) {
    ctx.beginPath();
    draft.forEach((point, index) => {
      const screen = worldToScreen(view, point.x, point.y);
      if (index === 0) ctx.moveTo(screen.sx, screen.sy);
      else ctx.lineTo(screen.sx, screen.sy);
    });
    ctx.strokeStyle = "#9a4a1a";
    ctx.setLineDash([6, 4]);
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.setLineDash([]);
    for (const point of draft) {
      const screen = worldToScreen(view, point.x, point.y);
      ctx.strokeStyle = "#9a4a1a";
      ctx.strokeRect(screen.sx - 4, screen.sy - 4, 8, 8);
    }
  }

  ctx.fillStyle = "#241f1b";
  ctx.font = "12px Segoe UI, sans-serif";
  for (const room of rooms) {
    const center = centroid(room.polygon);
    const screen = worldToScreen(view, center.x, center.y);
    const label = `${room.name}  ${room.areaM2.toFixed(2)} m²`;
    ctx.fillText(label, screen.sx + 12, screen.sy - 14);
  }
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
  ctx.strokeStyle = "#e3d8c8";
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
  ctx.strokeStyle = "#cfc3b2";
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
