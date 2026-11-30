package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.shared.FedoraThumbnailsWallpaper

private val TextSpacing = 12.dp

@Composable
internal fun WelcomeStep(
    contentPadding: PaddingValues,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        FedoraThumbnailsWallpaper(
            modifier = Modifier.fillMaxSize(),
        )

        // Ultra-smooth progressive dark gradient overlay that allows upper wallpaper sliders to shine
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.15f),
                            0.45f to MaterialTheme.colorScheme.background.copy(alpha = 0.30f),
                            0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                            0.82f to MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            1.0f to MaterialTheme.colorScheme.background,
                        ),
                    ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(TextSpacing),
            ) {
                // Wordmark
                Image(
                    painter = painterResource(R.drawable.ic_fedora_tube_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.height(36.dp),
                    contentScale = ContentScale.FillHeight,
                )

                // Inspiring Main Title
                Text(
                    text = stringResource(R.string.onboarding_welcome_title),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = 38.sp,
                )

                // Subtitle
                Text(
                    text = stringResource(R.string.onboarding_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}
