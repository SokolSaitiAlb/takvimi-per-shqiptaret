import { serve } from "https://deno.land/std@0.168.0/http/server.ts";

const UPSTREAM_BASE = "https://admin.kmsh.al/api/namaz";
const ALLOWED_COUNTRIES = new Set(["al", "xk", "mk"]);
const ALLOWED_ACTIONS = new Set([
  "cities",
  "today",
  "today-all",
  "times",
  "monthly",
  "yearly",
]);

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
};

function json(body: unknown, status = 200, extra: Record<string, string> = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json", ...extra },
  });
}

function validateCountry(v: string | null): string | null {
  if (!v) return null;
  const c = v.toLowerCase().trim();
  return ALLOWED_COUNTRIES.has(c) ? c : null;
}

function validateCity(v: string | null): string | null {
  if (!v) return null;
  const c = v.trim();
  if (c.length === 0 || c.length > 64) return null;
  if (!/^[A-Za-z0-9_-]+$/.test(c)) return null;
  return c;
}

function validateDate(v: string | null): string | null {
  if (!v) return null;
  if (!/^\d{4}-\d{2}-\d{2}$/.test(v)) return null;
  const [y, m, d] = v.split("-").map(Number);
  // Strict calendar validation: reject rollover dates (e.g. 2026-02-30).
  const date = new Date(Date.UTC(y, m - 1, d));
  if (isNaN(date.getTime())) return null;
  if (date.getUTCFullYear() !== y || date.getUTCMonth() + 1 !== m || date.getUTCDate() !== d) return null;
  return v;
}

function validateMonth(v: string | null): string | null {
  if (!v) return null;
  if (!/^\d{4}-\d{2}$/.test(v)) return null;
  const [y, m] = v.split("-").map(Number);
  if (m < 1 || m > 12) return null;
  return v;
}

function validateYear(v: string | null): string | null {
  if (!v) return null;
  if (!/^\d{4}$/.test(v)) return null;
  const y = Number(v);
  if (y < 2000 || y > 2100) return null;
  return v;
}

serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "GET") {
    return json({ error: "method_not_allowed" }, 405);
  }

  const apiKey = Deno.env.get("KMSH_API_KEY");
  if (!apiKey) {
    return json({ error: "upstream_not_configured" }, 503);
  }

  const url = new URL(req.url);
  const action = (url.searchParams.get("action") || "cities").toLowerCase().trim();
  if (!ALLOWED_ACTIONS.has(action)) {
    return json({ error: "invalid_action" }, 400);
  }

  const countryRaw = url.searchParams.get("country");
  const country = countryRaw ? validateCountry(countryRaw) : null;
  if (countryRaw && !country) {
    return json({ error: "invalid_country" }, 400);
  }

  const cityRaw = url.searchParams.get("city");
  const city = cityRaw ? validateCity(cityRaw) : null;
  if (cityRaw && !city) {
    return json({ error: "invalid_city" }, 400);
  }

  let upstreamPath = "";
  const upstreamParams = new URLSearchParams();

  switch (action) {
    case "cities":
      upstreamPath = "/cities";
      if (country) upstreamParams.set("country", country);
      break;
    case "today":
      upstreamPath = "/today";
      if (!country) return json({ error: "country_required" }, 400);
      if (!city) return json({ error: "city_required" }, 400);
      upstreamParams.set("country", country);
      upstreamParams.set("city", city);
      break;
    case "today-all":
      upstreamPath = "/today-all";
      break;
    case "times": {
      upstreamPath = "/times";
      if (!country) return json({ error: "country_required" }, 400);
      if (!city) return json({ error: "city_required" }, 400);
      const date = validateDate(url.searchParams.get("date"));
      if (!date) return json({ error: "invalid_date" }, 400);
      upstreamParams.set("country", country);
      upstreamParams.set("city", city);
      upstreamParams.set("date", date);
      break;
    }
    case "monthly": {
      upstreamPath = "/monthly";
      if (!country) return json({ error: "country_required" }, 400);
      if (!city) return json({ error: "city_required" }, 400);
      const month = validateMonth(url.searchParams.get("month"));
      if (!month) return json({ error: "invalid_month" }, 400);
      upstreamParams.set("country", country);
      upstreamParams.set("city", city);
      upstreamParams.set("month", month);
      break;
    }
    case "yearly": {
      upstreamPath = "/yearly";
      if (!country) return json({ error: "country_required" }, 400);
      if (!city) return json({ error: "city_required" }, 400);
      const year = validateYear(url.searchParams.get("year"));
      if (!year) return json({ error: "invalid_year" }, 400);
      upstreamParams.set("country", country);
      upstreamParams.set("city", city);
      upstreamParams.set("year", year);
      break;
    }
  }

  const upstreamUrl = `${UPSTREAM_BASE}${upstreamPath}${
    upstreamParams.toString() ? "?" + upstreamParams.toString() : ""
  }`;

  const UPSTREAM_TIMEOUT_MS = 10_000;
  const controller = new AbortController();
  let timedOut = false;
  const timeoutId = setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, UPSTREAM_TIMEOUT_MS);

  try {
    const upstreamResp = await fetch(upstreamUrl, {
      method: "GET",
      headers: { "x-api-key": apiKey },
      signal: controller.signal,
    });

    const retryAfter = upstreamResp.headers.get("Retry-After");
    const extra: Record<string, string> = {};
    if (retryAfter) extra["Retry-After"] = retryAfter;

    if (!upstreamResp.ok) {
      const status = upstreamResp.status === 429 ? 429 : upstreamResp.status;
      // Normalize: discard upstream error bodies to avoid leaking internal details.
      try {
        await upstreamResp.json();
      } catch {
        if (timedOut) {
          return json({ error: "upstream_timeout" }, 504);
        }
        // keep default
      }
      if (timedOut) {
        return json({ error: "upstream_timeout" }, 504);
      }
      return json({ error: "upstream_error", status: upstreamResp.status }, status, extra);
    }

    let data: unknown;
    try {
      data = await upstreamResp.json();
    } catch {
      if (timedOut) {
        return json({ error: "upstream_timeout" }, 504);
      }
      return json({ error: "invalid_upstream_json" }, 502);
    }

    return json(data, 200, extra);
  } catch (e) {
    if (timedOut) {
      return json({ error: "upstream_timeout" }, 504);
    }
    return json({ error: "upstream_unreachable" }, 502);
  } finally {
    clearTimeout(timeoutId);
  }
});