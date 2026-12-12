# Module: REPLAY (Wrapped)

## What It Does
Spotify Wrapped-equivalent personal listening recap. Fully on-device using local listening logs. Shows top songs, artists, albums, genres, total minutes, and member-since date. Shareable story cards with app branding.

## Files
- `app/ui/replay/ReplayScreen.kt` — Main replay page (charts + cards)
- `app/ui/replay/ReplayModel.kt` — Data loading, period selection, state
- `app/ui/replay/ReplayStories.kt` — Instagram-style story cards
- `app/ui/replay/ReplayShareSheet.kt` — Share to Instagram/WhatsApp/etc.
- `sharedUi/replay/ReplayCard.kt` — Individual stat card
- `app/ui/replay/ReplayPoster.kt` — Poster generation for sharing
- `app/data/stats/ListeningStats.kt` — On-device listening log aggregation
- `app/data/stats/ArtistFacts.kt` — Artist metadata enrichment

## Features

| Feature | Status |
|---|---|
| Top songs chart | ✅ Complete |
| Top artists chart | ✅ Complete |
| Top albums chart | ✅ Complete |
| Top genres chart | ✅ Complete (opt-in, requires network) |
| Total listening minutes | ✅ Complete |
| Period selector (Week/Month/Year/All Time) | ✅ Complete |
| Artwork mesh backdrop (from #1 song) | ✅ Complete |
| Story cards (Instagram-style) | ✅ Complete |
| Share story cards | ✅ Complete |
| Share to WhatsApp/Instagram/Telegram | ✅ Complete |
| Member since (first listening date) | ✅ Complete |
| Play your Replay (auto-queue top songs) | ✅ Complete |
| Local-only (no cloud needed) | ✅ Complete |
| Backup/restore listening stats | ✅ Complete |

## Limitation
- Data is **local only** — reinstalling wipes Replay history. No cloud backup path for stats (there is a manual export but users rarely use it).
- Genre detection requires a network lookup per artist — slightly slower on first open.

## Score: 9/10
One of the best differentiators in the free music app market. Fully local privacy-respecting Wrapped is a compelling feature. Only gap is no cloud backup for stats.
