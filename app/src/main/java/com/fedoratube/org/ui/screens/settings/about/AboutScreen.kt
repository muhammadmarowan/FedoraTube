package com.fedoratube.org.ui.screens.settings.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.fedoratube.org.BuildConfig
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.settings.SettingsListScope
import com.fedoratube.org.ui.components.settings.SettingsPage
import com.fedoratube.org.ui.components.shared.FlowNavRow
import com.fedoratube.org.ui.isBetaProgramEnabled
import com.fedoratube.org.ui.screens.settings.index.AboutIndex

private enum class AboutDialog { NOTICES }

private const val CREATOR_URL = "https://github.com/muhammadmarowan"
private const val REPO_URL = "https://github.com/muhammadmarowan/FedoraTube"
private const val DISCUSSIONS_URL = "$REPO_URL/discussions"
private const val NEWPIPE_URL = "https://github.com/TeamNewPipe/NewPipeExtractor"
private const val LICENSE_URL = "$REPO_URL/blob/main/License"
private const val ARROW_PUZZLE_URL = "https://github.com/muhammadmarowan/arrow-puzzle/releases/latest"
private const val CREATOR_AVATAR_URL = "https://github.com/muhammadmarowan.png?size=144"
private const val REPORT_EMAIL = "muhammadmarowan2007@gmail.com"

private val AvatarSize = 52.dp
private val IconTileSize = 38.dp
private val IconTileShape = RoundedCornerShape(11.dp)

/** Redesigned iOS-inspired About screen with an identity hero, grouped links and developer app card. */
@Composable
internal fun AboutScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    onOpenUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val betaEnabled = isBetaProgramEnabled()
    var dialog by rememberSaveable { mutableStateOf<AboutDialog?>(null) }
    val open: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    SettingsPage(
        title = stringResource(R.string.settings_item_about_flow),
        onBack = onBack,
        highlight = highlight,
    ) {
        group(key = "about.creator") {
            row(AboutIndex.creator.key) { shape ->
                AboutHeroCard(
                    shape = shape,
                    versionName = BuildConfig.VERSION_NAME,
                    onCreatorClick = { open(CREATOR_URL) },
                )
            }
        }

        group(key = "about.links", header = R.string.settings_section_links) {
            row(AboutIndex.github.key) { shape ->
                AboutLinkRow(
                    shape = shape,
                    title = stringResource(R.string.github_label),
                    subtitle = stringResource(R.string.github_subtitle),
                    icon = if (betaEnabled) IosIcons.Code else null,
                    painter = if (betaEnabled) null else painterResource(R.drawable.ic_github),
                    onClick = { open(REPO_URL) },
                )
            }
            if (!betaEnabled) {
                row(AboutIndex.reddit.key) { shape ->
                    AboutLinkRow(
                        shape = shape,
                        title = stringResource(R.string.about_reddit),
                        subtitle = stringResource(R.string.about_reddit_subtitle),
                        icon = IosIcons.ChatBubble,
                        onClick = { open(DISCUSSIONS_URL) },
                    )
                }
            }
        }

        if (betaEnabled) {
            aboutLegalGroup(
                open = open,
                onNotices = { dialog = AboutDialog.NOTICES },
            )
            aboutReportGroup(context)
        } else {
            aboutReportGroup(context)
            aboutLegalGroup(
                open = open,
                onNotices = { dialog = AboutDialog.NOTICES },
            )
            group(key = "about.more", header = R.string.section_more_from_developer) {
                row("about.more_from_developer") { shape ->
                    MoreFromDeveloperCard(
                        shape = shape,
                        appName = "Arrow Puzzle",
                        description = "Android logic puzzle game.",
                        iconRes = R.drawable.ic_arrow_puzzle_logo,
                        onDownloadClick = { open(ARROW_PUZZLE_URL) },
                    )
                }
            }
            item(key = "about.footer") {
                AboutFooter()
            }
        }
    }

    when (dialog) {
        AboutDialog.NOTICES -> NoticesDialog(onDismiss = { dialog = null })
        null -> Unit
    }
}

private fun SettingsListScope.aboutReportGroup(context: Context) {
    group(key = "about.report", header = R.string.section_report) {
        row(AboutIndex.report.key) { shape ->
            AboutLinkRow(
                shape = shape,
                title = stringResource(R.string.about_report),
                subtitle = stringResource(R.string.about_report_subtitle),
                icon = IosIcons.Mail,
                onClick = { openReport(context) },
            )
        }
    }
}

private fun SettingsListScope.aboutLegalGroup(
    open: (String) -> Unit,
    onNotices: () -> Unit,
) {
    group(key = "about.legal", header = R.string.section_legal) {
        row(AboutIndex.license.key) { shape ->
            AboutLinkRow(
                shape = shape,
                title = stringResource(R.string.about_license),
                subtitle = stringResource(R.string.about_license_name),
                icon = IosIcons.ListBullet,
                onClick = { open(LICENSE_URL) },
            )
        }
        row(AboutIndex.newPipe.key) { shape ->
            AboutLinkRow(
                shape = shape,
                title = stringResource(R.string.newpipe_extractor_title),
                subtitle = stringResource(R.string.newpipe_extractor_subtitle),
                icon = IosIcons.Globe,
                onClick = { open(NEWPIPE_URL) },
            )
        }
        row(AboutIndex.notices.key) { shape ->
            AboutLinkRow(
                shape = shape,
                title = stringResource(R.string.about_notices),
                subtitle = stringResource(R.string.about_notices_summary),
                icon = IosIcons.Sparkles,
                onClick = onNotices,
            )
        }
    }
}

/** Hands the report straight to the viewer's email client, addressed to the developer. */
internal fun openReport(context: Context) {
    val intent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$REPORT_EMAIL")
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.report_email_subject))
        }
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, R.string.report_no_email_app, Toast.LENGTH_SHORT).show() }
}

@Composable
private fun AboutHeroCard(
    shape: Shape,
    versionName: String,
    onCreatorClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val betaEnabled = isBetaProgramEnabled()
    Surface(
        shape = shape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!betaEnabled) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerHighest,
                    border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.06f)),
                    modifier = Modifier.size(86.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground_image),
                            contentDescription = stringResource(R.string.app_logo_desc),
                            modifier = Modifier.size(76.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (betaEnabled) {
                Image(
                    painter = painterResource(R.drawable.ic_fedora_tube_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.FillHeight,
                    modifier = Modifier.height(36.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp),
                    color = colors.onSurface,
                )
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = colors.primaryContainer.copy(alpha = 0.55f),
                contentColor = colors.primary,
            ) {
                Text(
                    text = stringResource(R.string.ui_version, versionName),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            if (!betaEnabled) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = colors.onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(14.dp))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onCreatorClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CreatorAvatar()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_creator),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                    )
                    Text(
                        text = stringResource(R.string.about_creator_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.settings_creator_role),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = colors.surfaceContainerHighest,
                    contentColor = colors.onSurface,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_github),
                            contentDescription = stringResource(R.string.github_label),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The creator avatar lives in its own composable so the one-off state change when Coil finishes
 * loading only invalidates this small box, not the whole hero card or the lazy row around it.
 */
@Composable
private fun CreatorAvatar() {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var avatarLoaded by remember { mutableStateOf(false) }
    val request =
        remember(context) {
            ImageRequest.Builder(context).data(CREATOR_AVATAR_URL).build()
        }
    Box(
        modifier =
            Modifier
                .size(AvatarSize)
                .clip(CircleShape)
                .background(colors.surfaceContainerHighest)
                .border(1.dp, colors.onSurface.copy(alpha = 0.08f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarLoaded) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { avatarLoaded = true },
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(CircleShape),
        )
    }
}

@Composable
private fun AboutLinkRow(
    shape: Shape,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    painter: Painter? = null,
) {
    FlowNavRow(
        title = title,
        supportingText = subtitle,
        onClick = onClick,
        shape = shape,
        leadingContent = {
            AboutIconTile(icon = icon, painter = painter)
        },
    )
}

@Composable
private fun AboutIconTile(
    icon: ImageVector? = null,
    painter: Painter? = null,
) {
    Box(
        modifier =
            Modifier
                .size(IconTileSize)
                .clip(IconTileShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            icon != null -> {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }

            painter != null -> {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MoreFromDeveloperCard(
    shape: Shape,
    appName: String,
    description: String,
    iconRes: Int,
    onDownloadClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.size(60.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = iconRes,
                            contentDescription = appName,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onDownloadClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp),
            ) {
                Icon(
                    imageVector = IosIcons.ArrowDownCircle,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.download),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun AboutFooter() {
    Text(
        text = stringResource(R.string.about_footer),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 6.dp, start = 16.dp, end = 16.dp),
    )
}
