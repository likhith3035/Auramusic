package com.music.bitchord.voice

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.download.Downloads
import com.music.bitchord.playback.PlaybackService
import com.music.bitchord.playback.QueueCoordinator
import com.music.bitchord.playback.QueueSource
import com.music.bitchord.playback.playSongs
import com.music.bitchord.playback.toSong
import com.music.bitchord.ui.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val VOICE_PREFS = "aura_voice_prefs"
private const val KEY_SPEAK_REPLIES = "speak_replies"
private const val KEY_WAKE_ENABLED = "hey_aura_wake_enabled"
private const val TAG = "AuraVoice"

internal class VoiceUiBridge(
    val state: VoiceSessionState,
    val isListening: Boolean,
    val speakReplies: Boolean,
    val wakeEnabled: Boolean,
    val wakeActive: Boolean,
    val drivingModeEnabled: Boolean,
    val wakeModelState: WakeModelState,
    val onToggleSpeakReplies: () -> Unit,
    val onToggleWakeWord: () -> Unit,
    val onToggleDrivingMode: () -> Unit,
    val startVoiceSearch: () -> Unit,
    val startVoiceCommand: () -> Unit,
    val stopListening: () -> Unit,
    val retry: (Boolean) -> Unit,
    val executeSpokenText: (raw: String, defaultToSearch: Boolean, speakFeedback: Boolean) -> Unit,
    val dismiss: () -> Unit,
)

@Composable
internal fun rememberVoiceUiBridge(
    context: Context,
    viewModel: MainViewModel,
    searchLabel: String,
    controller: MediaController?,
    currentSong: Song?,
    isPlaying: Boolean,
    voiceClarityEnabled: Boolean,
    onToggleVoiceClarity: () -> Unit,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    playRadio: (Song, QueueSource) -> Unit,
    playNext: (Song) -> Unit,
    addToQueue: (Song) -> Unit,
    startRadio: (Song) -> Unit,
    downloadSong: (Song) -> Unit,
    openSearchWithQuery: (String) -> Unit,
    openEqualizer: () -> Unit,
    openPartyMode: () -> Unit,
    navigateTo: (VoiceCommand.VoiceDestination) -> Pair<Boolean, String>,
    openMilestoneStone: (String?) -> Pair<Boolean, String>,
): VoiceUiBridge {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val appContext = remember(context) { context.applicationContext }
    val prefs = remember(appContext) {
        appContext.getSharedPreferences(VOICE_PREFS, Context.MODE_PRIVATE)
    }

    var speakReplies by remember { mutableStateOf(prefs.getBoolean(KEY_SPEAK_REPLIES, true)) }
    var wakeEnabled by remember { mutableStateOf(prefs.getBoolean(KEY_WAKE_ENABLED, false)) }
    var drivingModePref by remember {
        mutableStateOf(prefs.getBoolean(AuraWakeService.KEY_DRIVING_WAKE_ENABLED, false))
    }
    var wakeActive by remember { mutableStateOf(false) }

    val drivingServiceRunning by AuraWakeService.isRunning.collectAsStateWithLifecycle()

    val toggleSpeakReplies: () -> Unit = {
        val next = !speakReplies
        speakReplies = next
        prefs.edit().putBoolean(KEY_SPEAK_REPLIES, next).apply()
    }

    val latestController = rememberUpdatedState(controller)
    val latestCurrentSong = rememberUpdatedState(currentSong)
    val latestIsPlaying = rememberUpdatedState(isPlaying)
    val latestVoiceClarity = rememberUpdatedState(voiceClarityEnabled)
    val latestOnToggleVoiceClarity = rememberUpdatedState(onToggleVoiceClarity)
    val latestPlayFrom = rememberUpdatedState(playFrom)
    val latestPlayRadio = rememberUpdatedState(playRadio)
    val latestPlayNext = rememberUpdatedState(playNext)
    val latestAddToQueue = rememberUpdatedState(addToQueue)
    val latestStartRadio = rememberUpdatedState(startRadio)
    val latestDownloadSong = rememberUpdatedState(downloadSong)
    val latestOpenSearch = rememberUpdatedState(openSearchWithQuery)
    val latestOpenEq = rememberUpdatedState(openEqualizer)
    val latestOpenParty = rememberUpdatedState(openPartyMode)
    val latestNavigateTo = rememberUpdatedState(navigateTo)
    val latestOpenMilestoneStone = rememberUpdatedState(openMilestoneStone)
    val latestSpeakReplies = rememberUpdatedState(speakReplies)
    val latestWakeEnabled = rememberUpdatedState(wakeEnabled)

    val speaker = remember(appContext) { AuraVoiceSpeaker(appContext) }
    val wakeModelManager = remember(appContext) { AuraWakeModelManager(appContext) }
    val wakeModelState by wakeModelManager.state.collectAsStateWithLifecycle()

    var directController by remember { mutableStateOf<MediaController?>(null) }
    var resumeAfterVoice by remember { mutableStateOf(false) }
    var pendingDefaultToSearch by remember { mutableStateOf(false) }
    var pendingCompactHud by remember { mutableStateOf(false) }
    var pendingPromptHint by remember { mutableStateOf<String?>(null) }
    var pendingEnableWakeAfterPermission by remember { mutableStateOf(false) }
    var pendingPlaylistAddSong by remember { mutableStateOf<Song?>(null) }
    var isAppForeground by remember { mutableStateOf(true) }

    suspend fun ensureLiveController(): MediaController? {
        latestController.value?.takeIf { it.isConnected }?.let { return it }
        directController?.takeIf { it.isConnected }?.let { return it }

        repeat(8) {
            delay(100L)
            latestController.value?.takeIf { it.isConnected }?.let { return it }
        }

        val bound = withTimeoutOrNull(3500L) {
            runCatching {
                val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
                MediaController.Builder(appContext, token).buildAsync().await()
            }.onFailure { err ->
                Log.w(TAG, "Direct MediaController connect failed: ${err.message}")
            }.getOrNull()
        }
        if (bound != null && bound.isConnected) {
            directController = bound
            return bound
        }
        return null
    }

    val activeController: () -> MediaController? = {
        latestController.value?.takeIf { it.isConnected }
            ?: directController?.takeIf { it.isConnected }
    }

    val restorePlaybackIfNeeded: () -> Unit = {
        if (resumeAfterVoice) {
            resumeAfterVoice = false
            activeController()?.play()
        }
    }

    lateinit var recognizer: AuraVoiceRecognizer
    lateinit var wakeDetector: AuraWakeWordDetector
    lateinit var runCommand: (String, Boolean, Boolean) -> Unit
    lateinit var startCapture: (Boolean, Boolean, String?) -> Unit

    val syncWakeState: () -> Unit = {
        val modelReady = wakeModelManager.state.value as? WakeModelState.Ready
        val hasPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val serviceOwnsWake = AuraWakeService.isRunning.value

        val shouldRunLocal = latestWakeEnabled.value &&
            isAppForeground &&
            !serviceOwnsWake &&
            recognizer.state.value is VoiceSessionState.Idle

        if (shouldRunLocal && modelReady != null && hasPerm) {
            wakeDetector.start(modelReady.modelDir)
            wakeActive = wakeDetector.isActive
        } else {
            wakeDetector.stop()
            wakeActive = serviceOwnsWake
        }
    }

    wakeDetector = remember(appContext) {
        AuraWakeWordDetector(
            context = appContext,
            onWakeDetected = {
                wakeActive = false
                startCapture(false, true, null)
            },
            onOneBreathProgress = { partial, rmsDb ->
                wakeActive = false
                recognizer.showOneBreathListeningProgress(partial, rmsDb)
            },
            onOneBreathCommand = { cmdText ->
                wakeActive = false
                recognizer.showExecuting(cmdText, compactHud = true)
                runCommand(cmdText, false, latestSpeakReplies.value)
            },
            onError = { err ->
                wakeActive = false
                wakeEnabled = false
                prefs.edit().putBoolean(KEY_WAKE_ENABLED, false).apply()
                recognizer.showFeedback(err, isError = true)
            },
        )
    }

    val fallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                recognizer.showExecuting(spoken, compactHud = pendingCompactHud)
                runCommand(spoken, pendingDefaultToSearch, latestSpeakReplies.value)
            } else {
                pendingPlaylistAddSong = null
                restorePlaybackIfNeeded()
                recognizer.showFeedback("Didn't catch any speech.", isError = true, compactHud = pendingCompactHud)
            }
        } else {
            pendingPlaylistAddSong = null
            restorePlaybackIfNeeded()
        }
    }

    val enableWakeWordFlow: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            wakeEnabled = true
            prefs.edit().putBoolean(KEY_WAKE_ENABLED, true).apply()
            scope.launch {
                val res = wakeModelManager.ensureModelReady()
                if (res.isSuccess) {
                    if (drivingModePref) {
                        AuraWakeService.start(appContext)
                    }
                    syncWakeState()
                } else {
                    wakeEnabled = false
                    prefs.edit().putBoolean(KEY_WAKE_ENABLED, false).apply()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (pendingEnableWakeAfterPermission) {
            pendingEnableWakeAfterPermission = false
            if (granted) {
                enableWakeWordFlow()
            } else {
                recognizer.showFeedback("Microphone permission is needed for \"Hey Aura\".", isError = true)
            }
            return@rememberLauncherForActivityResult
        }

        if (granted) {
            AuraWakeService.pauseForUiCapture(appContext)
            wakeDetector.stop()
            wakeActive = false
            if (latestIsPlaying.value) {
                resumeAfterVoice = true
                activeController()?.pause()
            }
            val modelDir = (wakeModelManager.state.value as? WakeModelState.Ready)?.modelDir
            recognizer.startInline(
                defaultToSearch = pendingDefaultToSearch,
                compactHud = pendingCompactHud,
                promptHint = pendingPromptHint,
                offlineModelDir = modelDir,
            )
        } else {
            pendingPlaylistAddSong = null
            runCatching {
                if (latestIsPlaying.value) {
                    resumeAfterVoice = true
                    activeController()?.pause()
                }
                fallbackLauncher.launch(AuraVoiceRecognizer.buildSpeechIntent(pendingDefaultToSearch))
            }.onFailure {
                restorePlaybackIfNeeded()
                recognizer.showFeedback("Microphone permission is needed for voice input.", isError = true)
            }
        }
    }

    recognizer = remember(appContext) {
        AuraVoiceRecognizer(
            context = appContext,
            onTranscriptReady = { transcript, defaultToSearch ->
                runCommand(transcript, defaultToSearch, latestSpeakReplies.value)
            },
            onFallbackToSystemSheet = { defaultToSearch ->
                AuraWakeService.pauseForUiCapture(appContext)
                wakeDetector.stop()
                wakeActive = false
                runCatching {
                    fallbackLauncher.launch(AuraVoiceRecognizer.buildSpeechIntent(defaultToSearch))
                }.onFailure {
                    pendingPlaylistAddSong = null
                    restorePlaybackIfNeeded()
                    recognizer.showFeedback("No speech recognition service found on this device.", isError = true)
                }
            },
            onSessionAborted = {
                pendingPlaylistAddSong = null
                restorePlaybackIfNeeded()
            },
        )
    }

    startCapture = { defaultToSearch, compactHud, promptHint ->
        pendingDefaultToSearch = defaultToSearch
        pendingCompactHud = compactHud
        pendingPromptHint = promptHint
        speaker.stop()
        AuraWakeService.pauseForUiCapture(appContext)
        wakeDetector.stop()
        wakeActive = false

        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasMicPermission) {
            if (latestIsPlaying.value) {
                resumeAfterVoice = true
                activeController()?.pause()
            } else {
                resumeAfterVoice = false
            }
            val modelDir = (wakeModelManager.state.value as? WakeModelState.Ready)?.modelDir
            recognizer.startInline(
                defaultToSearch = defaultToSearch,
                compactHud = compactHud,
                promptHint = promptHint,
                offlineModelDir = modelDir,
            )
        } else {
            pendingEnableWakeAfterPermission = false
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    runCommand = { raw, defaultToSearch, allowTts ->
        val followUpSong = pendingPlaylistAddSong
        if (followUpSong != null) {
            pendingPlaylistAddSong = null
            handleAddToPlaylistFollowUp(
                spokenName = raw,
                song = followUpSong,
                allowTts = allowTts,
                viewModel = viewModel,
                speaker = speaker,
                recognizer = recognizer,
                consumeResumeFlag = { resume ->
                    val wasPaused = resumeAfterVoice
                    resumeAfterVoice = false
                    if (resume && wasPaused) activeController()?.play()
                },
            )
        } else {
            dispatchVoiceCommand(
                raw = raw,
                defaultToSearch = defaultToSearch,
                allowTts = allowTts,
                appContext = appContext,
                viewModel = viewModel,
                scope = scope,
                speaker = speaker,
                recognizer = recognizer,
                searchLabel = searchLabel,
                latestController = latestController,
                activeController = activeController,
                ensureLiveController = ::ensureLiveController,
                latestCurrentSong = latestCurrentSong,
                latestVoiceClarity = latestVoiceClarity,
                latestOnToggleVoiceClarity = latestOnToggleVoiceClarity,
                latestPlayFrom = latestPlayFrom,
                latestPlayRadio = latestPlayRadio,
                latestPlayNext = latestPlayNext,
                latestAddToQueue = latestAddToQueue,
                latestStartRadio = latestStartRadio,
                latestDownloadSong = latestDownloadSong,
                latestOpenSearch = latestOpenSearch,
                latestOpenEq = latestOpenEq,
                latestOpenParty = latestOpenParty,
                latestNavigateTo = latestNavigateTo,
                latestOpenMilestoneStone = latestOpenMilestoneStone,
                requestPlaylistNameFollowUp = { songToAdd ->
                    pendingPlaylistAddSong = songToAdd
                    scope.launch {
                        if (allowTts) {
                            speaker.speak("Which playlist?")
                            delay(950L)
                        }
                        startCapture(false, recognizer.isCurrentSessionCompact, "Say the playlist name...")
                    }
                },
                consumeResumeFlag = { shouldResume ->
                    val wasPausedForMic = resumeAfterVoice
                    resumeAfterVoice = false
                    if (shouldResume && wasPausedForMic) {
                        activeController()?.play()
                    }
                },
            )
        }
    }

    val sessionState by recognizer.state.collectAsStateWithLifecycle()

    LaunchedEffect(sessionState, wakeEnabled, wakeModelState, isAppForeground, drivingServiceRunning) {
        if (sessionState is VoiceSessionState.Idle) {
            AuraWakeService.resumeAfterUiCapture(appContext)
        }
        syncWakeState()
    }

    // Resume persistent Driving Mode automatically on launch if previously enabled and model ready.
    LaunchedEffect(wakeEnabled, drivingModePref, wakeModelState) {
        if (wakeEnabled && drivingModePref && wakeModelState is WakeModelState.Ready && !AuraWakeService.isRunning.value) {
            val hasPerm = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                AuraWakeService.start(appContext)
            }
        }
    }

    // Consume Quick Settings Tile / App Launcher Shortcut / Widget voice requests.
    val pendingVoiceShortcut by VoiceLaunchRelay.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingVoiceShortcut) {
        if (pendingVoiceShortcut) {
            VoiceLaunchRelay.handled()
            startCapture(false, false, null)
        }
    }

    // Consume Google Assistant / Android Auto MEDIA_PLAY_FROM_SEARCH structured commands.
    val pendingExternalVoice by VoiceLaunchRelay.pendingExternalCommand.collectAsStateWithLifecycle()
    LaunchedEffect(pendingExternalVoice) {
        val extCmd = pendingExternalVoice ?: return@LaunchedEffect
        VoiceLaunchRelay.handledExternalCommand()
        recognizer.showExecuting(extCmd, compactHud = true)
        runCommand(extCmd, false, latestSpeakReplies.value)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppForeground = true
                    syncWakeState()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    wakeDetector.stop()
                    wakeActive = AuraWakeService.isRunning.value
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(speaker, recognizer, wakeDetector) {
        onDispose {
            wakeDetector.release()
            recognizer.release()
            speaker.release()
            directController?.release()
            directController = null
        }
    }

    val toggleWakeWord: () -> Unit = {
        if (wakeEnabled) {
            wakeEnabled = false
            drivingModePref = false
            prefs.edit()
                .putBoolean(KEY_WAKE_ENABLED, false)
                .putBoolean(AuraWakeService.KEY_DRIVING_WAKE_ENABLED, false)
                .apply()
            AuraWakeService.stop(appContext)
            wakeDetector.stop()
            wakeActive = false
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                enableWakeWordFlow()
            } else {
                pendingEnableWakeAfterPermission = true
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val toggleDrivingMode: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (drivingServiceRunning || drivingModePref) {
            drivingModePref = false
            prefs.edit().putBoolean(AuraWakeService.KEY_DRIVING_WAKE_ENABLED, false).apply()
            AuraWakeService.stop(appContext)
            syncWakeState()
        } else if (hasPerm && wakeModelManager.isModelInstalled()) {
            drivingModePref = true
            prefs.edit().putBoolean(AuraWakeService.KEY_DRIVING_WAKE_ENABLED, true).apply()
            wakeDetector.stop()
            AuraWakeService.start(appContext)
            wakeActive = true
        }
    }

    return VoiceUiBridge(
        state = sessionState,
        isListening = sessionState is VoiceSessionState.Listening,
        speakReplies = speakReplies,
        wakeEnabled = wakeEnabled,
        wakeActive = wakeActive || drivingServiceRunning,
        drivingModeEnabled = drivingServiceRunning || drivingModePref,
        wakeModelState = wakeModelState,
        onToggleSpeakReplies = {
            toggleSpeakReplies()
            if (!speakReplies) speaker.stop()
        },
        onToggleWakeWord = toggleWakeWord,
        onToggleDrivingMode = toggleDrivingMode,
        startVoiceSearch = { startCapture(true, false, null) },
        startVoiceCommand = { startCapture(false, false, null) },
        stopListening = { recognizer.stopListening() },
        retry = { defaultToSearch -> startCapture(defaultToSearch, recognizer.isCurrentSessionCompact, null) },
        executeSpokenText = { raw, defaultToSearch, speakFeedback ->
            runCommand(raw, defaultToSearch, speakFeedback && latestSpeakReplies.value)
        },
        dismiss = {
            pendingPlaylistAddSong = null
            restorePlaybackIfNeeded()
            recognizer.dismiss()
        },
    )
}

@Composable
internal fun BitChordVoiceOverlay(bridge: VoiceUiBridge) {
    VoiceCommandSheet(
        state = bridge.state,
        speakReplies = bridge.speakReplies,
        wakeEnabled = bridge.wakeEnabled,
        wakeActive = bridge.wakeActive,
        drivingModeEnabled = bridge.drivingModeEnabled,
        wakeModelState = bridge.wakeModelState,
        onToggleSpeakReplies = bridge.onToggleSpeakReplies,
        onToggleWakeWord = bridge.onToggleWakeWord,
        onToggleDrivingMode = bridge.onToggleDrivingMode,
        onStopListening = bridge.stopListening,
        onRetry = bridge.retry,
        onSampleCommandClick = { sample ->
            val defaultSearch = (bridge.state as? VoiceSessionState.Listening)?.defaultToSearch == true
            bridge.executeSpokenText(sample, defaultSearch, bridge.speakReplies)
        },
        onDismiss = bridge.dismiss,
    )
}

private fun handleAddToPlaylistFollowUp(
    spokenName: String,
    song: Song,
    allowTts: Boolean,
    viewModel: MainViewModel,
    speaker: AuraVoiceSpeaker,
    recognizer: AuraVoiceRecognizer,
    consumeResumeFlag: (Boolean) -> Unit,
) {
    val cleanName = spokenName.trim()
    val lower = cleanName.lowercase()
    if (cleanName.isBlank() || lower == "cancel" || lower == "nevermind" || lower == "never mind" || lower == "stop") {
        consumeResumeFlag(true)
        recognizer.showFeedback("Cancelled", isError = false)
        return
    }
    executeAddSongToPlaylistByName(
        playlistName = cleanName,
        song = song,
        allowTts = allowTts,
        viewModel = viewModel,
        speaker = speaker,
        recognizer = recognizer,
        consumeResumeFlag = consumeResumeFlag,
    )
}

private fun executeAddSongToPlaylistByName(
    playlistName: String,
    song: Song,
    allowTts: Boolean,
    viewModel: MainViewModel,
    speaker: AuraVoiceSpeaker,
    recognizer: AuraVoiceRecognizer,
    consumeResumeFlag: (Boolean) -> Unit,
) {
    val target = playlistName.trim()
    val local = LocalPlaylistStore.playlists.value.firstOrNull {
        it.title.equals(target, ignoreCase = true)
    } ?: LocalPlaylistStore.playlists.value.firstOrNull {
        it.title.contains(target, ignoreCase = true)
    }

    if (local != null) {
        val added = LocalPlaylistStore.addSong(local.id, song)
        consumeResumeFlag(true)
        val msg = if (added) "Added ${song.title} to ${local.title}" else "${song.title} is already in ${local.title}"
        if (allowTts) speaker.speak(msg)
        recognizer.showFeedback(msg, isError = false)
        return
    }

    val yt = viewModel.playlists.value.firstOrNull { it.title.equals(target, ignoreCase = true) }
        ?: viewModel.playlists.value.firstOrNull { it.title.contains(target, ignoreCase = true) }
    if (yt != null) {
        viewModel.addToPlaylists(listOf(yt), song) { added, alreadyThere, _ ->
            consumeResumeFlag(true)
            val msg = when {
                added > 0 -> "Added ${song.title} to ${yt.title}"
                alreadyThere > 0 -> "${song.title} is already in ${yt.title}"
                else -> "Could not add to ${yt.title}"
            }
            if (allowTts && (added > 0 || alreadyThere > 0)) speaker.speak(msg)
            recognizer.showFeedback(msg, isError = added == 0 && alreadyThere == 0)
        }
        return
    }

    consumeResumeFlag(true)
    recognizer.showFeedback("No playlist named \"$target\" found.", isError = true)
}

private fun dispatchVoiceCommand(
    raw: String,
    defaultToSearch: Boolean,
    allowTts: Boolean,
    appContext: Context,
    viewModel: MainViewModel,
    scope: CoroutineScope,
    speaker: AuraVoiceSpeaker,
    recognizer: AuraVoiceRecognizer,
    searchLabel: String,
    latestController: State<MediaController?>,
    activeController: () -> MediaController?,
    ensureLiveController: suspend () -> MediaController?,
    latestCurrentSong: State<Song?>,
    latestVoiceClarity: State<Boolean>,
    latestOnToggleVoiceClarity: State<() -> Unit>,
    latestPlayFrom: State<(List<Song>, Int, QueueSource) -> Unit>,
    latestPlayRadio: State<(Song, QueueSource) -> Unit>,
    latestPlayNext: State<(Song) -> Unit>,
    latestAddToQueue: State<(Song) -> Unit>,
    latestStartRadio: State<(Song) -> Unit>,
    latestDownloadSong: State<(Song) -> Unit>,
    latestOpenSearch: State<(String) -> Unit>,
    latestOpenEq: State<() -> Unit>,
    latestOpenParty: State<() -> Unit>,
    latestNavigateTo: State<(VoiceCommand.VoiceDestination) -> Pair<Boolean, String>>,
    latestOpenMilestoneStone: State<(String?) -> Pair<Boolean, String>>,
    requestPlaylistNameFollowUp: (Song) -> Unit,
    consumeResumeFlag: (Boolean) -> Unit,
) {
    val command = AuraVoiceCommandParser.parse(raw, defaultToSearch = defaultToSearch)
    if (command == null) {
        consumeResumeFlag(true)
        recognizer.showFeedback("Couldn't understand \"$raw\".", isError = true)
        return
    }

    fun finish(
        message: String,
        shouldResume: Boolean = true,
        dismissImmediately: Boolean = false,
        speakFeedback: Boolean = true,
    ) {
        consumeResumeFlag(shouldResume)
        if (allowTts && speakFeedback && message.isNotBlank()) {
            speaker.speak(message)
        }
        if (dismissImmediately) {
            recognizer.dismiss()
        } else {
            recognizer.showFeedback(message, isError = false)
        }
    }

    suspend fun playCollection(songs: List<Song>, label: String, shuffle: Boolean) {
        if (songs.isEmpty()) {
            consumeResumeFlag(true)
            recognizer.showFeedback("No songs found in $label.", isError = true)
            return
        }
        val ordered = if (shuffle) songs.shuffled() else songs
        val live = ensureLiveController()
        if (live == null) {
            consumeResumeFlag(false)
            recognizer.showFeedback("Could not connect to audio player.", isError = true)
            return
        }
        delay(150L)
        speaker.stop()
        consumeResumeFlag(false)
        val source = QueueSource(label, PlaybackSourceType.BROWSE)
        if (latestController.value?.isConnected == true) {
            latestPlayFrom.value(ordered, 0, source)
        } else {
            live.playSongs(ordered, 0, initialPositionMs = 0L)
        }
        val verb = if (shuffle) "Shuffling" else "Playing"
        finish("$verb $label", shouldResume = false, speakFeedback = false)
    }

    suspend fun playSingleTrack(track: Song) {
        val live = ensureLiveController()
        if (live == null) {
            consumeResumeFlag(false)
            recognizer.showFeedback("Could not connect to audio player.", isError = true)
            return
        }
        delay(150L)
        speaker.stop()
        consumeResumeFlag(false)
        val source = QueueSource(searchLabel, PlaybackSourceType.SEARCH)
        if (latestController.value?.isConnected == true) {
            latestPlayRadio.value(track, source)
        } else {
            val timeline = (0 until live.mediaItemCount).map { live.getMediaItemAt(it).toSong() }
            val oneOff = QueueCoordinator.buildOneOffQueue(
                currentTimeline = timeline,
                currentIndex = live.currentMediaItemIndex,
                tappedSong = track,
                source = source,
            )
            live.playSongs(oneOff, 0, initialPositionMs = 0L)
        }
        finish("Playing ${track.title}", shouldResume = false, speakFeedback = false)
    }

    Log.d(TAG, "raw='$raw' defaultSearch=$defaultToSearch parsed=$command")

    when (command) {
        is VoiceCommand.SearchQuery -> {
            consumeResumeFlag(true)
            recognizer.dismiss()
            latestOpenSearch.value(command.query)
        }

        is VoiceCommand.PlayQuery -> {
            scope.launch {
                val track = AuraCatalogResolver.findBestTrack(command.query)
                if (track != null) {
                    playSingleTrack(track)
                } else {
                    consumeResumeFlag(true)
                    recognizer.dismiss()
                    latestOpenSearch.value(command.query)
                }
            }
        }

        is VoiceCommand.PlayAlbum -> {
            scope.launch {
                val album = AuraCatalogResolver.findAlbumTracks(command.query)
                if (album != null) {
                    playCollection(album.songs, album.title, command.shuffle)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("Couldn't find album \"${command.query}\".", isError = true)
                }
            }
        }

        is VoiceCommand.PlayArtist -> {
            scope.launch {
                val artist = AuraCatalogResolver.findArtistSongs(command.query)
                if (artist != null) {
                    playCollection(artist.songs, artist.title, command.shuffle)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("Couldn't find songs by \"${command.query}\".", isError = true)
                }
            }
        }

        is VoiceCommand.PlayMoodOrMix -> {
            scope.launch {
                val homeShelves = (viewModel.home.value as? UiState.Success)?.data.orEmpty()
                val mix = AuraCatalogResolver.findMoodOrMixTracks(command.query, homeShelves)
                if (mix != null) {
                    playCollection(mix.songs, mix.title, shuffle = false)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("Couldn't find mix \"${command.query}\".", isError = true)
                }
            }
        }

        is VoiceCommand.PlayNextQuery -> {
            scope.launch {
                val track = AuraCatalogResolver.findBestTrack(command.query)
                if (track != null) {
                    latestPlayNext.value(track)
                    finish("Playing ${track.title} next")
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No matching song found for \"${command.query}\".", isError = true)
                }
            }
        }

        is VoiceCommand.QueueQuery -> {
            scope.launch {
                val track = AuraCatalogResolver.findBestTrack(command.query)
                if (track != null) {
                    latestAddToQueue.value(track)
                    finish("Queued ${track.title}")
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No matching song found for \"${command.query}\".", isError = true)
                }
            }
        }

        is VoiceCommand.PlayLikedSongs -> {
            scope.launch {
                val cached = (viewModel.library.value as? UiState.Success)?.data?.likedSongs.orEmpty()
                val songs = cached.ifEmpty {
                    YtMusicRepository.library().getOrNull()?.likedSongs.orEmpty()
                }
                if (songs.isEmpty()) {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No liked songs found. Sign in to YouTube Music first.", isError = true)
                } else {
                    playCollection(songs, "Liked Songs", command.shuffle)
                }
            }
        }

        is VoiceCommand.PlayDownloads -> {
            scope.launch {
                val downloaded = Downloads.getDownloadedSongs(appContext)
                playCollection(downloaded, "Downloads", command.shuffle)
            }
        }

        is VoiceCommand.PlayPlaylist -> {
            scope.launch {
                val match = AuraCatalogResolver.findPlaylistTracks(command.name, viewModel.playlists.value)
                if (match != null) {
                    playCollection(match.songs, match.title, command.shuffle)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("Couldn't find playlist \"${command.name}\".", isError = true)
                }
            }
        }

        VoiceCommand.StartRadio -> {
            val song = latestCurrentSong.value
            if (song != null) {
                scope.launch {
                    delay(150L)
                    speaker.stop()
                    consumeResumeFlag(false)
                    latestStartRadio.value(song)
                    finish("Starting radio from ${song.title}", shouldResume = false, speakFeedback = false)
                }
            } else {
                consumeResumeFlag(false)
                recognizer.showFeedback("Play a song first to start radio.", isError = true)
            }
        }

        is VoiceCommand.LikeCurrentSong -> {
            val song = latestCurrentSong.value
            if (song != null) {
                viewModel.setLike(
                    videoId = song.videoId,
                    status = if (command.like) LikeStatus.LIKE else LikeStatus.INDIFFERENT,
                    song = song,
                )
                finish(if (command.like) "Liked ${song.title}" else "Removed like")
            } else {
                consumeResumeFlag(false)
                recognizer.showFeedback("Nothing is playing right now.", isError = true)
            }
        }

        is VoiceCommand.AddToNamedPlaylist -> {
            val song = latestCurrentSong.value
            val targetPlaylist = command.playlistName
            if (song == null) {
                consumeResumeFlag(false)
                recognizer.showFeedback("Nothing is playing right now.", isError = true)
            } else if (targetPlaylist.isNullOrBlank()) {
                requestPlaylistNameFollowUp(song)
            } else {
                executeAddSongToPlaylistByName(
                    playlistName = targetPlaylist,
                    song = song,
                    allowTts = allowTts,
                    viewModel = viewModel,
                    speaker = speaker,
                    recognizer = recognizer,
                    consumeResumeFlag = consumeResumeFlag,
                )
            }
        }

        VoiceCommand.DownloadCurrentSong -> {
            val song = latestCurrentSong.value
            if (song != null) {
                latestDownloadSong.value(song)
                finish("Downloading ${song.title}")
            } else {
                consumeResumeFlag(false)
                recognizer.showFeedback("Nothing is playing right now.", isError = true)
            }
        }

        VoiceCommand.ClearQueue -> {
            val c = activeController()
            if (c != null) {
                QueueCoordinator.clearUserQueue(c)
                finish("Cleared queue")
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback("Player is not connected.", isError = true)
            }
        }

        VoiceCommand.Pause -> {
            activeController()?.pause()
            finish("Paused", shouldResume = false)
        }

        VoiceCommand.Resume -> {
            scope.launch {
                val c = ensureLiveController()
                if (c != null && c.mediaItemCount > 0) {
                    delay(150L)
                    speaker.stop()
                    c.play()
                    finish("Resuming playback", shouldResume = false, speakFeedback = false)
                } else {
                    consumeResumeFlag(false)
                    recognizer.showFeedback("Queue is empty. Say \"play\" and a song name.", isError = true)
                }
            }
        }

        VoiceCommand.Next -> {
            scope.launch {
                delay(150L)
                speaker.stop()
                val c = ensureLiveController()
                if (c == null) {
                    consumeResumeFlag(false)
                    recognizer.showFeedback("Could not connect to audio player.", isError = true)
                    return@launch
                }
                if (c.hasNextMediaItem()) {
                    c.seekToNextMediaItem()
                    c.play()
                    finish("Skipped to next track", shouldResume = false, speakFeedback = false)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No next track in queue.", isError = true)
                }
            }
        }

        VoiceCommand.Previous -> {
            scope.launch {
                delay(150L)
                speaker.stop()
                val c = ensureLiveController()
                if (c == null) {
                    consumeResumeFlag(false)
                    recognizer.showFeedback("Could not connect to audio player.", isError = true)
                    return@launch
                }
                if (c.hasPreviousMediaItem() || c.currentPosition > 3000L) {
                    c.seekToPrevious()
                    c.play()
                    finish("Previous track", shouldResume = false, speakFeedback = false)
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("Already at the start of the queue.", isError = true)
                }
            }
        }

        VoiceCommand.Restart -> {
            scope.launch {
                delay(150L)
                speaker.stop()
                val c = ensureLiveController()
                if (c != null && c.mediaItemCount > 0) {
                    c.seekTo(0L)
                    c.play()
                    finish("Restarted track", shouldResume = false, speakFeedback = false)
                } else {
                    consumeResumeFlag(false)
                    recognizer.showFeedback("Nothing is playing right now.", isError = true)
                }
            }
        }

        is VoiceCommand.SeekRelative -> {
            val c = activeController()
            if (c != null && c.mediaItemCount > 0) {
                finish(AuraVoiceExecutor.seekRelative(c, command.deltaMs))
            } else {
                consumeResumeFlag(false)
                recognizer.showFeedback("Nothing is playing right now.", isError = true)
            }
        }

        is VoiceCommand.SetShuffle -> {
            scope.launch {
                val c = ensureLiveController()
                finish(AuraVoiceExecutor.applyShuffle(c, command.enabled))
            }
        }

        VoiceCommand.ToggleShuffle -> {
            scope.launch {
                finish(AuraVoiceExecutor.applyShuffle(activeController(), null))
            }
        }

        is VoiceCommand.SetRepeat -> {
            finish(AuraVoiceExecutor.applyRepeat(activeController(), command.target))
        }

        is VoiceCommand.SetSleepTimer,
        is VoiceCommand.SetSleepTimerUntilTime,
        is VoiceCommand.SetSleepTimerSongs,
        is VoiceCommand.AddSleepTimerMinutes,
        VoiceCommand.SleepAfterCurrentTrack,
        VoiceCommand.PauseSleepTimer,
        VoiceCommand.ResumeSleepTimer,
        VoiceCommand.CancelSleepTimer,
        is VoiceCommand.SetSleepInactivityDetection,
        is VoiceCommand.SetSleepFadeOut,
        is VoiceCommand.SetSleepFinishCurrentSong,
        VoiceCommand.CheckSleepTimerStatus -> {
            val message = AuraVoiceExecutor.executeSleepTimerCommand(appContext, command).orEmpty()
            finish(message)
        }

        is VoiceCommand.SetVoiceClarity -> {
            val current = latestVoiceClarity.value
            val desired = command.enabled ?: !current
            if (desired != current) {
                latestOnToggleVoiceClarity.value()
            }
            finish(if (desired) "Voice clarity on" else "Voice clarity off")
        }

        VoiceCommand.StopListening -> {
            consumeResumeFlag(true)
            speaker.stop()
            recognizer.dismiss()
        }

        VoiceCommand.AnnounceUpNext -> {
            finish(AuraVoiceExecutor.describeUpNext(activeController()))
        }

        VoiceCommand.AnnounceSongDetails -> {
            val song = latestCurrentSong.value
            if (song != null) {
                val parts = buildList {
                    add(song.title)
                    if (song.artist.isNotBlank()) add("by ${song.artist}")
                    if (!song.albumName.isNullOrBlank()) add("from ${song.albumName}")
                }
                finish(parts.joinToString(" "))
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            }
        }

        VoiceCommand.PlayCurrentArtist -> {
            val song = latestCurrentSong.value
            val artistQuery = song?.artist?.split(",", "&")?.firstOrNull()?.trim().orEmpty()
            if (artistQuery.isBlank()) {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            } else {
                scope.launch {
                    val artist = AuraCatalogResolver.findArtistSongs(artistQuery)
                    if (artist != null) {
                        playCollection(artist.songs, artist.title, shuffle = false)
                    } else {
                        consumeResumeFlag(true)
                        recognizer.showFeedback("Couldn't find more songs by $artistQuery.", isError = true)
                    }
                }
            }
        }

        VoiceCommand.PlayCurrentAlbum -> {
            val song = latestCurrentSong.value
            val albumQuery = song?.albumName?.takeIf { it.isNotBlank() }
                ?: song?.let { "${it.title} ${it.artist}".trim() }.orEmpty()
            if (albumQuery.isBlank()) {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            } else {
                scope.launch {
                    val album = AuraCatalogResolver.findAlbumTracks(albumQuery)
                    if (album != null) {
                        playCollection(album.songs, album.title, shuffle = false)
                    } else {
                        consumeResumeFlag(true)
                        recognizer.showFeedback("Couldn't find that album.", isError = true)
                    }
                }
            }
        }

        VoiceCommand.RemoveNextFromQueue -> finish(AuraVoiceExecutor.removeNextFromQueue(activeController()))
        VoiceCommand.RemoveCurrentFromQueue -> finish(AuraVoiceExecutor.removeCurrentFromQueue(activeController()))

        is VoiceCommand.SaveQueueAsPlaylist -> {
            val c = activeController()
            if (c == null || c.mediaItemCount == 0) {
                consumeResumeFlag(true)
                recognizer.showFeedback("Queue is empty.", isError = true)
            } else {
                val songs = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }
                val saved = viewModel.saveQueueAsPlaylist(command.name, songs)
                finish("Saved ${saved.songs.size} songs to ${saved.title}")
            }
        }

        is VoiceCommand.CreatePlaylist -> {
            val title = command.name.trim()
            if (title.isBlank()) {
                consumeResumeFlag(true)
                recognizer.showFeedback("Say a playlist name.", isError = true)
            } else {
                LocalPlaylistStore.savePlaylist(title = title, songs = emptyList())
                finish("Created playlist $title")
            }
        }

        VoiceCommand.DeleteCurrentDownload -> {
            val song = latestCurrentSong.value
            if (song == null) {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            } else {
                scope.launch {
                    val ok = Downloads.delete(appContext, song.videoId)
                    if (ok) finish("Deleted download for ${song.title}")
                    else finish("${song.title} is not downloaded")
                }
            }
        }

        is VoiceCommand.SetBassBoost -> finish(AuraVoiceExecutor.applyBassBoost(command.enabled))
        is VoiceCommand.SetPlaybackPresetMode -> finish(AuraVoiceExecutor.applyPlaybackPresetMode(command.mode))
        is VoiceCommand.SetDataQuality -> finish(AuraVoiceExecutor.applyDataQuality(command.quality))

        is VoiceCommand.SetSpatialAudio -> finish(AuraVoiceExecutor.applySpatialAudio(command.enabled))
        is VoiceCommand.SetEqualizerPreset -> finish(AuraVoiceExecutor.applyEqualizerPreset(command.preset))
        is VoiceCommand.SetPlaybackSpeed -> finish(AuraVoiceExecutor.applyPlaybackSpeed(command.speed))
        is VoiceCommand.SeekToPercent -> {
            scope.launch {
                val c = ensureLiveController()
                if (c != null && c.duration > 0L) {
                    val targetMs = (c.duration * (command.percent.coerceIn(0, 100) / 100f)).toLong()
                    c.seekTo(targetMs)
                    finish("Jumped to ${command.percent}%")
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No song playing.", isError = true)
                }
            }
        }
        is VoiceCommand.SeekToTime -> {
            scope.launch {
                val c = ensureLiveController()
                if (c != null && c.mediaItemCount > 0) {
                    val maxMs = c.duration.takeIf { it > 0L } ?: command.positionMs
                    val targetMs = command.positionMs.coerceIn(0L, maxMs)
                    c.seekTo(targetMs)
                    val m = (targetMs / 60_000L)
                    val s = (targetMs / 1_000L) % 60L
                    finish("Jumped to $m:${s.toString().padStart(2, '0')}")
                } else {
                    consumeResumeFlag(true)
                    recognizer.showFeedback("No song playing.", isError = true)
                }
            }
        }
        VoiceCommand.CheckTimeRemaining -> {
            val c = activeController()
            if (c != null && c.duration > 0L) {
                val remMs = (c.duration - c.currentPosition).coerceAtLeast(0L)
                val m = remMs / 60_000L
                val s = (remMs / 1_000L) % 60L
                finish(if (m > 0) "$m minutes $s seconds left" else "$s seconds left")
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            }
        }
        is VoiceCommand.SetLyricsTranslation -> {
            val desired = command.enabled ?: !com.music.bitchord.data.settings.AppSettings.bilingualLyrics.value
            com.music.bitchord.data.settings.AppSettings.setBilingualLyrics(desired)
            finish(if (desired) "Lyrics translation on" else "Lyrics translation off")
        }
        is VoiceCommand.SetAutoplay -> {
            val desired = command.enabled ?: !com.music.bitchord.data.settings.AppSettings.autoplay.value
            com.music.bitchord.data.settings.AppSettings.setAutoplay(desired)
            finish(if (desired) "Autoplay on" else "Autoplay off")
        }
        is VoiceCommand.SetNothingOsTheme -> {
            com.music.bitchord.data.settings.AppSettings.setNothingOsMode(command.enabled)
            finish(if (command.enabled) "Nothing OS theme on" else "Default theme on")
        }
        is VoiceCommand.SetThemeAppearance -> {
            val mode = when (command.mode) {
                "LIGHT" -> com.music.bitchord.data.settings.ThemeMode.LIGHT
                "SYSTEM" -> com.music.bitchord.data.settings.ThemeMode.SYSTEM
                else -> com.music.bitchord.data.settings.ThemeMode.DARK
            }
            com.music.bitchord.data.settings.AppSettings.setThemeMode(mode)
            finish("${mode.label} theme")
        }
        is VoiceCommand.SetCrossfade -> {
            val secs = command.seconds.coerceIn(0, 12)
            com.music.bitchord.data.settings.AppSettings.setCrossfadeSeconds(secs)
            finish(if (secs == 0) "Crossfade off" else "Crossfade ${secs}s")
        }
        is VoiceCommand.SetLiquidGlass -> {
            com.music.bitchord.data.settings.AppSettings.setLiquidGlass(command.enabled)
            finish(if (command.enabled) "Liquid glass on" else "Liquid glass off")
        }
        is VoiceCommand.SetVideoMode -> {
            com.music.bitchord.data.settings.AppSettings.setUserPrefersVideoMode(command.enabled)
            finish(if (command.enabled) "Video mode on" else "Audio only mode")
        }
        is VoiceCommand.SetHiResAudioOverVideo -> {
            com.music.bitchord.data.settings.AppSettings.setHiResAudioOverVideo(command.enabled)
            finish(if (command.enabled) "Hi-Res studio audio on" else "Standard audio")
        }
        is VoiceCommand.SetPerformanceMode -> {
            com.music.bitchord.data.settings.AppSettings.setHighPerformanceMode(command.enabled)
            com.music.bitchord.data.settings.AppSettings.setReduceAnimation(command.enabled)
            finish(if (command.enabled) "Smooth battery saver on" else "Full visuals restored")
        }
        VoiceCommand.ShareCurrentSong -> {
            val song = latestCurrentSong.value
            if (song != null) {
                val url = "https://auramusic-web-psi.vercel.app/watch?v=${song.videoId}"
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, "Listening to ${song.title} by ${song.artist} on AuraMusic: $url")
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    appContext.startActivity(android.content.Intent.createChooser(shareIntent, "Share Song").apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
                finish("Sharing ${song.title}", dismissImmediately = true)
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback("No song playing.", isError = true)
            }
        }
        VoiceCommand.ShowVoiceHelp -> {
            finish("Try: play song, what's up next, song details, play this artist, skip 30 seconds, bass boost, slowed and reverb, nightcore, high quality, save queue, create playlist, delete download, translate lyrics, share song, or quit app")
        }
        is VoiceCommand.AdjustVolume -> {
            // Destroy SpeechRecognizer immediately (releases Google SODA) and resume player before calling AudioManager.
            recognizer.dismiss()
            consumeResumeFlag(true)
            scope.launch {
                delay(420L)
                val msg = AuraVoiceExecutor.applyVolume(
                    context = com.music.bitchord.MainActivity.activeActivity() ?: appContext,
                    percent = command.percent,
                    deltaSteps = command.deltaSteps,
                    deltaPercent = command.deltaPercent,
                    unmute = command.unmute,
                    controller = activeController(),
                )
                val isMute = command.percent == 0 || msg.contains("Muted", ignoreCase = true)
                if (allowTts && !isMute && msg.isNotBlank()) {
                    speaker.speak(msg)
                }
                recognizer.showFeedback(msg, isError = false)
            }
        }
        VoiceCommand.QuitApp -> finish(AuraVoiceExecutor.quitApp(appContext, latestController.value), shouldResume = false, dismissImmediately = true)

        VoiceCommand.OpenEqualizer -> {
            latestOpenEq.value()
            finish("Opening equalizer", shouldResume = true, dismissImmediately = true)
        }

        VoiceCommand.OpenPartyMode -> {
            latestOpenParty.value()
            finish("Opening Party Mode", shouldResume = true, dismissImmediately = true)
        }

        is VoiceCommand.NavigateTo -> {
            val (ok, msg) = latestNavigateTo.value(command.destination)
            if (ok) {
                finish(msg, shouldResume = true, dismissImmediately = true)
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback(msg, isError = true)
            }
        }

        is VoiceCommand.OpenMilestoneStone -> {
            val (ok, msg) = latestOpenMilestoneStone.value(command.stoneId)
            if (ok) {
                finish(msg, shouldResume = true, dismissImmediately = true)
            } else {
                consumeResumeFlag(true)
                recognizer.showFeedback(msg, isError = true)
            }
        }

        VoiceCommand.AnnounceCurrentSong -> {
            val song = latestCurrentSong.value
            if (song != null) {
                val by = song.artist.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty()
                finish("${song.title}$by")
            } else {
                consumeResumeFlag(false)
                recognizer.showFeedback("Nothing is playing right now.", isError = true)
            }
        }
    }
}
