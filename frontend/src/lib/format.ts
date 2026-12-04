const VND = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

/** Money is an integer number of đồng everywhere (BR-01); formatting happens only at the edge. */
export function formatVnd(amount: number): string {
  if (!Number.isInteger(amount)) throw new Error(`Money must be whole đồng, got ${amount}`);
  return VND.format(amount);
}
