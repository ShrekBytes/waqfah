<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="76.4%" alt="Waqfah banner: ayah 94:5 in Arabic script, above the name and the line A pause before the apps you choose">
  <img src="docs/img/showcase.webp" width="21%" alt="Demo: YouTube is tapped, Waqfah shows an ayah first, Mark Read and then Open YouTube are tapped, and YouTube opens">
</p>

<p align="center">
  <a href="https://f-droid.org/packages/dev.shrekbytes.waqfah.fdroid/"><img src="https://img.shields.io/f-droid/v/dev.shrekbytes.waqfah.fdroid?style=for-the-badge&logo=f-droid&label=F-Droid" alt="F-Droid: latest published version"></a>
  <a href="https://play.google.com/store/apps/details?id=dev.shrekbytes.waqfah"><img src="https://img.shields.io/badge/Get_it_on-Google_Play-01875f?style=for-the-badge&logo=googleplay&logoColor=white&labelColor=2D2D2D" alt="Google Play listing for Waqfah"></a>
</p>

**Waqfah** (وقفة, "a pause") shows you one Quran ayah before the apps you
choose. Open YouTube, a game or anything else you picked, and an ayah appears
first. Read it or skip it, and your app opens as usual.

It doesn't block apps or set limits. It brings a little Quran into the day you
already have.

## Download

For Android 9 or newer.

- [**F-Droid**](https://f-droid.org/packages/dev.shrekbytes.waqfah.fdroid/),
  through the F-Droid client or as an APK from the package page
- [**Google Play**](https://play.google.com/store/apps/details?id=dev.shrekbytes.waqfah)
- Or [build it yourself](#development)

Pick one and stay with it. The two builds are separate apps, so neither can
update the other, and your progress does not carry over.

## Features

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="24%" alt="You choose which apps: YouTube, Facebook, WhatsApp, Reddit, Chrome and Discord ticked in the Apps list">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="24%" alt="Understand what you read: the same ayah with English aids in a dark theme and Bengali aids in a light one">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="24%" alt="Keep and share the ayahs you love: two ayahs as shareable images, beside the bookmark and share buttons">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="24%" alt="Make it yours: the reading screen in three themes, above the theme and accent colour choices">
</p>

**Reading**

- Read in order, starting from your first unread ayah, or at random. Progress is
  tracked across all 6,236 ayahs.
- Indopak or Uthmani script, two bundled Arabic fonts, adjustable text size.
- Pronunciation and translation in English or Bengali, each of which can be
  turned off. One translation per language is built in, and others in the same
  two languages can be downloaded.
- Surah names in English, Bengali or Arabic.
- Bookmark any ayah, and choose to see only your bookmarks before your apps.
- Share an ayah as an image.
- Browse any surah, see your progress in each, and jump to any ayah without
  losing your place.

**The pause**

- After a pause, the same app stays quiet for 30 minutes by default. Change
  the wait, or turn it off, under *Settings > Manage monitored apps*.
- Waqfah stays quiet during calls, when you quickly switch back to an app, and
  when you share or open a file into one.
- Skipping is one tap. When you read in order, a skipped ayah comes back until
  you mark it read.

**Look and feel**

- Seven themes and five accent colours.
- English, Bengali or Arabic interface, or follow the system language.

## Getting started

1. **Install and open.** Choose your pronunciation and translation languages.
2. **Pick your apps** — the ones you want a pause before.
3. **Grant two permissions** through Android's own screens.
   [Permissions](#permissions) explains them, and the two optional ones.

A short tour, which you can skip, then walks you through your first reading.

**Not working?** Two phone settings are the usual cause:

- **Nothing appears on a Xiaomi, Redmi or POCO** (MIUI or HyperOS): in Waqfah's
  *Other permissions*, turn on *Open new windows while running in the
  background*.
- **Usage access won't turn on** (APK installed from a browser, Android 13 or
  newer): open Waqfah's *App info*, tap *⋮* and choose *Allow restricted
  settings*, then grant it again.

More fixes are in the app, under *Settings > FAQ & troubleshooting*.

## Privacy

Waqfah has no ads, analytics, trackers, or accounts, and sends nothing
anywhere.

- Your monitored apps, reading progress and preferences stay on your device. The
  exception: with Android's device backup turned on, Android itself includes
  them in your backup.
- The only network traffic is a translation download you explicitly start:
  fetched over HTTPS from the
  [waqfah-translations][translations-repo] repository and verified against a
  pinned SHA-256 checksum.
- No accessibility or screen-content permissions — Waqfah cannot see inside
  other apps.

## Permissions

Waqfah requires two permissions:

- **Usage access** — to know which app moved to the foreground, so the
  reading screen appears at the right moment. Waqfah learns nothing beyond
  which app that is — never what's shown in it.
- **Display over other apps** — so the reading screen can appear over the
  app that's opening.

Two more are recommended, but optional:

- **Unrestricted battery** *(a system setting)* — keeps battery managers
  from stopping the background monitor.
- **Notifications** — keeps the monitor's silent, lowest-priority
  notification visible on Android 13+.

Android grants the rest automatically: internet (translation downloads), run at
startup, and foreground service (the background monitor).

## Contributing

Bug reports, feature ideas, and pull requests are welcome. Please
[open an issue](https://github.com/ShrekBytes/waqfah/issues) first for larger
changes. If you want to work on the code,
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) is the map to start from.

- **Contact:** [waqfah@shrekbytes.dev](mailto:waqfah@shrekbytes.dev)
- **Translate the interface:** copy
  `app/src/main/res/values/strings.xml` into a new
  `values-<language-code>/` folder, translate, and open a pull request. We'll
  add the language to the app's picker.
- **Contribute a translation database:** see
  [docs/TRANSLATIONS.md](docs/TRANSLATIONS.md) for the file format and
  verification rules.

## Development

Built with Kotlin and Jetpack Compose (Material 3), Room + DataStore, and
Hilt. You need Android SDK platform 37 and a JDK, 17 or newer. A current Android
Studio includes one. minSdk 28 (Android 9) · targetSdk 37.

```bash
./gradlew :app:assemblePlayDebug      # Play debug APK
./gradlew :app:assembleFdroidDebug    # F-Droid debug APK
./gradlew :app:assemblePlayRelease    # Play release APK
./gradlew :app:testPlayDebugUnitTest  # unit tests
```

There are two flavours, `play` and `fdroid`, one per store channel, and variant
tasks are prefixed with them. Release signing is documented in
[docs/RELEASING.md](docs/RELEASING.md).

## Credits

Waqfah builds on the work of others:

- **Amiri** and **Digital Khatt Indopak** — the two bundled Arabic fonts
  (Uthmani and Indopak), under SIL OFL 1.1.
- **Tanzil Project** — the Uthmani Quran text and the bundled translations (Sahih
  International in English, Muhiuddin Khan in Bengali), used under Tanzil's
  terms with attribution and a link to [tanzil.net](https://tanzil.net),
  credited again on the in-app Gratitude screen.
- **Quranic Universal Library** — credited in the app for translations, scripts
  and fonts: [qul.tarteel.ai](https://qul.tarteel.ai/).

## License

Waqfah is free software: licensed under the
[GNU Affero General Public License v3.0](LICENSE).

[translations-repo]: https://github.com/ShrekBytes/waqfah-translations
