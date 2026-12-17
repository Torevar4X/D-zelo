<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/b7be9723-8f5b-47d7-88ca-610233e83254

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device

## Download

Get the latest APK from [Releases](https://github.com/Torevar4X/D-Zelo/releases/latest).
Most phones need `D-Zelo-arm64-v8a.apk`; older 32-bit phones need `D-Zelo-armeabi-v7a.apk`.

## License

D-Zelo is free software, licensed under the [GNU General Public License v3.0](LICENSE).

It uses [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) (GPL-3.0),
which bundles [yt-dlp](https://github.com/yt-dlp/yt-dlp) and [FFmpeg](https://ffmpeg.org/).
