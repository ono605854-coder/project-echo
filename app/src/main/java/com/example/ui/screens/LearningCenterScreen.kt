package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LearningEpisode
import com.example.model.LessonQaMessage
import com.example.model.UiState
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.EchoSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEchoColors

@Composable
fun LearningCenterScreen(
    episodesState: UiState<List<LearningEpisode>>,
    selectedEpisode: LearningEpisode?,
    qaMessagesState: UiState<List<LessonQaMessage>>,
    isAskingQa: Boolean,
    qaError: String?,
    onSelectEpisode: (String) -> Unit,
    onAskQuestion: (LearningEpisode, String) -> Unit,
    onCreateEpisode: () -> Unit
) {
    val echo = LocalEchoColors.current
    val episodes = (episodesState as? UiState.Success)?.data.orEmpty()
    val activeEpisode = selectedEpisode ?: episodes.firstOrNull()
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Summary", "Flashcards", "Quiz", "Ask AI")
    val chipColors = echoMonochromeChipColors()
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = echo.glassBorder,
        selectedBorderColor = echo.primaryButtonBg
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        if (episodes.isEmpty() || activeEpisode == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = echo.glassCard,
                    border = BorderStroke(1.dp, echo.glassBorder),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Learning Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Generate an episode to unlock chapter summaries, key definitions, formulas, flashcards, quizzes, and your source-grounded tutor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                EchoGradientButton(
                    text = "Create a Learning Episode",
                    onClick = onCreateEpisode,
                    testTag = "learn_empty_create_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            return@Box
        }

        var flashcardIdx by remember(activeEpisode.id) { mutableIntStateOf(0) }
        var isFlipped by remember(activeEpisode.id, flashcardIdx) { mutableStateOf(false) }
        val quizSelections = remember(activeEpisode.id) { mutableStateMapOf<Int, Int>() }
        var questionInput by remember { mutableStateOf("") }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "LEARNING CENTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        activeEpisode.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Episode Switcher
            if (episodes.size > 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        episodes.forEach { ep ->
                            val isSelected = ep.id == activeEpisode.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectEpisode(ep.id) },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                label = {
                                    Text(
                                        ep.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Module Tab Selector
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val isSelected = activeTab == idx
                        FilterChip(
                            selected = isSelected,
                            onClick = { activeTab = idx },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = echo.glassBorder,
                                selectedBorderColor = echo.primaryButtonBg
                            ),
                            label = { Text(label) },
                            modifier = Modifier.testTag("learn_tab_${label.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }

            when (activeTab) {
                // ---- SUMMARY, DEFINITIONS, FORMULAS ----
                0 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Chapter Summary", style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                activeEpisode.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (activeEpisode.keyTakeaways.isNotEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Key Takeaways", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(10.dp))
                                activeEpisode.keyTakeaways.forEachIndexed { index, t ->
                                    Row(
                                        modifier = Modifier.padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "${index + 1}.",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            t,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (activeEpisode.definitions.isNotEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Definitions", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(10.dp))
                                activeEpisode.definitions.forEachIndexed { index, d ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            color = echo.glassBorder
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            d.term,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            d.definition,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (activeEpisode.formulas.isNotEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Functions,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Key Formulas", style = MaterialTheme.typography.titleLarge)
                                }
                                Spacer(Modifier.height(10.dp))
                                activeEpisode.formulas.forEach { f ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = echo.secondaryBackground,
                                        border = BorderStroke(1.dp, echo.glassBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                f.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                f.expression,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            if (f.explanation.isNotBlank()) {
                                                Text(
                                                    f.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (activeEpisode.uncertainFlags.isNotEmpty()) {
                        item {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = echo.warning.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = echo.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Flagged Uncertainties",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = echo.warning
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                activeEpisode.uncertainFlags.forEach { flag ->
                                    Text(
                                        "• $flag",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ---- FLASHCARDS ----
                1 -> {
                    val cards = activeEpisode.flashcards
                    if (cards.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No flashcards generated for this lesson yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val safeCardIdx = flashcardIdx.coerceIn(0, cards.lastIndex)
                        val card = cards[safeCardIdx]
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EchoBadge(
                                    text = "CARD ${safeCardIdx + 1} / ${cards.size}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                EchoBadge(
                                    text = card.sourceNote.ifBlank { "Source" },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        item {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .testTag("flashcard_surface"),
                                backgroundColor = if (isFlipped) echo.cardAlt else echo.glassCard,
                                borderColor = if (isFlipped) MaterialTheme.colorScheme.onBackground else echo.glassBorder,
                                onClick = { isFlipped = !isFlipped }
                            ) {
                                AnimatedContent(targetState = isFlipped, label = "card_flip") { flipped ->
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (flipped) "ANSWER" else "QUESTION  •  TAP TO FLIP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(18.dp))
                                        Text(
                                            text = if (flipped) card.back else card.front,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(20.dp))
                                        Icon(
                                            Icons.Rounded.Flip,
                                            contentDescription = "Flip flashcard",
                                            tint = echo.mutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EchoSecondaryButton(
                                    text = "Previous",
                                    onClick = {
                                        flashcardIdx = (safeCardIdx - 1 + cards.size) % cards.size
                                        isFlipped = false
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                EchoGradientButton(
                                    text = "Next Card",
                                    onClick = {
                                        flashcardIdx = (safeCardIdx + 1) % cards.size
                                        isFlipped = false
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // ---- MULTIPLE-CHOICE QUIZ ----
                2 -> {
                    val questions = activeEpisode.quizQuestions
                    if (questions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No quiz questions generated for this lesson yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val answered = quizSelections.size
                        val correctCount = questions.indices.count { i ->
                            quizSelections[i] == questions[i].correctIndex.toInt()
                        }
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Quiz,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            "Score: $correctCount / ${questions.size}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    EchoBadge(
                                        text = "$answered/${questions.size} answered",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(questions.size, key = { "q_$it" }) { qIdx ->
                            val q = questions[qIdx]
                            val picked = quizSelections[qIdx]
                            val correctIdx = q.correctIndex.toInt()
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "QUESTION ${qIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    EchoBadge(
                                        text = if (q.sourceGrounded) "SOURCE-BASED" else "SUPPLEMENTAL",
                                        color = if (q.sourceGrounded) echo.success else echo.warning
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    q.question,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(12.dp))
                                q.options.forEachIndexed { oIdx, option ->
                                    val isChosen = picked == oIdx
                                    val isRight = oIdx == correctIdx
                                    val border = when {
                                        picked != null && isRight -> echo.success
                                        picked != null && isChosen && !isRight -> echo.danger
                                        else -> echo.glassBorder
                                    }
                                    val bg = when {
                                        picked != null && isRight -> echo.success.copy(alpha = 0.08f)
                                        picked != null && isChosen && !isRight -> echo.danger.copy(alpha = 0.08f)
                                        else -> echo.secondaryBackground
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = bg,
                                        border = BorderStroke(1.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable(enabled = picked == null) {
                                                quizSelections[qIdx] = oIdx
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                option,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (picked != null && isRight) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = "Correct",
                                                    tint = echo.success,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (picked != null && q.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // ---- SOURCE-GROUNDED ASK AI ----
                3 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Ask AI About This Lesson", style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Answers distinguish facts grounded in your uploaded material from supplemental explanations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    when (qaMessagesState) {
                        is UiState.Loading -> item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        is UiState.Error -> item {
                            Text(
                                qaMessagesState.message,
                                color = echo.danger,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        is UiState.Success -> {
                            items(qaMessagesState.data, key = { it.id }) { msg ->
                                val isUser = msg.role == "USER"
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = if (isUser) echo.cardAlt else echo.glassCard,
                                    borderColor = echo.glassBorder,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (isUser) "YOU" else "ECHO AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!isUser) {
                                            EchoBadge(
                                                text = if (msg.groundedInSource) "SOURCE-GROUNDED" else "SUPPLEMENTAL",
                                                color = if (msg.groundedInSource) echo.success else echo.warning,
                                                icon = if (msg.groundedInSource) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!isUser && msg.sourceCitation.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Citation: ${msg.sourceCitation}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (qaError != null) {
                        item {
                            Text(qaError, color = echo.danger, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = questionInput,
                                onValueChange = { questionInput = it },
                                placeholder = { Text("Ask about any formula or concept...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = echo.glassCard,
                                    unfocusedContainerColor = echo.glassCard,
                                    focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedBorderColor = echo.glassBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ask_ai_input")
                            )
                            Surface(
                                onClick = {
                                    if (questionInput.isNotBlank() && !isAskingQa) {
                                        onAskQuestion(activeEpisode, questionInput)
                                        questionInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = echo.primaryButtonBg,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("ask_ai_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isAskingQa) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = echo.primaryButtonContent,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send question",
                                            tint = echo.primaryButtonContent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
