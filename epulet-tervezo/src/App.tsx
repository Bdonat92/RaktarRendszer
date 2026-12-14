import { useEffect, useMemo, useRef, useState } from "react";
import { nearestWall } from "./model/geometry";
import { thicknessMmOf, parseEszkozLista, wallDisciplineOf, type EszkozSor } from "./model/eszkoz";
import { buildingDocument, parseApiDocument, parseBuildingModel, type HatterDokumentum } from "./model/io";
import {
  addElectrical,
  addOpening,
  addPolylineWall,
  addRoute,
  assignSurface,
  deleteSelection,
  emptyModel,
  freshId,
  moveNode,
  snapCloseNodes,
  translateSelection,
  updateWall,
  withRoofs,
} from "./model/mutate";
import { quantities } from "./model/quantities";
import { detectRooms, roomAtPoint } from "./model/rooms";
import { hitPlan, type DragHit } from "./model/selection";
import { sampleModel } from "./model/sample";
import type { BuildingModel, Discipline, ElectricalDevice, Point, Route, Surface } from "./model/types";
import { EszkozValaszto } from "./ui/EszkozValaszto";
import { mmPerPixelFromCentimeterSpan } from "./ui/hatter";
import { PlanCanvas, type CalibrationUi, type DraftPoint, type PlanBackground } from "./ui/PlanCanvas";
import { View3D } from "./ui/View3D";
import { downloadBuildingGlb } from "./ui/gltfExport";

const MODEL_KEY = "epulet-modell";
const NAMES_KEY = "epulet-helyiseg-nevek";
const HATTER_KEY = "epulet-hatter";
const API_MODEL = "/api/model";
/** A modellmentés 5 MB. Ennél nagyobb dataUrl a kép végpontra megy. */
const HATTER_INLINE_LIMIT = 1_200_000;

type Tool = "kijeloles" | "fal" | "ajto" | "ablak" | "festes" | "burkolat" | "dugalj" | "nyomvonal";

interface Selection {
  wallIds: string[];
  openingIds: string[];
  electricalIds: string[];
  routeIds: string[];
  roomId: string | null;
}

const URES_KIJELOLES: Selection = {
  wallIds: [],
  openingIds: [],
  electricalIds: [],
  routeIds: [],
  roomId: null,
};
type RouteSystem = Route["system"];
type DeviceKind = ElectricalDevice["kind"];
type HatterForras = "none" | "desktop" | "dokumentum" | "fajl";

interface Kalibracio {
  image: HTMLImageElement;
  widthPx: number;
  heightPx: number;
  dataUrl: string;
  contentType: string;
  points: Point[];
  previousBackground: PlanBackground | null;
  previousDoc: HatterDokumentum | null;
}

const DISCIPLINE_LABEL: Record<Discipline, string> = {
  FALAZAT: "Falazat",
  SZARAZEPITES: "Szárazépítés",
  NYILASZARO: "Nyílászáró",
  FESTES: "Festés",
  BURKOLAS: "Burkolás",
  VILLAMOS: "Villamos",
  GEPESZET: "Gépészet",
  TETO: "Tető",
};

const SURFACE_KIND: Record<Surface["kind"], string> = {
  FAL: "Fal",
  PADLO: "Padló",
  MENNYEZET: "Mennyezet",
};

export function App() {
  const [model, setModel] = useState<BuildingModel>(() => readStoredModel());
  const [roomNames, setRoomNames] = useState<Record<string, string>>(() => readStoredNames());
  const [hatterDoc, setHatterDoc] = useState<HatterDokumentum | null>(() => readStoredHatter());
  const [tool, setTool] = useState<Tool>("kijeloles");
  const [draft, setDraft] = useState<DraftPoint[]>([]);
  const [selection, setSelection] = useState<Selection>(URES_KIJELOLES);
  const [eszkozId, setEszkozId] = useState<number | null>(null);
  const [eszkozok, setEszkozok] = useState<EszkozSor[]>([]);
  const [thicknessText, setThicknessText] = useState("");
  const [wallHeightText, setWallHeightText] = useState("");
  const [openingKind, setOpeningKind] = useState<BuildingModel["openings"][number]["kind"]>("AJTO");
  const [offsetText, setOffsetText] = useState("300");
  const [widthText, setWidthText] = useState("900");
  const [heightText, setHeightText] = useState("2100");
  const [sillText, setSillText] = useState("0");
  const [electricalKind, setElectricalKind] = useState<DeviceKind>("DUGALJ");
  const [routeSystem, setRouteSystem] = useState<RouteSystem>("VILLAMOS");
  const [pitchText, setPitchText] = useState("300");
  const [eaveText, setEaveText] = useState("0");
  const [status, setStatus] = useState("Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe.");
  const [fitToken, setFitToken] = useState(0);
  const [apiReady, setApiReady] = useState<"unknown" | "off" | "on">("unknown");
  const [background, setBackground] = useState<PlanBackground | null>(null);
  const [kalibralas, setKalibralas] = useState<Kalibracio | null>(null);
  const [lengthText, setLengthText] = useState("");
  const skipSave = useRef(true);
  const hatterForras = useRef<HatterForras>("none");
  const uploadedKey = useRef("");
  const modelRef = useRef(model);
  const selectionRef = useRef(selection);
  const dragBase = useRef<BuildingModel | null>(null);
  modelRef.current = model;
  selectionRef.current = selection;

  const rooms = useMemo(() => detectRooms(model), [model]);
  const namedRooms = useMemo(
    () => rooms.map((room) => ({ ...room, name: roomNames[room.id]?.trim() || room.name })),
    [rooms, roomNames],
  );
  const lines = useMemo(() => quantities(model, roomNames), [model, roomNames]);
  const selectedOpening = selection.openingIds.length === 1
    ? model.openings.find((opening) => opening.id === selection.openingIds[0]) ?? null
    : null;
  const objectCount = selection.wallIds.length + selection.openingIds.length + selection.electricalIds.length + selection.routeIds.length;
  const selectedWall = objectCount === 1 && selection.wallIds.length === 1
    ? model.walls.find((wall) => wall.id === selection.wallIds[0]) ?? null
    : null;
  const selectedRoom = objectCount === 0
    ? namedRooms.find((room) => room.id === selection.roomId) ?? null
    : null;

  useEffect(() => {
    localStorage.setItem(MODEL_KEY, JSON.stringify(model));
  }, [model]);

  useEffect(() => {
    localStorage.setItem(NAMES_KEY, JSON.stringify(roomNames));
  }, [roomNames]);

  useEffect(() => {
    if (!hatterDoc) {
      localStorage.removeItem(HATTER_KEY);
      return;
    }
    try {
      localStorage.setItem(HATTER_KEY, JSON.stringify(hatterDoc));
    } catch {
      const meta = { mmPerPixel: hatterDoc.mmPerPixel, contentType: hatterDoc.contentType };
      try {
        localStorage.setItem(HATTER_KEY, JSON.stringify(meta));
      } catch {
        /* a böngésző kvótája megtelt */
      }
    }
  }, [hatterDoc]);

  useEffect(() => {
    const stored = readStoredHatter();
    if (!stored?.dataUrl) return;
    let cancelled = false;
    void loadHtmlImage(stored.dataUrl).then((image) => {
      if (cancelled || hatterForras.current !== "none") return;
      if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return;
      setBackground({
        image,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        mmPerPixel: stored.mmPerPixel,
      });
    }).catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    setThicknessText(selectedWall ? String(selectedWall.thicknessMm) : "");
    setWallHeightText(selectedWall ? String(selectedWall.heightMm) : "");
  }, [selectedWall, selectedWall?.thicknessMm, selectedWall?.heightMm]);

  useEffect(() => {
    if (!selectedOpening) return;
    setOpeningKind(selectedOpening.kind);
    setOffsetText(String(Math.round(selectedOpening.offsetMm)));
    setWidthText(String(selectedOpening.widthMm));
    setHeightText(String(selectedOpening.heightMm));
    setSillText(String(selectedOpening.sillMm));
  }, [selectedOpening]);

  useEffect(() => {
    valtTeljesKepernyo("be");
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 4000);
    let cancelled = false;
    (async () => {
      try {
        const response = await fetch(API_MODEL, {
          signal: controller.signal,
          cache: "no-store",
          headers: { Accept: "application/json" },
        });
        if (!response.ok) throw new Error(String(response.status));
        const parsed = parseApiDocument(await response.json());
        if (!parsed.ok) throw new Error(parsed.error);
        if (cancelled) return;
        skipSave.current = true;
        setModel(parsed.model);
        setRoomNames(parsed.roomNames);
        setFitToken((value) => value + 1);
        setApiReady("on");
        if (parsed.hatter && hatterForras.current !== "fajl") {
          hatterForras.current = "dokumentum";
          const image = await imageFromHatter(parsed.hatter, controller.signal);
          if (!cancelled && image && hatterForras.current === "dokumentum") {
            setHatterDoc(parsed.hatter);
            setBackground(image);
          }
        }
      } catch {
        if (!cancelled) setApiReady("off");
      } finally {
        window.clearTimeout(timer);
      }
    })();
    return () => {
      cancelled = true;
      controller.abort();
      window.clearTimeout(timer);
    };
  }, []);

  useEffect(() => {
    if (apiReady !== "on") return;
    let cancelled = false;
    void fetch("/api/eszkozok", { cache: "no-store", headers: { Accept: "application/json" } })
      .then((response) => (response.ok ? response.json() : null))
      .then((body) => {
        if (!cancelled && body) setEszkozok(parseEszkozLista(body));
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [apiReady]);

  useEffect(() => {
    if (apiReady !== "on" || kalibralas) return;
    if (skipSave.current) {
      skipSave.current = false;
      return;
    }
    const snapshot = hatterDoc;
    const timer = window.setTimeout(() => {
      void (async () => {
        let stored = snapshot;
        if (stored?.dataUrl && stored.dataUrl.length > HATTER_INLINE_LIMIT) {
          const key = hatterKulcs(stored);
          if (uploadedKey.current !== key) {
            try {
              const blob = await (await fetch(stored.dataUrl)).blob();
              const response = await fetch("/api/hatter-kep", {
                method: "PUT",
                headers: { "Content-Type": blob.type || stored.contentType || "application/octet-stream" },
                body: blob,
              });
              if (!response.ok) return;
              uploadedKey.current = key;
            } catch {
              return;
            }
          }
          stored = { mmPerPixel: stored.mmPerPixel, contentType: "image/png" };
        }
        const body = JSON.stringify(buildingDocument(model, roomNames, quantities(model, roomNames), stored));
        await fetch(API_MODEL, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body,
        }).catch(() => undefined);
      })();
    }, 400);
    return () => window.clearTimeout(timer);
  }, [apiReady, model, roomNames, hatterDoc, kalibralas]);

  useEffect(() => {
    if (hatterForras.current === "dokumentum" || hatterForras.current === "fajl") return;
    const controller = new AbortController();
    let cancelled = false;
    let objectUrl = "";
    (async () => {
      try {
        const response = await fetch("/api/hatter", {
          signal: controller.signal,
          cache: "no-store",
          headers: { Accept: "application/json" },
        });
        if (!response.ok) return;
        const body = await response.json() as { vanHatter?: unknown; mmPerPixel?: unknown; kepUrl?: unknown };
        if (body.vanHatter !== true || typeof body.mmPerPixel !== "number" || !(body.mmPerPixel > 0)) return;
        const kepUrl = typeof body.kepUrl === "string" && body.kepUrl.startsWith("/") && !body.kepUrl.startsWith("//")
          ? body.kepUrl
          : "/api/hatter-kep";
        const imageResponse = await fetch(kepUrl, { signal: controller.signal, cache: "no-store" });
        if (!imageResponse.ok) return;
        const blob = await imageResponse.blob();
        objectUrl = URL.createObjectURL(blob);
        const image = await loadHtmlImage(objectUrl);
        if (cancelled || hatterForras.current === "dokumentum" || hatterForras.current === "fajl") return;
        if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return;
        hatterForras.current = "desktop";
        setBackground({
          image,
          widthPx: image.naturalWidth,
          heightPx: image.naturalHeight,
          mmPerPixel: body.mmPerPixel,
        });
        setHatterDoc({ mmPerPixel: body.mmPerPixel, contentType: "image/png" });
      } catch {
        /* nincs asztali háttér */
      } finally {
        if (objectUrl) URL.revokeObjectURL(objectUrl);
      }
    })();
    return () => {
      cancelled = true;
      controller.abort();
    };
  }, []);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      const tag = (event.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "SELECT" || tag === "TEXTAREA") return;
      if (event.key === "F11") {
        event.preventDefault();
        valtTeljesKepernyo("valt");
        return;
      }
      if (event.key === "Enter") commitDraft();
      if (event.key === "Escape") {
        if (document.fullscreenElement) {
          event.preventDefault();
          valtTeljesKepernyo("ki");
          return;
        }
        if (nativKepernyo("ki")) {
          event.preventDefault();
          return;
        }
        setDraft([]);
        if (kalibralas) cancelCalibration();
      }
      if (event.key === "Delete" && !kalibralas && kijelolesSzam(selectionRef.current) > 0) {
        event.preventDefault();
        const current = selectionRef.current;
        setModel((live) => deleteSelection(live, current));
        const cleared = URES_KIJELOLES;
        selectionRef.current = cleared;
        setSelection(cleared);
        setStatus("Kijelölés törölve.");
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  function eszkozCimke(id: number | null): string {
    if (id == null) return "";
    return eszkozok.find((item) => item.id === id)?.name ?? `eszköz ${id}`;
  }

  function wallSpec(): { discipline: "FALAZAT" | "SZARAZEPITES"; thicknessMm: number } | null {
    if (eszkozId == null) return null;
    const eszkoz = eszkozok.find((item) => item.id === eszkozId);
    if (!eszkoz) return null;
    const discipline = wallDisciplineOf(eszkoz);
    const thicknessMm = thicknessMmOf(eszkoz);
    if (!discipline || !(thicknessMm != null && thicknessMm > 0)) return null;
    return { discipline, thicknessMm };
  }

  function onEszkoz(id: number | null) {
    setEszkozId(id);
    const eszkoz = id == null ? undefined : eszkozok.find((item) => item.id === id);
    const discipline = eszkoz ? wallDisciplineOf(eszkoz) : null;
    const thickness = eszkoz ? thicknessMmOf(eszkoz) : null;
    if (discipline) {
      setTool("fal");
      setDraft([]);
    }
    if (selectedWall) {
      setModel((current) => updateWall(current, selectedWall.id, {
        eszkozId: id,
        ...(discipline ? { discipline } : {}),
        ...(thickness ? { thicknessMm: thickness } : {}),
      }));
      setStatus(discipline
        ? `A fal eszköze: ${eszkoz?.name ?? id}. A többi fal nem változott.`
        : "Az eszköz a kijelölt falra került.");
      return;
    }
    if (!eszkoz) {
      setStatus("Válassz eszközt.");
      return;
    }
    if (discipline && thickness != null && thickness > 0) setStatus(`Fal eszköz, ${thickness} mm.`);
    else setStatus(`Eszköz: ${eszkoz.name}.`);
  }

  function chooseTool(next: Tool) {
    setTool(next);
    setDraft([]);
    if (next === "ajto") {
      setOpeningKind("AJTO");
      setOffsetText("300");
      setWidthText("900");
      setHeightText("2100");
      setSillText("0");
    }
    if (next === "ablak") {
      setOpeningKind("ABLAK");
      setOffsetText("300");
      setWidthText("1200");
      setHeightText("1500");
      setSillText("900");
    }
    if (next === "kijeloles") {
      setStatus("Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe.");
    }
  }

  function applySelection(next: Selection, statusText?: string) {
    selectionRef.current = next;
    setSelection(next);
    if (statusText) setStatus(statusText);
  }

  function selectWall(id: string) {
    const wall = model.walls.find((item) => item.id === id);
    if (wall) setEszkozId(wall.eszkozId);
    applySelection({ ...URES_KIJELOLES, wallIds: [id] }, "Húzd a kijelölt elemet.");
  }

  function selectRoom(id: string) {
    const room = namedRooms.find((item) => item.id === id);
    applySelection({ ...URES_KIJELOLES, roomId: id }, room ? `Terület kijelölve: ${room.name}.` : "Terület kijelölve.");
  }

  function clearSelection() {
    applySelection(URES_KIJELOLES, "Nincs kijelölés.");
  }

  function removeSelection() {
    const current = selectionRef.current;
    setModel((live) => deleteSelection(live, current));
    applySelection(URES_KIJELOLES, "Kijelölés törölve.");
  }

  function onDragStart(hit: DragHit, shift: boolean) {
    const current = selectionRef.current;
    let next = current;
    if (hit && hit.kind !== "room" && shift) next = toggleHit(current, hit);
    else if (hit && hit.kind !== "room" && !hasHit(current, hit)) next = onlyHit(hit);
    selectionRef.current = next;
    setSelection(next);
    dragBase.current = modelRef.current;
    if (kijelolesSzam(next) > 0) setStatus("Húzd a kijelölt elemet.");
  }

  function onDragMove(dx: number, dy: number) {
    const base = dragBase.current;
    if (!base) return;
    setModel(translateSelection(base, selectionRef.current, dx, dy));
  }

  function onNodeDragStart() {
    dragBase.current = modelRef.current;
  }

  function onNodeDragMove(nodeId: string, dx: number, dy: number) {
    const base = dragBase.current;
    if (!base) return;
    const node = base.nodes.find((item) => item.id === nodeId);
    if (!node) return;
    setModel(moveNode(base, nodeId, node.x + dx, node.y + dy));
  }

  function commitWallSize() {
    if (!selectedWall) return;
    const thickness = Number(thicknessText.trim().replace(",", "."));
    const height = Number(wallHeightText.trim().replace(",", "."));
    if (!(thickness > 0) || !(height > 0)) {
      setStatus("A vastagság és a magasság legyen pozitív.");
      return;
    }
    setModel((current) => updateWall(current, selectedWall.id, { thicknessMm: thickness, heightMm: height }));
    setStatus("A fal mérete frissült. A többi fal nem mozdult.");
  }

  function commitDraft(points?: DraftPoint[]) {
    const source = points ?? draft;
    if (tool !== "fal" && tool !== "nyomvonal") return;
    if (source.length < 2) {
      setStatus(tool === "nyomvonal" ? "A nyomvonalhoz legalább két pont kell." : "A falhoz legalább két pont kell.");
      return;
    }
    if (tool === "nyomvonal") {
      setModel(addRoute(model, {
        eszkozId,
        system: routeSystem,
        points: source.map((point) => ({ x: point.x, y: point.y })),
      }));
      setDraft([]);
      setStatus("Nyomvonal rögzítve.");
      return;
    }
    const spec = wallSpec();
    if (!spec) {
      setStatus("Válassz eszközt.");
      return;
    }
    const before = new Set(detectRooms(model).map((room) => room.id));
    const next = addPolylineWall(model, source, {
      discipline: spec.discipline,
      thicknessMm: spec.thicknessMm,
      heightMm: 2700,
      eszkozId,
    });
    if (next === model) {
      setStatus("A pontok egybeesnek.");
      return;
    }
    setModel(next);
    setDraft([]);
    const created = detectRooms(next).filter((room) => !before.has(room.id));
    if (created.length > 0) {
      const room = created[0];
      setStatus(`Helyiség: ${room.name}, ${room.areaM2.toFixed(2)} m².`);
      return;
    }
    setStatus("Fal rögzítve. A vonallánc egy fal; a T-csatlakozás kettévágja a fogadó falat.");
  }

  function placeRoof(kind: "LAPOS" | "NYEREG") {
    const pitch = Number(pitchText.trim().replace(",", "."));
    const eave = Number(eaveText.trim().replace(",", "."));
    if (!Number.isFinite(pitch) || pitch < 0 || !Number.isFinite(eave) || eave < 0) {
      setStatus("A lejtés és az eresz nem lehet negatív szám.");
      return;
    }
    const id = freshId("t", []);
    setModel(withRoofs(model, [{
      id,
      kind,
      eszkozId,
      roomIds: [],
      pitchPermille: pitch,
      eaveMm: eave,
    }]));
    const empty = rooms.length === 0 ? " Nincs zárt helyiség, a felület 0 m²." : "";
    setStatus(kind === "LAPOS" ? `Lapostető rögzítve.${empty}` : `Nyeregtető rögzítve.${empty}`);
  }

  function downloadGltf() {
    void downloadBuildingGlb(model).then(
      () => setStatus("glTF letöltve."),
      () => setStatus("A glTF export nem sikerült."),
    );
  }

  function placeOpening() {
    const wallId = selection.wallIds[0] ?? null;
    if (!wallId) {
      setStatus("Először jelöljön ki egy falat.");
      return;
    }
    const result = addOpening(model, {
      wallId,
      eszkozId,
      kind: openingKind,
      offsetMm: Number(offsetText),
      widthMm: Number(widthText),
      heightMm: Number(heightText),
      sillMm: Number(sillText),
    });
    if (!result.ok) {
      setStatus(result.error);
      return;
    }
    setModel(result.model);
    setStatus("Nyílászáró elhelyezve.");
  }

  function assignFinish(
    roomId: string,
    kind: Surface["kind"],
    wallId: string | null,
    discipline: "FESTES" | "BURKOLAS",
  ) {
    setModel(assignSurface(model, { roomId, kind, wallId, eszkozId, discipline }));
    setStatus("Felület hozzárendelve.");
  }

  function onPrimary(raw: Point, snapped: DraftPoint, shift = false) {
    if (kalibralas) {
      if (kalibralas.points.length >= 2) return;
      const points = [...kalibralas.points, { x: raw.x, y: raw.y }];
      setKalibralas({ ...kalibralas, points });
      setStatus(points.length < 2
        ? "Első pont megvan. Kattintson a másodikra."
        : "Adja meg a két pont távolságát centiméterben.");
      return;
    }
    if (tool === "kijeloles") {
      const hit = hitPlan(model, rooms, raw.x, raw.y);
      if (shift && hit && hit.kind !== "room") {
        applySelection(toggleHit(selection, hit), "Húzd a kijelölt elemet.");
        return;
      }
      if (!hit) {
        clearSelection();
        return;
      }
      if (hit.kind === "room") {
        selectRoom(hit.id);
        return;
      }
      if (hit.kind === "wall") {
        const wall = model.walls.find((item) => item.id === hit.id);
        if (wall) setEszkozId(wall.eszkozId);
      }
      applySelection(onlyHit(hit), "Húzd a kijelölt elemet.");
      return;
    }
    if (tool === "fal" || tool === "nyomvonal") {
      if (tool === "fal" && !wallSpec()) {
        setStatus("Válassz eszközt.");
        return;
      }
      const last = draft[draft.length - 1];
      if (last && last.x === snapped.x && last.y === snapped.y) return;
      const nextPoints = [...draft, snapped];
      if (tool === "fal") {
        const spec = wallSpec();
        if (spec && nextPoints.length >= 2) {
          const before = new Set(detectRooms(model).map((room) => room.id));
          const preview = addPolylineWall(model, nextPoints, {
            discipline: spec.discipline,
            thicknessMm: spec.thicknessMm,
            heightMm: 2700,
            eszkozId,
          });
          const created = preview === model ? [] : detectRooms(preview).filter((room) => !before.has(room.id));
          if (created.length > 0) {
            setModel(preview);
            setDraft([]);
            const room = created[0];
            setStatus(`Helyiség: ${room.name}, ${room.areaM2.toFixed(2)} m².`);
            return;
          }
        }
      }
      setDraft(nextPoints);
      return;
    }
    if (tool === "ajto" || tool === "ablak") {
      const hit = hitPlan(model, rooms, raw.x, raw.y);
      const wallId = hit?.kind === "wall"
        ? hit.id
        : hit?.kind === "opening"
          ? model.openings.find((opening) => opening.id === hit.id)?.wallId ?? null
          : null;
      if (!wallId) {
        setStatus("Kattintson egy falra.");
        return;
      }
      selectWall(wallId);
      setStatus(`Fal kijelölve: ${wallId}. Adja meg az eltolást és a méretet.`);
      return;
    }
    if (tool === "festes" || tool === "burkolat") {
      const discipline = tool === "festes" ? "FESTES" : "BURKOLAS";
      const hit = nearestWall(model, raw.x, raw.y, 80);
      const room = roomAtPoint(rooms, raw.x, raw.y);
      const wall = hit ? model.walls.find((item) => item.id === hit.id) : undefined;
      const onWall = Boolean(hit && wall && hit.distanceMm <= wall.thicknessMm / 2 + 40);
      if (onWall && hit) {
        const host = room && room.wallIds.includes(hit.id) ? room : rooms.find((item) => item.wallIds.includes(hit.id));
        if (!host) {
          setStatus("Ehhez a falhoz nincs zárt helyiség.");
          return;
        }
        setModel(assignSurface(model, { roomId: host.id, kind: "FAL", wallId: hit.id, eszkozId, discipline }));
        setStatus("Falfelület hozzárendelve.");
        return;
      }
      if (room) {
        setModel(assignSurface(model, { roomId: room.id, kind: "PADLO", wallId: null, eszkozId, discipline }));
        setStatus(discipline === "FESTES" ? "Padló festése hozzárendelve." : "Padló burkolata hozzárendelve.");
        return;
      }
      setStatus("Kattintson egy zárt helyiségbe vagy annak falára.");
      return;
    }
    const room = roomAtPoint(rooms, snapped.x, snapped.y);
    setModel(addElectrical(model, {
      roomId: room?.id ?? null,
      eszkozId,
      kind: electricalKind,
      x: snapped.x,
      y: snapped.y,
    }));
    setStatus("Villamos pont elhelyezve.");
  }

  function applyScale() {
    if (!kalibralas || kalibralas.points.length < 2) {
      setStatus("Kattintson két pontra az alaprajzon.");
      return;
    }
    const cm = Number(lengthText.trim().replace(",", "."));
    const [a, b] = kalibralas.points;
    const pixels = Math.hypot(b.x - a.x, b.y - a.y);
    const mm = mmPerPixelFromCentimeterSpan(cm, pixels);
    if (!(mm > 0)) {
      setStatus("A hossz legyen pozitív centiméter.");
      return;
    }
    const doc: HatterDokumentum = {
      mmPerPixel: mm,
      contentType: kalibralas.contentType,
      dataUrl: kalibralas.dataUrl,
    };
    hatterForras.current = "fajl";
    setHatterDoc(doc);
    setBackground({
      image: kalibralas.image,
      widthPx: kalibralas.widthPx,
      heightPx: kalibralas.heightPx,
      mmPerPixel: mm,
    });
    setKalibralas(null);
    setFitToken((value) => value + 1);
    setStatus("Alaprajz a falak alatt. A bal felső sarok a (0, 0), a +Y lefelé mutat.");
  }

  function cancelCalibration() {
    if (!kalibralas) return;
    hatterForras.current = kalibralas.previousBackground ? "fajl" : "none";
    setBackground(kalibralas.previousBackground);
    setHatterDoc(kalibralas.previousDoc);
    setKalibralas(null);
    setFitToken((value) => value + 1);
    setStatus("Az alaprajz betöltése megszakítva.");
  }

  async function onAlaprajz(file: File) {
    const name = file.name.toLowerCase();
    const pdf = file.type === "application/pdf" || name.endsWith(".pdf");
    const raster = file.type === "image/png"
      || file.type === "image/jpeg"
      || name.endsWith(".png")
      || name.endsWith(".jpg")
      || name.endsWith(".jpeg");
    if (!pdf && !raster) {
      setStatus("PNG, JPG vagy PDF tölthető be.");
      return;
    }
    const before = hatterForras.current;
    hatterForras.current = "fajl";
    try {
      const dataUrl = pdf ? await pdfToDataUrl(file) : await readFileAsDataUrl(file);
      const contentType = pdf ? "image/png" : (file.type || (name.endsWith(".png") ? "image/png" : "image/jpeg"));
      const image = await loadHtmlImage(dataUrl);
      if (image.naturalWidth <= 0 || image.naturalHeight <= 0) throw new Error("kep");
      setLengthText("");
      setDraft([]);
      setKalibralas({
        image,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        dataUrl,
        contentType,
        points: [],
        previousBackground: background,
        previousDoc: hatterDoc,
      });
      setBackground({
        image,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        mmPerPixel: 1,
      });
      setFitToken((value) => value + 1);
      setStatus("Kattintson két pontra az alaprajzon, majd adja meg a távolságot centiméterben.");
    } catch {
      hatterForras.current = before;
      setStatus(pdf ? "A PDF első oldala nem lett kép." : "Az alaprajz nem olvasható.");
    }
  }

  function loadSample() {
    setModel(sampleModel());
    setRoomNames({});
    setDraft([]);
    applySelection({ ...URES_KIJELOLES, wallIds: ["w1"] });
    setFitToken((value) => value + 1);
    setStatus("Minta betöltve: 4×3 m szoba, ajtó, festés, burkolat, dugalj, vízvezeték.");
  }

  function newModel() {
    setModel(emptyModel("Új épület"));
    setRoomNames({});
    setDraft([]);
    applySelection(URES_KIJELOLES);
    setFitToken((value) => value + 1);
    setStatus("Üres modell.");
  }

  function exportJson() {
    const body = JSON.stringify(buildingDocument(model, roomNames, lines, hatterDoc), null, 2);
    const blob = new Blob([body], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "epulet-modell.json";
    link.click();
    URL.revokeObjectURL(url);
    setStatus("JSON letöltve: modell, helyiségnevek és mennyiségek.");
  }

  async function importJson(file: File) {
    try {
      const parsed = parseApiDocument(JSON.parse(await file.text()));
      if (!parsed.ok) {
        setStatus(parsed.error);
        return;
      }
      setModel(parsed.model);
      setRoomNames(parsed.roomNames);
      setDraft([]);
      applySelection(URES_KIJELOLES);
      setFitToken((value) => value + 1);
      if (parsed.hatter) {
        hatterForras.current = "dokumentum";
        const image = await imageFromHatter(parsed.hatter);
        if (image) {
          setHatterDoc(parsed.hatter);
          setBackground(image);
        }
      }
      setStatus("Modell betöltve.");
    } catch {
      setStatus("A JSON nem olvasható.");
    }
  }

  if (apiReady === "unknown") {
    return (
      <div className="app">
        <header className="toolbar">
          <span className="brand">Épület tervező</span>
          <span className="status">Modell betöltése…</span>
        </header>
      </div>
    );
  }

  const drawing = tool === "fal" || tool === "nyomvonal";
  const kijelolve = kijelolesSzam(selection) > 0 || selection.roomId != null;
  const hint = kalibralas
    ? "Két pont az alaprajzon, majd a valós hossz centiméterben. A kép bal felső sarka a (0, 0)."
    : tool === "fal" && !wallSpec()
      ? "Válassz eszközt."
      : tool === "kijeloles" && kijelolve
        ? "Húzd a kijelölt elemet."
        : drawing
          ? "100 mm rács, csomóponthoz 150 mm. Jobb gomb: mozgatás. Dupla kattintás vagy Enter: kész."
          : tool === "kijeloles"
            ? "Fal: a középvonal 150 mm-es sávja. Shift: több fal vagy nyílás. Helyiség: a belseje."
            : "Jobb gombbal mozgatható a rajz, görgővel nagyítható.";
  const canvasDraft = kalibralas
    ? kalibralas.points.map((point) => ({ x: point.x, y: point.y, nodeId: null }))
    : draft;
  const calibrationUi: CalibrationUi | null = kalibralas
    ? {
      pointCount: kalibralas.points.length,
      lengthText,
      onLength: setLengthText,
      onApply: applyScale,
      onCancel: cancelCalibration,
    }
    : null;
  const roomSurfaces = selectedRoom
    ? model.surfaces.filter((surface) => surface.roomId === selectedRoom.id)
    : [];

  return (
    <div className="app">
      <header className="toolbar">
        <span className="brand">Épület tervező</span>
        <div className="tool-group">
          <span className="tool-label">Kijelölés</span>
          <button className={tool === "kijeloles" ? "active" : ""} onClick={() => chooseTool("kijeloles")}>Kijelölés</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Fal</span>
          <button className={tool === "fal" ? "active" : ""} onClick={() => chooseTool("fal")}>Fal</button>
          <EszkozValaszto eszkozok={eszkozok} value={eszkozId} onChange={onEszkoz} />
          <button onClick={() => commitDraft()} disabled={tool !== "fal" || draft.length < 2}>Fal kész</button>
          <button onClick={() => setDraft([])} disabled={draft.length === 0}>Mégse</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Nyílászáró</span>
          <button className={tool === "ajto" ? "active" : ""} onClick={() => chooseTool("ajto")}>Ajtó</button>
          <button className={tool === "ablak" ? "active" : ""} onClick={() => chooseTool("ablak")}>Ablak</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Felület</span>
          <button className={tool === "festes" ? "active" : ""} onClick={() => chooseTool("festes")}>Festés</button>
          <button className={tool === "burkolat" ? "active" : ""} onClick={() => chooseTool("burkolat")}>Burkolat</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Szerelvény</span>
          <button className={tool === "dugalj" && electricalKind === "DUGALJ" ? "active" : ""} onClick={() => { chooseTool("dugalj"); setElectricalKind("DUGALJ"); }}>Dugalj</button>
          <button className={tool === "dugalj" && electricalKind === "KAPCSZO" ? "active" : ""} onClick={() => { chooseTool("dugalj"); setElectricalKind("KAPCSZO"); }}>Kapcsoló</button>
          <button className={tool === "dugalj" && electricalKind === "LAMPA" ? "active" : ""} onClick={() => { chooseTool("dugalj"); setElectricalKind("LAMPA"); }}>Lámpa</button>
          <button className={tool === "dugalj" && electricalKind === "SZEKRENY" ? "active" : ""} onClick={() => { chooseTool("dugalj"); setElectricalKind("SZEKRENY"); }}>Szekrény</button>
          <button className={tool === "nyomvonal" ? "active" : ""} onClick={() => chooseTool("nyomvonal")}>Nyomvonal</button>
          <label className="field">
            Rendszer
            <select
              value={routeSystem}
              onChange={(event) => {
                setRouteSystem(event.target.value as RouteSystem);
                setTool("nyomvonal");
                setDraft([]);
              }}
            >
              <option value="VILLAMOS">Villamos</option>
              <option value="VIZ">Víz</option>
              <option value="LEFOLYO">Lefolyó</option>
              <option value="FUTES">Fűtés</option>
              <option value="SZELLOZES">Szellőzés</option>
            </select>
          </label>
          <button onClick={() => commitDraft()} disabled={tool !== "nyomvonal" || draft.length < 2}>Nyomvonal kész</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Tető</span>
          <label className="field">
            Lejtés ‰
            <input inputMode="decimal" value={pitchText} onChange={(event) => setPitchText(event.target.value)} />
          </label>
          <label className="field">
            Eresz mm
            <input inputMode="decimal" value={eaveText} onChange={(event) => setEaveText(event.target.value)} />
          </label>
          <button className={model.roofs?.some((roof) => roof.kind === "LAPOS") ? "active" : ""} onClick={() => placeRoof("LAPOS")}>Lapostető</button>
          <button className={model.roofs?.some((roof) => roof.kind === "NYEREG") ? "active" : ""} onClick={() => placeRoof("NYEREG")}>Nyeregtető</button>
        </div>
        <div className="tool-group">
          <span className="tool-label">Fájl</span>
          <button onClick={loadSample}>Minta</button>
          <button onClick={newModel}>Új modell</button>
          <button onClick={exportJson}>Export JSON</button>
          <label className="file-button">
            Import JSON
            <input
              type="file"
              accept="application/json,.json"
              onChange={(event) => {
                const file = event.target.files?.[0];
                event.target.value = "";
                if (file) void importJson(file);
              }}
            />
          </label>
          <button onClick={downloadGltf}>glTF letöltés</button>
          <button onClick={() => { setModel(snapCloseNodes(model, 1)); setStatus("1 mm-en belüli csomópontok illesztve."); }}>Illesztés 1 mm</button>
          <button type="button" onClick={() => valtTeljesKepernyo("valt")}>Teljes képernyő</button>
        </div>
        <span className="status">{status}</span>
      </header>

      <PlanCanvas
        model={model}
        rooms={namedRooms}
        draft={canvasDraft}
        selectedWallIds={selection.wallIds}
        selectedOpeningIds={selection.openingIds}
        selectedElectricalIds={selection.electricalIds}
        selectedRouteIds={selection.routeIds}
        selectedRoomId={selection.roomId}
        dragEnabled={tool === "kijeloles" && !kalibralas}
        fitToken={fitToken}
        hint={hint}
        background={background}
        calibration={calibrationUi}
        onLoadPlan={(file) => void onAlaprajz(file)}
        onPrimary={onPrimary}
        onCommit={commitDraft}
        onDragStart={onDragStart}
        onDragMove={onDragMove}
        onNodeDragStart={onNodeDragStart}
        onNodeDragMove={onNodeDragMove}
      />

      <div className="view-wrap">
        <View3D model={model} fitToken={fitToken} selectedWallId={selection.wallIds[0] ?? null} onSelectWall={selectWall} />
        <div className="hint">3D nézet — falra kattintás kijelöli a 2D falat. Forgatás húzással, nagyítás görgővel</div>
      </div>

      <aside className="side">
        <label className="field">
          Modellnév
          <input
            value={model.name}
            onChange={(event) => setModel({ ...model, name: event.target.value })}
          />
        </label>
        {apiReady === "on" && eszkozok.length === 0 ? (
          <p className="muted">Az eszközlista üres, vagy a program katalógusa nem érhető el.</p>
        ) : null}

        <h2>Kijelölés</h2>
        {objectCount > 1 ? (
          <section className="room">
            <p>{objectCount} elem kijelölve</p>
            <p className="muted">Húzd a kijelölt elemet. A Shift hozzáad a kijelöléshez.</p>
            <button type="button" onClick={removeSelection}>Kijelölés törlése</button>
          </section>
        ) : selectedWall ? (
          <section className="room">
            <p>Fal {selectedWall.id} · {DISCIPLINE_LABEL[selectedWall.discipline]}</p>
            <p className="muted">{selectedWall.eszkozId != null ? eszkozCimke(selectedWall.eszkozId) : "Nincs eszköz"}</p>
            <div className="opening-form">
              <label>
                Vastagság (mm)
                <input value={thicknessText} onChange={(event) => setThicknessText(event.target.value)} onBlur={commitWallSize} />
              </label>
              <label>
                Magasság (mm)
                <input value={wallHeightText} onChange={(event) => setWallHeightText(event.target.value)} onBlur={commitWallSize} />
              </label>
              <button type="button" onClick={removeSelection}>Fal törlése</button>
            </div>
            {selectedWall.nodeIds.map((nodeId) => {
              const node = model.nodes.find((item) => item.id === nodeId);
              if (!node) return null;
              return (
                <div className="inline" key={nodeId}>
                  <span>{nodeId}</span>
                  <input
                    key={`${nodeId}-x-${node.x}`}
                    aria-label={`${nodeId} X`}
                    defaultValue={node.x}
                    onBlur={(event) => {
                      const x = Number(event.target.value.replace(",", "."));
                      if (!Number.isFinite(x)) return;
                      setModel((current) => {
                        const live = current.nodes.find((item) => item.id === nodeId);
                        return live ? moveNode(current, nodeId, x, live.y) : current;
                      });
                    }}
                  />
                  <input
                    key={`${nodeId}-y-${node.y}`}
                    aria-label={`${nodeId} Y`}
                    defaultValue={node.y}
                    onBlur={(event) => {
                      const y = Number(event.target.value.replace(",", "."));
                      if (!Number.isFinite(y)) return;
                      setModel((current) => {
                        const live = current.nodes.find((item) => item.id === nodeId);
                        return live ? moveNode(current, nodeId, live.x, y) : current;
                      });
                    }}
                  />
                </div>
              );
            })}
            <p className="muted">Húzd a kijelölt elemet. A kék fogó a csomópont: azt minden fal követi, amelyik használja. A fal teste csak a kijelölt falakat viszi.</p>
          </section>
        ) : selectedRoom ? (
          <section className="room selected">
            <p>{selectedRoom.name}</p>
            <p className="muted">{selectedRoom.areaM2.toFixed(2)} m² · kerület {selectedRoom.perimeterM.toFixed(2)} m</p>
            <h3>Felületek</h3>
            {roomSurfaces.length === 0 ? <p className="muted">Nincs hozzárendelt felület.</p> : roomSurfaces.map((surface) => (
              <p key={surface.id} className="muted">
                {SURFACE_KIND[surface.kind]} · {DISCIPLINE_LABEL[surface.discipline]}
                {surface.wallId ? ` · ${surface.wallId}` : ""}
                {surface.eszkozId != null ? ` · ${eszkozCimke(surface.eszkozId)}` : ""}
              </p>
            ))}
          </section>
        ) : objectCount === 1 ? (
          <section className="room">
            <p>1 elem kijelölve</p>
            <p className="muted">Húzd a kijelölt elemet.</p>
            <button type="button" onClick={removeSelection}>Törlés</button>
          </section>
        ) : (
          <p className="muted">
            Kattintson egy falra, nyílásra, szerelvényre vagy nyomvonalra. Shift hozzáad. Üres hely törli a kijelölést.
            Húzd a kijelölt elemet.
          </p>
        )}

        <h2>Nyílászáró</h2>
        <p className="muted">{selection.wallIds[0] ? `Kijelölt fal: ${selection.wallIds[0]}` : "Ajtó vagy ablak eszközzel kattintson egy falra. A lerakott nyílás a falon húzható."}</p>
        <div className="opening-form">
          <label>
            Típus
            <select value={openingKind} onChange={(event) => setOpeningKind(event.target.value as "AJTO" | "ABLAK")}>
              <option value="AJTO">Ajtó</option>
              <option value="ABLAK">Ablak</option>
            </select>
          </label>
          <label>
            Eltolás (mm)
            <input value={offsetText} onChange={(event) => setOffsetText(event.target.value)} />
          </label>
          <label>
            Szélesség (mm)
            <input value={widthText} onChange={(event) => setWidthText(event.target.value)} />
          </label>
          <label>
            Magasság (mm)
            <input value={heightText} onChange={(event) => setHeightText(event.target.value)} />
          </label>
          <label>
            Parapet (mm)
            <input value={sillText} onChange={(event) => setSillText(event.target.value)} />
          </label>
          <button onClick={placeOpening}>Nyílászáró elhelyezése</button>
        </div>

        <h2>Helyiségek</h2>
        {namedRooms.length === 0 ? (
          <p className="muted">Nincs zárt helyiség. A falaknak közös csomóponttal kell körbezárniuk; rés esetén nem keletkezik helyiség.</p>
        ) : namedRooms.map((room) => (
          <section className={room.id === selection.roomId ? "room selected" : "room"} key={room.id}>
            <input
              aria-label="Helyiség neve"
              value={roomNames[room.id] ?? room.name}
              onChange={(event) => setRoomNames({ ...roomNames, [room.id]: event.target.value })}
            />
            <p className="muted">{room.areaM2.toFixed(2)} m² · kerület {room.perimeterM.toFixed(2)} m · belmagasság {room.heightMm} mm</p>
            <div className="room-actions">
              <button onClick={() => assignFinish(room.id, "PADLO", null, "FESTES")}>Padló festése</button>
              <button onClick={() => assignFinish(room.id, "PADLO", null, "BURKOLAS")}>Padló burkolása</button>
              <button onClick={() => assignFinish(room.id, "MENNYEZET", null, "FESTES")}>Mennyezet festése</button>
              <button onClick={() => assignFinish(room.id, "MENNYEZET", null, "BURKOLAS")}>Mennyezet burkolása</button>
            </div>
            {room.wallIds.map((wallId) => (
              <div className="inline" key={wallId}>
                <span>{wallId}</span>
                <button onClick={() => assignFinish(room.id, "FAL", wallId, "FESTES")}>Festés</button>
                <button onClick={() => assignFinish(room.id, "FAL", wallId, "BURKOLAS")}>Burkolat</button>
              </div>
            ))}
          </section>
        ))}

        <h2>Mennyiségek</h2>
        {lines.length === 0 ? <p className="muted">Még nincs mennyiség.</p> : (
          <table>
            <thead>
              <tr>
                <th>Szakág</th>
                <th>Megnevezés</th>
                <th>Helyiség</th>
                <th className="num">Mennyiség</th>
              </tr>
            </thead>
            <tbody>
              {lines.map((line, index) => (
                <tr key={`${line.label}-${index}`}>
                  <td>{DISCIPLINE_LABEL[line.discipline]}</td>
                  <td>{line.label}{line.eszkozId !== null ? ` · ${eszkozCimke(line.eszkozId)}` : ""}</td>
                  <td>{line.roomName}</td>
                  <td className="num">{line.unit === "db" ? line.quantity.toFixed(0) : line.quantity.toFixed(2)} {line.unit}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        <p className="muted">Csomópont: {model.nodes.length} · Fal: {model.walls.length}</p>
      </aside>
    </div>
  );
}

let kepernyoTiltas = 0;

function nativKepernyo(muvelet: string): boolean {
  const hid = (window as Window & { epuletTeljesKepernyo?: (m?: string) => unknown }).epuletTeljesKepernyo;
  if (typeof hid !== "function") return false;
  const valasz = hid(muvelet);
  if (muvelet === "ki") return valasz === true;
  return true;
}

function valtTeljesKepernyo(muvelet: "be" | "ki" | "valt") {
  if (muvelet === "valt") {
    const most = Date.now();
    if (most - kepernyoTiltas < 350) return;
    kepernyoTiltas = most;
  }
  if (nativKepernyo(muvelet)) return;
  if (muvelet === "ki" || (muvelet === "valt" && document.fullscreenElement)) {
    void document.exitFullscreen?.();
    return;
  }
  void document.documentElement.requestFullscreen?.().catch(() => undefined);
}

function kijelolesSzam(selection: Selection): number {
  return selection.wallIds.length + selection.openingIds.length + selection.electricalIds.length + selection.routeIds.length;
}

function onlyHit(hit: DragHit): Selection {
  if (hit?.kind === "wall") return { ...URES_KIJELOLES, wallIds: [hit.id] };
  if (hit?.kind === "opening") return { ...URES_KIJELOLES, openingIds: [hit.id] };
  if (hit?.kind === "electrical") return { ...URES_KIJELOLES, electricalIds: [hit.id] };
  if (hit?.kind === "route") return { ...URES_KIJELOLES, routeIds: [hit.id] };
  if (hit?.kind === "room") return { ...URES_KIJELOLES, roomId: hit.id };
  return URES_KIJELOLES;
}

function hasHit(selection: Selection, hit: DragHit): boolean {
  if (!hit || hit.kind === "room") return false;
  if (hit.kind === "wall") return selection.wallIds.includes(hit.id);
  if (hit.kind === "opening") return selection.openingIds.includes(hit.id);
  if (hit.kind === "electrical") return selection.electricalIds.includes(hit.id);
  return selection.routeIds.includes(hit.id);
}

function toggleHit(selection: Selection, hit: DragHit): Selection {
  if (!hit || hit.kind === "room") return selection;
  const key = hit.kind === "wall"
    ? "wallIds"
    : hit.kind === "opening"
      ? "openingIds"
      : hit.kind === "electrical"
        ? "electricalIds"
        : "routeIds";
  const list = selection[key];
  const next = list.includes(hit.id) ? list.filter((id) => id !== hit.id) : [...list, hit.id];
  return { ...selection, [key]: next, roomId: null };
}

function hatterKulcs(hatter: HatterDokumentum): string {
  return `${hatter.mmPerPixel}:${hatter.dataUrl?.length ?? 0}:${hatter.contentType}`;
}

function readStoredModel(): BuildingModel {
  try {
    const raw = localStorage.getItem(MODEL_KEY);
    if (!raw) return emptyModel();
    const parsed = parseBuildingModel(JSON.parse(raw));
    return parsed.ok ? parsed.model : emptyModel();
  } catch {
    return emptyModel();
  }
}

function readStoredNames(): Record<string, string> {
  try {
    const raw = localStorage.getItem(NAMES_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return {};
    const names: Record<string, string> = {};
    for (const [key, value] of Object.entries(parsed)) {
      if (typeof value === "string") names[key] = value;
    }
    return names;
  } catch {
    return {};
  }
}

function readStoredHatter(): HatterDokumentum | null {
  try {
    const raw = localStorage.getItem(HATTER_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return null;
    const row = parsed as Partial<HatterDokumentum>;
    if (typeof row.mmPerPixel !== "number" || !(row.mmPerPixel > 0)) return null;
    const contentType = typeof row.contentType === "string" && row.contentType ? row.contentType : "image/png";
    const dataUrl = typeof row.dataUrl === "string" && row.dataUrl.startsWith("data:image/") ? row.dataUrl : undefined;
    return dataUrl ? { mmPerPixel: row.mmPerPixel, contentType, dataUrl } : { mmPerPixel: row.mmPerPixel, contentType };
  } catch {
    return null;
  }
}

function loadHtmlImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = () => reject(new Error("kep"));
    image.src = src;
  });
}

function readFileAsDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error ?? new Error("fajl"));
    reader.readAsDataURL(file);
  });
}

async function pdfToDataUrl(file: File): Promise<string> {
  const response = await fetch("/api/hatter-kep", {
    method: "PUT",
    headers: { "Content-Type": "application/pdf", "X-Hatter-Tarol": "0" },
    body: await file.arrayBuffer(),
  });
  if (!response.ok) throw new Error("pdf");
  const blob = await response.blob();
  if (blob.size < 8) throw new Error("pdf");
  return readFileAsDataUrl(new File([blob], "alaprajz.png", { type: "image/png" }));
}

async function imageFromHatter(doc: HatterDokumentum, signal?: AbortSignal): Promise<PlanBackground | null> {
  let revoke = "";
  try {
    let src = doc.dataUrl ?? "";
    if (!src) {
      const response = await fetch("/api/hatter-kep", { cache: "no-store", signal });
      if (!response.ok) return null;
      revoke = URL.createObjectURL(await response.blob());
      src = revoke;
    }
    const image = await loadHtmlImage(src);
    if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return null;
    return {
      image,
      widthPx: image.naturalWidth,
      heightPx: image.naturalHeight,
      mmPerPixel: doc.mmPerPixel,
    };
  } catch {
    return null;
  } finally {
    if (revoke) URL.revokeObjectURL(revoke);
  }
}
