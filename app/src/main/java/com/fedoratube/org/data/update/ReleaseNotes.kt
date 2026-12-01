package com.fedoratube.org.data.update

private const val REPO_URL = "https://github.com/muhammadmarowan/FedoraTube"
private const val GITHUB_URL = "https://github.com"
private const val RELEASE_DATE_LABEL = "**release date"

/** Release notes split the way GitHub renders them: an intro, then titled sections of items. */
data class ReleaseNotes(
    val intro: List<NoteText>,
    val sections: List<NoteSection>,
)

data class NoteSection(
    val title: String,
    val items: List<NoteText>,
)

data class NoteText(
    val spans: List<NoteSpan>,
    val isBullet: Boolean = false,
)

sealed interface NoteSpan {
    data class Plain(
        val text: String,
    ) : NoteSpan

    data class Strong(
        val text: String,
    ) : NoteSpan

    data class Italic(
        val text: String,
    ) : NoteSpan

    data class Code(
        val text: String,
    ) : NoteSpan

    data class Link(
        val text: String,
        val url: String,
    ) : NoteSpan
}

private val ZeroWidthChars = Regex("[\u200B\u200C\u200D\uFEFF]")
private val InlinePattern =
    Regex(
        """\*\*(.+?)\*\*""" +
            """|(?<![\p{L}\p{N}_])_([^_\n]+?)_(?![\p{L}\p{N}_])""" +
            """|(?<![\p{L}\p{N}*])\*([^*\n]+?)\*(?![\p{L}\p{N}*])""" +
            """|`([^`\n]+?)`""" +
            """|\[([^\]]+)]\((https?://[^)\s]+)\)""" +
            """|(?<![\w/&])#(\d+)\b""" +
            """|(?<![\w/])@([A-Za-z0-9][A-Za-z0-9-]{0,38})""" +
            """|(https?://[^\s)]+)""",
    )
private val BulletPattern = Regex("""^[-*+]\s+""")
private val OrderedListPattern = Regex("""^(\d+\.\s+)(.+)$""")
private val HeadingPattern = Regex("""^(#{1,6})\s+""")
private val StandaloneBoldHeadingPattern = Regex("""^(?:[^\p{L}\p{N}*\[\]()_]+\s*)?\*\*(.+?)\*\*$""")
private val RulePattern = Regex("""^([-*_])\1{2,}$""")

/**
 * Parses GitHub Release Markdown faithfully: drops `#` H1 title and release date metadata,
 * opens sections for `##`/`###` headings and standalone bold section headers (such as
 * `✨ **New Features & Improvements :**`), preserves ordered list numbers and unordered bullets,
 * and handles inline formatting including multi-line `_..._` italic blocks.
 */
fun parseReleaseNotes(markdown: String): ReleaseNotes {
    val intro = mutableListOf<NoteText>()
    val sections = mutableListOf<NoteSection>()
    var title: String? = null
    var items = mutableListOf<NoteText>()
    val paragraph = StringBuilder()
    var inItalicBlock = false

    fun target() = if (title == null) intro else items

    fun flushParagraph() {
        if (paragraph.isNotBlank()) target() += parseInline(paragraph.toString().trim())
        paragraph.clear()
    }

    fun closeSection() {
        flushParagraph()
        title?.let { if (items.isNotEmpty()) sections += NoteSection(it, items) }
        items = mutableListOf()
    }

    fun appendLineItem(
        rawLine: String,
        forceItalic: Boolean,
        isBullet: Boolean = false,
    ) {
        val parsed = parseInline(rawLine)
        val wrapped =
            if (!forceItalic) {
                parsed.spans
            } else {
                parsed.spans.map { span ->
                    when (span) {
                        is NoteSpan.Plain -> NoteSpan.Italic(span.text)
                        else -> span
                    }
                }
            }
        target() += NoteText(spans = wrapped, isBullet = isBullet)
    }

    markdown.replace("\r\n", "\n").lineSequence().forEach { raw ->
        var line = raw.replace(ZeroWidthChars, "").trim()
        val heading = HeadingPattern.find(line)

        if (line.isEmpty() || RulePattern.matches(line)) {
            flushParagraph()
            inItalicBlock = false
            return@forEach
        }

        if (line.lowercase().startsWith(RELEASE_DATE_LABEL)) {
            flushParagraph()
            return@forEach
        }

        if (heading != null && heading.groupValues[1].length == 1) {
            flushParagraph()
            inItalicBlock = false
            return@forEach
        }

        if (heading != null) {
            closeSection()
            inItalicBlock = false
            title = plainText(line.removeRange(heading.range).trim())
            return@forEach
        }

        if (StandaloneBoldHeadingPattern.matches(line)) {
            closeSection()
            inItalicBlock = false
            title = plainText(line)
            return@forEach
        }

        // Handle multi-line GitHub `_1. item\n2. item\n3. item_` italic blocks cleanly per line.
        val startsUnclosedUnderscore =
            !inItalicBlock &&
                line.startsWith("_") &&
                !line.endsWith("_") &&
                line.count { it == '_' } == 1
        val closesUnderscore =
            inItalicBlock &&
                line.endsWith("_") &&
                line.count { it == '_' } == 1

        var italicLine = inItalicBlock
        if (startsUnclosedUnderscore) {
            line = line.removePrefix("_").trim()
            inItalicBlock = true
            italicLine = true
        } else if (closesUnderscore) {
            line = line.removeSuffix("_").trim()
            inItalicBlock = false
            italicLine = true
        }

        when {
            BulletPattern.containsMatchIn(line) -> {
                flushParagraph()
                val content = line.replaceFirst(BulletPattern, "").trim()
                appendLineItem(content, forceItalic = italicLine, isBullet = true)
            }

            OrderedListPattern.matches(line) -> {
                flushParagraph()
                appendLineItem(line, forceItalic = italicLine, isBullet = false)
            }

            italicLine -> {
                flushParagraph()
                appendLineItem(line, forceItalic = true, isBullet = false)
            }

            else -> {
                if (paragraph.isNotEmpty()) paragraph.append(' ')
                paragraph.append(line)
            }
        }
    }
    closeSection()
    return ReleaseNotes(intro, sections)
}

internal fun parseInline(text: String): NoteText {
    val cleaned = text.replace(ZeroWidthChars, "")
    val spans = mutableListOf<NoteSpan>()
    var cursor = 0
    InlinePattern.findAll(cleaned).forEach { match ->
        if (match.range.first > cursor) spans += NoteSpan.Plain(cleaned.substring(cursor, match.range.first))
        val (bold, underItalic, starItalic, code, label, url, issue, user, bare) = match.destructured
        spans +=
            when {
                bold.isNotEmpty() -> NoteSpan.Strong(bold)
                underItalic.isNotEmpty() -> NoteSpan.Italic(underItalic)
                starItalic.isNotEmpty() -> NoteSpan.Italic(starItalic)
                code.isNotEmpty() -> NoteSpan.Code(code)
                label.isNotEmpty() -> NoteSpan.Link(label, url)
                issue.isNotEmpty() -> NoteSpan.Link("#$issue", "$REPO_URL/issues/$issue")
                user.isNotEmpty() -> NoteSpan.Link("@$user", "$GITHUB_URL/$user")
                else -> NoteSpan.Link(bare, bare)
            }
        cursor = match.range.last + 1
    }
    if (cursor < cleaned.length) spans += NoteSpan.Plain(cleaned.substring(cursor))
    return NoteText(spans)
}

private fun plainText(markdown: String): String =
    parseInline(markdown).spans.joinToString("") { span ->
        when (span) {
            is NoteSpan.Plain -> span.text
            is NoteSpan.Strong -> span.text
            is NoteSpan.Italic -> span.text
            is NoteSpan.Code -> span.text
            is NoteSpan.Link -> span.text
        }
    }
