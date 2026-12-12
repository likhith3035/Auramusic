# Module: LYRICS

## What It Does
Multi-provider synced lyrics system with word-level karaoke sync, blur effects, real-time translation, Asian script Romanization, and lyrics sharing. Fetches from multiple databases simultaneously and ranks by quality.

## Files
- `shared/jvmSharedMain/LyricsRepository.kt` — Multi-provider parallel fetch with priority ranking
- `shared/jvmSharedMain/LyricsSource.kt` — Source enum (LrcLib, Musixmatch, YouTube, etc.)
- `shared/jvmSharedMain/LrcLib.kt` — LrcLib provider
- `shared/jvmSharedMain/Musixmatch.kt` — Musixmatch provider
- `shared/jvmSharedMain/YouTubeLyrics.kt` — YouTube timed text lyrics
- `shared/jvmSharedMain/BetterLyrics.kt` — BetterLyrics provider
- `shared/jvmSharedMain/BiniLyrics.kt` — BiniLyrics provider
- `shared/jvmSharedMain/LyricsPlus.kt` — LyricsPlus provider
- `shared/jvmSharedMain/PaxSenix.kt` — PaxSenix provider (requires user API key)
- `shared/jvmSharedMain/KuGou.kt` — KuGou (Chinese lyrics)
- `shared/jvmSharedMain/Genius.kt` — Genius lyrics
- `shared/jvmSharedMain/SimpMusicLyrics.kt` — SimpMusic provider
- `shared/jvmSharedMain/Megalobiz.kt` — Megalobiz provider
- `shared/jvmSharedMain/LrcRed.kt` — LrcRed provider
- `shared/jvmSharedMain/EnhancedLrc.kt` — Enhanced LRC parser (word-level)
- `shared/jvmSharedMain/LyricLine.kt` — Line/word data models
- `shared/jvmSharedMain/SyllableRuns.kt` — Word timing segmentation
- `shared/jvmSharedMain/LyricsTranslation.kt` — Real-time translation
- `shared/jvmSharedMain/LyricAlignments.kt` — Timing alignment utilities
- `shared/jvmSharedMain/LyricClock.kt` — Smoothed position clock
- `shared/jvmSharedMain/CachedLyrics.kt` — Lyrics caching
- `shared/jvmSharedMain/LyricsQuery.kt` — Search query normalization
- `shared/jvmSharedMain/TtmlLyrics.kt` — TTML format parser
- `app/.../EmbeddedLyrics.kt` — Read lyrics from downloaded file tags
- `sharedUi/player/PlayerLyrics.kt` — Lyrics composable (blur, word-sync, scroll)
- `sharedUi/player/LyricClock.kt` — Frame-accurate position smoothing
- `sharedUi/player/LyricsControlsGesture.kt` — Swipe-to-dismiss gesture
- `sharedUi/player/LyricsOffsetSheet.kt` — ±500ms offset adjustment
- `sharedUi/player/LyricsShare.kt` — Screenshot + share lyric card

## Features

| Feature | Status |
|---|---|
| Synced lyrics (line-level) | ✅ Complete |
| Synced lyrics (word/syllable-level) | ✅ Complete |
| Blur effect on non-focused lines | ✅ Complete |
| Real-time translation (any language) | ✅ Complete |
| Japanese Romaji transliteration | ✅ Complete |
| Korean Romanization | ✅ Complete |
| Chinese Pinyin | ✅ Complete |
| Multi-provider fallback | ✅ Complete (12+ providers) |
| Priority syllable sync (wait for best) | ✅ Complete |
| ±500ms offset adjustment | ✅ Complete |
| Lyrics embedded in downloads | ✅ Complete |
| Lyrics sharing (image card) | ✅ Complete |
| Provider picker + priority reorder | ✅ Complete |
| PaxSenix provider (user API key) | ✅ Complete |
| Offline lyrics (from download tags) | ✅ Complete |
| Auto-scroll with active line | ✅ Complete |

## Providers (12+)
LrcLib, Musixmatch, YouTube Timed Text, BetterLyrics, BiniLyrics, LyricsPlus, PaxSenix, KuGou, Genius, SimpMusic, Megalobiz, LrcRed, Unison (desktop)

## Performance
- All providers fetched in parallel, highest priority wins
- `LyricClock` smooths ExoPlayer position readings to prevent word backward-jumps on main thread stalls
- Lyrics cached after first fetch

## Bugs
- Musixmatch may require additional auth in some regions
- PaxSenix requires user to supply their own API key (undiscoverable if user doesn't know to get one)

## Score: 10/10
The best lyrics module in any free music player. 12 providers, word-level sync, blur, translation, Romanization — this rivals or beats Spotify's lyrics feature.
