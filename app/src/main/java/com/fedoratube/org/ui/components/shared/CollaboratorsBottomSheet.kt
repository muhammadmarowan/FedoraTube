package com.fedoratube.org.ui.components.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.R
import com.fedoratube.org.data.model.VideoCollaborator
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.layout.navigation.LocalMediaNavigator
import com.fedoratube.org.ui.isBetaProgramEnabled
import com.fedoratube.org.ui.components.shared.quickactions.QuickActionRow
import com.fedoratube.org.ui.components.shared.quickactions.QuickActionsDefaults
import com.fedoratube.org.ui.components.shared.quickactions.QuickActionsViewModel
import com.fedoratube.org.ui.components.shared.quickactions.sharedQuickActionsViewModel
import androidx.compose.ui.res.stringResource

/**
 * Professional iOS-style Liquid Glass Collaborators sheet with header,
 * grouped frosted glass card, specular avatar rings, and clean navigation chevrons.
 */
@Composable
fun CollaboratorsBottomSheet(
    collaborators: List<VideoCollaborator>,
    onDismiss: () -> Unit,
    viewModel: QuickActionsViewModel = sharedQuickActionsViewModel(),
) {
    val navigator = LocalMediaNavigator.current
    val fallbackName = stringResource(R.string.collaborator)
    val isDark = LiquidGlassDefaults.isDarkSurface()
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val betaEnabled = isBetaProgramEnabled()
    val subscribedIds = if (betaEnabled) subscribedCollaboratorIds(collaborators, viewModel) else emptySet()

    FlowCenteredPopupDialog(
        onDismissRequest = onDismiss,
        containerColor = androidx.compose.ui.graphics.Color.Black,
        useLiquidGlass = false,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            // iOS-style Sheet Header
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.collaborators),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                    color = onSurface,
                )
                if (!betaEnabled) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(0.75.dp, accent.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = collaborators.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                LiquidGlassCircleButton(
                    onClick = onDismiss,
                    size = 32.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, onSurface.copy(alpha = 0.12f)),
                    rippleColor = onSurface,
                ) {
                    Icon(
                        imageVector = IosIcons.Xmark,
                        contentDescription = stringResource(R.string.close),
                        tint = onSurface,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Grouped Card on solid black sheet background
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    collaborators.forEachIndexed { index, collaborator ->
                        val name = collaborator.name.ifBlank { fallbackName }
                        val canOpen = collaborator.channelId.isNotBlank()
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = canOpen) {
                                        navigator.openChannel(collaborator.channelId)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, onSurface.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                ChannelAvatarStack(
                                    urls = listOf(collaborator.thumbnailUrl).filter { it.isNotBlank() },
                                    contentDescription = null,
                                    avatarSize = 44.dp,
                                    ringColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
                                    color = onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (collaborator.subscriberCountText.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = collaborator.subscriberCountText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (betaEnabled && canOpen) {
                                Spacer(Modifier.width(10.dp))
                                val isSubscribed = collaborator.channelId in subscribedIds
                                if (isSubscribed) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.toggleSubscription(collaborator.channelId, name, collaborator.thumbnailUrl)
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, onSurface.copy(alpha = 0.22f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        colors =
                                            ButtonDefaults.outlinedButtonColors(
                                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                                contentColor = onSurface,
                                            ),
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.unsubscribe),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            viewModel.toggleSubscription(collaborator.channelId, name, collaborator.thumbnailUrl)
                                        },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        colors =
                                            ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            ),
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.subscribe),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            } else if (canOpen) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = IosIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (index < collaborators.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                                thickness = 0.55.dp,
                                color = onSurface.copy(alpha = 0.10f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

/** The ids of the [collaborators] the viewer is subscribed to, kept current. */
@Composable
fun subscribedCollaboratorIds(
    collaborators: List<VideoCollaborator>,
    viewModel: QuickActionsViewModel = sharedQuickActionsViewModel(),
): Set<String> {
    val subscribedChannelIds by viewModel.subscribedChannelIds.collectAsStateWithLifecycle()
    val channelIds = remember(collaborators) { collaborators.map { it.channelId }.filter { it.isNotBlank() }.distinct() }
    LaunchedEffect(channelIds) { channelIds.forEach(viewModel::loadSubscriptionState) }
    return subscribedChannelIds
}

/** One row per collaborator: its avatar, name and subscriber count, with its own subscribe button. */
@Composable
internal fun collaboratorRows(
    collaborators: List<VideoCollaborator>,
    onOpened: () -> Unit,
    viewModel: QuickActionsViewModel,
): List<QuickActionRow> {
    subscribedCollaboratorIds(collaborators, viewModel)
    val navigator = LocalMediaNavigator.current
    val fallbackName = stringResource(R.string.collaborator)
    val ringColor = MaterialTheme.colorScheme.surfaceContainerHigh

    return collaborators.mapIndexed { index, collaborator ->
        val name = collaborator.name.ifBlank { fallbackName }
        val canOpen = collaborator.channelId.isNotBlank()
        QuickActionRow(key = collaborator.channelId.ifBlank { "collaborator:$index" }) { shape ->
            FlowNavRow(
                title = name,
                supportingText = collaborator.subscriberCountText.takeIf { it.isNotBlank() },
                onClick = {
                    navigator.openChannel(collaborator.channelId)
                    onOpened()
                },
                enabled = canOpen,
                shape = shape,
                leadingContent = {
                    ChannelAvatarStack(
                        urls = listOf(collaborator.thumbnailUrl).filter { it.isNotBlank() },
                        contentDescription = null,
                        avatarSize = QuickActionsDefaults.AvatarSize,
                        ringColor = ringColor,
                    )
                },
                trailingContent =
                    if (canOpen) {
                        {
                            Icon(
                                imageVector = IosIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
            )
        }
    }
}
