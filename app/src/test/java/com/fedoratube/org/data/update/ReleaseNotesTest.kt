package com.fedoratube.org.data.update

import com.google.common.truth.Truth.assertThat
import com.fedoratube.org.data.update.NoteSpan.Italic
import com.fedoratube.org.data.update.NoteSpan.Link
import com.fedoratube.org.data.update.NoteSpan.Plain
import com.fedoratube.org.data.update.NoteSpan.Strong
import org.junit.Test

class ReleaseNotesTest {
    private val body =
        """
        # Flow v2.3.0

        **Release date:** 2026-09-28

        Enjoying Flow? Consider supporting it on [Patreon](https://patreon.com/A_EDev) to keep it free.

        ## New features

        - Discord RPC support by @PastaHimself
        - Play Shorts as one queue #823
        * A **bold** claim

        ### Improvements
        - Slimmer seekbar gaps #786

        ## Empty section
        """.trimIndent()

    @Test
    fun `the title and release date are dropped and the intro keeps its link`() {
        val notes = parseReleaseNotes(body)

        assertThat(notes.intro).hasSize(1)
        assertThat(notes.intro.single().spans)
            .containsExactly(
                Plain("Enjoying Flow? Consider supporting it on "),
                Link("Patreon", "https://patreon.com/A_EDev"),
                Plain(" to keep it free."),
            ).inOrder()
    }

    @Test
    fun `headings open sections and empty sections are left out`() {
        val notes = parseReleaseNotes(body)

        assertThat(notes.sections.map { it.title }).containsExactly("New features", "Improvements").inOrder()
        assertThat(notes.sections.first().items).hasSize(3)
    }

    @Test
    fun `mentions, issues and bold keep their meaning`() {
        val items = parseReleaseNotes(body).sections.first().items

        assertThat(items[0].spans.last()).isEqualTo(Link("@PastaHimself", "https://github.com/PastaHimself"))
        assertThat(items[1].spans.last()).isEqualTo(Link("#823", "https://github.com/muhammadmarowan/FedoraTube/issues/823"))
        assertThat(items[2].spans).containsExactly(Plain("A "), Strong("bold"), Plain(" claim")).inOrder()
    }

    @Test
    fun `wrapped paragraph lines join into one item and a colour hash is not an issue`() {
        val notes = parseReleaseNotes("## Fixes\nFix the ambient glow\nthat drifted to &#35;FFF and #fff\n")

        val spans =
            notes.sections
                .single()
                .items
                .single()
                .spans
        assertThat(spans).containsExactly(Plain("Fix the ambient glow that drifted to &#35;FFF and #fff"))
    }

    @Test
    fun `bare links become links`() {
        val spans = parseInline("See https://github.com/muhammadmarowan/FedoraTube/releases for more").spans

        assertThat(spans[1]).isEqualTo(Link("https://github.com/muhammadmarowan/FedoraTube/releases", "https://github.com/muhammadmarowan/FedoraTube/releases"))
    }

    @Test
    fun `github release bold headings ordered lists and multiline italics match github`() {
        val githubBody =
            """
            ​✨ **New Features & Improvements :**

            1. Feed Play (Auto-Preview): Watch videos directly while browsing your feed without having to open them first.
            2. ​Refreshed New UI : Enjoy a cleaner, faster, and more modern interface designed for effortless navigation.
            3. Channel Blocking  : Take full control of your feed—you can now easily block channels you don't want to see.

            ​🗑️ **Removed Features :**  

            _1. ​Music Hub
            2. ​Friend Sharing via QR Code
            3. ​In-app Notes
            4. ​Focus Mode_
            """.trimIndent()

        val notes = parseReleaseNotes(githubBody)
        assertThat(notes.intro).isEmpty()
        assertThat(notes.sections.map { it.title })
            .containsExactly("✨ New Features & Improvements :", "🗑️ Removed Features :")
            .inOrder()
        assertThat(notes.sections[0].items).hasSize(3)
        assertThat(notes.sections[0].items[0].spans).containsExactly(
            Plain("1. Feed Play (Auto-Preview): Watch videos directly while browsing your feed without having to open them first."),
        )
        assertThat(notes.sections[1].items).hasSize(4)
        assertThat(notes.sections[1].items[0].spans).containsExactly(Italic("1. Music Hub"))
        assertThat(notes.sections[1].items[3].spans).containsExactly(Italic("4. Focus Mode"))
    }
}
