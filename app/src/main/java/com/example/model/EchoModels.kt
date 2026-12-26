package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val themeMode: String = "DARK",
    val defaultLanguage: String = "English",
    val defaultDifficulty: String = "Intermediate",
    val defaultDurationMinutes: Long = 5L,
    val episodesGenerated: Long = 0L,
    val totalStudyMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accentHex: String = "#7C5CFF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DefinitionItem(
    val term: String = "",
    val definition: String = ""
)

@Keep
@IgnoreExtraProperties
data class FormulaItem(
    val label: String = "",
    val expression: String = "",
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class ScriptTurn(
    val speaker: String = "HOST_A", // HOST_A or HOST_B
    val text: String = "",
    val timestampSec: Long = 0L,
    val emotion: String = "neutral"
)

@Keep
@IgnoreExtraProperties
data class VideoScene(
    val sceneIndex: Long = 0L,
    val title: String = "",
    val visualType: String = "CONCEPT_MAP", // CONCEPT_MAP, DIAGRAM_FLOW, FORMULA_SPOTLIGHT, KEY_COMPARE, SUMMARY_PULSE
    val narrationText: String = "",
    val subtitleText: String = "",
    val durationSec: Long = 10L,
    val accentHex: String = "#7C5CFF",
    val nodes: List<String> = emptyList(),
    val formula: String = ""
)

@Keep
@IgnoreExtraProperties
data class FlashcardItem(
    val front: String = "",
    val back: String = "",
    val sourceNote: String = ""
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val sourceGrounded: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class LearningEpisode(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folderId: String? = null,
    val title: String = "",
    val sourceFileName: String = "",
    val sourceType: String = "PASTE", // PDF, IMAGE, TXT, PASTE
    val language: String = "English",
    val difficulty: String = "Intermediate",
    val tone: String = "Conversational",
    val durationMinutes: Long = 5L,
    val outputMode: String = "BOTH", // PODCAST, VIDEO, BOTH
    val status: String = "READY", // ANALYZING, SCRIPT_READY, READY, FAILED
    val progressPercent: Long = 100L,
    val summary: String = "",
    val keyTakeaways: List<String> = emptyList(),
    val uncertainFlags: List<String> = emptyList(),
    val definitions: List<DefinitionItem> = emptyList(),
    val formulas: List<FormulaItem> = emptyList(),
    val scriptTurns: List<ScriptTurn> = emptyList(),
    val scenes: List<VideoScene> = emptyList(),
    val flashcards: List<FlashcardItem> = emptyList(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val rawSourceExcerpt: String = "",
    val hostAName: String = "Dr. Nova",
    val hostBName: String = "Kai",
    val videoResolution: String = "1080p",
    val lastPositionMs: Long = 0L,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonQaMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER", // USER or ASSISTANT
    val text: String = "",
    val sourceCitation: String = "",
    val groundedInSource: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GenerationStep(val label: String, val percent: Int) {
    IDLE("Ready", 0),
    EXTRACTING("Extracting study material...", 15),
    ANALYZING("Mapping concepts, formulas & facts...", 35),
    SCRIPTING("Writing two-host podcast script...", 58),
    REVIEW("Review & edit script before production", 70),
    SCENES("Building animated visual scenes...", 82),
    LEARNING_PACK("Generating flashcards & source quiz...", 92),
    SAVING("Syncing episode to your library...", 97),
    COMPLETE("Episode ready!", 100)
}

data class DocumentAnalysisResult(
    val title: String,
    val summary: String,
    val keyTakeaways: List<String>,
    val uncertainFlags: List<String>,
    val definitions: List<DefinitionItem>,
    val formulas: List<FormulaItem>,
    val extractedText: String
)

data class GenerationConfig(
    val outputMode: String = "BOTH",
    val language: String = "English",
    val difficulty: String = "Intermediate",
    val tone: String = "Conversational",
    val durationMinutes: Int = 5,
    val hostAName: String = "Dr. Nova",
    val hostBName: String = "Kai",
    val videoResolution: String = "1080p"
)

object EchoOptions {
    val languages = listOf(
        "English", "Hindi", "Marathi", "Spanish", "French", "Arabic", "German"
    )
    val difficulties = listOf("Beginner", "Intermediate", "Advanced")
    val tones = listOf("Conversational", "Academic", "Energetic", "Deep Dive")
    val durations = listOf(3, 5, 10, 15)
    val resolutions = listOf("720p", "1080p", "4K")
    val outputModes = listOf("PODCAST", "VIDEO", "BOTH")
    val visualTypes = listOf(
        "CONCEPT_MAP", "DIAGRAM_FLOW", "FORMULA_SPOTLIGHT", "KEY_COMPARE", "SUMMARY_PULSE"
    )
    val folderAccents = listOf(
        "#7C5CFF", "#22D3EE", "#3B82F6", "#10B981", "#F59E0B", "#F43F5E"
    )
}

// Helper conversions mirroring Firestore rules 1:1
fun DefinitionItem.toMap(): Map<String, Any> = mapOf(
    "term" to term.take(200),
    "definition" to definition.take(1000)
)

fun FormulaItem.toMap(): Map<String, Any> = mapOf(
    "label" to label.take(150),
    "expression" to expression.take(300),
    "explanation" to explanation.take(600)
)

fun ScriptTurn.toMap(): Map<String, Any> = mapOf(
    "speaker" to if (speaker == "HOST_B") "HOST_B" else "HOST_A",
    "text" to text.take(1600),
    "timestampSec" to timestampSec.coerceAtLeast(0L),
    "emotion" to emotion.take(40)
)

fun VideoScene.toMap(): Map<String, Any> = mapOf(
    "sceneIndex" to sceneIndex.coerceAtLeast(0L),
    "title" to title.take(120),
    "visualType" to if (visualType in EchoOptions.visualTypes) visualType else "CONCEPT_MAP",
    "narrationText" to narrationText.take(1200),
    "subtitleText" to subtitleText.take(400),
    "durationSec" to durationSec.coerceIn(3L, 180L),
    "accentHex" to accentHex.take(10).ifBlank { "#7C5CFF" },
    "nodes" to nodes.take(8).map { it.take(80) },
    "formula" to formula.take(240)
)

fun FlashcardItem.toMap(): Map<String, Any> = mapOf(
    "front" to front.take(400),
    "back" to back.take(1000),
    "sourceNote" to sourceNote.take(200)
)

fun QuizQuestion.toMap(): Map<String, Any> = mapOf(
    "question" to question.take(500),
    "options" to options.take(6).map { it.take(250) },
    "correctIndex" to correctIndex.coerceIn(0L, 5L),
    "explanation" to explanation.take(800),
    "sourceGrounded" to sourceGrounded
)

fun formatDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}
