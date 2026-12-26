<div align="center">

<img src="Logo.png" alt="AuraMusic app icon" width="160" />

# AuraMusic `v3.4.1`

### Futuristic, Bit-Perfect Audiophile, DJ & Cloud Party Streaming Platform
*Zero Ads. Zero Subscriptions. 32-bit Float Adaptive DSP, Pro Dual-Deck DJ Booth, Real-Time Synced Listening Rooms & 120 FPS Liquid Glass UI for Android and Desktop.*

<br/>

[![Release](https://img.shields.io/github/v/release/likhith3035/Auramusic?style=for-the-badge&color=6366F1&labelColor=0d1117)](https://github.com/likhith3035/Auramusic/releases)
[![Platform](https://img.shields.io/badge/Platform-Android%208%2B%20%7C%20Windows%20%7C%20Linux-8B5CF6?style=for-the-badge&labelColor=0d1117)](https://github.com/likhith3035/Auramusic)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=0d1117)](https://kotlinlang.org/)
[![Architecture](https://img.shields.io/badge/ABIs-arm64--v8a%20%7C%20armeabi--v7a%20%7C%20Universal%20%7C%20x64-0EA5E9?style=for-the-badge&labelColor=0d1117)](https://github.com/likhith3035/Auramusic/releases)
[![License](https://img.shields.io/github/license/likhith3035/Auramusic?style=for-the-badge&color=10B981&labelColor=0d1117)](LICENSE)

<br/>

[**Official Website**](https://auramusic-web-psi.vercel.app/) • [**Download v3.4.1**](#download--installation) • [**Creator Portfolio**](https://devlikhith.vercel.app/) • [**What's Next-Gen**](#why-auramusic-feels-from-the-future) • [**Comparison**](#how-auramusic-compares) • [**Feature Tour**](#complete-feature-tour) • [**Architecture**](#system-architecture) • [**Credits**](#developer--acknowledgments)

</div>

> [!TIP]
> **New in AuraMusic `v3.4.1`:** **Adaptive Per-Output 32-bit Float DSP** (auto-tunes Car Bluetooth, TWS Earbuds, Wired/USB Studio DACs, and Phone Speakers), a completely redesigned **Pro Dual-Deck DJ Console**, **Round Winter & Christmas Edition Icons**, **Streamlined Welcome & Sign-Up Perks**, and **`v1 + v2 + v3` APK Signing** for smooth installs on Vivo, Moto, Samsung, Xiaomi, OnePlus, and Pixel devices.

---

<div align="center">

<img src="Banner.png" alt="AuraMusic banner" width="100%" />

</div>

---

## Why AuraMusic Feels From the Future

Ordinary music players settle for basic play/pause buttons and compressed system-mixed audio. **AuraMusic turns your phone and PC into a live studio console, social listening room, and hi-fi theater:**

* **Every speaker & earbud sounds noticeably better automatically:** Our custom **Float32 Adaptive Output DSP** detects whether you're on Car Bluetooth, TWS earbuds, a wired USB DAC, or phone speakers — recovering high-frequency harmonic sparkle lost over SBC/AAC Bluetooth and tightening sub-bass punch without mud.
* **True Pro Dual-Deck DJ Console built right in:** Mix live between **Deck A (Neon Cyan)** and **Deck B (Coral Red)** with vinyl progress rings, custom crossfader curves, EQ & Filter controls, Loops & Hot Cues, and Tempo/Pitch tools.
* **Listen Together Cloud Party Rooms across Android & Desktop:** Host or join sub-50ms NTP-synchronized rooms with live Karaoke lyrics, collaborative Jukebox queuing, skip voting, photo/chat reactions, and Aux DJ handoff.
* **Zero forced ads, zero subscriptions, zero spyware:** Works immediately as Guest, or connect YouTube Music for free to sync cloud likes, playlists, personalized mixes, and favorite artists.

---

## How AuraMusic Compares

| Feature & Capability | **AuraMusic `v3.4.1`** | Spotify Premium | YouTube Music | Apple Music | Typical Open-Source Players |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Cost & Subscriptions** | **100% Free** | \$11.99 / mo | \$10.99 / mo | \$10.99 / mo | Free |
| **Ads & Invasive Tracking** | **Zero Ads** | Ad-Free (Paid) | Ad-Free (Paid) | Ad-Free (Paid) | Zero Ads |
| **Adaptive Float32 Output DSP (Car / TWS / DAC)** | **Yes (Automatic + Live)** | Basic EQ | Basic EQ | Basic EQ | Rare |
| **Bit-Perfect USB DAC Hardware Bypass** | **Yes (`libusb` + `Oboe` up to 192 kHz)** | No | No | Mac/iOS Only | Rare |
| **Pro Dual-Deck DJ Console** | **Yes (Deck A / B + Loops & EQ)** | Basic Automix | No | No | No |
| **Cross-Platform Party Rooms (Android ↔ PC)** | **Yes (NTP Sync + Karaoke + Chat)** | Jam (Mobile-heavy) | No | SharePlay (Apple) | No |
| **MX / VLC Gesture Video + Pinch Zoom (3.5x)** | **Yes + Hi-Res Audio Over Video** | No | Crop Only | No | No |
| **Instant Asian Script Romanization** | **Yes (Romaji, Korean, Pinyin)** | Limited | No | Limited | Rare |
| **Smart Cellular Data Saver + Byte Counter** | **Yes (Auto Video-to-Audio)** | No | Audio Toggle | No | No |
| **Desktop Native App + Discord RPC** | **Yes (Windows & Linux)** | Electron | Web Only | Heavy Client | Android Only |
| **License** | **GPLv3 Open Source** | Closed | Closed | Closed | Open Source |

---

## Complete Feature Tour

### 1. Adaptive Float32 DSP & Bit-Perfect Audiophile Signal Chain
* **Adaptive Per-Output Clarity & Punch Engine:** Automatically classifies your output route (**Car Bluetooth / Stereo**, **TWS / Earbuds**, **Wired / USB Studio**, or **Phone Speaker**) and applies real-time 32-bit float sub-bass warmth, mud cleanup, vocal presence, Bluetooth codec-aware HF harmonic air recovery, and soft-knee analog safety limiting.
* **Direct Hardware USB DAC Mode:** Bypasses Android's 48 kHz system resampler via custom `libusb` + `Oboe` native drivers for pure PCM playback up to **192 kHz / 24-bit** (plus DSD playback support).
* **Live Audio Pipeline Inspector:** Inspect the live stage-by-stage path (`Track → Decoder → Resampler → DSP / Spatial / Adaptive Profile → Output Device`) at any time.
* **True Gapless + ONNX Automix & 10-Band EQ:** Beat-matched crossfades (0–12s) powered by on-device ONNX audio analysis plus dynamic/manual 10-band EQ.

### 2. Pro Dual-Deck DJ Console
* **Dual-Deck Layout:** Color-coded **Deck A (Cyan)** and **Deck B (Coral Red)** with vinyl spinning rings, BPM/time readouts, smooth crossfader, and album-art ambient glow.
* **Performance Drawer Tabs:** Dedicated `MAIN`, `EQ & FILTER`, `LOOPS & CUES`, and `TEMPO / PRO` tabs built for quick one-thumb live mixing.

### 3. Listen Together Cloud Party Rooms
* **Sub-Second NTP Clock Sync:** Powered by AuraMusic's dedicated Go WebSocket backend for tight playback synchronization between Android phones and Windows/Linux desktops.
* **Interactive Social Jukebox:** Live synced Karaoke verse highlighting, queue voting, Host-Only control toggle, Aux DJ delegation, real-time chat + image sharing, emoji reactions, and soundbites.

### 4. Cinema-Grade Gesture Video Player & Hi-Res Fusion
* **`HI-RES AUDIO OVER VIDEO`:** Replaces compressed 128 kbps video audio streams with matching studio-quality audio tracks synced beat-for-beat to the music video.
* **Fluid Touch Gestures:** Left vertical brightness swipe, right vertical volume swipe with haptic ticks, double-tap `-5s / +5s` ripple seek, two-finger pinch-to-zoom (`1.0x – 3.5x`), press-and-hold `2.0x` speed, `[ FILL / FIT ]` ratio toggle, and `[ LOCK ]` pocket-safe mode.
* **Clean Background Audio:** Locking your phone stops heavy video decoding to save battery while keeping pure music playing with zero unwanted PiP clutter.

### 5. Living Visuals, Dynamic Weather & Seasonal Editions
* **120 FPS Liquid Glass & Nothing OS Modes:** Frosted glass cards, album-art ambient mesh backgrounds, optional **Nothing OS** pitch-black & crimson palette, and shadow-culled easing curves tuned for 120 Hz screens.
* **Automatic Seasonal App Icons:** Cleanly masked circular **Winter Snow-Globe** and **Christmas Edition** icons that switch automatically by calendar date (`Dec 1 – Jan 5`) or anytime from Settings.

### 6. Lyrics Sync, Cellular Data Saver & Native Desktop
* **Multi-Provider Synchronized Lyrics:** Searches `LRCLIB`, `YouTube`, `BetterLyrics`, `KuGou`, `LyricsPlus`, and more with word/line sync, interactive line tap-to-seek, `±500ms` offset fine-tuning, and instant **Romaji / Korean / Pinyin** romanization.
* **Smart Cellular Data Guard:** Automatically steps HD video down to audio when leaving Wi-Fi (with one-tap `[ WATCH ANYWAY ]` 480p cap and live cellular/Wi-Fi telemetry).
* **Windows & Linux Native Desktop App:** Multi-column layout, Discord Rich Presence, system tray / SMTC media controls, global hotkeys, and built-in GitHub Release updater.

---

## System Architecture

```text
+-----------------------------------------------------------------------------------+
|                                  AURAMUSIC v3.4.1                                 |
|             Kotlin 2.3.20 Multiplatform  +  Compose Multiplatform UI              |
+-----------------------------------------+-----------------------------------------+
|                 ANDROID                 |                 DESKTOP                 |
|       (Android 8.0+ / Phones & Tabs)    |         (Windows x64 & Linux x64)       |
+-----------------------------------------+-----------------------------------------+
| AUDIO & DSP ENGINE:                     | DESKTOP ENGINE:                         |
| • Media3 ExoPlayer + Crossfade Engine   | • JVM Native Audio Engine + FFmpeg      |
| • Float32 ClarityAndPunchProcessor      | • WASAPI / PulseAudio / ALSA Output     |
| • Adaptive Classifier (Car/TWS/USB/Spk) | • Discord Rich Presence & Media Keys    |
| • Native libusb + Oboe USB DAC Bypass   | • Live Shared Lyrics & Equalizer        |
| • ONNX Runtime BPM/Phrase Automix       | • In-App GitHub Release Updater         |
+-----------------------------------------+-----------------------------------------+
| DJ, VIDEO & SMART LAYERS:               | CLOUD SYNC & BACKEND (Go / Render):     |
| • Pro Dual-Deck DJ Console              | • Go WebSocket Listen Together Server   |
| • MX/VLC Video Gestures & 3.5x Zoom     | • NTP Clock Sync + Room Controls        |
| • Cellular-to-Audio Auto-Switch         | • Multi-Provider Synced Lyrics & Romaji |
| • PackageInstaller ABI-Aware Updater    | • Optional Privacy-Strict PostHog Stats |
+-----------------------------------------+-----------------------------------------+
```

---

## Download & Installation

Grab the latest builds directly from the [**GitHub Releases Page**](https://github.com/likhith3035/Auramusic/releases/latest) (or update in one tap via AuraMusic's built-in updater):

> **Don't know which Android file to pick?** Almost all phones (2018–2026) should tap **`AuraMusic-v3.4.1-arm64-v8a.apk`** (`86.4 MB`, keep `~500 MB` free space).

| Package File | Platform / Devices | Download Size | Free Space Needed | Recommended For |
| :--- | :--- | :---: | :---: | :--- |
| **`AuraMusic-v3.4.1-arm64-v8a.apk`** | Android 8.0+ (`arm64-v8a`) | **86.4 MB** | **~500 MB** | **Recommended for 95% of phones** (Vivo, Moto, Samsung, Xiaomi/Redmi/POCO, OnePlus/OPPO/Realme, Pixel, Nothing) |
| **`AuraMusic-v3.4.1-armeabi-v7a.apk`** | Android 8.0+ (`32-bit ARM`) | **73.5 MB** | **~400 MB** | Older or budget 32-bit Android phones |
| **`AuraMusic-v3.4.1-x86_64.apk`** | Android `x86_64` | **91.2 MB** | **~500 MB** | Chromebooks, Android emulators, Windows WSA |
| **`AuraMusic-v3.4.1-universal.apk`** | Android (All ABIs) | **214.4 MB** | **~1.1 GB** | Universal fallback if unsure *(larger download)* |
| **`AuraMusic-3.4.1-windows-x64-setup.exe`** | Windows 10 / 11 (`x64`) | **312.5 MB** | **~350 MB** | Standard Windows installer *(`.msi` `311.8 MB` & `portable.zip` `309.0 MB` also available)* |
| **`AuraMusic-3.4.1-linux-x86_64.AppImage`** | Linux (`x86_64`) | **317.1 MB** | **~350 MB** | Portable Linux AppImage *(also `.deb` `301.1 MB` & `.rpm` `323.1 MB`)* |

<details>
<summary><b>Quick Android Install Tips (Vivo, Moto, Samsung, Xiaomi, OnePlus)</b></summary>

1. Download **`AuraMusic-v3.4.1-arm64-v8a.apk`** and tap it.
2. Enable **"Install unknown apps"** for Chrome / Files when prompted.
3. If **Google Play Protect** asks *"Unrecognized app developer"*, tap **More details → Install anyway**.
4. **Samsung:** Temporarily disable **Auto Blocker** (*Settings → Security & privacy*) to sideload GitHub APKs.
5. **Xiaomi / Redmi / POCO:** Wait through the 10-second security prompt and confirm **Install**.
6. **Upgrading from a very old `v1.x` build?** Back up playlists (*Settings → Backup & Restore*) → uninstall the old build → install `v3.4.1` cleanly.

</details>

---

## Building from Source

### Prerequisites
* **JDK 21** (JetBrains Runtime / Eclipse Temurin OpenJDK)
* **Android SDK** with Platform Tools & API 36 Build-Tools
* **CMake 3.22+** & **Android NDK** (for native `libusb` and `oboe` drivers)
* **Git**

### 1. Clone & Test
```bash
git clone https://github.com/likhith3035/Auramusic.git
cd Auramusic

# Run unit tests across shared, sharedUi, desktopApp, and app
./gradlew :shared:jvmTest :sharedUi:jvmTest :desktopApp:test :app:testProdDebugUnitTest
```

### 2. Build Android APKs
```bash
# Development debug build
./gradlew :app:assembleDevDebug

# Production release APKs (arm64-v8a, armeabi-v7a, x86_64, universal)
./gradlew :app:assembleProdRelease
```

### 3. Run or Package Desktop
```bash
# Launch Desktop app in development
./gradlew :desktopApp:run

# Package Windows EXE / MSI or Linux AppImage / DEB / RPM
./gradlew :desktopApp:packageExe
./gradlew :desktopApp:createDistributable
```

---

## Developer & Acknowledgments

* **Creator, Vision & Lead Architect — Kami Likhith ([@likhith3035](https://github.com/likhith3035))**
  * Starting from a minimal open-source base, Likhith reimagined and engineered **AuraMusic** into a futuristic, feature-packed audio & social platform — building the **Adaptive Float32 Per-Output DSP Engine**, **Pro Dual-Deck DJ Console**, **Listen Together Cloud Party Rooms & Go Backend**, **Bit-Perfect USB DAC Driver Pipeline**, **MX/VLC Gesture Video Theater & Hi-Res Audio Sync**, **Liquid Glass / Nothing OS / Seasonal Visual Engines**, **Smart Cellular Data Guard**, **Dynamic Romanized Lyrics**, and **Cross-Platform Desktop Suite** — with even bolder next-gen capabilities continuously on the way.
* **Foundational Base — BitChord ([@kushagrasinghx](https://github.com/kushagrasinghx))**
  * Open-source credit to Kushagra Singh's **BitChord**, which served as the initial basic app foundation and starter scaffolding before AuraMusic grew into its own distinct, feature-rich architecture.
* **Open-Source Community**
  * Built with Kotlin Multiplatform, Compose Multiplatform, AndroidX Media3, NewPipe Extractor, LibUSB, Oboe, and ONNX Runtime.

---

## License & Disclaimer

* **License:** Distributed under the [**GNU General Public License v3.0 (GPLv3)**](LICENSE).
* **Disclaimer:** AuraMusic is an independent open-source streaming client and is not affiliated with, endorsed by, or connected to Google LLC, YouTube, Spotify, or Apple Inc. All trademarks, artwork, and media belong to their respective owners.

<div align="center">
  <sub><b>AuraMusic `v3.4.1`</b> — Built to sound cleaner, move faster, and go further than ordinary music players.</sub>
</div>
