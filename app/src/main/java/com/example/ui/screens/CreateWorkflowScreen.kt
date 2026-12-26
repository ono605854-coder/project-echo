package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EchoOptions
import com.example.model.GenerationConfig
import com.example.model.ScriptTurn
import com.example.ui.components.DashedUploadCard
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.EchoSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.HostAvatar
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEchoColors
import com.example.viewmodel.StudioDraft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateWorkflowScreen(
    draft: StudioDraft,
    onPickDocument: (android.net.Uri) -> Unit,
    onClearDocument: () -> Unit,
    onPastedTextChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    onUpdateConfig: (GenerationConfig) -> Unit,
    onGenerateScript: () -> Unit,
    onUpdateTurn: (Int, ScriptTurn) -> Unit,
    onRemoveTurn: (Int) -> Unit,
    onAddTurn: (String, String) -> Unit,
    onProduceEpisode: () -> Unit,
    onResetDraft: () -> Unit
) {
    val echo = LocalEchoColors.current
    val chipColors = echoMonochromeChipColors()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onPickDocument) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onPickDocument) }

    var editingTurnIndex by remember { mutableIntStateOf(-1) }
    var showAddTurnDialog by remember { mutableStateOf(false) }

    val activeStep = when {
        draft.scriptTurns.isNotEmpty() -> 4
        draft.analysis != null -> 3
        else -> 1
    }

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
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("STUDIO", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                        Text("Create learning episode", style = MaterialTheme.typography.headlineLarge)
                    }
                    if (draft.analysis != null || draft.extracted != null || draft.pastedText.isNotBlank()) {
                        TextButton(onClick = onResetDraft, modifier = Modifier.testTag("reset_draft_button")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }
            }

            // Minimal Stepper Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StepPill("1. Upload", done = draft.analysis != null, active = activeStep == 1)
                    StepPill("2. Analysis", done = draft.analysis != null, active = draft.analysis != null && draft.scriptTurns.isEmpty())
                    StepPill("3. Hosts & Mode", done = draft.scriptTurns.isNotEmpty(), active = activeStep == 3)
                    StepPill("4. Script", done = draft.savedEpisodeId != null, active = activeStep == 4)
                }
            }

            // Monochrome Processing Feedback
            if (draft.isBusy) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(draft.step.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${draft.step.percent}%",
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

            // Error Banner (functional status color only)
            if (draft.error != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = "Error", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                text = draft.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // ---- STEP 1: LARGE WHITE DASHED UPLOAD PAGE ----
            item {
                DashedUploadCard(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(echo.secondaryBackground)
                            .border(1.dp, echo.glassBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.UploadFile,
                            contentDescription = "Upload document",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Upload study material", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Supported: PDF (OCR & formulas), JPG/PNG images, TXT/MD, or pasted notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EchoSecondaryButton(
                            text = "PDF / TXT",
                            icon = Icons.Rounded.PictureAsPdf,
                            enabled = !draft.isBusy,
                            onClick = {
                                docPicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "text/plain",
                                        "text/markdown",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                                    )
                                )
                            },
                            testTag = "upload_pdf_button",
                            modifier = Modifier.weight(1f)
                        )
                        EchoSecondaryButton(
                            text = "Image OCR",
                            icon = Icons.Rounded.Image,
                            enabled = !draft.isBusy,
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTag = "upload_image_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = draft.extracted != null) {
                        val file = draft.extracted
                        if (file != null) {
                            Column(modifier = Modifier.padding(top = 16.dp).fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = echo.secondaryBackground,
                                    border = BorderStroke(1.dp, echo.glassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (file.sourceType == "PDF") Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${file.sourceType} • ${file.pageCount} page(s)${file.note?.let { " • $it" }.orEmpty()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                        IconButton(onClick = onClearDocument) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove file")
                                        }
                                    }
                                }
                                if (file.pageBitmaps.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        file.pageBitmaps.forEachIndexed { idx, bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Preview page ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 82.dp, height = 108.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.dp, echo.glassBorder, RoundedCornerShape(8.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = draft.pastedText,
                        onValueChange = onPastedTextChange,
                        label = { Text("Or paste lecture notes, chapters, or formulas") },
                        placeholder = { Text("Paste study notes here...") },
                        minLines = 3,
                        maxLines = 7,
                        enabled = !draft.isBusy && draft.extracted == null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pasted_notes_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EchoBadge(text = "Language: ${draft.config.language}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (draft.extracted != null) "Ready for OCR" else "${draft.pastedText.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = echo.mutedText
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    EchoGradientButton(
                        text = if (draft.analysis == null) "Analyze study material" else "Re-analyze material",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onAnalyze,
                        enabled = !draft.isBusy && (draft.extracted != null || draft.pastedText.isNotBlank()),
                        testTag = "analyze_material_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // ---- STEP 2: FACT-GROUNDED ANALYSIS ----
            if (draft.analysis != null) {
                val analysis = draft.analysis
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EchoBadge(text = "2. FACT-GROUNDED ANALYSIS", color = echo.success, icon = Icons.Rounded.CheckCircle)
                            EchoBadge(text = "${analysis.formulas.size} formulas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(analysis.title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            analysis.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (analysis.keyTakeaways.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = echo.glassBorder)
                            Spacer(Modifier.height(12.dp))
                            Text("Key takeaways", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            analysis.keyTakeaways.take(5).forEach { point ->
                                Text("• $point", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }

                        if (analysis.formulas.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Text("Preserved formulas", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            analysis.formulas.take(4).forEach { f ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = echo.secondaryBackground,
                                    border = BorderStroke(1.dp, echo.glassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(f.label, style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                                        Text(f.expression, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleMedium)
                                        if (f.explanation.isNotBlank()) {
                                            Text(f.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }

                        if (analysis.uncertainFlags.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = echo.warning.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, echo.warning.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = echo.warning, modifier = Modifier.size(16.dp))
                                        Text("Uncertain or missing details", style = MaterialTheme.typography.labelSmall, color = echo.warning)
                                    }
                                    analysis.uncertainFlags.forEach { flag ->
                                        Text("• $flag", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // ---- STEP 3: CONFIGURE OUTPUT & HOSTS ----
                item {
                    val cfg = draft.config
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                        Text("3. Configure studio & hosts", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(14.dp))

                        Text("Output format", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EchoOptions.outputModes.forEach { mode ->
                                FilterChip(
                                    selected = cfg.outputMode == mode,
                                    onClick = { onUpdateConfig(cfg.copy(outputMode = mode)) },
                                    colors = chipColors,
                                    label = { Text(if (mode == "BOTH") "Podcast + Video" else mode.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Language", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EchoOptions.languages.forEach { lang ->
                                FilterChip(
                                    selected = cfg.language == lang,
                                    onClick = { onUpdateConfig(cfg.copy(language = lang)) },
                                    colors = chipColors,
                                    label = { Text(lang) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Difficulty & duration", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EchoOptions.difficulties.forEach { diff ->
                                FilterChip(
                                    selected = cfg.difficulty == diff,
                                    onClick = { onUpdateConfig(cfg.copy(difficulty = diff)) },
                                    colors = chipColors,
                                    label = { Text(diff) }
                                )
                            }
                            EchoOptions.durations.forEach { dur ->
                                FilterChip(
                                    selected = cfg.durationMinutes == dur,
                                    onClick = { onUpdateConfig(cfg.copy(durationMinutes = dur)) },
                                    colors = chipColors,
                                    label = { Text("${dur}m") }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Tone & resolution", style = MaterialTheme.typography.labelSmall, color = echo.mutedText)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EchoOptions.tones.forEach { tone ->
                                FilterChip(
                                    selected = cfg.tone == tone,
                                    onClick = { onUpdateConfig(cfg.copy(tone = tone)) },
                                    colors = chipColors,
                                    label = { Text(tone) }
                                )
                            }
                            EchoOptions.resolutions.forEach { res ->
                                FilterChip(
                                    selected = cfg.videoResolution == res,
                                    onClick = { onUpdateConfig(cfg.copy(videoResolution = res)) },
                                    colors = chipColors,
                                    label = { Text(res) }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = cfg.hostAName,
                                onValueChange = { onUpdateConfig(cfg.copy(hostAName = it.take(30))) },
                                label = { Text("Host A (Teacher)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cfg.hostBName,
                                onValueChange = { onUpdateConfig(cfg.copy(hostBName = it.take(30))) },
                                label = { Text("Host B (Curious)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        EchoGradientButton(
                            text = if (draft.scriptTurns.isEmpty()) "Generate two-host script" else "Regenerate script",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onGenerateScript,
                            enabled = !draft.isBusy,
                            testTag = "generate_script_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // ---- STEP 4: SCRIPT REVIEW & EDITOR ----
            if (draft.scriptTurns.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("4. Review & edit script", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "${draft.scriptTurns.size} dialogue turns • Tap any line to refine",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        EchoSecondaryButton(
                            text = "Add",
                            icon = Icons.Rounded.Add,
                            onClick = { showAddTurnDialog = true },
                            testTag = "add_turn_button"
                        )
                    }
                }

                itemsIndexed(draft.scriptTurns, key = { idx, t -> "${idx}_${t.speaker}_${t.timestampSec}" }) { idx, turn ->
                    val isHostA = turn.speaker != "HOST_B"
                    val hostName = if (isHostA) draft.config.hostAName else draft.config.hostBName
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = if (isHostA) echo.glassCard else echo.secondaryBackground,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { editingTurnIndex = idx }
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HostAvatar(
                                imageRes = if (isHostA) R.drawable.img_host_nova else R.drawable.img_host_kai,
                                name = hostName,
                                accentColor = echo.hostAAccent,
                                isSpeaking = false,
                                size = 34.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(hostName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    EchoBadge(text = turn.emotion, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(turn.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { onRemoveTurn(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete dialogue turn", tint = echo.mutedText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    EchoGradientButton(
                        text = if (draft.config.outputMode == "PODCAST") "Save podcast & learning pack" else "Generate scenes & save episode",
                        icon = Icons.Rounded.MovieCreation,
                        onClick = onProduceEpisode,
                        enabled = !draft.isBusy,
                        testTag = "produce_episode_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (editingTurnIndex in draft.scriptTurns.indices) {
        val original = draft.scriptTurns[editingTurnIndex]
        var speaker by remember(editingTurnIndex) { mutableStateOf(original.speaker) }
        var text by remember(editingTurnIndex) { mutableStateOf(original.text) }
        AlertDialog(
            onDismissRequest = { editingTurnIndex = -1 },
            title = { Text("Edit dialogue turn") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EchoSecondaryButton(
                        text = "Speaker: ${if (speaker == "HOST_A") draft.config.hostAName else draft.config.hostBName}",
                        icon = Icons.Rounded.SwapHoriz,
                        onClick = { speaker = if (speaker == "HOST_A") "HOST_B" else "HOST_A" },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Dialogue line") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) {
                        onUpdateTurn(editingTurnIndex, original.copy(speaker = speaker, text = text.trim()))
                    }
                    editingTurnIndex = -1
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTurnIndex = -1 }) { Text("Cancel") }
            }
        )
    }

    if (showAddTurnDialog) {
        var speaker by remember { mutableStateOf("HOST_B") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTurnDialog = false },
            title = { Text("Add dialogue turn") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EchoSecondaryButton(
                        text = "Speaker: ${if (speaker == "HOST_A") draft.config.hostAName else draft.config.hostBName}",
                        icon = Icons.Rounded.SwapHoriz,
                        onClick = { speaker = if (speaker == "HOST_A") "HOST_B" else "HOST_A" },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("New line") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) onAddTurn(speaker, text)
                    showAddTurnDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTurnDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StepPill(
    label: String,
    done: Boolean,
    active: Boolean
) {
    val echo = LocalEchoColors.current
    val bg = if (active) echo.primaryButtonBg else echo.glassCard
    val fg = if (active) echo.primaryButtonContent else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (active) echo.primaryButtonBg else echo.glassBorder
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (done) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (active) fg else echo.success,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}
