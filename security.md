# Security Policy

FedoraTube is an open-source YouTube client for Android (`com.fedoratube.org`), distributed as
source in this repository and as APKs on GitHub Releases. This document explains which builds get
security fixes, how to report a problem privately, and what the app does and does not do with your
data.

## Supported versions

FedoraTube is developed on `main` and ships from GitHub Releases. Security fixes are prepared
against `main` and land in the newest release, including pre-releases while FedoraTube is in its
3.x pre-release cycle. Older APKs are not patched individually, so please check whether a problem
still reproduces on the latest release before reporting it.

| Build | Security fixes |
| --- | --- |
| Latest release on [GitHub Releases](https://github.com/muhammadmarowan/FedoraTube/releases) (including pre-releases) | Yes |
| Older releases, third-party mirrors, and self-built APKs from modified source | No |

## Reporting a vulnerability

**Please do not open a public issue for an unpatched vulnerability.**

Use GitHub's private vulnerability reporting on this repository:

1. Open the [Security tab](https://github.com/muhammadmarowan/FedoraTube/security) and choose
   **Report a vulnerability** (direct link: <https://github.com/muhammadmarowan/FedoraTube/security/advisories/new>).
2. Describe the problem: affected FedoraTube version and build flavor, Android version and device,
   steps to reproduce, the impact you believe it has, and any proof-of-concept or logs.
3. Remove your own secrets before attaching anything: account tokens, cookies, device-sync keys,
   LAN addresses, and personal library contents.

Private reporting is enabled for this repository, so the report stays visible only to you and the
maintainer while it is being investigated. If the form is unavailable for any reason, open a short
public issue asking for a private contact channel and do not include exploit details in that issue.

This is a volunteer-run community project. Reports are handled on a best-effort basis; there is no
bug bounty program and no guaranteed response time. Please allow a reasonable window for a fix
and a release before writing publicly about the issue. Reporters are credited in the release notes
unless they ask to stay anonymous.

## Scope

**In scope**

- The FedoraTube Android app in this repository, both the `github` and `foss` flavors, including
  its data handling, local storage, backup rules, network handling, in-app updater and Device Sync.
- APKs published on the GitHub Releases page of `muhammadmarowan/FedoraTube`.
- The static download website at <https://fedoratube.pages.dev> (a Cloudflare Pages site that
  links to GitHub Releases).

**Out of scope**

- YouTube, Google, `googlevideo.com`, or any other third-party service the app talks to. Report
  those to the service that operates them.
- Optional third-party integrations (SponsorBlock, DeArrow, Return YouTube Dislike, song
  recognition, lyrics providers, Discord). Their accounts, servers and apps are not operated by
  FedoraTube.
- APKs downloaded from mirrors that are not the official GitHub Releases page.
- Problems that need a rooted device, a modified system, an unlocked bootloader, physical access,
  or an Android version that no longer receives security updates from its vendor.
- Denial-of-service tests, spam, social engineering, or testing against other people's devices,
  networks or accounts.

## How FedoraTube handles security

### No account, no telemetry, no project server

FedoraTube has no sign-in and no backend operated by the project. It does not include analytics,
telemetry, crash-reporting or advertising SDKs, and it does not read the advertising ID. Watch
history, subscriptions, playlists, downloads, settings and recommendation data live in a local Room
database and local DataStore preferences on the device.

Android cloud backup carries settings only. Device-to-device transfer also carries library data.
Player caches, downloads, the recommendation model, the Device Sync identity and the YouTube visitor
identity are excluded from both, as defined in `app/src/main/res/xml/backup_rules.xml` and
`app/src/main/res/xml/data_extraction_rules.xml`.

### Network traffic

The manifest sets `android:usesCleartextTraffic="false"`, so app-initiated HTTP traffic is disabled.
Requests to YouTube, Google and the optional third-party services listed in
[privacy.md](privacy.md) go directly over HTTPS with no project-operated proxy or relay.

Two features talk to devices on the user's own local network and only when the user starts them:

- **DLNA casting** runs a small on-device HTTP proxy so a TV on the same LAN can fetch the stream,
  and uses SSDP multicast discovery while the cast picker is open.
- **Device Sync** (`FEDORA-SYNC/1`) moves a library between the user's own devices over a local
  WebSocket. The 256-bit session key is exchanged out of band by QR code and never sent over the
  wire. Frames are sealed with AES-256-GCM (128-bit tag, fresh 12-byte nonce per frame) using
  directional keys derived with HKDF-SHA256, and both devices show a 6-digit short authentication
  string derived with HMAC-SHA256 that the user must confirm before any library data is exchanged.

### Release integrity and updates

- Release APKs attached to GitHub Releases by the project are signed with the same certificate as
  previous FedoraTube releases. SHA-256 fingerprint of that signing certificate:

  ```text
  8A:1C:87:F5:01:E7:0A:AE:64:AD:97:1E:60:A4:93:D8:E7:68:17:1E:91:55:07:67:A6:4F:D5:76:4B:F3:30:16
  ```

  You can check an APK before installing it with
  `apksigner verify --print-certs FedoraTube.apk`. If a build distributed somewhere else is signed
  with a different certificate, it was not produced by this project's release pipeline.
- Every release asset has a SHA-256 digest that GitHub displays on the release page.
- The `github` flavor's in-app updater downloads the APK for the device's ABI from GitHub Releases,
  compares it with the SHA-256 digest GitHub reports for that asset (when one is published), and
  only then hands it to Android's package installer. Android additionally refuses to install an
  update over an existing app unless it is signed by the same certificate.
- The `foss` flavor has no in-app updater and does not request the `REQUEST_INSTALL_PACKAGES`
  permission.
- Release builds are minified and not debuggable. Secret scanning and push protection are enabled
  on the GitHub repository.

### Permissions

The app requests only what a feature needs, and optional features stay off until the user enables
them. The permissions declared in the manifest are:

- **Network:** `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`,
  `CHANGE_WIFI_MULTICAST_STATE` (DLNA discovery only while searching).
- **Playback and background work:** `WAKE_LOCK`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS`.
- **Optional special access:** `SYSTEM_ALERT_WINDOW` only for the fallback popup player on devices
  without working picture-in-picture; `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` only to keep
  background playback and subscription alerts alive on aggressive OEM battery managers.
- **`github` flavor only:** `REQUEST_INSTALL_PACKAGES` for the in-app updater.
- **Legacy:** `DOWNLOAD_WITHOUT_NOTIFICATION` is declared but no longer used by any download path.

FedoraTube declares no location, contacts, SMS, call-log or installed-app permissions.
[privacy.md](privacy.md) explains each permission in detail.

## Good-faith research

Security research is welcome when it is done carefully:

- Test only on devices, accounts and networks you own or have explicit permission to use.
- Do not access, modify or delete other people's data, and do not degrade YouTube or third-party
  services (no load testing or spam against their endpoints).
- Give the project a reasonable chance to fix the issue before publishing details.
- Keep reports focused on a concrete, reproducible impact.

Reports made in good faith under these guidelines will be treated as a contribution to the project,
not as an attack on it.

## Related documents

- [Privacy and permissions](privacy.md)
- [License (GPL-3.0)](License)
