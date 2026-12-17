<div align="center">

<img src="docs/images/banner.png" alt="D-Zelo: open-source Android downloader for video and audio" width="100%">

<br>

[![Latest release](https://img.shields.io/github/v/release/Torevar4X/D-zelo?style=for-the-badge&color=CCFF00&labelColor=14171B&label=Release)](https://github.com/Torevar4X/D-zelo/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Torevar4X/D-zelo/total?style=for-the-badge&color=CCFF00&labelColor=14171B)](https://github.com/Torevar4X/D-zelo/releases)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-CCFF00?style=for-the-badge&labelColor=14171B)](LICENSE)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-CCFF00?style=for-the-badge&logo=android&logoColor=white&labelColor=14171B)](#-install)

**Save video and audio from thousands of sites, straight to your Android phone.**<br>
Free and open source, with no ads and no tracking.

[**⬇ Download the latest APK**](https://github.com/Torevar4X/D-zelo/releases/latest/download/D-Zelo-arm64-v8a.apk)
&nbsp;·&nbsp;
[All releases](https://github.com/Torevar4X/D-zelo/releases)
&nbsp;·&nbsp;
[Report a bug](https://github.com/Torevar4X/D-zelo/issues)

</div>

---

## ✨ Features

<img src="docs/images/features.png" alt="D-Zelo features" width="100%">

- **Share to download.** Share a link from any app to D-Zelo and the download starts.
- **Video up to 4K.** Choose MP4 or WEBM at 480p, 720p, 1080p, 1440p, 2160p, or the best quality available.
- **Audio only.** Extract the audio as MP3 or M4A.
- **Playlists.** Download a whole playlist in one batch.
- **Subtitles.** Embed captions inside the video file.
- **Background downloads.** A notification shows progress while you use other apps.
- **History and defaults.** See past downloads, and save your preferred format and quality.
- **Three languages.** English, Kurdî (Kurmancî) and العربية.

## 🚀 How it works

<img src="docs/images/how-it-works.png" alt="Paste or share a link, pick format and quality, download" width="100%">

## 📲 Install

1. Open the [latest release](https://github.com/Torevar4X/D-zelo/releases/latest) on your phone.
2. Download the APK that matches your device:

   | File | For |
   |---|---|
   | `D-Zelo-arm64-v8a.apk` | **Most phones** (64-bit, roughly 2017 and newer) |
   | `D-Zelo-armeabi-v7a.apk` | Older 32-bit phones |
   | `D-Zelo-x86_64.apk` | Emulators and x86 Chromebooks |

3. Open the file. If Android asks, allow your browser to **install unknown apps**.
4. Play Protect may warn that the app is unrecognized because it isn't on Google Play. Tap **More details → Install anyway**.

> [!TIP]
> Each release includes a `SHA256SUMS.txt` file. To check that your download wasn't tampered with, compare its hash with the one listed there:
> `certutil -hashfile D-Zelo-arm64-v8a.apk SHA256` (Windows) or `sha256sum D-Zelo-arm64-v8a.apk` (Linux/macOS).

## 🛠️ Build from source

**You'll need:** [Android Studio](https://developer.android.com/studio) (latest stable) or JDK 21 and the Android SDK.

```bash
git clone https://github.com/Torevar4X/D-zelo.git
cd D-zelo
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

The debug APKs are written to `app/build/outputs/apk/debug/`.

<details>
<summary><b>Signed release builds</b></summary>

<br>

Create a keystore, then add these lines to `local.properties` in the project root. That file is git-ignored, so it is never committed.

```properties
RELEASE_KEYSTORE_PATH=C:/path/to/your-key.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

```bash
./gradlew assembleRelease
```

The build also reads `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` from environment variables. The CI workflow uses those.

</details>

<details>
<summary><b>Publishing a release (maintainers)</b></summary>

<br>

Releases are built by [GitHub Actions](.github/workflows/release.yml). Bump `versionCode` and `versionName` in `app/build.gradle.kts`, commit, then push a matching tag:

```bash
git tag v1.1
git push origin v1.1
```

The workflow builds signed APKs for each CPU architecture, writes the checksums and publishes the GitHub Release. It needs the repository secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

</details>

## 🧩 Built with

| | |
|---|---|
| **UI** | Kotlin · Jetpack Compose · Material 3 |
| **Download engine** | [youtubedl-android](https://github.com/JunkFood02/youtubedl-android), which runs [yt-dlp](https://github.com/yt-dlp/yt-dlp) and [FFmpeg](https://ffmpeg.org/) |
| **Storage** | Room (download history) |
| **Networking** | OkHttp · Retrofit · Moshi |
| **Images** | Coil |

## 🔐 Permissions

| Permission | Why |
|---|---|
| Internet, network state | To fetch media |
| Foreground service, wake lock | To keep downloads running in the background |
| Notifications | To show download progress |
| Storage (Android 9 and older only) | To save files to your device |

D-Zelo has no analytics, no ads and no accounts.

## 🤝 Contributing

Bug reports, translations and pull requests are welcome. For anything larger than a small fix, please [open an issue](https://github.com/Torevar4X/D-zelo/issues) first so we can discuss it.

## ⚖️ Disclaimer

D-Zelo is a tool. Download only content you own or have permission to download, and follow the terms of service of the sites you use. The authors are not responsible for misuse.

## 📄 License

D-Zelo is free software, released under the **[GNU General Public License v3.0](LICENSE)**. You can use, study, share and modify it. If you distribute a modified version, you must release its source under the same license.

It builds on [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) (GPL-3.0), [yt-dlp](https://github.com/yt-dlp/yt-dlp) (Unlicense) and [FFmpeg](https://ffmpeg.org/) (LGPL/GPL).

### Name and logo

The GPL covers the code, not the brand. The **D-Zelo** name and logo belong to the project's author and are not licensed for use in other apps.

As allowed by sections 7(c) and 7(e) of the GPL-3.0, if you publish your own build or a fork, you must:

- give it a different name and icon, and don't present it as D-Zelo or as an official release;
- change the application ID (`com.zelloD`), so it can't be mistaken for an update to the official app.

Official builds are only published on [GitHub Releases](https://github.com/Torevar4X/D-zelo/releases) and [d-zelo.vercel.app](https://d-zelo.vercel.app), and are signed with the project's release key.

<div align="center">
<br>
<img src="docs/images/icon.png" width="72" alt="D-Zelo icon">
<br>
<sub>Made with 💚 for the open-source community</sub>
</div>
