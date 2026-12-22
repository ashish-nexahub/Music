package com.aurawave.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurawave.music.model.ArtistGroup
import com.aurawave.music.model.LibrarySubTab
import com.aurawave.music.model.MusicFolder
import com.aurawave.music.model.Playlist
import com.aurawave.music.model.Song
import com.aurawave.music.model.SortOption
import com.aurawave.music.ui.PlayerUiState
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.components.formatDuration
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.FigmaColors
import com.aurawave.music.ui.theme.MonoMetaStyle

@Composable
fun LibraryScreen(
    uiState: PlayerUiState,
    onSelectSubTab: (LibrarySubTab) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onToggleFolderTreeMode: () -> Unit,
    onNavigateTree: (String) -> Unit,
    onOpenFolder: (MusicFolder) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onUnhideAllFolders: () -> Unit,
    onPlaySongs: (List<Song>, Int, String, Boolean) -> Unit,
    bottomContentPadding: Dp
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showHiddenFoldersDialog by remember { mutableStateOf(false) }

    val songMap = remember(uiState.allSongs) { uiState.allSongs.associateBy { it.id } }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    if (uiState.librarySubTab != LibrarySubTab.ALL) {
        BackHandler { onSelectSubTab(LibrarySubTab.ALL) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FigmaAmbientBackground(ambientEnabled = uiState.ambientLightingEnabled)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 28.dp,
                end = 28.dp,
                top = 14.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Figma Header: MUSIC / COLLECTION + Title "Library"
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.librarySubTab == LibrarySubTab.ALL) {
                            Text(
                                text = "MUSIC  /  COLLECTION",
                                style = MonoMetaStyle,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectSubTab(LibrarySubTab.ALL) }
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Library",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "LIBRARY  /  ${uiState.librarySubTab.label.uppercase()}",
                                    style = MonoMetaStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCircularIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "New Playlist",
                                glassEnabled = uiState.liquidGlassEnabled,
                                size = 36.dp,
                                onClick = { showCreatePlaylist = true }
                            )
                            GlassCircularIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                glassEnabled = uiState.liquidGlassEnabled,
                                size = 36.dp,
                                onClick = onOpenSettings
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = when (uiState.librarySubTab) {
                            LibrarySubTab.ALL -> "Library"
                            LibrarySubTab.FOLDERS -> "Folders"
                            LibrarySubTab.PLAYLISTS -> "Playlists"
                            LibrarySubTab.ARTISTS -> "Artists"
                            LibrarySubTab.SONGS -> "Library"
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            when (uiState.librarySubTab) {
                LibrarySubTab.ALL, LibrarySubTab.SONGS -> {
                    // 3 Signature Figma Library Cards: Liked Songs, Playlists, Folders
                    item {
                        FigmaLibraryCategoryCard(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "Liked Songs",
                            subtitle = "Songs you’ve marked with a heart",
                            isDark = isDark,
                            onClick = onOpenLikedSongs
                        )
                    }
                    item {
                        FigmaLibraryCategoryCard(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "Playlists",
                            subtitle = "Your saved mixes and collections",
                            isDark = isDark,
                            onClick = { onSelectSubTab(LibrarySubTab.PLAYLISTS) }
                        )
                    }
                    item {
                        FigmaLibraryCategoryCard(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Folders",
                            subtitle = "Keep related playlists together",
                            isDark = isDark,
                            onClick = { onSelectSubTab(LibrarySubTab.FOLDERS) }
                        )
                    }
                    if (uiState.artists.isNotEmpty()) {
                        item {
                            FigmaLibraryCategoryCard(
                                icon = Icons.Rounded.Person,
                                title = "Artists",
                                subtitle = "${uiState.artists.size} artists in your local library",
                                isDark = isDark,
                                onClick = { onSelectSubTab(LibrarySubTab.ARTISTS) }
                            )
                        }
                    }
                }

                LibrarySubTab.FOLDERS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { sortMenuOpen = true }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sort: ${uiState.sortOption.label}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                    SortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.label) },
                                            onClick = {
                                                sortMenuOpen = false
                                                onSelectSort(opt)
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.hiddenFolders.isNotEmpty()) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { showHiddenFoldersDialog = true },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.FolderOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Hidden (${uiState.hiddenFolders.size})") }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onToggleFolderTreeMode)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (uiState.folderTreeMode) Icons.Rounded.ViewAgenda else Icons.Rounded.AccountTree,
                                        contentDescription = "Toggle Folder Tree",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.folderTreeMode) "Flat" else "Tree",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (!uiState.folderTreeMode) {
                        items(uiState.folders, key = { "lib_f_${it.path}" }) { folder ->
                            Box(modifier = Modifier.animateItem()) {
                                FolderCardRow(
                                    folder = folder,
                                    isDark = isDark,
                                    onOpen = { onOpenFolder(folder) },
                                    onPlay = { onPlaySongs(folder.songs, 0, folder.name, false) }
                                )
                            }
                        }
                    } else {
                        item {
                            val prefix = uiState.currentTreePath
                            val segments = remember(prefix) { prefix.split('/').filter { it.isNotBlank() } }
                            if (prefix.isNotEmpty()) {
                                BackHandler {
                                    onNavigateTree(segments.dropLast(1).joinToString("/"))
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = prefix.isEmpty(),
                                    onClick = { onNavigateTree("") },
                                    label = { Text("Storage") }
                                )
                                segments.forEachIndexed { idx, seg ->
                                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val target = segments.take(idx + 1).joinToString("/")
                                    FilterChip(
                                        selected = idx == segments.lastIndex,
                                        onClick = { onNavigateTree(target) },
                                        label = { Text(seg) }
                                    )
                                }
                            }
                        }

                        val prefix = uiState.currentTreePath
                        val childDirs = linkedMapOf<String, Int>()
                        val directFolders = mutableListOf<MusicFolder>()
                        for (f in uiState.folders) {
                            val rel = f.relativePath.trim('/')
                            if (prefix.isEmpty()) {
                                val firstSeg = rel.substringBefore('/')
                                if (rel == firstSeg) directFolders.add(f)
                                else childDirs[firstSeg] = (childDirs[firstSeg] ?: 0) + f.songs.size
                            } else if (rel == prefix) {
                                directFolders.add(f)
                            } else if (rel.startsWith("$prefix/")) {
                                val rest = rel.removePrefix("$prefix/")
                                val nextSeg = rest.substringBefore('/')
                                if (rest == nextSeg) directFolders.add(f)
                                else childDirs[nextSeg] = (childDirs[nextSeg] ?: 0) + f.songs.size
                            }
                        }

                        items(childDirs.entries.toList(), key = { "tree_dir_${it.key}" }) { (dirName, count) ->
                            val nextPath = if (prefix.isEmpty()) dirName else "$prefix/$dirName"
                            Box(modifier = Modifier.animateItem()) {
                                FigmaLibraryCategoryCard(
                                    icon = Icons.Rounded.Folder,
                                    title = dirName,
                                    subtitle = "$count tracks in subfolders",
                                    isDark = isDark,
                                    onClick = { onNavigateTree(nextPath) }
                                )
                            }
                        }

                        items(directFolders, key = { "tree_leaf_${it.path}" }) { folder ->
                            Box(modifier = Modifier.animateItem()) {
                                FolderCardRow(
                                    folder = folder,
                                    isDark = isDark,
                                    onOpen = { onOpenFolder(folder) },
                                    onPlay = { onPlaySongs(folder.songs, 0, folder.name, false) }
                                )
                            }
                        }
                    }
                }

                LibrarySubTab.PLAYLISTS -> {
                    if (uiState.playlists.isEmpty()) {
                        item {
                            FigmaLibraryCategoryCard(
                                icon = Icons.Rounded.Add,
                                title = "Create Your First Playlist",
                                subtitle = "Tap to organize your favorite offline tracks",
                                isDark = isDark,
                                onClick = { showCreatePlaylist = true }
                            )
                        }
                    } else {
                        items(uiState.playlists, key = { it.id }) { pl ->
                            val plSongs = pl.songIds.mapNotNull { songMap[it] }
                            val cardBg = if (isDark) FigmaColors.DarkCardFill else FigmaColors.LightCardFill
                            val cardStroke = if (isDark) FigmaColors.DarkCardStroke else FigmaColors.LightCardStroke
                            val iconBoxBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(1.dp, cardStroke, RoundedCornerShape(18.dp))
                                    .clickable { onOpenPlaylist(pl) }
                                    .padding(horizontal = 14.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(iconBoxBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${plSongs.size} songs",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (plSongs.isNotEmpty()) {
                                    GlassCircularIconButton(
                                        icon = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play playlist",
                                        onClick = { onPlaySongs(plSongs, 0, pl.name, false) },
                                        size = 34.dp
                                    )
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                LibrarySubTab.ARTISTS -> {
                    items(uiState.artists, key = { "artist_${it.name}" }) { artist ->
                        val cardBg = if (isDark) FigmaColors.DarkCardFill else FigmaColors.LightCardFill
                        val cardStroke = if (isDark) FigmaColors.DarkCardStroke else FigmaColors.LightCardStroke
                        val iconBoxBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

                        Row(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(cardBg)
                                .border(1.dp, cardStroke, RoundedCornerShape(18.dp))
                                .clickable { onOpenArtist(artist) }
                                .padding(horizontal = 14.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(iconBoxBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${artist.songs.size} tracks • ${artist.albumCount} albums",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassCircularIconButton(
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = "Play artist",
                                onClick = { onPlaySongs(artist.songs, 0, artist.name, false) },
                                size = 34.dp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreatePlaylist(name)
                        showCreatePlaylist = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
            }
        )
    }

    if (showHiddenFoldersDialog) {
        val sortedHidden = remember(uiState.hiddenFolders) { uiState.hiddenFolders.sorted() }
        AlertDialog(
            onDismissRequest = { showHiddenFoldersDialog = false },
            title = { Text("Hidden Folders (${sortedHidden.size})") },
            text = {
                if (sortedHidden.isEmpty()) {
                    Text("No hidden folders.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sortedHidden.forEach { folder ->
                            val folderName = folder.trimEnd('/').substringAfterLast('/').ifBlank { folder }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(folderName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(folder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = {
                                    onUnhideFolder(folder)
                                    if (sortedHidden.size <= 1) showHiddenFoldersDialog = false
                                }) {
                                    Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (sortedHidden.size > 1) {
                    TextButton(onClick = {
                        onUnhideAllFolders()
                        showHiddenFoldersDialog = false
                    }) { Text("Restore All") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHiddenFoldersDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FigmaLibraryCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) FigmaColors.DarkCardFill else FigmaColors.LightCardFill
    val cardStroke = if (isDark) FigmaColors.DarkCardStroke else FigmaColors.LightCardStroke
    val iconBoxBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardStroke, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun FolderCardRow(
    folder: MusicFolder,
    isDark: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit
) {
    val cardBg = if (isDark) FigmaColors.DarkCardFill else FigmaColors.LightCardFill
    val cardStroke = if (isDark) FigmaColors.DarkCardStroke else FigmaColors.LightCardStroke
    val iconBoxBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardStroke, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${folder.songs.size} tracks • ${formatDuration(folder.totalDurationMs)} • ${folder.relativePath}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        GlassCircularIconButton(
            icon = Icons.Rounded.PlayArrow,
            contentDescription = "Play folder",
            onClick = onPlay,
            size = 34.dp
        )
    }
}
