package com.fedoratube.org.ui.components.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cohesive Apple SF-Symbols-inspired vector icon set with rounded 1.85dp strokes and optically
 * balanced silhouettes, used across navigation, top bars, cards, player overlays, and settings.
 */
object IosIcons {
    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.85f,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun fillIcon(
        name: String,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
                pathBuilder = block,
            )
        }.build()

    // ── Navigation Bar (SF Symbols: house, rectangle.stack.person.crop, play.square.stack) ──

    val House: ImageVector by lazy {
        strokeIcon("IosHouse") {
            moveTo(3.5f, 10.75f)
            lineTo(11.3f, 4.15f)
            curveTo(11.7f, 3.82f, 12.3f, 3.82f, 12.7f, 4.15f)
            lineTo(20.5f, 10.75f)
            moveTo(5.75f, 9.5f)
            verticalLineTo(18.5f)
            curveTo(5.75f, 19.47f, 6.53f, 20.25f, 7.5f, 20.25f)
            horizontalLineTo(16.5f)
            curveTo(17.47f, 20.25f, 18.25f, 19.47f, 18.25f, 18.5f)
            verticalLineTo(9.5f)
            moveTo(9.75f, 20.25f)
            verticalLineTo(14.75f)
            curveTo(9.75f, 14.06f, 10.31f, 13.5f, 11.0f, 13.5f)
            horizontalLineTo(13.0f)
            curveTo(13.69f, 13.5f, 14.25f, 14.06f, 14.25f, 14.75f)
            verticalLineTo(20.25f)
        }
    }

    val HouseFill: ImageVector by lazy {
        fillIcon("IosHouseFill") {
            moveTo(11.28f, 3.45f)
            curveTo(11.7f, 3.1f, 12.3f, 3.1f, 12.72f, 3.45f)
            lineTo(21.15f, 10.45f)
            curveTo(21.65f, 10.87f, 21.35f, 11.7f, 20.7f, 11.7f)
            horizontalLineTo(19.25f)
            verticalLineTo(18.6f)
            curveTo(19.25f, 19.79f, 18.29f, 20.75f, 17.1f, 20.75f)
            horizontalLineTo(14.5f)
            verticalLineTo(14.9f)
            curveTo(14.5f, 14.26f, 13.99f, 13.75f, 13.35f, 13.75f)
            horizontalLineTo(10.65f)
            curveTo(10.01f, 13.75f, 9.5f, 14.26f, 9.5f, 14.9f)
            verticalLineTo(20.75f)
            horizontalLineTo(6.9f)
            curveTo(5.71f, 20.75f, 4.75f, 19.79f, 4.75f, 18.6f)
            verticalLineTo(11.7f)
            horizontalLineTo(3.3f)
            curveTo(2.65f, 11.7f, 2.35f, 10.87f, 2.85f, 10.45f)
            close()
        }
    }

    val Subscriptions: ImageVector by lazy {
        strokeIcon("IosSubscriptions") {
            // Top stacked bars
            moveTo(7.5f, 4.25f)
            horizontalLineTo(16.5f)
            moveTo(5.5f, 7.25f)
            horizontalLineTo(18.5f)
            // Rounded card body
            moveTo(5.5f, 10.25f)
            horizontalLineTo(18.5f)
            curveTo(19.6f, 10.25f, 20.5f, 11.15f, 20.5f, 12.25f)
            verticalLineTo(18.0f)
            curveTo(20.5f, 19.1f, 19.6f, 20.0f, 18.5f, 20.0f)
            horizontalLineTo(5.5f)
            curveTo(4.4f, 20.0f, 3.5f, 19.1f, 3.5f, 18.0f)
            verticalLineTo(12.25f)
            curveTo(3.5f, 11.15f, 4.4f, 10.25f, 5.5f, 10.25f)
            close()
            // Play triangle inside
            moveTo(10.5f, 13.1f)
            lineTo(14.5f, 15.15f)
            lineTo(10.5f, 17.2f)
            close()
        }
    }

    val SubscriptionsFill: ImageVector by lazy {
        // Bold solid rounded SF-Symbol stacked cards with crisp play cutout (matching iOS 26 tab bar)
        fillIcon("IosSubscriptionsFill") {
            // Top rounded back pill bar
            moveTo(7.4f, 3.25f)
            horizontalLineTo(16.6f)
            curveTo(17.15f, 3.25f, 17.6f, 3.7f, 17.6f, 4.25f)
            curveTo(17.6f, 4.8f, 17.15f, 5.25f, 16.6f, 5.25f)
            horizontalLineTo(7.4f)
            curveTo(6.85f, 5.25f, 6.4f, 4.8f, 6.4f, 4.25f)
            curveTo(6.4f, 3.7f, 6.85f, 3.25f, 7.4f, 3.25f)
            close()
            // Middle rounded deck bar
            moveTo(5.3f, 6.35f)
            horizontalLineTo(18.7f)
            curveTo(19.25f, 6.35f, 19.7f, 6.8f, 19.7f, 7.35f)
            curveTo(19.7f, 7.9f, 19.25f, 8.35f, 18.7f, 8.35f)
            horizontalLineTo(5.3f)
            curveTo(4.75f, 8.35f, 4.3f, 7.9f, 4.3f, 7.35f)
            curveTo(4.3f, 6.8f, 4.75f, 6.35f, 5.3f, 6.35f)
            close()
            // Main solid rounded video card
            moveTo(5.5f, 9.6f)
            horizontalLineTo(18.5f)
            curveTo(20.02f, 9.6f, 21.25f, 10.83f, 21.25f, 12.35f)
            verticalLineTo(17.95f)
            curveTo(21.25f, 19.47f, 20.02f, 20.7f, 18.5f, 20.7f)
            horizontalLineTo(5.5f)
            curveTo(3.98f, 20.7f, 2.75f, 19.47f, 2.75f, 17.95f)
            verticalLineTo(12.35f)
            curveTo(2.75f, 10.83f, 3.98f, 9.6f, 5.5f, 9.6f)
            close()
            // Crisp rounded play cutout
            moveTo(10.0f, 12.45f)
            lineTo(15.35f, 15.15f)
            lineTo(10.0f, 17.85f)
            close()
        }
    }

    val Library: ImageVector by lazy {
        strokeIcon("IosLibrary") {
            // Back stacked frame
            moveTo(4.0f, 8.0f)
            verticalLineTo(17.5f)
            curveTo(4.0f, 19.16f, 5.34f, 20.5f, 7.0f, 20.5f)
            horizontalLineTo(16.5f)
            // Front rounded card
            moveTo(9.0f, 4.0f)
            horizontalLineTo(18.5f)
            curveTo(19.6f, 4.0f, 20.5f, 4.9f, 20.5f, 6.0f)
            verticalLineTo(15.0f)
            curveTo(20.5f, 16.1f, 19.6f, 17.0f, 18.5f, 17.0f)
            horizontalLineTo(9.0f)
            curveTo(7.9f, 17.0f, 7.0f, 16.1f, 7.0f, 15.0f)
            verticalLineTo(6.0f)
            curveTo(7.0f, 4.9f, 7.9f, 4.0f, 9.0f, 4.0f)
            close()
            // Play triangle inside
            moveTo(12.25f, 8.2f)
            lineTo(16.0f, 10.5f)
            lineTo(12.25f, 12.8f)
            close()
        }
    }

    val LibraryFill: ImageVector by lazy {
        // Bold solid SF-Symbol layered collection card (matching iOS 26 solid tab icons)
        fillIcon("IosLibraryFill") {
            // Solid back L-tray shelf
            moveTo(3.9f, 7.4f)
            curveTo(4.45f, 7.4f, 4.9f, 7.85f, 4.9f, 8.4f)
            verticalLineTo(17.1f)
            curveTo(4.9f, 18.26f, 5.84f, 19.2f, 7.0f, 19.2f)
            horizontalLineTo(15.8f)
            curveTo(16.35f, 19.2f, 16.8f, 19.65f, 16.8f, 20.2f)
            curveTo(16.8f, 20.75f, 16.35f, 21.2f, 15.8f, 21.2f)
            horizontalLineTo(6.8f)
            curveTo(4.65f, 21.2f, 2.9f, 19.45f, 2.9f, 17.3f)
            verticalLineTo(8.4f)
            curveTo(2.9f, 7.85f, 3.35f, 7.4f, 3.9f, 7.4f)
            close()
            // Solid front rounded media square with play cutout
            moveTo(9.1f, 3.25f)
            horizontalLineTo(18.35f)
            curveTo(19.87f, 3.25f, 21.1f, 4.48f, 21.1f, 6.0f)
            verticalLineTo(15.0f)
            curveTo(21.1f, 16.52f, 19.87f, 17.75f, 18.35f, 17.75f)
            horizontalLineTo(9.1f)
            curveTo(7.58f, 17.75f, 6.35f, 16.52f, 6.35f, 15.0f)
            verticalLineTo(6.0f)
            curveTo(6.35f, 4.48f, 7.58f, 3.25f, 9.1f, 3.25f)
            close()
            moveTo(11.75f, 7.65f)
            lineTo(16.65f, 10.5f)
            lineTo(11.75f, 13.35f)
            close()
        }
    }

    val MagnifyingGlass: ImageVector by lazy {
        strokeIcon("IosMagnifyingGlass", strokeWidth = 2.0f) {
            moveTo(10.8f, 4.3f)
            arcTo(6.5f, 6.5f, 0f, true, true, 10.79f, 4.3f)
            close()
            moveTo(15.6f, 15.6f)
            lineTo(20.2f, 20.2f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("IosChevronLeft", strokeWidth = 2.15f, autoMirror = true) {
            moveTo(15.0f, 5.25f)
            lineTo(8.25f, 12.0f)
            lineTo(15.0f, 18.75f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("IosChevronRight", strokeWidth = 2.0f, autoMirror = true) {
            moveTo(9.25f, 6.0f)
            lineTo(15.25f, 12.0f)
            lineTo(9.25f, 18.0f)
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("IosBell") {
            moveTo(12.0f, 3.5f)
            curveTo(8.69f, 3.5f, 6.25f, 6.1f, 6.25f, 9.4f)
            verticalLineTo(13.2f)
            curveTo(6.25f, 14.3f, 5.65f, 15.3f, 4.75f, 16.0f)
            curveTo(4.3f, 16.35f, 4.55f, 17.1f, 5.15f, 17.1f)
            horizontalLineTo(18.85f)
            curveTo(19.45f, 17.1f, 19.7f, 16.35f, 19.25f, 16.0f)
            curveTo(18.35f, 15.3f, 17.75f, 14.3f, 17.75f, 13.2f)
            verticalLineTo(9.4f)
            curveTo(17.75f, 6.1f, 15.31f, 3.5f, 12.0f, 3.5f)
            close()
            moveTo(9.8f, 19.25f)
            curveTo(10.3f, 20.1f, 11.1f, 20.6f, 12.0f, 20.6f)
            curveTo(12.9f, 20.6f, 13.7f, 20.1f, 14.2f, 19.25f)
        }
    }

    val Gearshape: ImageVector by lazy {
        strokeIcon("IosGearshape", strokeWidth = 1.8f) {
            // Center hole
            moveTo(12.0f, 9.1f)
            arcTo(2.9f, 2.9f, 0f, true, true, 11.99f, 9.1f)
            close()
            // Smooth 8-tooth iOS gear outline
            moveTo(19.4f, 13.15f)
            lineTo(20.65f, 14.1f)
            curveTo(20.95f, 14.34f, 21.02f, 14.77f, 20.82f, 15.1f)
            lineTo(19.62f, 17.18f)
            curveTo(19.42f, 17.52f, 19.01f, 17.66f, 18.65f, 17.52f)
            lineTo(17.18f, 16.92f)
            curveTo(16.65f, 17.32f, 16.07f, 17.66f, 15.44f, 17.92f)
            lineTo(15.22f, 19.48f)
            curveTo(15.17f, 19.86f, 14.84f, 20.15f, 14.45f, 20.15f)
            horizontalLineTo(12.0f)
            horizontalLineTo(9.55f)
            curveTo(9.16f, 20.15f, 8.83f, 19.86f, 8.78f, 19.48f)
            lineTo(8.56f, 17.92f)
            curveTo(7.93f, 17.66f, 7.35f, 17.32f, 6.82f, 16.92f)
            lineTo(5.35f, 17.52f)
            curveTo(4.99f, 17.66f, 4.58f, 17.52f, 4.38f, 17.18f)
            lineTo(3.18f, 15.1f)
            curveTo(2.98f, 14.77f, 3.05f, 14.34f, 3.35f, 14.1f)
            lineTo(4.6f, 13.15f)
            curveTo(4.53f, 12.78f, 4.5f, 12.39f, 4.5f, 12.0f)
            curveTo(4.5f, 11.61f, 4.53f, 11.22f, 4.6f, 10.85f)
            lineTo(3.35f, 9.9f)
            curveTo(3.05f, 9.66f, 2.98f, 9.23f, 3.18f, 8.9f)
            lineTo(4.38f, 6.82f)
            curveTo(4.58f, 6.48f, 4.99f, 6.34f, 5.35f, 6.48f)
            lineTo(6.82f, 7.08f)
            curveTo(7.35f, 6.68f, 7.93f, 6.34f, 8.56f, 6.08f)
            lineTo(8.78f, 4.52f)
            curveTo(8.83f, 4.14f, 9.16f, 3.85f, 9.55f, 3.85f)
            horizontalLineTo(14.45f)
            curveTo(14.84f, 3.85f, 15.17f, 4.14f, 15.22f, 4.52f)
            lineTo(15.44f, 6.08f)
            curveTo(16.07f, 6.34f, 16.65f, 6.68f, 17.18f, 7.08f)
            lineTo(18.65f, 6.48f)
            curveTo(19.01f, 6.34f, 19.42f, 6.48f, 19.62f, 6.82f)
            lineTo(20.82f, 8.9f)
            curveTo(21.02f, 9.23f, 20.95f, 9.66f, 20.65f, 9.9f)
            lineTo(19.4f, 10.85f)
            curveTo(19.47f, 11.22f, 19.5f, 11.61f, 19.5f, 12.0f)
            curveTo(19.5f, 12.39f, 19.47f, 12.78f, 19.4f, 13.15f)
            close()
        }
    }

    val ArrowDownCircle: ImageVector by lazy {
        strokeIcon("IosArrowDownCircle") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(12.0f, 8.0f)
            verticalLineTo(15.5f)
            moveTo(8.75f, 12.75f)
            lineTo(12.0f, 16.0f)
            lineTo(15.25f, 12.75f)
        }
    }

    val ArrowDownCircleFill: ImageVector by lazy {
        fillIcon("IosArrowDownCircleFill") {
            moveTo(12.0f, 2.75f)
            arcTo(9.25f, 9.25f, 0f, true, true, 11.99f, 2.75f)
            close()
            moveTo(11.1f, 7.8f)
            horizontalLineTo(12.9f)
            verticalLineTo(13.1f)
            lineTo(14.95f, 11.05f)
            lineTo(16.2f, 12.3f)
            lineTo(12.0f, 16.5f)
            lineTo(7.8f, 12.3f)
            lineTo(9.05f, 11.05f)
            lineTo(11.1f, 13.1f)
            close()
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("IosClock") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(12.0f, 7.5f)
            verticalLineTo(12.25f)
            lineTo(15.25f, 14.0f)
        }
    }

    val PlayCircle: ImageVector by lazy {
        strokeIcon("IosPlayCircle") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(10.1f, 8.75f)
            lineTo(15.6f, 12.0f)
            lineTo(10.1f, 15.25f)
            close()
        }
    }

    /** SF Symbol `play.rectangle` — rounded video card frame with play glyph for Feed Playback settings. */
    val PlayRectangle: ImageVector by lazy {
        strokeIcon("IosPlayRectangle") {
            moveTo(5.25f, 5.25f)
            horizontalLineTo(18.75f)
            curveTo(20.0f, 5.25f, 21.0f, 6.25f, 21.0f, 7.5f)
            verticalLineTo(16.5f)
            curveTo(21.0f, 17.75f, 20.0f, 18.75f, 18.75f, 18.75f)
            horizontalLineTo(5.25f)
            curveTo(4.0f, 18.75f, 3.0f, 17.75f, 3.0f, 16.5f)
            verticalLineTo(7.5f)
            curveTo(3.0f, 6.25f, 4.0f, 5.25f, 5.25f, 5.25f)
            close()
            moveTo(10.25f, 9.15f)
            lineTo(15.25f, 12.0f)
            lineTo(10.25f, 14.85f)
            close()
        }
    }

    val PlayFill: ImageVector by lazy {
        fillIcon("IosPlayFill") {
            moveTo(7.5f, 5.45f)
            curveTo(7.5f, 4.65f, 8.38f, 4.16f, 9.07f, 4.58f)
            lineTo(19.15f, 10.63f)
            curveTo(19.82f, 11.03f, 19.82f, 12.0f, 19.15f, 12.4f)
            lineTo(9.07f, 18.45f)
            curveTo(8.38f, 18.87f, 7.5f, 18.38f, 7.5f, 17.58f)
            close()
        }
    }

    val PauseFill: ImageVector by lazy {
        fillIcon("IosPauseFill") {
            moveTo(7.25f, 5.5f)
            curveTo(7.25f, 4.81f, 7.81f, 4.25f, 8.5f, 4.25f)
            horizontalLineTo(9.75f)
            curveTo(10.44f, 4.25f, 11.0f, 4.81f, 11.0f, 5.5f)
            verticalLineTo(18.5f)
            curveTo(11.0f, 19.19f, 10.44f, 19.75f, 9.75f, 19.75f)
            horizontalLineTo(8.5f)
            curveTo(7.81f, 19.75f, 7.25f, 19.19f, 7.25f, 18.5f)
            close()
            moveTo(13.0f, 5.5f)
            curveTo(13.0f, 4.81f, 13.56f, 4.25f, 14.25f, 4.25f)
            horizontalLineTo(15.5f)
            curveTo(16.19f, 4.25f, 16.75f, 4.81f, 16.75f, 5.5f)
            verticalLineTo(18.5f)
            curveTo(16.75f, 19.19f, 16.19f, 19.75f, 15.5f, 19.75f)
            horizontalLineTo(14.25f)
            curveTo(13.56f, 19.75f, 13.0f, 19.19f, 13.0f, 18.5f)
            close()
        }
    }

    val SpeakerWave: ImageVector by lazy {
        strokeIcon("IosSpeakerWave") {
            moveTo(4.25f, 9.75f)
            horizontalLineTo(7.5f)
            lineTo(12.0f, 6.0f)
            verticalLineTo(18.0f)
            lineTo(7.5f, 14.25f)
            horizontalLineTo(4.25f)
            curveTo(3.7f, 14.25f, 3.25f, 13.8f, 3.25f, 13.25f)
            verticalLineTo(10.75f)
            curveTo(3.25f, 10.2f, 3.7f, 9.75f, 4.25f, 9.75f)
            close()
            moveTo(15.4f, 9.1f)
            curveTo(16.55f, 10.3f, 16.55f, 13.7f, 15.4f, 14.9f)
            moveTo(18.1f, 6.8f)
            curveTo(20.3f, 9.2f, 20.3f, 14.8f, 18.1f, 17.2f)
        }
    }

    val SpeakerSlash: ImageVector by lazy {
        strokeIcon("IosSpeakerSlash") {
            moveTo(4.25f, 9.75f)
            horizontalLineTo(7.5f)
            lineTo(12.0f, 6.0f)
            verticalLineTo(18.0f)
            lineTo(7.5f, 14.25f)
            horizontalLineTo(4.25f)
            curveTo(3.7f, 14.25f, 3.25f, 13.8f, 3.25f, 13.25f)
            verticalLineTo(10.75f)
            curveTo(3.25f, 10.2f, 3.7f, 9.75f, 4.25f, 9.75f)
            close()
            moveTo(15.5f, 9.5f)
            lineTo(20.0f, 14.5f)
            moveTo(20.0f, 9.5f)
            lineTo(15.5f, 14.5f)
        }
    }

    val SpeakerWaveFill: ImageVector by lazy {
        ImageVector.Builder(
            name = "IosSpeakerWaveFill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(4.4f, 9.2f)
                horizontalLineTo(7.65f)
                lineTo(11.95f, 5.65f)
                curveTo(12.52f, 5.18f, 13.35f, 5.58f, 13.35f, 6.32f)
                verticalLineTo(17.68f)
                curveTo(13.35f, 18.42f, 12.52f, 18.82f, 11.95f, 18.35f)
                lineTo(7.65f, 14.8f)
                horizontalLineTo(4.4f)
                curveTo(3.63f, 14.8f, 3.0f, 14.17f, 3.0f, 13.4f)
                verticalLineTo(10.6f)
                curveTo(3.0f, 9.83f, 3.63f, 9.2f, 4.4f, 9.2f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16.1f, 9.1f)
                curveTo(17.3f, 10.35f, 17.3f, 13.65f, 16.1f, 14.9f)
                moveTo(18.75f, 6.75f)
                curveTo(21.05f, 9.2f, 21.05f, 14.8f, 18.75f, 17.25f)
            }
        }.build()
    }

    val SpeakerSlashFill: ImageVector by lazy {
        ImageVector.Builder(
            name = "IosSpeakerSlashFill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(4.4f, 9.2f)
                horizontalLineTo(7.65f)
                lineTo(11.95f, 5.65f)
                curveTo(12.52f, 5.18f, 13.35f, 5.58f, 13.35f, 6.32f)
                verticalLineTo(17.68f)
                curveTo(13.35f, 18.42f, 12.52f, 18.82f, 11.95f, 18.35f)
                lineTo(7.65f, 14.8f)
                horizontalLineTo(4.4f)
                curveTo(3.63f, 14.8f, 3.0f, 14.17f, 3.0f, 13.4f)
                verticalLineTo(10.6f)
                curveTo(3.0f, 9.83f, 3.63f, 9.2f, 4.4f, 9.2f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16.0f, 9.5f)
                lineTo(20.5f, 14.5f)
                moveTo(20.5f, 9.5f)
                lineTo(16.0f, 14.5f)
            }
        }.build()
    }

    val ForwardFill: ImageVector by lazy {
        fillIcon("IosForwardFill") {
            moveTo(4.2f, 7.1f)
            curveTo(4.2f, 6.38f, 5.0f, 5.96f, 5.6f, 6.35f)
            lineTo(11.8f, 10.7f)
            verticalLineTo(7.1f)
            curveTo(11.8f, 6.38f, 12.6f, 5.96f, 13.2f, 6.35f)
            lineTo(20.1f, 11.2f)
            curveTo(20.62f, 11.56f, 20.62f, 12.44f, 20.1f, 12.8f)
            lineTo(13.2f, 17.65f)
            curveTo(12.6f, 18.04f, 11.8f, 17.62f, 11.8f, 16.9f)
            verticalLineTo(13.3f)
            lineTo(5.6f, 17.65f)
            curveTo(5.0f, 18.04f, 4.2f, 17.62f, 4.2f, 16.9f)
            close()
        }
    }

    val Ellipsis: ImageVector by lazy {
        fillIcon("IosEllipsis") {
            moveTo(5.5f, 10.4f)
            arcTo(1.6f, 1.6f, 0f, true, true, 5.49f, 10.4f)
            close()
            moveTo(12.0f, 10.4f)
            arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 10.4f)
            close()
            moveTo(18.5f, 10.4f)
            arcTo(1.6f, 1.6f, 0f, true, true, 18.49f, 10.4f)
            close()
        }
    }

    val Sparkles: ImageVector by lazy {
        strokeIcon("IosSparkles") {
            moveTo(12.0f, 3.25f)
            curveTo(12.5f, 7.4f, 14.6f, 9.5f, 18.75f, 10.0f)
            curveTo(14.6f, 10.5f, 12.5f, 12.6f, 12.0f, 16.75f)
            curveTo(11.5f, 12.6f, 9.4f, 10.5f, 5.25f, 10.0f)
            curveTo(9.4f, 9.5f, 11.5f, 7.4f, 12.0f, 3.25f)
            close()
            moveTo(18.25f, 15.25f)
            curveTo(18.5f, 16.8f, 19.2f, 17.5f, 20.75f, 17.75f)
            curveTo(19.2f, 18.0f, 18.5f, 18.7f, 18.25f, 20.25f)
            curveTo(18.0f, 18.7f, 17.3f, 18.0f, 15.75f, 17.75f)
            curveTo(17.3f, 17.5f, 18.0f, 16.8f, 18.25f, 15.25f)
            close()
        }
    }

    val NoSign: ImageVector by lazy {
        strokeIcon("IosNoSign") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(5.85f, 5.85f)
            lineTo(18.15f, 18.15f)
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("IosGlobe") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(3.5f, 12.0f)
            horizontalLineTo(20.5f)
            moveTo(12.0f, 3.25f)
            curveTo(14.6f, 5.8f, 15.8f, 8.8f, 15.8f, 12.0f)
            curveTo(15.8f, 15.2f, 14.6f, 18.2f, 12.0f, 20.75f)
            curveTo(9.4f, 18.2f, 8.2f, 15.2f, 8.2f, 12.0f)
            curveTo(8.2f, 8.8f, 9.4f, 5.8f, 12.0f, 3.25f)
            close()
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("IosSliders") {
            moveTo(4.0f, 7.0f)
            horizontalLineTo(8.0f)
            moveTo(12.5f, 7.0f)
            horizontalLineTo(20.0f)
            moveTo(10.25f, 4.75f)
            arcTo(2.25f, 2.25f, 0f, true, true, 10.24f, 4.75f)
            close()
            moveTo(4.0f, 17.0f)
            horizontalLineTo(12.0f)
            moveTo(16.5f, 17.0f)
            horizontalLineTo(20.0f)
            moveTo(14.25f, 14.75f)
            arcTo(2.25f, 2.25f, 0f, true, true, 14.24f, 14.75f)
            close()
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("IosTrash") {
            moveTo(4.5f, 6.5f)
            horizontalLineTo(19.5f)
            moveTo(9.0f, 6.5f)
            verticalLineTo(4.75f)
            curveTo(9.0f, 4.06f, 9.56f, 3.5f, 10.25f, 3.5f)
            horizontalLineTo(13.75f)
            curveTo(14.44f, 3.5f, 15.0f, 4.06f, 15.0f, 4.75f)
            verticalLineTo(6.5f)
            moveTo(6.5f, 6.5f)
            lineTo(7.4f, 18.6f)
            curveTo(7.48f, 19.67f, 8.37f, 20.5f, 9.44f, 20.5f)
            horizontalLineTo(14.56f)
            curveTo(15.63f, 20.5f, 16.52f, 19.67f, 16.6f, 18.6f)
            lineTo(17.5f, 6.5f)
            moveTo(10.25f, 10.5f)
            verticalLineTo(16.5f)
            moveTo(13.75f, 10.5f)
            verticalLineTo(16.5f)
        }
    }

    val InfoCircle: ImageVector by lazy {
        strokeIcon("IosInfoCircle") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(12.0f, 11.0f)
            verticalLineTo(16.25f)
            moveTo(12.0f, 7.75f)
            horizontalLineTo(12.01f)
        }
    }

    val ArrowClockwise: ImageVector by lazy {
        strokeIcon("IosArrowClockwise") {
            moveTo(19.25f, 12.0f)
            arcTo(7.25f, 7.25f, 0f, true, true, 16.8f, 6.55f)
            moveTo(17.5f, 3.75f)
            verticalLineTo(7.25f)
            horizontalLineTo(14.0f)
        }
    }

    val Mail: ImageVector by lazy {
        strokeIcon("IosMail") {
            moveTo(4.75f, 5.75f)
            horizontalLineTo(19.25f)
            curveTo(20.22f, 5.75f, 21.0f, 6.53f, 21.0f, 7.5f)
            verticalLineTo(16.5f)
            curveTo(21.0f, 17.47f, 20.22f, 18.25f, 19.25f, 18.25f)
            horizontalLineTo(4.75f)
            curveTo(3.78f, 18.25f, 3.0f, 17.47f, 3.0f, 16.5f)
            verticalLineTo(7.5f)
            curveTo(3.0f, 6.53f, 3.78f, 5.75f, 4.75f, 5.75f)
            close()
            moveTo(4.0f, 7.25f)
            lineTo(12.0f, 12.75f)
            lineTo(20.0f, 7.25f)
        }
    }

    val Heart: ImageVector by lazy {
        strokeIcon("IosHeart") {
            moveTo(12.0f, 19.75f)
            curveTo(12.0f, 19.75f, 4.0f, 14.9f, 4.0f, 9.25f)
            curveTo(4.0f, 6.5f, 6.1f, 4.5f, 8.6f, 4.5f)
            curveTo(10.15f, 4.5f, 11.45f, 5.3f, 12.0f, 6.5f)
            curveTo(12.55f, 5.3f, 13.85f, 4.5f, 15.4f, 4.5f)
            curveTo(17.9f, 4.5f, 20.0f, 6.5f, 20.0f, 9.25f)
            curveTo(20.0f, 14.9f, 12.0f, 19.75f, 12.0f, 19.75f)
            close()
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("IosPlus", strokeWidth = 2.1f) {
            moveTo(12.0f, 5.0f)
            verticalLineTo(19.0f)
            moveTo(5.0f, 12.0f)
            horizontalLineTo(19.0f)
        }
    }

    val Xmark: ImageVector by lazy {
        strokeIcon("IosXmark", strokeWidth = 2.0f) {
            moveTo(6.25f, 6.25f)
            lineTo(17.75f, 17.75f)
            moveTo(17.75f, 6.25f)
            lineTo(6.25f, 17.75f)
        }
    }

    val Checkmark: ImageVector by lazy {
        strokeIcon("IosCheckmark", strokeWidth = 2.2f) {
            moveTo(5.25f, 12.5f)
            lineTo(9.75f, 17.0f)
            lineTo(18.75f, 7.25f)
        }
    }

    val CheckmarkCircleFill: ImageVector by lazy {
        fillIcon("IosCheckmarkCircleFill") {
            // Solid outer circle (SF Symbol: checkmark.circle.fill)
            moveTo(12.0f, 2.75f)
            arcTo(9.25f, 9.25f, 0f, true, true, 11.99f, 2.75f)
            close()
            // Bold rounded checkmark cutout (EvenOdd)
            moveTo(16.65f, 8.65f)
            curveTo(17.05f, 9.03f, 17.07f, 9.66f, 16.69f, 10.06f)
            lineTo(11.15f, 15.88f)
            curveTo(10.76f, 16.29f, 10.11f, 16.3f, 9.71f, 15.9f)
            lineTo(7.32f, 13.52f)
            curveTo(6.93f, 13.13f, 6.93f, 12.5f, 7.32f, 12.11f)
            curveTo(7.71f, 11.72f, 8.34f, 11.72f, 8.73f, 12.11f)
            lineTo(10.4f, 13.78f)
            lineTo(15.24f, 8.69f)
            curveTo(15.62f, 8.29f, 16.25f, 8.27f, 16.65f, 8.65f)
            close()
        }
    }

    val ListBullet: ImageVector by lazy {
        strokeIcon("IosListBullet") {
            moveTo(8.5f, 6.5f)
            horizontalLineTo(19.5f)
            moveTo(8.5f, 12.0f)
            horizontalLineTo(19.5f)
            moveTo(8.5f, 17.5f)
            horizontalLineTo(19.5f)
            moveTo(4.75f, 6.5f)
            horizontalLineTo(4.76f)
            moveTo(4.75f, 12.0f)
            horizontalLineTo(4.76f)
            moveTo(4.75f, 17.5f)
            horizontalLineTo(4.76f)
        }
    }

    val Hourglass: ImageVector by lazy {
        strokeIcon("IosHourglass") {
            moveTo(6.5f, 3.75f)
            horizontalLineTo(17.5f)
            moveTo(6.5f, 20.25f)
            horizontalLineTo(17.5f)
            moveTo(7.5f, 3.75f)
            verticalLineTo(6.8f)
            curveTo(7.5f, 9.2f, 10.8f, 11.2f, 12.0f, 12.0f)
            curveTo(13.2f, 11.2f, 16.5f, 9.2f, 16.5f, 6.8f)
            verticalLineTo(3.75f)
            moveTo(7.5f, 20.25f)
            verticalLineTo(17.2f)
            curveTo(7.5f, 14.8f, 10.8f, 12.8f, 12.0f, 12.0f)
            curveTo(13.2f, 12.8f, 16.5f, 14.8f, 16.5f, 17.2f)
            verticalLineTo(20.25f)
        }
    }

    val Compass: ImageVector by lazy {
        strokeIcon("IosCompass") {
            moveTo(12.0f, 3.25f)
            arcTo(8.75f, 8.75f, 0f, true, true, 11.99f, 3.25f)
            close()
            moveTo(15.5f, 8.5f)
            lineTo(13.6f, 13.6f)
            lineTo(8.5f, 15.5f)
            lineTo(10.4f, 10.4f)
            close()
        }
    }

    val CompassFill: ImageVector by lazy {
        fillIcon("IosCompassFill") {
            moveTo(12.0f, 2.75f)
            arcTo(9.25f, 9.25f, 0f, true, true, 11.99f, 2.75f)
            close()
            moveTo(15.8f, 8.2f)
            lineTo(13.75f, 13.75f)
            lineTo(8.2f, 15.8f)
            lineTo(10.25f, 10.25f)
            close()
        }
    }

    val MusicNote: ImageVector by lazy {
        strokeIcon("IosMusicNote") {
            moveTo(9.5f, 17.25f)
            verticalLineTo(6.25f)
            lineTo(19.0f, 4.5f)
            verticalLineTo(15.5f)
            moveTo(9.5f, 17.25f)
            arcTo(2.25f, 2.25f, 0f, true, true, 5.0f, 17.25f)
            arcTo(2.25f, 2.25f, 0f, true, true, 9.5f, 17.25f)
            moveTo(19.0f, 15.5f)
            arcTo(2.25f, 2.25f, 0f, true, true, 14.5f, 15.5f)
            arcTo(2.25f, 2.25f, 0f, true, true, 19.0f, 15.5f)
        }
    }

    val MusicNoteFill: ImageVector by lazy {
        fillIcon("IosMusicNoteFill") {
            moveTo(9.8f, 4.9f)
            lineTo(18.65f, 3.25f)
            curveTo(19.45f, 3.1f, 20.2f, 3.72f, 20.2f, 4.53f)
            verticalLineTo(15.6f)
            curveTo(20.2f, 17.35f, 18.75f, 18.75f, 16.9f, 18.75f)
            curveTo(15.05f, 18.75f, 13.6f, 17.45f, 13.6f, 15.8f)
            curveTo(13.6f, 14.15f, 15.05f, 12.85f, 16.9f, 12.85f)
            curveTo(17.35f, 12.85f, 17.78f, 12.93f, 18.15f, 13.08f)
            verticalLineTo(7.45f)
            lineTo(10.65f, 8.85f)
            verticalLineTo(17.6f)
            curveTo(10.65f, 19.35f, 9.2f, 20.75f, 7.35f, 20.75f)
            curveTo(5.5f, 20.75f, 4.05f, 19.45f, 4.05f, 17.8f)
            curveTo(4.05f, 16.15f, 5.5f, 14.85f, 7.35f, 14.85f)
            curveTo(7.8f, 14.85f, 8.23f, 14.93f, 8.6f, 15.08f)
            verticalLineTo(6.2f)
            curveTo(8.6f, 5.56f, 9.15f, 5.02f, 9.8f, 4.9f)
            close()
        }
    }

    val HighQuality: ImageVector by lazy {
        strokeIcon("IosHighQuality") {
            moveTo(5.0f, 5.25f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 5.25f, 21.0f, 6.15f, 21.0f, 7.25f)
            verticalLineTo(16.75f)
            curveTo(21.0f, 17.85f, 20.1f, 18.75f, 19.0f, 18.75f)
            horizontalLineTo(5.0f)
            curveTo(3.9f, 18.75f, 3.0f, 17.85f, 3.0f, 16.75f)
            verticalLineTo(7.25f)
            curveTo(3.0f, 6.15f, 3.9f, 5.25f, 5.0f, 5.25f)
            close()
            // H
            moveTo(7.25f, 9.25f)
            verticalLineTo(14.75f)
            moveTo(10.75f, 9.25f)
            verticalLineTo(14.75f)
            moveTo(7.25f, 12.0f)
            horizontalLineTo(10.75f)
            // D
            moveTo(13.75f, 9.25f)
            verticalLineTo(14.75f)
            horizontalLineTo(15.2f)
            curveTo(16.75f, 14.75f, 17.5f, 13.65f, 17.5f, 12.0f)
            curveTo(17.5f, 10.35f, 16.75f, 9.25f, 15.2f, 9.25f)
            close()
        }
    }

    val ShareIos: ImageVector by lazy {
        strokeIcon("IosShare") {
            moveTo(12.0f, 15.0f)
            verticalLineTo(4.0f)
            moveTo(8.5f, 7.5f)
            lineTo(12.0f, 4.0f)
            lineTo(15.5f, 7.5f)
            moveTo(6.25f, 11.25f)
            horizontalLineTo(5.25f)
            curveTo(4.42f, 11.25f, 3.75f, 11.92f, 3.75f, 12.75f)
            verticalLineTo(18.5f)
            curveTo(3.75f, 19.33f, 4.42f, 20.0f, 5.25f, 20.0f)
            horizontalLineTo(18.75f)
            curveTo(19.58f, 20.0f, 20.25f, 19.33f, 20.25f, 18.5f)
            verticalLineTo(12.75f)
            curveTo(20.25f, 11.92f, 19.58f, 11.25f, 18.75f, 11.25f)
            horizontalLineTo(17.75f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("IosChevronDown", strokeWidth = 2.1f) {
            moveTo(5.5f, 8.75f)
            lineTo(12.0f, 15.25f)
            lineTo(18.5f, 8.75f)
        }
    }

    val ClockFill: ImageVector by lazy {
        fillIcon("IosClockFill") {
            moveTo(12.0f, 2.75f)
            arcTo(9.25f, 9.25f, 0f, true, true, 11.99f, 2.75f)
            close()
            moveTo(11.1f, 7.1f)
            horizontalLineTo(12.9f)
            verticalLineTo(11.6f)
            lineTo(15.85f, 13.3f)
            lineTo(14.95f, 14.85f)
            lineTo(11.1f, 12.65f)
            close()
        }
    }

    val Bookmark: ImageVector by lazy {
        strokeIcon("IosBookmark") {
            moveTo(6.5f, 4.75f)
            curveTo(6.5f, 3.92f, 7.17f, 3.25f, 8.0f, 3.25f)
            horizontalLineTo(16.0f)
            curveTo(16.83f, 3.25f, 17.5f, 3.92f, 17.5f, 4.75f)
            verticalLineTo(20.25f)
            lineTo(12.0f, 16.5f)
            lineTo(6.5f, 20.25f)
            close()
        }
    }

    val BookmarkFill: ImageVector by lazy {
        fillIcon("IosBookmarkFill") {
            moveTo(6.25f, 4.75f)
            curveTo(6.25f, 3.78f, 7.03f, 3.0f, 8.0f, 3.0f)
            horizontalLineTo(16.0f)
            curveTo(16.97f, 3.0f, 17.75f, 3.78f, 17.75f, 4.75f)
            verticalLineTo(20.3f)
            curveTo(17.75f, 20.92f, 17.05f, 21.28f, 16.54f, 20.93f)
            lineTo(12.0f, 17.8f)
            lineTo(7.46f, 20.93f)
            curveTo(6.95f, 21.28f, 6.25f, 20.92f, 6.25f, 20.3f)
            close()
        }
    }

    val HandThumbsUp: ImageVector by lazy {
        strokeIcon("IosHandThumbsUp") {
            moveTo(7.5f, 10.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(4.75f)
            curveTo(4.06f, 19.5f, 3.5f, 18.94f, 3.5f, 18.25f)
            verticalLineTo(11.75f)
            curveTo(3.5f, 11.06f, 4.06f, 10.5f, 4.75f, 10.5f)
            horizontalLineTo(7.5f)
            close()
            moveTo(7.5f, 10.5f)
            lineTo(11.2f, 4.4f)
            curveTo(11.65f, 3.68f, 12.7f, 3.65f, 13.2f, 4.35f)
            curveTo(13.55f, 4.85f, 13.65f, 5.55f, 13.45f, 6.25f)
            lineTo(12.65f, 9.25f)
            horizontalLineTo(18.1f)
            curveTo(19.55f, 9.25f, 20.6f, 10.6f, 20.28f, 12.0f)
            lineTo(19.0f, 17.6f)
            curveTo(18.75f, 18.72f, 17.75f, 19.5f, 16.6f, 19.5f)
            horizontalLineTo(7.5f)
        }
    }

    val HandThumbsDown: ImageVector by lazy {
        strokeIcon("IosHandThumbsDown") {
            moveTo(16.5f, 13.5f)
            verticalLineTo(4.5f)
            horizontalLineTo(19.25f)
            curveTo(19.94f, 4.5f, 20.5f, 5.06f, 20.5f, 5.75f)
            verticalLineTo(12.25f)
            curveTo(20.5f, 12.94f, 19.94f, 13.5f, 19.25f, 13.5f)
            horizontalLineTo(16.5f)
            close()
            moveTo(16.5f, 13.5f)
            lineTo(12.8f, 19.6f)
            curveTo(12.35f, 20.32f, 11.3f, 20.35f, 10.8f, 19.65f)
            curveTo(10.45f, 19.15f, 10.35f, 18.45f, 10.55f, 17.75f)
            lineTo(11.35f, 14.75f)
            horizontalLineTo(5.9f)
            curveTo(4.45f, 14.75f, 3.4f, 13.4f, 3.72f, 12.0f)
            lineTo(5.0f, 6.4f)
            curveTo(5.25f, 5.28f, 6.25f, 4.5f, 7.4f, 4.5f)
            horizontalLineTo(16.5f)
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("IosLock") {
            moveTo(7.75f, 10.25f)
            verticalLineTo(7.5f)
            curveTo(7.75f, 5.15f, 9.65f, 3.25f, 12.0f, 3.25f)
            curveTo(14.35f, 3.25f, 16.25f, 5.15f, 16.25f, 7.5f)
            verticalLineTo(10.25f)
            moveTo(6.25f, 10.25f)
            horizontalLineTo(17.75f)
            curveTo(18.72f, 10.25f, 19.5f, 11.03f, 19.5f, 12.0f)
            verticalLineTo(18.5f)
            curveTo(19.5f, 19.47f, 18.72f, 20.25f, 17.75f, 20.25f)
            horizontalLineTo(6.25f)
            curveTo(5.28f, 20.25f, 4.5f, 19.47f, 4.5f, 18.5f)
            verticalLineTo(12.0f)
            curveTo(4.5f, 11.03f, 5.28f, 10.25f, 6.25f, 10.25f)
            close()
            moveTo(12.0f, 14.25f)
            verticalLineTo(16.5f)
        }
    }

    val CaptionsBubble: ImageVector by lazy {
        strokeIcon("IosCaptionsBubble") {
            moveTo(5.0f, 5.25f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 5.25f, 21.0f, 6.15f, 21.0f, 7.25f)
            verticalLineTo(16.75f)
            curveTo(21.0f, 17.85f, 20.1f, 18.75f, 19.0f, 18.75f)
            horizontalLineTo(5.0f)
            curveTo(3.9f, 18.75f, 3.0f, 17.85f, 3.0f, 16.75f)
            verticalLineTo(7.25f)
            curveTo(3.0f, 6.15f, 3.9f, 5.25f, 5.0f, 5.25f)
            close()
            // Left C
            moveTo(10.5f, 10.0f)
            curveTo(9.9f, 9.4f, 8.7f, 9.4f, 8.0f, 10.1f)
            curveTo(7.2f, 10.9f, 7.2f, 13.1f, 8.0f, 13.9f)
            curveTo(8.7f, 14.6f, 9.9f, 14.6f, 10.5f, 14.0f)
            // Right C
            moveTo(16.5f, 10.0f)
            curveTo(15.9f, 9.4f, 14.7f, 9.4f, 14.0f, 10.1f)
            curveTo(13.2f, 10.9f, 13.2f, 13.1f, 14.0f, 13.9f)
            curveTo(14.7f, 14.6f, 15.9f, 14.6f, 16.5f, 14.0f)
        }
    }

    val CaptionsBubbleFill: ImageVector by lazy {
        ImageVector.Builder(
            name = "IosCaptionsBubbleFill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(5.0f, 4.75f)
                horizontalLineTo(19.0f)
                curveTo(20.38f, 4.75f, 21.5f, 5.87f, 21.5f, 7.25f)
                verticalLineTo(16.75f)
                curveTo(21.5f, 18.13f, 20.38f, 19.25f, 19.0f, 19.25f)
                horizontalLineTo(5.0f)
                curveTo(3.62f, 19.25f, 2.5f, 18.13f, 2.5f, 16.75f)
                verticalLineTo(7.25f)
                curveTo(2.5f, 5.87f, 3.62f, 4.75f, 5.0f, 4.75f)
                close()
                // Cutout subtitle bars
                moveTo(6.25f, 10.25f)
                horizontalLineTo(11.25f)
                verticalLineTo(12.0f)
                horizontalLineTo(6.25f)
                close()
                moveTo(12.75f, 10.25f)
                horizontalLineTo(17.75f)
                verticalLineTo(12.0f)
                horizontalLineTo(12.75f)
                close()
                moveTo(6.25f, 13.75f)
                horizontalLineTo(14.25f)
                verticalLineTo(15.5f)
                horizontalLineTo(6.25f)
                close()
                moveTo(15.75f, 13.75f)
                horizontalLineTo(17.75f)
                verticalLineTo(15.5f)
                horizontalLineTo(15.75f)
                close()
            }
        }.build()
    }

    val Gauge: ImageVector by lazy {
        strokeIcon("IosGauge") {
            moveTo(4.75f, 16.75f)
            arcTo(8.5f, 8.5f, 0f, true, true, 19.25f, 16.75f)
            moveTo(12.0f, 14.5f)
            lineTo(15.75f, 9.75f)
            moveTo(12.0f, 13.25f)
            arcTo(1.25f, 1.25f, 0f, true, true, 11.99f, 13.25f)
            close()
        }
    }

    val Waveform: ImageVector by lazy {
        strokeIcon("IosWaveform", strokeWidth = 2.0f) {
            moveTo(4.0f, 10.0f)
            verticalLineTo(14.0f)
            moveTo(8.0f, 6.75f)
            verticalLineTo(17.25f)
            moveTo(12.0f, 4.0f)
            verticalLineTo(20.0f)
            moveTo(16.0f, 7.5f)
            verticalLineTo(16.5f)
            moveTo(20.0f, 10.0f)
            verticalLineTo(14.0f)
        }
    }

    val Repeat: ImageVector by lazy {
        strokeIcon("IosRepeat") {
            moveTo(16.5f, 4.75f)
            lineTo(19.25f, 7.5f)
            lineTo(16.5f, 10.25f)
            moveTo(4.75f, 11.0f)
            verticalLineTo(9.5f)
            curveTo(4.75f, 8.4f, 5.65f, 7.5f, 6.75f, 7.5f)
            horizontalLineTo(19.0f)
            moveTo(7.5f, 19.25f)
            lineTo(4.75f, 16.5f)
            lineTo(7.5f, 13.75f)
            moveTo(19.25f, 13.0f)
            verticalLineTo(14.5f)
            curveTo(19.25f, 15.6f, 18.35f, 16.5f, 17.25f, 16.5f)
            horizontalLineTo(5.0f)
        }
    }

    val Pip: ImageVector by lazy {
        strokeIcon("IosPip") {
            moveTo(5.0f, 5.25f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 5.25f, 21.0f, 6.15f, 21.0f, 7.25f)
            verticalLineTo(16.75f)
            curveTo(21.0f, 17.85f, 20.1f, 18.75f, 19.0f, 18.75f)
            horizontalLineTo(5.0f)
            curveTo(3.9f, 18.75f, 3.0f, 17.85f, 3.0f, 16.75f)
            verticalLineTo(7.25f)
            curveTo(3.0f, 6.15f, 3.9f, 5.25f, 5.0f, 5.25f)
            close()
            moveTo(12.25f, 11.75f)
            horizontalLineTo(18.0f)
            verticalLineTo(15.75f)
            horizontalLineTo(12.25f)
            close()
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("IosMoon") {
            moveTo(19.2f, 14.3f)
            arcTo(7.7f, 7.7f, 0f, true, true, 9.7f, 4.8f)
            arcTo(6.1f, 6.1f, 0f, false, false, 19.2f, 14.3f)
            close()
        }
    }

    val ForwardEndFill: ImageVector by lazy {
        fillIcon("IosForwardEndFill") {
            moveTo(5.0f, 6.45f)
            curveTo(5.0f, 5.68f, 5.85f, 5.22f, 6.5f, 5.65f)
            lineTo(15.3f, 11.2f)
            curveTo(15.88f, 11.57f, 15.88f, 12.43f, 15.3f, 12.8f)
            lineTo(6.5f, 18.35f)
            curveTo(5.85f, 18.78f, 5.0f, 18.32f, 5.0f, 17.55f)
            close()
            moveTo(17.2f, 5.75f)
            horizontalLineTo(18.5f)
            curveTo(19.05f, 5.75f, 19.5f, 6.2f, 19.5f, 6.75f)
            verticalLineTo(17.25f)
            curveTo(19.5f, 17.8f, 19.05f, 18.25f, 18.5f, 18.25f)
            horizontalLineTo(17.2f)
            curveTo(16.65f, 18.25f, 16.2f, 17.8f, 16.2f, 17.25f)
            verticalLineTo(6.75f)
            curveTo(16.2f, 6.2f, 16.65f, 5.75f, 17.2f, 5.75f)
            close()
        }
    }

    val BackwardEndFill: ImageVector by lazy {
        fillIcon("IosBackwardEndFill") {
            moveTo(19.0f, 6.45f)
            curveTo(19.0f, 5.68f, 18.15f, 5.22f, 17.5f, 5.65f)
            lineTo(8.7f, 11.2f)
            curveTo(8.12f, 11.57f, 8.12f, 12.43f, 8.7f, 12.8f)
            lineTo(17.5f, 18.35f)
            curveTo(18.15f, 18.78f, 19.0f, 18.32f, 19.0f, 17.55f)
            close()
            moveTo(5.5f, 5.75f)
            horizontalLineTo(6.8f)
            curveTo(7.35f, 5.75f, 7.8f, 6.2f, 7.8f, 6.75f)
            verticalLineTo(17.25f)
            curveTo(7.8f, 17.8f, 7.35f, 18.25f, 6.8f, 18.25f)
            horizontalLineTo(5.5f)
            curveTo(4.95f, 18.25f, 4.5f, 17.8f, 4.5f, 17.25f)
            verticalLineTo(6.75f)
            curveTo(4.5f, 6.2f, 4.95f, 5.75f, 5.5f, 5.75f)
            close()
        }
    }

    val ArrowCounterClockwise: ImageVector by lazy {
        strokeIcon("IosArrowCounterClockwise", strokeWidth = 2.0f) {
            moveTo(4.75f, 12.0f)
            arcTo(7.25f, 7.25f, 0f, true, false, 7.2f, 6.55f)
            moveTo(6.5f, 3.75f)
            verticalLineTo(7.25f)
            horizontalLineTo(10.0f)
        }
    }

    val ExpandFullscreen: ImageVector by lazy {
        strokeIcon("IosExpandFullscreen", strokeWidth = 2.0f) {
            moveTo(14.5f, 4.75f)
            horizontalLineTo(19.25f)
            verticalLineTo(9.5f)
            moveTo(19.0f, 5.0f)
            lineTo(13.75f, 10.25f)
            moveTo(9.5f, 19.25f)
            horizontalLineTo(4.75f)
            verticalLineTo(14.5f)
            moveTo(5.0f, 19.0f)
            lineTo(10.25f, 13.75f)
        }
    }

    val CollapseFullscreen: ImageVector by lazy {
        strokeIcon("IosCollapseFullscreen", strokeWidth = 2.0f) {
            moveTo(19.25f, 9.5f)
            horizontalLineTo(14.5f)
            verticalLineTo(4.75f)
            moveTo(19.25f, 4.75f)
            lineTo(14.5f, 9.5f)
            moveTo(4.75f, 14.5f)
            horizontalLineTo(9.5f)
            verticalLineTo(19.25f)
            moveTo(4.75f, 19.25f)
            lineTo(9.5f, 14.5f)
        }
    }

    val ChatBubble: ImageVector by lazy {
        strokeIcon("IosChatBubble") {
            moveTo(5.75f, 5.0f)
            horizontalLineTo(18.25f)
            curveTo(19.63f, 5.0f, 20.75f, 6.12f, 20.75f, 7.5f)
            verticalLineTo(14.75f)
            curveTo(20.75f, 16.13f, 19.63f, 17.25f, 18.25f, 17.25f)
            horizontalLineTo(9.75f)
            lineTo(5.25f, 20.25f)
            verticalLineTo(17.25f)
            curveTo(4.15f, 17.0f, 3.25f, 15.98f, 3.25f, 14.75f)
            verticalLineTo(7.5f)
            curveTo(3.25f, 6.12f, 4.37f, 5.0f, 5.75f, 5.0f)
            close()
        }
    }

    val Shuffle: ImageVector by lazy {
        strokeIcon("IosShuffle", strokeWidth = 1.95f) {
            moveTo(16.75f, 5.0f)
            lineTo(19.5f, 7.75f)
            lineTo(16.75f, 10.5f)
            moveTo(16.75f, 13.5f)
            lineTo(19.5f, 16.25f)
            lineTo(16.75f, 19.0f)
            moveTo(4.5f, 7.75f)
            horizontalLineTo(7.5f)
            curveTo(9.3f, 7.75f, 10.5f, 9.0f, 11.75f, 12.0f)
            curveTo(13.0f, 15.0f, 14.2f, 16.25f, 16.0f, 16.25f)
            horizontalLineTo(19.25f)
            moveTo(4.5f, 16.25f)
            horizontalLineTo(7.5f)
            curveTo(9.3f, 16.25f, 10.5f, 15.0f, 11.75f, 12.0f)
            curveTo(13.0f, 9.0f, 14.2f, 7.75f, 16.0f, 7.75f)
            horizontalLineTo(19.25f)
        }
    }

    val Pencil: ImageVector by lazy {
        strokeIcon("IosPencil") {
            moveTo(15.25f, 4.75f)
            lineTo(19.25f, 8.75f)
            lineTo(8.75f, 19.25f)
            horizontalLineTo(4.75f)
            verticalLineTo(15.25f)
            close()
        }
    }

    val SortLines: ImageVector by lazy {
        strokeIcon("IosSortLines", strokeWidth = 1.95f) {
            moveTo(4.5f, 7.0f)
            horizontalLineTo(19.5f)
            moveTo(7.0f, 12.0f)
            horizontalLineTo(17.0f)
            moveTo(10.0f, 17.0f)
            horizontalLineTo(14.0f)
        }
    }

    val PlaylistPlay: ImageVector by lazy {
        strokeIcon("IosPlaylistPlay") {
            moveTo(4.5f, 7.0f)
            horizontalLineTo(15.5f)
            moveTo(4.5f, 12.0f)
            horizontalLineTo(15.5f)
            moveTo(4.5f, 17.0f)
            horizontalLineTo(11.0f)
            moveTo(14.5f, 14.5f)
            lineTo(19.5f, 17.25f)
            lineTo(14.5f, 20.0f)
            close()
        }
    }

    val Grid: ImageVector by lazy {
        strokeIcon("IosGrid") {
            moveTo(4.25f, 4.25f)
            horizontalLineTo(10.25f)
            verticalLineTo(10.25f)
            horizontalLineTo(4.25f)
            close()
            moveTo(13.75f, 4.25f)
            horizontalLineTo(19.75f)
            verticalLineTo(10.25f)
            horizontalLineTo(13.75f)
            close()
            moveTo(4.25f, 13.75f)
            horizontalLineTo(10.25f)
            verticalLineTo(19.75f)
            horizontalLineTo(4.25f)
            close()
            moveTo(13.75f, 13.75f)
            horizontalLineTo(19.75f)
            verticalLineTo(19.75f)
            horizontalLineTo(13.75f)
            close()
        }
    }

    val ListRows: ImageVector by lazy {
        strokeIcon("IosListRows") {
            moveTo(4.5f, 6.25f)
            horizontalLineTo(19.5f)
            moveTo(4.5f, 12.0f)
            horizontalLineTo(19.5f)
            moveTo(4.5f, 17.75f)
            horizontalLineTo(19.5f)
        }
    }

    /** Clean code brackets for open-source links. */
    val Code: ImageVector by lazy {
        strokeIcon("IosCode") {
            moveTo(8.75f, 7.5f)
            lineTo(4.25f, 12.0f)
            lineTo(8.75f, 16.5f)
            moveTo(15.25f, 7.5f)
            lineTo(19.75f, 12.0f)
            lineTo(15.25f, 16.5f)
            moveTo(13.5f, 5.25f)
            lineTo(10.5f, 18.75f)
        }
    }

    /** Rounded chain link for copying and sharing URLs. */
    val Link: ImageVector by lazy {
        strokeIcon("IosLink") {
            moveTo(9.5f, 14.5f)
            lineTo(14.5f, 9.5f)
            moveTo(11.0f, 7.0f)
            lineTo(12.75f, 5.25f)
            curveTo(14.55f, 3.45f, 17.45f, 3.45f, 19.25f, 5.25f)
            curveTo(21.05f, 7.05f, 21.05f, 9.95f, 19.25f, 11.75f)
            lineTo(17.5f, 13.5f)
            moveTo(13.0f, 17.0f)
            lineTo(11.25f, 18.75f)
            curveTo(9.45f, 20.55f, 6.55f, 20.55f, 4.75f, 18.75f)
            curveTo(2.95f, 16.95f, 2.95f, 14.05f, 4.75f, 12.25f)
            lineTo(6.5f, 10.5f)
        }
    }
}
