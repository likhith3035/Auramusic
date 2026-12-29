package com.music.bitchord.voice

import com.music.bitchord.playback.EqualizerPreset

/**
 * Deterministic spoken-phrase parser turning voice transcripts into executable app actions.
 *
 * Designed to handle natural conversational phrasing across inline SpeechRecognizer,
 * system RecognizerIntent, offline "Hey Aura" wake-word handoffs, and Google Assistant intents.
 */
sealed interface VoiceCommand {
    data class PlayQuery(val query: String) : VoiceCommand
    data class PlayNextQuery(val query: String) : VoiceCommand
    data class QueueQuery(val query: String) : VoiceCommand
    data class SearchQuery(val query: String) : VoiceCommand

    // Personal Library & Queue Actions
    data class PlayLikedSongs(val shuffle: Boolean = false) : VoiceCommand
    data class PlayDownloads(val shuffle: Boolean = false) : VoiceCommand
    data class PlayPlaylist(val name: String, val shuffle: Boolean = false) : VoiceCommand
    data class PlayAlbum(val query: String, val shuffle: Boolean = false) : VoiceCommand
    data class PlayArtist(val query: String, val shuffle: Boolean = false) : VoiceCommand
    data class PlayMoodOrMix(val query: String) : VoiceCommand
    data object StartRadio : VoiceCommand
    data class LikeCurrentSong(val like: Boolean) : VoiceCommand
    data class AddToNamedPlaylist(val playlistName: String?) : VoiceCommand
    data object DownloadCurrentSong : VoiceCommand
    data object ClearQueue : VoiceCommand

    // Transport & Seek
    data object Pause : VoiceCommand
    data object Resume : VoiceCommand
    data object Next : VoiceCommand
    data object Previous : VoiceCommand
    data object Restart : VoiceCommand
    data class SeekRelative(val deltaMs: Long) : VoiceCommand
    data class SeekToPercent(val percent: Int) : VoiceCommand
    data class SeekToTime(val positionMs: Long) : VoiceCommand
    data object CheckTimeRemaining : VoiceCommand
    data class SetLyricsTranslation(val enabled: Boolean?) : VoiceCommand
    data class SetAutoplay(val enabled: Boolean?) : VoiceCommand
    data class SetNothingOsTheme(val enabled: Boolean) : VoiceCommand
    data class SetThemeAppearance(val mode: String) : VoiceCommand
    data class SetCrossfade(val seconds: Int) : VoiceCommand
    data class SetLiquidGlass(val enabled: Boolean) : VoiceCommand
    data class SetVideoMode(val enabled: Boolean) : VoiceCommand
    data class SetHiResAudioOverVideo(val enabled: Boolean) : VoiceCommand
    data class SetPerformanceMode(val enabled: Boolean) : VoiceCommand
    data object ShareCurrentSong : VoiceCommand
    data object ShowVoiceHelp : VoiceCommand

    // Modes & DSP Audio Engine
    data class SetShuffle(val enabled: Boolean) : VoiceCommand
    data object ToggleShuffle : VoiceCommand
    enum class RepeatTarget { OFF, ONE, ALL, CYCLE }
    data class SetRepeat(val target: RepeatTarget) : VoiceCommand
    data class SetSleepTimer(val minutes: Int) : VoiceCommand
    data class SetSleepTimerUntilTime(
        val hour24: Int,
        val minute: Int,
        val meridiemSpecified: Boolean = true,
    ) : VoiceCommand
    data class SetSleepTimerSongs(val songCount: Int) : VoiceCommand
    data class AddSleepTimerMinutes(val minutes: Int) : VoiceCommand
    data object SleepAfterCurrentTrack : VoiceCommand
    data object PauseSleepTimer : VoiceCommand
    data object ResumeSleepTimer : VoiceCommand
    data object CancelSleepTimer : VoiceCommand
    data class SetSleepInactivityDetection(
        val enabled: Boolean?,
        val minutes: Int? = null,
    ) : VoiceCommand
    data class SetSleepFadeOut(val enabled: Boolean?) : VoiceCommand
    data class SetSleepFinishCurrentSong(val enabled: Boolean?) : VoiceCommand
    data object CheckSleepTimerStatus : VoiceCommand
    data class OpenMilestoneStone(val stoneId: String? = null) : VoiceCommand
    data class SetVoiceClarity(val enabled: Boolean?) : VoiceCommand
    data class SetSpatialAudio(val enabled: Boolean?) : VoiceCommand
    data class SetEqualizerPreset(val preset: EqualizerPreset) : VoiceCommand
    data class SetPlaybackSpeed(val speed: Float?) : VoiceCommand
    data class AdjustVolume(
        val percent: Int? = null,
        val deltaSteps: Int = 0,
        val deltaPercent: Int = 0,
        val unmute: Boolean = false,
    ) : VoiceCommand
    data object QuitApp : VoiceCommand

    // Navigation & Info
    enum class VoiceDestination {
        HOME,
        EXPLORE,
        LIBRARY,
        SEARCH,
        DOWNLOADS,
        DOWNLOAD_MANAGER,
        LIKED_SONGS,
        LOCAL_MUSIC,
        HISTORY,
        REPLAY,
        SETTINGS,
        PLAYER,
        LYRICS,
        QUEUE,
        DJ_MODE,
        SLEEP_TIMER,
    }
    data class NavigateTo(val destination: VoiceDestination) : VoiceCommand
    data object OpenEqualizer : VoiceCommand
    data object OpenPartyMode : VoiceCommand
    data object AnnounceCurrentSong : VoiceCommand
    data object AnnounceUpNext : VoiceCommand
    data object AnnounceSongDetails : VoiceCommand
    data object PlayCurrentArtist : VoiceCommand
    data object PlayCurrentAlbum : VoiceCommand
    data object RemoveNextFromQueue : VoiceCommand
    data object RemoveCurrentFromQueue : VoiceCommand
    data class SaveQueueAsPlaylist(val name: String) : VoiceCommand
    data class CreatePlaylist(val name: String) : VoiceCommand
    data object DeleteCurrentDownload : VoiceCommand
    data class SetBassBoost(val enabled: Boolean?) : VoiceCommand
    data class SetPlaybackPresetMode(val mode: String) : VoiceCommand
    data class SetDataQuality(val quality: String) : VoiceCommand
    data object StopListening : VoiceCommand
}

object AuraVoiceCommandParser {

    /**
     * Parses a spoken phrase.
     *
     * @param raw Raw speech transcript.
     * @param defaultToSearch When true (e.g. Search tab mic), bare phrases without an action verb
     *                        become [VoiceCommand.SearchQuery]; when false (Player / Wake / Assistant),
     *                        bare phrases become [VoiceCommand.PlayQuery].
     */
    fun parse(raw: String?, defaultToSearch: Boolean = false): VoiceCommand? {
        val cleaned = normalizeTranscript(raw) ?: return null
        val lower = cleaned.lowercase()

        // 1. Direct playback / transport / track info / app close controls
        if (STOP_LISTENING_REGEX.matches(lower)) return VoiceCommand.StopListening
        if (VOICE_HELP_REGEX.matches(lower)) return VoiceCommand.ShowVoiceHelp
        if (SHARE_SONG_REGEX.matches(lower)) return VoiceCommand.ShareCurrentSong
        if (QUIT_APP_REGEX.matches(lower)) return VoiceCommand.QuitApp
        if (PAUSE_REGEX.matches(lower)) return VoiceCommand.Pause
        if (RESUME_REGEX.matches(lower)) return VoiceCommand.Resume
        if (NEXT_REGEX.matches(lower)) return VoiceCommand.Next
        if (PREVIOUS_REGEX.matches(lower)) return VoiceCommand.Previous
        if (RESTART_REGEX.matches(lower)) return VoiceCommand.Restart
        if (SONG_DETAILS_REGEX.matches(lower)) return VoiceCommand.AnnounceSongDetails
        if (UP_NEXT_ANNOUNCE_REGEX.matches(lower)) return VoiceCommand.AnnounceUpNext
        if (NOW_PLAYING_REGEX.matches(lower)) return VoiceCommand.AnnounceCurrentSong

        // 2. Track actions & queue actions
        if (LIKE_SONG_REGEX.matches(lower)) return VoiceCommand.LikeCurrentSong(like = true)
        if (UNLIKE_SONG_REGEX.matches(lower)) return VoiceCommand.LikeCurrentSong(like = false)
        parseSaveQueueAsPlaylist(cleaned, lower)?.let { return it }
        parseCreatePlaylist(cleaned, lower)?.let { return it }
        parseAddToPlaylist(cleaned, lower)?.let { return it }
        if (DELETE_DOWNLOAD_REGEX.matches(lower)) return VoiceCommand.DeleteCurrentDownload
        if (DOWNLOAD_SONG_REGEX.matches(lower)) return VoiceCommand.DownloadCurrentSong
        if (REMOVE_NEXT_QUEUE_REGEX.matches(lower)) return VoiceCommand.RemoveNextFromQueue
        if (REMOVE_CURRENT_QUEUE_REGEX.matches(lower)) return VoiceCommand.RemoveCurrentFromQueue
        if (CLEAR_QUEUE_REGEX.matches(lower)) return VoiceCommand.ClearQueue
        if (START_RADIO_REGEX.matches(lower)) return VoiceCommand.StartRadio
        if (MORE_THIS_ARTIST_REGEX.matches(lower)) return VoiceCommand.PlayCurrentArtist
        if (PLAY_THIS_ALBUM_REGEX.matches(lower)) return VoiceCommand.PlayCurrentAlbum

        // 3. Relative seeking ("forward 30 seconds", "rewind 15 seconds") & absolute jump/info
        if (TIME_REMAINING_REGEX.matches(lower)) return VoiceCommand.CheckTimeRemaining
        parseSeekToPercent(lower)?.let { return VoiceCommand.SeekToPercent(it) }
        parseSeekToTimeMs(lower)?.let { return VoiceCommand.SeekToTime(it) }
        parseRelativeSeekMs(lower)?.let { deltaMs ->
            return VoiceCommand.SeekRelative(deltaMs)
        }
        when {
            TRANSLATE_LYRICS_ON_REGEX.matches(lower) -> return VoiceCommand.SetLyricsTranslation(true)
            TRANSLATE_LYRICS_OFF_REGEX.matches(lower) -> return VoiceCommand.SetLyricsTranslation(false)
            AUTOPLAY_ON_REGEX.matches(lower) -> return VoiceCommand.SetAutoplay(true)
            AUTOPLAY_OFF_REGEX.matches(lower) -> return VoiceCommand.SetAutoplay(false)
            NOTHING_ON_REGEX.matches(lower) -> return VoiceCommand.SetNothingOsTheme(true)
            NOTHING_OFF_REGEX.matches(lower) -> return VoiceCommand.SetNothingOsTheme(false)
            DARK_THEME_REGEX.matches(lower) -> return VoiceCommand.SetThemeAppearance("DARK")
            LIGHT_THEME_REGEX.matches(lower) -> return VoiceCommand.SetThemeAppearance("LIGHT")
            SYSTEM_THEME_REGEX.matches(lower) -> return VoiceCommand.SetThemeAppearance("SYSTEM")
            GLASS_ON_REGEX.matches(lower) -> return VoiceCommand.SetLiquidGlass(true)
            GLASS_OFF_REGEX.matches(lower) -> return VoiceCommand.SetLiquidGlass(false)
            VIDEO_MODE_ON_REGEX.matches(lower) -> return VoiceCommand.SetVideoMode(true)
            AUDIO_ONLY_REGEX.matches(lower) -> return VoiceCommand.SetVideoMode(false)
            HIRES_AUDIO_REGEX.matches(lower) -> return VoiceCommand.SetHiResAudioOverVideo(true)
            PERF_ON_REGEX.matches(lower) -> return VoiceCommand.SetPerformanceMode(true)
            PERF_OFF_REGEX.matches(lower) -> return VoiceCommand.SetPerformanceMode(false)
            BASS_BOOST_ON_REGEX.matches(lower) -> return VoiceCommand.SetBassBoost(true)
            BASS_BOOST_OFF_REGEX.matches(lower) -> return VoiceCommand.SetBassBoost(false)
            SLOWED_REVERB_REGEX.matches(lower) -> return VoiceCommand.SetPlaybackPresetMode("SLOWED_REVERB")
            NIGHTCORE_REGEX.matches(lower) -> return VoiceCommand.SetPlaybackPresetMode("NIGHTCORE")
            NORMAL_PLAYBACK_REGEX.matches(lower) -> return VoiceCommand.SetPlaybackPresetMode("NORMAL")
            DATA_SAVER_QUALITY_REGEX.matches(lower) -> return VoiceCommand.SetDataQuality("STANDARD")
            HIGH_QUALITY_REGEX.matches(lower) -> return VoiceCommand.SetDataQuality("HIGH")
            LOSSLESS_QUALITY_REGEX.matches(lower) -> return VoiceCommand.SetDataQuality("LOSSLESS")
        }
        parseCrossfadeSeconds(lower)?.let { return VoiceCommand.SetCrossfade(it) }

        // 4. Personal Library playlists ("play my liked songs", "play my downloads", "play my workout playlist")
        parseLibraryPlayback(cleaned, lower)?.let { return it }

        // 4b. Smart catalog routing (albums, artists, moods/mixes)
        parseCatalogPlayback(cleaned, lower)?.let { return it }

        // 5. Navigation, Sleep Timer & Detection, Spatial Audio, EQ Presets, Speed, Volume
        if (OPEN_EQ_REGEX.matches(lower)) return VoiceCommand.OpenEqualizer
        if (OPEN_PARTY_REGEX.matches(lower)) return VoiceCommand.OpenPartyMode
        parseMilestoneShortcut(lower)?.let { return it }
        parseSleepAndTimerCommand(lower)?.let { return it }
        parseNavigationDestination(lower)?.let { return VoiceCommand.NavigateTo(it) }
        when {
            VOICE_CLARITY_ON_REGEX.matches(lower) -> return VoiceCommand.SetVoiceClarity(true)
            VOICE_CLARITY_OFF_REGEX.matches(lower) -> return VoiceCommand.SetVoiceClarity(false)
            VOICE_CLARITY_TOGGLE_REGEX.matches(lower) -> return VoiceCommand.SetVoiceClarity(null)
            SPATIAL_ON_REGEX.matches(lower) -> return VoiceCommand.SetSpatialAudio(true)
            SPATIAL_OFF_REGEX.matches(lower) -> return VoiceCommand.SetSpatialAudio(false)
            SPATIAL_TOGGLE_REGEX.matches(lower) -> return VoiceCommand.SetSpatialAudio(null)
        }
        parseEqualizerPreset(lower)?.let { preset ->
            return VoiceCommand.SetEqualizerPreset(preset)
        }
        parsePlaybackSpeed(lower)?.let { speedCmd ->
            return speedCmd
        }
        parseVolumeCommand(lower)?.let { volCmd ->
            return volCmd
        }

        // 6. Shuffle & Repeat
        when {
            SHUFFLE_ON_REGEX.matches(lower) -> return VoiceCommand.SetShuffle(true)
            SHUFFLE_OFF_REGEX.matches(lower) -> return VoiceCommand.SetShuffle(false)
            SHUFFLE_TOGGLE_REGEX.matches(lower) -> return VoiceCommand.ToggleShuffle
            REPEAT_OFF_REGEX.matches(lower) -> return VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.OFF)
            REPEAT_ONE_REGEX.matches(lower) -> return VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.ONE)
            REPEAT_ALL_REGEX.matches(lower) -> return VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.ALL)
            lower == "repeat" -> return VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.CYCLE)
        }

        // 7. Fallback sleep-timer trigger handled in step 5 above.

        // 8. Explicit search prefix
        for (prefix in SEARCH_PREFIXES) {
            if (lower.startsWith(prefix)) {
                val q = cleanMediaQuery(cleaned.substring(prefix.length))
                if (q.isNotBlank()) return VoiceCommand.SearchQuery(q)
            }
        }

        // 9. Play next ("play <song> next", "play next <song>")
        PLAY_NEXT_SUFFIX_REGEX.matchEntire(cleaned)?.let { match ->
            val q = cleanMediaQuery(match.groupValues[1])
            if (q.isNotBlank()) return VoiceCommand.PlayNextQuery(q)
        }
        if (lower.startsWith("play next ")) {
            val q = cleanMediaQuery(cleaned.substring("play next ".length))
            if (q.isNotBlank()) return VoiceCommand.PlayNextQuery(q)
        }

        // 10. Queue requests ("queue ...", "add ... to queue")
        QUEUE_WRAPPER.matchEntire(cleaned)?.let { match ->
            val q = cleanMediaQuery(match.groupValues[1])
            if (q.isNotBlank()) return VoiceCommand.QueueQuery(q)
        }
        for (prefix in QUEUE_PREFIXES) {
            if (lower.startsWith(prefix)) {
                val q = cleanMediaQuery(cleaned.substring(prefix.length))
                if (q.isNotBlank()) return VoiceCommand.QueueQuery(q)
            }
        }

        // 11. Play requests ("play ...", "listen to ...", "put on ...")
        for (prefix in PLAY_PREFIXES) {
            if (lower.startsWith(prefix)) {
                val q = cleanMediaQuery(cleaned.substring(prefix.length))
                if (q.isBlank()) return VoiceCommand.Resume
                return VoiceCommand.PlayQuery(q)
            }
        }

        // 12. Bare phrase fallback
        val query = cleanMediaQuery(cleaned)
        if (query.isBlank()) return null
        return if (defaultToSearch) {
            VoiceCommand.SearchQuery(query)
        } else {
            VoiceCommand.PlayQuery(query)
        }
    }

    private fun normalizeTranscript(raw: String?): String? {
        var text = raw.orEmpty()
            .trim()
            .replace(TRAILING_PUNCTUATION, "")
            .replace(MULTI_SPACE, " ")
            .trim()
        if (text.isBlank()) return null

        text = text.replace(LEADING_POLITE_REGEX, "").trim()
        text = text.replace(TRAILING_POLITE_REGEX, "").trim()
        return text.takeIf { it.isNotBlank() }
    }

    private fun cleanMediaQuery(raw: String): String {
        var q = raw.trim()
            .replace(TRAILING_PUNCTUATION, "")
            .replace(TRAILING_POLITE_REGEX, "")
            .trim()
        q = q.replace(LEADING_QUERY_FILLER_REGEX, "").trim()
        val lower = q.lowercase()
        if (lower.startsWith("the ") && (lower.endsWith(" songs") || lower.endsWith(" tracks") || lower.endsWith(" music"))) {
            val withoutThe = q.substring(4).trim()
            if (withoutThe.isNotBlank()) q = withoutThe
        }
        return q
    }

    private fun parseAddToPlaylist(cleaned: String, lower: String): VoiceCommand.AddToNamedPlaylist? {
        if (QUEUE_WRAPPER.matches(cleaned)) return null
        if (ADD_TO_PLAYLIST_EMPTY_REGEX.matches(lower)) {
            return VoiceCommand.AddToNamedPlaylist(null)
        }
        ADD_TO_NAMED_PLAYLIST_REGEX.matchEntire(cleaned)?.let { match ->
            val target = match.groupValues[1]
                .replace(Regex("""\bplaylist$""", RegexOption.IGNORE_CASE), "")
                .trim()
            val tLower = target.lowercase()
            if (target.isBlank() || tLower == "queue" || tLower == "up next") return null
            return VoiceCommand.AddToNamedPlaylist(target)
        }
        return null
    }

    private fun parseCatalogPlayback(cleaned: String, lower: String): VoiceCommand? {
        val shuffle = lower.startsWith("shuffle ")
        // Named personal station / mix / mood requests
        if (SUPERMIX_REGEX.matches(lower)) return VoiceCommand.PlayMoodOrMix("supermix")
        if (DISCOVER_MIX_REGEX.matches(lower)) return VoiceCommand.PlayMoodOrMix("discover mix")
        if (NEW_RELEASE_MIX_REGEX.matches(lower)) return VoiceCommand.PlayMoodOrMix("new release mix")

        MOOD_MUSIC_REGEX.matchEntire(cleaned)?.let { match ->
            val mood = match.groupValues[1].trim()
            if (mood.lowercase() in KNOWN_MOOD_KEYWORDS) {
                return VoiceCommand.PlayMoodOrMix(mood)
            }
        }

        // Album intent ("play album After Hours", "shuffle the album Dawn FM", "play After Hours album")
        ALBUM_PREFIX_REGEX.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotBlank()) return VoiceCommand.PlayAlbum(name, shuffle = shuffle)
        }
        ALBUM_SUFFIX_REGEX.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotBlank()) return VoiceCommand.PlayAlbum(name, shuffle = shuffle)
        }

        // Artist intent ("play artist The Weeknd", "play songs by Arijit Singh", "play some Drake songs")
        ARTIST_PREFIX_REGEX.matchEntire(cleaned)?.let { match ->
            val name = cleanArtistName(match.groupValues[1])
            if (name.isNotBlank()) return VoiceCommand.PlayArtist(name, shuffle = shuffle)
        }
        ARTIST_SONGS_SUFFIX_REGEX.matchEntire(cleaned)?.let { match ->
            val name = cleanArtistName(match.groupValues[1])
            if (name.isNotBlank() && name.lowercase() !in NON_ARTIST_COLLECTION_WORDS) {
                return VoiceCommand.PlayArtist(name, shuffle = shuffle)
            }
        }
        return null
    }

    private fun cleanArtistName(raw: String): String =
        raw.trim()
            .replace(Regex("""^(?:some\s+|any\s+)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:top|best|popular|hit)$""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun parseLibraryPlayback(cleaned: String, lower: String): VoiceCommand? {
        val shuffle = lower.startsWith("shuffle ")
        if (LIKED_PLAY_REGEX.matches(lower)) return VoiceCommand.PlayLikedSongs(shuffle = shuffle)
        if (DOWNLOADS_PLAY_REGEX.matches(lower)) return VoiceCommand.PlayDownloads(shuffle = shuffle)
        PLAYLIST_MY_REGEX.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotBlank()) return VoiceCommand.PlayPlaylist(name = name, shuffle = shuffle)
        }
        PLAYLIST_NAMED_REGEX.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotBlank()) return VoiceCommand.PlayPlaylist(name = name, shuffle = shuffle)
        }
        return null
    }

    private fun parseSeekToPercent(lower: String): Int? {
        when (lower) {
            "skip to half", "go to half", "half song", "go to middle", "play from middle", "skip to middle", "middle of song" ->
                return 50
            "quarter song", "skip to quarter" -> return 25
        }
        SEEK_PERCENT_REGEX.matchEntire(lower)?.let { match ->
            val pct = parseSpokenNumber(match.groupValues[1]) ?: return null
            if (pct in 0..100) return pct
        }
        return null
    }

    private fun parseSeekToTimeMs(lower: String): Long? {
        SEEK_MIN_SEC_REGEX.matchEntire(lower)?.let { match ->
            val mins = match.groupValues[1].toLongOrNull() ?: return null
            val secs = match.groupValues[2].toLongOrNull() ?: 0L
            return (mins * 60L + secs) * 1000L
        }
        SEEK_SINGLE_TIME_REGEX.matchEntire(lower)?.let { match ->
            val amt = parseSpokenNumber(match.groupValues[1]) ?: return null
            val unit = match.groupValues[2].lowercase()
            return amt.toLong() * (if (unit.startsWith("min")) 60_000L else 1_000L)
        }
        return null
    }

    private fun parseRelativeSeekMs(lower: String): Long? {
        val forwardMatch = SEEK_FORWARD_REGEX.matchEntire(lower)
        val backMatch = SEEK_BACK_REGEX.matchEntire(lower)
        val match = forwardMatch ?: backMatch ?: return null
        val amount = parseSpokenNumber(match.groupValues[1]) ?: return null
        val unit = match.groupValues[2].lowercase()
        val multiplier = if (unit.startsWith("min")) 60_000L else 1_000L
        val delta = amount.toLong() * multiplier
        return if (forwardMatch != null) delta else -delta
    }

    private fun parseEqualizerPreset(lower: String): EqualizerPreset? {
        for ((phrase, preset) in EQ_PRESET_PHRASES) {
            if (lower == phrase ||
                lower == "$phrase preset" ||
                lower == "$phrase mode" ||
                lower == "$phrase equalizer" ||
                lower == "$phrase eq" ||
                lower == "set equalizer to $phrase" ||
                lower == "set eq to $phrase" ||
                lower == "turn on $phrase" ||
                lower == "enable $phrase"
            ) {
                return preset
            }
        }
        return null
    }

    private fun parseCrossfadeSeconds(lower: String): Int? {
        when (lower) {
            "crossfade on", "enable crossfade", "turn on crossfade", "automix on", "enable automix" -> return 6
            "crossfade off", "disable crossfade", "turn off crossfade", "automix off", "no crossfade" -> return 0
        }
        CROSSFADE_REGEX.matchEntire(lower)?.let { match ->
            val secs = parseSpokenNumber(match.groupValues[1]) ?: return null
            return secs.coerceIn(0, 12)
        }
        return null
    }

    private fun parsePlaybackSpeed(lower: String): VoiceCommand.SetPlaybackSpeed? {
        if (lower == "normal speed" || lower == "reset speed" || lower == "default speed" || lower == "regular speed") {
            return VoiceCommand.SetPlaybackSpeed(1.0f)
        }
        if (lower == "double speed" || lower == "2x speed" || lower == "two x speed") return VoiceCommand.SetPlaybackSpeed(2.0f)
        if (lower == "half speed" || lower == "slow motion" || lower == "very slow") return VoiceCommand.SetPlaybackSpeed(0.5f)
        if (lower == "speed up" || lower == "faster") return VoiceCommand.SetPlaybackSpeed(1.25f)
        if (lower == "slow down" || lower == "slower") return VoiceCommand.SetPlaybackSpeed(0.85f)
        SPEED_EXACT_REGEX.matchEntire(lower)?.let { match ->
            val speed = match.groupValues[1].toFloatOrNull() ?: return null
            if (speed in 0.5f..2.0f) return VoiceCommand.SetPlaybackSpeed(speed)
        }
        return null
    }

    private fun parseVolumeCommand(lower: String): VoiceCommand.AdjustVolume? {
        val stripped = lower
            .removePrefix("please ").removePrefix("can you ").removePrefix("could you ")
            .removeSuffix(" please").removeSuffix(" now").removeSuffix(" a bit").removeSuffix(" slightly")
            .trim()

        when (stripped) {
            "volume up", "turn up volume", "turn up the volume", "turn up the music", "louder",
            "increase volume", "increase the volume", "increase sound", "raise volume", "raise the volume",
            "boost volume", "sound up", "music louder",
            "sound penchu", "volume penchu", "awaaz badhao", "awaz badhao", "sound badhao" ->
                return VoiceCommand.AdjustVolume(deltaPercent = 10)
            "volume down", "turn down volume", "turn down the volume", "turn down the music", "quieter", "softer",
            "decrease volume", "decrease the volume", "decrease sound", "lower volume", "lower the volume",
            "reduce volume", "reduce the volume", "reduce sound", "sound down", "music quieter",
            "sound tagginchu", "volume tagginchu", "awaaz kam karo", "awaz kam karo", "sound kam karo" ->
                return VoiceCommand.AdjustVolume(deltaPercent = -10)
            "mute", "mute volume", "mute the volume", "mute music", "mute the music", "mute sound",
            "mute audio", "silence", "turn off sound", "turn off volume", "volume zero", "volume 0" ->
                return VoiceCommand.AdjustVolume(percent = 0)
            "unmute", "unmute volume", "unmute the volume", "unmute music", "unmute the music",
            "unmute sound", "unmute audio", "restore volume", "turn on sound", "turn on volume" ->
                return VoiceCommand.AdjustVolume(unmute = true)
            "half volume", "volume half", "medium volume" ->
                return VoiceCommand.AdjustVolume(percent = 50)
            "max volume", "full volume", "volume max", "maximum volume" ->
                return VoiceCommand.AdjustVolume(percent = 100)
        }
        VOLUME_DELTA_PERCENT_REGEX.matchEntire(stripped)?.let { match ->
            val verb = match.groupValues[1]
            val amt = parseSpokenNumber(match.groupValues[2]) ?: return null
            val sign = if (verb.contains("up") || verb.contains("increase") || verb.contains("raise") || verb.contains("boost")) 1 else -1
            return VoiceCommand.AdjustVolume(deltaPercent = (sign * amt).coerceIn(-100, 100))
        }
        VOLUME_PERCENT_REGEX.matchEntire(stripped)?.let { match ->
            val pct = parseSpokenNumber(match.groupValues[1]) ?: return null
            return VoiceCommand.AdjustVolume(percent = pct.coerceIn(0, 100))
        }
        VOLUME_PERCENT_PREFIX_REGEX.matchEntire(stripped)?.let { match ->
            val pct = parseSpokenNumber(match.groupValues[1]) ?: return null
            return VoiceCommand.AdjustVolume(percent = pct.coerceIn(0, 100))
        }
        return null
    }

    private fun parseNavigationDestination(lower: String): VoiceCommand.VoiceDestination? {
        for ((regex, dest) in NAVIGATION_ROUTES) {
            if (regex.matches(lower)) return dest
        }
        return null
    }

    private fun parseMilestoneShortcut(lower: String): VoiceCommand.OpenMilestoneStone? {
        if (OPEN_TOP_SINGER_STONE_REGEX.matches(lower)) return VoiceCommand.OpenMilestoneStone("artist")
        if (OPEN_TOP_SONG_STONE_REGEX.matches(lower)) return VoiceCommand.OpenMilestoneStone("anthem")
        if (OPEN_PLAYS_STONE_REGEX.matches(lower)) return VoiceCommand.OpenMilestoneStone("plays")
        if (OPEN_HOURS_STONE_REGEX.matches(lower)) return VoiceCommand.OpenMilestoneStone("hours")
        if (OPEN_MILESTONES_REGEX.matches(lower)) return VoiceCommand.OpenMilestoneStone(null)
        return null
    }

    private fun parseSleepAndTimerCommand(lower: String): VoiceCommand? {
        if (OPEN_TIMER_REGEX.matches(lower)) {
            return VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.SLEEP_TIMER)
        }
        if (CHECK_TIMER_STATUS_REGEX.matches(lower)) return VoiceCommand.CheckSleepTimerStatus
        if (PAUSE_TIMER_REGEX.matches(lower)) return VoiceCommand.PauseSleepTimer
        if (RESUME_TIMER_REGEX.matches(lower)) return VoiceCommand.ResumeSleepTimer
        if (CANCEL_TIMER_REGEX.matches(lower)) return VoiceCommand.CancelSleepTimer
        if (SLEEP_AFTER_TRACK_REGEX.matches(lower)) return VoiceCommand.SleepAfterCurrentTrack

        // Timer behavior toggles & inactivity detection
        parseSleepInactivityDetection(lower)?.let { return it }
        parseSleepFadeOut(lower)?.let { return it }
        parseSleepFinishCurrentSong(lower)?.let { return it }

        // "stop after 5 songs", "pause after 3 tracks", "set timer to 5 songs"
        if (SONG_COUNT_TRIGGER_REGEX.containsMatchIn(lower)) {
            SONG_COUNT_TIMER_REGEX.find(lower)?.let { match ->
                val count = parseSpokenNumber(match.groupValues[1])
                if (count != null && count in 1..100) {
                    return VoiceCommand.SetSleepTimerSongs(count)
                }
            }
        }

        val mentionsTimerContext =
            lower.contains("sleep timer") ||
                lower.contains("sleep") ||
                lower.contains("timer") ||
                lower.contains("stop music") ||
                lower.contains("stop playing") ||
                lower.contains("pause music") ||
                lower.contains("turn off music")
        if (!mentionsTimerContext) return null

        // "add 10 minutes to timer", "extend timer by 15 minutes"
        if (ADD_TIMER_HINT_REGEX.containsMatchIn(lower)) {
            extractDurationMinutes(lower)?.let { mins ->
                return VoiceCommand.AddSleepTimerMinutes(mins)
            }
        }

        // "stop music at 11:30 pm", "set timer for 11 pm", "sleep at midnight"
        parseClockTimeTarget(lower)?.let { return it }

        // "set timer to 30 minutes", "sleep timer 1 hour 15 minutes", "set timer to 20"
        extractDurationMinutes(lower)?.let { mins ->
            return VoiceCommand.SetSleepTimer(mins)
        }
        BARE_TIMER_NUMBER_REGEX.matchEntire(lower)?.let { match ->
            val mins = parseSpokenNumber(match.groupValues[1])
            if (mins != null && mins in 1..240) {
                return VoiceCommand.SetSleepTimer(mins)
            }
        }
        return null
    }

    private fun parseSleepInactivityDetection(lower: String): VoiceCommand.SetSleepInactivityDetection? {
        val mentionsDetection =
            lower.contains("inactivity") ||
                lower.contains("sleep detection") ||
                lower.contains("idle detection") ||
                lower.contains("auto sleep") ||
                Regex("""\bdetection\b""").containsMatchIn(lower)
        if (!mentionsDetection) return null

        val off = OFF_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" off")
        val on = ON_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" on")
        val mins = extractDurationMinutes(lower) ?: BARE_TRAILING_NUMBER_REGEX.find(lower)
            ?.groupValues
            ?.getOrNull(1)
            ?.let(::parseSpokenNumber)

        if (mins != null) {
            return VoiceCommand.SetSleepInactivityDetection(
                enabled = if (off) false else true,
                minutes = mins.coerceIn(5, 180),
            )
        }
        if (off) return VoiceCommand.SetSleepInactivityDetection(enabled = false)
        if (on) return VoiceCommand.SetSleepInactivityDetection(enabled = true)
        return VoiceCommand.SetSleepInactivityDetection(enabled = null)
    }

    private fun parseSleepFadeOut(lower: String): VoiceCommand.SetSleepFadeOut? {
        if (!lower.contains("fade out") && !lower.contains("fade-out") && !lower.contains("gentle fade")) {
            return null
        }
        val off = OFF_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" off")
        val on = ON_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" on")
        return when {
            off -> VoiceCommand.SetSleepFadeOut(false)
            on -> VoiceCommand.SetSleepFadeOut(true)
            else -> VoiceCommand.SetSleepFadeOut(null)
        }
    }

    private fun parseSleepFinishCurrentSong(lower: String): VoiceCommand.SetSleepFinishCurrentSong? {
        if (lower == "stop immediately when timer ends" || lower == "stop immediately on timer") {
            return VoiceCommand.SetSleepFinishCurrentSong(false)
        }
        val mentionsFinish =
            lower.contains("finish current song") ||
                lower.contains("finish the song") ||
                lower.contains("finish last song") ||
                lower.contains("finish song on expiry")
        if (!mentionsFinish) return null
        val off = OFF_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" off")
        val on = ON_VERB_REGEX.containsMatchIn(lower) || lower.endsWith(" on")
        return when {
            off -> VoiceCommand.SetSleepFinishCurrentSong(false)
            on -> VoiceCommand.SetSleepFinishCurrentSong(true)
            else -> VoiceCommand.SetSleepFinishCurrentSong(null)
        }
    }

    private fun extractDurationMinutes(lower: String): Int? {
        if (lower.contains("half an hour") || lower.contains("half hour")) return 30
        if (Regex("""\b(?:an?|one)\s+and\s+(?:a\s+)?half\s+hours?\b""").containsMatchIn(lower)) return 90
        val hours = HOUR_REGEX.find(lower)?.let { parseSpokenNumber(it.groupValues[1]) } ?: 0
        val mins = MINUTE_REGEX.find(lower)?.let { parseSpokenNumber(it.groupValues[1]) } ?: 0
        val total = hours * 60 + mins
        return if (total > 0) total.coerceIn(1, 240) else null
    }

    private fun parseClockTimeTarget(lower: String): VoiceCommand.SetSleepTimerUntilTime? {
        if (Regex("""\bmidnight\b""").containsMatchIn(lower)) {
            return VoiceCommand.SetSleepTimerUntilTime(0, 0, meridiemSpecified = true)
        }
        if (Regex("""\bnoon\b""").containsMatchIn(lower)) {
            return VoiceCommand.SetSleepTimerUntilTime(12, 0, meridiemSpecified = true)
        }
        CLOCK_COLON_REGEX.find(lower)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return null
            val min = match.groupValues[2].toIntOrNull() ?: return null
            if (rawHour !in 0..23 || min !in 0..59) return null
            val meridiem = match.groupValues[3].replace(".", "").lowercase()
            return buildClockTarget(rawHour, min, meridiem, lower)
        }
        CLOCK_AT_HOUR_REGEX.find(lower)?.let { match ->
            val hourToken = match.groupValues[1].ifBlank { match.groupValues[3] }
            val rawHour = parseSpokenNumber(hourToken) ?: return null
            if (rawHour !in 0..23) return null
            val meridiem = match.groupValues[2].ifBlank { match.groupValues[4] }.replace(".", "").lowercase()
            return buildClockTarget(rawHour, 0, meridiem, lower)
        }
        return null
    }

    private fun buildClockTarget(
        rawHour: Int,
        minute: Int,
        meridiem: String,
        fullLower: String,
    ): VoiceCommand.SetSleepTimerUntilTime {
        val normalizedPeriod = meridiem.trim()
        val hasNightHint = fullLower.contains("tonight") ||
            fullLower.contains("at night") ||
            fullLower.contains("in the evening")
        val hasMorningHint = fullLower.contains("in the morning")
        return when {
            rawHour >= 13 || rawHour == 0 ->
                VoiceCommand.SetSleepTimerUntilTime(rawHour, minute, meridiemSpecified = true)
            normalizedPeriod == "pm" || hasNightHint -> {
                val h24 = if (rawHour == 12) 12 else rawHour + 12
                VoiceCommand.SetSleepTimerUntilTime(h24, minute, meridiemSpecified = true)
            }
            normalizedPeriod == "am" || hasMorningHint -> {
                val h24 = if (rawHour == 12) 0 else rawHour
                VoiceCommand.SetSleepTimerUntilTime(h24, minute, meridiemSpecified = true)
            }
            else ->
                VoiceCommand.SetSleepTimerUntilTime(rawHour, minute, meridiemSpecified = false)
        }
    }

    private fun parseSpokenNumber(token: String): Int? {
        token.toIntOrNull()?.let { return it }
        return NUMBER_WORDS[token.lowercase()]
    }

    private val TRAILING_PUNCTUATION = Regex("""[.!?]+$""")
    private val MULTI_SPACE = Regex("""\s+""")
    private val LEADING_POLITE_REGEX = Regex(
        """^(?:(?:hey|ok|okay|hi)\s+)?(?:aura\s*music|aura)\s*,?\s*|^(?:can\s+you\s+|could\s+you\s+|would\s+you\s+|please\s+|just\s+|go\s+ahead\s+and\s+)+""",
        RegexOption.IGNORE_CASE,
    )
    private val TRAILING_POLITE_REGEX = Regex(
        """(?:\s+(?:please|for\s+me|right\s+now|now|on\s+aura\s*music|in\s+aura\s*music))+$""",
        RegexOption.IGNORE_CASE,
    )
    private val LEADING_QUERY_FILLER_REGEX = Regex(
        """^(?:some\s+|any\s+|songs\s+(?:by|of|from)\s+|music\s+(?:by|of|from)\s+|tracks\s+(?:by|of|from)\s+)""",
        RegexOption.IGNORE_CASE,
    )

    private val PAUSE_REGEX = Regex("""^(?:pause|stop|hold\s+on)(?:\s+(?:the\s+|this\s+|current\s+)?(?:song|track|music|playback|playing|it))?$|^(?:song|music)\s+(?:stop|pause|aapu)$|^(?:band\s+karo|ruko|aapu|paata\s+aapu)$""")
    private val RESUME_REGEX = Regex("""^(?:resume|continue|unpause|start)(?:\s+(?:the\s+|this\s+)?(?:song|track|music|playback|playing))?$|^play\s+(?:the\s+)?(?:music|song)$|^(?:song|music)\s+(?:start|continue|resume|play|play\s+chey|chalu)$|^(?:chalu\s+karo|play\s+chey)$""")
    private val NEXT_REGEX = Regex("""^(?:skip|next|change)(?:\s+(?:to\s+)?(?:the\s+|this\s+|current\s+)?(?:next\s+)?(?:song|track|music|one))?$|^play\s+(?:the\s+)?(?:next|another)(?:\s+(?:song|track|one))?$|^another\s+(?:song|track|one)$|^(?:song|music|paata)\s+(?:change|marchu)$|^(?:next\s+song\s+pettu|agla\s+gaana|gaana\s+badlo)$""")
    private val PREVIOUS_REGEX = Regex("""^(?:go\s+back|back|previous(?:\s+(?:the\s+|this\s+)?(?:song|track|one))?)$|^(?:play|go\s+to)\s+(?:the\s+)?(?:previous|last|old)\s+(?:song|track|one)$|^(?:the\s+)?(?:last|previous|old)\s+(?:song|track)$|^(?:back|previous)\s+song$|^(?:pichla\s+gaana|mundu\s+paata)$""")
    private val RESTART_REGEX = Regex("""^(?:restart|replay)(?:\s+(?:the\s+|this\s+|current\s+)?(?:song|track))?$|^play\s+(?:this\s+|the\s+)?(?:song\s+|track\s+)?again$|^again\s+play(?:\s+(?:this|the)\s+(?:song|track))?$|^once\s+more$|^one\s+more\s+time$|^(?:start|play)\s+(?:from\s+)?(?:the\s+)?(?:start|starting|beginning|first|zero)$|^from\s+(?:the\s+)?(?:start|starting|beginning|first)$|^start\s+over$|^(?:malli\s+play(?:\s+chey)?|phir\s+se\s+chalao)$""")
    private val NOW_PLAYING_REGEX = Regex("""^(?:what(?:'s|\s+is)?\s+(?:playing|this\s+song|the\s+song|the\s+current\s+song)|which\s+song\s+is\s+(?:this|playing)|what\s+song\s+is\s+(?:this|playing)|who\s+(?:sings|is\s+singing)\s+(?:this|it)|current\s+song|what\s+am\s+i\s+listening\s+to)$""")

    private val LIKE_SONG_REGEX = Regex("""^(?:like|love|favorite|favourite)(?:\s+(?:this|the|current))?(?:\s+(?:song|track))?$|^add(?:\s+(?:this|the|current))?\s+(?:song|track)\s+to\s+(?:liked|favorites|favourites|my\s+likes)$""")
    private val UNLIKE_SONG_REGEX = Regex("""^(?:unlike|dislike|remove\s+like|unfavorite|unfavourite)(?:\s+(?:this|the|current))?(?:\s+(?:song|track))?$""")
    private val ADD_TO_PLAYLIST_EMPTY_REGEX = Regex("""^(?:add|save|put)(?:\s+(?:this|the|current))?(?:\s+(?:song|track))?\s+to\s+(?:a\s+|my\s+)?playlist$""")
    private val ADD_TO_NAMED_PLAYLIST_REGEX = Regex(
        """^(?:add|save|put)(?:\s+(?:this|the|current))?(?:\s+(?:song|track))?\s+to\s+(?:my\s+|the\s+)?(?:playlist\s+)?(.+?)(?:\s+playlist)?$""",
        RegexOption.IGNORE_CASE,
    )
    private val DOWNLOAD_SONG_REGEX = Regex("""^(?:download|save)(?:\s+(?:this|the|current))?\s+(?:song|track)(?:\s+offline)?$""")
    private val CLEAR_QUEUE_REGEX = Regex("""^clear(?:\s+(?:the|my|up\s+next))?\s+queue$""")
    private val START_RADIO_REGEX = Regex("""^(?:start|play)(?:\s+(?:a|the|this))?\s+(?:song\s+)?radio$|^play\s+similar\s+(?:songs|tracks|music)$""")

    private val LIKED_PLAY_REGEX = Regex("""^(?:play|shuffle)(?:\s+my)?\s+(?:liked|favorite|favourite)(?:\s+(?:songs|tracks|music|playlist))?$""")
    private val DOWNLOADS_PLAY_REGEX = Regex("""^(?:play|shuffle)(?:\s+my)?\s+(?:downloaded\s+(?:songs|tracks|music)|downloads|offline\s+(?:songs|tracks|music))$""")
    private val PLAYLIST_MY_REGEX = Regex("""^(?:play|shuffle)\s+my\s+(.+?)\s+playlist$""", RegexOption.IGNORE_CASE)
    private val PLAYLIST_NAMED_REGEX = Regex("""^(?:play|shuffle)\s+(?:the\s+)?playlist\s+(.+)$""", RegexOption.IGNORE_CASE)

    private val SUPERMIX_REGEX = Regex("""^(?:play|start|shuffle)(?:\s+my)?\s+supermix$""")
    private val DISCOVER_MIX_REGEX = Regex("""^(?:play|start|shuffle)(?:\s+my)?\s+discover\s+mix$""")
    private val NEW_RELEASE_MIX_REGEX = Regex("""^(?:play|start|shuffle)(?:\s+my)?\s+new\s+release\s+mix$""")
    private val MOOD_MUSIC_REGEX = Regex(
        """^(?:play|start|shuffle|put\s+on)\s+(?:some\s+|my\s+)?(.+?)\s+(?:music|songs|tracks|vibes|mix|mood)$""",
        RegexOption.IGNORE_CASE,
    )
    private val ALBUM_PREFIX_REGEX = Regex("""^(?:play|shuffle|listen\s+to)\s+(?:the\s+)?album\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val ALBUM_SUFFIX_REGEX = Regex("""^(?:play|shuffle)\s+(.+?)\s+album$""", RegexOption.IGNORE_CASE)
    private val ARTIST_PREFIX_REGEX = Regex(
        """^(?:play|shuffle)\s+(?:(?:the\s+)?artist\s+|(?:some\s+|top\s+|best\s+)?(?:songs|tracks|music)\s+(?:by|from|of)\s+)(.+)$""",
        RegexOption.IGNORE_CASE,
    )
    private val ARTIST_SONGS_SUFFIX_REGEX = Regex(
        """^(?:play|shuffle)\s+(.+?)\s+(?:top\s+|best\s+)?(?:songs|tracks)$""",
        RegexOption.IGNORE_CASE,
    )
    private val KNOWN_MOOD_KEYWORDS = setOf(
        "workout", "gym", "chill", "relax", "relaxing", "focus", "study", "sleep",
        "party", "sad", "happy", "lofi", "lo-fi", "romantic", "commute", "energy",
        "energetic", "feel good", "late night", "ambient", "meditation", "running",
    )
    private val NON_ARTIST_COLLECTION_WORDS = setOf(
        "liked", "favorite", "favourite", "downloaded", "offline", "next", "all",
    )

    private val SEEK_FORWARD_REGEX = Regex("""^(?:skip\s+song|skip\s+forward|skip\s+ahead|skip|fast\s+forward|forward|seek\s+forward|seek|jump\s+forward|jump|move\s+song|move\s+forward|move|go\s+forward|go\s+front|front|push|next)(?:\s+(?:the\s+|this\s+)?(?:song|track))?(?:\s+(?:by|to|ahead|forward))?\s+(\d+|five|ten|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|one|two|three)\s*(sec|secs|second|seconds|min|mins|minute|minutes)(?:\s+(?:forward|ahead|front))?$""")
    private val SEEK_BACK_REGEX = Regex("""^(?:rewind|skip\s+back|seek\s+back|go\s+back|back|jump\s+back|move\s+back|reverse|song\s+back)(?:\s+(?:the\s+|this\s+)?(?:song|track))?(?:\s+(?:by|back))?\s+(\d+|five|ten|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|one|two|three)\s*(sec|secs|second|seconds|min|mins|minute|minutes)(?:\s+back)?$""")
    private val SEEK_PERCENT_REGEX = Regex("""^(?:skip|jump|go|seek|move|play\s+from)(?:\s+(?:song|track))?\s+(?:to\s+)?(\d+|ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)\s*(?:%|percent)$""")
    private val SEEK_MIN_SEC_REGEX = Regex("""^(?:skip|jump|go|seek|play\s+from)(?:\s+(?:song|track))?\s+(?:to\s+|at\s+)?(\d+)\s*(?::|min|mins|minute|minutes)\s*(\d{1,2})\s*(?:sec|secs|second|seconds)?$""")
    private val SEEK_SINGLE_TIME_REGEX = Regex("""^(?:go\s+to|jump\s+to|play\s+from|seek\s+to|skip\s+to)\s+(\d+|ten|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|one|two|three)\s*(sec|secs|second|seconds|min|mins|minute|minutes)$""")
    private val TIME_REMAINING_REGEX = Regex("""^(?:how\s+much\s+time(?:\s+is)?\s+left|time\s+left|time\s+remaining|song\s+duration|how\s+long\s+is\s+this\s+song|song\s+length)$""")
    private val TRANSLATE_LYRICS_ON_REGEX = Regex("""^(?:translate\s+lyrics|lyrics\s+translate|bilingual\s+lyrics|turn\s+on\s+translation|enable\s+translation|english\s+lyrics)$""")
    private val TRANSLATE_LYRICS_OFF_REGEX = Regex("""^(?:turn\s+off\s+translation|disable\s+translation|stop\s+translation|original\s+lyrics)$""")
    private val AUTOPLAY_ON_REGEX = Regex("""^(?:autoplay\s+on|turn\s+on\s+autoplay|enable\s+autoplay|keep\s+playing\s+similar(?:\s+songs)?)$""")
    private val AUTOPLAY_OFF_REGEX = Regex("""^(?:autoplay\s+off|turn\s+off\s+autoplay|disable\s+autoplay|stop\s+autoplay)$""")
    private val NOTHING_ON_REGEX = Regex("""^(?:nothing\s+(?:os\s+)?mode|nothing\s+theme|enable\s+nothing\s+(?:os\s+)?mode|turn\s+on\s+nothing\s+(?:os\s+)?mode|pitch\s+black(?:\s+mode|\s+theme)?)$""")
    private val NOTHING_OFF_REGEX = Regex("""^(?:disable\s+nothing\s+(?:os\s+)?mode|turn\s+off\s+nothing\s+(?:os\s+)?mode|normal\s+theme|default\s+theme)$""")
    private val SPEED_EXACT_REGEX = Regex("""^(?:set\s+)?(?:playback\s+)?speed(?:\s+to)?\s+(\d+(?:\.\d+)?)x?$""")
    private val VOLUME_DELTA_PERCENT_REGEX = Regex("""^(?:increase|raise|boost|decrease|reduce|lower|turn\s+up|turn\s+down|volume\s+up|volume\s+down)(?:\s+the)?(?:\s+volume|\s+sound)?(?:\s+by)?\s+(\d+|ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)\s*(?:%|percent)?$""")
    private val VOLUME_PERCENT_REGEX = Regex("""^(?:(?:set|put|make|change|keep)\s+)?(?:the\s+)?(?:volume|sound|music\s+volume)(?:\s+(?:to|at))?\s+(\d+|zero|ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety|hundred)\s*(?:%|percent)?$""")
    private val VOLUME_PERCENT_PREFIX_REGEX = Regex("""^(?:set\s+)?(\d+|zero|ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety|hundred)\s*(?:%|percent)\s+(?:volume|sound)$""")
    private fun parseSaveQueueAsPlaylist(cleaned: String, lower: String): VoiceCommand.SaveQueueAsPlaylist? {
        val m = SAVE_QUEUE_PLAYLIST_REGEX.matchEntire(cleaned) ?: return null
        val name = m.groupValues.getOrNull(1)?.trim()?.trim('.', ',', '!', '?').orEmpty()
        return if (name.isNotBlank()) VoiceCommand.SaveQueueAsPlaylist(name) else null
    }

    private fun parseCreatePlaylist(cleaned: String, lower: String): VoiceCommand.CreatePlaylist? {
        val m = CREATE_PLAYLIST_REGEX.matchEntire(cleaned) ?: return null
        val name = m.groupValues.getOrNull(1)?.trim()?.trim('.', ',', '!', '?').orEmpty()
        return if (name.isNotBlank()) VoiceCommand.CreatePlaylist(name) else null
    }

    private val STOP_LISTENING_REGEX = Regex("""^(?:stop\s+listening|mic\s+off|turn\s+off\s+(?:the\s+)?mic|cancel\s+voice|never\s*mind|close\s+mic)$""")
    private val SONG_DETAILS_REGEX = Regex("""^(?:who\s+sings?\s+(?:this|it)(?:\s+song)?|who\s+is\s+(?:the\s+)?singer|singer(?:\s+name)?|artist(?:\s+name)?|which\s+(?:album|movie)(?:\s+is\s+this(?:\s+from)?)?|what\s+(?:album|movie)\s+is\s+this(?:\s+from)?|song\s+(?:info|details)|tell\s+me\s+about\s+this\s+song|ee\s+paata\s+evaru|ye\s+gaana\s+kis\s+movie\s+ka\s+hai)$""")
    private val UP_NEXT_ANNOUNCE_REGEX = Regex("""^(?:what(?:'s|\s+is)(?:\s+up)?\s+next|who(?:'s|\s+is)\s+up\s+next|next\s+(?:three|3|few)\s+songs?|upcoming\s+songs?|tell\s+me\s+what(?:'s|\s+is)\s+next|read\s+(?:the\s+)?queue|queue\s+check)$""")
    private val MORE_THIS_ARTIST_REGEX = Regex("""^(?:more\s+(?:songs?\s+)?(?:from|by)\s+this\s+(?:artist|singer)|play\s+this\s+(?:artist|singer)|songs?\s+(?:by|from)\s+this\s+(?:artist|singer)|more\s+like\s+this\s+artist)$""")
    private val PLAY_THIS_ALBUM_REGEX = Regex("""^(?:play\s+this\s+(?:album|movie)|more\s+(?:songs?\s+)?from\s+this\s+(?:album|movie)|full\s+album)$""")
    private val REMOVE_NEXT_QUEUE_REGEX = Regex("""^(?:remove|delete|drop)\s+(?:the\s+)?next\s+(?:song|track)(?:\s+from\s+(?:the\s+)?queue)?$""")
    private val REMOVE_CURRENT_QUEUE_REGEX = Regex("""^(?:remove|delete|drop)\s+(?:this|the\s+current)\s+(?:song|track)\s+from\s+(?:the\s+)?queue$|^(?:remove|delete)\s+from\s+(?:the\s+)?queue$""")
    private val DELETE_DOWNLOAD_REGEX = Regex("""^(?:delete|remove)\s+(?:this|the|current)\s+(?:download|downloaded\s+song|offline\s+song)$""")
    private val SAVE_QUEUE_PLAYLIST_REGEX = Regex("""^(?:save|export)\s+(?:this\s+|the\s+|my\s+)?queue\s+(?:as|to)\s+(?:a\s+)?(?:playlist\s+)?(.+)$""", RegexOption.IGNORE_CASE)
    private val CREATE_PLAYLIST_REGEX = Regex("""^(?:create|make|start)\s+(?:a\s+)?(?:new\s+)?playlist(?:\s+called|\s+named)?\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val BASS_BOOST_ON_REGEX = Regex("""^(?:bass\s+boost\s+on|turn\s+on\s+bass(?:\s+boost)?|enable\s+bass(?:\s+boost)?|more\s+bass|extra\s+bass|boost\s+bass|bass\s+penchu|bass\s+badhao)$""")
    private val BASS_BOOST_OFF_REGEX = Regex("""^(?:bass\s+boost\s+off|turn\s+off\s+bass(?:\s+boost)?|disable\s+bass(?:\s+boost)?|less\s+bass|normal\s+bass|bass\s+tagginchu|bass\s+kam\s+karo)$""")
    private val SLOWED_REVERB_REGEX = Regex("""^(?:slowed(?:\s+and|\s*&)?\s+reverb|slow\s+reverb|lofi\s+slow|slow\s+mode|reverb\s+mode)$""")
    private val NIGHTCORE_REGEX = Regex("""^(?:night\s*core|speed\s+up(?:\s+mode)?|sped\s+up(?:\s+mode)?|fast\s+mode)$""")
    private val NORMAL_PLAYBACK_REGEX = Regex("""^(?:normal\s+playback|reset\s+playback|reset\s+speed|original\s+speed)$""")
    private val DATA_SAVER_QUALITY_REGEX = Regex("""^(?:data\s+saver(?:\s+on)?|low\s+data(?:\s+mode)?|standard\s+quality|low\s+quality(?:\s+audio)?|save\s+data)$""")
    private val HIGH_QUALITY_REGEX = Regex("""^(?:high\s+quality(?:\s+audio)?|normal\s+quality|audio\s+quality\s+high)$""")
    private val LOSSLESS_QUALITY_REGEX = Regex("""^(?:lossless\s+quality|max\s+quality|ultra\s+quality|flac\s+quality|audio\s+quality\s+lossless)$""")

    private val QUIT_APP_REGEX = Regex("""^(?:quit|close|exit|shut\s*down|turn\s+off|stop\s+and\s+close)(?:\s+the)?(?:\s+app|\s+auramusic|\s+aura\s+music|\s+music)?$|^(?:app\s+close\s+chey|app\s+band\s+karo|close\s+chey)$""")
    private val VOICE_HELP_REGEX = Regex("""^(?:help|what\s+can\s+you\s+do|voice\s+commands|show\s+commands|commands\s+list|commands)$""")
    private val SHARE_SONG_REGEX = Regex("""^(?:share|send)(?:\s+(?:this|the|current))?\s+(?:song|track|music|link)$""")
    private val CROSSFADE_REGEX = Regex("""^(?:set\s+)?(?:crossfade|automix)(?:\s+to)?\s+(\d+|one|two|three|four|five|six|seven|eight|nine|ten|twelve)\s*(?:sec|secs|second|seconds)?$""")
    private val DARK_THEME_REGEX = Regex("""^(?:dark\s+theme|dark\s+mode|switch\s+to\s+dark(?:\s+mode|\s+theme)?)$""")
    private val LIGHT_THEME_REGEX = Regex("""^(?:light\s+theme|light\s+mode|switch\s+to\s+light(?:\s+mode|\s+theme)?)$""")
    private val SYSTEM_THEME_REGEX = Regex("""^(?:system\s+theme|auto\s+theme|follow\s+system(?:\s+theme)?)$""")
    private val GLASS_ON_REGEX = Regex("""^(?:glass\s+mode(?:\s+on)?|liquid\s+glass(?:\s+on)?|enable\s+(?:liquid\s+)?glass|turn\s+on\s+blur)$""")
    private val GLASS_OFF_REGEX = Regex("""^(?:glass\s+mode\s+off|liquid\s+glass\s+off|disable\s+(?:liquid\s+)?glass|turn\s+off\s+blur)$""")
    private val VIDEO_MODE_ON_REGEX = Regex("""^(?:video\s+mode|play\s+video|watch\s+video|switch\s+to\s+video|show\s+video)$""")
    private val AUDIO_ONLY_REGEX = Regex("""^(?:audio\s+mode|audio\s+only|song\s+only|switch\s+to\s+audio|music\s+only)$""")
    private val HIRES_AUDIO_REGEX = Regex("""^(?:hi\s*-?\s*res\s+audio|studio\s+audio|hq\s+audio|lossless\s+audio|best\s+quality(?:\s+audio)?)$""")
    private val PERF_ON_REGEX = Regex("""^(?:battery\s+saver|performance\s+mode|smooth\s+mode|low\s+power\s+mode|reduce\s+animation(?:\s+on)?)$""")
    private val PERF_OFF_REGEX = Regex("""^(?:normal\s+mode|performance\s+mode\s+off|full\s+animation(?:s)?)$""")

    private val OPEN_EQ_REGEX = Regex("""^(?:open|show|go\s+to|take\s+me\s+to|switch\s+to)?\s*(?:the\s+)?(?:equalizer|eq)(?:\s+page|\s+screen)?$""")
    private val OPEN_PARTY_REGEX = Regex("""^(?:open|show|start|go\s+to|take\s+me\s+to)?\s*(?:the\s+)?(?:party(?:\s+mode)?|listen\s+together)(?:\s+page|\s+screen)?$""")
    private val NAVIGATION_ROUTES = listOf(
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:the\s+)?home(?:\s+page|\s+screen|\s+tab)?$""") to VoiceCommand.VoiceDestination.HOME,
        Regex("""^(?:home\s+page|home\s+screen)$""") to VoiceCommand.VoiceDestination.HOME,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:the\s+)?(?:explore|discover)(?:\s+page|\s+screen|\s+tab)?$""") to VoiceCommand.VoiceDestination.EXPLORE,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?library(?:\s+page|\s+screen|\s+tab)?$""") to VoiceCommand.VoiceDestination.LIBRARY,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:the\s+)?search(?:\s+page|\s+screen|\s+tab)?$""") to VoiceCommand.VoiceDestination.SEARCH,
        Regex("""^search\s+(?:page|screen|tab)$""") to VoiceCommand.VoiceDestination.SEARCH,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:the\s+)?download\s+manager(?:\s+page|\s+screen)?$|^(?:open|show)\s+active\s+downloads$""") to VoiceCommand.VoiceDestination.DOWNLOAD_MANAGER,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?(?:downloads|downloaded(?:\s+songs|\s+music|\s+tracks)?|offline\s+music)(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.DOWNLOADS,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?(?:liked\s+(?:songs|music|tracks)|favorites|favourites)(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.LIKED_SONGS,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?(?:local\s+(?:music|songs|files|tracks)|device\s+music)(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.LOCAL_MUSIC,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?(?:listening\s+)?history(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.HISTORY,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:my\s+|the\s+)?(?:replay|stats|milestones|listening\s+stats)(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.REPLAY,
        Regex("""^(?:open|go\s+to|show|take\s+me\s+to|switch\s+to)\s+(?:the\s+|app\s+)?(?:settings|preferences)(?:\s+page|\s+screen)?$""") to VoiceCommand.VoiceDestination.SETTINGS,
        Regex("""^(?:open|show|go\s+to|expand)\s+(?:the\s+)?(?:player|now\s+playing|full\s+player)(?:\s+screen)?$""") to VoiceCommand.VoiceDestination.PLAYER,
        Regex("""^(?:(?:open|show|go\s+to|see|view)\s+)?(?:the\s+|song\s+)?lyrics(?:\s+view|\s+screen|\s+open)?$""") to VoiceCommand.VoiceDestination.LYRICS,
        Regex("""^(?:(?:open|show|go\s+to|see|view)\s+)?(?:the\s+|my\s+)?(?:queue|up\s+next|next\s+songs?|coming\s+next)(?:\s+view|\s+screen|\s+list|\s+open)?$|^(?:what(?:'s|\s+is)\s+next|queue\s+open|next\s+song\s+list)$""") to VoiceCommand.VoiceDestination.QUEUE,
        Regex("""^(?:open|show|start|go\s+to)\s+(?:the\s+)?dj(?:\s+mode|\s+decks|\s+console)?$""") to VoiceCommand.VoiceDestination.DJ_MODE,
    )
    private val OPEN_TIMER_REGEX = Regex("""^(?:open|show|go\s+to)\s+(?:the\s+)?(?:sleep\s+)?timer(?:\s+sheet|\s+page|\s+screen)?$|^sleep\s+timer$""")
    private val CHECK_TIMER_STATUS_REGEX = Regex(
        """^(?:check|what(?:'s|\s+is))\s+(?:the\s+)?(?:sleep\s+)?timer(?:\s+status)?$|^(?:how\s+much\s+time(?:\s+is)?\s+left(?:\s+on\s+(?:the\s+)?(?:sleep\s+)?timer)?|how\s+many\s+(?:songs|tracks)(?:\s+are)?\s+left(?:\s+on\s+(?:the\s+)?(?:sleep\s+)?timer)?|(?:sleep\s+)?timer\s+status|when\s+(?:will|does)\s+(?:the\s+)?(?:sleep\s+timer|music)\s+stop|is\s+(?:the\s+)?(?:sleep\s+timer|(?:sleep\s+|inactivity\s+)?detection)\s+(?:on|active|enabled))\??$""",
    )
    private val OPEN_TOP_SINGER_STONE_REGEX = Regex("""^(?:open|show|view)\s+(?:my\s+)?top\s+(?:singer|artist)(?:\s+stone|\s+card|\s+milestone)?$""")
    private val OPEN_TOP_SONG_STONE_REGEX = Regex("""^(?:open|show|view)\s+(?:my\s+)?top\s+(?:song|anthem)(?:\s+stone|\s+card|\s+milestone)?$""")
    private val OPEN_PLAYS_STONE_REGEX = Regex("""^(?:open|show|view)\s+(?:my\s+)?plays(?:\s+stone|\s+milestone)$""")
    private val OPEN_HOURS_STONE_REGEX = Regex("""^(?:open|show|view)\s+(?:my\s+)?hours(?:\s+stone|\s+milestone)$""")
    private val OPEN_MILESTONES_REGEX = Regex("""^(?:open|show|view)\s+(?:my\s+)?(?:listening\s+)?(?:milestone(?:\s+stones?)?|milestones|stones)(?:\s+card|\s+cards)?$""")
    private val PAUSE_TIMER_REGEX = Regex("""^pause\s+(?:the\s+)?(?:sleep\s+)?timer$""")
    private val RESUME_TIMER_REGEX = Regex("""^(?:resume|unpause|continue)\s+(?:the\s+)?(?:sleep\s+)?timer$""")
    private val VOICE_CLARITY_ON_REGEX = Regex("""^(?:turn\s+on|enable)\s+voice\s+clarity$|^voice\s+clarity\s+on$""")
    private val VOICE_CLARITY_OFF_REGEX = Regex("""^(?:turn\s+off|disable)\s+voice\s+clarity$|^voice\s+clarity\s+off$""")
    private val VOICE_CLARITY_TOGGLE_REGEX = Regex("""^(?:toggle\s+)?voice\s+clarity$""")
    private val SPATIAL_ON_REGEX = Regex("""^(?:turn\s+on|enable)\s+spatial(?:\s+audio)?$|^spatial(?:\s+audio)?\s+on$""")
    private val SPATIAL_OFF_REGEX = Regex("""^(?:turn\s+off|disable)\s+spatial(?:\s+audio)?$|^spatial(?:\s+audio)?\s+off$""")
    private val SPATIAL_TOGGLE_REGEX = Regex("""^(?:toggle\s+)?spatial\s+audio$""")

    private val SHUFFLE_ON_REGEX = Regex("""^(?:turn\s+on|enable)\s+shuffle$|^shuffle\s+on$""")
    private val SHUFFLE_OFF_REGEX = Regex("""^(?:turn\s+off|disable)\s+shuffle$|^shuffle\s+off$""")
    private val SHUFFLE_TOGGLE_REGEX = Regex("""^(?:toggle\s+)?shuffle(?:\s+mode|\s+queue)?$""")
    private val REPEAT_OFF_REGEX = Regex("""^(?:turn\s+off|disable|stop)\s+repeat(?:ing)?$|^repeat\s+off$""")
    private val REPEAT_ONE_REGEX = Regex("""^(?:repeat|loop)\s+(?:this\s+|the\s+)?(?:one|song|track)$""")
    private val REPEAT_ALL_REGEX = Regex("""^(?:repeat|loop)\s+(?:all|queue|playlist)$|^(?:turn\s+on|enable)\s+repeat$""")
    private val CANCEL_TIMER_REGEX = Regex("""^(?:cancel|stop|turn\s+off|disable|clear)\s+(?:the\s+)?(?:sleep\s+)?timer$|^cancel\s+sleep$""")
    private val SLEEP_AFTER_TRACK_REGEX = Regex("""^(?:sleep|stop(?:\s+music|\s+playing)?|pause(?:\s+music)?|turn\s+off(?:\s+music)?)\s+(?:at\s+the\s+end\s+of|after)\s+(?:this|the|current)\s+(?:song|track)$|^sleep\s+timer\s+(?:after|end\s+of)\s+(?:this|the)\s+(?:song|track)$""")
    private val ADD_TIMER_HINT_REGEX = Regex("""\b(?:add|extend|more|plus)\b""")
    private val SONG_COUNT_TRIGGER_REGEX = Regex("""\b(?:timer|sleep|stop|pause|turn\s+off)\b""")
    private val SONG_COUNT_TIMER_REGEX = Regex("""\b(\d+|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty)\s+(?:songs?|tracks?)\b""")
    private val BARE_TIMER_NUMBER_REGEX = Regex("""^(?:set\s+|open\s+)?(?:the\s+)?(?:sleep\s+)?timer\s+(?:for\s+|to\s+)?(\d+|one|two|three|five|ten|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|ninety|hundred)$""")
    private val BARE_TRAILING_NUMBER_REGEX = Regex("""\b(\d+|fifteen|thirty|forty-five|sixty)\b\s*$""")
    private val CLOCK_COLON_REGEX = Regex("""\b(\d{1,2})[:.](\d{2})\s*(a\.?m\.?|p\.?m\.?)?\b""")
    private val CLOCK_AT_HOUR_REGEX = Regex("""\b(?:at|until|till|by)\s+(\d{1,2}|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)\s*(a\.?m\.?|p\.?m\.?|o'clock)?\b|\b(\d{1,2})\s*(a\.?m\.?|p\.?m\.?|o'clock)\b""")
    private val ON_VERB_REGEX = Regex("""\b(?:turn\s+on|enable|activate|start)\b""")
    private val OFF_VERB_REGEX = Regex("""\b(?:turn\s+off|disable|deactivate|stop)\b""")

    private val PLAY_NEXT_SUFFIX_REGEX = Regex("""^play\s+(.+?)\s+next$""", RegexOption.IGNORE_CASE)
    private val QUEUE_WRAPPER = Regex("""^(?:add|put)\s+(.+?)\s+(?:to|in|on)\s+(?:the\s+)?(?:up\s+next|queue)$""", RegexOption.IGNORE_CASE)
    private val MINUTE_REGEX = Regex("""(\d+|one|two|three|four|five|six|seven|eight|nine|ten|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|ninety)\s*(?:min|mins|minute|minutes)\b""")
    private val HOUR_REGEX = Regex("""(\d+|an|one|two|three|four)\s*(?:hr|hrs|hour|hours)\b""")

    private val EQ_PRESET_PHRASES = listOf(
        "flat" to EqualizerPreset.FLAT,
        "acoustic" to EqualizerPreset.ACOUSTIC,
        "bass boost" to EqualizerPreset.BASS_BOOST,
        "bass cut" to EqualizerPreset.BASS_CUT,
        "vocal" to EqualizerPreset.VOCAL,
        "vocal boost" to EqualizerPreset.VOCAL,
        "treble boost" to EqualizerPreset.TREBLE_BOOST,
        "treble cut" to EqualizerPreset.TREBLE_CUT,
        "loudness" to EqualizerPreset.LOUDNESS,
        "spoken word" to EqualizerPreset.SPOKEN_WORD,
        "electronic" to EqualizerPreset.ELECTRONIC,
        "rock" to EqualizerPreset.ROCK,
        "hip hop" to EqualizerPreset.HIP_HOP,
        "jazz" to EqualizerPreset.JAZZ,
        "classical" to EqualizerPreset.CLASSICAL,
        "small speakers" to EqualizerPreset.SMALL_SPEAKERS,
        "late night" to EqualizerPreset.LATE_NIGHT,
    )

    private val NUMBER_WORDS = mapOf(
        "an" to 1,
        "one" to 1,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12,
        "fifteen" to 15,
        "twenty" to 20,
        "thirty" to 30,
        "forty" to 40,
        "forty-five" to 45,
        "fifty" to 50,
        "sixty" to 60,
        "seventy" to 70,
        "eighty" to 80,
        "ninety" to 90,
        "hundred" to 100,
    )

    private val SEARCH_PREFIXES = listOf("search for ", "search ", "find ", "look up ")
    private val QUEUE_PREFIXES = listOf("queue ", "enqueue ", "add ")
    private val PLAY_PREFIXES = listOf("play ", "listen to ", "put on ")
}
