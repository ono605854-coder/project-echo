package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EchoOptions
import com.example.model.LearningEpisode
import com.example.model.StudyFolder
import com.example.model.UiState
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.LocalEchoColors

@Composable
fun LibraryScreen(
    episodesState: UiState<List<LearningEpisode>>,
    foldersState: UiState<List<StudyFolder>>,
    onOpenPodcast: (LearningEpisode) -> Unit,
    onOpenVideo: (LearningEpisode) -> Unit,
    onToggleFavorite: (LearningEpisode) -> Unit,
    onRenameEpisode: (String, String) -> Unit,
    onMoveEpisode: (String, String) -> Unit,
    onDeleteEpisode: (String) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onCreateEpisode: () -> Unit
) {
    val echo = LocalEchoColors.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var isGridView by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renamingEpisode by remember { mutableStateOf<LearningEpisode?>(null) }
    var movingEpisode by remember { mutableStateOf<LearningEpisode?>(null) }
    var deletingEpisode by remember { mutableStateOf<LearningEpisode?>(null) }

    val folders = (foldersState as? UiState.Success)?.data.orEmpty()
    val allEpisodes = (episodesState as? UiState.Success)?.data.orEmpty()
    val filteredEpisodes = remember(allEpisodes, searchQuery, filterMode, selectedFolderId) {
        allEpisodes.filter { ep ->
            val matchesQuery = searchQuery.isBlank() ||
                ep.title.contains(searchQuery, ignoreCase = true) ||
                ep.summary.contains(searchQuery, ignoreCase = true) ||
                ep.language.contains(searchQuery, ignoreCase = true)
            val matchesFolder = selectedFolderId == null || ep.folderId == selectedFolderId
            val matchesFilter = when (filterMode) {
                "FAVORITES" -> ep.favorite
                "PODCAST" -> ep.scriptTurns.isNotEmpty()
                "VIDEO" -> ep.scenes.isNotEmpty()
                else -> true
            }
            matchesQuery && matchesFolder && matchesFilter
        }
    }

    val chipColors = echoMonochromeChipColors()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = if (maxWidth >= 680.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "MY LIBRARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Saved Lessons (${allEpisodes.size})",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = echo.glassCard,
                            border = BorderStroke(1.dp, echo.glassBorder)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isGridView = false },
                                    modifier = Modifier.testTag("library_list_view_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ViewList,
                                        contentDescription = "List view",
                                        tint = if (!isGridView) MaterialTheme.colorScheme.onBackground else echo.mutedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { isGridView = true },
                                    modifier = Modifier.testTag("library_grid_view_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GridView,
                                        contentDescription = "Grid view",
                                        tint = if (isGridView) MaterialTheme.colorScheme.onBackground else echo.mutedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = { showNewFolderDialog = true },
                            modifier = Modifier.testTag("create_folder_button")
                        ) {
                            Icon(
                                Icons.Outlined.CreateNewFolder,
                                contentDescription = "Create folder",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    placeholder = { Text("Search episodes, topics, or languages...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = echo.glassCard,
                        unfocusedContainerColor = echo.glassCard,
                        focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedBorderColor = echo.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All",
                        "FAVORITES" to "Favorites",
                        "PODCAST" to "Podcasts",
                        "VIDEO" to "Videos"
                    ).forEach { (key, label) ->
                        val selected = filterMode == key
                        FilterChip(
                            selected = selected,
                            onClick = { filterMode = key },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = echo.glassBorder,
                                selectedBorderColor = echo.primaryButtonBg
                            ),
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Custom Folders Row
            if (folders.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allSelected = selectedFolderId == null
                        FilterChip(
                            selected = allSelected,
                            onClick = { selectedFolderId = null },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = allSelected,
                                borderColor = echo.glassBorder,
                                selectedBorderColor = echo.primaryButtonBg
                            ),
                            label = { Text("All Folders") }
                        )
                        folders.forEach { folder ->
                            val selected = selectedFolderId == folder.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedFolderId = if (selectedFolderId == folder.id) null else folder.id
                                },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }

            when (episodesState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onBackground,
                            strokeWidth = 2.dp
                        )
                    }
                }
                is UiState.Error -> item {
                    Text(episodesState.message, color = echo.danger)
                }
                is UiState.Success -> {
                    if (filteredEpisodes.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        if (allEpisodes.isEmpty()) "No saved episodes yet" else "No matching lessons",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        if (allEpisodes.isEmpty()) {
                                            "Upload study material to build your personal podcast and video library."
                                        } else {
                                            "Try adjusting your search query or filters."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (allEpisodes.isEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        EchoGradientButton(
                                            text = "Create Your First Episode",
                                            onClick = onCreateEpisode,
                                            modifier = Modifier.widthIn(min = 220.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isGridView) {
                        val rows = filteredEpisodes.chunked(gridColumns)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { ep ->
                                    val folderName = folders.firstOrNull { it.id == ep.folderId }?.name
                                    LibraryEpisodeCard(
                                        episode = ep,
                                        folderName = folderName,
                                        hasFolders = folders.isNotEmpty(),
                                        compactGrid = true,
                                        onOpenPodcast = { onOpenPodcast(ep) },
                                        onOpenVideo = { onOpenVideo(ep) },
                                        onToggleFavorite = { onToggleFavorite(ep) },
                                        onRename = { renamingEpisode = ep },
                                        onMove = { movingEpisode = ep },
                                        onDelete = { deletingEpisode = ep },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(filteredEpisodes, key = { it.id }) { ep ->
                            val folderName = folders.firstOrNull { it.id == ep.folderId }?.name
                            LibraryEpisodeCard(
                                episode = ep,
                                folderName = folderName,
                                hasFolders = folders.isNotEmpty(),
                                compactGrid = false,
                                onOpenPodcast = { onOpenPodcast(ep) },
                                onOpenVideo = { onOpenVideo(ep) },
                                onToggleFavorite = { onToggleFavorite(ep) },
                                onRename = { renamingEpisode = ep },
                                onMove = { movingEpisode = ep },
                                onDelete = { deletingEpisode = ep },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Create Folder Dialog
    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        var accent by remember { mutableStateOf(EchoOptions.folderAccents.first()) }
        val neutralSwatches = listOf(
            Color(0xFF171717),
            Color(0xFF404040),
            Color(0xFF737373),
            Color(0xFFA3A3A3),
            Color(0xFFD4D4D4)
        )
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = echo.glassCard,
            title = { Text("New Study Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "SHADE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EchoOptions.folderAccents.forEachIndexed { idx, hex ->
                            val swatch = neutralSwatches[idx % neutralSwatches.size]
                            val selected = accent == hex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else echo.glassBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { accent = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected shade",
                                        tint = if (idx < 3) Color.White else Color(0xFF171717),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreateFolder(name.trim(), accent)
                    showNewFolderDialog = false
                }) {
                    Text("Create", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Rename Dialog
    renamingEpisode?.let { ep ->
        var title by remember(ep) { mutableStateOf(ep.title) }
        AlertDialog(
            onDismissRequest = { renamingEpisode = null },
            containerColor = echo.glassCard,
            title = { Text("Rename Episode") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) onRenameEpisode(ep.id, title)
                    renamingEpisode = null
                }) {
                    Text("Save", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingEpisode = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Move to Folder Dialog
    movingEpisode?.let { ep ->
        AlertDialog(
            onDismissRequest = { movingEpisode = null },
            containerColor = echo.glassCard,
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    folders.forEach { folder ->
                        Surface(
                            onClick = {
                                onMoveEpisode(ep.id, folder.id)
                                movingEpisode = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = echo.secondaryBackground,
                            border = BorderStroke(1.dp, echo.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(folder.name, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { movingEpisode = null }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Delete Confirmation
    deletingEpisode?.let { ep ->
        AlertDialog(
            onDismissRequest = { deletingEpisode = null },
            containerColor = echo.glassCard,
            title = { Text("Delete Episode?") },
            text = { Text("Permanently remove \"${ep.title}\" from your library?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEpisode(ep.id)
                    deletingEpisode = null
                }) {
                    Text("Delete", color = echo.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEpisode = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun LibraryEpisodeCard(
    episode: LearningEpisode,
    folderName: String?,
    hasFolders: Boolean,
    compactGrid: Boolean,
    onOpenPodcast: () -> Unit,
    onOpenVideo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val echo = LocalEchoColors.current
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(if (compactGrid) 14.dp else 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EchoBadge(
                        text = episode.sourceType,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!compactGrid && folderName != null) {
                        EchoBadge(
                            text = folderName,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    episode.title,
                    style = if (compactGrid) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${episode.durationMinutes}m • ${episode.language}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (episode.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (episode.favorite) MaterialTheme.colorScheme.onBackground else echo.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (compactGrid && folderName != null) {
            Spacer(Modifier.height(6.dp))
            EchoBadge(text = folderName, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = echo.glassBorder)
        Spacer(Modifier.height(4.dp))

        if (compactGrid) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onOpenPodcast) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = "Open podcast",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onOpenVideo) {
                        Icon(
                            Icons.Outlined.MovieCreation,
                            contentDescription = "Open video",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = onOpenPodcast) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Podcast", color = MaterialTheme.colorScheme.onBackground)
                    }
                    TextButton(onClick = onOpenVideo) {
                        Icon(
                            Icons.Outlined.MovieCreation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Video", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Row {
                    IconButton(onClick = onRename) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Rename",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hasFolders) {
                        IconButton(onClick = onMove) {
                            Icon(
                                Icons.Outlined.DriveFileMove,
                                contentDescription = "Move to folder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
