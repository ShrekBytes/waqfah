# Full audit — app on a device, code, and repository

- **Date:** 2026-12-26 · **Audited code:** `59081f9` (2.4.1)
- **Device:** POCO X3 NFC, Android 15 custom ROM. Tested with the `fdroid` debug build; the Play install on the phone was left alone.
- **Baseline:** 248 unit tests, 38 instrumented tests (on the device), `lintPlayDebug` (0 errors) and the R8 release build all pass.
- **Verification:** a second, independent pass tried to disprove every finding. All six "fix first" bugs held; four proposed fixes and several details were corrected, and the text below is the corrected version.
- **Status:** the six "fix first" findings are fixed on `fix/audit-findings` and re-checked on the same device. The medium findings were re-verified by a second pass and worked through on `fix/audit-mediums`; the Medium table gives the status of each. Six low findings are fixed and marked below; the rest are open. The clean-up done alongside changes no behaviour; see the end.

**Evidence labels.** *Reproduced*: seen on the device. *Code*: confirmed by reading the code. *Traced*: reported by a code-tracing pass and not independently re-checked.

## Fix first

| # | Finding | Evidence |
| --- | --- | --- |
| 1 | A stale "Mark Read" pill deletes read progress | Reproduced |
| 2 | Some monitored apps can never trigger | Reproduced |
| 3 | Monitoring stops after every app update | Reproduced |
| 4 | Double-tapping a saved ayah, or most back arrows, crashes the app | Reproduced |
| 5 | Onboarding cannot be finished in landscape or at 200% font | Reproduced |
| 6 | Settings says "Waqfah is active" when it is not running | Reproduced |

### 1. A stale "Mark Read" pill deletes read progress

`ui/reading/ReadingSession.kt`, `markCurrentRead()` and the `init` collectors.

Home and the pause both open on the first unread ayah. Mark it read on the pause and return to Home: Home still offers "Mark Read". Tapping it runs the toggle against the database, so it *removes* the read, and the pill does not change. Observed: `read_verses` went from `1,2` to `1`.

A session listens for progress resets and bookmark changes, but not for reads made by another session. **Fix:** also collect a read-changed signal (`ReadingProgressRepository.readCount`, which Room re-emits on every write; de-duplicating it would miss a mark plus an unmark) and refresh `isMarkedRead` and `isCompleted` under the mutex. Test with two sessions, like `bookmark_saveOnOneSession_landsOnTheOther_bothDirections`.

### 2. Some monitored apps can never trigger

`detection/AppMonitorService.kt`, `indirectEntryClasses()`.

The probe collects activities that accept share or view intents, then exempts the launcher activity by name. For an app launched through an `<activity-alias>`, `getLaunchIntentForPackage` returns the alias name while usage events report the target class. If the target also accepts share or view intents it stays in the indirect set. Observed: a plain launcher open of a monitored app with this structure logged `Skipping … — indirect entry`, and no pause appeared.

Telegram-based apps (alias `DefaultIcon`, target `LaunchActivity`) and Google Calendar have this structure too. The mirror case also exists: a share target declared as an alias (Facebook, Gmail, LinkedIn) is stored under its alias name, so sharing into it is not recognised as an indirect entry.

**Fix:** exempt the resolved target of every launcher activity in the package. Resolving share aliases too would fix the mirror case, but it newly suppresses classes in several apps and could stop one that passes through such a class on launch, so it is left open. Extract the set-building as a pure function so the JVM suite can pin it.

### 3. Monitoring stops after every app update

`AndroidManifest.xml` (`BootReceiver`), `detection/BootReceiver.kt`.

An update kills the service and nothing restarts it until the user opens Waqfah or reboots. Observed: service running, `adb install -r`, no process 6 s later. **Fix:** also accept `MY_PACKAGE_REPLACED` in `BootReceiver`; the start-only `BOOT` rule already fits.

### 4. Double-tapping a saved ayah, or most back arrows, crashes the app

`ui/navigation/WaqfahNavDisplay.kt`, every `removeLastOrNull()`.

Observed: `IllegalArgumentException: NavDisplay backstack cannot be empty`. Two taps pop the list and then `Main`. Every back arrow one level below the main tabs has the same fault, deeper screens skip a level, and two queued system-back presses can also empty the stack. `push` has a double-tap guard; pops have none. **Fix:** one `pop()` helper that only pops while the calling destination is still on top, and never the last entry.

### 5. Onboarding cannot be finished in landscape or at large font sizes

`ui/onboarding/OnboardPermissionsScreen.kt`, `OnboardingComponents.kt`.

The permissions step does not scroll. In landscape the first Grant button is a sliver, "Display over other apps" is off-screen, and Continue stays disabled. Portrait at 200% font fails the same way; 130% fits. The welcome screen was suspected too but fits on this device. **Fix:** `verticalScroll` in `OnboardPermissionsScreen` only. The shared scaffold must not scroll: the app-choice step is a `LazyColumn`.

### 6. Settings says "Waqfah is active" when it is not running

`ui/settings/SettingsViewModel.kt`, `ui/settings/SettingsScreen.kt`.

`isActive` is only the stored toggle. Observed with the overlay permission revoked: switch on, no service. The same happens after restoring a backup to a new phone, where onboarding is skipped but permissions are missing. **Fix:** check `hasRequiredPermissions()` on resume and say so in the row, with a separate row that opens Permissions.

## Medium

| Finding | Where | Evidence | Status |
| --- | --- | --- | --- |
| Switches have no TalkBack name: the switch is separate from its title. Make the whole row toggleable. | `SettingsControls.kt`, `SettingsToggleRow`, `PermissionToggleRow` | Reproduced | Fixed |
| Share has no in-flight guard. A second tap wipes the staging folder and opens a second chooser. | `ShareImageSender.kt` | Code | Fixed |
| The app list is scanned once per activity, so an app installed later is missing until the activity is finished; rotation does not help. | `AppsViewModel.kt`; `NavDisplay` has no ViewModel decorator | Code | Fixed |
| An app-open event stamped just before a poll window ends but delivered later is lost, so the pause is missed. Probably rare; not measured. | `MonitorSession.kt` | Traced | Open: rare, and the fix complicates the poll loop |
| Android cloud backup is deferred while the foreground service runs, so a restore can miss progress and bookmarks. | manifest, `allowBackup` | Traced | Open: `backupInForeground` lets the system stop the app for a backup, so it needs a device test that the monitor comes back |
| Text contrast is below WCAG AA in the light themes (muted text 3.43:1 in Light and 3.75:1 in Stone, most accents 3.6–4.5:1). `inkSoft` (about 2:1, also in Dark) is used for real text in four places. | `Color.kt` | Code | Fixed: darker light-theme accents and muted text, pinned by `PaletteContrastTest` |
| Row text has no `weight(1f)`, so long labels squeeze out the stepper, chevron or buttons. | `InlineField`, `SettingsNavRow`, `TranslationsScreen.kt` | Code | Fixed, with the reset-progress row and the translation link rows |
| The Bengali tour names English labels ("Mark Read", "Settings > Reading & display") that the Bengali interface does not show. | `values-bn/strings.xml`: `tour_t_mark_body`, `tour_t_move_body`, `tour_set_hint`, `tour_p5_body` | Code | Fixed, with four more label mismatches |
| Swipe previews go stale when the bookmark collection changes elsewhere. | `ReadingSession.kt`, bookmark collector | Code | Fixed. On the Bookmarks tab the peeked ayah itself could be wrong |
| With the share and bookmark buttons hidden in Advanced, TalkBack is offered neither action: the long-press has no semantic action. | `ReadingCard.kt` | Code | Fixed, for the arrows too |
| Tour pages and the bookmarks empty state do not scroll. | `FeatureTourOverlay.kt`, `BookmarkEmptyState.kt` | Traced | Fixed. The practice pages still leave the card little height in landscape |

## Low

- The call check matches "call" anywhere in the full class name, package included, so unrelated apps can match and never trigger (every Viber class matches "voip"). Match the simple class name, and exclude "caller". `TriggerDecision.kt` (code) — **Fixed**
- No DataStore corruption handler: an unreadable preferences file would crash every launch. `SettingsRepository.kt` (code) — **Fixed**
- The Bookmarks list puts every id in one `IN (…)`; 1,000 or more bookmarks should exceed SQLite's limit on Android 9–11. `QuranDaos.kt` (code) — **Fixed**
- `quran_core.db` (12.4 MB) is included in backups although it is recreated from assets. `backup_rules.xml`, `data_extraction_rules.xml` (code)
- Download URLs point at the mutable `main` branch while checksums are pinned in the app, so editing a published translation breaks its download in every installed version. Pin a tag or commit. `TranslationModels.kt` (code) — **Fixed**
- A screen-off during the 1 s poll delay lets one more window run after `reset()`. `MonitorSession.kt` (code)
- Permission rows call `startActivity` unguarded; `launchExternal` exists for this. (code)
- Uninstalled monitored apps stay counted and cannot be removed. `SettingsViewModel.kt` (traced)
- Deleting a translation can leave its `-wal` and `-shm` files if the database was not open in this process. `TranslationRepository.kt` (traced)
- On Android 9–12L the monitor notification and the download error use the system language. (traced)
- With the mode set to Bookmarks, Home's completion popup can overwrite that mode. `ReadingSession.kt` (code) — **Fixed**
- A finished tour reopens on its last page. `TourSession.kt` (code)
- In landscape the app-choice list in onboarding is shorter than one row; Continue still works. `OnboardChooseAppsScreen.kt` (reproduced)
- Arabic ayah counts always use "آية", which is wrong when the last two digits are 03–10. `ReadingFormatting.kt` (code) — **Fixed**
- The cooldown stepper moves one minute per tap, so 30 to Off takes 30 taps. `AppsScreen.kt` (reproduced)

## Decisions for the maintainer

- **Contact address — decided:** `waqfah@shrekbytes.dev` everywhere live. F-Droid's own metadata still lists the old address and needs a merge request there.
- **Donation link — decided:** it stays in both flavours. Google's Payments policy allows it while donating unlocks nothing in the app; see `docs/submissions/play-submission.md` §4.
- **Taisirul Quran — decided:** no change.
- **Privacy policy text.** Neither copy mentions bookmarks or that downloads come from GitHub. The hosted page has no Arabic, and still carries `data-page-node-id` editor attributes.
- **Store screenshots.** 1 and 3 predate the Bookmarks tab and share button. 2 shows a personal app list.
- **Attribution.** The in-app credits name the Quranic Universal Library; the README and store text credit only Tanzil.
- **CI.** No `concurrency` group (listing-only pushes each run the full pipeline), no `permissions:` block, no timeout on `build`, and actions pinned by tag rather than commit.
- **GitHub labels.** `needs-triage` and `ready-for-human` are documented but do not exist.

## Checked and sound

- Core loop on the device: trigger within about half a second, "Open <app>" and Back both fall through, quick switch-back and cooldown stay quiet, next open shows the next unread ayah.
- Arabic interface and right-to-left layout; landscape pause; share file deleted after the sheet closes.
- Monitor cost: the installed Play build used 15 s of CPU in 11.5 h.
- No secrets found in tracked files or history. Only `MainActivity` is exported. Downloads are HTTPS and checksum-verified.
- String files match on keys and format arguments. Migrations preserve user data.

## Clean-up done with this audit

No behaviour change: removed unused imports and two dead parameters, corrected comments and docs that contradicted the code, moved the three store-submission notes to `docs/submissions/`, deleted two unreferenced images, and tidied `.gitignore` (now covers `*.apk`, `*.aab`, `*.p12`).
