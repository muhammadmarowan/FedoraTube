package com.fedoratube.org.ui.screens.settings.index

import com.fedoratube.org.R
import com.fedoratube.org.ui.components.settings.SettingAvailability
import com.fedoratube.org.ui.components.settings.SettingEntry
import com.fedoratube.org.ui.components.settings.SettingsDestination

/** Options that live directly on the settings list rather than on a page of their own. */
internal object HomeIndex {
    private val home = SettingsDestination.HOME

    val betaProgram =
        SettingEntry(
            key = "home.beta_program",
            title = R.string.settings_beta_program_title,
            summary = R.string.settings_beta_program_summary,
            section = R.string.settings_group_general,
            destination = home,
        )

    val checkForUpdates =
        SettingEntry(
            key = "home.updates",
            title = R.string.check_for_updates,
            summary = R.string.check_for_updates_subtitle,
            section = R.string.settings_header_about,
            destination = home,
            availability = SettingAvailability.GithubOnly,
        )

    val report =
        SettingEntry(
            key = "home.report",
            title = R.string.about_report,
            summary = R.string.about_report_subtitle,
            keywords = R.string.settings_keywords_about,
            section = R.string.settings_header_about,
            destination = home,
        )

    val github =
        SettingEntry(
            key = "home.github",
            title = R.string.github_label,
            summary = R.string.github_subtitle,
            keywords = R.string.settings_keywords_about,
            section = R.string.settings_header_about,
            destination = home,
        )

    val community =
        SettingEntry(
            key = "home.community",
            title = R.string.about_reddit,
            summary = R.string.about_reddit_subtitle,
            keywords = R.string.settings_keywords_about,
            section = R.string.settings_header_about,
            destination = home,
        )

    val all = listOf(betaProgram, checkForUpdates, report, github, community)
}
