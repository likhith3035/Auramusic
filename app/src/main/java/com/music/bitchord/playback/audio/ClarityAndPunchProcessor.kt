package com.music.bitchord.playback.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Pure Float32 mastering processor running inside [DspChain].
 *
 * Designed specifically to make real-world Bluetooth (Car stereos, TWS earbuds),
 * wired headphones, and phone speakers sound noticeably punchier, clearer, and
 * more open than standard OS-mixed streaming apps:
 *
 * 1. **Low-End Weight + Mud Cleanup**: Clean low-frequency contour (`~70 Hz`) paired
 *    with a gentle `~260 Hz` mud scoop so bass hits deeper without clouding vocals.
 * 2. **Tactile Sub-Harmonic Punch (`< 95 Hz`)**: Smooth odd/even harmonic saturation
 *    strictly on the isolated sub-bass band so compact TWS & car door speakers project
 *    tight low-end energy without clipping.
 * 3. **Vocal Presence (`~2.8 kHz`)**: Keeps lead vocals crisp above car road noise or
 *    small speakers.
 * 4. **HF Harmonic Clarity Exciter (`> 6.5 kHz`)**: Restores cymbals, room air, and
 *    micro-detail attenuated by SBC/AAC Bluetooth and lossy audio streams.
 * 5. **Soft-Knee Analog Safety Limiter**: Prevents harsh digital clipping while
 *    preserving full Float32 dynamic headroom.
 *
 * Self-bypasses cleanly in O(1) before reading a single sample when [AdaptiveDspParams.isBypass]
 * is true and smoothly glides down when disabled.
 */
class ClarityAndPunchProcessor : FloatAudioProcessor {

    @Volatile
    private var target: AdaptiveDspParams = AdaptiveDspParams.BYPASS

    @Volatile
    private var partyMixTarget: PartyAudioMix = PartyAudioMix()

    private var sampleRate: Int = 0
    private var channelCount: Int = 0

    // Smoothed live gains
    private var curSubGain: Float = 1f
    private var curMudGain: Float = 1f
    private var curPresGain: Float = 1f
    private var curHfClarity: Float = 0f
    private var curSubPunch: Float = 0f
    private var curPartyVolume: Float = 1f

    // Filter coefficients
    private var subLpAlpha: Float = 0f
    private var mudLpAlpha: Float = 0f
    private var mudHpAlpha: Float = 0f
    private var presLpAlpha: Float = 0f
    private var presHpAlpha: Float = 0f
    private var hfHpAlpha: Float = 0f
    private var glideCoef: Float = 0.01f
    private var partyGlideCoef: Float = 0.005f

    // Per-channel filter states (max 8 channels; dynamically sized on configure)
    private var subLpState = FloatArray(0)
    private var mudLpState = FloatArray(0)
    private var mudHpPrevIn = FloatArray(0)
    private var mudHpState = FloatArray(0)
    private var presLpState = FloatArray(0)
    private var presHpPrevIn = FloatArray(0)
    private var presHpState = FloatArray(0)
    private var hfHpPrevIn = FloatArray(0)
    private var hfHpState = FloatArray(0)

    val currentParams: AdaptiveDspParams
        get() = target

    val isActive: Boolean
        get() = !target.isBypass

    fun setParams(params: AdaptiveDspParams) {
        target = params
    }

    fun setPartyMix(mix: PartyAudioMix) {
        val clamped = mix.copy(
            volume = mix.volume.coerceIn(0f, 1f),
            rampMs = mix.rampMs.coerceIn(20, 4000),
        )
        partyMixTarget = clamped
        if (sampleRate > 0) {
            partyGlideCoef = partyGlideFor(clamped.rampMs, sampleRate)
        }
    }

    override fun configure(sampleRate: Int, channelCount: Int) {
        this.sampleRate = sampleRate
        this.channelCount = channelCount
        if (sampleRate > 0 && channelCount > 0) {
            subLpAlpha = onePoleLowpassAlpha(75f, sampleRate)
            mudLpAlpha = onePoleLowpassAlpha(360f, sampleRate)
            mudHpAlpha = onePoleHighpassAlpha(180f, sampleRate)
            presLpAlpha = onePoleLowpassAlpha(4200f, sampleRate)
            presHpAlpha = onePoleHighpassAlpha(1900f, sampleRate)
            hfHpAlpha = onePoleHighpassAlpha(6200f, sampleRate)
            glideCoef = (1f - exp(-1f / (0.045f * sampleRate))).coerceIn(0.0001f, 1f)
            partyGlideCoef = partyGlideFor(partyMixTarget.rampMs, sampleRate)
        }
        allocateStates(channelCount)
        resetFilterStates()
    }

    override fun process(block: AudioBlock) {
        val frames = block.frameCount
        val channels = block.channelCount
        if (frames == 0 || channels <= 0) return

        val params = target
        val party = partyMixTarget
        val targetPartyVol = party.volume.coerceIn(0f, 1f)
        val wantBypass = params.isBypass
        val nearlyIdle = abs(curSubGain - 1f) < EPS &&
            abs(curMudGain - 1f) < EPS &&
            abs(curPresGain - 1f) < EPS &&
            curHfClarity < EPS &&
            curSubPunch < EPS
        val partyIdle = abs(targetPartyVol - 1f) < EPS &&
            abs(curPartyVolume - 1f) < EPS &&
            party.channelMode == PartyChannelMode.STEREO

        if (wantBypass && nearlyIdle && partyIdle) {
            return
        }

        val samples = block.samples
        val pg = partyGlideCoef

        if (wantBypass && nearlyIdle) {
            var idx = 0
            for (f in 0 until frames) {
                curPartyVolume += pg * (targetPartyVol - curPartyVolume)
                val pv = curPartyVolume
                for (ch in 0 until channels) {
                    val muteChannel = (channels >= 2) && (
                        (party.channelMode == PartyChannelMode.LEFT_ONLY && ch % 2 == 1) ||
                            (party.channelMode == PartyChannelMode.RIGHT_ONLY && ch % 2 == 0)
                        )
                    samples[idx] = if (muteChannel) 0f else samples[idx] * pv
                    idx++
                }
            }
            return
        }

        if (channels != subLpState.size) {
            configure(if (sampleRate > 0) sampleRate else 48000, channels)
        }

        val targetSubGain = if (wantBypass) 1f else dbToLinear(params.subBassDb)
        val targetMudGain = if (wantBypass) 1f else dbToLinear(params.mudCutDb)
        val targetPresGain = if (wantBypass) 1f else dbToLinear(params.presenceDb)
        val targetHfClarity = if (wantBypass) 0f else params.hfClarityAmount.coerceIn(0f, 0.5f)
        val targetSubPunch = if (wantBypass) 0f else params.subHarmonicPunch.coerceIn(0f, 0.5f)
        val useLimiter = !wantBypass && params.softLimiter

        val g = glideCoef

        var idx = 0
        for (f in 0 until frames) {
            curSubGain += g * (targetSubGain - curSubGain)
            curMudGain += g * (targetMudGain - curMudGain)
            curPresGain += g * (targetPresGain - curPresGain)
            curHfClarity += g * (targetHfClarity - curHfClarity)
            curSubPunch += g * (targetSubPunch - curSubPunch)
            curPartyVolume += pg * (targetPartyVol - curPartyVolume)
            val pv = curPartyVolume

            val subDelta = curSubGain - 1f
            val mudDelta = curMudGain - 1f
            val presDelta = curPresGain - 1f

            for (ch in 0 until channels) {
                val x = samples[idx]

                // 1. Sub-bass band (< 75 Hz) + warm sub-harmonic punch
                val sub = subLpState[ch] + subLpAlpha * (x - subLpState[ch])
                subLpState[ch] = sub
                val punch = if (curSubPunch > EPS) {
                    val driven = sub * (1f + curSubPunch * 1.8f)
                    val saturated = tanh(driven.toDouble()).toFloat()
                    (saturated - sub) * (curSubPunch * 0.75f)
                } else {
                    0f
                }

                // 2. Low-mid mud band (~180..360 Hz)
                val mudHp = mudHpAlpha * (mudHpState[ch] + x - mudHpPrevIn[ch])
                mudHpPrevIn[ch] = x
                mudHpState[ch] = mudHp
                val mudBand = mudLpState[ch] + mudLpAlpha * (mudHp - mudLpState[ch])
                mudLpState[ch] = mudBand

                // 3. Vocal presence band (~1.9..4.2 kHz)
                val presHp = presHpAlpha * (presHpState[ch] + x - presHpPrevIn[ch])
                presHpPrevIn[ch] = x
                presHpState[ch] = presHp
                val presBand = presLpState[ch] + presLpAlpha * (presHp - presLpState[ch])
                presLpState[ch] = presBand

                // 4. High-frequency harmonic clarity exciter (> 6.2 kHz)
                val hf = hfHpAlpha * (hfHpState[ch] + x - hfHpPrevIn[ch])
                hfHpPrevIn[ch] = x
                hfHpState[ch] = hf
                val hfAir = if (curHfClarity > EPS) {
                    val env = abs(hf)
                    if (env > 0.0005f) {
                        val exc = tanh((hf * 2.4f).toDouble()).toFloat() - hf * 0.45f
                        exc * (curHfClarity * 0.48f)
                    } else {
                        0f
                    }
                } else {
                    0f
                }

                var y = x + (sub * subDelta) + punch + (mudBand * mudDelta) + (presBand * presDelta) + hfAir

                // 5. Soft-knee analog safety ceiling above 0.92 full-scale
                if (useLimiter) {
                    val ay = abs(y)
                    if (ay > SOFT_KNEE_START) {
                        val over = ay - SOFT_KNEE_START
                        val compressed = SOFT_KNEE_START + (SOFT_KNEE_HEADROOM * over) / (SOFT_KNEE_HEADROOM + over)
                        y = if (y >= 0f) compressed else -compressed
                    }
                }

                // 6. Remote party volume scaling + multi-phone stereo channel split
                val muteChannel = (channels >= 2) && (
                    (party.channelMode == PartyChannelMode.LEFT_ONLY && ch % 2 == 1) ||
                        (party.channelMode == PartyChannelMode.RIGHT_ONLY && ch % 2 == 0)
                    )
                samples[idx] = if (muteChannel) 0f else y * pv
                idx++
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun flush() {
        resetFilterStates()
    }

    override fun reset() {
        sampleRate = 0
        channelCount = 0
        curSubGain = 1f
        curMudGain = 1f
        curPresGain = 1f
        curHfClarity = 0f
        curSubPunch = 0f
        allocateStates(0)
    }

    private fun allocateStates(channels: Int) {
        val n = channels.coerceAtLeast(0)
        if (subLpState.size != n) {
            subLpState = FloatArray(n)
            mudLpState = FloatArray(n)
            mudHpPrevIn = FloatArray(n)
            mudHpState = FloatArray(n)
            presLpState = FloatArray(n)
            presHpPrevIn = FloatArray(n)
            presHpState = FloatArray(n)
            hfHpPrevIn = FloatArray(n)
            hfHpState = FloatArray(n)
        }
    }

    private fun resetFilterStates() {
        subLpState.fill(0f)
        mudLpState.fill(0f)
        mudHpPrevIn.fill(0f)
        mudHpState.fill(0f)
        presLpState.fill(0f)
        presHpPrevIn.fill(0f)
        presHpState.fill(0f)
        hfHpPrevIn.fill(0f)
        hfHpState.fill(0f)
    }

    private companion object {
        const val EPS = 1e-4f
        const val SOFT_KNEE_START = 0.92f
        const val SOFT_KNEE_HEADROOM = 0.08f

        fun dbToLinear(db: Float): Float = 10.0.pow(db / 20.0).toFloat()

        fun partyGlideFor(rampMs: Int, sr: Int): Float {
            val sec = (rampMs.coerceIn(20, 4000) / 1000f) / 3f
            return (1f - exp(-1f / (sec * sr))).coerceIn(0.0001f, 1f)
        }

        fun onePoleLowpassAlpha(cutoffHz: Float, sampleRate: Int): Float {
            val dt = 1f / sampleRate.toFloat()
            val rc = 1f / (2f * PI.toFloat() * cutoffHz)
            return (dt / (rc + dt)).coerceIn(0.0001f, 0.9999f)
        }

        fun onePoleHighpassAlpha(cutoffHz: Float, sampleRate: Int): Float {
            val dt = 1f / sampleRate.toFloat()
            val rc = 1f / (2f * PI.toFloat() * cutoffHz)
            return (rc / (rc + dt)).coerceIn(0.0001f, 0.9999f)
        }
    }
}
