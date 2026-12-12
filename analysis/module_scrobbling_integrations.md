# Module: SCROBBLING & INTEGRATIONS

## What It Does
Scrobbles listening history to Last.fm and ListenBrainz. Shows Discord Rich Presence with live track info. Tracks new releases from followed artists and sends notifications.

## Files
- `app/data/scrobbling/ScrobbleManager.kt` — Scrobble timing logic (% based)
- `app/data/scrobbling/LastFM.kt` — Last.fm API client
- `app/data/scrobbling/ListenBrainzManager.kt` — ListenBrainz API client
- `app/data/discord/DiscordRPC.kt` — Discord gateway client
- `app/data/discord/DiscordWebSocket.kt` — Discord WebSocket connection
- `app/data/newrelease/NewReleaseWorker.kt` — WorkManager background checker
- `app/data/newrelease/NewReleaseNotificationHelper.kt` — Notification dispatch
- `app/ui/screens/AccountAndScrobblingScreen.kt` — Account settings UI
- `app/ui/screens/DiscordScreen.kt` — Discord setup UI

## Features

| Feature | Status |
|---|---|
| Last.fm scrobbling | ✅ Complete |
| Last.fm Now Playing updates | ✅ Complete |
| Libre.fm scrobbling (via Last.fm API) | ✅ Complete |
| ListenBrainz scrobbling | ✅ Complete |
| Discord Rich Presence (live track + progress) | ✅ Complete |
| Scrobble minimum duration setting | ✅ Complete |
| Scrobble delay (% or fixed seconds) | ✅ Complete |
| Primary artist only option | ✅ Complete |
| New release alerts (12h WorkManager) | ✅ Complete |
| New release notification | ✅ Complete |

## Score: 9/10
More integrations than most free players. Last.fm + ListenBrainz + Discord is the full audiophile integration stack.
