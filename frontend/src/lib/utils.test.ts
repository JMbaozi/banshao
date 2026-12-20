import { describe, expect, it } from "vitest";
import { safeReturnTo } from "./utils";

describe("safeReturnTo", () => {
  it("keeps local paths including query strings", () => {
    expect(safeReturnTo("/menu?view=failed")).toBe("/menu?view=failed");
    expect(safeReturnTo("/invite/example-token")).toBe("/invite/example-token");
  });

  it.each(["//evil.example", "https://evil.example/menu", "/\\evil.example", "javascript:alert(1)"])(
    "falls back to home for unsafe target %s",
    (target) => {
      expect(safeReturnTo(target)).toBe("/");
    }
  );
});
