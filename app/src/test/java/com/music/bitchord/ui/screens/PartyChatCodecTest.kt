package com.music.bitchord.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyChatCodecTest {

    @Test
    fun pollEncodeDecodeAndTallyWorksAccurately() {
        val encoded = PartyChatCodec.encodePoll(
            question = "Next vibe?",
            options = listOf("Chill Lo-Fi", "Gym Phonk", "Bollywood Hits"),
        )
        val parsed = PartyChatCodec.parsePoll(encoded)
        assertNotNull(parsed)
        assertEquals("Next vibe?", parsed!!.question)
        assertEquals(3, parsed.options.size)

        val reactions = mapOf(
            "1️⃣" to listOf("m1", "m2"),
            "2️⃣" to listOf("m3"),
            "🔥" to listOf("m1"),
        )
        val (totalVotes, tallies) = PartyChatCodec.computePollTallies(parsed, reactions, myMemberId = "m2")
        assertEquals(3, totalVotes)
        assertTrue(tallies[0].votedByMe)
        assertEquals(67, tallies[0].percent)
        assertEquals(1, tallies[1].votes)
        assertFalse(tallies[2].votedByMe)
        assertEquals(0, tallies[2].votes)
    }

    @Test
    fun momentAndSpoilerCodecsRoundTripAndProvideReadablePreviews() {
        val momentRaw = PartyChatCodec.encodeMoment(
            trackTitle = "Starboy",
            artist = "The Weeknd",
            timestampMs = 102_000L,
            quote = "Look what you've done",
        )
        val parsedMoment = PartyChatCodec.parseMoment(momentRaw)
        assertNotNull(parsedMoment)
        assertEquals("Starboy", parsedMoment!!.trackTitle)
        assertEquals("1:42", PartyChatCodec.formatTimestampMs(parsedMoment.timestampMs))
        assertTrue(PartyChatCodec.readablePreview(momentRaw).contains("1:42"))

        val spoiler = PartyChatCodec.encodeSpoilerText("Guess this banger")
        assertTrue(PartyChatCodec.isSpoilerText(spoiler))
        assertEquals("Guess this banger", PartyChatCodec.unwrapSpoilerCaption(spoiler))
        assertEquals("🎁 Mystery track drop", PartyChatCodec.readablePreview(spoiler))
        assertNull(PartyChatCodec.parsePoll(momentRaw))
    }

    @Test
    fun mentionQueryExtractionAndReplacementWorkCleanly() {
        assertEquals("", PartyChatCodec.extractActiveMentionQuery("hey @"))
        assertEquals("kam", PartyChatCodec.extractActiveMentionQuery("yo @kam"))
        assertNull(PartyChatCodec.extractActiveMentionQuery("email me@test.com"))
        assertNull(PartyChatCodec.extractActiveMentionQuery("hi @kamil how are you"))
        assertEquals("yo @Kamil ", PartyChatCodec.applyMentionReplacement("yo @kam", "Kamil"))
    }

    @Test
    fun triviaRoundGenerationAndRevealCodecWorkCleanly() {
        val round = PartyChatCodec.buildTriviaRound(
            candidateSongs = listOf(
                "Shape of You" to "Ed Sheeran",
                "Believer" to "Imagine Dragons",
            ),
            seedIdx = 0,
        )
        assertEquals(4, round.options.size)
        assertTrue(round.correctIndex in 0..3)
        assertTrue(round.clue.contains("Artist: Ed Sheeran"))

        val encoded = PartyChatCodec.encodeTrivia(round.clue, round.options, round.correctIndex)
        val parsed = PartyChatCodec.parseTrivia(encoded)
        assertNotNull(parsed)
        assertEquals(round.correctIndex, parsed!!.correctIndex)
        assertTrue(PartyChatCodec.readablePreview(encoded).contains("Guess Track"))
        assertTrue(PartyChatCodec.isTriviaControlEmoji(PartyChatCodec.TRIVIA_REVEAL_EMOJI))
    }

    @Test
    fun voiceNoteCodecRoundTripsAndHandlesTruncatedReplyPreviews() {
        val raw = PartyChatCodec.encodeVoice(
            durationMs = 6_400L,
            audioBase64 = "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
            waveform = listOf(12, 48, 82, 35, 90, 20),
        )
        val parsed = PartyChatCodec.parseVoice(raw)
        assertNotNull(parsed)
        assertEquals(6_400L, parsed!!.durationMs)
        assertEquals("AAAAIGZ0eXBpc29tAAACAGlzb21pc28y", parsed.audioBase64)
        assertEquals(6, parsed.waveform.size)
        assertEquals("🎤 Voice note (0:06)", PartyChatCodec.readablePreview(raw))

        val truncatedReplyQuote = raw.take(30)
        assertEquals("🎤 Voice note", PartyChatCodec.readablePreview(truncatedReplyQuote))
    }
}
