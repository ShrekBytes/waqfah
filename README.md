<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Waqfah app icon">
</p>

<h1 align="center">Waqfah</h1>

<p align="center">
  <img src="docs/img/showcase.webp" width="21%" alt="Demo: YouTube is tapped, Waqfah shows an ayah first, Mark Read and then Open YouTube are tapped, and YouTube opens">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="76.4%" alt="Waqfah banner: ayah 94:5 in Arabic script, above the name and the line A pause before the apps you choose">
</p>

<p align="center">
  Download the demo with sound:
  <a href="docs/videos/waqfah-en.mp4?raw=true">English</a> ·
  <a href="docs/videos/waqfah-bn.mp4?raw=true">বাংলা</a> ·
  <a href="docs/videos/waqfah-ar.mp4?raw=true">العربية</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-AGPL_v3-skyblue?style=for-the-badge" alt="License: AGPL v3">
  <img src="https://img.shields.io/badge/platform-Android%209%2B-3DDC84?style=for-the-badge&logo=android" alt="Platform: Android 9 or newer">
  <a href="https://f-droid.org/packages/dev.shrekbytes.waqfah.fdroid/"><img src="https://img.shields.io/f-droid/v/dev.shrekbytes.waqfah.fdroid?style=for-the-badge&logo=f-droid&label=F-Droid" alt="F-Droid: latest published version"></a>
  <a href="https://play.google.com/store/apps/details?id=dev.shrekbytes.waqfah"><img src="https://img.shields.io/badge/Get_it_on-Google_Play-01875f?style=for-the-badge&logo=googleplay&logoColor=white&labelColor=2D2D2D" alt="Google Play listing for Waqfah"></a>
</p>

**Waqfah** (وقفة — "a pause") shows a single Quranic ayah before the apps you
choose. When you open a monitored app — a social network, a game, a
calculator, any app at all — Waqfah's reading screen appears first. Read the
ayah or skip it, continue into the app exactly where you left off, and get on
with your day.

That's the whole idea. Waqfah isn't trying to stop you from doing anything,
fix a habit, or change how you use your phone. It fits Quran into the day you
already have — one ayah at a time, without asking you to build a new routine.

- **A pause, never an obstacle.** Waqfah never blocks, limits, or nags.
- **Private by design.** Your data never leaves your device.
- **Set up once.** Pick your apps, and you're done.

## Features

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="24%" alt="You choose which apps: YouTube, Facebook, WhatsApp, Reddit, Chrome and Discord ticked in the Apps list">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="24%" alt="Understand what you read: the same ayah with English aids in a dark theme and Bengali aids in a light one">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="24%" alt="Pick up where you left off: the surah list with 64 of 286 ayahs read in Al-Baqarah">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="24%" alt="Keep and share the ayahs you love: two ayahs as shareable images, beside the bookmark and share buttons">
</p>

**Reading**

- Read in order — Waqfah always resumes at your lowest unread ayah — or dip
  in randomly. Progress is tracked across all 6,236 ayat.
- Indopak or Uthmani script, two bundled Arabic fonts, adjustable text size.
- Pronunciation and translation are each set independently to English, Bengali
  or off, and surah names to English, Bengali or Arabic. English and Bengali
  translations are built in, with more available as downloads.
- Save any ayah to Bookmarks. Saved ayahs are a reading mode of their own,
  walked in Quran order, and the pause screen can follow them too.
- Share an ayah as an image.
- Browse any surah, see your per-surah progress, jump to any ayah — your
  reading position stays where it was.

**The pause**

- You choose exactly which apps get a pause.
- A per-app cooldown — or Off — sets the gap before the same app is paused
  again.
- One reading screen per app open — never during calls, never on quick
  switch-backs. Share-sheet and "Open with" entries never count.
- Skipping is one tap, and never held against you.

**Look and feel**

- Seven themes, five accent colours — every theme but Stone takes the picker.
- English, Bengali or Arabic interface, or follow the system language.

<p align="center">
  <img src="docs/img/reading-light.png" width="16%" alt="The reading screen in the Light theme: warm off-white paper with a sage accent, pronunciation and an English translation under the ayah">
  <img src="docs/img/reading-arabic-only.png" width="16%" alt="The reading screen in the Material Dark theme with both aids off: Arabic script alone on an accent-tinted near-black page">
  <img src="docs/img/reading-bengali.png" width="16%" alt="The Stone theme with the interface, surah name and both aids all set to Bengali: Bengali pronunciation and translation under the ayah, and the surah name and ayat count in Bengali">
  <img src="docs/img/pause-matte-black.png" width="16%" alt="The pause appearing over Chrome in the Matte Black theme, with Mark Read and Open Chrome buttons">
  <img src="docs/img/appearance-material-light.png" width="16%" alt="Settings in the Material Light theme: seven theme choices and five accent swatches, with Material Light and Sage selected">
  <img src="docs/img/bookmarks-dark.png" width="16%" alt="The Bookmarks tab in the Dark theme showing a saved ayah with the bookmark ribbon filled">
</p>

## Getting started

1. **Install and open.** Choose your pronunciation and translation languages.
2. **Pick your apps.** How long Waqfah waits before showing again for the same
   app is one setting, under *Settings > Manage monitored apps*.
3. **Grant two permissions** through Android's own screens — what each one
   does is described under [Permissions](#permissions) below. Done.

A short tour then walks you through your first reading on the Home tab —
skippable.

Onboarding also suggests two settings — *unrestricted battery* and
*notifications* — that keep the monitor reliable. They're optional:
declining them never blocks anything.

## Download

- **F-Droid** — [published](https://f-droid.org/packages/dev.shrekbytes.waqfah.fdroid/).
  Install it through the F-Droid client, or download the APK from the package
  page, which always shows the current version.
- **Google Play** — [published](https://play.google.com/store/apps/details?id=dev.shrekbytes.waqfah).
  Install it straight from the listing, or [build it yourself](#development).

The F-Droid and Play builds are separate — signed by different keys and
installed side by side, but one can't update the other. Switching between
them means reinstalling, and each keeps its own data.

## Privacy

Waqfah collects nothing and sends nothing anywhere.

- No ads, analytics, trackers, or accounts.
- Everything — monitored apps, reading progress, preferences — stays on your
  device.
- The only network traffic is a translation download you explicitly start:
  fetched over HTTPS from the
  [waqfah-translations][translations-repo] repository and verified against a
  pinned SHA-256 checksum.
- No accessibility or screen-content permissions — Waqfah cannot see inside
  other apps.
- One honest exception: with Android's device backup turned on, Android
  itself includes Waqfah's data in your backup. Waqfah never sends anything
  anywhere.

## Permissions

Two permissions are asked during onboarding — nothing more:

- **Usage access** — to know which app moved to the foreground, so the
  reading screen appears at the right moment. Waqfah learns nothing beyond
  which app that is — never what's shown in it.
- **Display over other apps** — so the reading screen can appear over the
  app that's opening.

Two more are recommended, but optional and never required:

- **Unrestricted battery** *(a system setting)* — keeps battery managers
  from stopping the background monitor.
- **Notifications** — keeps the monitor's silent, lowest-priority
  notification visible on Android 13+.

<p align="center">
  <img src="docs/img/onboarding_permissions.png" width="32%" alt="Waqfah's in-app permissions screen: Usage access and Display over other apps listed under Required, and unrestricted battery and notifications under Recommended">
</p>

The rest Android grants on its own, each with a single purpose:

- **Internet** — downloading optional translations you explicitly choose.
- **Run at startup** — restarting the monitor after a reboot or an app
  update, but only if Waqfah is toggled on and its permissions are still
  granted.
- **Foreground service** — Android's required mechanism for the continuous
  background monitor, running behind a silent notification.

## Contributing

Bug reports, feature ideas, and pull requests are welcome — please open an
issue first for larger changes. If you want to work on the code,
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) is the map to start from.

- **Issue tracker:** [github.com/ShrekBytes/waqfah/issues](https://github.com/ShrekBytes/waqfah/issues)
- **Contact:** [waqfah@shrekbytes.dev](mailto:waqfah@shrekbytes.dev)
- **Translate the interface:** copy
  `app/src/main/res/values/strings.xml` into a new
  `values-<language-code>/` folder, translate, and open a pull request.
- **Contribute a translation database:** see
  [docs/TRANSLATIONS.md](docs/TRANSLATIONS.md) for the file format and
  verification rules.

## Development

Built with Kotlin and Jetpack Compose (Material 3), Room + DataStore, and
Hilt. Requirements: Android SDK platform 37 and AGP 9.x-compatible tooling,
such as a current Android Studio. minSdk 28 (Android 9) · targetSdk 37.

```bash
./gradlew :app:assemblePlayDebug      # Play debug APK
./gradlew :app:assembleFdroidDebug    # F-Droid debug APK
./gradlew :app:assemblePlayRelease    # Play release APK
./gradlew :app:testPlayDebugUnitTest  # unit tests
```

Two flavours — `play` and `fdroid`, one per store channel. Every variant
task is prefixed with them, so `assembleDebug` and `testDebugUnitTest` no
longer exist. Release signing is documented in
[docs/RELEASING.md](docs/RELEASING.md).

## Credits

Waqfah's own code is AGPL-3.0, and it builds on the work of others:

- **Amiri** and **Digital Khatt Indopak** — the two bundled Arabic fonts
  (Uthmani and Indopak), under SIL OFL 1.1. Their full licence texts ship
  inside the app, as the licence requires.
- **Tanzil Project** — the Quran text and the bundled translations (Sahih
  International in English, Muhiuddin Khan in Bengali), used under Tanzil's
  terms with attribution and a link to [tanzil.net](https://tanzil.net),
  credited again on the in-app Gratitude screen.

## License

Waqfah is free software: licensed under the
[GNU Affero General Public License v3.0](LICENSE).

[translations-repo]: https://github.com/ShrekBytes/waqfah-translations
