# Module: PLAYER

## What It Does
Full-featured music and video player built on AndroidX Media3 (ExoPlayer 1.11.0). Supports background playback, gesture video controls, animated album art, synced lyrics, queue management, and bit-perfect audio output.

## Files
- `app/playback/PlaybackService.kt` — MediaLibraryService, DSP chain setup, ExoPlayer configuration
- `app/playback/CrossfadeController.kt` — Gapless + crossfade (0–12s)
- `app/playback/QueueCoordinator.kt` — Queue management with tiers (manual/autoplay)
- `app/playback/QueueHistory.kt` — Back-navigation through queue
- `app/playback/QueueShuffle.kt` — Shuffle algorithm
- `app/playback/SleepTimer.kt` — Smart sleep timer
- `app/playback/PartySync.kt` — Listen Together binding inside the service
- `app/playback/MusicOnlyPlayback.kt` — Video→audio stream switching
- `app/playback/AudioCache.kt` — Disk audio cache (eviction policy)
- `app/playback/smart/TrackAnalyzer.kt` — Beat/energy analysis (ONNX)
- `app/playback/smart/VersionAudioAligner.kt` — Waveform-level version alignment
- `sharedUi/player/NowPlayingScreen.kt` — Full-screen player composable
- `sharedUi/player/PlayerLyrics.kt` — Synced lyrics, blur, word-sync, translation
- `sharedUi/player/PlayerQueue.kt` — Queue drawer
- `sharedUi/player/PlayerControls.kt` — Transport controls
- `sharedUi/player/MeshGradient.kt` — Artwork color mesh backdrop
- `sharedUi/player/LandscapePlayer.kt` — Tablet/landscape split-view
- `sharedUi/player/MusicVideoLayout.kt` — Gesture video player
- `app/ui/player/MiniPlayer.kt` — Mini player bar above nav bar
- `app/ui/player/AuraLivingMeshBackground.kt` — Animated mesh
- `app/ui/player/CanvasArtworkPlayer.kt` — Spotify Canvas / Apple motion art

## Features

| Feature | File | Status |
|---|---|---|
| Background playback (MediaSession) | PlaybackService.kt | ✅ Complete |
| Full-screen player | NowPlayingScreen.kt | ✅ Complete |
| Mini player | MiniPlayer.kt | ✅ Complete |
| Synced lyrics (word-level) | PlayerLyrics.kt | ✅ Complete |
| Lyrics blur effect | PlayerLyrics.kt | ✅ Complete |
| Lyrics translation | LyricsTranslation.kt | ✅ Complete |
| Mesh gradient backdrop | MeshGradient.kt | ✅ Complete |
| Spotify Canvas / Apple motion art | CanvasArtworkPlayer.kt | ✅ Complete |
| Gapless playback | CrossfadeController.kt | ✅ Complete |
| Crossfade 0–12s | CrossfadeController.kt | ✅ Complete |
| Smart Automix (ONNX beat model) | TrackAnalyzer.kt | ✅ Complete |
| Gesture video (swipe brightness/volume) | MusicVideoLayout.kt | ✅ Complete |
| Pinch-to-zoom video (up to 3.5x) | MusicVideoLayout.kt | ✅ Complete |
| Double-tap seek ±5s | MusicVideoLayout.kt | ✅ Complete |
| Hold for 2x fast-forward | PlayerControls.kt | ✅ Complete |
| Touch lock mode | MusicVideoLayout.kt | ✅ Complete |
| Hi-res audio over video sync | MusicOnlyPlayback.kt | ✅ Complete |
| Audio-only backgrounding (no PiP) | PlaybackService.kt | ✅ Complete |
| Sleep timer (smart) | SmartSleepTimer.kt | ✅ Complete |
| Shuffle + repeat | QueueShuffle.kt | ✅ Complete |
| Autoplay (radio continuation) | Autoplay.kt | ✅ Complete |
| Queue with drag reorder | PlayerQueue.kt + QueueCoordinator | ✅ Complete |
| Song versions (audio↔video swap) | VersionAudioAligner.kt | ✅ Complete |
| Landscape split-view | LandscapePlayer.kt | ✅ Complete |
| Like / Dislike | PlaybackService + PlayerControls | ✅ Complete |
| Share song card | SongShareSheet.kt | ✅ Complete |
| Download from player | PlaybackService | ✅ Complete |
| Quality upgrade in-queue | QualityUpgrade.kt | ✅ Complete |
| Nerd stats overlay | NerdStats.kt | ✅ Complete |
| PiP (optional) | PlaybackService | ✅ Complete |
| DSD audio support | DsdExtractor.kt | ✅ Complete |
| Android Auto | PlaybackService + Manifest | ✅ Partial (declared, not deeply tested) |
| Cast (Chromecast) | CastController.kt | ✅ Complete |
| Samsung Now Bar / Live Notifications | Manifest meta-data | ✅ Complete |

## User Flow
1. Tap any track/card → queued into QueueCoordinator → PlaybackService loads stream via SourceResolver → audio plays immediately with progressive caching
2. Mini player appears above nav bar → tap to expand full player
3. Full player: artwork, transport controls, like, volume slider, lyrics below or as side panel
4. Swipe artwork up → queue drawer
5. Long-press → track actions sheet

## Dependencies
- AndroidX Media3 1.11.0 (ExoPlayer, MediaSession, HLS, DASH, FFmpeg renderer)
- ONNX Runtime 1.28.0 (Automix beat analysis)
- Coil3 (artwork loading)
- OkHttp (stream fetching)
- Haze (blur surfaces)
- Rhino (YouTube JS deobfuscation)

## Bugs / Issues
- `PlaybackService.kt` is a 2000+ line file — extremely large, hard to maintain
- Android Auto integration is declared in manifest but not deeply exercised in code (partial)
- `VersionAudioAligner` does waveform alignment but requires a background decode per track pair — expensive on low-end devices

## Security
- Stream URLs are YouTube-signed and expire; no long-lived credentials in streams ✅
- DRM content not bypassed — only publicly available YouTube streams ✅

## Performance
- ONNX beat analysis runs in background (off by default) ✅
- Audio cache eviction via `DynamicLruCacheEvictor` ✅
- `reduceAnimation` mode skips mesh gradient redraws ✅
- Chunked range download (2MB chunks) beats YouTube throttling ✅

## Score: 9/10
One of the strongest modules. The DSP chain, gesture video, Automix, and version alignment are genuinely differentiated features. Only deduction: PlaybackService file size is a maintenance liability.
