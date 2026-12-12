# Module: SETTINGS & UI/UX

## What It Does
60+ configurable settings across audio, appearance, library, lyrics, integrations, performance, and AI. Modern glassmorphic UI built on Compose with SF Pro Display typography, Apple Music-inspired design language, and optional Nothing OS mode.

## Settings Count: 60+
Key groups: Audio/Playback (20), Appearance (15), Library/Behavior (10), Lyrics (8), Sleep Timer (3), Listen Together (2), Notifications (3), Performance (3), AI (3), Sources (N).

## UI Features

| Feature | Status |
|---|---|
| SF Pro Display font throughout | ✅ Complete |
| Dark / Light / System theme | ✅ Complete |
| Nothing OS mode (AMOLED + red + dot-matrix) | ✅ Complete |
| 6 app icon variants (Default + 5 Liquid Glass) | ✅ Complete |
| Frosted glass nav bar (Haze, Android 12+) | ✅ Complete |
| Liquid Glass mode | ✅ Complete |
| Animated mesh gradient player backdrop | ✅ Complete |
| Full-bleed album art | ✅ Complete |
| iOS-style overscroll, menus, switches | ✅ Complete |
| Squircle shapes throughout | ✅ Complete |
| 120 Hz optimized animations | ✅ Complete |
| Reduce animation mode | ✅ Complete |
| Reduce dynamic blur mode | ✅ Complete |
| Splash screen (cinematic, 1.75s) | ✅ Complete |
| What's New dialog | ✅ Complete |
| Feature highlights strip on home | ✅ Complete |
| App language picker | ✅ Complete |

## Onboarding
- Flag `onboardingCompleted` exists but **no actual walkthrough UI found** — flag defaults to `true` for existing users. New installs see: Splash → (optional) What's New dialog → Home.
- `AuraOnboardingScreen.kt` exists — but it appears to be a placeholder/stub.

## Code Quality Notes
- `MainActivity.kt` is **~5000+ lines** with 50+ boolean state variables — urgent refactor needed
- Settings are well-documented inline with Kdoc comments per setting ✅
- `AppSettings` is a singleton with `MutableStateFlow` — no room DB, no ViewModel per screen

## Score: 8/10 for settings richness; 6/10 for code organization (MainActivity size).
