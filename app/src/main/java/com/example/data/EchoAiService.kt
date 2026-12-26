package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.DefinitionItem
import com.example.model.DocumentAnalysisResult
import com.example.model.FlashcardItem
import com.example.model.FormulaItem
import com.example.model.GenerationConfig
import com.example.model.LessonQaMessage
import com.example.model.QuizQuestion
import com.example.model.ScriptTurn
import com.example.model.VideoScene
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "EchoAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class EchoAiService {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
    }

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 8192
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    // ---- 1. Document Analysis (Multimodal PDF/Image + Text) ----
    private val analysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Concise lesson title"),
                "summary" to Schema.string(description = "Fact-grounded structured summary preserving terminology"),
                "keyTakeaways" to Schema.array(Schema.string(), description = "5-8 concise takeaways"),
                "uncertainFlags" to Schema.array(Schema.string(), description = "Ambiguous, missing, or illegible parts flagged honestly"),
                "definitions" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "term" to Schema.string(),
                            "definition" to Schema.string()
                        )
                    )
                ),
                "formulas" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "label" to Schema.string(),
                            "expression" to Schema.string(),
                            "explanation" to Schema.string()
                        )
                    )
                ),
                "extractedText" to Schema.string(description = "Key verbatim source text excerpt extracted or OCR'd from the document")
            )
        )
    }

    private val primaryAnalysisModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, analysisSchema) }
    private val fallbackAnalysisModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, analysisSchema) }

    suspend fun analyzeMaterial(
        textInput: String,
        pageBitmaps: List<Bitmap>,
        fileName: String,
        language: String
    ): DocumentAnalysisResult {
        val promptContent = content {
            text(
                """
                You are Project Echo's fact-grounded AI Content Intelligence engine.
                Analyze the provided study material from "$fileName".
                1. Extract/OCR verbatim text accurately (preserve mathematical notation, units, and scientific terminology).
                2. Identify the lesson title and write a clear, accurate summary strictly grounded in the source.
                3. Extract key takeaways, definitions, and mathematical formulas/equations (if any).
                4. Flag any blurry, missing, incomplete, or unsupported details in uncertainFlags. Never fabricate facts.
                Respond in $language.
                """.trimIndent()
            )
            if (textInput.isNotBlank()) {
                text("SOURCE TEXT:\n${textInput.take(18_000)}")
            }
            pageBitmaps.take(6).forEachIndexed { idx, bmp ->
                text("DOCUMENT PAGE ${idx + 1}:")
                image(bmp)
            }
        }
        val rawJson = streamJson(primaryAnalysisModel, fallbackAnalysisModel, promptContent)
        val obj = JSONObject(rawJson)
        return DocumentAnalysisResult(
            title = obj.optString("title", fileName.substringBeforeLast('.')).ifBlank { "Study Lesson" },
            summary = obj.optString("summary", ""),
            keyTakeaways = obj.optJSONArray("keyTakeaways").toStringList(),
            uncertainFlags = obj.optJSONArray("uncertainFlags").toStringList(),
            definitions = obj.optJSONArray("definitions").toObjectList { d ->
                DefinitionItem(d.optString("term"), d.optString("definition"))
            },
            formulas = obj.optJSONArray("formulas").toObjectList { f ->
                FormulaItem(f.optString("label"), f.optString("expression"), f.optString("explanation"))
            },
            extractedText = obj.optString("extractedText", textInput).ifBlank { textInput }.take(18_000)
        )
    }

    // ---- 2. Two-Host Podcast Script Generation ----
    private val scriptSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "turns" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "speaker" to Schema.enumeration(listOf("HOST_A", "HOST_B")),
                            "text" to Schema.string(description = "Natural spoken dialogue line"),
                            "emotion" to Schema.string(description = "warm, curious, excited, thoughtful, clarifying")
                        )
                    )
                )
            )
        )
    }

    private val primaryScriptModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, scriptSchema) }
    private val fallbackScriptModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scriptSchema) }

    suspend fun generatePodcastScript(
        analysis: DocumentAnalysisResult,
        config: GenerationConfig
    ): List<ScriptTurn> {
        val turnTarget = when (config.durationMinutes) {
            3 -> "10 to 12"
            5 -> "14 to 18"
            10 -> "20 to 26"
            else -> "26 to 32"
        }
        val promptContent = content {
            text(
                """
                Write a natural, engaging, fact-grounded two-host educational podcast script in ${config.language}.
                - HOST_A (${config.hostAName}): Warm, clear teacher. Explains complex concepts accurately with vivid examples.
                - HOST_B (${config.hostBName}): Curious, conversational learner. Asks sharp follow-up questions, challenges jargon, and simplifies analogies.
                - Difficulty: ${config.difficulty} | Tone: ${config.tone} | Target length: $turnTarget turns (~${config.durationMinutes} min).
                - Preserve scientific terms and mathematical formulas accurately. Do NOT read like a textbook; make it lively back-and-forth dialogue with natural reactions.
                - Stick strictly to facts present in the source analysis below.

                LESSON TITLE: ${analysis.title}
                SUMMARY: ${analysis.summary}
                KEY TAKEAWAYS: ${analysis.keyTakeaways.joinToString(" | ")}
                DEFINITIONS: ${analysis.definitions.joinToString(" | ") { "${it.term}: ${it.definition}" }}
                FORMULAS: ${analysis.formulas.joinToString(" | ") { "${it.label}: ${it.expression}" }}
                SOURCE EXCERPT: ${analysis.extractedText.take(8_000)}
                """.trimIndent()
            )
        }
        val rawJson = streamJson(primaryScriptModel, fallbackScriptModel, promptContent)
        val turnsArray = JSONObject(rawJson).optJSONArray("turns") ?: JSONArray()
        var runningSec = 0L
        return (0 until turnsArray.length()).mapNotNull { i ->
            val t = turnsArray.optJSONObject(i) ?: return@mapNotNull null
            val line = t.optString("text").trim()
            if (line.isEmpty()) return@mapNotNull null
            val words = line.split(Regex("\\s+")).size
            val turn = ScriptTurn(
                speaker = if (t.optString("speaker") == "HOST_B") "HOST_B" else "HOST_A",
                text = line,
                timestampSec = runningSec,
                emotion = t.optString("emotion", "warm").ifBlank { "warm" }
            )
            runningSec += (words / 2.4).toLong().coerceAtLeast(4L)
            turn
        }
    }

    // ---- 3. Animated Video Scene Blueprints ----
    private val scenesSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "scenes" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "title" to Schema.string(),
                            "visualType" to Schema.enumeration(
                                listOf("CONCEPT_MAP", "DIAGRAM_FLOW", "FORMULA_SPOTLIGHT", "KEY_COMPARE", "SUMMARY_PULSE")
                            ),
                            "narrationText" to Schema.string(),
                            "subtitleText" to Schema.string(description = "Crisp on-screen subtitle <= 120 chars"),
                            "durationSec" to Schema.integer(),
                            "accentHex" to Schema.string(description = "Hex color such as #7C5CFF, #22D3EE, #3B82F6, #10B981"),
                            "nodes" to Schema.array(Schema.string(), description = "3 to 5 concise labels for diagram nodes or comparison items"),
                            "formula" to Schema.string(description = "Key formula if relevant, otherwise empty string")
                        )
                    )
                )
            )
        )
    }

    private val primaryScenesModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, scenesSchema) }
    private val fallbackScenesModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scenesSchema) }

    suspend fun generateVideoScenes(
        analysis: DocumentAnalysisResult,
        scriptTurns: List<ScriptTurn>,
        language: String
    ): List<VideoScene> {
        val scriptDigest = scriptTurns.take(18).joinToString("\n") { "${it.speaker}: ${it.text}" }
        val promptContent = content {
            text(
                """
                Design 5 to 8 programmatic animated educational video scenes in $language synchronized to this podcast episode.
                Vary visualType across CONCEPT_MAP, DIAGRAM_FLOW, FORMULA_SPOTLIGHT, KEY_COMPARE, and SUMMARY_PULSE.
                Use crisp, readable node labels (max 4 words each) and vibrant studio accentHex values from: #7C5CFF, #22D3EE, #3B82F6, #10B981, #F59E0B.
                Title: ${analysis.title}
                Formulas: ${analysis.formulas.joinToString("; ") { "${it.label}: ${it.expression}" }}
                Script excerpt:
                $scriptDigest
                """.trimIndent()
            )
        }
        val rawJson = streamJson(primaryScenesModel, fallbackScenesModel, promptContent)
        val arr = JSONObject(rawJson).optJSONArray("scenes") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val s = arr.optJSONObject(i) ?: return@mapNotNull null
            VideoScene(
                sceneIndex = i.toLong(),
                title = s.optString("title", "Scene ${i + 1}"),
                visualType = s.optString("visualType", "CONCEPT_MAP"),
                narrationText = s.optString("narrationText", ""),
                subtitleText = s.optString("subtitleText", ""),
                durationSec = s.optLong("durationSec", 10L).coerceIn(5L, 60L),
                accentHex = s.optString("accentHex", "#7C5CFF").ifBlank { "#7C5CFF" },
                nodes = s.optJSONArray("nodes").toStringList().take(6),
                formula = s.optString("formula", "")
            )
        }
    }

    suspend fun regenerateSingleScene(
        lessonTitle: String,
        existingScene: VideoScene,
        instruction: String,
        language: String
    ): VideoScene {
        val singleSchema = Schema.obj(
            mapOf(
                "title" to Schema.string(),
                "visualType" to Schema.enumeration(
                    listOf("CONCEPT_MAP", "DIAGRAM_FLOW", "FORMULA_SPOTLIGHT", "KEY_COMPARE", "SUMMARY_PULSE")
                ),
                "narrationText" to Schema.string(),
                "subtitleText" to Schema.string(),
                "durationSec" to Schema.integer(),
                "accentHex" to Schema.string(),
                "nodes" to Schema.array(Schema.string()),
                "formula" to Schema.string()
            )
        )
        val p = buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, singleSchema, 2048)
        val f = buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, singleSchema, 2048)
        val promptContent = content {
            text(
                """
                Regenerate this single educational animation scene for lesson "$lessonTitle" in $language.
                Previous title: ${existingScene.title}
                Previous visualType: ${existingScene.visualType}
                Previous narration: ${existingScene.narrationText}
                User refinement instruction: ${instruction.ifBlank { "Make the explanation clearer and more visual." }}
                Use accentHex from #7C5CFF, #22D3EE, #3B82F6, #10B981, #F59E0B.
                """.trimIndent()
            )
        }
        val s = JSONObject(streamJson(p, f, promptContent))
        return VideoScene(
            sceneIndex = existingScene.sceneIndex,
            title = s.optString("title", existingScene.title),
            visualType = s.optString("visualType", existingScene.visualType),
            narrationText = s.optString("narrationText", existingScene.narrationText),
            subtitleText = s.optString("subtitleText", existingScene.subtitleText),
            durationSec = s.optLong("durationSec", existingScene.durationSec).coerceIn(5L, 60L),
            accentHex = s.optString("accentHex", existingScene.accentHex).ifBlank { "#7C5CFF" },
            nodes = s.optJSONArray("nodes").toStringList().take(6),
            formula = s.optString("formula", existingScene.formula)
        )
    }

    // ---- 4. Learning Pack (Flashcards + Source-Grounded Quiz) ----
    private val learningPackSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "flashcards" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "front" to Schema.string(),
                            "back" to Schema.string(),
                            "sourceNote" to Schema.string()
                        )
                    )
                ),
                "quizQuestions" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "correctIndex" to Schema.integer(),
                            "explanation" to Schema.string(),
                            "sourceGrounded" to Schema.boolean()
                        )
                    )
                )
            )
        )
    }

    private val primaryLearningModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, learningPackSchema) }
    private val fallbackLearningModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, learningPackSchema) }

    suspend fun generateLearningPack(
        analysis: DocumentAnalysisResult,
        language: String
    ): Pair<List<FlashcardItem>, List<QuizQuestion>> {
        val promptContent = content {
            text(
                """
                Create 6 high-retention flashcards and 5 multiple-choice quiz questions (4 options each, 0-based correctIndex) strictly grounded in this lesson.
                Respond in $language. Preserve formulas accurately.
                Title: ${analysis.title}
                Summary: ${analysis.summary}
                Key Takeaways: ${analysis.keyTakeaways.joinToString(" | ")}
                Definitions: ${analysis.definitions.joinToString(" | ") { "${it.term}: ${it.definition}" }}
                Formulas: ${analysis.formulas.joinToString(" | ") { "${it.label}: ${it.expression}" }}
                """.trimIndent()
            )
        }
        val obj = JSONObject(streamJson(primaryLearningModel, fallbackLearningModel, promptContent))
        val flashcards = obj.optJSONArray("flashcards").toObjectList { c ->
            FlashcardItem(
                front = c.optString("front"),
                back = c.optString("back"),
                sourceNote = c.optString("sourceNote", "Lesson Source")
            )
        }
        val quizzes = obj.optJSONArray("quizQuestions").toObjectList { q ->
            val opts = q.optJSONArray("options").toStringList().take(4)
            QuizQuestion(
                question = q.optString("question"),
                options = if (opts.isEmpty()) listOf("Option A", "Option B") else opts,
                correctIndex = q.optLong("correctIndex", 0L).coerceIn(0L, (opts.size - 1).coerceAtLeast(0).toLong()),
                explanation = q.optString("explanation"),
                sourceGrounded = q.optBoolean("sourceGrounded", true)
            )
        }
        return flashcards to quizzes
    }

    // ---- 5. Source-Grounded Ask AI About This Lesson ----
    private val qaSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "answer" to Schema.string(description = "Clear educational answer"),
                "groundedInSource" to Schema.boolean(description = "True if directly supported by the uploaded lesson material, false if supplemental explanation"),
                "sourceCitation" to Schema.string(description = "Brief reference to the section/concept in the lesson, or 'General Supplemental Context'")
            )
        )
    }

    private val primaryQaModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, qaSchema, 2048) }
    private val fallbackQaModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, qaSchema, 2048) }

    suspend fun askLessonQuestion(
        lessonTitle: String,
        summary: String,
        sourceExcerpt: String,
        history: List<LessonQaMessage>,
        question: String,
        language: String
    ): Triple<String, Boolean, String> {
        val recentHistory = history.takeLast(6).joinToString("\n") { "${it.role}: ${it.text}" }
        val promptContent = content {
            text(
                """
                Answer the learner's question about "$lessonTitle" in $language.
                CRITICAL: Explicitly distinguish facts present in the uploaded material (groundedInSource = true) from additional outside intuition or context (groundedInSource = false).
                Provide a short sourceCitation (e.g. "Summary / Formula section" or "Supplemental Explanation").

                LESSON SUMMARY:
                ${summary.take(3000)}

                SOURCE EXCERPT:
                ${sourceExcerpt.take(8000)}

                RECENT CONVERSATION:
                $recentHistory

                QUESTION:
                $question
                """.trimIndent()
            )
        }
        val obj = JSONObject(streamJson(primaryQaModel, fallbackQaModel, promptContent))
        return Triple(
            obj.optString("answer", "I could not generate an answer right now."),
            obj.optBoolean("groundedInSource", false),
            obj.optString("sourceCitation", "Lesson context")
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private fun <T> JSONArray?.toObjectList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i -> optJSONObject(i)?.let(mapper) }
    }
}
