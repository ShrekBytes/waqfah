package dev.shrekbytes.waqfah.ui.navigation

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.shrekbytes.waqfah.ui.components.WaqfahTab
import dev.shrekbytes.waqfah.ui.about.AboutScreen
import dev.shrekbytes.waqfah.ui.about.DonateScreen
import dev.shrekbytes.waqfah.ui.about.FaqScreen
import dev.shrekbytes.waqfah.ui.about.GratitudeScreen
import dev.shrekbytes.waqfah.ui.about.PrivacyPolicyScreen
import dev.shrekbytes.waqfah.ui.ayahpicker.GoToSurahScreen
import dev.shrekbytes.waqfah.ui.bookmarks.BookmarksListScreen
import dev.shrekbytes.waqfah.ui.main.MainScreen
import dev.shrekbytes.waqfah.ui.reading.BookmarksViewModel
import dev.shrekbytes.waqfah.ui.reading.ReadingViewModel
import dev.shrekbytes.waqfah.ui.onboarding.OnboardChooseAppsScreen
import dev.shrekbytes.waqfah.ui.onboarding.OnboardPermissionsScreen
import dev.shrekbytes.waqfah.ui.onboarding.OnboardReadingPrefsScreen
import dev.shrekbytes.waqfah.ui.onboarding.OnboardWelcomeScreen
import dev.shrekbytes.waqfah.ui.settings.apps.AppsScreen
import dev.shrekbytes.waqfah.ui.settings.display.ReadingDisplayScreen
import dev.shrekbytes.waqfah.ui.settings.advanced.AdvancedScreen
import dev.shrekbytes.waqfah.ui.settings.permissions.PermissionsRationaleScreen
import dev.shrekbytes.waqfah.ui.settings.permissions.PermissionsScreen
import dev.shrekbytes.waqfah.ui.settings.translations.TranslationsScreen
import dev.shrekbytes.waqfah.ui.tour.FeatureTourOverlay
import dev.shrekbytes.waqfah.ui.tour.FeatureTourViewModel
import dev.shrekbytes.waqfah.ui.tour.TourHost
import dev.shrekbytes.waqfah.ui.tour.tourVisible

@Composable
fun WaqfahNavDisplay(startDestination: WaqfahDestination) {
    // rememberWaqfahNavBackStack (rather than remember { mutableStateListOf(...) })
    // saves and restores the whole stack across rotation and process death —
    // without it, either would silently drop the user back to startDestination
    // no matter how deep into Settings they'd navigated. See Destinations.kt.
    val backStack = rememberWaqfahNavBackStack(startDestination)
    // Home-only shared ReadingViewModel: hoisted to Activity scope so Home +
    // GoTo screens (both inside MainActivity) see the same currentVerse.
    // TriggerActivity keeps its own separate instance via its own Activity.
    val sharedReadingViewModel: ReadingViewModel = hiltViewModel()

    // The same reasoning for the Bookmarks tab's session (ADR-0005): hoisted so
    // MainScreen's Bookmarks card and the Bookmarks list screen share ONE
    // instance. Built inside the list's own entry it would be a second session,
    // and a row tap would move a card the reader cannot see — the mistake #22's
    // signature warning is about.
    val bookmarksViewModel: BookmarksViewModel = hiltViewModel()

    // And for the tour's session: MainScreen shows the auto tour over Home,
    // and FAQ — a pushed destination outside MainScreen — shows a manually
    // started one. Both must be handed this one instance, so the gate's flags
    // (finished, dismissed this session) and the steps are shared; two
    // separate hiltViewModel() lookups would only agree by accident of scoping.
    val tourViewModel: FeatureTourViewModel = hiltViewModel()

    // Guards against rapid double-taps pushing the same destination twice —
    // the second tap would otherwise stack an identical screen that only
    // reveals itself as an extra back press. Data objects/classes compare by
    // value, so Main(HOME) and Main(SETTINGS) stay distinct.
    fun push(destination: WaqfahDestination) {
        if (backStack.lastOrNull() != destination) backStack.add(destination)
    }

    // The tour's translation deep link, from whichever screen hosts the tour.
    fun openTranslationSection() =
        push(ReadingDisplaySettings(scrollToSection = ReadingDisplaySettings.SECTION_TRANSLATION))

    // Slide offsets are physical, so "forward" flips in a right-to-left layout.
    val slideSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    NavDisplay(
        backStack = backStack,
        // Two queued presses can both arrive before the first recomposes.
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        transitionSpec = {
            slideInHorizontally { it * slideSign } togetherWith slideOutHorizontally { -it * slideSign }
        },
        popTransitionSpec = {
            slideInHorizontally { -it * slideSign } togetherWith slideOutHorizontally { it * slideSign }
        },
        predictivePopTransitionSpec = {
            slideInHorizontally { -it * slideSign } togetherWith slideOutHorizontally { it * slideSign }
        },
        entryProvider = entryProvider {
            entry<Welcome> {
                OnboardWelcomeScreen(onGetStarted = { push(OnboardReadingPrefs) })
            }
            entry<OnboardReadingPrefs> { key ->
                OnboardReadingPrefsScreen(
                    onBack = { backStack.popFrom(key) },
                    onContinue = { push(OnboardChooseApps) },
                )
            }
            entry<OnboardChooseApps> { key ->
                OnboardChooseAppsScreen(
                    onBack = { backStack.popFrom(key) },
                    onContinue = { push(OnboardPermissions) },
                )
            }
            entry<OnboardPermissions> { key ->
                OnboardPermissionsScreen(
                    onOpenRationale = { push(PermissionsRationale) },
                    onBack = { backStack.popFrom(key) },
                    onComplete = {
                        // First-run only: land on the Settings tab after onboarding.
                        backStack.clear()
                        backStack.add(Main(initialTab = WaqfahTab.SETTINGS))
                    },
                )
            }
            entry<Main> { key ->
                MainScreen(
                    initialTab = key.initialTab,
                    onOpenReadingDisplay = { push(ReadingDisplaySettings()) },
                    onOpenTranslationSection = ::openTranslationSection,
                    onOpenApps = { push(AppsSettings) },
                    onOpenPermissions = { push(PermissionsSettings) },
                    onOpenAdvanced = { push(AdvancedSettings) },
                    onOpenAbout = { push(About) },
                    onOpenFaq = { push(Faq) },
                    onOpenDonate = { push(Donate) },
                    onGoToSurah = { push(GoToSurahList) },
                    onGoToBookmarksList = { push(BookmarksList) },
                    readingViewModel = sharedReadingViewModel,
                    bookmarksViewModel = bookmarksViewModel,
                    tourViewModel = tourViewModel,
                )
            }
            entry<GoToSurahList> { key ->
                GoToSurahScreen(
                    readingViewModel = sharedReadingViewModel,
                    onBack = { backStack.popFrom(key) },
                    onJumped = { backStack.popFrom(key) },
                )
            }
            entry<BookmarksList> { key ->
                BookmarksListScreen(
                    bookmarksViewModel = bookmarksViewModel,
                    onBack = { backStack.popFrom(key) },
                    onJumped = { backStack.popFrom(key) },
                )
            }
            entry<ReadingDisplaySettings> { key ->
                ReadingDisplayScreen(
                    scrollToSection = key.scrollToSection,
                    onOpenTranslations = { language -> push(TranslationsSettings(language.code)) },
                    onBack = { backStack.popFrom(key) },
                )
            }
            entry<TranslationsSettings> { key ->
                TranslationsScreen(languageCode = key.languageCode, onBack = { backStack.popFrom(key) })
            }
            entry<PermissionsSettings> { key ->
                PermissionsScreen(
                    onOpenRationale = { push(PermissionsRationale) },
                    onBack = { backStack.popFrom(key) },
                )
            }
            entry<AdvancedSettings> { key ->
                AdvancedScreen(onBack = { backStack.popFrom(key) })
            }
            entry<PermissionsRationale> { key -> PermissionsRationaleScreen(onBack = { backStack.popFrom(key) }) }
            entry<AppsSettings> { key -> AppsScreen(onBack = { backStack.popFrom(key) }) }
            entry<About> { key ->
                AboutScreen(
                    onOpenPrivacyPolicy = { push(PrivacyPolicy) },
                    onOpenGratitude = { push(Gratitude) },
                    onOpenDonate = { push(Donate) },
                    onBack = { backStack.popFrom(key) },
                )
            }
            entry<PrivacyPolicy> { key -> PrivacyPolicyScreen(onBack = { backStack.popFrom(key) }) }
            entry<Faq> { key ->
                // A tour started here shows here: the reader stays on FAQ, and
                // finishing or skipping leaves them where they were. The overlay
                // embeds its own Home reading card, so it needs nothing from
                // MainScreen beyond the shared session and reading view-model.
                val tourUi by tourViewModel.session.uiState.collectAsStateWithLifecycle()
                Box(Modifier.fillMaxSize()) {
                    FaqScreen(
                        onStartTour = tourViewModel.session::onOpenedManually,
                        onBack = { backStack.popFrom(key) },
                    )
                    if (tourVisible(TourHost.FAQ, tourUi)) {
                        FeatureTourOverlay(
                            tourSession = tourViewModel.session,
                            viewModel = sharedReadingViewModel,
                            // Returning from Reading & display lands back on FAQ,
                            // where the still-open tour resumes at the same step.
                            onBrowseTranslations = ::openTranslationSection,
                        )
                    }
                }
            }
            entry<Gratitude> { key -> GratitudeScreen(onBack = { backStack.popFrom(key) }) }
            entry<Donate> { key -> DonateScreen(onBack = { backStack.popFrom(key) }) }
        },
    )
}
