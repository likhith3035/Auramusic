package com.music.bitchord.voice

import com.music.bitchord.playback.EqualizerPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuraVoiceCommandParserTest {

    @Test
    fun parsesTransportAndInfoCommands() {
        assertEquals(VoiceCommand.Pause, AuraVoiceCommandParser.parse("Pause music."))
        assertEquals(VoiceCommand.Pause, AuraVoiceCommandParser.parse("pause the song", defaultToSearch = true))
        assertEquals(VoiceCommand.Resume, AuraVoiceCommandParser.parse("resume"))
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("Skip this song!"))
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("skip the song", defaultToSearch = true))
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("can you play the next song please", defaultToSearch = true))
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("change the song"))
        assertEquals(VoiceCommand.Previous, AuraVoiceCommandParser.parse("previous track"))
        assertEquals(VoiceCommand.Previous, AuraVoiceCommandParser.parse("play the previous song"))
        assertEquals(VoiceCommand.Restart, AuraVoiceCommandParser.parse("restart the song"))
        assertEquals(VoiceCommand.AnnounceCurrentSong, AuraVoiceCommandParser.parse("what song is this?"))
    }

    @Test
    fun parsesArtistAlbumAndMoodQueries() {
        assertEquals(VoiceCommand.PlayArtist("Arijit Singh"), AuraVoiceCommandParser.parse("play some Arijit Singh songs"))
        assertEquals(VoiceCommand.PlayArtist("Arijit Singh"), AuraVoiceCommandParser.parse("play songs by Arijit Singh"))
        assertEquals(VoiceCommand.PlayArtist("The Weeknd", shuffle = true), AuraVoiceCommandParser.parse("shuffle artist The Weeknd"))
        assertEquals(VoiceCommand.PlayQuery("The Weeknd"), AuraVoiceCommandParser.parse("play The Weeknd"))
        assertEquals(VoiceCommand.PlayArtist("The Beatles"), AuraVoiceCommandParser.parse("play The Beatles songs"))
        assertEquals(VoiceCommand.PlayArtist("sid sriram"), AuraVoiceCommandParser.parse("play sid sriram top songs"))
        assertEquals(VoiceCommand.PlayAlbum("After Hours"), AuraVoiceCommandParser.parse("play album After Hours"))
        assertEquals(VoiceCommand.PlayAlbum("Dawn FM", shuffle = true), AuraVoiceCommandParser.parse("shuffle Dawn FM album"))
        assertEquals(VoiceCommand.PlayMoodOrMix("supermix"), AuraVoiceCommandParser.parse("play my Supermix"))
        assertEquals(VoiceCommand.PlayMoodOrMix("workout"), AuraVoiceCommandParser.parse("play some workout music"))
    }

    @Test
    fun parsesShuffleAndRepeatModes() {
        assertEquals(VoiceCommand.SetShuffle(true), AuraVoiceCommandParser.parse("turn on shuffle"))
        assertEquals(VoiceCommand.SetShuffle(false), AuraVoiceCommandParser.parse("shuffle off"))
        assertEquals(VoiceCommand.ToggleShuffle, AuraVoiceCommandParser.parse("shuffle"))
        assertEquals(VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.ONE), AuraVoiceCommandParser.parse("repeat one"))
        assertEquals(VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.ALL), AuraVoiceCommandParser.parse("repeat all"))
        assertEquals(VoiceCommand.SetRepeat(VoiceCommand.RepeatTarget.OFF), AuraVoiceCommandParser.parse("repeat off"))
    }

    @Test
    fun parsesSleepTimerNumericAndWordMinutes() {
        assertEquals(VoiceCommand.SetSleepTimer(20), AuraVoiceCommandParser.parse("set sleep timer for 20 minutes"))
        assertEquals(VoiceCommand.SetSleepTimer(15), AuraVoiceCommandParser.parse("set sleep timer fifteen minutes"))
        assertEquals(VoiceCommand.SetSleepTimer(60), AuraVoiceCommandParser.parse("stop music in an hour"))
        assertEquals(VoiceCommand.CancelSleepTimer, AuraVoiceCommandParser.parse("cancel sleep timer"))
    }

    @Test
    fun parsesPlayQueueAndSearchIntents() {
        assertEquals(VoiceCommand.PlayQuery("Starboy The Weeknd"), AuraVoiceCommandParser.parse("Play Starboy The Weeknd please"))
        assertEquals(VoiceCommand.QueueQuery("Daft Punk Get Lucky"), AuraVoiceCommandParser.parse("add Daft Punk Get Lucky to queue"))
        assertEquals(VoiceCommand.QueueQuery("Blinding Lights"), AuraVoiceCommandParser.parse("queue Blinding Lights"))
        assertEquals(VoiceCommand.SearchQuery("lo-fi beats"), AuraVoiceCommandParser.parse("search for lo-fi beats"))
    }

    @Test
    fun respectsDefaultSearchVsPlayForBarePhrases() {
        assertEquals(VoiceCommand.SearchQuery("Arijit Singh"), AuraVoiceCommandParser.parse("Arijit Singh", defaultToSearch = true))
        assertEquals(VoiceCommand.PlayQuery("Arijit Singh"), AuraVoiceCommandParser.parse("Arijit Singh", defaultToSearch = false))
        assertNull(AuraVoiceCommandParser.parse("   "))
        assertNull(AuraVoiceCommandParser.parse(null))
    }

    @Test
    fun parsesNavigationAndVoiceClarity() {
        assertEquals(VoiceCommand.OpenEqualizer, AuraVoiceCommandParser.parse("open equalizer"))
        assertEquals(VoiceCommand.OpenPartyMode, AuraVoiceCommandParser.parse("open party mode"))
        assertEquals(VoiceCommand.SetVoiceClarity(true), AuraVoiceCommandParser.parse("turn on voice clarity"))
        assertEquals(VoiceCommand.SetVoiceClarity(false), AuraVoiceCommandParser.parse("voice clarity off"))
    }

    @Test
    fun parsesLibraryPlaylistsAndTrackActions() {
        assertEquals(VoiceCommand.PlayLikedSongs(shuffle = false), AuraVoiceCommandParser.parse("play my liked songs"))
        assertEquals(VoiceCommand.PlayLikedSongs(shuffle = true), AuraVoiceCommandParser.parse("shuffle my liked songs"))
        assertEquals(VoiceCommand.PlayDownloads(shuffle = false), AuraVoiceCommandParser.parse("play my downloads"))
        assertEquals(VoiceCommand.PlayDownloads(shuffle = true), AuraVoiceCommandParser.parse("shuffle offline music"))
        assertEquals(VoiceCommand.PlayPlaylist("Gym Mix", shuffle = false), AuraVoiceCommandParser.parse("play my Gym Mix playlist"))
        assertEquals(VoiceCommand.PlayPlaylist("Chill Vibes", shuffle = true), AuraVoiceCommandParser.parse("shuffle playlist Chill Vibes"))
        assertEquals(VoiceCommand.PlayNextQuery("Starboy"), AuraVoiceCommandParser.parse("play Starboy next"))
        assertEquals(VoiceCommand.LikeCurrentSong(like = true), AuraVoiceCommandParser.parse("like this song"))
        assertEquals(VoiceCommand.LikeCurrentSong(like = false), AuraVoiceCommandParser.parse("unlike this song"))
        assertEquals(VoiceCommand.DownloadCurrentSong, AuraVoiceCommandParser.parse("download this song"))
        assertEquals(VoiceCommand.ClearQueue, AuraVoiceCommandParser.parse("clear the queue"))
        assertEquals(VoiceCommand.StartRadio, AuraVoiceCommandParser.parse("start radio"))
        assertEquals(VoiceCommand.AddToNamedPlaylist("Chill Vibes"), AuraVoiceCommandParser.parse("add this song to Chill Vibes playlist"))
        assertEquals(VoiceCommand.AddToNamedPlaylist(null), AuraVoiceCommandParser.parse("add this song to playlist"))
        assertEquals(VoiceCommand.SleepAfterCurrentTrack, AuraVoiceCommandParser.parse("sleep after this song"))
    }

    @Test
    fun parsesSeekDspSpeedAndVolume() {
        assertEquals(VoiceCommand.SeekRelative(30_000L), AuraVoiceCommandParser.parse("forward 30 seconds"))
        assertEquals(VoiceCommand.SeekRelative(-60_000L), AuraVoiceCommandParser.parse("rewind 1 minute"))
        assertEquals(VoiceCommand.SetSpatialAudio(true), AuraVoiceCommandParser.parse("turn on spatial audio"))
        assertEquals(VoiceCommand.SetSpatialAudio(false), AuraVoiceCommandParser.parse("spatial audio off"))
        assertEquals(VoiceCommand.SetEqualizerPreset(EqualizerPreset.BASS_BOOST), AuraVoiceCommandParser.parse("bass boost"))
        assertEquals(VoiceCommand.SetEqualizerPreset(EqualizerPreset.FLAT), AuraVoiceCommandParser.parse("set eq to flat"))
        assertEquals(VoiceCommand.SetPlaybackSpeed(1.25f), AuraVoiceCommandParser.parse("set speed to 1.25x"))
        assertEquals(VoiceCommand.SetPlaybackSpeed(1.0f), AuraVoiceCommandParser.parse("normal speed"))
        assertEquals(VoiceCommand.AdjustVolume(percent = 60), AuraVoiceCommandParser.parse("set volume to 60%"))
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = 10), AuraVoiceCommandParser.parse("volume up"))
    }

    @Test
    fun parsesScreenAndTabNavigation() {
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.HOME),
            AuraVoiceCommandParser.parse("go to home page"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.HOME),
            AuraVoiceCommandParser.parse("open home", defaultToSearch = true),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.SEARCH),
            AuraVoiceCommandParser.parse("open search"),
        )
        assertEquals(
            VoiceCommand.SearchQuery("Kesariya"),
            AuraVoiceCommandParser.parse("search for Kesariya"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.DOWNLOADS),
            AuraVoiceCommandParser.parse("go to downloads"),
        )
        assertEquals(
            VoiceCommand.PlayDownloads(shuffle = false),
            AuraVoiceCommandParser.parse("play my downloads"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.DOWNLOAD_MANAGER),
            AuraVoiceCommandParser.parse("open download manager"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.LIBRARY),
            AuraVoiceCommandParser.parse("open library"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.EXPLORE),
            AuraVoiceCommandParser.parse("go to explore"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.LIKED_SONGS),
            AuraVoiceCommandParser.parse("open liked songs"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.LOCAL_MUSIC),
            AuraVoiceCommandParser.parse("go to local music"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.HISTORY),
            AuraVoiceCommandParser.parse("open history"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.REPLAY),
            AuraVoiceCommandParser.parse("open replay"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.SETTINGS),
            AuraVoiceCommandParser.parse("open settings"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.DJ_MODE),
            AuraVoiceCommandParser.parse("open dj mode"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.LYRICS),
            AuraVoiceCommandParser.parse("open lyrics"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.QUEUE),
            AuraVoiceCommandParser.parse("show queue"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.SLEEP_TIMER),
            AuraVoiceCommandParser.parse("open sleep timer"),
        )
    }

    @Test
    fun parsesExtendedSleepTimerAndDetectionCommands() {
        assertEquals(
            VoiceCommand.SetSleepTimer(30),
            AuraVoiceCommandParser.parse("open timer set to 30 minutes"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimer(75),
            AuraVoiceCommandParser.parse("set timer for 1 hour 15 minutes"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimerUntilTime(23, 30, meridiemSpecified = true),
            AuraVoiceCommandParser.parse("set timer to 11:30 pm"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimerUntilTime(23, 0, meridiemSpecified = true),
            AuraVoiceCommandParser.parse("stop music 11 pm"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimerUntilTime(11, 15, meridiemSpecified = false),
            AuraVoiceCommandParser.parse("stop music at 11:15"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimerSongs(5),
            AuraVoiceCommandParser.parse("stop after 5 songs"),
        )
        assertEquals(
            VoiceCommand.SetSleepTimerSongs(3),
            AuraVoiceCommandParser.parse("open timer set to 3 tracks"),
        )
        assertEquals(
            VoiceCommand.AddSleepTimerMinutes(10),
            AuraVoiceCommandParser.parse("add 10 minutes to timer"),
        )
        assertEquals(
            VoiceCommand.PauseSleepTimer,
            AuraVoiceCommandParser.parse("pause sleep timer"),
        )
        assertEquals(
            VoiceCommand.ResumeSleepTimer,
            AuraVoiceCommandParser.parse("resume timer"),
        )
        assertEquals(
            VoiceCommand.SetSleepInactivityDetection(enabled = true),
            AuraVoiceCommandParser.parse("turn on detection"),
        )
        assertEquals(
            VoiceCommand.SetSleepInactivityDetection(enabled = false),
            AuraVoiceCommandParser.parse("turn off sleep detection"),
        )
        assertEquals(
            VoiceCommand.SetSleepInactivityDetection(enabled = true, minutes = 45),
            AuraVoiceCommandParser.parse("set detection to 45 minutes"),
        )
        assertEquals(
            VoiceCommand.SetSleepFadeOut(enabled = true),
            AuraVoiceCommandParser.parse("turn on fade out"),
        )
        assertEquals(
            VoiceCommand.SetSleepFinishCurrentSong(enabled = false),
            AuraVoiceCommandParser.parse("turn off finish current song"),
        )
        assertEquals(
            VoiceCommand.CheckSleepTimerStatus,
            AuraVoiceCommandParser.parse("how much time is left on timer"),
        )
        assertEquals(
            VoiceCommand.CheckSleepTimerStatus,
            AuraVoiceCommandParser.parse("check sleep timer"),
        )
        assertEquals(
            VoiceCommand.CheckSleepTimerStatus,
            AuraVoiceCommandParser.parse("is detection on"),
        )
        assertEquals(
            VoiceCommand.OpenMilestoneStone(null),
            AuraVoiceCommandParser.parse("show my milestone stones"),
        )
        assertEquals(
            VoiceCommand.OpenMilestoneStone("artist"),
            AuraVoiceCommandParser.parse("show my top singer"),
        )
        assertEquals(
            VoiceCommand.OpenMilestoneStone("anthem"),
            AuraVoiceCommandParser.parse("open my top anthem card"),
        )
    }

    @Test
    fun parsesTenPercentVolumeStepsUnmuteAndQuitApp() {
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = -10), AuraVoiceCommandParser.parse("reduce volume"))
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = -10), AuraVoiceCommandParser.parse("decrease volume"))
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = 10), AuraVoiceCommandParser.parse("increase volume"))
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = 10), AuraVoiceCommandParser.parse("raise volume"))
        assertEquals(VoiceCommand.AdjustVolume(percent = 50), AuraVoiceCommandParser.parse("volume half"))
        assertEquals(VoiceCommand.AdjustVolume(unmute = true), AuraVoiceCommandParser.parse("unmute"))
        assertEquals(VoiceCommand.QuitApp, AuraVoiceCommandParser.parse("quit the app"))
        assertEquals(VoiceCommand.QuitApp, AuraVoiceCommandParser.parse("close app"))
        assertEquals(VoiceCommand.QuitApp, AuraVoiceCommandParser.parse("shutdown the app"))
    }

    @Test
    fun parsesEverydayAndIndianEnglishPhrasing() {
        assertEquals(VoiceCommand.SeekRelative(30_000L), AuraVoiceCommandParser.parse("skip song 30 seconds"))
        assertEquals(VoiceCommand.SeekRelative(15_000L), AuraVoiceCommandParser.parse("go front 15 seconds"))
        assertEquals(VoiceCommand.SeekRelative(20_000L), AuraVoiceCommandParser.parse("move 20 seconds"))
        assertEquals(VoiceCommand.SeekRelative(-10_000L), AuraVoiceCommandParser.parse("back 10 seconds"))
        assertEquals(VoiceCommand.SeekRelative(-15_000L), AuraVoiceCommandParser.parse("reverse 15 seconds"))
        assertEquals(VoiceCommand.Restart, AuraVoiceCommandParser.parse("play song again"))
        assertEquals(VoiceCommand.Restart, AuraVoiceCommandParser.parse("from starting"))
        assertEquals(VoiceCommand.Restart, AuraVoiceCommandParser.parse("once more"))
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.QUEUE),
            AuraVoiceCommandParser.parse("queue open"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.QUEUE),
            AuraVoiceCommandParser.parse("show next songs"),
        )
        assertEquals(
            VoiceCommand.NavigateTo(VoiceCommand.VoiceDestination.LYRICS),
            AuraVoiceCommandParser.parse("lyrics open"),
        )
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("song change"))
        assertEquals(VoiceCommand.Pause, AuraVoiceCommandParser.parse("song stop"))
        assertEquals(VoiceCommand.SeekToPercent(50), AuraVoiceCommandParser.parse("skip to half"))
        assertEquals(VoiceCommand.SeekToPercent(80), AuraVoiceCommandParser.parse("jump to 80%"))
        assertEquals(VoiceCommand.SeekToTime(90_000L), AuraVoiceCommandParser.parse("skip to 1:30"))
        assertEquals(VoiceCommand.CheckTimeRemaining, AuraVoiceCommandParser.parse("how much time left"))
        assertEquals(VoiceCommand.SetLyricsTranslation(true), AuraVoiceCommandParser.parse("translate lyrics"))
        assertEquals(VoiceCommand.SetAutoplay(false), AuraVoiceCommandParser.parse("autoplay off"))
        assertEquals(VoiceCommand.SetNothingOsTheme(true), AuraVoiceCommandParser.parse("nothing mode"))
        assertEquals(VoiceCommand.SetCrossfade(6), AuraVoiceCommandParser.parse("crossfade on"))
        assertEquals(VoiceCommand.SetCrossfade(8), AuraVoiceCommandParser.parse("set crossfade to 8 seconds"))
        assertEquals(VoiceCommand.SetThemeAppearance("DARK"), AuraVoiceCommandParser.parse("dark mode"))
        assertEquals(VoiceCommand.SetLiquidGlass(false), AuraVoiceCommandParser.parse("glass mode off"))
        assertEquals(VoiceCommand.SetVideoMode(false), AuraVoiceCommandParser.parse("audio only"))
        assertEquals(VoiceCommand.SetHiResAudioOverVideo(true), AuraVoiceCommandParser.parse("hi res audio"))
        assertEquals(VoiceCommand.SetPerformanceMode(true), AuraVoiceCommandParser.parse("battery saver"))
        assertEquals(VoiceCommand.ShareCurrentSong, AuraVoiceCommandParser.parse("share this song"))
        assertEquals(VoiceCommand.ShowVoiceHelp, AuraVoiceCommandParser.parse("what can you do"))
        // Telugu-English & Hinglish everyday phrasing
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = 10), AuraVoiceCommandParser.parse("sound penchu"))
        assertEquals(VoiceCommand.AdjustVolume(deltaPercent = -10), AuraVoiceCommandParser.parse("awaaz kam karo"))
        assertEquals(VoiceCommand.Next, AuraVoiceCommandParser.parse("song marchu"))
        assertEquals(VoiceCommand.Pause, AuraVoiceCommandParser.parse("band karo"))
        assertEquals(VoiceCommand.Restart, AuraVoiceCommandParser.parse("malli play chey"))
        assertEquals(VoiceCommand.QuitApp, AuraVoiceCommandParser.parse("app band karo"))
    }

    @Test
    fun parsesQueueInfoArtistAlbumBassPresetsAndDataQuality() {
        assertEquals(VoiceCommand.AnnounceUpNext, AuraVoiceCommandParser.parse("what's next"))
        assertEquals(VoiceCommand.AnnounceUpNext, AuraVoiceCommandParser.parse("next 3 songs"))
        assertEquals(VoiceCommand.AnnounceSongDetails, AuraVoiceCommandParser.parse("who sings this"))
        assertEquals(VoiceCommand.AnnounceSongDetails, AuraVoiceCommandParser.parse("which movie is this"))
        assertEquals(VoiceCommand.AnnounceSongDetails, AuraVoiceCommandParser.parse("ee paata evaru"))
        assertEquals(VoiceCommand.PlayCurrentArtist, AuraVoiceCommandParser.parse("more from this artist"))
        assertEquals(VoiceCommand.PlayCurrentAlbum, AuraVoiceCommandParser.parse("play this album"))
        assertEquals(VoiceCommand.RemoveNextFromQueue, AuraVoiceCommandParser.parse("remove next song"))
        assertEquals(VoiceCommand.RemoveCurrentFromQueue, AuraVoiceCommandParser.parse("remove this song from queue"))
        assertEquals(VoiceCommand.SaveQueueAsPlaylist("Road Trip"), AuraVoiceCommandParser.parse("save queue as playlist Road Trip"))
        assertEquals(VoiceCommand.CreatePlaylist("Late Night"), AuraVoiceCommandParser.parse("create playlist Late Night"))
        assertEquals(VoiceCommand.DeleteCurrentDownload, AuraVoiceCommandParser.parse("delete this download"))
        assertEquals(VoiceCommand.SetBassBoost(true), AuraVoiceCommandParser.parse("bass boost on"))
        assertEquals(VoiceCommand.SetBassBoost(true), AuraVoiceCommandParser.parse("more bass"))
        assertEquals(VoiceCommand.SetBassBoost(false), AuraVoiceCommandParser.parse("bass boost off"))
        assertEquals(VoiceCommand.SetBassBoost(false), AuraVoiceCommandParser.parse("bass tagginchu"))
        assertEquals(VoiceCommand.SetPlaybackPresetMode("SLOWED_REVERB"), AuraVoiceCommandParser.parse("slowed reverb"))
        assertEquals(VoiceCommand.SetPlaybackPresetMode("NIGHTCORE"), AuraVoiceCommandParser.parse("nightcore"))
        assertEquals(VoiceCommand.SetPlaybackPresetMode("NORMAL"), AuraVoiceCommandParser.parse("normal playback"))
        assertEquals(VoiceCommand.SetDataQuality("STANDARD"), AuraVoiceCommandParser.parse("data saver"))
        assertEquals(VoiceCommand.SetDataQuality("HIGH"), AuraVoiceCommandParser.parse("high quality"))
        assertEquals(VoiceCommand.SetDataQuality("LOSSLESS"), AuraVoiceCommandParser.parse("lossless quality"))
        assertEquals(VoiceCommand.StopListening, AuraVoiceCommandParser.parse("stop listening"))
    }
}
