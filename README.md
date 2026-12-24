<div align="center">

<br/>

<img src="Logo.png" alt="OCHORD app icon" width="160" />

# OCHORD

### Smooth, Hi-Res Lossless Android Music Player

*A lightweight, performance-focused fork of [BitChord](https://github.com/kushagrasinghx/BitChord)*

<br/>

[![Latest release](https://img.shields.io/github/v/release/aajib-mohammad/OCHORD?style=for-the-badge&labelColor=0d1117)](https://github.com/aajib-mohammad/OCHORD/releases)
[![License](https://img.shields.io/github/license/aajib-mohammad/OCHORD?style=for-the-badge&labelColor=0d1117)](https://github.com/aajib-mohammad/OCHORD/blob/main/LICENSE)
[![Downloads](https://img.shields.io/github/downloads/aajib-mohammad/OCHORD/total?style=for-the-badge&labelColor=0d1117)](https://github.com/aajib-mohammad/OCHORD/releases)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Changes from BitChord**](#changes-from-bitchord) · [**Default Settings**](#default-settings) · [**Notes**](#notes) · [**Disclaimer**](#disclaimer)

</div>

> [!IMPORTANT]
> OCHORD is an independent Android phone/tablet fork of [BitChord](https://github.com/kushagrasinghx/BitChord). It is not affiliated with, endorsed by, or connected to Google, YouTube Music, Apple, Spotify, or Deezer in any way.

---

## Overview

**OCHORD** (`com.music.ochord`, `v1.00`) is designed for **audio-only** music playback on Android phones and tablets with fast, fluid animations (tuned for high refresh rate displays up to **144 Hz**), **Hi-Res Lossless** streaming, **Bit-Perfect USB DAC** output, and an **Apple Music–inspired** interface.

Heavy, unused features from upstream BitChord have been trimmed so the app stays lighter, faster, and smoother in everyday scrolling, navigation, and player transitions.

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">

### Audio & Lossless Playback
- **Hi-Res Lossless streaming & downloads** — configurable separately for Wi-Fi, mobile data, and downloads.
- **Direct Source Stream** — plays directly from your highest-ranked addon before falling back to YouTube Music, with direct DASH/HLS manifest startup (no unnecessary YouTube detour).
- **Seamless Quality Upgrade** — mutually exclusive mode that keeps music playing while a higher-quality stream is prepared and verified in the background, then crossfades smoothly (normal output) or switches atomically (Exclusive DAC).
- **Bit-Perfect USB DAC output** — exclusive output preserving native sample rate and bit depth with no resampling, mixing, EQ, or software volume ramp; optional *"Wait for next track on Exclusive DAC"* mode.
- **Persistent addon match cache & health tracking** — faster repeat/prefetched lookups, parallel early-win addon resolution, and circuit-breaker cooldowns for stalled sources.
- **Dolby Atmos & spatial playback** — automatic E-AC-3 decoder support where available, plus YouTube Premium audio mode.
- **Gapless playback & adjustable crossfade** (0–12 s), playback speed control, sleep timer, and built-in equalizer.
- **Offline downloads & local music** — keep downloaded tracks inside their original playlists offline without duplicate folders, plus a toggle inside Local Music to turn local scanning off when not needed.

    </td>
    <td width="50%" valign="top">

### Interface, Home & Library
- **Apple Music–style Now Playing screen** — balanced artwork spacing, centered high-contrast playback controls, vertical overflow menu, clean bottom action row, and dynamic plain-gradient artwork themes (including Dominant Wash).
- **3×3 Speed Dial (3 sliding pages)** —
  - *Page 1:* 8 songs + full-size adaptive **Feeling Lucky** dice button at slot 9 with live decelerating roulette animation and per-tile haptic ticks.
  - *Page 2:* 9 songs (mixes cleanly separated).
  - *Page 3:* 9 random mixes (*Mixes Dial*).
- **Redesigned Library** — up to 6 pinned playlists in a 3×2 grid at the top, 2× grid playlist layout below, compact icons, and quick entries for **Playlists**, **Artists**, **Albums**, **Downloads**, **Local Music**, and **Spotify**.
- **Liquid Glass UI & Progressive Blur** — frosted glass performance mode, smooth translucent bars, customizable **Navigation Bar** and **Mini Player** size, circular/rounded mini player artwork, and optional **Spinning Artwork**.
- **Universal Playlist Import** — import playlists from **URLs** (`music.apple.com`, `open.spotify.com/playlist`, YouTube / YouTube Music) or **files** (`.csv`, `.txt`, `.m3u` / `.m3u8`) with live matching progress and summary.
- **19 App Icons** — custom OCHORD white/red default icon plus 15 bundled themes and 4 Apple Music–inspired icon styles.
- **Time-synced lyrics** — full lyrics view accessed from the bottom player button, with multiple sources and clean default-language display.
- **Customizable Navigation & Home** — choose which bottom tabs appear (`Home`, `Explore`, `Radio`, `Search`) and reorder/hide Home shelves.
- **Accounts & Scrobbling** — Google sign-in (via Settings), Spotify playlist import, Discord Rich Presence, and Last.fm / ListenBrainz scrobbling.

    </td>
  </tr>
</table>

---

## Changes from BitChord

### Added
- **Full OCHORD identity & package rename** (`com.music.ochord`, version `1.00`) with custom red/white default icon and 4 additional Apple Music–inspired icons.
- **Hi-Res Lossless** support across Wi-Fi, mobile data, and Download quality settings, plus proper UI handling for `HI_RES_LOSSLESS` in Sources and addon alerts.
- **Faster Direct Lossless pipeline**: persistent addon match cache, parallel early-win resolution, HTTP/2 connection reuse, stale-while-revalidate manifests, permanent redirect caching, shorter direct lookup timeout with background upgrade fallback, earlier prefetch/header warming, and direct DASH/HLS manifest playback.
- **Seamless Quality Upgrade** reusing the spare player with adaptive prebuffering, strict verification, equal-power crossfade on normal output, and strict **Bit-Perfect atomic handoff** (zero mixing/fading/speaker leak) on Exclusive USB DAC output.
- **Mutual exclusion** between *Direct Source Stream* and *Seamless Quality Upgrade* so only the active strategy runs.
- **3×3 Speed Dial** across 3 pages with **Mixes Dial** on page 3 and an adaptive, haptic **Feeling Lucky** dice roulette tile fixed in slot 9 of page 1.
- **Universal Playlist Import** from public Apple Music, Spotify, and YouTube Music playlist URLs or `.csv` / `.txt` / `.m3u` / `.m3u8` files.
- **New `Performance & Layout` settings category** grouping **High Performance Mode** (+ refresh rate), **Player Animation Speed** (5 levels), and **Navigation Bar & Mini Player** size sliders.
- **Mini player customization**: height/width sliders, artwork style picker (including Circle), and **Spinning Artwork**.
- **Navigation bar tab visibility** toggles in Content Preferences (`Home`, `Explore`, `Radio`, `Search`), fixing crashes when tabs are hidden.
- **Additional clean flat-gradient Player Themes** alongside classic themes, using artwork-derived vibrant colors without grainy over-processing.
- **Pre-configured OCHORD defaults** (see below) and **Your Listening Experience** placed at the top of Library History.
- **Local Music toggle** moved directly inside the Local Music section, and **Google Drive Backup** OAuth integration support.

### Redesigned & Refined
- **Now Playing layout** aligned closer to Apple Music: balanced artwork-to-title and title-to-slider spacing, centered solid-white transport controls, vertical three-dot menu, aligned bottom icon row, and no device-output caption underneath.
- **Library layout** updated with 3×2 pinned playlists, 2× bottom playlist grid, `Playlists` / `Artists` / `Albums` rows, smaller icons, no duplicate offline playlist folders, and removed *New Playlist* / *Import from Spotify* promo cards.
- **Navigation bar styling**: crisp black inactive icons/labels, blue active highlight, and smooth blur hover instead of the sliding round pill.
- **Home header**: clean `Home` text title replacing the upstream logo icon.
- **Settings cleanup**: thin dividers and fixed row alignment across `Audio Quality` (*Sources → Seamless Quality Upgrade → Direct Source Stream → On Wi-Fi / On mobile data → Dolby Atmos*) and `Wait for next track on Exclusive DAC`; removed duplicate Home visibility toggles from Content Preferences; moved App Icon and High Performance Mode cleanly.
- **Locked streamlined defaults** (Miscellaneous section removed) so everyday tweaks stay out of the way: swipe-to-play-next, avoid session repeats, stop music on swipe away, hide volume bar / handle / status bar / song status, keep screen on, smart audio alignment ON; Listen Together button, queue history, Best Part button, and stats for nerds OFF.
- **Audio-only focus & performance tuning**: smoother scrolling, faster configurable player open/close animation, sustained high refresh rate (up to 144 Hz), and fixed an issue where the main player could occasionally get stuck until app restart.
- **Removed radio-started toast** when launching Feeling Lucky, and **fixed public addons** with `checkValidLossless` so they work properly on phone speakers and Bluetooth outputs.

### Removed
- **Automix** (and its ONNX beat-matching models / JNI libraries)
- **Karaoke / vocal separation** (and ONNX vocal model / JNI library)
- **Video playback** (audio-only playback throughout)
- **Swipe cover art to change song** on the main player
- **Main player lyrics preview line** (full lyrics remain accessible via the bottom lyrics button)
- **Lyrics translation**, **Artist loop video**, **Artist signature**, **Reduce animation** toggle, **Auto-play on Bluetooth**, **Fade out before pausing**, **Skip silence**, **Automix performance**
- **Connect to PC**, **Network section**, **Language selector** (English default), **Wear OS**, **Replay**, and the **first-open Name & Login wizard** (sign in via Settings instead)
- **Force Dolby Atmos** toggle (decoder probing remains automatic)
- **Subscriptions** row in Library (replaced by **Artists** under Spotify)
- **Upstream author branding, personal links, and donation QR**

---

## Default Settings

Fresh installs ship with the following defaults (personal history and search history are never bundled; existing installs keep saved preferences unless app data is cleared):

| Area | Defaults |
|---|---|
| **Audio Quality** | Wi-Fi: `Hi-Res Lossless` · Mobile Data: `Hi-Res Lossless` · Download: `Hi-Res Lossless` · Wi-Fi-only downloads: `Off` |
| **Output & Addons** | `Direct Source Stream`: `On` · `Seamless Quality Upgrade`: `Off` · `Bit-Perfect Mode`: `USB (Android)` · `Prefer USB DAC`: `On` · `Output PCM`: `32-bit float` · `Convert for limited DAC`: `On` · `Wait for next track on Exclusive DAC`: `On` · `Dolby Atmos`: `On` · `YouTube Premium Audio`: `On` |
| **Appearance & Glass** | Theme: `Light` · Player Theme: `Dominant Wash` · `Full-bleed artwork`: `Off` · `Liquid Glass`: `On` · `Glass Performance (frosted)`: `On` · `Progressive Blur`: `On` · `Animated Canvas`: `On` (incl. cellular) |
| **Navigation & Player** | `Player Animation Speed`: Level `4` · `Mini Player`: height `60 dp`, width `100%`, `Circle` art, `Spinning Artwork`: `On` · `Nav Bar`: height `+5 dp`, width `100%` · `Shuffle`: `On` |
| **Home & Speed Dial** | `Speed Dial`: `On` · `Mixes Dial`: `On` · `Feeling Lucky`: `On` · `Category Chips`: `Shown` · Custom 9-section Home order |

---

## Download

Grab the latest release APKs from [**Releases**](https://github.com/aajib-mohammad/OCHORD/releases):

| APK File | Best For |
|---|---|
| `app-prod-arm64-v8a-release.apk` | Most modern Android phones & tablets (recommended) |
| `app-prod-armeabi-v7a-release.apk` | Older 32-bit ARM Android devices |
| `app-prod-x86_64-release.apk` | Emulators and x86_64 tablets |
| `app-prod-universal-release.apk` | Works on all architectures (larger download) |

---

## Notes

- **Addon Verification:** This build does not bundle an `ADDON_AUTH_SERVER`. Public addons that do not require BitChord authentication work out of the box; addons gated behind BitChord auth will require configuring your own verification endpoint.
- **Google Drive Backup:** To use Google Drive Backup with your own build or fork, register `com.music.ochord` and your signing certificate SHA-1 in your Google Cloud Console OAuth 2.0 Android client.
- **Android Phone & Tablet only:** Non-phone/tablet targets (such as Wear OS and Connect to PC) are not maintained in this fork.

---

## Credits

- Upstream project: [**BitChord**](https://github.com/kushagrasinghx/BitChord) and all upstream contributors.
- Lyrics & player inspirations credited by upstream: [am-lyrics](https://github.com/binimum/am-lyrics), [lrc.red](https://lrc.red), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev), [Megalobiz](https://www.megalobiz.com), [KuGou](https://www.kugou.com), [LRCLIB](https://lrclib.net), [Genius](https://genius.com), and [Mornye](https://github.com/mornyeapp/Mornye) (USB DAC reference).

---

## Disclaimer

OCHORD is an independent, third-party audio player and client. It does not host, upload, or distribute copyrighted music files. Users are responsible for ensuring their usage complies with applicable local laws and third-party terms of service.

## License

Licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE). All source modifications remain open under the same license.
