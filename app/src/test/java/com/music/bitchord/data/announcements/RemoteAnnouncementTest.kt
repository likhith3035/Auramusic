package com.music.bitchord.data.announcements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteAnnouncementTest {

    @Test
    fun `parses config controls and cards accurately`() {
        val json = """
            {
              "version": 1,
              "controls": {
                "latestVersion": "3.5.0",
                "minSupportedVersion": "3.0.0",
                "maintenanceBanner": { "enabled": true, "message": "Hi", "tone": "warn" },
                "featureFlags": { "listenTogetherEnabled": false }
              },
              "cards": [
                {
                  "id": "new_year_2027",
                  "enabled": true,
                  "type": "greeting",
                  "priority": 100,
                  "badge": "Happy New Year 2027",
                  "title": "Welcome 2027",
                  "message": "Thank you!",
                  "signature": "With love, Likhith",
                  "showOnce": true
                }
              ]
            }
        """.trimIndent()

        val cfg = RemoteAnnouncementParser.parseConfig(json)
        assertEquals("3.5.0", cfg.controls.latestVersion)
        assertTrue(cfg.controls.maintenanceBanner.enabled)
        assertFalse(cfg.controls.featureFlags["listenTogetherEnabled"] ?: true)
        assertEquals(1, cfg.cards.size)
        assertEquals("new_year_2027", cfg.cards[0].id)
    }

    @Test
    fun `selects highest priority unseen eligible card`() {
        val cards = listOf(
            RemoteAnnouncement(id = "disabled", enabled = false, priority = 999),
            RemoteAnnouncement(id = "seen_card", enabled = true, priority = 200, showOnce = true),
            RemoteAnnouncement(id = "active_low", enabled = true, priority = 50),
            RemoteAnnouncement(id = "active_high", enabled = true, priority = 100),
        )
        val picked = RemoteAnnouncementParser.selectActiveAnnouncement(
            cards = cards,
            seenIds = setOf("seen_card"),
            appVersion = "3.5.0",
        )
        assertNotNull(picked)
        assertEquals("active_high", picked?.id)
    }

    @Test
    fun `respects schedule window and version filter`() {
        val future = RemoteAnnouncement(
            id = "sankranthi",
            enabled = true,
            startAt = "2027-01-11T00:00:00+05:30",
            endAt = "2027-01-17T23:59:59+05:30",
        )
        val dec26 = RemoteAnnouncementParser.parseEpochMillis("2026-12-26T23:00:00+05:30")!!
        val jan14 = RemoteAnnouncementParser.parseEpochMillis("2027-01-14T10:00:00+05:30")!!

        assertNull(RemoteAnnouncementParser.selectActiveAnnouncement(listOf(future), emptySet(), "3.5.0", dec26))
        assertEquals("sankranthi", RemoteAnnouncementParser.selectActiveAnnouncement(listOf(future), emptySet(), "3.5.0", jan14)?.id)

        val oldOnly = RemoteAnnouncement(id = "update", enabled = true, targetMaxVersion = "3.4.0")
        assertNull(RemoteAnnouncementParser.selectActiveAnnouncement(listOf(oldOnly), emptySet(), "3.5.0", dec26))
        assertEquals("update", RemoteAnnouncementParser.selectActiveAnnouncement(listOf(oldOnly), emptySet(), "3.3.0", dec26)?.id)
    }

    @Test
    fun `auto sizes text and resolves gradient stops and relative image urls`() {
        assertEquals(24f, RemoteAnnouncementParser.computeAutoTitleSizeSp("Happy 2027!"))
        assertEquals(20f, RemoteAnnouncementParser.computeAutoTitleSizeSp("Here's to Another Year of Music"))
        assertEquals(18f, RemoteAnnouncementParser.computeAutoTitleSizeSp("Wishing Every AuraMusic Listener a Joyful and Musical 2027"))
        assertEquals(15f, RemoteAnnouncementParser.computeAutoMessageSizeSp("Short wish"))
        assertEquals(14f, RemoteAnnouncementParser.computeAutoMessageSizeSp("a".repeat(120)))
        assertEquals(13f, RemoteAnnouncementParser.computeAutoMessageSizeSp("a".repeat(220)))
        assertEquals(12.5f, RemoteAnnouncementParser.computeAutoMessageSizeSp("a".repeat(320)))

        assertEquals(
            listOf("#F5F7FB", "#5CE1E6", "#9B6BFF"),
            RemoteAnnouncementParser.resolveColorStops("#F5F7FB", "#5CE1E6", "#9B6BFF", "#FFFFFF"),
        )
        assertEquals(
            listOf("#5CE1E6", "#9B6BFF"),
            RemoteAnnouncementParser.resolveColorStops("#5CE1E6", "", "#9B6BFF", "#FFFFFF"),
        )
        assertEquals(
            "http://192.168.1.21:4173/cards/ny.png",
            RemoteAnnouncementParser.resolveImageUrl("/cards/ny.png", "http://192.168.1.21:4173/api/announcements"),
        )
    }
}
