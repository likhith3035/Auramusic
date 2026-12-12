# Module: LISTEN TOGETHER (Party)

## What It Does
Real-time synchronized listening party for up to 5 devices over WebSocket. The host controls playback; guests follow in sync to the millisecond. Includes real-time chat, jukebox song requests, soundbites, reactions, and an invite link system.

## Files
### Client (Android)
- `app/data/listentogether/ListenTogether.kt` — Party state singleton, WebSocket client
- `shared/commonMain/data/listentogether/ServerClock.kt` — Ping/pong clock sync
- `shared/commonMain/data/listentogether/PartyModels.kt` — Party state data models
- `shared/commonMain/data/listentogether/JamInvite.kt` — Invite link model
- `app/data/listentogether/JamInviteLink.kt` — Android deep-link handler
- `app/playback/PartySync.kt` — Playback binding inside PlaybackService
- `app/playback/PartyPersonalQueueStash.kt` — Save/restore user's personal queue
- `app/ui/screens/ListenTogetherScreen.kt` — Party management screen
- `app/ui/screens/ListenTogetherSheets.kt` — Sub-sheets
- `app/ui/screens/PartyChatSheet.kt` — Real-time chat + jukebox
- `app/ui/screens/ListenTogetherMembersSheet.kt` — Member list
- `app/ui/screens/PartyRecapDialog.kt` — Party recap on leave
- `app/ui/screens/PartySoundbiteSheet.kt` — Audio soundbites
- `app/ui/screens/PartySoundstageSheet.kt` — Soundstage (spatial audio in party)
- `app/ui/screens/PartyServerEditor.kt` — Custom server configuration
- `app/ui/components/FloatingPartyPill.kt` — Persistent party indicator

### Backend (Go)
- `backend/main.go` — HTTP + WebSocket server
- `backend/party/` — Party store (create/join/leave/state)
- `backend/hub/` — WebSocket message routing
- `backend/clock/` — Server clock for sync anchor
- `backend/codes/` — Party code generation
- `backend/presence/` — Active-party presence tracking
- `backend/protocol/` — Wire protocol definitions

## Features

| Feature | Status |
|---|---|
| Create party (get 6-char code) | ✅ Complete |
| Join party by code | ✅ Complete |
| Deep-link invite (auramusic://jam/CODE) | ✅ Complete |
| QR code invite | ✅ Complete |
| Real-time playback sync (ms precision) | ✅ Complete |
| Clock offset measurement (ping/pong) | ✅ Complete |
| Drift correction (seek when off by >DRIFT_LIMIT) | ✅ Complete |
| Audio focus loss isolation (call doesn't pause party) | ✅ Complete |
| Personal queue stash/restore | ✅ Complete |
| Real-time chat | ✅ Complete |
| Song requests / jukebox voting | ✅ Complete |
| Image sharing in chat | ✅ Complete |
| Reply threading in chat | ✅ Complete |
| Emoji reactions | ✅ Complete |
| Host pin/delete messages | ✅ Complete |
| Soundbite audio clips | ✅ Complete |
| Member list | ✅ Complete |
| Party recap on leave | ✅ Complete |
| Self-hosted server option | ✅ Complete |
| Rate limiting (create/join) | ✅ Complete (Go backend) |
| Up to 5 members | ✅ Complete |

## Known Issue (from code comment)
`ListenTogetherScreen.kt` says: *"A deliberately plain screen — the designed one comes later."* The screen UI is functional but visually minimal compared to the rest of the app. The backend sync engine (PartySync.kt) is fully implemented; only the screen's visual design is unfinished.

## Backend Concern
- Default server: `https://auramusic-kjov.onrender.com` — **Render free tier sleeps after 15 minutes of inactivity**. First join after cold period: ~30 second wait.
- Single Go server instance — no horizontal scaling, no persistence (in-memory party store).
- Party state is lost on server restart.
- No authentication — any user can join any party if they have the code.

## Score: 8/10
The sync engine and backend protocol are genuinely well-engineered. The UI screen being visually minimal and the Render cold-start latency are the main weaknesses.
