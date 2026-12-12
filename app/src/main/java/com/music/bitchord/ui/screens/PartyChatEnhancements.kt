package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.listentogether.PartyMember
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
data class PartyPollPayload(
    val question: String,
    val options: List<String>,
)

@Serializable
data class PartyMomentPayload(
    val trackTitle: String,
    val artist: String,
    val timestampMs: Long,
    val quote: String = "",
)

@Serializable
data class PartyTriviaPayload(
    val clue: String,
    val options: List<String>,
    val correctIndex: Int,
)

@Serializable
data class PartyVoicePayload(
    val durationMs: Long,
    val audioBase64: String,
    val waveform: List<Int> = emptyList(),
)

data class PollOptionTally(
    val index: Int,
    val emoji: String,
    val label: String,
    val votes: Int,
    val percent: Int,
    val votedByMe: Boolean,
)

/**
 * Backward-compatible text codec & pure helpers for Jam Party Chat features
 * (Live Polls, Timestamp Moments, Mystery Spoiler Tracks, Trivia, and @Mentions).
 */
object PartyChatCodec {
    const val POLL_PREFIX = "[aura-poll]"
    const val MOMENT_PREFIX = "[aura-moment]"
    const val SPOILER_PREFIX = "[aura-spoiler]"
    const val TRIVIA_PREFIX = "[aura-trivia]"
    const val VOICE_PREFIX = "[aura-voice]"
    const val TRIVIA_REVEAL_EMOJI = "🔓"

    private val pollEmojis = listOf("1️⃣", "2️⃣", "3️⃣", "4️⃣")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun pollOptionEmoji(index: Int): String = pollEmojis.getOrElse(index) { "👍" }

    fun isPollVoteEmoji(emoji: String): Boolean = emoji in pollEmojis

    fun encodePoll(question: String, options: List<String>): String {
        val cleanQ = question.trim().take(120)
        val cleanOpts = options.map { it.trim().take(50) }.filter { it.isNotBlank() }.take(4)
        return POLL_PREFIX + json.encodeToString(PartyPollPayload(cleanQ, cleanOpts))
    }

    fun parsePoll(text: String): PartyPollPayload? {
        if (!text.startsWith(POLL_PREFIX)) return null
        val payload = runCatching {
            json.decodeFromString<PartyPollPayload>(text.removePrefix(POLL_PREFIX).trim())
        }.getOrNull() ?: return null
        if (payload.question.isBlank() || payload.options.size < 2) return null
        return payload
    }

    fun computePollTallies(
        poll: PartyPollPayload,
        reactions: Map<String, List<String>>,
        myMemberId: String?,
    ): Pair<Int, List<PollOptionTally>> {
        val rawCounts = poll.options.indices.map { idx ->
            val emoji = pollOptionEmoji(idx)
            reactions[emoji].orEmpty().distinct()
        }
        val total = rawCounts.sumOf { it.size }.coerceAtLeast(1)
        val totalVotes = rawCounts.sumOf { it.size }
        val tallies = poll.options.mapIndexed { idx, label ->
            val voters = rawCounts[idx]
            val pct = if (totalVotes == 0) 0 else ((voters.size * 100f) / total.toFloat()).roundToInt()
            PollOptionTally(
                index = idx,
                emoji = pollOptionEmoji(idx),
                label = label,
                votes = voters.size,
                percent = pct,
                votedByMe = myMemberId != null && voters.contains(myMemberId),
            )
        }
        return totalVotes to tallies
    }

    fun encodeMoment(trackTitle: String, artist: String, timestampMs: Long, quote: String = ""): String =
        MOMENT_PREFIX + json.encodeToString(
            PartyMomentPayload(
                trackTitle = trackTitle.trim().take(80),
                artist = artist.trim().take(60),
                timestampMs = timestampMs.coerceAtLeast(0L),
                quote = quote.trim().take(120),
            ),
        )

    fun parseMoment(text: String): PartyMomentPayload? {
        if (!text.startsWith(MOMENT_PREFIX)) return null
        return runCatching {
            json.decodeFromString<PartyMomentPayload>(text.removePrefix(MOMENT_PREFIX).trim())
        }.getOrNull()?.takeIf { it.trackTitle.isNotBlank() }
    }

    fun encodeSpoilerText(caption: String): String {
        val clean = caption.trim()
        return if (clean.isBlank()) SPOILER_PREFIX else "$SPOILER_PREFIX $clean"
    }

    fun isSpoilerText(text: String): Boolean = text.startsWith(SPOILER_PREFIX)

    fun unwrapSpoilerCaption(text: String): String =
        text.removePrefix(SPOILER_PREFIX).trim()

    fun encodeTrivia(clue: String, options: List<String>, correctIndex: Int): String {
        val cleanOpts = options.map { it.trim().take(60) }.filter { it.isNotBlank() }.take(4)
        val safeCorrect = correctIndex.coerceIn(0, (cleanOpts.size - 1).coerceAtLeast(0))
        return TRIVIA_PREFIX + json.encodeToString(
            PartyTriviaPayload(
                clue = clue.trim().take(120),
                options = cleanOpts,
                correctIndex = safeCorrect,
            ),
        )
    }

    fun parseTrivia(text: String): PartyTriviaPayload? {
        if (!text.startsWith(TRIVIA_PREFIX)) return null
        val payload = runCatching {
            json.decodeFromString<PartyTriviaPayload>(text.removePrefix(TRIVIA_PREFIX).trim())
        }.getOrNull() ?: return null
        if (payload.options.size < 2 || payload.correctIndex !in payload.options.indices) return null
        return payload
    }

    fun isTriviaControlEmoji(emoji: String): Boolean = isPollVoteEmoji(emoji) || emoji == TRIVIA_REVEAL_EMOJI

    fun buildTriviaRound(candidateSongs: List<Pair<String, String>>, seedIdx: Int = 0): PartyTriviaPayload {
        val fallbacks = listOf(
            "Blinding Lights" to "The Weeknd",
            "Starboy" to "The Weeknd",
            "Levitating" to "Dua Lipa",
            "Night Changes" to "One Direction",
            "Apna Bana Le" to "Arijit Singh",
            "Heat Waves" to "Glass Animals",
        )
        val pool = (candidateSongs + fallbacks)
            .map { it.first.trim() to it.second.trim() }
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }
            .distinctBy { it.first.lowercase(Locale.ROOT) }
        val answerIdxInPool = seedIdx.mod(pool.size)
        val answer = pool[answerIdxInPool]
        val decoys = pool.filterIndexed { i, _ -> i != answerIdxInPool }.shuffled().take(3)
        val combined = (listOf(answer) + decoys).shuffled()
        val correctIndex = combined.indexOfFirst { it.first == answer.first }.coerceAtLeast(0)
        val firstLetters = answer.first.split(" ").filter { it.isNotBlank() }.joinToString(" ") { w ->
            "${w.first()}${"•".repeat((w.length - 1).coerceIn(1, 5))}"
        }
        return PartyTriviaPayload(
            clue = "Artist: ${answer.second} · Title: $firstLetters",
            options = combined.map { it.first },
            correctIndex = correctIndex,
        )
    }

    fun encodeVoice(
        durationMs: Long,
        audioBase64: String,
        waveform: List<Int> = emptyList(),
    ): String {
        val cleanBase64 = audioBase64.trim()
        val cleanWave = waveform.take(24).map { it.coerceIn(5, 100) }
        return VOICE_PREFIX + json.encodeToString(
            PartyVoicePayload(
                durationMs = durationMs.coerceIn(1L, 30_000L),
                audioBase64 = cleanBase64,
                waveform = cleanWave,
            ),
        )
    }

    fun parseVoice(text: String): PartyVoicePayload? {
        if (!text.startsWith(VOICE_PREFIX)) return null
        val payload = runCatching {
            json.decodeFromString<PartyVoicePayload>(text.removePrefix(VOICE_PREFIX).trim())
        }.getOrNull() ?: return null
        if (payload.audioBase64.isBlank() || payload.durationMs <= 0L) return null
        return payload
    }

    fun readablePreview(text: String): String = when {
        parsePoll(text) != null -> "📊 Poll: ${parsePoll(text)!!.question}"
        parseTrivia(text) != null -> "🎯 Guess Track: ${parseTrivia(text)!!.clue}"
        parseVoice(text) != null -> "🎤 Voice note (${formatTimestampMs(parseVoice(text)!!.durationMs)})"
        text.startsWith(VOICE_PREFIX) -> "🎤 Voice note"
        parseMoment(text) != null -> {
            val m = parseMoment(text)!!
            "⏱ ${formatTimestampMs(m.timestampMs)} · ${m.trackTitle}"
        }
        isSpoilerText(text) -> "🎁 Mystery track drop"
        else -> text
    }

    fun formatTimestampMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    fun extractActiveMentionQuery(input: String): String? {
        val atIdx = input.lastIndexOf('@')
        if (atIdx < 0) return null
        if (atIdx > 0 && !input[atIdx - 1].isWhitespace()) return null
        val tail = input.substring(atIdx + 1)
        if (tail.contains(' ') || tail.contains('\n')) return null
        return tail
    }

    fun applyMentionReplacement(input: String, memberName: String): String {
        val atIdx = input.lastIndexOf('@')
        if (atIdx < 0) return input
        val prefix = input.substring(0, atIdx)
        val cleanName = memberName.trim()
        return "$prefix@$cleanName "
    }
}

@Composable
internal fun MentionSuggestionsStrip(
    members: List<PartyMember>,
    query: String,
    myMemberId: String?,
    onSelect: (PartyMember) -> Unit,
) {
    val q = query.trim().lowercase(Locale.ROOT)
    val matches = remember(members, q, myMemberId) {
        members.filter { m ->
            m.memberId != myMemberId &&
                m.displayName.isNotBlank() &&
                (q.isEmpty() || m.displayName.lowercase(Locale.ROOT).contains(q))
        }.take(6)
    }
    if (matches.isEmpty()) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        matches.forEach { member ->
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(member) },
            ) {
                Text(
                    text = "@${member.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun ChatPlusExtrasTray(
    visible: Boolean,
    hasCurrentTrack: Boolean,
    onShareMoment: () -> Unit,
    onOpenPoll: () -> Unit,
    onPickSpoilerTrack: () -> Unit,
    onOpenTrivia: () -> Unit = {},
    onOpenRecap: () -> Unit = {},
) {
    AnimatedVisibility(visible = visible) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hasCurrentTrack) {
                ExtraChatChip(
                    icon = Icons.Rounded.Timer,
                    label = "Share Moment",
                    tint = Color(0xFF38BDF8),
                    onClick = onShareMoment,
                )
            }
            ExtraChatChip(
                icon = Icons.Rounded.Poll,
                label = "Live Poll",
                tint = Color(0xFF10B981),
                onClick = onOpenPoll,
            )
            ExtraChatChip(
                icon = Icons.Rounded.SportsEsports,
                label = "Guess Track",
                tint = Color(0xFFEC4899),
                onClick = onOpenTrivia,
            )
            ExtraChatChip(
                icon = Icons.Rounded.AutoAwesome,
                label = "Mystery Drop",
                tint = Color(0xFFF5C451),
                onClick = onPickSpoilerTrack,
            )
            ExtraChatChip(
                icon = Icons.Rounded.GraphicEq,
                label = "Jam Recap",
                tint = Color(0xFF8B5CF6),
                onClick = onOpenRecap,
            )
        }
    }
}

@Composable
private fun ExtraChatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PartyPollBubbleCard(
    poll: PartyPollPayload,
    reactions: Map<String, List<String>>,
    myMemberId: String?,
    onVote: (String) -> Unit,
) {
    val (totalVotes, tallies) = remember(poll, reactions, myMemberId) {
        PartyChatCodec.computePollTallies(poll, reactions, myMemberId)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Poll,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "LIVE POLL · $totalVotes vote${if (totalVotes == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = poll.question,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tallies.forEach { option ->
                val fillFraction by animateFloatAsState(
                    targetValue = if (totalVotes == 0) 0f else (option.percent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(320),
                    label = "pollBar",
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (option.votedByMe) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onVote(option.emoji) },
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .matchParentSize(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .fillMaxHeight()
                                    .background(
                                        (if (option.votedByMe) MaterialTheme.colorScheme.primary else Color(0xFF38BDF8))
                                            .copy(alpha = 0.22f),
                                    ),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (option.votedByMe) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (option.votedByMe) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Your vote",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${option.percent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (option.votedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartyMomentBubbleCard(
    moment: PartyMomentPayload,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF38BDF8).copy(alpha = 0.2f),
            ) {
                Text(
                    text = PartyChatCodec.formatTimestampMs(moment.timestampMs),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF38BDF8),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = moment.trackTitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (moment.quote.isNotBlank()) "\"${moment.quote}\"" else moment.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun SpoilerTrackWrapper(
    isSpoiler: Boolean,
    content: @Composable () -> Unit,
) {
    if (!isSpoiler) {
        content()
        return
    }
    var revealed by remember { mutableStateOf(false) }
    if (revealed) {
        content()
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, Color(0xFFF5C451).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { revealed = true },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.blur(14.dp)) {
                    content()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                Color.Black.copy(alpha = 0.55f)
                            } else {
                                Color(0xEC121218)
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFFF5C451),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Mystery Track · Tap to reveal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HighlightedChatText(
    text: String,
    textColor: Color,
    mentionColor: Color,
) {
    val mentionRegex = remember { Regex("@[A-Za-z0-9_.-]+") }
    val annotated = remember(text, textColor, mentionColor) {
        buildAnnotatedString {
            var last = 0
            for (match in mentionRegex.findAll(text)) {
                if (match.range.first > last) {
                    append(text.substring(last, match.range.first))
                }
                withStyle(
                    SpanStyle(
                        color = mentionColor,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                ) {
                    append(match.value)
                }
                last = match.range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        color = textColor,
    )
}

@Composable
internal fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    val validOptions = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotBlank() }
    val canSend = question.isNotBlank() && validOptions.size >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create Live Room Poll",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 100) question = it },
                    label = { Text("Question (e.g., Next vibe?)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { if (it.length <= 45) opt1 = it },
                    label = { Text("Option 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { if (it.length <= 45) opt2 = it },
                    label = { Text("Option 2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = opt3,
                    onValueChange = { if (it.length <= 45) opt3 = it },
                    label = { Text("Option 3 (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(question.trim(), validOptions) },
                enabled = canSend,
            ) {
                Text("Send Poll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
internal fun PartyTriviaBubbleCard(
    trivia: PartyTriviaPayload,
    reactions: Map<String, List<String>>,
    myMemberId: String?,
    canReveal: Boolean,
    onVote: (String) -> Unit,
    onReveal: () -> Unit,
) {
    val revealed = reactions[PartyChatCodec.TRIVIA_REVEAL_EMOJI].orEmpty().isNotEmpty()
    val asPoll = remember(trivia) { PartyPollPayload(trivia.clue, trivia.options) }
    val (totalVotes, tallies) = remember(asPoll, reactions, myMemberId) {
        PartyChatCodec.computePollTallies(asPoll, reactions, myMemberId)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = Color(0xFFEC4899),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (revealed) "ANSWER REVEALED · $totalVotes guess${if (totalVotes == 1) "" else "es"}"
                else "GUESS THE TRACK · $totalVotes guess${if (totalVotes == 1) "" else "es"}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (revealed) Color(0xFF10B981) else Color(0xFFEC4899),
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = trivia.clue,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tallies.forEach { option ->
                val isCorrect = option.index == trivia.correctIndex
                val highlightColor = when {
                    revealed && isCorrect -> Color(0xFF10B981)
                    option.votedByMe -> Color(0xFFEC4899)
                    else -> Color(0xFF38BDF8)
                }
                val fillFraction by animateFloatAsState(
                    targetValue = if (totalVotes == 0) 0f else (option.percent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(320),
                    label = "triviaBar",
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(
                        if (revealed && isCorrect) 1.5.dp else 1.dp,
                        if (revealed && isCorrect || option.votedByMe) highlightColor
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !revealed) { onVote(option.emoji) },
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.matchParentSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .fillMaxHeight()
                                    .background(highlightColor.copy(alpha = 0.24f)),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if ((revealed && isCorrect) || option.votedByMe) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (revealed && isCorrect) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Correct answer",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (revealed || totalVotes > 0) "${option.votes}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = highlightColor,
                            )
                        }
                    }
                }
            }
        }

        if (!revealed && canReveal) {
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onReveal,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Reveal Answer 🔓", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CreateTriviaDialog(
    candidateSongs: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSend: (PartyTriviaPayload) -> Unit,
) {
    var seed by remember { mutableStateOf(0) }
    val draft = remember(candidateSongs, seed) { PartyChatCodec.buildTriviaRound(candidateSongs, seed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Start \"Guess the Track\" Game",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = draft.clue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                draft.options.forEachIndexed { idx, opt ->
                    val prefix = if (idx == draft.correctIndex) "✓ " else "• "
                    Text(
                        text = "$prefix$opt",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (idx == draft.correctIndex) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (idx == draft.correctIndex) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSend(draft) }) {
                Text("Start Round")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { seed++ }) {
                    Text("Shuffle 🎲")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
