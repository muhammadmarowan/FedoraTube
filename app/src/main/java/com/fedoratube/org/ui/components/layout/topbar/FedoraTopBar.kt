package com.fedoratube.org.ui.components.layout.topbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.fedoratube.org.R

/**
 * Which screens show the app-shell actions ([FlowGlobalActions]).
 */
enum class FlowGlobalActionsMode {
    Auto,
    Always,
    None,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FedoraTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: FlowGlobalActionsMode = FlowGlobalActionsMode.Auto,
    globalActionsShowSettings: Boolean = false,
    windowInsets: WindowInsets = FlowTopBarDefaults.WindowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = FlowTopBarDefaults.colors(),
    centeredTitle: Boolean = false,
) {
    FedoraTopBar(
        modifier = modifier,
        title = {
            FedoraTopBarTitle(title = title, subtitle = subtitle)
        },
        onBack = onBack,
        leading = leading,
        actions = actions,
        globalActions = globalActions,
        globalActionsShowSettings = globalActionsShowSettings,
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
        colors = colors,
        centeredTitle = centeredTitle,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FedoraTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: FlowGlobalActionsMode = FlowGlobalActionsMode.Auto,
    globalActionsShowSettings: Boolean = false,
    windowInsets: WindowInsets = FlowTopBarDefaults.WindowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = FlowTopBarDefaults.colors(),
    centeredTitle: Boolean = false,
) {
    val showGlobalActions =
        when (globalActions) {
            FlowGlobalActionsMode.Always -> true
            FlowGlobalActionsMode.None -> false
            FlowGlobalActionsMode.Auto -> onBack == null
        }

    val navigationIcon: @Composable () -> Unit = {
        when {
            leading != null -> {
                leading()
            }

            onBack != null -> {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                    )
                }
            }
        }
    }

    val density = LocalDensity.current
    val baseBarHeight = 48.dp
    val baseBarHeightPx = with(density) { baseBarHeight.toPx() }

    LaunchedEffect(scrollBehavior, baseBarHeightPx) {
        if (scrollBehavior != null) {
            scrollBehavior.state.heightOffsetLimit = -baseBarHeightPx
        }
    }

    val currentBarHeight =
        if (scrollBehavior == null) {
            baseBarHeight
        } else {
            with(density) {
                (baseBarHeightPx + scrollBehavior.state.heightOffset).coerceIn(0f, baseBarHeightPx).toDp()
            }
        }

    val statusBarTop = windowInsets.getTop(density)
    val statusBarTopDp = with(density) { statusBarTop.toDp() }
    val totalBarHeight = statusBarTopDp + currentBarHeight

    val barModifier = modifier.height(totalBarHeight).clipToBounds()

    // Slide inner elements vertically in lockstep with the feed scroll offset rather than squishing
    val animatedTitle: @Composable () -> Unit = {
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = scrollBehavior?.state?.heightOffset ?: 0f
            },
        ) {
            title()
        }
    }

    val animatedNavigationIcon: @Composable () -> Unit = {
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = scrollBehavior?.state?.heightOffset ?: 0f
            },
        ) {
            navigationIcon()
        }
    }

    val animatedActions: @Composable RowScope.() -> Unit = {
        Row(
            modifier = Modifier.graphicsLayer {
                translationY = scrollBehavior?.state?.heightOffset ?: 0f
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions()
            if (showGlobalActions) {
                FlowGlobalActionsRow(showSettings = globalActionsShowSettings)
            }
        }
    }

    if (centeredTitle) {
        CenterAlignedTopAppBar(
            modifier = barModifier,
            title = animatedTitle,
            navigationIcon = animatedNavigationIcon,
            actions = animatedActions,
            colors = colors,
            windowInsets = windowInsets,
            scrollBehavior = null,
        )
    } else {
        TopAppBar(
            modifier = barModifier,
            title = animatedTitle,
            navigationIcon = animatedNavigationIcon,
            actions = animatedActions,
            colors = colors,
            windowInsets = windowInsets,
            scrollBehavior = null,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: FlowGlobalActionsMode = FlowGlobalActionsMode.Auto,
    globalActionsShowSettings: Boolean = false,
    windowInsets: WindowInsets = FlowTopBarDefaults.WindowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = FlowTopBarDefaults.colors(),
    centeredTitle: Boolean = false,
) = FedoraTopBar(title, modifier, subtitle, onBack, leading, actions, globalActions, globalActionsShowSettings, windowInsets, scrollBehavior, colors, centeredTitle)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: FlowGlobalActionsMode = FlowGlobalActionsMode.Auto,
    globalActionsShowSettings: Boolean = false,
    windowInsets: WindowInsets = FlowTopBarDefaults.WindowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = FlowTopBarDefaults.colors(),
    centeredTitle: Boolean = false,
) = FedoraTopBar(title, modifier, onBack, leading, actions, globalActions, globalActionsShowSettings, windowInsets, scrollBehavior, colors, centeredTitle)

@Composable
private fun FedoraTopBarTitle(
    title: String,
    subtitle: String?,
) {
    if (subtitle == null) {
        Text(
            text = title,
            style = FlowTopBarDefaults.titleStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        Column {
            Text(
                text = title,
                style = FlowTopBarDefaults.titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = FlowTopBarDefaults.subtitleStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

