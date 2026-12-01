package com.fedoratube.org.ui.screens.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.data.update.NoteSpan
import com.fedoratube.org.data.update.NoteText
import com.fedoratube.org.data.update.ReleaseNotes

private val BadgePadding = 10.dp
private val BadgeVerticalPadding = 6.dp
private val BadgeSpacing = 6.dp
private val BadgeIconSize = 16.dp
private val OrderedPrefixPattern = Regex("""^(\d+\.)\s+(.*)$""")

/**
 * Renders release notes inside one faithful GitHub-styled release card: bold emoji/markdown
 * section headings, clean numbered lists with hanging indent, bullets, bold, italic, and links.
 */
internal fun LazyListScope.releaseNotes(notes: ReleaseNotes) {
    if (notes.intro.isEmpty() && notes.sections.isEmpty()) return

    item(key = "github_release_notes") {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                notes.intro.forEach { line ->
                    ReleaseNoteLine(note = line)
                }

                notes.sections.forEachIndexed { sectionIndex, section ->
                    if (sectionIndex > 0 || notes.intro.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Text(
                        text = section.title,
                        style =
                            MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp,
                            ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        section.items.forEach { item ->
                            ReleaseNoteLine(note = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteLine(
    note: NoteText,
    modifier: Modifier = Modifier,
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val textStyle =
        MaterialTheme.typography.bodyMedium.copy(
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
        )

    if (note.isBullet) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = "•",
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(18.dp).padding(start = 4.dp),
            )
            Text(
                text = note.toAnnotated(linkColor, codeBackground),
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                modifier = Modifier.weight(1f),
            )
        }
        return
    }

    val rawAnnotated = note.toAnnotated(linkColor, codeBackground)
    val orderedMatch = OrderedPrefixPattern.find(rawAnnotated.text)
    if (orderedMatch != null) {
        val numberEnd = orderedMatch.groups[1]!!.range.last + 1
        val isItalicMarker =
            rawAnnotated.spanStyles.any {
                it.item.fontStyle == FontStyle.Italic && it.start <= 0 && it.end >= numberEnd
            }
        val markerText = orderedMatch.groupValues[1]
        val contentStart = orderedMatch.groups[2]!!.range.first
        val contentAnnotated = rawAnnotated.subSequence(contentStart, rawAnnotated.length)

        Row(
            modifier = modifier.fillMaxWidth().padding(start = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = markerText,
                style = textStyle,
                fontStyle = if (isItalicMarker) FontStyle.Italic else FontStyle.Normal,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                modifier = Modifier.width(24.dp),
            )
            Text(
                text = contentAnnotated,
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                modifier = Modifier.weight(1f),
            )
        }
        return
    }

    Text(
        text = rawAnnotated,
        style = textStyle,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
        modifier = modifier.fillMaxWidth(),
    )
}

private fun NoteText.toAnnotated(
    linkColor: Color,
    codeBackground: Color,
): AnnotatedString =
    buildAnnotatedString {
        spans.forEach { span ->
            when (span) {
                is NoteSpan.Plain -> {
                    append(span.text)
                }

                is NoteSpan.Strong -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(span.text) }
                }

                is NoteSpan.Italic -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(span.text) }
                }

                is NoteSpan.Code -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBackground,
                        ),
                    ) { append(" ${span.text} ") }
                }

                is NoteSpan.Link -> {
                    val style = TextLinkStyles(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium))
                    withLink(LinkAnnotation.Url(span.url, style)) { append(span.text) }
                }
            }
        }
    }

/** A small fact about the release: the version change, the download size, the date. */
@Composable
internal fun ReleaseFact(
    icon: ImageVector,
    text: String,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BadgePadding, vertical = BadgeVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(BadgeSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(BadgeIconSize))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}
