package com.music.bitchord.ui.components

import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.stats.ListeningStats
import com.music.bitchord.data.stats.ReplayPeriod
import com.music.bitchord.data.telemetry.AuraAnalytics
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.theme.NothingThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private const val AURA_REPO_URL = "https://github.com/likhith3035/Auramusic"
private const val AURA_RELEASES_URL = "https://github.com/likhith3035/Auramusic/releases/latest"

private val POSITIVE_TAGS = listOf("Great sound", "Clean design", "Fast UI", "Love Voice/Party")
private val CONSTRUCTIVE_TAGS = listOf("Playback bug", "Slow loading", "UI issue", "Missing feature")

/**
 * Safely coordinates automatic happy-moment presentation (for existing users after real usage)
 * and manual Settings launches without adding bytecode to BitChordApp.
 */
@Composable
fun AuraExperiencePromptHost(
    isBlocked: Boolean,
    manualOpen: Boolean,
    onClearManualOpen: () -> Unit,
) {
    val onboardingCompleted by AppSettings.onboardingCompleted.collectAsStateWithLifecycle()
    val promptDone by AppSettings.experiencePromptDone.collectAsStateWithLifecycle()
    val sessionCount by AppSettings.appSessionCount.collectAsStateWithLifecycle()

    var autoTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(onboardingCompleted, promptDone, sessionCount, isBlocked, manualOpen) {
        if (manualOpen || autoTriggered || promptDone || !onboardingCompleted || isBlocked) return@LaunchedEffect
        if (sessionCount < 3) return@LaunchedEffect

        val hasRealUsage = withContext(Dispatchers.IO) {
            runCatching {
                ListeningStats.summary(ReplayPeriod.ALL_TIME).totalMs >= 10L * 60_000L
            }.getOrDefault(false)
        } || sessionCount >= 5

        if (!hasRealUsage) return@LaunchedEffect
        delay(2200L)
        if (!promptDone && !isBlocked) {
            autoTriggered = true
        }
    }

    if (manualOpen || autoTriggered) {
        AuraExperienceDialog(
            onDismiss = {
                autoTriggered = false
                AppSettings.setExperiencePromptDone(true)
                onClearManualOpen()
            },
        )
    }
}

/**
 * Centered Liquid Glass rectangular popup with touch-slideable 1-5★ stars, Android 12+ live
 * backdrop blur behind the glass panel, fluid spring height transitions, optional description,
 * and conditional install-source / name capture for existing users.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuraExperienceDialog(
    onDismiss: (submitted: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberHaptics()

    val nothingOsMode by AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val savedName by AppSettings.listenerNickname.collectAsStateWithLifecycle()
    val savedSource by AppSettings.installSource.collectAsStateWithLifecycle()
    val previousStars by AppSettings.experienceRating.collectAsStateWithLifecycle()

    val askName = remember(savedName) { savedName.isBlank() }
    val askInstallSource = remember(savedSource) { savedSource.isBlank() }

    var selectedStars by remember { mutableIntStateOf(previousStars.coerceIn(0, 5)) }
    var activeTouchStar by remember { mutableIntStateOf(0) }
    var comment by remember { mutableStateOf("") }
    var enteredName by remember(savedName) { mutableStateOf(savedName) }
    var selectedInstallSource by remember(savedSource) { mutableStateOf(savedSource) }
    var submitted by remember { mutableStateOf(false) }

    val entryProgress = remember { Animatable(0f) }
    val celebrationProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        entryProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    LaunchedEffect(selectedStars, submitted) {
        if (selectedStars == 5) {
            celebrationProgress.snapTo(0f)
            celebrationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            )
        } else {
            celebrationProgress.snapTo(0f)
        }
    }

    LaunchedEffect(submitted) {
        if (submitted && selectedStars in 1..4) {
            delay(1800L)
            onDismiss(true)
        }
    }

    val accentColor = if (nothingOsMode) NothingThemeTokens.Red else Color(0xFF38BDF8)
    val starGold = Color(0xFFFBBF24)

    fun submitFeedback() {
        val stars = selectedStars.coerceIn(1, 5)
        val cleanName = enteredName.trim().take(40)
        val cleanSource = selectedInstallSource.trim()

        if (cleanName.isNotBlank() && savedName.isBlank()) {
            AppSettings.setListenerNickname(cleanName)
            ListenTogether.setNickname(cleanName)
            AuraAnalytics.trackListenerNamed(
                name = cleanName,
                source = "experience_popup",
                installSource = cleanSource,
            )
        }
        if (cleanSource.isNotBlank() && savedSource.isBlank()) {
            AppSettings.setInstallSource(cleanSource)
            AuraAnalytics.trackInstallSource(cleanSource)
        }

        AppSettings.setExperienceRating(stars)
        AppSettings.setExperiencePromptDone(true)
        AuraAnalytics.trackExperienceFeedback(
            stars = stars,
            comment = comment,
            listenerName = cleanName.ifBlank { savedName },
            installSource = cleanSource.ifBlank { savedSource },
            androidSdk = Build.VERSION.SDK_INT,
            nothingMode = nothingOsMode,
        )
        focusManager.clearFocus()
        submitted = true
    }

    Dialog(
        onDismissRequest = { onDismiss(submitted) },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Real Android 12+ live window backdrop blur behind the Liquid Glass card
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 40
                    }
                }
            }
            onDispose {
                if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f * entryProgress.value.coerceIn(0f, 1f)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onDismiss(submitted) },
                )
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val p = entryProgress.value.coerceIn(0f, 1.08f)
            val glassGradient = if (nothingOsMode) {
                listOf(Color(0xDC16171C), Color(0xEA0C0D12))
            } else {
                listOf(Color(0xD820283A), Color(0xE810141F))
            }

            // Centered Liquid Glass Rectangular Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val s = 0.92f + 0.08f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 32f
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(glassGradient))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.12f),
                                accentColor.copy(alpha = 0.34f),
                            ),
                        ),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}, // Block outside dismiss on card body taps
                    ),
            ) {
                // Specular glass sheen along the upper edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.13f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                AnimatedContent(
                    targetState = submitted,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))) togetherWith
                            fadeOut(tween(150))
                    },
                    label = "experience_dialog_state",
                ) { isSubmitted ->
                    if (isSubmitted) {
                        ThankYouContent(
                            stars = selectedStars,
                            accentColor = accentColor,
                            starGold = starGold,
                            onShareApp = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Check out AuraMusic — lossless playback, Party Mode & offline voice control: $AURA_RELEASES_URL",
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share AuraMusic"))
                            },
                            onStarGitHub = {
                                runCatching { uriHandler.openUri(AURA_REPO_URL) }
                            },
                            onDone = { onDismiss(true) },
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 22.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accentColor.copy(alpha = 0.15f),
                                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.38f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "AuraMusic Experience",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onDismiss(false) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = Color.White.copy(alpha = 0.68f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = if (savedName.isNotBlank()) {
                                    "How's AuraMusic, $savedName?"
                                } else {
                                    "How's your experience?"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Slide or tap the stars to rate & share quick feedback.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(16.dp))

                            SlideableStarRatingBar(
                                selectedStars = selectedStars,
                                activeTouchStar = activeTouchStar,
                                starGold = starGold,
                                accentColor = accentColor,
                                celebrationProgress = celebrationProgress.value,
                                onStarScrub = { newStar, isTouchActive ->
                                    if (newStar in 1..5 && newStar != selectedStars) {
                                        haptics.play(Haptic.Tap)
                                        selectedStars = newStar
                                    }
                                    activeTouchStar = if (isTouchActive) newStar else 0
                                },
                            )

                            AnimatedVisibility(
                                visible = selectedStars > 0,
                                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
                            ) {
                                val caption = when (selectedStars) {
                                    5 -> "Obsessed! 5/5 ★"
                                    4 -> "Loved it — 4/5 ★"
                                    3 -> "Good — 3/5 ★"
                                    2 -> "Okay — 2/5 ★"
                                    else -> "Rough — 1/5 ★"
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = (if (selectedStars >= 4) starGold else accentColor).copy(alpha = 0.14f),
                                    modifier = Modifier.padding(top = 10.dp),
                                ) {
                                    Text(
                                        text = caption,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selectedStars >= 4) starGold else accentColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = selectedStars > 0,
                                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                ) {
                                    val tags = if (selectedStars >= 4) POSITIVE_TAGS else CONSTRUCTIVE_TAGS
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        tags.forEach { tag ->
                                            val chosen = comment.contains(tag, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (chosen) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (chosen) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        haptics.play(Haptic.Tap)
                                                        comment = if (chosen) {
                                                            comment.replace(tag, "").replace("  ", " ").trim().trim(',').trim()
                                                        } else if (comment.isBlank()) {
                                                            tag
                                                        } else {
                                                            "${comment.trim().trimEnd(',')}, $tag".take(280)
                                                        }
                                                    },
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (chosen) Color.White else Color.White.copy(alpha = 0.80f),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = comment,
                                        onValueChange = { comment = it.take(280) },
                                        label = {
                                            Text(
                                                if (selectedStars >= 4) "What do you enjoy most? (Optional)"
                                                else "What can we improve? (Optional)",
                                            )
                                        },
                                        placeholder = { Text("Describe your experience...") },
                                        maxLines = 3,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color(0x550A0C12),
                                            unfocusedContainerColor = Color(0x3D0A0C12),
                                            focusedBorderColor = accentColor,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = accentColor,
                                            unfocusedLabelColor = Color.White.copy(alpha = 0.62f),
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            // Conditional missing info for older/existing users
                            if (askName) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = enteredName,
                                    onValueChange = { enteredName = it.take(40) },
                                    label = { Text("Your name (Optional)") },
                                    placeholder = { Text("So we know who left feedback") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0x550A0C12),
                                        unfocusedContainerColor = Color(0x3D0A0C12),
                                        focusedBorderColor = accentColor,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedLabelColor = accentColor,
                                        unfocusedLabelColor = Color.White.copy(alpha = 0.62f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (askInstallSource) {
                                Spacer(Modifier.height(12.dp))
                                InlineInstallSourceDropdown(
                                    selectedId = selectedInstallSource,
                                    onSelect = { selectedInstallSource = it },
                                    accentColor = accentColor,
                                    title = "Where did you get AuraMusic? (Optional)",
                                    containerColor = Color(0x550A0C12),
                                    onBeforeExpand = { focusManager.clearFocus() },
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        AppSettings.setExperiencePromptDone(true)
                                        onDismiss(false)
                                    },
                                    modifier = Modifier.weight(0.9f),
                                ) {
                                    Text(
                                        text = "Not now",
                                        color = Color.White.copy(alpha = 0.68f),
                                        fontWeight = FontWeight.Medium,
                                    )
                                }

                                Button(
                                    onClick = { submitFeedback() },
                                    enabled = selectedStars in 1..5,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedStars == 5) starGold else Color.White,
                                        contentColor = Color(0xFF0A0B0F),
                                        disabledContainerColor = Color.White.copy(alpha = 0.2f),
                                        disabledContentColor = Color.White.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(46.dp),
                                ) {
                                    Text(
                                        text = "Submit",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideableStarRatingBar(
    selectedStars: Int,
    activeTouchStar: Int,
    starGold: Color,
    accentColor: Color,
    celebrationProgress: Float,
    onStarScrub: (star: Int, isTouchActive: Boolean) -> Unit,
) {
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val latestOnStarScrub by rememberUpdatedState(onStarScrub)

    fun starForOffsetX(xPx: Float): Int {
        if (rowWidthPx <= 0) return 1
        val fraction = (xPx / rowWidthPx.toFloat()).coerceIn(0f, 1f)
        return ceil(fraction * 5f).toInt().coerceIn(1, 5)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        if (selectedStars == 5 && celebrationProgress in 0.02f..0.98f) {
            SparkleBurstCanvas(
                progress = celebrationProgress,
                gold = starGold,
                accent = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(
                0.8.dp,
                if (selectedStars == 5) starGold.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.12f),
            ),
        ) {
            Row(
                modifier = Modifier
                    .onSizeChanged { rowWidthPx = it.width }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            var current = starForOffsetX(down.position.x)
                            latestOnStarScrub(current, true)
                            drag(down.id) { change ->
                                change.consume()
                                current = starForOffsetX(change.position.x)
                                latestOnStarScrub(current, true)
                            }
                            latestOnStarScrub(current, false)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                (1..5).forEach { index ->
                    val filled = index <= selectedStars
                    val isTouchFocal = index == activeTouchStar
                    val isFifthCelebrate = index == 5 && selectedStars == 5
                    val targetScale = when {
                        isTouchFocal -> 1.28f
                        isFifthCelebrate -> 1.22f
                        filled -> 1.12f
                        else -> 0.96f
                    }
                    val starScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "star_scale_$index",
                    )
                    val starTint by animateColorAsState(
                        targetValue = if (filled) starGold else Color.White.copy(alpha = 0.34f),
                        animationSpec = tween(140),
                        label = "star_tint_$index",
                    )

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .scale(starScale)
                            .clip(CircleShape)
                            .background(
                                if (filled) starGold.copy(alpha = if (isTouchFocal) 0.24f else 0.13f)
                                else Color.Transparent,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "$index stars",
                            tint = starTint,
                            modifier = Modifier.size(31.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThankYouContent(
    stars: Int,
    accentColor: Color,
    starGold: Color,
    onShareApp: () -> Unit,
    onStarGitHub: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background((if (stars == 5) starGold else accentColor).copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (stars == 5) Icons.Rounded.Favorite else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (stars == 5) starGold else accentColor,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (stars == 5) "Thank you for 5 stars!" else "Thank you for the feedback!",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (stars == 5) {
                "Your support keeps AuraMusic fast, ad-free, and independent."
            } else {
                "Your rating and notes help make every update better."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )

        if (stars == 5) {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onShareApp,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Share App", color = Color.White, fontSize = 12.sp)
                }
                Button(
                    onClick = onStarGitHub,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = starGold,
                        contentColor = Color(0xFF0A0B0F),
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("GitHub", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onDone) {
            Text("Done", color = accentColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SparkleBurstCanvas(
    progress: Float,
    gold: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val violet = Color(0xFFA78BFA)
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.width * 0.45f
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val particleCount = 20
        for (i in 0 until particleCount) {
            val angle = (2.0 * PI * i / particleCount) + 0.14
            val dist = maxRadius * (0.24f + 0.76f * progress)
            val px = center.x + (cos(angle) * dist).toFloat()
            val py = center.y + (sin(angle) * dist * 0.52f).toFloat() + (progress * progress * 10f)
            val radius = (6.2f * (1f - progress * 0.55f)).coerceAtLeast(1.8f)
            val color = when (i % 3) {
                0 -> gold
                1 -> accent
                else -> violet
            }
            drawCircle(
                color = color.copy(alpha = alpha * 0.88f),
                radius = radius,
                center = Offset(px, py),
            )
        }
    }
}
