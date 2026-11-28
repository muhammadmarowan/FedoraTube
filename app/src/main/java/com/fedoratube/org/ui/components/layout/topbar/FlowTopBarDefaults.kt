package com.fedoratube.org.ui.components.layout.topbar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Shared look of every non-player top bar.
 */
object FlowTopBarDefaults {
    /** Status bar padding is applied by each bar to allow content to scroll underneath. */
    val WindowInsets: WindowInsets
        @Composable get() = androidx.compose.foundation.layout.WindowInsets.statusBars

    /**
     * Internal because [TopAppBarColors] is an experimental Material type: exposing it would force
     * every calling screen to opt in, which is exactly what this component exists to avoid.
     */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    internal fun colors(): TopAppBarColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xD90F0F12),
            scrolledContainerColor = Color(0xD90F0F12),
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

    val titleStyle: TextStyle
        @Composable get() = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)

    val subtitleStyle: TextStyle
        @Composable get() = MaterialTheme.typography.bodySmall
}
