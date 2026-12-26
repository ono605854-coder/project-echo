package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.model.LearningEpisode
import com.example.model.formatDuration
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.HostAvatar
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.LocalEchoColors

@Composable
fun PodcastStudioScreen(
    episode: LearningEpisode,
    audioState: AudioPlaybackState,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onPlayTurn: (Int) -> Unit,
    onPrevTurn: () -> Unit,
    onNextTurn: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onExportWav: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenLearningCenter: () -> Unit
) {
    val context = LocalContext.current
    val echo = LocalEchoColors.current
    val chipColors = echoMonochromeChipColors()
    val listState = rememberLazyListState()

    val currentIdx = audioState.currentTurnIndex.coerceIn(0, (episode.scriptTurns.size - 1).coerceAtLeast(0))
    val activeTurn = episode.scriptTurns.getOrNull(currentIdx)
    val progress = if (episode.scriptTurns.size <= 1) 1f else currentIdx.toFloat() / episode.scriptTurns.lastIndex

    LaunchedEffect(audioState.currentTurnIndex, audioState.isPlaying) {
        if (audioState.isPlaying && episode.scriptTurns.isNotEmpty()) {
            listState.animateScrollToItem((audioState.currentTurnIndex + 2).coerceAtMost(episode.scriptTurns.size + 1))
        }
    }

    val speeds = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("podcast_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("PODCAST STUDIO", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                    Row {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (episode.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(onClick = {
                            val transcript = episode.scriptTurns.joinToString("\n\n") {
                                "${if (it.speaker == "HOST_B") episode.hostBName else episode.hostAName}: ${it.text}"
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Project Echo: ${episode.title}")
                                putExtra(Intent.EXTRA_TEXT, "${episode.title}\n\n${episode.summary}\n\n--- TRANSCRIPT ---\n$transcript")
                            }
                            context.startActivity(Intent.createChooser(share, "Share Podcast Transcript"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share transcript")
                        }
                    }
                }
            }

            // Elegant Monochrome Audio Player Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${episode.language}  •  ${episode.difficulty}  •  ${episode.tone}  •  ~${episode.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(22.dp))

                    // Two-Host Monochrome Stage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HostAvatar(
                                imageRes = R.drawable.img_host_nova,
                                name = episode.hostAName,
                                accentColor = echo.hostAAccent,
                                isSpeaking = audioState.isPlaying && activeTurn?.speaker != "HOST_B",
                                size = 64.dp
                            )
                            Text(episode.hostAName, style = MaterialTheme.typography.titleSmall)
                            Text(audioState.hostAVoiceLabel, style = MaterialTheme.typography.labelSmall, color = echo.mutedText, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HostAvatar(
                                imageRes = R.drawable.img_host_kai,
                                name = episode.hostBName,
                                accentColor = echo.hostBAccent,
                                isSpeaking = audioState.isPlaying && activeTurn?.speaker == "HOST_B",
                                size = 64.dp
                            )
                            Text(episode.hostBName, style = MaterialTheme.typography.titleSmall)
                            Text(audioState.hostBVoiceLabel, style = MaterialTheme.typography.labelSmall, color = echo.mutedText, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    AudioWaveformVisualizer(
                        isPlaying = audioState.isPlaying,
                        primaryColor = MaterialTheme.colorScheme.onBackground,
                        secondaryColor = echo.mutedText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        barCount = 36
                    )
                    Spacer(Modifier.height(14.dp))

                    // Minimal Timeline
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.onBackground,
                        trackColor = echo.cardAlt
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Turn ${currentIdx + 1}/${episode.scriptTurns.size.coerceAtLeast(1)}  •  ${formatDuration(activeTurn?.timestampSec ?: 0L)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatDuration(episode.scriptTurns.lastOrNull()?.timestampSec ?: 0L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Large Charcoal Play/Pause Control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevTurn, modifier = Modifier.testTag("podcast_prev_button")) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous turn", modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(20.dp))
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = echo.primaryButtonBg,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("podcast_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "Pause podcast" else "Play podcast",
                                    tint = echo.primaryButtonContent,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(20.dp))
                        IconButton(onClick = onNextTurn, modifier = Modifier.testTag("podcast_next_button")) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next turn", modifier = Modifier.size(28.dp))
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Clean Playback Speed Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        speeds.forEach { sp ->
                            FilterChip(
                                selected = audioState.playbackSpeed == sp,
                                onClick = { onSpeedChange(sp) },
                                colors = chipColors,
                                label = { Text("${sp}x", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (audioState.error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            audioState.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = echo.warning
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = echo.glassBorder)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EchoSecondaryButton(
                            text = "Export WAV",
                            icon = Icons.Rounded.Download,
                            onClick = onExportWav,
                            testTag = "export_wav_button",
                            modifier = Modifier.weight(1f)
                        )
                        EchoSecondaryButton(
                            text = "Video",
                            icon = Icons.Rounded.MovieCreation,
                            onClick = onOpenVideoStudio,
                            testTag = "open_video_from_podcast",
                            modifier = Modifier.weight(1f)
                        )
                        EchoSecondaryButton(
                            text = "Quiz",
                            icon = Icons.Rounded.School,
                            onClick = onOpenLearningCenter,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Editorial Synchronized Transcript
            item {
                Text("Transcript", style = MaterialTheme.typography.titleLarge)
            }

            itemsIndexed(episode.scriptTurns, key = { idx, t -> "${idx}_${t.timestampSec}" }) { idx, turn ->
                val isCurrent = idx == currentIdx
                val isHostA = turn.speaker != "HOST_B"
                val name = if (isHostA) episode.hostAName else episode.hostBName

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isCurrent) MaterialTheme.colorScheme.onBackground else echo.glassBorder,
                    backgroundColor = if (isCurrent) echo.glassCard else echo.glassCard,
                    onClick = { onPlayTurn(idx) },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HostAvatar(
                                imageRes = if (isHostA) R.drawable.img_host_nova else R.drawable.img_host_kai,
                                name = name,
                                accentColor = echo.hostAAccent,
                                isSpeaking = isCurrent && audioState.isPlaying,
                                size = 26.dp
                            )
                            Text(
                                name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (isCurrent) {
                                EchoBadge(text = "ACTIVE", color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                        Text(
                            formatDuration(turn.timestampSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = echo.mutedText
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        turn.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
