<div align="center">

<br/>

<img src="Logo.png" alt="OCHORD app icon" width="148" />

# OCHORD

### Experience Apple Music–Quality Design & Hi-Res Lossless Audio on Android — Free

*A fast, lightweight, open-source Android fork of [BitChord](https://github.com/kushagrasinghx/BitChord)*

<br/>

[![Website](https://img.shields.io/badge/Website-OCHORD%20Pages-FA233B?style=for-the-badge&labelColor=0d1117)](https://moaajib.github.io/OCHORD/)
[![Latest release](https://img.shields.io/github/v/release/moaajib/OCHORD?style=for-the-badge&labelColor=0d1117)](https://github.com/moaajib/OCHORD/releases/latest)
[![License](https://img.shields.io/github/license/moaajib/OCHORD?style=for-the-badge&labelColor=0d1117)](LICENSE)
[![Downloads](https://img.shields.io/github/downloads/moaajib/OCHORD/total?style=for-the-badge&labelColor=0d1117)](https://github.com/moaajib/OCHORD/releases)
[![Donate](https://img.shields.io/badge/Donate-Camera%20Fund-3395FF?style=for-the-badge&logo=razorpay&logoColor=white&labelColor=0d1117)](https://pages.razorpay.com/fundforacamerabyaajib)

<br/>

[**Website**](https://moaajib.github.io/OCHORD/) · [**Mockups**](#screenshots--mockups) · [**Download v1.0**](#download) · [**Why OCHORD**](#why-ochord) · [**Features**](#features) · [**Changes from BitChord**](#changes-from-bitchord) · [**Donate**](#support--donate) · [**Credits & License**](#credits)

</div>

> [!IMPORTANT]
> **OCHORD** (`com.music.ochord`, **v1.0**) is an independent Android phone & tablet fork of [BitChord](https://github.com/kushagrasinghx/BitChord) under **GNU GPL v3.0**. It is not affiliated with or endorsed by Apple, Google, YouTube Music, Spotify, or Deezer.

---

## Why OCHORD?

If you love **Apple Music's clean interface, fluid animations, dynamic album-art styling, and lossless sound** — and want to experience that level of polish **for free on Android** — **OCHORD v1.0** was built specifically for you.

Heavy, rarely used features from upstream BitChord have been trimmed out and core UI surfaces redesigned so OCHORD stays light, fast, and responsive at up to **144 Hz**.

> 🌐 **Explore interactive demos, all 21 icons, and direct downloads:** [**moaajib.github.io/OCHORD**](https://moaajib.github.io/OCHORD/)

---

## Screenshots & Mockups

<p align="center">
  <img src="website/public/mockups/ochord-banner.jpg" alt="OCHORD showcase banner showing Synced Lyrics, Now Playing, and Dolby Atmos info popup" width="100%" />
</p>

<table>
  <tr>
    <td width="33%" align="center" valign="top">
      <img src="website/public/mockups/lyrics-blinding-lights.png" alt="OCHORD Synced Lyrics screen saved offline" width="240" /><br/>
      <strong>Synced Lyrics</strong><br/>
      <sub>Saved right alongside offline downloads</sub>
    </td>
    <td width="34%" align="center" valign="top">
      <img src="website/public/mockups/now-playing-blinding-lights.png" alt="OCHORD Now Playing screen with Blinding Lights and Dolby Atmos badge" width="240" /><br/>
      <strong>Now Playing</strong><br/>
      <sub>Adaptive gradients · Solid-white controls</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <img src="website/public/mockups/dolby-atmos-popup.png" alt="OCHORD Dolby Atmos info popup displaying E-AC-3 JOC 768 kbps" width="240" /><br/>
      <strong>Audio Quality Info</strong><br/>
      <sub>Tap the badge to inspect live codec info</sub>
    </td>
  </tr>
</table>

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">

### Hi-Res Audio & Playback
- **Hi-Res Lossless streaming & downloads** — configured separately for Wi-Fi, mobile data, and downloads.
- **Direct Source Stream** — streams straight from your highest-ranked addon before falling back to YouTube Music (cloud icon).
- **Seamless Quality Upgrade** — mutually exclusive mode that starts fast and upgrades silently in the background via the spare player (sparkles icon), keeping Exclusive DAC output strictly bit-perfect.
- **Bit-Perfect USB DAC output** — exclusive output preserving native sample rate and bit depth with no resampling, mixing, EQ, or software volume ramp.
- **Dolby Atmos & spatial playback** — automatic E-AC-3 decoder detection where hardware supports it.
- **Smart offline downloads** — tracks stay inside their original playlists offline without duplicate folders, plus an auto-hiding top-right **Download Queue** sheet and `Direct Source Download` toggle.
- **Local Music & Storage** — combined **Storage & Local Music** settings with an in-section toggle to disable local scanning.
- **Gapless playback, crossfade, equalizer, sleep timer & scrobbling** — Last.fm, ListenBrainz, and Discord Rich Presence support.

    </td>
    <td width="50%" valign="top">

### Apple Music–Style UI & Experience
- **Redesigned Now Playing screen** — balanced spacing, solid-white centered transport controls, circular tonal `★` / `⋮` backdrops, clickable borderless quality badge with Apple-style technical info popup & opacity slider, rounded-top morphing transitions, and 20 smooth natural adaptive gradient themes.
- **Liquid Glass & Frosted Glass UI** — real refractive **Liquid Glass** with elastic stretch/glide tab animation (**Liquid Glass Bar Animation** toggle), **Animated Navigation Bar** scroll-collapse toggle, zero grey press ripple or resting pill, and high-depth frosted glass fallback across menus, popups, and bars.
- **Dynamic Color Accent** — tints active switches, Navigation Bar selection, sliders, badges, and progress rings from the playing track's artwork, reverting cleanly to Apple Blue (`#007AFF`) when turned off.
- **System | Light | Dark | AMOLED** — true `#000000` black AMOLED mode and **adaptive Light/Dark cold-launch splash screen**, right on the main Settings page alongside **Keep screen on** (`Off | Now Playing | Always`).
- **3×3 Speed Dial (3 pages)** — 8 songs + adaptive haptic **Feeling Lucky** dice roulette on page 1, 9 songs on page 2, and 9 random mixes (*Mixes Dial*) on page 3.
- **Library v2 & Playlists** — unlimited pins, consistent custom/suggested covers across Library & **Downloaded** mirror, **Recently Added** (Playlists + Albums), dual-direction track swipes (`Play next` / `Add to queue`), **Edit Playlist** modal, **Add Songs** sheet with **From Your Replay**, and **Add to Library (`+`)** sync for public/community playlists.
- **Universal Playlist Import** — import from public `music.apple.com`, `open.spotify.com/playlist`, or YouTube Music URLs, or `.csv` / `.txt` / `.m3u` / `.m3u8` files with live matching & YouTube Music sync.
- **21 App Icons** — default white/red icon, 4 Liquid Glass icons, 8 solid-gradient colors (Black, Red, Yellow, Blue, Orange, Green, Pink, Purple), 4 neon glow icons, and the 4 official Apple Music–style icons at the end.

    </td>
  </tr>
</table>

---

## Changes from BitChord

### Major Redesigns & Additions
- **Full OCHORD identity & package rename** (`com.music.ochord`, **v1.0**) with the silver OCHORD logo across share cards, Replay cards, hidden cards, and the Settings footer (with version, GitHub link, update status pill, GPL v3.0 license, and credits dialogs).
- **Theme (`System | Light | Dark | AMOLED`) & Keep screen on (`Off | Now Playing | Always`)** placed directly on main Settings beneath Account & integrations.
- **Adaptive Light/Dark splash screen** matching Apple Music (white splash in Light mode, pure black in Dark/AMOLED mode) using dedicated Android 12+ splash assets.
- **Dynamic Color Accent** wired across `IosSwitch`, `FloatingBottomBar`, `GlassNavBar`, `PlaylistPickerSheet`, Settings sliders/checkmarks/badges, and the Download Queue ring.
- **Liquid Glass & Navigation polish**: restored elastic stretch lens tied to **Liquid Glass Bar Animation**, added **Animated Navigation Bar** scroll-folding toggle, removed the grey touch ripple and resting tab pill permanently, and unified header alignment (`52 dp` row) across Home, Explore, Radio, and Library.
- **Public/Community Playlist `Add to Library` fix**: non-library public playlists show a circular **`+`** button beside `Play` plus **Add to Library** in both detail `⋮` and long-press menus; saving syncs permanently to the signed-in YouTube Music account and immediately flips **`+` → `↓` Download** (and **Remove from Library** reverts it back).
- **Library v2 & Downloads**: Download Queue button moved to top-right and hidden when idle; lower section renamed to **Recently Added** (with Albums); unlimited pins & unified suggested covers across Library and **Downloaded**; dual-direction swipe actions on playlist songs; `Download` / `Remove download` inside the Main Player `⋮` menu strictly for Library tracks; cleaned long-press playlist menus (`Shuffle`, `Download all`, `Open playlist`, and `Reorder songs` removed).
- **Dedicated Settings reorganization**: new **Player** category above Appearance (housing artwork, theme, status bar, Canvas, quality badge opacity, lyrics blur/sources, and mutually exclusive Audio Output / Cast buttons), **Language & Location** (`App Language` + `Country` wired into Innertube `gl`), **Miscellaneous** (`High Performance Mode` up to `144 Hz`, universal **App Animation Speed**, Mini Player shape/size `20–60 dp` default `30 dp`, Spinning Artwork, bar width/height, glass opacity/rim brightness, **Debug Logging** replacing `Copy Log`, and **21 App Icons**), and **4 Lyrics Translation settings** at the bottom of Appearance.
- **Hi-Res Lossless & fast Direct Lossless pipeline**: persistent addon match cache, parallel early-win resolution, HTTP/2 reuse, direct DASH/HLS startup, Seamless Quality Upgrade with strict Exclusive DAC bit-perfect safety, and fixed public addon playback.
- **3×3 Speed Dial**, **Universal Playlist Import**, and **20 smooth flat-gradient Player Themes** without grainy over-processing.

### Removed from Upstream BitChord
- **Automix** (and ONNX beat-matching models / JNI libraries)
- **Karaoke / vocal separation** (and ONNX vocal model / JNI library)
- **Video playback** (audio-only playback throughout)
- **Swipe cover art to change song** on the main player
- **Main player lyrics preview line** (full time-synced lyrics stay one tap away via the bottom lyrics button)
- **Artist loop video**, **Artist signatures**, **Reduce animation**, **Auto-play on Bluetooth**, **Fade out before pausing**, **Skip silence**, **Automix performance**
- **Connect to PC**, **Network section**, **Wear OS**, **Force Dolby Atmos** toggle, and **first-open Name & Login wizard** (sign in from Settings)
- **Legacy `Copy Log` menu action** (replaced by the **Debug Logging** toggle in Settings → Miscellaneous)
- **Upstream author branding, personal links, and donation QR**

---

## Download

Download **OCHORD v1.0** from [**Releases**](https://github.com/moaajib/OCHORD/releases/latest) or via the [**Website**](https://moaajib.github.io/OCHORD/):

| APK File | Best For |
|---|---|
| `app-prod-arm64-v8a-release.apk` | Most modern Android phones & tablets *(recommended)* |
| `app-prod-armeabi-v7a-release.apk` | Older 32-bit ARM Android devices |
| `app-prod-x86_64-release.apk` | Emulators & x86_64 tablets |
| `app-prod-universal-release.apk` | All Android architectures *(larger download)* |

---

## Notes

- **Android Phone & Tablet only** (Android 8.0+).
- **Public Addons:** Addons that do not require an external BitChord verification server work out of the box. Hardware-attested addons require configuring `ADDON_AUTH_SERVER` at build time.
- **Website:** Hosted directly on GitHub Pages from `website/public` at [https://moaajib.github.io/OCHORD/](https://moaajib.github.io/OCHORD/).

---

## Support / Donate

If you enjoy **OCHORD** and want to help me save up for a camera, you can support the fundraiser directly via Razorpay:

<a href="https://pages.razorpay.com/fundforacamerabyaajib">
  <img src="https://img.shields.io/badge/Support%20Camera%20Fund-Donate%20via%20Razorpay-3395FF?style=for-the-badge&logo=razorpay&logoColor=white" alt="Donate via Razorpay" />
</a>

Every contribution is completely optional and genuinely appreciated — OCHORD will always remain free and open source under GPLv3.

---

## Credits

- **Forked from & built on:** [**BitChord**](https://github.com/kushagrasinghx/BitChord) by Kushagra Singh and all upstream BitChord contributors — preserved here with full attribution under **GNU GPL v3.0**.
- **Design & feature inspirations:** Apple Music, [Dial](https://github.com/shteeeb/Dial), and upstream credits including [am-lyrics](https://github.com/binimum/am-lyrics), [lrc.red](https://lrc.red), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev), [LRCLIB](https://lrclib.net), [Genius](https://genius.com), and [Mornye](https://github.com/mornyeapp/Mornye).

---

## Disclaimer

OCHORD is an independent, third-party audio player and client. It does not host, upload, or distribute copyrighted music files. Users are responsible for complying with applicable local laws and third-party terms of service.

## License

Licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE). All modifications remain open source under the same license.
