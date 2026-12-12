package com.music.bitchord.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraWakeWordDetectorTest {

    @Test
    fun matchesSupportedWakePhrases() {
        assertTrue(AuraWakeWordDetector.isWakeMatch("hey aura"))
        assertTrue(AuraWakeWordDetector.isWakeMatch("ok aura"))
        assertTrue(AuraWakeWordDetector.isWakeMatch("aura music"))
        assertTrue(AuraWakeWordDetector.isWakeMatch("uh hey aura"))
    }

    @Test
    fun rejectsUnrelatedOrPartialSpeech() {
        assertFalse(AuraWakeWordDetector.isWakeMatch(""))
        assertFalse(AuraWakeWordDetector.isWakeMatch("[unk]"))
        assertFalse(AuraWakeWordDetector.isWakeMatch("hey"))
        assertFalse(AuraWakeWordDetector.isWakeMatch("play aurora"))
    }

    @Test
    fun stripsWakePhraseForOneBreathCommands() {
        assertEquals("skip this song", AuraWakeWordDetector.stripWakeWords("hey aura skip this song"))
        assertEquals("bass boost mode", AuraWakeWordDetector.stripWakeWords("ok aura, bass boost mode"))
        assertEquals("", AuraWakeWordDetector.stripWakeWords("hey aura"))
    }
}
