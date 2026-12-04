import { describe, expect, it } from "vitest";
import { formatVnd } from "./format";

describe("formatVnd", () => {
  it("formats whole đồng with Vietnamese grouping", () => {
    expect(formatVnd(1_290_000).replace(/\s/g, " ")).toBe("1.290.000 ₫");
  });

  it("rejects fractional amounts", () => {
    expect(() => formatVnd(10.5)).toThrow();
  });
});
