package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Channel
import com.fedoratube.org.ui.components.shared.ChannelAvatarImage
import com.fedoratube.org.ui.components.shared.ChannelGroupBadge

private val RowPadding = 8.dp
private val AvatarSize = 40.dp
private val AvatarTextSpacing = 12.dp
private val TitleBlockSpacing = 2.dp
private val TitleActionSpacing = 8.dp

@Composable
internal fun SubscriptionManagerItem(
    channel: Channel,
    onClick: () -> Unit,
    onUnsubscribe: () -> Unit,
    isNotificationsEnabled: Boolean,
    areShortsExcluded: Boolean,
    onNotificationChange: (Boolean) -> Unit,
    onShortsExcludeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onClick)
                .background(MaterialTheme.colorScheme.surface)
                .padding(RowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(AvatarSize)) {
            ChannelAvatarImage(
                url = channel.thumbnailUrl,
                contentDescription = null,
                modifier =
                    Modifier
                        .size(AvatarSize)
                        .clip(subscriptionAvatarShape(channel.isMusic))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            ChannelGroupBadge(channelId = channel.id)
        }

        Spacer(modifier = Modifier.width(AvatarTextSpacing))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TitleBlockSpacing),
        ) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (channel.isMusic) {
                SubscriptionMusicPill()
            }
        }

        Spacer(modifier = Modifier.width(TitleActionSpacing))

        var showMenu by remember { mutableStateOf(false) }
        Box {
            Surface(
                onClick = { showMenu = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isNotificationsEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isNotificationsEnabled) "Turn off notifications" else "All notifications",
                        )
                    },
                    onClick = {
                        onNotificationChange(!isNotificationsEnabled)
                        showMenu = false
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.unsubscribe)) },
                    onClick = {
                        onUnsubscribe()
                        showMenu = false
                    },
                )
            }
        }
    }
}
