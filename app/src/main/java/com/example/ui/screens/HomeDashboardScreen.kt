package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LearningEpisode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.DashedUploadCard
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalEchoColors
import com.example.viewmodel.StudioDraft

@Composable
fun HomeDashboardScreen(
    profileState: UiState<UserProfile?>,
    episodesState: UiState<List<LearningEpisode>>,
    draft: StudioDraft,
    onCreateEpisodeClick: () -> Unit,
    onOpenEpisodePodcast: (LearningEpisode) -> Unit,
    onOpenEpisodeVideo: (LearningEpisode) -> Unit,
    onOpenEpisodeLearn: (LearningEpisode) -> Unit
) {
    val echo = LocalEchoColors.current
    val profile = (profileState as? UiState.Success)?.data
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "there" } ?: "there"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Minimal Welcome Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Good to see you, $firstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Upload study materials to create a podcast or animated lesson.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    EchoBadge(
                        text = profile?.defaultLanguage ?: "English",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Large Minimal Dashed Upload Material Area
            item {
                DashedUploadCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_upload_area"),
                    onClick = onCreateEpisodeClick
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(echo.secondaryBackground)
                            .border(1.dp, echo.glassBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Upload study material",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Upload study material",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "PDF, JPG/PNG images, TXT/MD, or pasted notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))
                    EchoGradientButton(
                        text = "Create a Learning Episode",
                        icon = Icons.Rounded.Add,
                        onClick = onCreateEpisodeClick,
                        testTag = "home_create_episode_button",
                        modifier = Modifier.widthIn(max = 280.dp)
                    )
                }
            }

            // Minimal Active Generation Progress Indicator
            if (draft.isBusy) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = draft.step.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${draft.step.percent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { draft.step.percent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.onBackground,
                            trackColor = echo.cardAlt
                        )
                    }
                }
            }

            // Simple Podcast & Video Creation Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        onClick = onCreateEpisodeClick,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Create Podcast",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "AI Podcast",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Two-host dialogue with synced transcript",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        onClick = onCreateEpisodeClick,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = "Create Video",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Animated Video",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Clean diagrams, scenes & subtitles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Clean Recent Episodes Header
            item {
                Text(
                    text = "Recent episodes",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            when (episodesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onBackground,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = episodesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val episodes = episodesState.data
                    if (episodes.isEmpty()) {
                        item {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(28.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No episodes yet",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Your generated podcasts and videos will appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(episodes.take(10), key = { it.id }) { ep ->
                            DashboardEpisodeRow(
                                episode = ep,
                                onPodcast = { onOpenEpisodePodcast(ep) },
                                onVideo = { onOpenEpisodeVideo(ep) },
                                onLearn = { onOpenEpisodeLearn(ep) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DashboardEpisodeRow(
    episode: LearningEpisode,
    onPodcast: () -> Unit,
    onVideo: () -> Unit,
    onLearn: () -> Unit
) {
    val echo = LocalEchoColors.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_episode_card"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EchoBadge(text = episode.sourceType, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${episode.durationMinutes} min  •  ${episode.language}",
                        style = MaterialTheme.typography.bodySmall,
                        color = echo.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                onClick = onPodcast,
                shape = RoundedCornerShape(10.dp),
                color = echo.primaryButtonBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = echo.primaryButtonContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = echo.glassBorder, thickness = 1.dp)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonochromeActionChip(
                text = "Podcast",
                icon = Icons.Rounded.GraphicEq,
                onClick = onPodcast,
                modifier = Modifier.weight(1f)
            )
            MonochromeActionChip(
                text = "Video",
                icon = Icons.Rounded.MovieCreation,
                onClick = onVideo,
                modifier = Modifier.weight(1f)
            )
            MonochromeActionChip(
                text = "Learn",
                icon = Icons.Rounded.School,
                onClick = onLearn,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonochromeActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val echo = LocalEchoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = echo.secondaryBackground,
        border = BorderStroke(1.dp, echo.glassBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
