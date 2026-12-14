import { describe, expect, it } from "vitest";
import { butorGltf, type Butor } from "./index";

function szekreny(over: Partial<Butor> = {}): Butor {
  return {
    id: "szekreny-1",
    kind: "SZEKRENY",
    eszkozId: null,
    x: 1500,
    y: 2500,
    widthMm: 1200,
    depthMm: 600,
    heightMm: 2200,
    rotationDeg: 0,
    ...over,
  };
}

function positionsOf(uri: string): Float32Array {
  const encoded = uri.slice(uri.indexOf(",") + 1);
  const binary = atob(encoded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return new Float32Array(bytes.buffer, 0, 24);
}

describe("butor glTF", () => {
  it("egy szekrény egy node-ot és egy mesh-t ad", () => {
    const gltf = butorGltf([szekreny()]);
    const text = JSON.stringify(gltf);
    const parsed = JSON.parse(text) as typeof gltf;

    expect(parsed.asset.version).toBe("2.0");
    expect(parsed.nodes).toHaveLength(1);
    expect(parsed.meshes).toHaveLength(1);
    expect(parsed.nodes[0]?.mesh).toBe(0);
    expect(parsed.nodes[0]?.name).toBe("szekreny-1");
    expect(parsed.meshes[0]?.name).toBe("szekreny-1");
    expect(parsed.scenes[0]?.nodes).toEqual([0]);
    expect(parsed.nodes[0]?.translation?.[0]).toBeCloseTo(1.5);
    expect(parsed.nodes[0]?.translation?.[1]).toBeCloseTo(0);
    expect(parsed.nodes[0]?.translation?.[2]).toBeCloseTo(2.5);
    expect(parsed.accessors?.[0]?.min?.[0]).toBeCloseTo(-0.6);
    expect(parsed.accessors?.[0]?.min?.[1]).toBeCloseTo(0);
    expect(parsed.accessors?.[0]?.min?.[2]).toBeCloseTo(-0.3);
    expect(parsed.accessors?.[0]?.max?.[0]).toBeCloseTo(0.6);
    expect(parsed.accessors?.[0]?.max?.[1]).toBeCloseTo(2.2);
    expect(parsed.accessors?.[0]?.max?.[2]).toBeCloseTo(0.3);

    const uri = parsed.buffers?.[0]?.uri ?? "";
    expect(uri.startsWith("data:application/octet-stream;base64,")).toBe(true);
    expect(parsed.buffers?.[0]?.byteLength).toBe(96 + 72);
    const positions = positionsOf(uri);
    expect(positions[0]).toBeCloseTo(-0.6);
    expect(positions[1]).toBeCloseTo(0);
    expect(positions[2]).toBeCloseTo(-0.3);
    expect(positions[13]).toBeCloseTo(2.2);

    expect(text.includes("\"textures\"")).toBe(false);
    expect(text.includes("\"images\"")).toBe(false);
    expect(text.includes("http://")).toBe(false);
    expect(text.includes("https://")).toBe(false);
  });

  it("minden bútor külön node és külön doboz", () => {
    const gltf = butorGltf([
      szekreny(),
      szekreny({ id: "szek-1", kind: "SZEK", x: 0, y: 0, widthMm: 450, depthMm: 450, heightMm: 900 }),
    ]);
    expect(gltf.nodes).toHaveLength(2);
    expect(gltf.meshes).toHaveLength(2);
    expect(gltf.nodes.map((node) => node.mesh)).toEqual([0, 1]);
    expect(gltf.scenes[0].nodes).toEqual([0, 1]);
  });

  it("a 90 fokos szekrény a függőleges tengely körül fordul", () => {
    const gltf = butorGltf([szekreny({ rotationDeg: 90 })]);
    const rotation = gltf.nodes[0]?.rotation;
    expect(rotation?.[0]).toBeCloseTo(0);
    expect(rotation?.[1]).toBeCloseTo(-Math.SQRT1_2);
    expect(rotation?.[2]).toBeCloseTo(0);
    expect(rotation?.[3]).toBeCloseTo(Math.SQRT1_2);
  });
});
