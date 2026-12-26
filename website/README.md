# OCHORD Website (Cloudflare Workers)

Official landing page for **OCHORD** — an Apple Music–inspired, Hi-Res Lossless Android music player fork of BitChord — built as a zero-dependency static site backed by a Cloudflare Worker.

## Design & Dial Adaptation

Inspired by [Dial](https://shteeeb.github.io/Dial/)'s clean showcase rhythm, dual-phone stage, cursor-reactive ambient grid canvas, numbered sections, FAQ accordion, and minimal footer — adapted specifically for OCHORD's identity and features:

- **Removed Dial concepts:** pixel display font (`Tiny5`), Plex / Jellyfin / RSS / podcast sources, and speed / pitch / reverb mixer controls
- **Added OCHORD features:** Apple Music–inspired typography, **Liquid Glass** aesthetic, **Dark / AMOLED (`#000000`) / Light** live theme switcher, **Dynamic Color Accent** preview swatches (`Red`, `Gold`, `Blue`, `Emerald`, `Violet`), **Hi-Res Lossless**, **Dolby Atmos**, **Bit-Perfect USB DAC**, **3×3 Speed Dial + Feeling Lucky**, **Library v2 & public playlist `+ Add to Library` sync**, **Universal Playlist Import**, and all **21 bundled app icons**

## Structure

- `wrangler.jsonc` — Cloudflare Workers Static Assets config (`compatibility_date: "2026-12-26"`, `observability.enabled` + `traces.enabled`, `assets.run_worker_first: ["/api/*"]`)
- `src/worker.js` — Edge Worker exposing:
  - `GET /api/latest-release` — Edge-cached (10 min) proxy for `aajib-mohammad/OCHORD` GitHub Releases so the Download dialog serves live APK sizes and links without client-side rate limits
  - `GET /api/health` — Simple health endpoint
  - Static asset fallback via `env.ASSETS.fetch(request)`
- `public/index.html`, `public/style.css`, `public/app.js` — Landing page with:
  - 6-slide hero stage featuring 3 real transparent mockups (`Now Playing`, `Synced Lyrics`, `Dolby Atmos` popup) plus 3 live interactive demos (`3×3 Speed Dial` Feeling Lucky die, `Library & Sync` `+`→`↓` save button, and `Settings`)
  - `01 / In Action` showcase with the wide `ochord-banner.jpg` and 3 clickable mockup cards that jump straight to the matching hero slide
  - `02 / Features`, `03 / Audio & Defaults`, `04 / Personalization` (21 icons + live dock preview), `05 / FAQ`, and live Download dialog
- `public/_headers` — Security headers and cache policies for `/assets/*`, `/mockups/*`, and `/index.html`
- `public/mockups/` — Optimized real mockup assets (`ochord-banner.jpg`, `now-playing-blinding-lights.png`, `lyrics-blinding-lights.png`, `dolby-atmos-popup.png`)
- `public/assets/` — `ochord-logo.png` + all 21 `ic_icon_preview_*.png` icons

## Run & Deploy with Cloudflare Workers

```bash
cd website
npm run dev      # Local preview with Wrangler
npm run dry-run  # Validate Worker bundling & config without deploying
npm run deploy   # Deploy to Cloudflare Workers
```

Or connect this GitHub repository in the **Cloudflare Dashboard** → **Workers & Pages** → **Create Worker** and set the root directory to `website`.
