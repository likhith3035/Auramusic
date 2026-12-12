# AuraMusic — Stage 1 MAP

## App Identity
- **Name:** AuraMusic (package: `com.music.bitchord`)
- **Version:** 3.4.0 (versionCode 35)
- **Author/Lead:** Kami Likhith ([@likhith3035](https://github.com/likhith3035))
- **Upstream base:** BitChord by [@kushagrasinghx](https://github.com/kushagrasinghx)
- **License:** GPLv3 Open Source
- **GitHub:** https://github.com/likhith3035/Auramusic
- **Purpose:** 100% free, ad-free, subscription-free music and video streaming client for YouTube Music catalog + multiple audio sources. Audiophile-focused, with bit-perfect USB DAC output, AI companion, real-time lyrics, and cross-platform desktop support.
- **300,000+ active users** (milestone image in repo)

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.3.20 |
| UI | Jetpack Compose + Compose Multiplatform 1.10.3 |
| Architecture | Kotlin Multiplatform (KMP) |
| Android minSdk | 26 (Android 8.0) |
| Android targetSdk | 36 |
| Build system | Gradle 8.11.1 + AGP 8.10.1 |
| Playback (Android) | AndroidX Media3 / ExoPlayer 1.11.0 |
| Native audio | libusb + Oboe (C++ via NDK 28, CMake 3.22.1) |
| Networking | OkHttp + Ktor 3.5.2 |
| Serialization | kotlinx.serialization 1.11.0 |
| Image loading | Coil 3.0.4 |
| YouTube extraction | InnerTubeX v0.7.0 + NewPipeExtractor v0.26.3 |
| JS runtime | QuickJS (for addon sources) + Rhino 1.8.1 (YouTube JS deobfuscation) |
| Blur/Glass | Haze 1.3.1 (dev.chrisbanes.haze) |
| AI backends | Google Gemini API, xAI Grok, Groq (Whisper + LLaMA) |
| ML inference | ONNX Runtime Android 1.28.0 (Automix beat detection) |
| Cast | Google Cast Framework 22.2.0 |
| Backend (party) | Go 1.27 + gorilla/websocket — hosted on Render |
| Backend (stats) | Node.js / Express (server/index.js) |
| DI | None — Kotlin `object` singletons + StateFlow |
| Security | AndroidX Security Crypto (EncryptedSharedPreferences) |
| Analytics | PostHog (optional, keys from local.properties) |
| Scrobbling | Last.fm API + ListenBrainz |
| Discord | Discord RPC (WebSocket via Ktor) |

---

## Platforms
| Platform | Status |
|---|---|
| Android (phone/tablet/foldable) | **Production** — primary target |
| Android TV | **Partial** — `tvApp/` module exists, AuraTvActivity.kt present |
| Windows desktop | **Production** — `desktopApp/` JVM app, WASAPI/ASIO |
| macOS desktop | **Production** — CoreAudio |
| Linux desktop | **Production** — ALSA/PulseAudio |
| Android Auto | **Partial** — manifest declares it, MediaLibrarySession exposed |

---

## Module Map

### KMP Modules
| Module | Lines (approx.) | Purpose |
|---|---|---|
| `:shared` | 175 .kt files | Cross-platform data models, AI engines, stats, settings, listen-together protocol |
| `:sharedUi` | 110 .kt files | Cross-platform Compose UI screens (player, home, search, library, AI, etc.) |
| `:app` | 310 .kt files | Android-specific: playback service, downloads, auth, USB DAC, widget, TV |
| `:desktopApp` | 170 .kt files | JVM desktop application shell |

### Backend Services
| Service | Tech | Purpose |
|---|---|---|
| `backend/` | Go 1.27, WebSocket | Listen Together party server: create/join/leave parties, real-time sync, presence |
| `server/` | Node.js / Express | App stats dashboard, presence tracking, install counters |

---

## Major Folder / Module Purpose

### `app/src/main/java/com/music/bitchord/`
| Folder | Purpose |
|---|---|
| `audio/` | Bit-perfect USB DAC pipeline (libusb/Oboe bridge, PCM routing) |
| `auth/` | YouTube Music OAuth, session cookies, EncryptedSharedPreferences |
| `data/canvas/` | Spotify Canvas + Apple Music motion artwork fetch & cache |
| `data/discord/` | Discord Rich Presence gateway client |
| `data/favorites/` | Local favorites store |
| `data/innertube/` | YouTube/YouTube Music API client (stream resolution, search, browse) |
| `data/jiosaavn/` | JioSaavn audio source integration |
| `data/listentogether/` | Listen Together state machine, WebSocket client |
| `data/lyrics/` | Multi-provider lyrics fetch, sync engine |
| `data/newrelease/` | New release alert worker + notifications |
| `data/presence/` | Open-app presence pinger |
| `data/scrobbling/` | Last.fm + ListenBrainz scrobbling |
| `data/settings/` | AppSettings singleton, all 60+ prefs |
| `data/smb/` | SMB2/3 file share integration (SMBJ) |
| `data/sources/` | Multi-source audio resolver (YouTube, JioSaavn, addons, SMB, WebDAV) |
| `data/spotify/` | Spotify library importer + Canvas auth |
| `data/stats/` | Listening stats & Replay data |
| `data/webdav/` | WebDAV network share integration |
| `download/` | Full download pipeline (Opus/FLAC/HLS/DASH, MP4/FLAC/WebM tagging) |
| `playback/` | Media3 PlaybackService, queue, crossfade, EQ, loudness, spatial audio |
| `playback/audio/` | AAudio evaluation, DirectAudio, BitPerfect output |
| `playback/cast/` | Google Cast sender |
| `playback/dsd/` | DSD audio format support |
| `playback/dj/` | Neural DJ audio engine (BPM analysis) |
| `playback/smart/` | TransitionPlanner (Automix), VersionAudioAligner |
| `ui/player/` | NowPlayingScreen, MeshGradient, CanvasArtwork, LyricsClock |
| `ui/replay/` | Replay (Wrapped) screen, stories, share |
| `ui/screens/` | Settings, Sources, EQ, History, Account, ListenTogether, Local Music, etc. |
| `ui/onboarding/` | AuraOnboardingScreen (flag exists, screen exists but minimal) |
| `ui/splash/` | AuraSplashScreen |
| `widget/` | Home screen widget (MediaWidget) |
| `tv/` | AuraTvActivity |

### `shared/src/commonMain/kotlin/com/music/bitchord/`
| Folder | Purpose |
|---|---|
| `data/ai/` | Aura AI models, offline engine, behavior engine, radar models, chat models |
| `data/model/` | Core data models (Song, Album, Artist, Playlist, SearchResult, etc.) |
| `data/listentogether/` | Party models, server clock, jam invite |
| `data/stats/` | Daily listening models, music director classifier, taste models |
| `data/settings/` | Shared settings enums (AudioQuality, EqualizerMode, etc.) |
| `data/dj/` | DJ session state |

### `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/`
| Folder | Purpose |
|---|---|
| `ai/` | AuraChatScreen, AuraRadarOverlay, AuraKaraokeSheet, AuraNeuralDjSheet, AuraOrbIcon |
| `home/` | HomeScreen, greeting, feature highlights strip |
| `player/` | NowPlayingScreen, PlayerLyrics, PlayerQueue, PlayerControls, MeshGradient |
| `screens/` | Search, Library, Explore, Detail, Account, ListenTogether, Settings groups |
| `replay/` | ReplayCard, ReplayScreen shared parts |
| `about/` | What's New dialog |
| `components/` | 40+ shared UI components (ShelfRow, Skeletons, QrCode, etc.) |
| `theme/` | BitChordTheme, NothingUI tokens, Typography (SF Pro Display) |
| `taste/` | MusicTastePicker |

---

## All Product Modules (Analysis Queue)

1. **AUTH** — YouTube Music OAuth, session management
2. **PLAYER** — Full-screen player, mini player, queue, gesture video
3. **AUDIO ENGINE** — Bit-perfect DAC, EQ, crossfade, spatial, loudness, DSP chain
4. **SEARCH** — Search screen, history, filters
5. **HOME / EXPLORE** — Feed, shelves, recommendations
6. **LIBRARY** — Playlists, albums, artists, liked songs, local music
7. **DOWNLOADS** — Download pipeline, offline vault
8. **LYRICS** — Synced lyrics, translations, Romanization, multi-provider
9. **AI SUITE** — Aura Chat, Aura Radar (Shazam), Aura Karaoke, Neural DJ
10. **LISTEN TOGETHER** — Party sync, chat, jukebox
11. **REPLAY** — Wrapped-style listening recap, stories, sharing
12. **SETTINGS** — All 60+ settings, sources, EQ, scrobbling
13. **SOURCES** — YouTube, JioSaavn, addons, SMB, WebDAV
14. **SCROBBLING** — Last.fm, ListenBrainz, Discord Rich Presence
15. **NOTIFICATIONS** — New release alerts, media notification
16. **WIDGET** — Home screen widget
17. **DESKTOP** — Cross-platform JVM desktop app
18. **BACKEND** — Go party server, Node.js stats server
19. **ONBOARDING / SPLASH** — First-run experience
20. **CANVAS / VISUALS** — Spotify Canvas, Apple artwork, mesh gradient

---

## Key External Dependencies

| Dependency | Version | Purpose |
|---|---|---|
| AndroidX Media3 | 1.11.0 | Playback, MediaSession, HLS, DASH |
| InnerTubeX | v0.7.0 | YouTube Music API |
| NewPipeExtractor | v0.26.3 | YouTube signature deobfuscation |
| Rhino JS | 1.8.1 | Player JS execution |
| QuickJS-kt | 1.0.14 | Addon source plugin execution |
| ONNX Runtime | 1.28.0 | On-device beat detection (Automix) |
| Coil3 | 3.0.4 | Async image loading |
| Haze | 1.3.1 | Blur/glass effects |
| SMBJ | 0.15.0 | SMB file shares |
| Google Cast | 22.2.0 | Chromecast support |
| ZXing core | 3.5.3 | QR code generation (party invites) |
| PostHog | optional | Analytics |
| gorilla/websocket | 1.5.3 (Go) | Party server WebSocket |

---

## Security Observations (Initial)
- API keys (Last.fm, PostHog) stored in `local.properties` — not in code ✅
- AI API keys (Groq, Gemini, Grok) stored in user-entered SharedPreferences — risky if device is rooted ⚠️
- Auth cookies stored in EncryptedSharedPreferences ✅
- Backend has rate limiting for party create/join ✅
- Backend CORS origin check ✅
- No ads, no trackers by default ✅
- PostHog analytics opt-in by build config ✅
- Aura AI gated behind secret phrase (`auramusic by likhith`) ⚠️ (security by obscurity)

---

*Map completed. Stage 2 begins.*
