import type { FalAllapot } from "../bim/bontas";
import type { Butor } from "../bim/butor/model/butor";

/** Gépészeti test a nyomvonaltól külön. A mező nélküli terv továbbra is 1-es séma. */
export interface GepeszetSzerelveny {
  id: string;
  eszkozId: number;
  name: string;
  fajta: "RADIATOR" | "SZANITER" | "TEST";
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  heightMm: number;
  rotationDeg: number;
  wallId?: string;
  offsetMm?: number;
  faceSide?: 1 | -1;
}
import type { Lepcso } from "../bim/lepcso";
import type { MeresFajta } from "../bim/meres";
import type { Piller } from "../bim/piller";
import type { FodemRetegek } from "../bim/fodem";
import type { Reteg } from "../bim/retegrad";

export type Discipline =
  | "FALAZAT"
  | "SZARAZEPITES"
  | "NYILASZARO"
  | "FESTES"
  | "BURKOLAS"
  | "VILLAMOS"
  | "GEPESZET"
  | "TETO";

/**
 * Szakág a mentett mennyiségsoron. A zárt {@link Discipline} marad a fal,
 * a felület és a tető katalógusa. A generálkivitelezői sorok csak itt élnek,
 * hogy a tervező táblája ne duplázzon, és a Java ne árazza őket gipszkartonként.
 */
export type QuantityDiscipline =
  | Discipline
  | "BERENDEZES"
  | "LEPCSO"
  | "PILLER"
  | "FALALLAPOT"
  | "RETEGRAD"
  | "KONSZIGNACIO";

/**
 * Optional catalog finish for one detected room.
 * A missing list, or a missing id, writes no paint or covering line.
 * schemaVersion stays 1, so a saved plan without this field still loads.
 */
export interface HelyisegKiosztas {
  roomId: string;
  /** Wall paint. Quantity is the existing centreline net wall area, per wall. */
  falFestekId?: number | null;
  /** Ceiling paint. Quantity is the room area. */
  mennyezetFestekId?: number | null;
  /** Floor covering. Quantity is the room area. */
  padloBurkolatId?: number | null;
  /**
   * Optional floor laying pattern. Missing means straight grid, no offset.
   * Does not change quantity, area or price. schemaVersion stays 1.
   */
  padloLerakas?: "HALO" | "KOTES" | "HARMAD";
  /**
   * Optional long-side direction of the floor tile. Missing keeps the
   * catalog width on X and height on Z. schemaVersion stays 1.
   */
  padloLapIrany?: "X" | "Y";
}

export interface BuildingModel {
  schemaVersion: 1;
  unit: "mm";
  name: string;
  nodes: { id: string; x: number; y: number }[];
  walls: {
    id: string;
    eszkozId: number | null;
    discipline: "FALAZAT" | "SZARAZEPITES";
    thicknessMm: number;
    heightMm: number;
    nodeIds: string[];
    /**
     * Optional. Missing means a new wall. schemaVersion stays 1.
     */
    allapot?: FalAllapot;
    /**
     * Optional layer build-up. schemaVersion stays 1, so a saved model
     * without this field still loads. A bad layer is dropped on load.
     * Thickness is clamped to 1..600 mm.
     */
    retegek?: Reteg[];
  }[];
  openings: {
    id: string;
    wallId: string;
    eszkozId: number | null;
    kind: "AJTO" | "ABLAK";
    offsetMm: number;
    widthMm: number;
    heightMm: number;
    sillMm: number;
    /**
     * Optional reveal depth in millimetres, from the inner face to the frame.
     * Missing means the default: the inner layer, or one third of the wall,
     * clamped to at least 20 mm and at most the wall minus the frame.
     * schemaVersion stays 1. A saved opening without this field still loads.
     */
    spalettaMm?: number;
  }[];
  surfaces: {
    id: string;
    roomId: string;
    kind: "FAL" | "PADLO" | "MENNYEZET";
    wallId: string | null;
    eszkozId: number | null;
    discipline: "FESTES" | "BURKOLAS" | "SZARAZEPITES";
  }[];
  electrical: {
    id: string;
    roomId: string | null;
    eszkozId: number | null;
    /**
     * schemaVersion stays 1. A saved plan without KOTODOBOZ still loads.
     * KOTODOBOZ is the drawing reader's junction box; the switch family stays KAPCSZO.
     */
    kind: "DUGALJ" | "KAPCSZO" | "LAMPA" | "SZEKRENY" | "KOTODOBOZ";
    x: number;
    y: number;
    /**
     * Optional wall mount. schemaVersion stays 1, so a saved plan without
     * these fields still loads. `mountMm` is the height from the floor.
     * `offsetMm` is the centre along the wall. `ceiling` is a lamp at the
     * clear height, at the click, not on a wall.
     */
    wallId?: string;
    offsetMm?: number;
    mountMm?: number;
    faceSide?: 1 | -1;
    ceiling?: boolean;
    /** Old Nyomvonal symbol id, so a second import does not add it again. */
    forrasId?: string;
  }[];
  routes: {
    id: string;
    eszkozId: number | null;
    system: "VILLAMOS" | "VIZ" | "LEFOLYO" | "FUTES" | "SZELLOZES";
    points: { x: number; y: number }[];
  }[];
  /**
   * Optional switch-to-lamp link. It is a view line, not a cable and not a
   * quantity. schemaVersion stays 1, so a saved plan without this field still loads.
   */
  kotesek?: VillamosKotes[];
  /**
   * Optional texture per catalog device. schemaVersion stays 1, so a saved
   * plan without this field still loads. An empty list leaves the flat colour.
   * An unknown key is not a quantity line and does not throw on load.
   * `textura` null is an explicit flat colour for that device.
   */
  eszkozTexturak?: EszkozTextura[];
  /**
   * Optional. schemaVersion stays 1, so a saved model without this field still loads.
   * `pitchPermille` is rise per 1000 of run (300 = 30%). `eaveMm` is the plan overhang.
   * Empty `roomIds` means every detected room.
   */
  roofs?: Roof[];
  /**
   * Optional furniture. schemaVersion stays 1, so a saved model without this
   * field still loads. A missing or empty list means there is no furniture.
   * Sizes are millimetres. A piece without `wallId` stays put when a wall
   * moves. A piece bound to a wall follows that wall.
   */
  butorok?: Butor[];
  /**
   * Optional mechanical fixtures, separate from the VIZ / LEFOLYO / FUTES /
   * SZELLOZES polylines. schemaVersion stays 1, so a saved model without
   * this field still loads. Sizes are millimetres. The same eszkozId is one
   * quantity row in db, named by the catalog device.
   */
  szerelvenyek?: GepeszetSzerelveny[];
  /**
   * Optional stairs. schemaVersion stays 1. A saved model without this
   * field still loads. Moving a wall does not move these items.
   */
  lepcok?: Lepcso[];
  /**
   * Optional columns. schemaVersion stays 1. A saved model without this
   * field still loads. Moving a wall does not move these items.
   * For a circle, `widthMm` is the diameter.
   */
  pillerek?: Piller[];
  /**
   * Optional plan measurements. schemaVersion stays 1, so a saved model
   * without this field still loads. Not a wall and not a quantity line.
   * Moving a wall does not move these lines.
   */
  meresek?: Meres[];
  /**
   * Optional grid axes. schemaVersion stays 1. A saved model without this
   * field still loads. Not a wall and not a quantity line. Moving a wall
   * does not move these lines. `positionMm` is x for V and y for H.
   */
  tengelyek?: Tengely[];
  /**
   * Optional wall paint, ceiling paint and floor covering per room.
   * schemaVersion stays 1. A saved model without this field still loads.
   * An empty id does not become a quantity line. The masonry device stays
   * on the wall and is not added into the paint line.
   */
  helyisegKiosztas?: HelyisegKiosztas[];
  /**
   * Optional floor build-up per detected room. schemaVersion stays 1.
   * A saved model without this field still loads as an empty list.
   * Layers run bottom to top; the last one is the walking surface.
   * Thickness is 1..600 mm. A layer is not a drywall surface.
   */
  fodemRetegek?: FodemRetegek[];
}

/** Betűs (V) vagy számos (H) tengely. A felirat a sorrendből számolódik. */
export interface Tengely {
  id: string;
  orientation: "H" | "V";
  positionMm: number;
  label: string;
}

/** Méret eszköz vonala. A felirat a pontokból számolódik, nem a mennyiségbe megy. */
export interface Meres {
  id: string;
  fajta: MeresFajta;
  pontok: { x: number; y: number }[];
}

export interface Roof {
  id: string;
  kind: "LAPOS" | "NYEREG";
  eszkozId: number | null;
  roomIds: string[];
  pitchPermille: number;
  eaveMm: number;
}

export interface QuantityLine {
  discipline: QuantityDiscipline;
  roomName: string;
  eszkozId: number | null;
  /** m3 a pillér és a falréteg térfogata. A fal m² ettől külön sor. */
  unit: "m2" | "m" | "m3" | "db";
  quantity: number;
  label: string;
}

export interface Room {
  id: string;
  name: string;
  heightMm: number;
  areaM2: number;
  perimeterM: number;
  polygon: { x: number; y: number }[];
  wallIds: string[];
}

export type Point = { x: number; y: number };

export type Wall = BuildingModel["walls"][number];
export type Opening = BuildingModel["openings"][number];
export type Surface = BuildingModel["surfaces"][number];
/**
 * Az eszközhöz rendelt minta. Nem mennyiségsor. A kulcs a tervező listája:
 * vakolat, festek, csempe, parketta, tegla, fa, fem. Null: sík szín.
 */
export interface EszkozTextura {
  eszkozId: number;
  textura: string | null;
}

/** Kapcsoló és lámpa közötti nézet. Nem kábel, nem mennyiségsor. */
export interface VillamosKotes {
  id: string;
  kapcsoloId: string;
  lampaId: string;
}

export type ElectricalDevice = BuildingModel["electrical"][number];
export type Route = BuildingModel["routes"][number];
export type Node = BuildingModel["nodes"][number];

export type AddOpeningResult =
  | { ok: true; model: BuildingModel }
  | { ok: false; error: string };

export interface WallDraft {
  id?: string;
  eszkozId: number | null;
  discipline: Wall["discipline"];
  thicknessMm: number;
  heightMm: number;
}

export interface OpeningDraft {
  id?: string;
  wallId: string;
  eszkozId: number | null;
  kind: Opening["kind"];
  offsetMm: number;
  widthMm: number;
  heightMm: number;
  sillMm: number;
}
