package com.fedoratube.org.ui.components.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.layout.topbar.FlowTopBar
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults

/**
 * Top bar for playlist screens: playlist title beside back button, with Saved, Download, and Sort icons on the right.
 */
@Composable
internal fun PlaylistDetailTopBar(
    title: String,
    inSelectionMode: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onNavigateBack: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit = {},
    // Playlist action states & callbacks
    isSaved: Boolean = false,
    canSave: Boolean = false,
    onSaveToggle: (() -> Unit)? = null,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onDownloadAll: (() -> Unit)? = null,
    sortOptions: List<PlaylistSortOrder> = emptyList(),
    selectedSort: PlaylistSortOrder = PlaylistSortOrder.MANUAL,
    onSortSelected: ((PlaylistSortOrder) -> Unit)? = null,
    canEdit: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    FlowTopBar(
        title =
            if (inSelectionMode) {
                pluralStringResource(R.plurals.selected_count_template, selectedCount, selectedCount)
            } else {
                title
            },
        onBack = if (inSelectionMode) onClearSelection else onNavigateBack,
        actions = {
            if (inSelectionMode) {
                if (selectedCount > 0) {
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = IosIcons.Trash, contentDescription = stringResource(R.string.remove), modifier = Modifier.size(21.dp))
                    }
                }
                IconButton(onClick = onSelectAll) {
                    Icon(
                        imageVector = if (allSelected) IosIcons.CheckmarkCircleFill else IosIcons.ListBullet,
                        contentDescription = stringResource(if (allSelected) R.string.deselect_all else R.string.select_all),
                        modifier = Modifier.size(21.dp),
                    )
                }
                return@FlowTopBar
            }

            // Saved / Bookmark button
            if (canSave && onSaveToggle != null) {
                IconToggleButton(checked = isSaved, onCheckedChange = { onSaveToggle() }) {
                    Icon(
                        imageVector = if (isSaved) IosIcons.BookmarkFill else IosIcons.Bookmark,
                        contentDescription = stringResource(if (isSaved) R.string.ui_remove_from_library else R.string.ui_save_to_library),
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            // Download all button
            if (onDownloadAll != null) {
                IconButton(onClick = onDownloadAll, enabled = downloadProgress == null && !isDownloaded) {
                    if (downloadProgress != null) {
                        CircularProgressIndicator(progress = { downloadProgress }, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(
                            imageVector = if (isDownloaded) IosIcons.CheckmarkCircleFill else IosIcons.ArrowDownCircle,
                            contentDescription = stringResource(if (isDownloaded) R.string.downloaded else R.string.download_all),
                            tint = if (isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            val isDarkGlass = LiquidGlassDefaults.isDarkSurface()

            // More options for user-created playlists (Edit / Delete)
            if (canEdit && (onEdit != null || onDeletePlaylist != null)) {
                Box {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(IosIcons.Ellipsis, contentDescription = stringResource(R.string.more_options), modifier = Modifier.size(21.dp))
                    }
                    DropdownMenu(
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = LiquidGlassDefaults.containerColor(isDark = isDarkGlass, darkAlpha = 0.90f, lightAlpha = 0.94f),
                        border = LiquidGlassDefaults.borderStroke(isDark = isDarkGlass, width = 0.85.dp),
                        tonalElevation = 0.dp,
                        shadowElevation = 18.dp,
                    ) {
                        if (onEdit != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.edit_playlist_action)) },
                                leadingIcon = { Icon(IosIcons.Pencil, contentDescription = null, modifier = Modifier.size(19.dp)) },
                                onClick = {
                                    overflowOpen = false
                                    onEdit()
                                },
                            )
                        }
                        if (onDeletePlaylist != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_playlist_action), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        IosIcons.Trash,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp),
                                    )
                                },
                                onClick = {
                                    overflowOpen = false
                                    onDeletePlaylist()
                                },
                            )
                        }
                    }
                }
            }

            // Sort icon button at the far right
            if (sortOptions.isNotEmpty() && onSortSelected != null) {
                Box {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(
                            imageVector = IosIcons.SortLines,
                            contentDescription = stringResource(R.string.filter_sort_by),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = LiquidGlassDefaults.containerColor(isDark = isDarkGlass, darkAlpha = 0.90f, lightAlpha = 0.94f),
                        border = LiquidGlassDefaults.borderStroke(isDark = isDarkGlass, width = 0.85.dp),
                        tonalElevation = 0.dp,
                        shadowElevation = 18.dp,
                    ) {
                        sortOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(option.labelRes),
                                        color = if (option == selectedSort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                trailingIcon =
                                    if (option == selectedSort) {
                                        {
                                            Icon(
                                                imageVector = IosIcons.Checkmark,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    sortMenuOpen = false
                                    onSortSelected(option)
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}
