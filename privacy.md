# Privacy Policy

This policy describes what the FedoraTube Android app (`com.fedoratube.org`) does with your
information. It applies to the current release, **v3.0.0.0 (versionCode 85)**, distributed through
[GitHub Releases](https://github.com/muhammadmarowan/FedoraTube/releases) and
[fedoratube.pages.dev](https://fedoratube.pages.dev). Older or third-party builds may behave
differently.

FedoraTube is an independent, open-source YouTube client. It has no account system, no
project-operated server, and no analytics, telemetry, crash-reporting or advertising SDK. The
project does not collect, sell or receive your personal data.

## Summary

- Your library — watch history, search history, subscriptions, playlists, likes, downloads,
  playback progress, settings and recommendation data — is stored locally on your device inside
  FedoraTube's app-private storage.
- The app talks directly to YouTube/Google to fetch videos, music, metadata, thumbnails and search
  suggestions. There is no FedoraTube proxy or relay in between.
- A few optional integrations contact third-party services when you use them. **Return YouTube
  Dislike is on by default**; SponsorBlock, DeArrow, animated artwork and Discord Rich Presence are
  off by default and can be changed in Settings.
- FedoraTube does not export user data or backups to public folders. Any automatic restore reads
  only from app-internal storage.
- FedoraTube does not request camera, microphone, location, contacts, SMS, call-log, broad storage
  or installed-app permissions. The current APK declares no media-library permissions either.

## Data stored on your device

FedoraTube keeps its data in a local Room database and local DataStore preference files:

- subscriptions, subscription groups and channel preferences
- watch history, search history, liked/disliked videos, playlists and saved progress
- local recommendation profiles and viewing/listening statistics
- app settings, appearance, playback, download and notification preferences
- downloaded videos, audio, subtitles and cached metadata
- if you enable Discord Rich Presence and link an account: an encrypted Discord token stored in
  app-private no-backup storage (see [Discord Rich Presence](#discord-rich-presence-github-flavor))

This data stays inside app-private storage unless you start Device Sync, share a video link, or
enable one of the network features described below. Uninstalling FedoraTube removes all
app-private data.

## Network requests and third-party services

All internet requests go directly from the app to the service being used, over HTTPS or WSS. The
manifest sets `android:usesCleartextTraffic="false"`, so cleartext HTTP to the public internet is
disabled. If you configure the optional proxy in Settings, requests go through the proxy address
you provide.

### YouTube and Google

To show videos, music, channels, comments, search results and thumbnails, FedoraTube contacts
YouTube and Google services directly. This includes `www.youtube.com`, `m.youtube.com`,
`music.youtube.com`, `youtu.be`, `i.ytimg.com`, `s.youtube.com`,
`suggestqueries-clients6.youtube.com`, `*.googlevideo.com` (media streams), and other YouTube
endpoints used by the bundled NewPipe Extractor and InnerTube clients. Those requests necessarily
include your IP address, standard HTTP request information, the video or channel identifiers you
open, and search terms you type. YouTube and Google handle that data under their own privacy
policies; FedoraTube does not receive a copy.

### Stream signature fallback

`api.pipepipe.dev` is a remote signature-decoding helper. FedoraTube tries to decode player
signatures on device first and only asks this service when the local decoders cannot resolve a
stream.

### Optional integrations

These features are controlled in Settings. Except for Return YouTube Dislike, each is off until you
turn it on.

| Service | Default | When FedoraTube contacts it | What is sent |
| --- | --- | --- | --- |
| [Return YouTube Dislike](https://returnyoutubedislikeapi.com) | **On** | While loading a video's metadata or player counts, including feed/live metadata | The YouTube video ID. Turn it off in Settings > Integrations (or the player settings) to stop these requests. |
| [SponsorBlock](https://sponsor.ajay.app) | Off | While loading segments for a video when SponsorBlock is enabled, or when you submit a segment | The video ID, and, if you submit a segment, the segment times, category and SponsorBlock user ID you chose |
| [DeArrow](https://dearrow.ajay.app) | Off | When DeArrow is enabled, while showing video cards and the player | The video ID, to fetch community titles/branding from `sponsor.ajay.app` and thumbnails from `dearrow-thumb.ajay.app` |
| Animated artwork | Off | When you enable animated artwork, while viewing the full music player (respecting the "Wi-Fi only" setting) | Track title, artist, album, duration and storefront country to `artwork.boidu.dev`; the returned artwork loop is then streamed |
| Discord Rich Presence (`github` flavor only) | Off | Only after you turn it on and link a Discord account; connects during playback and pauses | Playback activity and Discord API/gateway traffic; see below |

SponsorBlock and DeArrow are community projects that receive the requested video IDs and your IP
address. Their own privacy policies apply.

### Discord Rich Presence (`github` flavor)

The `foss` flavor has no Discord integration. In the `github` flavor, Discord Rich Presence is off
by default. If you enable it and sign in through Discord's login page, FedoraTube:

- opens `discord.com` in a WebView so you can sign in; the page itself is operated by Discord
- stores the resulting access and refresh tokens encrypted with an Android Keystore AES-GCM key in
  app-private no-backup storage
- connects to `wss://gateway.discord.gg` and `discord.com` while the feature is enabled, and shares
  the title, creator name, artwork URL and playback progress of what you play
- clears the stored token when you unlink the account

The token is only sent to Discord. FedoraTube does not log it. This unofficial login method is not
endorsed by Discord and can put your Discord account at risk; FedoraTube shows a warning before you
connect.

### App updates and website links (`github` flavor)

The `github` flavor's in-app updater checks `api.github.com` and `github.com` (with
`github.com/.../releases.atom` as a fallback) for new FedoraTube releases. It sends a
`FedoraTube/<version>` User-Agent and downloads update APKs from GitHub. The `foss` flavor has no
in-app updater.

The website link in Settings / About opens `https://fedoratube.pages.dev/` in your browser only
when you tap it. The app does not load the website automatically.

### Local network features

Two optional features communicate only with devices on your local network:

- **DLNA casting**: when you open the cast picker, FedoraTube sends SSDP discovery messages to the
  local multicast group and runs a small on-device HTTP proxy so your TV can fetch the stream from
  your phone. The proxy exists only while casting and is reachable only on the local network.
- **Device Sync**: when you start a sync, one device runs a temporary WebSocket server on the local
  network and the other connects to it. Sync frames are encrypted with AES-256-GCM using directional
  keys derived with HKDF-SHA256, and both devices show a 6-digit confirmation code derived with
  HMAC-SHA256. No cloud relay is used.

## Permissions declared by the current APK

The following permissions are present in the built APK (both `github` and `foss` flavors unless
noted):

| Permission | Type | Why it is declared | Required? |
| --- | --- | --- | --- |
| `INTERNET` | Install-time | Fetch YouTube content, metadata, thumbnails and optional integrations | Yes |
| `ACCESS_NETWORK_STATE` | Install-time | Detect connectivity for offline handling, retries and "Wi-Fi only" download rules | Yes |
| `ACCESS_WIFI_STATE` | Install-time | Read the device's own local IP address for DLNA casting and Device Sync; does not scan nearby networks | No |
| `CHANGE_WIFI_MULTICAST_STATE` | Install-time | Hold a multicast lock for SSDP discovery while the DLNA cast picker is searching | No |
| `WAKE_LOCK` | Install-time | Keep the CPU awake and the screen on during playback and downloads | Yes |
| `FOREGROUND_SERVICE` | Install-time | Run playback, download and Device Sync foreground services | Yes |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Install-time | Media3 playback services on Android 14+ | Yes |
| `FOREGROUND_SERVICE_DATA_SYNC` | Install-time | Download queue and Device Sync transfer services | No |
| `POST_NOTIFICATIONS` | Runtime | Playback notification, download progress, reminders and optional new-video alerts | No |
| `SYSTEM_ALERT_WINDOW` | Special access | Fallback floating popup player on ROMs where native picture-in-picture is unavailable or broken; never used for anything else | No |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Special access | Ask Android not to let Doze/aggressive OEM battery managers cut off background playback or alerts | No |
| `DOWNLOAD_WITHOUT_NOTIFICATION` | Install-time | Legacy permission retained in the manifest | No |
| `RECEIVE_BOOT_COMPLETED` | Install-time, merged from `androidx.work` | Lets WorkManager restore scheduled jobs after a reboot | Library |
| `REQUEST_INSTALL_PACKAGES` | Install-time, `github` flavor only | Lets the in-app updater hand a verified update APK to Android's package installer | No |
| `com.fedoratube.org.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Signature, merged from `androidx.core` | Protects dynamically registered broadcast receivers; grants nothing to other apps | Library |

### Permissions FedoraTube does not request

FedoraTube declares **no** `CAMERA`, `RECORD_AUDIO`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`,
`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`,
location, contacts, SMS, call-log, `AD_ID` or installed-app-list permission.

## Downloads and app-private storage

Downloads are saved inside FedoraTube's app-specific storage by default, so no broad storage
permission is requested. Android cloud backup only covers app preferences (excluding proxy
passwords and SponsorBlock user IDs), and uninstalling FedoraTube removes all app-private data.

## Your controls

- Turn off **Return YouTube Dislike**, **SponsorBlock**, **DeArrow**, **animated artwork**, or
  **Discord Rich Presence** in Settings at any time.
- Clear watch/search history, remove downloads, or unlink Discord from the app.
- Disable Android backup for FedoraTube in Android system settings.
- Uninstall FedoraTube to remove all app-private data.

## Changes and contact

This policy may be updated when FedoraTube's features or permissions change; the current version
will always be in the repository at `privacy.md`. Questions about privacy or security can be opened
at <https://github.com/muhammadmarowan/FedoraTube/issues> or reported via **Settings → Report a
problem** in the app.
