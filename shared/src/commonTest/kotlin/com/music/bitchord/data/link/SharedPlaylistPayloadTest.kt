package com.music.bitchord.data.link

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedPlaylistPayloadTest {

    @Test
    fun encodeDecode_preservesTitleCreatorAndTracks() {
        val original = SharedPlaylistPayload(
            title = "Late Night Telugu Vibes",
            creatorName = "Kami Likhith",
            tracks = listOf(
                SharedPlaylistTrack("dQw4w9WgXcQ", "Samajavaragamana", "Sid Sriram"),
                SharedPlaylistTrack("kJQP7kiw5Fk", "Inkem Inkem", "Sid Sriram"),
            ),
        )

        val token = SharedPlaylistPayload.encode(original)
        val decoded = SharedPlaylistPayload.decode(token)

        assertNotNull(decoded)
        assertEquals("Late Night Telugu Vibes", decoded.title)
        assertEquals("Kami Likhith", decoded.creatorName)
        assertEquals(2, decoded.tracks.size)
        assertEquals("dQw4w9WgXcQ", decoded.tracks[0].videoId)
        assertEquals("Samajavaragamana", decoded.tracks[0].title)
    }

    @Test
    fun encode_capsLongPlaylistsCleanlyUnderUrlBudget() {
        val largeTracks = (1..70).map { i ->
            SharedPlaylistTrack(
                videoId = "vid_${i.toString().padStart(7, '0')}",
                title = "Long Track Name Number $i For Testing Budget",
                artist = "Featured Artist Name $i",
            )
        }
        val token = SharedPlaylistPayload.encode(
            SharedPlaylistPayload(
                title = "Mega Road Trip",
                creatorName = "Likhith",
                tracks = largeTracks,
            ),
        )

        assertTrue(token.length <= 1800, "Expected token <= 1800 chars, got ${token.length}")
        val decoded = SharedPlaylistPayload.decode(token)
        assertNotNull(decoded)
        assertEquals("Mega Road Trip", decoded.title)
        assertEquals("Likhith", decoded.creatorName)
        assertTrue(decoded.tracks.size >= 40)
    }

    @Test
    fun decode_rejectsMalformedOrEmptyTokensSafely() {
        assertNull(SharedPlaylistPayload.decode(null))
        assertNull(SharedPlaylistPayload.decode("not-valid-base64-!!!"))
    }
}
