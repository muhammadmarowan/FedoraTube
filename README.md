<div align="center">

<img src="Assets/banner.png" width="380" alt="FedoraTube" />

<h3>Fast, Private &amp; Distraction-Free YouTube for Android</h3>

<p>
  <strong>100% Shorts-Free</strong> · <strong>Liquid Glass UI</strong> · <strong>On-Device AI Feed</strong> · <strong>Offline Downloads</strong> · <strong>SponsorBlock</strong>
</p>

<p>
  <a href="https://github.com/muhammadmarowan/FedoraTube/releases/latest">
    <img src="https://img.shields.io/github/v/release/muhammadmarowan/FedoraTube?style=for-the-badge&color=0072EF&logo=github&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/muhammadmarowan/FedoraTube/releases">
    <img src="https://img.shields.io/github/downloads/muhammadmarowan/FedoraTube/total?style=for-the-badge&color=16A34A&logo=android&logoColor=white&label=Downloads" alt="Total Downloads" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Shorts-100%25%20Blocked-EF4444?style=flat-square&logo=youtube&logoColor=white" alt="Shorts Blocked" />
  <img src="https://img.shields.io/badge/Privacy-Zero%20Tracking-0EA5E9?style=flat-square&logo=shield&logoColor=white" alt="Zero Tracking" />
  <a href="License">
    <img src="https://img.shields.io/badge/License-GPLv3-2563EB?style=flat-square" alt="GPLv3 License" />
  </a>
</p>

<p>
  <a href="#-preview"><strong>Preview</strong></a> ·
  <a href="#-highlights"><strong>Features</strong></a> ·
  <a href="#-download"><strong>Download</strong></a> ·
  <a href="#-privacy"><strong>Privacy</strong></a> ·
  <a href="#-build-from-source"><strong>Build</strong></a>
</p>

</div>

---

## 📱 Preview

<p align="center">
  <img src="Assets/screenshots/home.jpg" width="155" alt="Home Feed & Inline Feed Play" />
  &nbsp;
  <img src="Assets/screenshots/subscriptions.jpg" width="155" alt="Subscriptions Feed" />
  &nbsp;
  <img src="Assets/screenshots/library.jpg" width="155" alt="Library & Downloads" />
  &nbsp;
  <img src="Assets/screenshots/player.jpg" width="155" alt="Video Player" />
</p>

<p align="center">
  <sub><strong>Home &amp; Feed Play</strong> · <strong>Subscriptions</strong> · <strong>Library &amp; Downloads</strong> · <strong>Video Player</strong></sub>
</p>

---

## ✨ Highlights

### 🎨 Liquid Glass UI & 120Hz Smoothness
- **Floating Glass Navigation** — iOS-inspired Liquid Glass bottom pill with crisp icons, fluid spring motion, and pure AMOLED dark theme.
- **Silky 60Hz–120Hz Performance** — Engineered for smooth, lag-free scrolling and instant transitions on every Android device.
- **Refined Dark Sheets** — Clean, distraction-free dark dialogs for downloads, channel sorting, collaborators, and player controls.

### ▶️ Smart Inline Feed Play
- **Auto-Play While Scrolling** — Instant in-feed playback across Home and Search with quick mute/unmute and skip-forward buttons.
- **Seamless Player Handoff** — Tap any previewing video to open the full player from the exact second you left off.
- **Live Watch Progress** — Watched progress stays synced locally with a clean blue timeline bar right on video cards.

### 🧠 On-Device Recommendation Engine
- **Personalized Without Sign-In** — Learns your taste locally on your device with zero Google account and zero cloud profiling.
- **Interests & Blocked Topics** — Add favorite interests or block topics and categories you never want recommended directly in **Settings**.
- **Balanced, Fresh Home Feed** — Focuses on your interests and fresh uploads instead of generic trending spam or old back-catalogue clutter.

### 🚫 100% Shorts-Free & Focus-Ready
- **Zero Shorts, Anywhere** — Shorts shelves and vertical doomscroll feeds are completely stripped out for intentional long-form watching.
- **Wellbeing Built In** — Focus-oriented browsing, hide-watched filters, and local watch-time controls.

### 🎬 Powerful Video Player
- **SponsorBlock Integration** — Automatically skips sponsors, intros, outros, and self-promo segments.
- **Background Play & PiP** — Keep audio playing with your screen off or watch in Picture-in-Picture mode.
- **Full Playback Controls** — Up to **4K HDR**, codec selection, playback speed, captions/subtitles, audio tracks, screen lock, chapters, and collaboration channels.

### ⬇️ Built-In Downloader & Offline Library
- **Custom Quality & Fast Multi-Threading** — Choose exact resolution (`360p`–`4K`), format/codec, and parallel threads from a sleek dark quality picker.
- **Live Progress & Pause/Resume** — Track live download percentages and pause or resume directly in **Library → Downloads**, plus a downloaded checkmark lock inside the player.
- **Offline Auto-Play** — Automatically plays the next downloaded video when the current one finishes.
- **All-in-One Library** — Quick access to **History**, **Downloads**, **Watch Later**, and **Playlists**.

### 📺 Account-Free Subscriptions & In-App Updates
- **Local Subscriptions** — Follow channels without logging in, browse latest uploads in **Subs**, and sort any channel by **Latest**, **Popular**, or **Oldest**.
- **Built-In Updater** — Check and download official stable or pre-release updates directly inside the app from GitHub Releases.

---

## 📥 Download

<p align="center">
  <a href="https://github.com/muhammadmarowan/FedoraTube/releases/latest">
    <img src="https://img.shields.io/badge/Download_Latest_APK-GitHub_Releases-0072EF?style=for-the-badge&logo=github&logoColor=white" alt="Download Latest APK" />
  </a>
</p>

Choose the right APK for your device (**Android 8.0+** required):

- **`arm64-v8a`** *(Recommended)* — Modern 64-bit Android phones & tablets
- **`armeabi-v7a`** — Older 32-bit ARM Android devices
- **`universal`** — Compatible with all Android architectures
- **`x86_64` / `x86`** — Chromebooks & Android emulators

---

## 🔒 Privacy

FedoraTube is **100% private and local-first**:
- **No account required** — never asks for a Google or YouTube login.
- **Zero ads, zero analytics, zero telemetry, and zero crash trackers.**
- **Stays on your device** — watch history, subscriptions, downloads, playlists, and recommendations are stored locally and never leave your phone unless you export a backup or sync over your own local network.

Read the complete privacy policy in **[privacy.md](privacy.md)**.

---

## 🛠️ Build from Source

```bash
git clone https://github.com/muhammadmarowan/FedoraTube.git
cd FedoraTube
./gradlew :app:assembleGithubRelease
```

Built APKs are generated in `app/build/outputs/apk/github/release/`.

---

## 🤝 Credits & Feedback

- Created by **[Muhammad Marowan](https://github.com/muhammadmarowan)**
- Powered by **[NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor)** & AndroidX Media3
- Report bugs or suggest features via **[GitHub Issues](https://github.com/muhammadmarowan/FedoraTube/issues)** or **Settings → About → Report a problem** in the app.

---

## 📄 License

Distributed under the **[GNU General Public License v3.0 (GPLv3)](License)**.  
All source code and modifications remain free and open source.

<div align="center">
  <sub>Copyright © 2026 <strong>FedoraTube Contributors</strong></sub>
</div>
