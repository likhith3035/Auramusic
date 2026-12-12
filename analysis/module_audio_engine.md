# Module: AUDIO ENGINE

## What It Does
Custom, multi-stage DSP audio pipeline running inside ExoPlayer. Handles bit-perfect USB DAC output, 10-band parametric EQ, loudness normalization, spatial audio (stereo widening), crossfade, 32-bit float processing, DSD decoding, and FFmpeg-based codec support.

## Files
- `app/playback/EqualizerProcessor.kt` — 10-band SVF parametric EQ with gliding
- `app/playback/LoudnessProcessor.kt` — Per-track loudness normalization
- `app/playback/SpatialAudioProcessor.kt` — Stereo widening + cross-feed
- `app/playback/CrossfadeController.kt` — Gapless + crossfade transitions
- `app/playback/TransitionFilterProcessor.kt` — Transition EQ filtering
- `app/playback/audio/DspChain.kt` — Chains all processors in order
- `app/playback/audio/PrecisionAudioSink.kt` — Custom AudioSink with 32-bit float
- `app/playback/audio/BitPerfectAudioSink.kt` — USB DAC bit-perfect output
- `app/playback/audio/BitPerfectOutput.kt` — USB DAC routing logic
- `app/playback/audio/BitPerfectPcm.kt` — PCM format negotiation
- `app/playback/audio/BitPerfectRoutingSink.kt` — Route selection
- `app/playback/audio/BitPerfectTransport.kt` — Transport layer for USB
- `app/playback/audio/usb/UsbDirectManager.kt` — libusb device management
- `app/playback/audio/usb/UsbDescriptors.kt` — USB audio descriptor parsing
- `app/playback/audio/usb/UsbDirectDevices.kt` — Device enumeration
- `app/playback/audio/usb/UsbDirectTransport.kt` — Oboe-based transport
- `app/playback/audio/FloatAudioProcessor.kt` — PCM16→Float32 conversion
- `app/playback/audio/AAudioEvaluation.kt` — AAudio vs AudioTrack selection
- `app/playback/dsd/DsdExtractor.kt` — DSD format extraction
- `app/playback/dsd/DsdFormat.kt` — DSD format definitions
- `app/playback/dsd/DsdDecoders.kt` — DSD decoding
- `app/playback/smart/TrackAnalyzer.kt` — ONNX beat/energy analysis
- `app/playback/smart/VersionAudioAligner.kt` — Waveform alignment
- `app/ui/screens/EqualizerScreen.kt` — EQ UI (tone pad + 7-band sliders)

## Features

| Feature | Status |
|---|---|
| 10-band parametric EQ (SVF, gliding) | ✅ Complete — real DSP, not Android system EQ |
| Tone pad (tilt/contour) mode | ✅ Complete |
| EQ presets (Flat, Bass Boost, etc.) | ✅ Complete |
| Left/right balance | ✅ Complete |
| Loudness normalization (YouTube LN values) | ✅ Complete |
| Skip normalization on speaker | ✅ Complete |
| Spatial audio (stereo widening + cross-feed) | ✅ Complete |
| 32-bit float PCM mode | ✅ Complete |
| Bit-perfect USB DAC output (libusb + Oboe) | ✅ Complete (native code) |
| Up to 192 kHz / 24-bit | ✅ Complete |
| DSD audio playback | ✅ Complete |
| FFmpeg decoder (ALAC, AC-4, Dolby Atmos, TrueHD, DTS) | ✅ Complete (vendored .so) |
| Dolby Atmos toggle | ✅ Complete |
| Gapless playback | ✅ Complete |
| Crossfade 0–12s | ✅ Complete |
| Smart Automix (ONNX BeatThis! model) | ✅ Complete (opt-in) |
| Skip silence | ✅ Complete |
| Playback speed (0.25x–3.0x) | ✅ Complete |
| Hold fast-forward / hold rewind | ✅ Complete |
| Bluetooth audio tracking | ✅ Complete |
| Cast audio sink | ✅ Complete |
| Audio pipeline info dialog (nerd stats) | ✅ Complete |

## Critical Note — Neural DJ BPM Analysis
`AuraNeuralDjEngine.kt` computes BPM/key from `(song.title + artist).hashCode()` — a deterministic hash. This is a **mock**, not real audio analysis. The UI shows fake BPM numbers. ONNX Runtime is present for the Automix beat model (TrackAnalyzer.kt uses it), but the Neural DJ display is purely cosmetic.

## Critical Note — Karaoke Stem Separation
`AuraStemEngine.kt` manages vocal/instrumental fader state only. It does NOT feed into the DSP chain. Moving the faders changes `stemState` but nothing intercepts that state in the audio pipeline. The karaoke faders are **UI-only placeholders**.

## Bugs
- No feedback when USB DAC device is incompatible — silent fallback
- Spatial audio + EQ stack order is fixed; advanced users cannot reorder processors

## Performance
- EQ uses per-band active-slot optimization (skips flat bands) ✅
- Coefficient gliding prevents audible clicks on preset changes ✅
- ONNX analysis runs async, results cached ✅

## Score: 9/10 for real features, 4/10 for Neural DJ BPM and Karaoke stems (they are UI mocks)
Overall audio engine score: **8/10** — genuinely exceptional for a free app.
