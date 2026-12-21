/**
 * Bútorok minimális glTF 2.0 JSON-ja. Nem GLB: a geometria data URI-ban van.
 * Minden darab egy doboz a saját szélesség / mélység / magasság méretében.
 * Alaprajzi milliméterből méter: X = x/1000, Z = y/1000, a doboz az Y = 0 padlón áll.
 * A forgatás a függőleges tengely körül megy, a háromszög-jelenet Y-felfelé néz.
 * Nincs textúra, kép, és nincs hálózati hivatkozás.
 */

export const BUTOR_FAJTAK = [
  "AGY",
  "KANAPE",
  "SZEKRENY",
  "LAMPATEST",
  "ASZTAL",
  "SZEK",
  "KAD",
  "SAROKKAD",
  "FALIWC",
  "ALLOWC",
  "ZUHANYZO",
  "FURDOBUTOR",
  "KEZMOSO",
  "DUPLAKEZMOSO",
  "CSAP",
  "ALSOSZEKRENY",
  "FELSOSZEKRENY",
  "KAMRASZEKRENY",
  "MUNKALAP",
  "MOSOGATO",
  "TUZHELY",
  "SUTO",
  "HUTO",
  "MOSOGATOGEP",
  "PARAELSZIVO",
] as const;

export type ButorKind = (typeof BUTOR_FAJTAK)[number];

export interface Butor {
  id: string;
  kind: ButorKind;
  eszkozId: number | null;
  /** Alaprajzi középpont, milliméter. */
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  heightMm: number;
  rotationDeg: number;
}

export interface GltfNode {
  name: string;
  mesh: number;
  translation: [number, number, number];
  rotation?: [number, number, number, number];
}

export interface GltfMesh {
  name: string;
  primitives: {
    attributes: { POSITION: number };
    indices: number;
    mode: 4;
  }[];
}

export interface GltfJson {
  asset: { version: "2.0"; generator: string };
  scene: 0;
  scenes: [{ nodes: number[] }];
  nodes: GltfNode[];
  meshes: GltfMesh[];
  accessors?: GltfAccessor[];
  bufferViews?: GltfBufferView[];
  buffers?: { byteLength: number; uri: string }[];
}

interface GltfAccessor {
  bufferView: number;
  componentType: number;
  count: number;
  type: "VEC3" | "SCALAR";
  min?: [number, number, number];
  max?: [number, number, number];
}

interface GltfBufferView {
  buffer: 0;
  byteOffset: number;
  byteLength: number;
  target: number;
}

const MM_PER_M = 1000;
const POSITION_FLOATS = 24;
const POSITION_BYTES = POSITION_FLOATS * 4;
const INDEX_COUNT = 36;
const INDEX_BYTES = INDEX_COUNT * 2;

const ARRAY_BUFFER = 34962;
const ELEMENT_ARRAY_BUFFER = 34963;
const FLOAT = 5126;
const UNSIGNED_SHORT = 5123;

/** Kifelé néző háromszögek: alul, felül, -Z, +Z, +X, -X. */
const BOX_INDICES = [
  0, 1, 2, 0, 2, 3,
  4, 6, 5, 4, 7, 6,
  0, 5, 1, 0, 4, 5,
  2, 7, 3, 2, 6, 7,
  1, 6, 2, 1, 5, 6,
  3, 4, 0, 3, 7, 4,
] as const;

/** Egy node és egy doboz-mesh minden kirajzolható bútorhoz. */
export function butorGltf(butorok: readonly Butor[]): GltfJson {
  const items = butorok.filter(rajzolhato);
  const document: GltfJson = {
    asset: { version: "2.0", generator: "epulet-tervezo-butor" },
    scene: 0,
    scenes: [{ nodes: items.map((_, index) => index) }],
    nodes: [],
    meshes: [],
  };
  if (items.length === 0) return document;

  const buffer = new Uint8Array(items.length * POSITION_BYTES + INDEX_BYTES);
  const accessors: GltfAccessor[] = [];
  const bufferViews: GltfBufferView[] = [];

  items.forEach((butor, index) => {
    const byteOffset = index * POSITION_BYTES;
    const bounds = writeBox(buffer, byteOffset, butor);
    bufferViews.push({
      buffer: 0,
      byteOffset,
      byteLength: POSITION_BYTES,
      target: ARRAY_BUFFER,
    });
    accessors.push({
      bufferView: index,
      componentType: FLOAT,
      count: 8,
      type: "VEC3",
      min: bounds.min,
      max: bounds.max,
    });
    document.nodes.push(nodeFor(butor, index));
    document.meshes.push({
      name: butor.id,
      primitives: [
        {
          attributes: { POSITION: index },
          indices: items.length,
          mode: 4,
        },
      ],
    });
  });

  const indexOffset = items.length * POSITION_BYTES;
  writeIndices(buffer, indexOffset);
  bufferViews.push({
    buffer: 0,
    byteOffset: indexOffset,
    byteLength: INDEX_BYTES,
    target: ELEMENT_ARRAY_BUFFER,
  });
  accessors.push({
    bufferView: items.length,
    componentType: UNSIGNED_SHORT,
    count: INDEX_COUNT,
    type: "SCALAR",
  });

  document.accessors = accessors;
  document.bufferViews = bufferViews;
  document.buffers = [
    {
      byteLength: buffer.byteLength,
      uri: `data:application/octet-stream;base64,${encodeBase64(buffer)}`,
    },
  ];
  return document;
}

function rajzolhato(butor: Butor): boolean {
  return (
    Number.isFinite(butor.x) &&
    Number.isFinite(butor.y) &&
    Number.isFinite(butor.rotationDeg) &&
    meret(butor.widthMm) &&
    meret(butor.depthMm) &&
    meret(butor.heightMm)
  );
}

function meret(mm: number): boolean {
  return Number.isFinite(mm) && mm > 0;
}

function nodeFor(butor: Butor, mesh: number): GltfNode {
  const node: GltfNode = {
    name: butor.id,
    mesh,
    translation: [butor.x / MM_PER_M, 0, butor.y / MM_PER_M],
  };
  const rotation = yRotation(butor.rotationDeg);
  if (rotation) node.rotation = rotation;
  return node;
}

/** Fok, óramutató járásával ellentétes az alaprajzon. glTF-ben ez negatív Y-forgás. */
function yRotation(deg: number): [number, number, number, number] | null {
  const turns = ((deg % 360) + 360) % 360;
  if (turns < 1e-8 || 360 - turns < 1e-8) return null;
  const half = (-turns * Math.PI) / 360;
  return [0, Math.sin(half), 0, Math.cos(half)];
}

function writeBox(
  buffer: Uint8Array,
  byteOffset: number,
  butor: Butor,
): { min: [number, number, number]; max: [number, number, number] } {
  const hx = butor.widthMm / MM_PER_M / 2;
  const hy = butor.heightMm / MM_PER_M;
  const hz = butor.depthMm / MM_PER_M / 2;
  const coords = [
    -hx, 0, -hz,
    hx, 0, -hz,
    hx, 0, hz,
    -hx, 0, hz,
    -hx, hy, -hz,
    hx, hy, -hz,
    hx, hy, hz,
    -hx, hy, hz,
  ];
  const view = new DataView(buffer.buffer, buffer.byteOffset, buffer.byteLength);
  const min: [number, number, number] = [Infinity, Infinity, Infinity];
  const max: [number, number, number] = [-Infinity, -Infinity, -Infinity];
  for (let i = 0; i < coords.length; i++) {
    view.setFloat32(byteOffset + i * 4, coords[i], true);
    const written = view.getFloat32(byteOffset + i * 4, true);
    const axis = i % 3;
    if (written < min[axis]) min[axis] = written;
    if (written > max[axis]) max[axis] = written;
  }
  return { min, max };
}

function writeIndices(buffer: Uint8Array, byteOffset: number): void {
  const view = new DataView(buffer.buffer, buffer.byteOffset, buffer.byteLength);
  for (let i = 0; i < BOX_INDICES.length; i++) {
    view.setUint16(byteOffset + i * 2, BOX_INDICES[i], true);
  }
}

function encodeBase64(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary);
}
