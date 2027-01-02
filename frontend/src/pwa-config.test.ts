import { describe, expect, it } from "vitest";
import { navigateFallbackDenylist } from "../vite.config";

describe("PWA navigation fallback", () => {
  it("keeps update downloads outside the single-page-app fallback", () => {
    const denied = (path: string) =>
      navigateFallbackDenylist.some((pattern) => pattern.test(path));

    expect(denied("/api/v1/health")).toBe(true);
    expect(denied("/downloads/android/stable.json")).toBe(true);
    expect(denied("/downloads/android/banshao-android-v0.2.1.apk")).toBe(true);
    expect(denied("/menu")).toBe(false);
  });
});
