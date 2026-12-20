import { describe, expect, it } from "vitest";
import {
  emptyVersionValues,
  payloadFromValues,
  versionFormSchema
} from "./VersionForm";

describe("version form mapping", () => {
  it("maps UI strings to the API payload", () => {
    const payload = payloadFromValues({
      ...emptyVersionValues,
      change_summary: "  糖减到 30g  ",
      outcome: "partial",
      ingredients: [{ name: " 可可粉 ", amount: "20", unit: "g", note: "" }],
      steps: [{ text: " 拌匀 ", duration_min: "3", tip: "" }],
      equipment: ["microwave"],
      equipment_params: [{ equipment: "microwave", setting: "700W，3 分钟" }],
      time_minutes: "15",
      servings: "2"
    });
    expect(payload).toMatchObject({
      change_summary: "糖减到 30g",
      ingredients: [{ name: "可可粉", amount: "20", unit: "g", note: null }],
      steps: [{ text: "拌匀", duration_min: 3, tip: null }],
      time_minutes: 15,
      servings: 2
    });
  });

  it("rejects an empty change summary and unsafe source links", () => {
    const missing = versionFormSchema.safeParse({ ...emptyVersionValues, change_summary: "  " });
    expect(missing.success).toBe(false);
    const unsafe = versionFormSchema.safeParse({
      ...emptyVersionValues,
      change_summary: "第一次做",
      source_url: "javascript:alert(1)"
    });
    expect(unsafe.success).toBe(false);
  });

  it("rejects duplicate equipment settings", () => {
    const duplicate = versionFormSchema.safeParse({
      ...emptyVersionValues,
      change_summary: "第一次做",
      equipment: ["microwave", "oven"],
      equipment_params: [
        { equipment: "microwave", setting: "700W" },
        { equipment: "microwave", setting: "800W" }
      ]
    });
    expect(duplicate.success).toBe(false);
  });
});
