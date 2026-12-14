import { useEffect, useMemo, useRef, useState } from "react";
import { nearestWall } from "./model/geometry";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "./model/io";
import {
  addElectrical,
  addOpening,
  addPolylineWall,
  addRoute,
  assignSurface,
  emptyModel,
  freshId,
  snapCloseNodes,
  withRoofs,
} from "./model/mutate";
import { quantities } from "./model/quantities";
import { detectRooms, roomAtPoint } from "./model/rooms";
import { sampleModel } from "./model/sample";
import type { BuildingModel, Discipline, ElectricalDevice, Point, Route, Surface } from "./model/types";
import { PlanCanvas, type DraftPoint, type PlanBackground } from "./ui/PlanCanvas";
import { View3D } from "./ui/View3D";
import { downloadBuildingGlb } from "./ui/gltfExport";

const MODEL_KEY = "epulet-modell";
const NAMES_KEY = "epulet-helyiseg-nevek";
const API_MODEL = "/api/model";

type Tool = "falazat" | "szaraz" | "ajto" | "ablak" | "festes" | "burkolat" | "dugalj" | "nyomvonal";
type RouteSystem = Route["system"];
type DeviceKind = ElectricalDevice["kind"];
type Eszkoz = number | null | "bad";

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

export function App() {
  const [model, setModel] = useState<BuildingModel>(() => readStoredModel());
  const [roomNames, setRoomNames] = useState<Record<string, string>>(() => readStoredNames());
  const [tool, setTool] = useState<Tool>("falazat");
  const [draft, setDraft] = useState<DraftPoint[]>([]);
  const [selectedWallId, setSelectedWallId] = useState<string | null>(null);
  const [eszkozText, setEszkozText] = useState("");
  const [openingKind, setOpeningKind] = useState<BuildingModel["openings"][number]["kind"]>("AJTO");
  const [offsetText, setOffsetText] = useState("300");
  const [widthText, setWidthText] = useState("900");
  const [heightText, setHeightText] = useState("2100");
  const [sillText, setSillText] = useState("0");
  const [electricalKind, setElectricalKind] = useState<DeviceKind>("DUGALJ");
  const [routeSystem, setRouteSystem] = useState<RouteSystem>("VILLAMOS");
  const [pitchText, setPitchText] = useState("300");
  const [eaveText, setEaveText] = useState("0");
  const [status, setStatus] = useState("Falazott fal: kattintson a sarkokra, majd a Fal kész gombra.");
  const [fitToken, setFitToken] = useState(0);
  const [apiReady, setApiReady] = useState<"unknown" | "off" | "on">("unknown");
  const [background, setBackground] = useState<PlanBackground | null>(null);
  const skipSave = useRef(true);

  const rooms = useMemo(() => detectRooms(model), [model]);
  const namedRooms = useMemo(
    () => rooms.map((room) => ({ ...room, name: roomNames[room.id]?.trim() || room.name })),
    [rooms, roomNames],
  );
  const lines = useMemo(() => quantities(model, roomNames), [model, roomNames]);

  useEffect(() => {
    localStorage.setItem(MODEL_KEY, JSON.stringify(model));
  }, [model]);

  useEffect(() => {
    localStorage.setItem(NAMES_KEY, JSON.stringify(roomNames));
  }, [roomNames]);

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
    if (skipSave.current) {
      skipSave.current = false;
      return;
    }
    const timer = window.setTimeout(() => {
      const body = JSON.stringify(buildingDocument(model, roomNames, quantities(model, roomNames)));
      void fetch(API_MODEL, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body,
      }).catch(() => undefined);
    }, 400);
    return () => window.clearTimeout(timer);
  }, [apiReady, model, roomNames]);

  useEffect(() => {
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
        const image = new Image();
        await new Promise<void>((resolve, reject) => {
          image.onload = () => resolve();
          image.onerror = () => reject(new Error("hatter"));
          image.src = objectUrl;
        });
        if (cancelled || image.naturalWidth <= 0 || image.naturalHeight <= 0) {
          URL.revokeObjectURL(objectUrl);
          objectUrl = "";
          return;
        }
        setBackground({
          image,
          widthPx: image.naturalWidth,
          heightPx: image.naturalHeight,
          mmPerPixel: body.mmPerPixel,
        });
      } catch {
        if (objectUrl) URL.revokeObjectURL(objectUrl);
        objectUrl = "";
      }
    })();
    return () => {
      cancelled = true;
      controller.abort();
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, []);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      const tag = (event.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "SELECT" || tag === "TEXTAREA") return;
      if (event.key === "Enter") commitDraft();
      if (event.key === "Escape") setDraft([]);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  function readEszkoz(): Eszkoz {
    const text = eszkozText.trim();
    if (!text) return null;
    if (!/^-?\d+$/.test(text)) return "bad";
    return Number(text);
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
  }

  function commitDraft() {
    if (tool !== "falazat" && tool !== "szaraz" && tool !== "nyomvonal") return;
    if (draft.length < 2) {
      setStatus(tool === "nyomvonal" ? "A nyomvonalhoz legalább két pont kell." : "A falhoz legalább két pont kell.");
      return;
    }
    const eszkozId = readEszkoz();
    if (eszkozId === "bad") {
      setStatus("Az eszközazonosító egész szám legyen.");
      return;
    }
    if (tool === "nyomvonal") {
      setModel(addRoute(model, {
        eszkozId,
        system: routeSystem,
        points: draft.map((point) => ({ x: point.x, y: point.y })),
      }));
      setDraft([]);
      setStatus("Nyomvonal rögzítve.");
      return;
    }
    const discipline = tool === "szaraz" ? "SZARAZEPITES" as const : "FALAZAT" as const;
    const thicknessMm = tool === "szaraz" ? 75 : 300;
    const next = addPolylineWall(model, draft, {
      discipline,
      thicknessMm,
      heightMm: 2700,
      eszkozId,
    });
    if (next === model) {
      setStatus("A pontok egybeesnek.");
      return;
    }
    setModel(next);
    setDraft([]);
    setStatus("Fal rögzítve. A vonallánc egy fal; a T-csatlakozás kettévágja a fogadó falat.");
  }

  function placeRoof(kind: "LAPOS" | "NYEREG") {
    const pitch = Number(pitchText.trim().replace(",", "."));
    const eave = Number(eaveText.trim().replace(",", "."));
    if (!Number.isFinite(pitch) || pitch < 0 || !Number.isFinite(eave) || eave < 0) {
      setStatus("A lejtés és az eresz nem lehet negatív szám.");
      return;
    }
    const eszkozId = readEszkoz();
    if (eszkozId === "bad") {
      setStatus("Az eszközazonosító egész szám legyen.");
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
    if (!selectedWallId) {
      setStatus("Először jelöljön ki egy falat.");
      return;
    }
    const eszkozId = readEszkoz();
    if (eszkozId === "bad") {
      setStatus("Az eszközazonosító egész szám legyen.");
      return;
    }
    const result = addOpening(model, {
      wallId: selectedWallId,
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
    const eszkozId = readEszkoz();
    if (eszkozId === "bad") {
      setStatus("Az eszközazonosító egész szám legyen.");
      return;
    }
    setModel(assignSurface(model, { roomId, kind, wallId, eszkozId, discipline }));
    setStatus("Felület hozzárendelve.");
  }

  function onPrimary(raw: Point, snapped: DraftPoint) {
    if (tool === "falazat" || tool === "szaraz" || tool === "nyomvonal") {
      setDraft((current) => {
        const last = current[current.length - 1];
        if (last && last.x === snapped.x && last.y === snapped.y) return current;
        return [...current, snapped];
      });
      return;
    }
    const eszkozId = readEszkoz();
    if (eszkozId === "bad") {
      setStatus("Az eszközazonosító egész szám legyen.");
      return;
    }
    if (tool === "ajto" || tool === "ablak") {
      const hit = nearestWall(model, raw.x, raw.y, 160);
      if (!hit) {
        setStatus("Kattintson egy falra.");
        return;
      }
      setSelectedWallId(hit.id);
      setStatus(`Fal kijelölve: ${hit.id}. Adja meg az eltolást és a méretet.`);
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

  function loadSample() {
    setModel(sampleModel());
    setRoomNames({});
    setDraft([]);
    setSelectedWallId("w1");
    setFitToken((value) => value + 1);
    setStatus("Minta betöltve: 4×3 m szoba, ajtó, festés, burkolat, dugalj, vízvezeték.");
  }

  function newModel() {
    setModel(emptyModel("Új épület"));
    setRoomNames({});
    setDraft([]);
    setSelectedWallId(null);
    setFitToken((value) => value + 1);
    setStatus("Üres modell.");
  }

  function exportJson() {
    const body = JSON.stringify(buildingDocument(model, roomNames, lines), null, 2);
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
      setSelectedWallId(null);
      setFitToken((value) => value + 1);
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

  const drawing = tool === "falazat" || tool === "szaraz" || tool === "nyomvonal";
  const hint = drawing
    ? "100 mm rács, csomóponthoz 150 mm. Jobb gomb: mozgatás. Dupla kattintás vagy Enter: kész."
    : "Jobb gombbal mozgatható a rajz, görgővel nagyítható.";

  return (
    <div className="app">
      <header className="toolbar">
        <span className="brand">Épület tervező</span>
        <button className={tool === "falazat" ? "active" : ""} onClick={() => chooseTool("falazat")}>Falazott fal</button>
        <button className={tool === "szaraz" ? "active" : ""} onClick={() => chooseTool("szaraz")}>Szárazépítés fal</button>
        <button className={tool === "ajto" ? "active" : ""} onClick={() => chooseTool("ajto")}>Ajtó</button>
        <button className={tool === "ablak" ? "active" : ""} onClick={() => chooseTool("ablak")}>Ablak</button>
        <button className={tool === "festes" ? "active" : ""} onClick={() => chooseTool("festes")}>Festés</button>
        <button className={tool === "burkolat" ? "active" : ""} onClick={() => chooseTool("burkolat")}>Burkolat</button>
        <button className={tool === "dugalj" ? "active" : ""} onClick={() => { chooseTool("dugalj"); setElectricalKind("DUGALJ"); }}>Dugalj</button>
        <button className={tool === "nyomvonal" && routeSystem === "VILLAMOS" ? "active" : ""} onClick={() => { chooseTool("nyomvonal"); setRouteSystem("VILLAMOS"); }}>Nyomvonal villamos</button>
        <button className={tool === "nyomvonal" && routeSystem === "VIZ" ? "active" : ""} onClick={() => { chooseTool("nyomvonal"); setRouteSystem("VIZ"); }}>Nyomvonal víz</button>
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
        <label className="field">
          Villamos
          <select value={electricalKind} onChange={(event) => { setElectricalKind(event.target.value as DeviceKind); setTool("dugalj"); setDraft([]); }}>
            <option value="DUGALJ">Dugalj</option>
            <option value="KAPCSZO">Kapcsoló</option>
            <option value="LAMPA">Lámpa</option>
            <option value="SZEKRENY">Szekrény</option>
          </select>
        </label>
        <label className="field">
          Eszköz
          <input
            inputMode="numeric"
            placeholder="azonosító"
            value={eszkozText}
            onChange={(event) => setEszkozText(event.target.value)}
          />
        </label>
        <button onClick={commitDraft} disabled={!drawing || draft.length < 2}>{tool === "nyomvonal" ? "Nyomvonal kész" : "Fal kész"}</button>
        <button onClick={() => setDraft([])} disabled={draft.length === 0}>Mégse</button>
        <button onClick={() => { setModel(snapCloseNodes(model, 1)); setStatus("1 mm-en belüli csomópontok illesztve."); }}>Illesztés 1 mm</button>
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
        <button onClick={downloadGltf}>glTF letöltés</button>
        <span className="status">{status}</span>
      </header>

      <PlanCanvas
        model={model}
        rooms={namedRooms}
        draft={draft}
        selectedWallId={selectedWallId}
        fitToken={fitToken}
        hint={hint}
        background={background}
        onPrimary={onPrimary}
        onCommit={commitDraft}
      />

      <div className="view-wrap">
        <View3D model={model} fitToken={fitToken} />
        <div className="hint">3D nézet — forgatás húzással, nagyítás görgővel</div>
      </div>

      <aside className="side">
        <label className="field">
          Modellnév
          <input
            value={model.name}
            onChange={(event) => setModel({ ...model, name: event.target.value })}
          />
        </label>

        <h2>Nyílászáró</h2>
        <p className="muted">{selectedWallId ? `Kijelölt fal: ${selectedWallId}` : "Ajtó vagy ablak eszközzel kattintson egy falra."}</p>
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
          <section className="room" key={room.id}>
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
                  <td>{line.label}{line.eszkozId !== null ? ` · eszköz ${line.eszkozId}` : ""}</td>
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
