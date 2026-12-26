# FedoraTube v2.0.0.5 (Prerelease)

**Release date:** 2026-12-26

**Status:** Prerelease

## Highlights

- **Security hardening**: Plain HTTP is now disabled across the app (`usesCleartextTraffic="false"`). API calls, video streams, images and updates all go over HTTPS. The removed legacy TV-cast / device-sync code paths no longer keep cleartext traffic enabled.
- **Prerelease channel**: Version 2.0.0.5 (versionCode 80) ships on the beta update channel; stable builds keep receiving stable updates only.

# FedoraTube v1.0.0.4-beta.12 (Prerelease)

**Status:** Prerelease

## Highlights

- **Clean Seek Feedback**: The double-tap seek no longer shows a chasing second arrow with "+10s"; it shows only a soft tinted circle that expands into the tapped side of the player.
- **Channel Header Reposition**: The banner and everything below it start lower; a search icon now sits at the far right, level with the back button, and opens the search screen.
- **Inline Channel Filters**: The channel videos tab (Latest / Popular / Oldest) now shows YouTube-style inline chips; the banner dropdown and the bottom-sheet dropdown are gone for short lists.
- **NewPipeExtractor v0.27.2**: Updated the extractor dependency; the app-side PoToken provider no longer overrides removed interface methods.
- **Channel Tab Row Sticky**: The channel tab row now stays pinned (sticky) even when the channel header collapses; only the inline filter chips scroll away.
- **Share Moved to Last**: The Share action moved to the last position in the video's quick-action menu.

# FedoraTube v1.0.0.4-beta.8 (Prerelease)

**Status:** Prerelease

## Highlights

- **Rounded Menus Everywhere**: Rounded corners (22 dp) on the Subscribe button dropdown, playlist detail overflow/sort menus, playlist library filter and action menus, History sort/year menus, and the shared top-bar overflow menu.
- **Subscribe & Bell Polish**: The Subscribe button now uses the same accent color as the Collaborate button, and the player's notification bell no longer shows "Subscribed" text beside it.
- **Comments Preview Fixed**: The "Add a comment..." prompt now always appears in the comments card, including videos with a latest comment or with the latest-comment preview hidden, and comment loading now reacts to re-enabled comments and restored sessions.
- **Correct Create-Playlist Icon**: Create playlist / Create new playlist actions outside Library now use the playlist-add icon.
- **Settings Cleanup**: Removed About FedoraTube, Community, and Beta Program rows from Settings home (About now lists Check for updates, GitHub, Report a problem); removed the icon on "Playback in feeds"; removed the notice boxes in Video quality and Interests & blocked topics.

# FedoraTube v1.0.0.4-beta.7 (Prerelease)

**Status:** Prerelease

## Highlights

- **Navigation Pill Fix**: Removed the press-and-hold grow/scale effect from the bottom navigation pill and its tab items; the indicator now only slides between tabs.
- **Clean Playlist Menus**: Replaced the liquid-glass dropdown styling in playlist sort/overflow menus and video quick-action menus with standard solid Material surfaces.
- **Playback in Feeds Moved**: Moved the "Playback in feeds" switch from Settings home into Settings › Player & playback.
- **Strict Update Channels**: Stable builds now always receive stable updates and pre-release builds only receive pre-release updates. Stable users can no longer switch to pre-release updates from Settings; opting in requires installing a pre-release build, and pre-release builds no longer receive stable updates.
- **Settings About Reorganization**: Moved Report a problem, GitHub and Community links from About FedoraTube into the Settings About section, and simplified the About FedoraTube page accordingly.

# Fedora Tube v1.8.0 (Prerelease)

**Release date:** 2026-11-20
**Status:** Prerelease

## Highlights

- **Centered Popup Dialogs**: Transformed every bottom sheet throughout the app into an elegant, centered popup dialog (Player Settings, More Options, Quick Actions, Lyrics Settings, Channel Sort By, Equalizer Bands, Collection Save/Merge, Sleep Timer, and Collaborators). Features modern rounded corners (28 dp), smooth scaling transitions, backdrop scrims, and full touch scrolling.
- **Library Screen Category Sliding Tabs**: Redesigned the Library section beneath the Watch History carousel with Home/YouTube-style sliding category tabs (`Playlists`, `Watch Later`, `Downloads`, `Notes`) featuring an animated indicator underline and seamless horizontal paging. Vertical scrolling smoothly collapses the Watch History shelf upward, allowing category feeds to occupy the full screen.
- **Music Section Visibility Setting**: Added a preference toggle in Content Settings and Navigation Bar settings to hide the Music section. When disabled, the Music tab is completely hidden from the bottom navigation bar and search results operate in video-only mode without music categories or filter tabs.
- **Glitch-Free Living Ambient Mode**: Completely eliminated the startup yellow tint flash in ambient mode by removing harsh thumbnail palette fallbacks, introducing smooth 650 ms EaseInOutCubic alpha crossfades, and enabling living, breathing ambient glow animations that illuminate the player in both portrait and landscape modes.
- **Deep Clean & Fork Optimization**: Removed legacy generation scripts, obsolete test mocks, and leftover assets from the FlowTube fork, maximizing runtime performance, trimming repository bloat, and streamlining the architecture.

# Fedora Tube v1.7.9 (Prerelease)

**Release date:** 2026-11-15
**Status:** Prerelease

## Highlights

- **Slim Home Top Bar**: Replaced bulky top category tabs on Home with a unified, slim 48 dp brand bar matching the compact Music section top bar (clean 26 dp FedoraTube wordmark).
- **Smooth Scroll Collapsing & Clean Backgrounds**: The top bar now dynamically collapses smoothly to 0 dp when scrolling on Home and Music feeds, completely fixing the black strip/border bug.
- **YouTube-Style Collaborators Bottom Sheet**: Clicking on collaborative videos or their channel bylines opens the official Collaborators bottom sheet showing avatars, creator names, handles, subscriber counts, and chevron navigation to browse each collaborator's channel.
- **Fixed Player Title & Byline Vertical Wrap Glitch**: Resolved the layout bug under the video player where long channel names forced the upload date to wrap vertically letter-by-letter into a tall empty column; title defaults to 2 lines with scaled typography.
- **Clean Playlist FAB Menu**: Removed the redundant "Import from file" option from the playlist creation menu for a clean, streamlined playlist workflow.
- **Robust InnerTube Playlist & Album Parsing**: Fixed crashes and errors when opening music playlists or albums by eliminating rigid prefix handling and replacing unsafe assertions with resilient fallback parsing.
- **Responsive Music Feed Pull-to-Refresh**: Pull-to-refresh in the Music section now coordinates background network fetches, invalidates stale chart caches, keeps the refresh spinner active until data arrives, and cleanly retracts.
- **Clean Link Sharing Only**: Video and music share actions now share clean URLs directly (without appending or prepending titles or intro messages), matching YouTube.
- **Interactive Check for Updates Screen**: Corrected app name branding to "FedoraTube is up to date" and added real-time loading feedback with animated progress spinners and confirmation toasts when checking for updates.
- **Silky Smooth 60/120fps Scrolling**: Optimized viewport snapshot emission on Home and removed list resets on Music to eliminate micro-stutter and deliver YouTube-like fluid scroll performance.
- **Complete FedoraTube Rebrand & Architecture Rewrite**: Replaced all legacy upstream headers, crash/diagnostic identifiers, user-agents, localized contributor references, and core engine/UI symbols (`FedoraEngine`, `FedoraApp`, `FedoraTheme`, `FedoraCrashHandler`, `FedoraDiagnostics`).
- **Upgraded FedoraEngine (Region + Interest + Search + Watch History Feed Intelligence)**: Home feed recommendations and discovery queries now combine your selected/system **Region**, learned **Interests** & topic clusters, recent **Search History** queries, and **Watch History** completion signals so feed suggestions immediately reflect what you search, watch, and care about in your region.
- **Strict Ad-Free Video & Music Playback**: Hardened InnerTube feed, search, and lockup parsers to strip all ad slots, promoted sparkles/video renderers, statement banners, and sponsored items across video and music streams.
- **Modern YouTube UI Redesign & Smooth Animations**:
  - Sleek 12 dp rounded video card thumbnails with subtle bottom gradient scrims, refined 6 dp rounded duration/LIVE badges, and bold 2-line typography.
  - Modern YouTube-style high-contrast filter chips with tactile press-scale micro-animations and clean pill styling.
  - Animated `FedoraBrandWordmark` top header retaining FedoraTube's signature logo and AMOLED/dark color themes.
  - Redesigned elevated Comments preview card with expand affordance and fluid fade + subtle scale navigation transitions.
- **Android 17 Support (`compileSdk = 37`, `targetSdk = 37`)**: Full compatibility with Android 17.
- **Lightweight APK (< 25 MB)**: Removed unused native TLS bloat (`libconscrypt_jni.so`), bringing every release APK (including Universal) well under 25 MB (~15.4 MB).

# Fedora Tube v1.7.8 (Prerelease)

**Release date:** 2026-11-09
**Status:** Prerelease

## Highlights

- The share-QR dialog is polished: the logo circle floating in the middle of the QR code is gone (a clean, fully scannable code), the title fits on one line, and Quick Share and Close are full-width stacked buttons — "Quick Share" no longer wraps and gets cut off
- The Report row no longer shows the email address: its subtitle now reads "Report a bug or share feedback" (the mail app still opens addressed to the developer on tap)
- The update notification now previews what's new: the collapsed notification lists the release's first three "what's new" lines (with "Tap to update" under them), and the shade's down arrow expands it to the rest of the list
- Settings › About's Report row is actually visible now: "Report a problem" sits in Settings home's About section (right under Check for updates) and opens your email app addressed to the developer — the earlier row landed on an unreachable page
- The "Download FedoraTube" QR dialog got a full redesign: the app badge sits above the title, the app logo floats in the middle of the QR code, and Quick Share and Close sit side by side at the bottom — the GitHub link under the QR and the line under Quick Share are gone
- Settings › About has a new "Report" section: tapping "Report a problem" opens your email app addressed to the developer with the subject pre-filled, so feedback goes straight to an email
- Channel pages with a "Members only" system are tidied up: those filter chips moved off their row under the tabs and into the banner's top-right arrow together with Latest/Popular/Oldest — one arrow holds the whole filter menu, with a divider between sort and visibility entries
- The "Download FedoraTube" QR dialog is redesigned (app icon, clearer text, a "Latest release · v…" pill and a tidier code card) and the QR now always points at the newest release — it asks GitHub when the dialog opens, including prereleases, instead of the old link that skipped them
- New "Quick Share" button in the QR dialog: it hands your installed APK to the system Sharesheet, so you can send the app to another phone straight over Quick Share/Nearby Share — the receiving side needs no internet connection at all
- Bottom navigation bar icons are a bit bigger (26 dp) with a better look and animation: the selected tab's icon pops in with a soft spring, the outline→filled morph is springier, and unselected tabs sit slightly dimmer so the current tab reads clearly without an indicator
- Player Settings "More" now looks exactly like the Player Settings front page: one continuous grouped row list in the same style (no blue section labels splitting it into blocks), so entering More reads as the same sheet
- Related/recommendation videos under the player now fetch the moment a video opens — alongside stream resolution instead of after playback starts — so the rows are on screen right away (and no longer wait for the first frame when videos start paused)
- Player Settings "More" section icons are redesigned to match the front page: same solid icon style as Quality/Speed/Captions instead of thin outline glyphs (SponsorBlock, notes, ambient mode, loop, skip silence, stable volume)
- Comment sort chips (Top/Newest/Oldest/Timed) now hide while you scroll the comments and come back when you scroll up — in focus mode's comment panel and in the regular comment sheet, like YouTube
- Home feed now actually follows your trending region: switching region (or content language) clears every Home cache — the saved feed, discovery searches, related lanes and the category chips — and rebuilds immediately with the new country/language, instead of keeping the old locale's feed until it expired
- Music now follows your region too: trending/chart results are cached per country, and switching region clears the music search/genre/related caches, so the Music feed shows your selected region's trending rather than stale worldwide or old-region rows
- Bottom navigation now hides while scrolling in the Subscriptions and Music sections too (as it already did on Home) and returns on the way up, so feeds get the whole screen
- The onboarding welcome screen fills its top edge: the moving thumbnail wall now runs through the band above the title instead of leaving a black strip at the top
- On setup, the alerts step now opens the "check in the background" battery exemption prompt by itself as a new user reaches the page (once — stepping back never re-prompts), so background alert checks can run on time
- The setup alerts step also lets a new user pick their trending region right there (a "Trending Region" row opening the country list — same setting as Settings › Region), so Trending opens localized from the first visit
- Focus mode is consistent about hiding the subscribe system: on a channel page the Subscribe button is gone from the first frame (no show-then-hide flash), search results no longer show a Subscribe button on the channel card ("Go to channel" takes the row), and the player's action row drops the "Add note" button along with subscribe/like
- Shorts comments animation is now smooth and synced both ways: opening comments slides the sheet up while the video shrinks to the top in the same motion, and closing (drag down or back) slides it back down while the video grows to full screen — one shared animation instead of two fighting ones, with overlays fading in step
- Shorts comment sheet is cleaner, YouTube-style: no sort-category chips (Top/Newest) and no cross (close) button — drag the sheet down or press back to close; the regular video player's comment sheet is unchanged
- Shorts feed can be refreshed like Home: pull down on the first Short (or tap the refresh icon at the top) to reload with a top indicator, the current feed staying on screen until the new one lands
- Shorts comment replies work now: tapping "view replies" under a comment loads and shows its replies (and more replies), instead of spinning forever
- Shorts comments no longer hide the bottom navigation bar: the bar stays fixed and the comment sheet opens above it, sliding up from behind the bar
- Shorts scrolling is smooth like YouTube now: no more black flash or spinner on swipe — the next Shorts' posters and streams preload ahead, and each Short fades in from its poster only when its first frame renders (swiping keeps working, as before)
- Shorts video no longer shows a picture around it when comments are open: once the video is playing, the letterboxed area is pure black
- Shorts video now plays below a black status-bar strip instead of behind the status icons, and the stray loading spinner above the navigation bar on entering Shorts is gone
- Shorts video keeps one ratio with comments open and closed: it's never cropped, and closing comments no longer makes the video jump/bounce — it glides smoothly back to its normal position
- Shorts video now starts right below the status bar in its true ratio, so no black gap sits above it — the leftover black area is only below the video, above the navigation bar
- Shorts video fills the whole area from below the status bar to the navigation bar like YouTube, in one ratio with comments open and closed (no crop switch, no bounce on close), and swiping is smooth: the current Short keeps playing until the pager settles, then the next one plays straight away without flashing the old thumbnail or reloading
- Switching Home ↔ Shorts is smooth now: entering Shorts no longer shows the video as a small centered strip that snaps to full size — the first frame fades in from the poster only once its size has settled, so entry is one clean fade with no shake
- Swiping Short→Short is YouTube-smooth now: the next Short is preloaded with its first frame rendered before the swipe, so the pager shows poster → live video with no black screen or spinner, and nothing freezes mid-scroll
- Shorts comments-open shrink restored: opening comments slides the video up, uncropped, to the top third again, and closing glides it back smoothly
- Shorts bottom layout is back to the YouTube order: timeline at the navigation bar's top edge, caption above it, channel name + logo above the caption, and like/comment/save/share low at the bottom — with no "Save" text under the bookmark icon
- Downloads is now its own bottom-bar tab right after Shorts (download icon): all downloaded videos and songs live there, one tap away — the Library tab stays too
- Library no longer has a Downloads row (it's in the bar now); History now shows watched Shorts too (Shorts row + Shorts filter); Downloads top bar has a search icon right of notifications, and in Focus mode it shows a back button with no notification/search icons
- Subscriptions: swiping on the All-channels (manage) list no longer jumps to the Music category, and the import/export button is removed from the top of that page
- Downloads has no refresh (no pull-to-refresh, no refresh icon) — the list is live; watched Shorts are recorded into History; Focus mode hides subscribe on channel pages entirely
- Subscriptions "View all" page swipes between the All-channels (Video) list and the Music subscriptions list, like the tabs above
- Video card ⋮ now opens a YouTube-style anchored popup menu (Watch later, Save to playlist, Download, Share, Not interested, Don't show this channel) instead of a bottom sheet — Play next and Add to queue are out of it
- Player settings is YouTube's sheet now: the front page is exactly Quality, Playback speed, Captions, Audio Track, Lock screen and More — Lock screen locks the controls right away, and everything else (loop, autoplay, SponsorBlock, notes, PiP, sleep timer, equalizer, ambient mode…) sits behind More
- Cast to TV is removed from the app entirely: no row in player settings, no cast device picker, no cast button toggle in Settings
- Nothing shows below the white home line any more: when the bottom bar hides on scroll (or a page has no bar), the gesture strip stays in the page's background colour like YouTube instead of letting content slide under the line — PiP and the fullscreen player still draw to the bottom edge
- Shorts are back, YouTube-style: a Shorts icon sits in the bottom navigation bar directly right of Home, opening a full-screen vertical Shorts player (swipe up/down, tap to pause, mute, like/dislike, share, progress bar, channel + title overlay)
- Shorts tab plays the interest-based algorithmic feed; channel pages show a Shorts tab and Shorts shelves, the Subscriptions page shows a Shorts strip of your subscribed channels, and search results show a Shorts strip for the searched topic (tapping any Short opens the matching queue and continues into recommendations)
- Focus mode has no Shorts anywhere: no Shorts tab in the navigation bar, no Shorts player (Shorts open in the regular player), no Shorts tab/shelves on channel pages, no Shorts strip in search results or Subscriptions, no Shorts in History/Library
- YouTube-style top categories: Home, Subscriptions, Music chips under the FedoraTube wordmark. Subscriptions and Music left the bottom navigation bar (bottom bar is now Home/Shorts/Library only)
- Search is context-aware: Music search opens from Music, Subscription search from Subscriptions, normal search from Home. Tapping Home chip from Subscriptions/Music returns to Home; tapping the active chip scrolls to top
- Post comments no longer let the feed behind them scroll (superseded by full removal) — the post comments feature no longer exists at all; the sheet and background scroll block are gone with the whole community-posts system
- Playlist, Watch Later and music playlist pages no longer offer "Save as file": the 3-dot menu's save-to-file action and its file-picker system are removed on both video and music playlists, so Watch Later (and other non-editable playlists) no longer show a 3-dot menu at all — only editable playlists keep a 3-dot menu with Edit/Delete and other actions
- Subscriptions search now finds channels: tapping the search icon in Subscriptions opens the full search (with channel results and subscribe) instead of only filtering the already-subscribed list, which could never find a new channel
- Subscriptions layout is tighter: the subscribed-channel row sits closer under the Subs indicator, and the "All" (arrow) button is redesigned as a tonal circle (secondary-container with a larger arrow icon and proper ripple) instead of a flat placeholder disc
- Home feed never re-shows a video you have already watched (exact watch-history dedup, including subscribed-channel uploads, RSS fresh-subs and cache paths) — no setting required — and the Related/similar lane now spreads one video per channel round-robin before repeats, so a watch no longer turns the feed into that channel again and again
- The post comments system is gone end to end, not hidden: posts parsing, the posts controller, the comments sheet, the post attachment cards, shelf rendering, strings and tests, as listed in its own bullet
- Music feed has a new "Recommended for You" shelf seeded from what you actually play: recent distinct-artist history expands through related recall and the genres/moods you listen most, ranked by the on-device brain (new in the section order and hideable in settings); next song also auto-plays on an empty queue via "Endless radio" (on by default, Settings > Playback)
- Music Speed dial now shows history-derived recommendations: each tile is a track the taste model ranks from what you listen to (related picks seeded by your history and the genres you keep most), replaces favorites as the dial pool (fallback in refresh order)
- Refreshing Home no longer re-pins the same followed-channel upload to the top of the feed: fresh-subscription pinning is also skipped for videos that were on screen last time (the on-screen exclusion now applies to refresh rebuilds too), so the one-slot pin can't glue a single older upload in place forever
- Home feed is interest-first like YouTube: subscriptions are kept to the minimum pinned slots and one blended quota by the interest split, Related/Discovery lanes lead the blend, related seeds can never take more than one seed per channel (a binge stops being treated as variety), and the Related lane itself round-robins across channels before repeating
- Community posts are removed entirely, everywhere: no Posts tab on channel pages, no posts in the Subscriptions feed / Home shelves, no post comments sheet, no search posts strip, no posts anywhere in the UI — and the code (parsers, controllers, screens, strings, InnerTube posts browsing) is deleted, not just hidden
- Channel page's sort/filter selector (Latest / Popular / Oldest…) now lives as a translucent down-arrow in the banner's top-right corner: the current tab's dropdown is listed there, Latest sent as server default is selected by default, and picking one re-applies the list exactly as before; the chips bar now only appears when a tab actually has chips
- Community posts on a channel page are gone for good: the Posts/Community tab is not rendered (deep links to a channel's posts page resolve to Home), and the posts deep-link no longer shows up as a stray tab
- Channel in-channel search is deleted outright, every icon, field, and code path
- Channel Live tab's sort control is now the same banner arrow (Latest / Oldest — Popular is dropped for livestreams), and channel Playlists still shows its own sort menu through the same arrow; the arrow itself matches the back button (translucent black circle, white icon)

# Fedora Tube v1.7.7

**Release date:** 2026-11-07
**Status:** Stable

## Highlights

- Onboarding welcome no longer shows the large hero logo - only the FedoraTube wordmark, "Make yours" and subtitle on the wallpaper
- YouTube App Links now cover gaming.youtube.com and studio.youtube.com too, and the link prompt keeps asking on every launch until every address is turned on ("0 verified links" is normal - Google owns youtube.com)
- Update checker only offers stable releases - prereleases and drafts never reach users
- Home top bar order swapped: notification icon on the left, search icon on the right

# Fedora Tube v1.7.6

**Release date:** 2026-11-06
**Status:** Stable

## Highlights

- Removed `ci/` signing keystore from the public repo - the release key now lives only in the GitHub `RELEASE_KEYSTORE_BASE64` secret and local `release.keystore`
- Onboarding "Make yours" shows the FedoraTube wordmark and hero again, with its text back at the bottom above "Get started"
- Fixed Home and Music feeds starting slightly scrolled - they now open at the very top (first item fully visible)
- Bottom navigation bar hides while scrolling on Home again (when "Hide nav bar on scroll" is on), alongside the top app bar
- Channel Videos and in-channel search use the YouTube-style thumbnail-left list (title, views and time beside the thumbnail, like v1.7.4)
- YouTube links are App Links again (`autoVerify`) so Android 12+ can make FedoraTube the default handler for youtube.com, youtu.be and youtube-nocookie.com via Settings > Open links in this app

# Fedora Tube v1.7.5

**Release date:** 2026-11-05
**Status:** Stable

## Highlights

- Update screen: removed the logo above "FedoraTube is up to date" so the message sits directly under the back button
- Channel Videos and in-channel search use the channel grid again instead of the full-width Home-style list
- Onboarding "Make yours" no longer shows the logo or hero, and its text is centred instead of stranded at the bottom
- Nightly builds and their GitHub Actions steps are gone; only stable releases are built and published
- The link-handling setting now clearly explains how to let YouTube links open in FedoraTube

# Fedora Tube v1.7.4

**Release date:** 2026-11-05
**Status:** Stable

## Highlights

- YouTube links shared by others now open and play inside Fedora Tube
- Channel posts show comments inline, and the channel Videos tab uses a full-width YouTube-style card list
- The bottom navigation bar stays put; the app-name bar now hides on scroll on Home, Music and Subscriptions
- Focus mode hides subscribe and like/dislike actions while watching, and silences all app notifications
- Your taste is hidden from Settings and Settings search
- Onboarding "Make yours" fills the empty top space with the animated hero
- Check Update loses its black top bar and gets a raised, prominent back button

# Fedora Tube v1.5.0

**Release date:** 2026-10-22
**Status:** Stable

## Highlights

- Channel community posts in subscriptions feed with inline viewing, comment sheets, and sharing matching YouTube layout
- YouTube-styled unified channel subscription and actions bar in the video player
- YouTube-styled sleek player settings bottom sheet with quality, captions, loop, stable volume, and more
- Updated Home top bar with crisp official Fedora logo
- Performance optimizations: smoother feeds, enhanced image caching, and faster scrolling

# Fedora Tube v1.4.1

**Release date:** 2026-10-21
**Status:** Stable

## Highlights

- Simplified notifications screen: removed settings icon and settings navigation
- Pure vector adaptive launcher icon matching YouTube proportions
- UI cleanups and stability improvements

# Fedora Tube v1.4.0

**Release date:** 2026-10-21
**Status:** Stable

## Highlights

- High-contrast white container launcher icon matching standard system apps
- Clean downloads view layout without sort chips
- Automated in-app update checking and release history viewer
- Fixed background music auto-minimization on app launch and navigation
- Purged legacy folders, unused assets, and optimized build footprint
- Replaced Flow references with Fedora Tube across UI and strings

# Fedora Tube v1.3.0

**Release date:** 2026-10-21
**Status:** Stable

## Highlights

- In-app update system with automatic launch prompt and in-app download & install
- Software update screen with current version display and release history
- Clean downloads section layout (removed sort chips)
- High-contrast white app icon with safe-zone margin
- Clear notification logo
- Downloads folder saved under FedoraTube

# Fedora Tube v1.2.0

**Release date:** 2026-10-20
**Status:** Stable

## Highlights

- UI refinements, redesigned welcome screen, and settings optimizations

# Fedora Tube v1.1.0

**Release date:** 2026-10-20
**Status:** Stable

## Highlights

- Initial release of Fedora Tube
