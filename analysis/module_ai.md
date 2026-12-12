# Module: AI SUITE (Aura AI)

## What It Does
A suite of AI-powered features branded "Aura": conversational chat, song recognition (Shazam-like), karaoke stem separation, Neural DJ harmonic mixing, behavior analytics, and an offline fallback engine. Gated behind a secret unlock phrase.

## Files (all in `shared/src/.../data/ai/` and `sharedUi/.../ui/ai/`)
- `AuraAiService.kt` — Main AI message dispatch (Gemini/Grok/Groq with fallback)
- `AuraAiConfig.kt` — API key constants/config
- `AuraAccessGate.kt` — Secret unlock phrase gate
- `AuraBehaviorEngine.kt` — Local listening habit analysis → user profile
- `AuraBehaviorModels.kt` — Behavior profile data models
- `AuraChatModels.kt` — Chat message models, personas, action refs
- `AuraOfflineEngine.kt` — 100% local hardcoded fallback responses
- `AuraRadarService.kt` — Song identification (Whisper → YTMusic search)
- `AuraRadarModels.kt` — Radar state machine, candidates, failure reasons
- `AuraStemEngine.kt` — Stem fader state (UI-only, not wired to DSP)
- `AuraStemModels.kt` — Stem state data models
- `AuraNeuralDjEngine.kt` — BPM/key from title hash (mock, not real audio)
- `CamelotWheel.kt` — Harmonic key compatibility
- `AuraSongTagParser.kt` — Parses `[SONG: Title | Artist]` tags from AI responses
- `AuraChatScreen.kt` — Chat UI
- `AuraRadarOverlay.kt` — Radar/song recognition UI
- `AuraKaraokeSheet.kt` — Stem separator UI
- `AuraNeuralDjSheet.kt` — Neural DJ UI
- `AuraOrbIcon.kt` — Animated orb icon
- `AuraChatBubble.kt` — Chat message bubble (supports song cards, action chips)
- `AuraChatMiniPlayer.kt` — Mini player inside chat
- `AuraOfflineScreen.kt` — Offline fallback screen

## Features

| Feature | Status | Notes |
|---|---|---|
| AI unlock gate | ✅ Complete | Secret phrase "auramusic by likhith" in Settings search |
| AI Chat (Gemini/Grok/Groq) | ✅ Complete | 3 personas: Companion, Roaster, Musicologist |
| AI Chat offline fallback | ✅ Complete | AuraOfflineEngine with hardcoded responses |
| Behavior analytics (listening profile) | ✅ Complete | Fully local, no network |
| Song recognition — tap to listen (8s) | ✅ Complete | Whisper → YTMusic search |
| Song recognition — lyric search | ✅ Complete | Groq LLM + YTMusic |
| Song recognition — 12s retry | ✅ Complete | Increases duration on retry |
| Song recognition — transcript shown to user | ✅ Complete | Live feedback |
| Song recognition — auto-prefill lyric tab | ✅ Complete | On ambient failure |
| Neural DJ BPM & key display | ⚠️ Partial/Mock | BPM computed from title.hashCode() — fake numbers |
| Karaoke faders (vocal/instrumental) | ⚠️ Partial/Mock | UI faders exist, NOT wired to audio DSP |
| Pitch shift (±6 semitones) | ⚠️ Partial/Mock | State stored, not applied to audio |
| Smart song card generation (AI → playable) | ✅ Complete | AuraSongTagParser |
| Action chips (open EQ, Party, Sleep Timer) | ✅ Complete | Deep-links into app features |
| Persona switching | ✅ Complete | Companion / Roaster / Musicologist / Night DJ |
| Chat history persistence | ❌ Missing | In-memory only; lost on close |
| Aura Radar confidence scoring | ⚠️ Partial | Heuristic (title match), not real acoustic fingerprint |

## User Flow
1. Type "auramusicbylikhith" in Settings search → Aura AI unlocked
2. Tap Aura orb in top bar → AuraChatScreen opens
3. Send prompt → Gemini/Grok/Groq API → response with optional song cards
4. Tap mic icon in chat → AuraRadarOverlay → tap button → 8s recording → Whisper transcription → YTMusic match
5. Tap GraphicEq icon → Radar opens directly

## AI API Architecture
- **Primary:** Google Gemini API (user-supplied API key)
- **Fallback 1:** xAI Grok (user-supplied API key)
- **Fallback 2:** Groq (hardcoded keys in AuraAiConfig) for Whisper transcription + LLaMA song ID
- **Fallback 3:** AuraOfflineEngine (fully local)

## Security Risks
- **CRITICAL:** Groq API keys are hardcoded in `AuraAiConfig.kt` — if the APK is decompiled (trivial for a released APK), keys are exposed. Anyone with the keys can drain the quota. Keys should be proxied through a backend.
- User-entered Gemini/Grok keys stored in SharedPreferences — readable if device is rooted.
- AI unlock is security-by-obscurity; phrase is in the APK binary.

## Bugs
- Neural DJ shows fake BPM/key — users who know music will immediately notice.
- Karaoke faders do nothing to the actual audio — worst-case scenario is users feeling deceived.
- Chat history is wiped on every close.

## Score: 7/10
Chat, Radar, and behavior engine are real and working. Neural DJ and Karaoke are UI-only placeholders, which significantly hurts trust if users discover this. API key security needs immediate attention.
