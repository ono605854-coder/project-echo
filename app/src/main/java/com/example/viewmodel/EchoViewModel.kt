package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.PodcastAudioEngine
import com.example.data.DocumentExtractor
import com.example.data.EchoAiService
import com.example.data.EchoRepository
import com.example.data.ExtractedMaterial
import com.example.model.DocumentAnalysisResult
import com.example.model.GenerationConfig
import com.example.model.GenerationStep
import com.example.model.LearningEpisode
import com.example.model.LessonQaMessage
import com.example.model.ScriptTurn
import com.example.model.StudyFolder
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VideoScene
import com.example.model.toMap
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "EchoViewModel"

data class StudioDraft(
    val extracted: ExtractedMaterial.Success? = null,
    val pastedText: String = "",
    val analysis: DocumentAnalysisResult? = null,
    val config: GenerationConfig = GenerationConfig(),
    val scriptTurns: List<ScriptTurn> = emptyList(),
    val step: GenerationStep = GenerationStep.IDLE,
    val isBusy: Boolean = false,
    val error: String? = null,
    val savedEpisodeId: String? = null
)

class EchoViewModel(
    private val repository: EchoRepository,
    private val aiService: EchoAiService,
    private val audioEngine: PodcastAudioEngine
) : ViewModel() {

    val audioState: StateFlow<AudioPlaybackState> = audioEngine.state

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val foldersState: StateFlow<UiState<List<StudyFolder>>> = repository.observeFolders()
        .map<List<StudyFolder>, UiState<List<StudyFolder>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Failed to load folders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val episodesState: StateFlow<UiState<List<LearningEpisode>>> = repository.observeEpisodes()
        .map<List<LearningEpisode>, UiState<List<LearningEpisode>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Failed to load episodes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedEpisodeId = MutableStateFlow<String?>(null)
    val selectedEpisodeId: StateFlow<String?> = _selectedEpisodeId.asStateFlow()

    private val _qaMessages = MutableStateFlow<UiState<List<LessonQaMessage>>>(UiState.Success(emptyList()))
    val qaMessages: StateFlow<UiState<List<LessonQaMessage>>> = _qaMessages.asStateFlow()
    private var qaObserverJob: Job? = null

    private val _isAskingQa = MutableStateFlow(false)
    val isAskingQa: StateFlow<Boolean> = _isAskingQa.asStateFlow()

    private val _qaError = MutableStateFlow<String?>(null)
    val qaError: StateFlow<String?> = _qaError.asStateFlow()

    private val _draft = MutableStateFlow(StudioDraft())
    val draft: StateFlow<StudioDraft> = _draft.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _regeneratingSceneIndex = MutableStateFlow<Int?>(null)
    val regeneratingSceneIndex: StateFlow<Int?> = _regeneratingSceneIndex.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectEpisode(episodeId: String) {
        if (_selectedEpisodeId.value == episodeId) return
        _selectedEpisodeId.value = episodeId
        _qaError.value = null
        qaObserverJob?.cancel()
        qaObserverJob = viewModelScope.launch {
            _qaMessages.value = UiState.Loading
            repository.observeQaMessages(episodeId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    _qaMessages.value = UiState.Error(root.message ?: "Failed to load lesson Q&A")
                }
                .collect { messages ->
                    _qaMessages.value = UiState.Success(messages)
                }
        }
    }

    // ---- Studio Draft & Multi-Step Pipeline ----

    fun updatePastedText(text: String) {
        _draft.value = _draft.value.copy(pastedText = text, error = null)
    }

    fun updateConfig(config: GenerationConfig) {
        _draft.value = _draft.value.copy(config = config)
    }

    fun resetDraft() {
        val profile = (profileState.value as? UiState.Success)?.data
        val defaultConfig = GenerationConfig(
            language = profile?.defaultLanguage?.ifBlank { "English" } ?: "English",
            difficulty = profile?.defaultDifficulty?.ifBlank { "Intermediate" } ?: "Intermediate",
            durationMinutes = profile?.defaultDurationMinutes?.toInt()?.coerceIn(3, 15) ?: 5
        )
        _draft.value = StudioDraft(config = defaultConfig)
    }

    fun pickDocument(context: Context, uri: Uri) {
        viewModelScope.launch {
            _draft.value = _draft.value.copy(
                isBusy = true,
                step = GenerationStep.EXTRACTING,
                error = null
            )
            when (val result = DocumentExtractor.extractFromUri(context, uri)) {
                is ExtractedMaterial.Success -> {
                    _draft.value = _draft.value.copy(
                        extracted = result,
                        isBusy = false,
                        step = GenerationStep.IDLE,
                        error = null
                    )
                    _toastMessage.value = "Loaded ${result.fileName}"
                }
                is ExtractedMaterial.Failure -> {
                    _draft.value = _draft.value.copy(
                        extracted = null,
                        isBusy = false,
                        step = GenerationStep.IDLE,
                        error = result.message
                    )
                }
            }
        }
    }

    fun clearSelectedDocument() {
        _draft.value = _draft.value.copy(extracted = null, error = null)
    }

    fun analyzeSourceMaterial() {
        val current = _draft.value
        val hasFile = current.extracted != null
        val text = if (hasFile) current.extracted.textContent else current.pastedText.trim()
        val bitmaps = current.extracted?.pageBitmaps.orEmpty()
        val fileName = current.extracted?.fileName ?: "pasted_notes.txt"

        if (text.isBlank() && bitmaps.isEmpty()) {
            _draft.value = current.copy(error = "Upload a PDF, image, or text file — or paste your study notes first.")
            return
        }

        viewModelScope.launch {
            _draft.value = _draft.value.copy(
                isBusy = true,
                step = GenerationStep.ANALYZING,
                error = null
            )
            try {
                val result = aiService.analyzeMaterial(
                    textInput = text,
                    pageBitmaps = bitmaps,
                    fileName = fileName,
                    language = current.config.language
                )
                _draft.value = _draft.value.copy(
                    analysis = result,
                    isBusy = false,
                    step = GenerationStep.IDLE,
                    error = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analysis timed out", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.IDLE,
                    error = "Document analysis timed out. Try fewer pages or a shorter excerpt."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.IDLE,
                    error = e.localizedMessage ?: "AI analysis failed. Check your connection and try again."
                )
            }
        }
    }

    fun generateScript() {
        val current = _draft.value
        val analysis = current.analysis ?: return
        viewModelScope.launch {
            _draft.value = current.copy(
                isBusy = true,
                step = GenerationStep.SCRIPTING,
                error = null
            )
            try {
                val turns = aiService.generatePodcastScript(analysis, current.config)
                if (turns.isEmpty()) {
                    _draft.value = _draft.value.copy(
                        isBusy = false,
                        step = GenerationStep.IDLE,
                        error = "AI returned an empty script. Please try again."
                    )
                    return@launch
                }
                _draft.value = _draft.value.copy(
                    scriptTurns = turns,
                    isBusy = false,
                    step = GenerationStep.REVIEW,
                    error = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.IDLE,
                    error = "Script generation timed out. Try a shorter duration and retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.IDLE,
                    error = e.localizedMessage ?: "Failed to generate podcast script."
                )
            }
        }
    }

    fun updateScriptTurn(index: Int, updated: ScriptTurn) {
        val list = _draft.value.scriptTurns.toMutableList()
        if (index in list.indices) {
            list[index] = updated
            _draft.value = _draft.value.copy(scriptTurns = list)
        }
    }

    fun removeScriptTurn(index: Int) {
        val list = _draft.value.scriptTurns.toMutableList()
        if (index in list.indices && list.size > 1) {
            list.removeAt(index)
            _draft.value = _draft.value.copy(scriptTurns = list)
        }
    }

    fun addScriptTurn(speaker: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val lastSec = _draft.value.scriptTurns.lastOrNull()?.timestampSec ?: 0L
        val list = _draft.value.scriptTurns + ScriptTurn(
            speaker = if (speaker == "HOST_B") "HOST_B" else "HOST_A",
            text = clean,
            timestampSec = lastSec + 6L,
            emotion = "warm"
        )
        _draft.value = _draft.value.copy(scriptTurns = list)
    }

    fun produceAndSaveEpisode(onEpisodeReady: (String) -> Unit) {
        val current = _draft.value
        val analysis = current.analysis ?: return
        val turns = current.scriptTurns
        if (turns.isEmpty()) {
            _draft.value = current.copy(error = "Generate or add at least one dialogue turn first.")
            return
        }

        viewModelScope.launch {
            _draft.value = current.copy(isBusy = true, step = GenerationStep.SCENES, error = null)
            try {
                val scenes = if (current.config.outputMode in setOf("VIDEO", "BOTH")) {
                    aiService.generateVideoScenes(analysis, turns, current.config.language)
                } else {
                    emptyList()
                }

                _draft.value = _draft.value.copy(step = GenerationStep.LEARNING_PACK)
                val (flashcards, quizzes) = aiService.generateLearningPack(analysis, current.config.language)

                _draft.value = _draft.value.copy(step = GenerationStep.SAVING)
                val episode = LearningEpisode(
                    title = analysis.title,
                    sourceFileName = current.extracted?.fileName ?: "pasted_notes.txt",
                    sourceType = current.extracted?.sourceType ?: "PASTE",
                    language = current.config.language,
                    difficulty = current.config.difficulty,
                    tone = current.config.tone,
                    durationMinutes = current.config.durationMinutes.toLong(),
                    outputMode = current.config.outputMode,
                    status = "READY",
                    progressPercent = 100L,
                    summary = analysis.summary,
                    keyTakeaways = analysis.keyTakeaways,
                    uncertainFlags = analysis.uncertainFlags,
                    definitions = analysis.definitions,
                    formulas = analysis.formulas,
                    scriptTurns = turns,
                    scenes = scenes,
                    flashcards = flashcards,
                    quizQuestions = quizzes,
                    rawSourceExcerpt = analysis.extractedText.take(18_000),
                    hostAName = current.config.hostAName,
                    hostBName = current.config.hostBName,
                    videoResolution = current.config.videoResolution,
                    lastPositionMs = 0L,
                    favorite = false
                )

                val saved = repository.saveNewEpisode(episode)
                saved.onSuccess { id ->
                    _draft.value = _draft.value.copy(
                        isBusy = false,
                        step = GenerationStep.COMPLETE,
                        savedEpisodeId = id
                    )
                    selectEpisode(id)
                    _toastMessage.value = "Episode saved to your library!"
                    onEpisodeReady(id)
                }.onFailure { err ->
                    _draft.value = _draft.value.copy(
                        isBusy = false,
                        step = GenerationStep.REVIEW,
                        error = err.localizedMessage ?: "Could not save episode to Firestore."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Production timed out", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.REVIEW,
                    error = "Scene/learning pack generation timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Episode production failed", e)
                _draft.value = _draft.value.copy(
                    isBusy = false,
                    step = GenerationStep.REVIEW,
                    error = e.localizedMessage ?: "Failed to produce episode."
                )
            }
        }
    }

    // ---- Audio Playback Controls ----

    fun loadAndPlayEpisodeAudio(episode: LearningEpisode, startTurn: Int? = null) {
        audioEngine.loadScript(episode.scriptTurns, episode.language)
        if (startTurn != null) {
            audioEngine.playFrom(startTurn)
        }
    }

    fun togglePlayPause(episode: LearningEpisode) {
        audioEngine.loadScript(episode.scriptTurns, episode.language)
        audioEngine.togglePlayPause()
    }

    fun skipNextTurn() = audioEngine.skipNext()
    fun skipPrevTurn() = audioEngine.skipPrevious()
    fun setSpeed(speed: Float) = audioEngine.setPlaybackSpeed(speed)
    fun pauseAudio() = audioEngine.pause()

    fun exportPodcastWav(episode: LearningEpisode, onExported: (java.io.File) -> Unit) {
        audioEngine.loadScript(episode.scriptTurns, episode.language)
        val file = audioEngine.synthesizeScriptToFile(episode.title)
        if (file != null) {
            _toastMessage.value = "Synthesizing audio file for share/export..."
            onExported(file)
        } else {
            _toastMessage.value = "Audio engine unavailable for WAV export on this device."
        }
    }

    // ---- Video Scene Editing & AI Regeneration ----

    fun updateVideoScene(episode: LearningEpisode, updatedScene: VideoScene) {
        val list = episode.scenes.toMutableList()
        val idx = list.indexOfFirst { it.sceneIndex == updatedScene.sceneIndex }
        if (idx >= 0) {
            list[idx] = updatedScene
            viewModelScope.launch {
                val res = repository.updateEpisodeFields(
                    episode.id,
                    mapOf("scenes" to list.map { it.toMap() })
                )
                res.onSuccess { _toastMessage.value = "Scene updated" }
                    .onFailure { _toastMessage.value = "Failed to save scene edit" }
            }
        }
    }

    fun regenerateSceneWithAi(episode: LearningEpisode, sceneIndex: Int, instruction: String) {
        val target = episode.scenes.getOrNull(sceneIndex) ?: return
        viewModelScope.launch {
            _regeneratingSceneIndex.value = sceneIndex
            try {
                val regenerated = aiService.regenerateSingleScene(
                    lessonTitle = episode.title,
                    existingScene = target,
                    instruction = instruction,
                    language = episode.language
                )
                val updatedList = episode.scenes.toMutableList()
                updatedList[sceneIndex] = regenerated
                repository.updateEpisodeFields(
                    episode.id,
                    mapOf("scenes" to updatedList.map { it.toMap() })
                )
                _toastMessage.value = "Scene ${sceneIndex + 1} regenerated!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene regeneration failed", e)
                _toastMessage.value = "Scene regeneration failed: ${e.localizedMessage ?: "error"}"
            } finally {
                _regeneratingSceneIndex.value = null
            }
        }
    }

    fun updateEpisodeResolution(episodeId: String, resolution: String) {
        viewModelScope.launch {
            repository.updateEpisodeFields(episodeId, mapOf("videoResolution" to resolution))
                .onSuccess { _toastMessage.value = "Export preset set to $resolution" }
        }
    }

    // ---- Library Actions ----

    fun renameEpisode(episodeId: String, newTitle: String) {
        val clean = newTitle.trim().take(160)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateEpisodeFields(episodeId, mapOf("title" to clean))
                .onSuccess { _toastMessage.value = "Renamed episode" }
        }
    }

    fun toggleFavorite(episode: LearningEpisode) {
        viewModelScope.launch {
            repository.updateEpisodeFields(episode.id, mapOf("favorite" to !episode.favorite))
        }
    }

    fun moveEpisodeToFolder(episodeId: String, folderId: String?) {
        if (folderId.isNullOrBlank()) return
        viewModelScope.launch {
            repository.updateEpisodeFields(episodeId, mapOf("folderId" to folderId))
                .onSuccess { _toastMessage.value = "Moved to folder" }
        }
    }

    fun deleteEpisode(episodeId: String) {
        viewModelScope.launch {
            repository.deleteEpisode(episodeId)
                .onSuccess {
                    if (_selectedEpisodeId.value == episodeId) {
                        _selectedEpisodeId.value = null
                    }
                    _toastMessage.value = "Episode deleted"
                }
        }
    }

    fun createFolder(name: String, accentHex: String) {
        viewModelScope.launch {
            repository.createFolder(name, accentHex)
                .onSuccess { _toastMessage.value = "Folder created" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not create folder" }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
                .onSuccess { _toastMessage.value = "Folder deleted" }
        }
    }

    // ---- Lesson Q&A ----

    fun askLessonQuestion(episode: LearningEpisode, question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val history = (_qaMessages.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isAskingQa.value = true
            _qaError.value = null
            repository.addQaMessage(
                episodeId = episode.id,
                role = "USER",
                text = clean,
                sourceCitation = "Learner Question",
                groundedInSource = true
            )
            try {
                val (answer, grounded, citation) = aiService.askLessonQuestion(
                    lessonTitle = episode.title,
                    summary = episode.summary,
                    sourceExcerpt = episode.rawSourceExcerpt,
                    history = history,
                    question = clean,
                    language = episode.language
                )
                repository.addQaMessage(
                    episodeId = episode.id,
                    role = "ASSISTANT",
                    text = answer,
                    sourceCitation = citation,
                    groundedInSource = grounded
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson Q&A failed", e)
                _qaError.value = e.localizedMessage ?: "Could not reach Gemini AI right now."
            } finally {
                _isAskingQa.value = false
            }
        }
    }

    // ---- Profile & Settings ----

    fun updateTheme(themeMode: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(themeMode = themeMode)
        }
    }

    fun updateDefaults(language: String, difficulty: String, durationMinutes: Long) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                defaultLanguage = language,
                defaultDifficulty = difficulty,
                defaultDurationMinutes = durationMinutes
            ).onSuccess { _toastMessage.value = "Studio defaults saved" }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(displayName = name)
                .onSuccess { _toastMessage.value = "Profile updated" }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
