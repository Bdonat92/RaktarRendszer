import { describe, expect, it } from "vitest";
import { sugo } from "./sugo";

const KULCSOK = ["uresTerv", "nincsEszkoz", "butorKijelolve", "helyisegZarva"] as const;

describe("sugo", () => {
  it("a négy súgókulcs létezik", () => {
    for (const kulcs of KULCSOK) {
      expect(kulcs in sugo).toBe(true);
      expect(sugo[kulcs].length).toBeGreaterThan(0);
    }
  });
});
