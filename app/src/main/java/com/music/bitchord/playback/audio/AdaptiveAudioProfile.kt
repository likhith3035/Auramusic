package com.music.bitchord.playback.audio

import com.music.bitchord.playback.AudioRouting
import java.util.Locale

/**
 * User-facing sound tuning mode for AuraMusic's Adaptive Output DSP engine.
 * [AUTO] detects the connected output route (Car Bluetooth, TWS Earbuds, Wired/USB,
 * Phone Speaker) and selects the ideal acoustic profile automatically.
 */
enum class AdaptiveOutputOverride(
    val label: String,
    val subtitle: String,
) {
    AUTO("Auto (Per Device)", "Automatically optimizes for Car, Earbuds, Wired DAC, and Speaker"),
    CAR("Car Audio", "Tight sub-bass weight, clear vocals over road noise, HF clarity"),
    TWS_EARBUDS("TWS / Earbuds", "Codec-aware HF recovery, tight punch, natural headstage"),
    WIRED_STUDIO("Studio / Wired", "Clean reference clarity with subtle sub-bass warmth"),
    SPEAKER("Phone Speaker", "Crisp vocal clarity with low-end rattle protection"),
    OFF("Off (Bit-Perfect Bypass)", "Bypass all adaptive Float32 shaping"),
}

/** Named acoustic target resolved for the active output route. */
enum class ResolvedAdaptiveProfile(val displayName: String) {
    CAR("Car Bluetooth / Stereo"),
    TWS_EARBUDS("TWS / Bluetooth Earbuds"),
    WIRED_STUDIO("Wired / USB Studio"),
    SPEAKER("Phone Speaker"),
    BYPASS("Bit-Perfect Bypass"),
}

/** Multi-phone party stereo channel split mode applied cleanly inside Float32 DSP. */
enum class PartyChannelMode(val wireValue: String, val shortLabel: String) {
    STEREO("stereo", "Stereo"),
    LEFT_ONLY("left", "L-Ch"),
    RIGHT_ONLY("right", "R-Ch"),
    ;

    companion object {
        fun fromWire(raw: String?): PartyChannelMode = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "left" -> LEFT_ONLY
            "right" -> RIGHT_ONLY
            else -> STEREO
        }
    }
}

/** Remote party audio mix target applied cleanly without clobbering crossfader volume. */
data class PartyAudioMix(
    val volume: Float = 1f,
    val channelMode: PartyChannelMode = PartyChannelMode.STEREO,
    val rampMs: Int = 600,
) {
    val isNeutral: Boolean
        get() = kotlin.math.abs(volume - 1f) < 1e-4f && channelMode == PartyChannelMode.STEREO
}

/**
 * Immutable parameter bundle applied by [ClarityAndPunchProcessor].
 * [BYPASS] leaves every audio sample byte-for-byte untouched.
 */
data class AdaptiveDspParams(
    val profile: ResolvedAdaptiveProfile,
    val subBassDb: Float = 0f,
    val mudCutDb: Float = 0f,
    val presenceDb: Float = 0f,
    val hfClarityAmount: Float = 0f,
    val subHarmonicPunch: Float = 0f,
    val softLimiter: Boolean = false,
) {
    val isBypass: Boolean
        get() = profile == ResolvedAdaptiveProfile.BYPASS ||
            (subBassDb == 0f &&
                mudCutDb == 0f &&
                presenceDb == 0f &&
                hfClarityAmount == 0f &&
                subHarmonicPunch == 0f &&
                !softLimiter)

    companion object {
        val BYPASS = AdaptiveDspParams(profile = ResolvedAdaptiveProfile.BYPASS)
    }
}

/**
 * Pure classifier mapping the active Android audio route, device name, negotiated
 * Bluetooth codec, and Bit-Perfect state to the best Float32 [AdaptiveDspParams].
 */
object AdaptiveAudioClassifier {

    private val CAR_NAME_TOKENS = listOf(
        "car",
        "auto",
        "android auto",
        "carplay",
        "sync",
        "uconnect",
        "carlink",
        "mbux",
        "idrive",
        "infotainment",
        "honda",
        "hyundai",
        "maruti",
        "suzuki",
        "tata",
        "mahindra",
        "kia",
        "toyota",
        "nissan",
        "ford",
        "chevrolet",
        "chevy",
        "volkswagen",
        "skoda",
        "renault",
        "mg ",
        "bmw",
        "audi",
        "mercedes",
        "mazda",
        "subaru",
        "bt-car",
        "my car",
        "deckless",
        "pioneer",
        "kenwood",
        "alpine",
        "clarion",
        "blaupunkt",
    )

    fun resolve(
        enabled: Boolean,
        overrideMode: AdaptiveOutputOverride,
        routeKind: AudioRouting.Kind,
        deviceName: String?,
        bluetoothCodec: String?,
        isBitPerfectActive: Boolean,
    ): AdaptiveDspParams {
        if (!enabled || isBitPerfectActive || overrideMode == AdaptiveOutputOverride.OFF) {
            return AdaptiveDspParams.BYPASS
        }

        val resolvedKind = when (overrideMode) {
            AdaptiveOutputOverride.CAR -> ResolvedAdaptiveProfile.CAR
            AdaptiveOutputOverride.TWS_EARBUDS -> ResolvedAdaptiveProfile.TWS_EARBUDS
            AdaptiveOutputOverride.WIRED_STUDIO -> ResolvedAdaptiveProfile.WIRED_STUDIO
            AdaptiveOutputOverride.SPEAKER -> ResolvedAdaptiveProfile.SPEAKER
            AdaptiveOutputOverride.OFF -> ResolvedAdaptiveProfile.BYPASS
            AdaptiveOutputOverride.AUTO -> classifyRoute(routeKind, deviceName)
        }

        return paramsFor(resolvedKind, bluetoothCodec)
    }

    internal fun classifyRoute(
        routeKind: AudioRouting.Kind,
        deviceName: String?,
    ): ResolvedAdaptiveProfile = when (routeKind) {
        AudioRouting.Kind.BLUETOOTH -> {
            if (looksLikeCarDevice(deviceName)) {
                ResolvedAdaptiveProfile.CAR
            } else {
                ResolvedAdaptiveProfile.TWS_EARBUDS
            }
        }
        AudioRouting.Kind.USB, AudioRouting.Kind.WIRED -> ResolvedAdaptiveProfile.WIRED_STUDIO
        AudioRouting.Kind.HDMI -> ResolvedAdaptiveProfile.CAR
        AudioRouting.Kind.PHONE, AudioRouting.Kind.OTHER -> ResolvedAdaptiveProfile.SPEAKER
    }

    internal fun looksLikeCarDevice(deviceName: String?): Boolean {
        val lower = deviceName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (lower.isEmpty()) return false
        return CAR_NAME_TOKENS.any { token -> lower.contains(token) }
    }

    internal fun paramsFor(
        profile: ResolvedAdaptiveProfile,
        bluetoothCodec: String?,
    ): AdaptiveDspParams = when (profile) {
        ResolvedAdaptiveProfile.CAR -> AdaptiveDspParams(
            profile = ResolvedAdaptiveProfile.CAR,
            subBassDb = 3.6f,
            mudCutDb = -1.6f,
            presenceDb = 1.8f,
            hfClarityAmount = codecRecoveryBoost(bluetoothCodec, carMode = true),
            subHarmonicPunch = 0.24f,
            softLimiter = true,
        )
        ResolvedAdaptiveProfile.TWS_EARBUDS -> AdaptiveDspParams(
            profile = ResolvedAdaptiveProfile.TWS_EARBUDS,
            subBassDb = 2.4f,
            mudCutDb = -1.1f,
            presenceDb = 1.1f,
            hfClarityAmount = codecRecoveryBoost(bluetoothCodec, carMode = false),
            subHarmonicPunch = 0.16f,
            softLimiter = true,
        )
        ResolvedAdaptiveProfile.WIRED_STUDIO -> AdaptiveDspParams(
            profile = ResolvedAdaptiveProfile.WIRED_STUDIO,
            subBassDb = 1.1f,
            mudCutDb = -0.4f,
            presenceDb = 0.4f,
            hfClarityAmount = 0.08f,
            subHarmonicPunch = 0.05f,
            softLimiter = true,
        )
        ResolvedAdaptiveProfile.SPEAKER -> AdaptiveDspParams(
            profile = ResolvedAdaptiveProfile.SPEAKER,
            subBassDb = -1.5f,
            mudCutDb = -0.8f,
            presenceDb = 2.2f,
            hfClarityAmount = 0.14f,
            subHarmonicPunch = 0.08f,
            softLimiter = true,
        )
        ResolvedAdaptiveProfile.BYPASS -> AdaptiveDspParams.BYPASS
    }

    /**
     * Scales high-frequency harmonic clarity recovery based on the negotiated Bluetooth
     * codec so lossy SBC/AAC links regain sparkling air while high-res LDAC/LHDC stay pure.
     */
    private fun codecRecoveryBoost(codecName: String?, carMode: Boolean): Float {
        val codec = codecName?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val base = when {
            codec.contains("LDAC") || codec.contains("LHDC") || codec.contains("LOSSLESS") || codec.contains("UHQ") -> 0.10f
            codec.contains("APTX HD") -> 0.15f
            codec.contains("APTX") -> 0.20f
            codec.contains("AAC") || codec.contains("SBC") -> 0.26f
            else -> 0.22f
        }
        return if (carMode) (base + 0.05f).coerceAtMost(0.35f) else base
    }
}
