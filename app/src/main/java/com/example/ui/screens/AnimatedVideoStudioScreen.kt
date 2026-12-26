package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.model.EchoOptions
import com.example.model.LearningEpisode
import com.example.model.VideoScene
import com.example.ui.components.EchoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.HostAvatar
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEchoColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedVideoStudioScreen(
    episode: LearningEpisode,
    audioState: AudioPlaybackState,
    regeneratingSceneIndex: Int?,
    onBack: () -> Unit,
    onToggleAudio: () -> Unit,
    onUpdateScene: (VideoScene) -> Unit,
    onRegenerateScene: (Int, String) -> Unit,
    onResolutionChange: (String) -> Unit
) {
    val context = LocalContext.current
    val echo = LocalEchoColors.current
    val chipColors = echoMonochromeChipColors()
    val scenes = episode.scenes.ifEmpty {
        listOf(
            VideoScene(
                sceneIndex = 0,
                title = episode.title,
                visualType = "SUMMARY_PULSE",
                narrationText = episode.summary,
                subtitleText = episode.summary.take(120),
                durationSec = 10,
                accentHex = "#292929",
                nodes = episode.keyTakeaways.take(4).ifEmpty { listOf("Core Concept", "Key Insight", "Takeaway") },
                formula = episode.formulas.firstOrNull()?.expression.orEmpty()
            )
        )
    }

    var currentSceneIdx by remember(episode.id) { mutableIntStateOf(0) }
    var isVideoPlaying by remember { mutableStateOf(true) }
    var sceneProgress by remember { mutableFloatStateOf(0f) }
    var showAvatars by remember { mutableStateOf(true) }
    var showSubtitles by remember { mutableStateOf(true) }
    var editingScene by remember { mutableStateOf<VideoScene?>(null) }
    var regenTargetIndex by remember { mutableStateOf<Int?>(null) }

    val safeIdx = currentSceneIdx.coerceIn(0, scenes.lastIndex)
    val activeScene = scenes[safeIdx]

    LaunchedEffect(isVideoPlaying, safeIdx, activeScene.durationSec) {
        if (!isVideoPlaying) return@LaunchedEffect
        val stepMs = 80L
        val totalMs = (activeScene.durationSec.coerceIn(5L, 45L)) * 1000L
        while (isVideoPlaying) {
            delay(stepMs)
            sceneProgress += stepMs.toFloat() / totalMs
            if (sceneProgress >= 1f) {
                sceneProgress = 0f
                currentSceneIdx = (safeIdx + 1) % scenes.size
            }
        }
    }

    val stageBg = if (echo.isDark) Color(0xFF111111) else Color(0xFF171717)
    val stageFg = Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Minimal Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("video_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("VIDEO STUDIO", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                    IconButton(onClick = {
                        var cursor = 0L
                        val srt = scenes.mapIndexed { i, sc ->
                            val start = formatSrt(cursor)
                            cursor += sc.durationSec * 1000L
                            val end = formatSrt(cursor)
                            "${i + 1}\n$start --> $end\n${sc.subtitleText.ifBlank { sc.narrationText }}\n"
                        }.joinToString("\n")
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${episode.title} — Subtitles (SRT)")
                            putExtra(Intent.EXTRA_TEXT, srt)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export SRT Subtitles"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export SRT subtitles")
                    }
                }
            }

            // Large Minimal Monochrome 16:9 Preview Canvas
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(stageBg)
                        .border(1.dp, echo.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    ProgrammaticSceneCanvas(
                        scene = activeScene,
                        progress = sceneProgress,
                        isPlaying = isVideoPlaying,
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = "SCENE ${safeIdx + 1}/${scenes.size}  •  ${activeScene.visualType.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = episode.videoResolution,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = activeScene.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = stageFg,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        if (activeScene.formula.isNotBlank() && activeScene.visualType == "FORMULA_SPOTLIGHT") {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = activeScene.formula,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (showAvatars) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 48.dp, end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HostAvatar(
                                imageRes = R.drawable.img_host_nova,
                                name = episode.hostAName,
                                accentColor = Color.White,
                                isSpeaking = audioState.isPlaying && audioState.activeSpeaker != "HOST_B",
                                size = 28.dp
                            )
                            HostAvatar(
                                imageRes = R.drawable.img_host_kai,
                                name = episode.hostBName,
                                accentColor = Color.White,
                                isSpeaking = audioState.isPlaying && audioState.activeSpeaker == "HOST_B",
                                size = 28.dp
                            )
                        }
                    }

                    if (showSubtitles) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = activeScene.subtitleText.ifBlank { activeScene.narrationText },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Minimal Timeline & Subtitle Controls
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                    LinearProgressIndicator(
                        progress = { sceneProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.onBackground,
                        trackColor = echo.cardAlt
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                onClick = {
                                    isVideoPlaying = !isVideoPlaying
                                    onToggleAudio()
                                },
                                shape = CircleShape,
                                color = echo.primaryButtonBg,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("video_play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isVideoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isVideoPlaying) "Pause preview" else "Play preview",
                                        tint = echo.primaryButtonContent
                                    )
                                }
                            }
                            Column {
                                Text(if (isVideoPlaying) "Playing preview" else "Paused", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Duration: ${activeScene.durationSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = echo.mutedText
                                )
                            }
                        }

                        val switchColors = SwitchDefaults.colors(
                            checkedThumbColor = echo.primaryButtonContent,
                            checkedTrackColor = echo.primaryButtonBg,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = echo.cardAlt,
                            uncheckedBorderColor = echo.glassBorder
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitles", modifier = Modifier.size(16.dp))
                                Switch(checked = showSubtitles, onCheckedChange = { showSubtitles = it }, colors = switchColors)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Hosts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Switch(checked = showAvatars, onCheckedChange = { showAvatars = it }, colors = switchColors)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EchoOptions.resolutions.forEach { res ->
                            FilterChip(
                                selected = episode.videoResolution == res,
                                onClick = { onResolutionChange(res) },
                                colors = chipColors,
                                label = { Text("Export $res") }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Programmatic motion preview runs locally at 60fps. Use the share button to export timed SRT captions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = echo.mutedText
                    )
                }
            }

            // Distraction-Free Scene Editor List
            item {
                Text("Scenes (${scenes.size})", style = MaterialTheme.typography.titleLarge)
            }

            itemsIndexed(scenes, key = { idx, s -> "${idx}_${s.sceneIndex}" }) { idx, scene ->
                val isSelected = idx == safeIdx
                val isRegen = regeneratingSceneIndex == idx

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isSelected) MaterialTheme.colorScheme.onBackground else echo.glassBorder,
                    onClick = {
                        currentSceneIdx = idx
                        sceneProgress = 0f
                    },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            EchoBadge(text = "S${idx + 1} • ${scene.visualType.replace('_', ' ')}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(scene.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                scene.subtitleText.ifBlank { scene.narrationText },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { editingScene = scene },
                                modifier = Modifier.testTag("edit_scene_$idx")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit scene", modifier = Modifier.size(18.dp))
                            }
                            if (isRegen) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onBackground)
                                }
                            } else {
                                IconButton(
                                    onClick = { regenTargetIndex = idx },
                                    modifier = Modifier.testTag("regen_scene_$idx")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate scene with AI", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (scene.nodes.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            scene.nodes.forEach { n ->
                                EchoBadge(text = n, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    editingScene?.let { scene ->
        var title by remember(scene) { mutableStateOf(scene.title) }
        var subtitle by remember(scene) { mutableStateOf(scene.subtitleText) }
        var visualType by remember(scene) { mutableStateOf(scene.visualType) }
        var formula by remember(scene) { mutableStateOf(scene.formula) }

        AlertDialog(
            onDismissRequest = { editingScene = null },
            title = { Text("Edit scene ${scene.sceneIndex + 1}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Scene title") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, minLines = 2)
                    OutlinedTextField(value = formula, onValueChange = { formula = it }, label = { Text("Formula (optional)") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EchoOptions.visualTypes.forEach { vt ->
                            FilterChip(
                                selected = visualType == vt,
                                onClick = { visualType = vt },
                                colors = chipColors,
                                label = { Text(vt.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateScene(scene.copy(title = title.trim(), subtitleText = subtitle.trim(), visualType = visualType, formula = formula.trim()))
                    editingScene = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingScene = null }) { Text("Cancel") }
            }
        )
    }

    regenTargetIndex?.let { idx ->
        var instruction by remember(idx) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { regenTargetIndex = null },
            title = { Text("Regenerate scene ${idx + 1}") },
            text = {
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("How should Gemini refine this scene?") },
                    placeholder = { Text("e.g., Turn into a formula spotlight") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRegenerateScene(idx, instruction)
                    regenTargetIndex = null
                }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { regenTargetIndex = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProgrammaticSceneCanvas(
    scene: VideoScene,
    progress: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = Color.White
    val transition = rememberInfiniteTransition(label = "scene_anim")
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 7000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = minOf(size.width, size.height)

        // Minimal architectural grid
        val step = 52f
        var x = 0f
        while (x < size.width) {
            drawLine(lineColor.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(lineColor.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }

        when (scene.visualType) {
            "CONCEPT_MAP" -> {
                val count = scene.nodes.size.coerceIn(3, 6)
                val radius = minDim * 0.34f
                for (i in 0 until count) {
                    val angle = orbit * 0.22f + (i * 2f * PI.toFloat() / count)
                    val nx = cx + cos(angle) * radius * 1.35f
                    val ny = cy + sin(angle) * radius * 0.85f
                    drawLine(lineColor.copy(alpha = 0.26f), Offset(cx, cy), Offset(nx, ny), strokeWidth = 1.5f)
                    val px = cx + (nx - cx) * progress
                    val py = cy + (ny - cy) * progress
                    drawCircle(color = lineColor, radius = 4f, center = Offset(px, py))
                    drawCircle(color = lineColor.copy(alpha = 0.14f), radius = 16f * pulse, center = Offset(nx, ny), style = Stroke(1.5f))
                    drawCircle(color = lineColor.copy(alpha = 0.8f), radius = 5.5f, center = Offset(nx, ny))
                }
                drawCircle(color = lineColor.copy(alpha = 0.18f), radius = 38f * pulse, center = Offset(cx, cy), style = Stroke(1.5f))
            }
            "DIAGRAM_FLOW" -> {
                val count = 4
                val startX = size.width * 0.14f
                val endX = size.width * 0.86f
                val span = (endX - startX) / (count - 1)
                val activeNode = (progress * count).toInt().coerceIn(0, count - 1)
                val path = Path().apply {
                    moveTo(startX, cy)
                    lineTo(endX, cy)
                }
                drawPath(path, lineColor.copy(alpha = 0.24f), style = Stroke(width = 2f, cap = StrokeCap.Round))
                for (i in 0 until count) {
                    val px = startX + i * span
                    val isAct = i == activeNode
                    drawRoundRect(
                        color = if (isAct) lineColor.copy(alpha = 0.24f) else lineColor.copy(alpha = 0.08f),
                        topLeft = Offset(px - 26f, cy - 20f),
                        size = Size(52f, 40f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = if (isAct) 0.75f else 0.22f),
                        topLeft = Offset(px - 26f, cy - 20f),
                        size = Size(52f, 40f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(1.5f)
                    )
                    drawCircle(color = lineColor.copy(alpha = if (isAct) 1f else 0.45f), radius = if (isAct) 5f else 3.5f, center = Offset(px, cy))
                }
            }
            "FORMULA_SPOTLIGHT" -> {
                drawCircle(
                    color = lineColor.copy(alpha = 0.16f),
                    radius = minDim * 0.36f * pulse,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f)
                )
                drawArc(
                    color = lineColor.copy(alpha = 0.65f),
                    startAngle = orbit * 57.3f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(cx - minDim * 0.42f, cy - minDim * 0.42f),
                    size = Size(minDim * 0.84f, minDim * 0.84f),
                    style = Stroke(width = 2f, cap = StrokeCap.Round)
                )
            }
            "KEY_COMPARE" -> {
                val barCount = 4
                val barW = size.width * 0.09f
                val gap = barW * 0.7f
                val baseLine = size.height * 0.76f
                val startX = cx - ((barCount * barW) + ((barCount - 1) * gap)) / 2f
                for (i in 0 until barCount) {
                    val h = (minDim * 0.22f) + (minDim * 0.32f) * (0.5f + 0.5f * sin(orbit + i * 1.1f))
                    drawRoundRect(
                        color = lineColor.copy(alpha = if (i % 2 == 0) 0.28f else 0.12f),
                        topLeft = Offset(startX + i * (barW + gap), baseLine - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.4f),
                        topLeft = Offset(startX + i * (barW + gap), baseLine - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(1f)
                    )
                }
            }
            else -> {
                for (r in 1..3) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.24f / r),
                        radius = minDim * (0.16f * r) * pulse,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                }
                val dotX = cx + cos(orbit) * minDim * 0.32f
                val dotY = cy + sin(orbit) * minDim * 0.32f
                drawCircle(color = lineColor, radius = 4.5f, center = Offset(dotX, dotY))
            }
        }
    }
}

private fun formatSrt(ms: Long): String {
    val hours = ms / 3_600_000
    val mins = (ms % 3_600_000) / 60_000
    val secs = (ms % 60_000) / 1000
    val remMs = ms % 1000
    return "%02d:%02d:%02d,%03d".format(hours, mins, secs, remMs)
}
