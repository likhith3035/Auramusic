package com.music.bitchord.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.audio.rememberArtistSampleController
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.taste.MusicTasteStore
import com.music.bitchord.data.telemetry.AuraAnalytics
import com.music.bitchord.ui.components.AuraWaveformBrandMark
import com.music.bitchord.ui.components.InlineInstallSourceDropdown
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.theme.NothingThemeTokens

private enum class OnboardingStep {
    WELCOME_AND_NAME,
    CONNECT,
}

/**
 * First-run welcome and onboarding wizard for AuraMusic:
 * Step 1 greets the listener, requires a display/party name, and optionally records how they found AuraMusic.
 * Step 2 highlights free YouTube Music account unlock perks with instant Guest fallback.
 */
@Composable
fun AuraOnboardingScreen(
    onSignInGoogle: () -> Unit,
    onSkipSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nothingOsMode by AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val startupChime by AppSettings.startupChimeEnabled.collectAsStateWithLifecycle()
    val initialNickname by AppSettings.listenerNickname.collectAsStateWithLifecycle()
    val initialInstallSource by AppSettings.installSource.collectAsStateWithLifecycle()

    var step by remember { mutableStateOf(OnboardingStep.WELCOME_AND_NAME) }
    var nickname by remember(initialNickname) {
        mutableStateOf(initialNickname.ifBlank { ListenTogether.nickname() })
    }
    var installSource by remember(initialInstallSource) {
        mutableStateOf(initialInstallSource)
    }
    var showNameError by remember { mutableStateOf(false) }
    var lastReportedName by remember { mutableStateOf("") }
    var lastReportedInstallSource by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current

    fun persistProfile() {
        val cleaned = nickname.trim().take(40)
        val cleanedSource = installSource.trim()
        AppSettings.setListenerNickname(cleaned)
        AppSettings.setInstallSource(cleanedSource)
        if (cleaned.isNotBlank()) {
            ListenTogether.setNickname(cleaned)
            if (cleaned != lastReportedName || cleanedSource != lastReportedInstallSource) {
                lastReportedName = cleaned
                AuraAnalytics.trackListenerNamed(
                    name = cleaned,
                    source = "onboarding",
                    installSource = cleanedSource,
                )
            }
        }
        if (cleanedSource.isNotBlank() && cleanedSource != lastReportedInstallSource) {
            lastReportedInstallSource = cleanedSource
            AuraAnalytics.trackInstallSource(cleanedSource)
        }
    }

    fun finishOnboarding(signIn: Boolean) {
        if (nickname.trim().isBlank()) {
            step = OnboardingStep.WELCOME_AND_NAME
            showNameError = true
            return
        }
        persistProfile()
        AuraAnalytics.trackOnboardingChoice(if (signIn) "signed_in" else "guest")
        AppSettings.setOnboardingCompleted(true)
        if (signIn) onSignInGoogle() else onSkipSignIn()
    }

    BackHandler(enabled = true) {
        if (step == OnboardingStep.CONNECT) {
            step = OnboardingStep.WELCOME_AND_NAME
        } else {
            showNameError = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (nothingOsMode) NothingThemeTokens.Black else Color.Black),
    ) {
        if (!nothingOsMode) {
            AuraLivingMeshBackground()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Segmented progress bar + Back header (no Skip on Name step)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val activeAccent = if (nothingOsMode) NothingThemeTokens.Red else Color.White
                    OnboardingStep.entries.forEachIndexed { idx, _ ->
                        val filled = idx <= step.ordinal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (filled) activeAccent else Color.White.copy(alpha = 0.2f),
                                ),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step.ordinal > 0) {
                        IconButton(
                            onClick = { step = OnboardingStep.entries[step.ordinal - 1] },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                    } else {
                        Spacer(Modifier.size(36.dp))
                    }
                    Spacer(Modifier.size(36.dp))
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                },
                label = "onboarding_step_content",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { currentStep ->
                when (currentStep) {
                    OnboardingStep.WELCOME_AND_NAME -> {
                        WelcomeNameStep(
                            nickname = nickname,
                            showNameError = showNameError,
                            onNicknameChange = {
                                nickname = it.take(40)
                                if (it.isNotBlank()) showNameError = false
                            },
                            installSource = installSource,
                            onInstallSourceChange = { installSource = it },
                            nothingOsMode = nothingOsMode,
                            startupChime = startupChime,
                            onStartupChimeChange = AppSettings::setStartupChimeEnabled,
                            onContinue = {
                                if (nickname.trim().isBlank()) {
                                    showNameError = true
                                } else {
                                    showNameError = false
                                    focusManager.clearFocus()
                                    persistProfile()
                                    step = OnboardingStep.CONNECT
                                }
                            },
                        )
                    }

                    OnboardingStep.CONNECT -> {
                        StepConnectContent(
                            nickname = nickname,
                            nothingOsMode = nothingOsMode,
                            onSignInGoogle = { finishOnboarding(signIn = true) },
                            onStartListening = { finishOnboarding(signIn = false) },
                            onBackToName = { step = OnboardingStep.WELCOME_AND_NAME },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeNameStep(
    nickname: String,
    showNameError: Boolean,
    onNicknameChange: (String) -> Unit,
    installSource: String,
    onInstallSourceChange: (String) -> Unit,
    nothingOsMode: Boolean,
    startupChime: Boolean,
    onStartupChimeChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    val haptics = rememberHaptics()
    val ctaBg = if (nothingOsMode) NothingThemeTokens.Red else Color.White
    val ctaContent = if (nothingOsMode) Color.White else Color(0xFF0A0B0F)
    val fieldAccent = if (nothingOsMode) NothingThemeTokens.Red else Color.White
    val hasValidName = nickname.trim().isNotBlank()
    val focusManager = LocalFocusManager.current

    val ctaContainerColor by animateColorAsState(
        targetValue = if (hasValidName) ctaBg else ctaBg.copy(alpha = 0.42f),
        animationSpec = tween(180),
        label = "cta_bg_color",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(14.dp))
        AuraWaveformBrandMark(
            width = 148.dp,
            height = 78.dp,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Welcome to AuraMusic",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Lossless playback, adaptive output clarity, and synced listening rooms in a fast native player.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            label = { Text("Your name") },
            placeholder = { Text("Enter your name or nickname") },
            isError = showNameError,
            supportingText = if (showNameError) {
                {
                    Text(
                        text = "Please enter your name to continue",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onContinue() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF14151B),
                unfocusedContainerColor = Color(0xFF14151B),
                errorContainerColor = Color(0xFF14151B),
                focusedBorderColor = fieldAccent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = fieldAccent,
                unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Shown in greetings, Replay cards, and Party Mode rooms.",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.52f),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(14.dp))

        InlineInstallSourceDropdown(
            selectedId = installSource,
            onSelect = onInstallSourceChange,
            accentColor = fieldAccent,
            onBeforeExpand = { focusManager.clearFocus() },
        )

        Spacer(Modifier.height(14.dp))

        Surface(
            color = if (nothingOsMode) NothingThemeTokens.Surface else Color(0xFF14151B),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (nothingOsMode) NothingThemeTokens.Border else Color.White.copy(alpha = 0.12f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStartupChimeChange(!startupChime) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = fieldAccent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Startup chime",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = "Play soft harmonic cue on cold launch",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }
                Switch(
                    checked = startupChime,
                    onCheckedChange = onStartupChimeChange,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = fieldAccent,
                        checkedBorderColor = fieldAccent,
                        checkedThumbColor = ctaContent,
                    ),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                haptics.play(Haptic.Tap)
                onContinue()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = ctaContainerColor,
                contentColor = ctaContent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Continue",
                color = ctaContent,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun StepConnectContent(
    nickname: String,
    nothingOsMode: Boolean,
    onSignInGoogle: () -> Unit,
    onStartListening: () -> Unit,
    onBackToName: () -> Unit,
) {
    val accentColor = if (nothingOsMode) NothingThemeTokens.Red else Color(0xFF38BDF8)
    val greeting = if (nickname.isNotBlank()) "Unlock AuraMusic, $nickname" else "Unlock your full AuraMusic"
    val cardColor = if (nothingOsMode) NothingThemeTokens.Surface else Color(0xFF14151B)
    val borderColor = if (nothingOsMode) NothingThemeTokens.Border else Color.White.copy(alpha = 0.14f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Connect YouTube Music for free to sync your universe — or jump straight in as Guest.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(18.dp))

        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SignupPerkRow(
                    icon = Icons.Rounded.Sync,
                    tint = Color(0xFF38BDF8),
                    title = "Cloud Likes & Playlist Sync",
                    subtitle = "Access saved libraries & history across Android & Desktop",
                )
                SignupPerkRow(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = Color(0xFFA855F7),
                    title = "Smarter Personalized Home",
                    subtitle = "Daily discovery & moods tailored to your YouTube profile",
                )
                SignupPerkRow(
                    icon = Icons.Rounded.LibraryMusic,
                    tint = Color(0xFF10B981),
                    title = "Auto-Follow Favorite Artists",
                    subtitle = "Sync chosen singers & music directors cleanly",
                )
                SignupPerkRow(
                    icon = Icons.Rounded.VerifiedUser,
                    tint = Color(0xFFF59E0B),
                    title = "More Reliable Stream Links",
                    subtitle = "Fewer guest blocks during lossless & party sessions",
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = onSignInGoogle,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_google_g),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Connect YouTube Music (Free)",
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onStartListening,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Continue as Guest",
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onBackToName) {
            Text(
                text = "Edit name",
                color = Color.White.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun SignupPerkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
            )
        }
    }
}

/**
 * Standalone reusable modal wrapper for tuning music languages, singers, and music directors
 * from anywhere in Android (What's New CTA, Settings, or deep-link overlay) while managing
 * its own disposable sample audio preview controller.
 */
@Composable
fun AuraMainTasteEditorOverlay(
    onDismiss: () -> Unit,
) {
    val savedTaste by MusicTasteStore.preferences.collectAsStateWithLifecycle()
    val nothingOsMode by AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val previewController = rememberArtistSampleController()
    val previewScope = rememberCoroutineScope()

    com.music.bitchord.ui.taste.MusicTasteEditorDialog(
        initialLanguages = savedTaste.selectedLanguageIds,
        initialArtists = savedTaste.selectedArtists,
        nothingOsMode = nothingOsMode,
        onDismiss = {
            previewController.stop()
            onDismiss()
        },
        onSave = { langs, artists ->
            previewController.stop()
            MusicTasteStore.saveSelection(
                languageIds = langs,
                artists = artists,
                markConfigured = true,
            )
            MusicTasteStore.notifyTasteUpdated(syncSubscriptions = savedTaste.autoSubscribeOnSignIn)
            onDismiss()
        },
        onPreviewArtist = { artist ->
            previewController.togglePreview(artist, previewScope)
        },
        previewingArtistKey = previewController.playingKey,
        previewLoadingArtistKey = previewController.loadingKey,
    )
}

