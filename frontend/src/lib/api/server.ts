import "server-only";
import type { components } from "./generated/schema";

const API_ORIGIN = process.env.API_ORIGIN ?? "http://localhost:8080";
const TIMEOUT_MS = 3_000;

export type ApiMeta = components["schemas"]["MetaResponse"];

/**
 * Server-side call straight to the backend (no extra hop through the rewrite).
 * Returns null when the backend is unreachable so pages can degrade instead of crashing.
 */
export async function fetchMeta(): Promise<ApiMeta | null> {
  try {
    const response = await fetch(`${API_ORIGIN}/api/v1/meta`, {
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
    if (!response.ok) return null;
    return (await response.json()) as ApiMeta;
  } catch {
    return null;
  }
}
