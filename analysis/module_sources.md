# Module: AUDIO SOURCES

## What It Does
Multi-source audio resolution system. Resolves a track to the best available stream from YouTube Music, JioSaavn, addon servers, SMB shares, WebDAV shares, and local disk. Handles quality negotiation, source priority, fallback, and stream substitution mid-playback.

## Files
- `app/data/sources/SourceResolver.kt` — Quality ceiling, source ordering, fallback
- `app/data/sources/SourceRegistry.kt` — Active source list management
- `app/data/sources/MusicSource.kt` — Source interface
- `app/data/sources/ModuleSource.kt` — Plugin/module source (InnerTubeX modules)
- `app/data/sources/AddonSource.kt` — HTTP addon source (self-hosted)
- `app/data/sources/JioSaavnSource.kt` — JioSaavn audio integration
- `app/data/sources/YouTubeSource.kt` — YouTube stream resolution
- `app/data/sources/LocalAudioSource.kt` — On-device file playback
- `app/data/sources/TrackMatcher.kt` — Cross-source track identity matching
- `shared/jvmSharedMain/StreamResolver.kt` — Low-level YouTube stream extraction
- `shared/jvmSharedMain/InnerTubeXResolver.kt` — InnerTubeX stream resolution
- `app/data/smb/SmbRepository.kt` + `SmbClient.kt` etc. — SMB2/3 share browser
- `app/data/webdav/WebDavRepository.kt` etc. — WebDAV share browser
- `app/data/jiosaavn/JioSaavnService.kt` — JioSaavn API client
- `app/data/sources/SourcesScreen.kt` — UI for managing sources

## Features

| Feature | Status |
|---|---|
| YouTube Music (default, free) | ✅ Complete |
| JioSaavn (320kbps AAC) | ✅ Complete |
| InnerTubeX module sources | ✅ Complete |
| Self-hosted addon sources (HTTP) | ✅ Complete |
| SMB2/3 file share browsing | ✅ Complete |
| WebDAV file share browsing | ✅ Complete |
| Local music (MediaStore) | ✅ Complete |
| Quality negotiation (Lossless/High/Medium/Low) | ✅ Complete |
| Per-connection quality ceiling (WiFi vs Cellular) | ✅ Complete |
| Source priority ordering | ✅ Complete |
| Mid-playback source upgrade | ✅ Complete |
| Stream substitution without playback interruption | ✅ Complete (QualityUpgrade) |
| Track matching across sources | ✅ Complete (TrackMatcher) |
| PoToken support (YouTube anti-bot) | ✅ Complete (PoTokenGenerator/WebView) |
| NewPipe signature deobfuscation | ✅ Complete (v0.26.3 pinned) |

## Critical Dependency Risk
- **NewPipe pinned to v0.26.3** (not v0.26.4 — which breaks cipher parsing). YouTube regularly updates its player JS, and any future player update could break the existing NewPipe version. This requires active monitoring and fast updates — a known fragility of all unofficial YouTube clients.
- **PoToken / bot detection:** YouTube increasingly enforces this. `PoTokenWebView.kt` generates PoTokens via WebView. If YouTube tightens enforcement, streams could fail entirely.
- **InnerTubeX dependency** on JitPack — if the JitPack artifact becomes unavailable, the build breaks.

## Security
- Stream URLs signed by YouTube, expire after use ✅
- Addon server URLs user-supplied — no validation beyond HTTP connection ⚠️
- SMB credentials stored in AuthStore (EncryptedSharedPreferences) ✅
- WebDAV credentials encrypted ✅

## Score: 9/10
Multi-source architecture is a genuine advantage over single-source players. The only risk is upstream YouTube breakage, which is structural and unavoidable for unofficial clients.
