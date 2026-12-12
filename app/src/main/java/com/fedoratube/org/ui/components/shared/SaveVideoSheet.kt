package com.fedoratube.org.ui.components.shared

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.R
import com.fedoratube.org.data.local.PlaylistRepository
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.ui.components.icons.IosIcons

@Composable
fun SaveVideoSheet(
    video: Video,
    onDismiss: () -> Unit,
    viewModel: SaveVideoViewModel = hiltViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(video.id) { viewModel.loadMembership(video.id) }

    val entries =
        playlists.map { playlist ->
            CollectionSheetEntry(
                id = playlist.id,
                name = playlist.name,
                supporting =
                    pluralStringResource(
                        R.plurals.videos_count_template,
                        playlist.videoCount,
                        playlist.videoCount,
                    ),
                thumbnailUrl = playlist.thumbnailUrl,
                isSaved = playlist.id in savedIds,
            )
        }

    SaveToCollectionSheet(
        title = stringResource(R.string.save_to),
        entries = entries,
        placeholderIcon = IosIcons.PlaylistPlay,
        createLabel = stringResource(R.string.create_new_playlist),
        emptyLabel = stringResource(R.string.no_playlists_found),
        onToggle = { entry -> viewModel.toggle(video, entry.id) },
        onCreateNew = { showCreateDialog = true },
        onDismiss = onDismiss,
    )

    if (showCreateDialog) {
        CollectionEditDialog(
            title = stringResource(R.string.create_new_playlist),
            confirmLabel = stringResource(R.string.create),
            icon = IosIcons.Plus,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, description ->
                viewModel.createAndAdd(video, name, description)
                showCreateDialog = false
            },
        )
    }
}
