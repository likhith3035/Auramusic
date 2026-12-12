package com.music.bitchord.data.link

import com.music.bitchord.data.listentogether.JamInviteLink
import com.music.bitchord.playback.LinkRequest
import com.music.bitchord.playback.MusicLink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraShareLinkTest {

    @After
    fun tearDown() {
        AuraShareLink.setOriginForTest(null)
    }

    @Test
    fun `builds song playlist album artist and party share urls on vercel origin`() {
        AuraShareLink.setOriginForTest("https://auramusic-studio.vercel.app/")

        assertEquals("auramusic-studio.vercel.app", AuraShareLink.webHost)
        assertEquals(
            "https://auramusic-studio.vercel.app/watch?v=dQw4w9WgXcQ",
            AuraShareLink.songUrl("dQw4w9WgXcQ"),
        )
        assertEquals(
            "https://auramusic-studio.vercel.app/watch?v=dQw4w9WgXcQ&t=42",
            AuraShareLink.songUrl("dQw4w9WgXcQ", startSeconds = 42L),
        )
        assertEquals(
            "https://auramusic-studio.vercel.app/playlist?list=PL12345",
            AuraShareLink.playlistUrl("VLPL12345"),
        )
        assertEquals(
            "https://auramusic-studio.vercel.app/browse/MPREb_album1",
            AuraShareLink.albumOrBrowseUrl("MPREb_album1"),
        )
        assertEquals(
            "https://auramusic-studio.vercel.app/channel/UCartist99",
            AuraShareLink.artistUrl("UCartist99"),
        )
        assertEquals(
            "https://auramusic-studio.vercel.app/invite/AUR492?server=https%3A%2F%2Fauramusic-kjov.onrender.com",
            AuraShareLink.partyUrl("aur492", "https://auramusic-kjov.onrender.com"),
        )
    }

    @Test
    fun `parses invite hosted on configured share domain back to room and render server`() {
        AuraShareLink.setOriginForTest("https://auramusic-studio.vercel.app")
        val invite = JamInviteLink.parseInvite(
            "https://auramusic-studio.vercel.app/invite/aur492?server=https%3A%2F%2Fauramusic-kjov.onrender.com",
        )
        assertEquals("AUR492", invite?.code)
        assertEquals("https://auramusic-kjov.onrender.com", invite?.serverUrl)
    }

    @Test
    fun `defaults to deployed vercel origin for all share helpers`() {
        assertEquals("https://auramusic-web-psi.vercel.app", AuraShareLink.origin)
        assertEquals("auramusic-web-psi.vercel.app", AuraShareLink.webHost)
        assertEquals(
            "https://auramusic-web-psi.vercel.app/watch?v=dQw4w9WgXcQ",
            AuraShareLink.songUrl("dQw4w9WgXcQ"),
        )
    }

    @Test
    fun `round trips timestamped track share link through MusicLink`() {
        val url = AuraShareLink.songUrl("dQw4w9WgXcQ", startSeconds = 95L)
        assertEquals("https://auramusic-web-psi.vercel.app/watch?v=dQw4w9WgXcQ&t=95", url)
        val parsed = MusicLink.parseText(url)
        assertTrue(parsed is LinkRequest.Track)
        val track = parsed as LinkRequest.Track
        assertEquals("dQw4w9WgXcQ", track.videoId)
        assertEquals(95_000L, track.startPositionMs)
    }

    @Test
    fun `round trips playlist creator attribution and local playlist payload through MusicLink`() {
        val remoteUrl = AuraShareLink.playlistUrl("VLPL99999", creatorName = "Kami Likhith")
        assertEquals(
            "https://auramusic-web-psi.vercel.app/playlist?list=PL99999&by=Kami%20Likhith",
            remoteUrl,
        )
        val parsedRemote = MusicLink.parseText(remoteUrl)
        assertTrue(parsedRemote is LinkRequest.Page)
        val remotePage = parsedRemote as LinkRequest.Page
        assertEquals("VLPL99999", remotePage.browseId)
        assertEquals("Kami Likhith", remotePage.creatorName)

        val payload = SharedPlaylistPayload(
            title = "My Chill Queue",
            creatorName = "Likhith",
            tracks = listOf(
                SharedPlaylistTrack("dQw4w9WgXcQ", "Song A", "Artist A"),
                SharedPlaylistTrack("kJQP7kiw5Fk", "Song B", "Artist B"),
            ),
        )
        val localUrl = AuraShareLink.localPlaylistUrl(payload)
        val parsedLocal = MusicLink.parseText(localUrl)
        assertTrue(parsedLocal is LinkRequest.SharedPlaylist)
        val shared = (parsedLocal as LinkRequest.SharedPlaylist).payload
        assertEquals("My Chill Queue", shared.title)
        assertEquals("Likhith", shared.creatorName)
        assertEquals(2, shared.tracks.size)
    }
}
