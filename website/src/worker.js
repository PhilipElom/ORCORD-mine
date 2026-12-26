/**
 * OCHORD landing page Cloudflare Worker.
 *
 * Serves /api/latest-release with edge caching so the Download modal stays fast
 * and avoids client-side GitHub API rate limits. All static site files are
 * served straight from Cloudflare's edge via the ASSETS binding (see wrangler.jsonc).
 */

const GITHUB_REPO = "aajib-mohammad/OCHORD";
const RELEASES_PAGE = `https://github.com/${GITHUB_REPO}/releases/latest`;
const GITHUB_API_URL = `https://api.github.com/repos/${GITHUB_REPO}/releases/latest`;
const ALLOWED_DOWNLOAD_PREFIX = `https://github.com/${GITHUB_REPO}/releases/download/`;
const CACHE_TTL_SECONDS = 600;
const FALLBACK_VERSION = "v1.0";

const SECURITY_HEADERS = {
  "X-Content-Type-Options": "nosniff",
  "Referrer-Policy": "strict-origin-when-cross-origin",
  "X-Frame-Options": "SAMEORIGIN",
};

function jsonResponse(payload, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...SECURITY_HEADERS,
      ...extraHeaders,
    },
  });
}

function buildFallbackPayload(reason) {
  return {
    version: FALLBACK_VERSION,
    releaseUrl: RELEASES_PAGE,
    source: "fallback",
    note: reason,
    publishedAt: null,
    assets: [],
  };
}

async function handleLatestRelease(request, ctx) {
  if (request.method !== "GET" && request.method !== "HEAD") {
    return jsonResponse({ error: "Method not allowed" }, 405, { Allow: "GET, HEAD" });
  }

  const cache = caches.default;
  const cacheKey = new Request(new URL("/api/latest-release", request.url).toString(), {
    method: "GET",
  });

  const cached = await cache.match(cacheKey);
  if (cached) {
    console.log(JSON.stringify({ event: "latest_release", cache: "hit" }));
    return cached;
  }

  try {
    const upstream = await fetch(GITHUB_API_URL, {
      headers: {
        Accept: "application/vnd.github+json",
        "User-Agent": "OCHORD-Web-Worker/1.0 (+https://github.com/aajib-mohammad/OCHORD)",
        "X-GitHub-Api-Version": "2022-11-28",
      },
    });

    if (!upstream.ok) {
      console.log(
        JSON.stringify({
          event: "latest_release",
          cache: "miss",
          upstreamStatus: upstream.status,
          result: "fallback",
        }),
      );
      return jsonResponse(buildFallbackPayload(`GitHub returned ${upstream.status}`), 200, {
        "Cache-Control": "public, max-age=120",
      });
    }

    const data = await upstream.json();
    const version =
      typeof data?.tag_name === "string" && data.tag_name.trim().length > 0
        ? data.tag_name.trim()
        : FALLBACK_VERSION;

    const rawAssets = Array.isArray(data?.assets) ? data.assets : [];
    const assets = rawAssets
      .filter(
        (asset) =>
          typeof asset?.name === "string" &&
          asset.name.toLowerCase().endsWith(".apk") &&
          typeof asset?.browser_download_url === "string" &&
          asset.browser_download_url.startsWith(ALLOWED_DOWNLOAD_PREFIX),
      )
      .map((asset) => ({
        name: asset.name,
        sizeBytes: typeof asset.size === "number" ? asset.size : null,
        downloadUrl: asset.browser_download_url,
        downloadCount: typeof asset.download_count === "number" ? asset.download_count : null,
      }));

    const payload = {
      version,
      releaseUrl:
        typeof data?.html_url === "string" && data.html_url.startsWith(`https://github.com/${GITHUB_REPO}/`)
          ? data.html_url
          : RELEASES_PAGE,
      publishedAt: typeof data?.published_at === "string" ? data.published_at : null,
      source: "github",
      assets,
    };

    const response = jsonResponse(payload, 200, {
      "Cache-Control": `public, max-age=${CACHE_TTL_SECONDS}, s-maxage=${CACHE_TTL_SECONDS}`,
    });

    ctx.waitUntil(cache.put(cacheKey, response.clone()));
    console.log(
      JSON.stringify({
        event: "latest_release",
        cache: "miss",
        version,
        assetCount: assets.length,
      }),
    );
    return response;
  } catch (err) {
    console.error(
      JSON.stringify({
        event: "latest_release_error",
        message: err instanceof Error ? err.message : String(err),
      }),
    );
    return jsonResponse(buildFallbackPayload("Upstream fetch failed"), 200, {
      "Cache-Control": "public, max-age=60",
    });
  }
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (url.pathname === "/api/latest-release") {
      return handleLatestRelease(request, ctx);
    }

    if (url.pathname === "/api/health") {
      return jsonResponse({ ok: true, service: "ochord-web" }, 200, {
        "Cache-Control": "no-store",
      });
    }

    if (url.pathname.startsWith("/api/")) {
      return jsonResponse({ error: "Not found" }, 404);
    }

    return env.ASSETS.fetch(request);
  },
};
