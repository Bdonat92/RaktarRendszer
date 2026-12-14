import { GLTFExporter } from "three/examples/jsm/exporters/GLTFExporter.js";
import type { BuildingModel } from "../model/types";
import { disposeObject, shellGroup } from "./buildingScene";

/**
 * three's GLTFExporter reads the geometry blob with FileReader.
 * Browsers have it. Node's test run does not, so the same Blob.arrayBuffer path is filled in there.
 */
function ensureFileReader(): void {
  if (typeof FileReader !== "undefined") return;
  class BlobFileReader {
    result: ArrayBuffer | string | null = null;
    onloadend: null | (() => void) = null;

    readAsArrayBuffer(blob: Blob): void {
      void blob.arrayBuffer().then((buffer) => {
        this.result = buffer;
        this.onloadend?.();
      });
    }

    readAsDataURL(blob: Blob): void {
      void blob.arrayBuffer().then((buffer) => {
        const bytes = new Uint8Array(buffer);
        let binary = "";
        for (const byte of bytes) binary += String.fromCharCode(byte);
        this.result = `data:application/octet-stream;base64,${btoa(binary)}`;
        this.onloadend?.();
      });
    }
  }
  (globalThis as { FileReader?: unknown }).FileReader = BlobFileReader;
}

/** Binary glTF of the wall boxes, opening gaps, floors and roofs. No textures. */
export async function buildingGlb(model: BuildingModel): Promise<ArrayBuffer> {
  ensureFileReader();
  const group = shellGroup(model);
  try {
    const exporter = new GLTFExporter();
    const gltf = await exporter.parseAsync(group, { binary: true });
    if (!(gltf instanceof ArrayBuffer)) {
      throw new Error("A glTF export nem bináris.");
    }
    return gltf;
  } finally {
    disposeObject(group);
  }
}

export async function downloadBuildingGlb(model: BuildingModel): Promise<void> {
  const buffer = await buildingGlb(model);
  const blob = new Blob([buffer], { type: "model/gltf-binary" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = glbFileName(model.name);
  link.click();
  URL.revokeObjectURL(url);
}

function glbFileName(name: string): string {
  const stem = name.replace(/[\\/:*?"<>|]+/g, " ").trim() || "epulet";
  return `${stem}.glb`;
}
