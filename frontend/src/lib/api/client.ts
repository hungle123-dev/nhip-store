import createClient from "openapi-fetch";
import type { paths } from "./generated/schema";

/**
 * Typed client for browser code. Calls go to the same origin and are proxied to the backend
 * (ADR-0007), so auth cookies are sent automatically. Types come from contracts/openapi.json.
 */
export const api = createClient<paths>({ baseUrl: "/", credentials: "same-origin" });
