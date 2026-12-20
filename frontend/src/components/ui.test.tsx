import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { StatusBadge } from "./ui";

describe("StatusBadge", () => {
  it("uses a version outcome name instead of treating failure as a dish status", () => {
    render(<StatusBadge status="failed" />);
    expect(screen.getByText("翻车")).toBeInTheDocument();
    expect(screen.queryByText("已归档")).not.toBeInTheDocument();
  });

  it("shows Chinese labels for dish lifecycle states", () => {
    render(<StatusBadge status="signature" />);
    expect(screen.getByText("招牌")).toBeInTheDocument();
  });
});
