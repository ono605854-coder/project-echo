package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.PodcastAudioEngine
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.EchoAiService
import com.example.data.EchoRepository
import com.example.model.UiState
import com.example.ui.screens.AnimatedVideoStudioScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CreateWorkflowScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LearningCenterScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PodcastStudioScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.theme.ProjectEchoTheme
import com.example.viewmodel.EchoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

object EchoRoutes {
    const val HOME = "home"
    const val CREATE = "create"
    const val LIBRARY = "library"
    const val LEARN = "learn"
    const val PROFILE = "profile"
    const val PODCAST_STUDIO = "podcast_studio/{episodeId}"
    const val VIDEO_STUDIO = "video_studio/{episodeId}"

    fun podcast(episodeId: String) = "podcast_studio/$episodeId"
    fun video(episodeId: String) = "video_studio/$episodeId"
}

private data class NavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDest(EchoRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDest(EchoRoutes.CREATE, "Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_create"),
    NavDest(EchoRoutes.LIBRARY, "Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_library"),
    NavDest(EchoRoutes.LEARN, "Learn", Icons.Filled.School, Icons.Outlined.School, "nav_learn"),
    NavDest(EchoRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before setContent, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var themeOverride by remember { mutableStateOf("LIGHT") }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            ProjectEchoTheme(themeMode = themeOverride) {
                val user = currentUser
                if (user == null) {
                    AuthLandingScreen(
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        AuthenticatedEchoApp(
                            uid = uid,
                            onThemeResolved = { mode -> themeOverride = mode },
                            onSignedOut = { currentUser = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedEchoApp(
    uid: String,
    onThemeResolved: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val appViewModel: EchoViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                EchoViewModel(
                    repository = EchoRepository(context.applicationContext),
                    aiService = EchoAiService(),
                    audioEngine = PodcastAudioEngine(context.applicationContext)
                )
            }
        }
    )

    val profileState by appViewModel.profileState.collectAsStateWithLifecycle()
    val foldersState by appViewModel.foldersState.collectAsStateWithLifecycle()
    val episodesState by appViewModel.episodesState.collectAsStateWithLifecycle()
    val draft by appViewModel.draft.collectAsStateWithLifecycle()
    val audioState by appViewModel.audioState.collectAsStateWithLifecycle()
    val qaMessagesState by appViewModel.qaMessages.collectAsStateWithLifecycle()
    val isAskingQa by appViewModel.isAskingQa.collectAsStateWithLifecycle()
    val qaError by appViewModel.qaError.collectAsStateWithLifecycle()
    val selectedEpisodeId by appViewModel.selectedEpisodeId.collectAsStateWithLifecycle()
    val toastMessage by appViewModel.toastMessage.collectAsStateWithLifecycle()
    val regenIdx by appViewModel.regeneratingSceneIndex.collectAsStateWithLifecycle()

    val currentTheme = (profileState as? UiState.Success)?.data?.themeMode ?: "LIGHT"
    LaunchedEffect(currentTheme) {
        onThemeResolved(currentTheme)
    }

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showChrome = currentRoute in mainDestinations.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            appViewModel.clearToast()
        }
    }

    val episodesList = (episodesState as? UiState.Success)?.data.orEmpty()
    val foldersList = (foldersState as? UiState.Success)?.data.orEmpty()
    val echo = com.example.ui.theme.LocalEchoColors.current

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = echo.secondaryBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(color = echo.glassBorder, thickness = 1.dp)
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = echo.glassCard,
                            tonalElevation = 0.dp
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = echo.cardAlt
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = echo.glassCard,
                        header = {
                            com.example.ui.components.EchoBrandLogo(
                                compact = true,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                            )
                        }
                    ) {
                        mainDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = echo.cardAlt
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    androidx.compose.material3.VerticalDivider(color = echo.glassBorder, thickness = 1.dp)
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = EchoRoutes.HOME
                    ) {
                        composable(EchoRoutes.HOME) {
                            HomeDashboardScreen(
                                profileState = profileState,
                                episodesState = episodesState,
                                draft = draft,
                                onCreateEpisodeClick = { navigateTop(EchoRoutes.CREATE) },
                                onOpenEpisodePodcast = { ep ->
                                    appViewModel.selectEpisode(ep.id)
                                    navController.navigate(EchoRoutes.podcast(ep.id))
                                },
                                onOpenEpisodeVideo = { ep ->
                                    appViewModel.selectEpisode(ep.id)
                                    navController.navigate(EchoRoutes.video(ep.id))
                                },
                                onOpenEpisodeLearn = { ep ->
                                    appViewModel.selectEpisode(ep.id)
                                    navigateTop(EchoRoutes.LEARN)
                                }
                            )
                        }

                        composable(EchoRoutes.CREATE) {
                            CreateWorkflowScreen(
                                draft = draft,
                                onPickDocument = { uri -> appViewModel.pickDocument(context, uri) },
                                onClearDocument = { appViewModel.clearSelectedDocument() },
                                onPastedTextChange = { appViewModel.updatePastedText(it) },
                                onAnalyze = { appViewModel.analyzeSourceMaterial() },
                                onUpdateConfig = { appViewModel.updateConfig(it) },
                                onGenerateScript = { appViewModel.generateScript() },
                                onUpdateTurn = { idx, t -> appViewModel.updateScriptTurn(idx, t) },
                                onRemoveTurn = { idx -> appViewModel.removeScriptTurn(idx) },
                                onAddTurn = { sp, txt -> appViewModel.addScriptTurn(sp, txt) },
                                onProduceEpisode = {
                                    appViewModel.produceAndSaveEpisode { newId ->
                                        navController.navigate(EchoRoutes.podcast(newId))
                                    }
                                },
                                onResetDraft = { appViewModel.resetDraft() }
                            )
                        }

                        composable(EchoRoutes.LIBRARY) {
                            LibraryScreen(
                                episodesState = episodesState,
                                foldersState = foldersState,
                                onOpenPodcast = { ep ->
                                    appViewModel.selectEpisode(ep.id)
                                    navController.navigate(EchoRoutes.podcast(ep.id))
                                },
                                onOpenVideo = { ep ->
                                    appViewModel.selectEpisode(ep.id)
                                    navController.navigate(EchoRoutes.video(ep.id))
                                },
                                onToggleFavorite = { appViewModel.toggleFavorite(it) },
                                onRenameEpisode = { id, title -> appViewModel.renameEpisode(id, title) },
                                onMoveEpisode = { id, fId -> appViewModel.moveEpisodeToFolder(id, fId) },
                                onDeleteEpisode = { appViewModel.deleteEpisode(it) },
                                onCreateFolder = { name, hex -> appViewModel.createFolder(name, hex) },
                                onDeleteFolder = { appViewModel.deleteFolder(it) },
                                onCreateEpisode = { navigateTop(EchoRoutes.CREATE) }
                            )
                        }

                        composable(EchoRoutes.LEARN) {
                            val selected = episodesList.firstOrNull { it.id == selectedEpisodeId }
                            LearningCenterScreen(
                                episodesState = episodesState,
                                selectedEpisode = selected,
                                qaMessagesState = qaMessagesState,
                                isAskingQa = isAskingQa,
                                qaError = qaError,
                                onSelectEpisode = { appViewModel.selectEpisode(it) },
                                onAskQuestion = { ep, q -> appViewModel.askLessonQuestion(ep, q) },
                                onCreateEpisode = { navigateTop(EchoRoutes.CREATE) }
                            )
                        }

                        composable(EchoRoutes.PROFILE) {
                            ProfileSettingsScreen(
                                profileState = profileState,
                                episodesCount = episodesList.size,
                                foldersCount = foldersList.size,
                                currentThemeMode = currentTheme,
                                onThemeChange = { appViewModel.updateTheme(it) },
                                onUpdateDisplayName = { appViewModel.updateDisplayName(it) },
                                onSaveDefaults = { l, d, m -> appViewModel.updateDefaults(l, d, m) },
                                onSignOut = {
                                    appViewModel.pauseAudio()
                                    signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                                }
                            )
                        }

                        composable(EchoRoutes.PODCAST_STUDIO) { entry ->
                            val epId = entry.arguments?.getString("episodeId").orEmpty()
                            val ep = episodesList.firstOrNull { it.id == epId }
                            if (ep != null) {
                                PodcastStudioScreen(
                                    episode = ep,
                                    audioState = audioState,
                                    onBack = {
                                        appViewModel.pauseAudio()
                                        navController.popBackStack()
                                    },
                                    onTogglePlay = { appViewModel.togglePlayPause(ep) },
                                    onPlayTurn = { idx -> appViewModel.loadAndPlayEpisodeAudio(ep, idx) },
                                    onPrevTurn = { appViewModel.skipPrevTurn() },
                                    onNextTurn = { appViewModel.skipNextTurn() },
                                    onSpeedChange = { appViewModel.setSpeed(it) },
                                    onToggleFavorite = { appViewModel.toggleFavorite(ep) },
                                    onExportWav = {
                                        appViewModel.exportPodcastWav(ep) { file ->
                                            try {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "audio/wav"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(share, "Export Podcast Audio"))
                                            } catch (_: Exception) {
                                                // fallback handled via toast
                                            }
                                        }
                                    },
                                    onOpenVideoStudio = { navController.navigate(EchoRoutes.video(ep.id)) },
                                    onOpenLearningCenter = {
                                        appViewModel.selectEpisode(ep.id)
                                        navigateTop(EchoRoutes.LEARN)
                                    }
                                )
                            }
                        }

                        composable(EchoRoutes.VIDEO_STUDIO) { entry ->
                            val epId = entry.arguments?.getString("episodeId").orEmpty()
                            val ep = episodesList.firstOrNull { it.id == epId }
                            if (ep != null) {
                                AnimatedVideoStudioScreen(
                                    episode = ep,
                                    audioState = audioState,
                                    regeneratingSceneIndex = regenIdx,
                                    onBack = {
                                        appViewModel.pauseAudio()
                                        navController.popBackStack()
                                    },
                                    onToggleAudio = { appViewModel.togglePlayPause(ep) },
                                    onUpdateScene = { sc -> appViewModel.updateVideoScene(ep, sc) },
                                    onRegenerateScene = { idx, instr -> appViewModel.regenerateSceneWithAi(ep, idx, instr) },
                                    onResolutionChange = { res -> appViewModel.updateEpisodeResolution(ep.id, res) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
