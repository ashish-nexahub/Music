package com.aurawave.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurawave.music.model.HomeCategoryFilter
import com.aurawave.music.model.Song
import com.aurawave.music.ui.PlayerUiState
import com.aurawave.music.ui.components.FigmaSongListRow
import com.aurawave.music.ui.components.GlassCircularIconButton
import com.aurawave.music.ui.components.SonaPillChip
import com.aurawave.music.ui.theme.FigmaAmbientBackground
import com.aurawave.music.ui.theme.FigmaColors
import com.aurawave.music.ui.theme.MonoMetaStyle

@Composable
fun SearchScreen(
    uiState: PlayerUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategoryFilter: (HomeCategoryFilter) -> Unit,
    onOpenSettings: () -> Unit,
    onPlaySongs: (List<Song>, Int, String, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onShowInfo: (Song) -> Unit,
    onHideFolder: (String) -> Unit,
    bottomContentPadding: Dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fieldBg = if (isDark) FigmaColors.DarkCardFill else FigmaColors.LightCardFill
    val fieldBorder = if (isDark) FigmaColors.DarkCardStroke else FigmaColors.LightCardStroke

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
            )
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MUSIC  /  SEARCH",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        GlassCircularIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            glassEnabled = uiState.liquidGlassEnabled,
                            size = 36.dp,
                            onClick = onOpenSettings
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Search",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.filteredSongs.size} MATCHES",
                            style = MonoMetaStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search songs, artists, albums, folders...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = fieldBg,
                            focusedContainerColor = fieldBg,
                            unfocusedBorderColor = fieldBorder,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(fieldBg)
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeCategoryFilter.entries
                            .filter { it != HomeCategoryFilter.FOLDERS }
                            .forEach { cat ->
                                SonaPillChip(
                                    label = cat.label,
                                    selected = uiState.homeCategoryFilter == cat,
                                    onClick = { onSelectCategoryFilter(cat) }
                                )
                            }
                    }

                    Spacer(Modifier.height(14.dp))
                }
            }

            if (uiState.filteredSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(fieldBg)
                            .border(1.dp, fieldBorder, RoundedCornerShape(18.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tracks match your filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(uiState.filteredSongs, key = { _, s -> "search_${s.id}" }) { index, song ->
                    Box(modifier = Modifier.animateItem()) {
                        FigmaSongListRow(
                            index = index,
                            song = song,
                            isCurrent = uiState.currentSong?.id == song.id,
                            isFavorite = song.id in uiState.favoriteIds,
                            onClick = { onPlaySongs(uiState.filteredSongs, index, "Search Results", false) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToQueue = { onAddToQueue(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onShowInfo = { onShowInfo(song) },
                            onHideFolder = { onHideFolder(song.folderPath) }
                        )
                    }
                }
            }
        }
    }
}
