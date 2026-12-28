package dev.shrekbytes.waqfah.ui.reading

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.shrekbytes.waqfah.R
import dev.shrekbytes.waqfah.data.model.ArabicFont
import dev.shrekbytes.waqfah.data.model.ReadingMode
import dev.shrekbytes.waqfah.data.model.UserPreferences
import dev.shrekbytes.waqfah.ui.components.BookmarkEmptyState
import dev.shrekbytes.waqfah.ui.components.BookmarkRibbonIcon
import dev.shrekbytes.waqfah.ui.components.ChevronDirection
import dev.shrekbytes.waqfah.ui.components.ChevronIcon
import dev.shrekbytes.waqfah.ui.components.WaqfahPrimaryButton
import dev.shrekbytes.waqfah.ui.components.skeletonPulseAlpha
import dev.shrekbytes.waqfah.ui.theme.WaqfahTheme
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Fixed absolute distance (not a fraction of screen width) so commit travel is
// small and consistent across device sizes.
private val COMMIT_THRESHOLD_DISTANCE = 56.dp

// The commit slide — what a drag ends with and what the auto-next advance
// plays — shares one spec, so both read as the same motion vocabulary.
private val COMMIT_TWEEN = tween<Float>(220, easing = FastOutSlowInEasing)

// How long the auto-next advance holds on the marked ayah before sliding: long
// enough for the pill's check to actually be read, short enough not to feel
// like lag (#33).
private const val AUTO_NEXT_HOLD_MS = 400L

// Calm, bounce-free return to center on under-threshold release / cancellation.
private val CANCEL_SPRING = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

// The bookmark toggle's and the share control's shared footprint in the action
// row. Fixed, and the only thing that ever changes about either is what it
// looks like — never how much room it takes, so the row's geometry, and with it
// Mark Read's position, is identical in every state.
//
// The row fits both outermost controls whole while it is at least 356dp wide
// with the pill at its 124dp minimum: 10 + 124 + 10 is fixed, and each weighted
// slot must also hold an arrow, a gap and a control (48 + 10 + 48) — the share
// control and the bookmark toggle mirror each other at the two ends. Below
// that — a 320dp card, or a 360dp one whose font scale has grown the pill past
// 128dp — the slots run out and the outermost controls are the part that
// overhangs. That is deliberate: the alternative is letting them push Mark Read
// off the centre line, which is the one thing this row must not do.
private val ACTION_TOGGLE_SIZE = 44.dp

// The header pill's own budget (see the header block in ReadingCard). The pill
// is as wide as the surah block plus one side padding on each side, and its two
// side cues ride inside that padding — the collection mark on the left, the
// chevron on the right. The padding is the gap from a cue to the block, so it
// sets how much room the text has on both sides at once; each cue's own inset is
// what sets how close that cue sits to the pill's edge. Moving one cue without
// the other means moving its inset, not the padding.
//
// The mark's gap is the narrower of the two, and its inset is the deeper to get
// there, because its glyph is narrow: the ribbon's path fills only x 5..13 of its
// 18-unit box, so a 22dp box draws a ~9.8dp ribbon with ~6dp of dead space on
// each side. Measured to the ink, the mark sits ~20dp from the block against the
// chip's 22dp; measured box to box those are 14dp and 22dp. Reading the box
// numbers alone would leave the mark looking further off than the chip, which is
// the imbalance the shallower inset cancels.
//
// The padding stays symmetric, which is what keeps the surah block on the card's
// centre axis — the same axis as the ayah divider and the Mark Read pill.
private val HEADER_SIDE_PADDING = 62.dp
private val HEADER_CHEVRON_INSET = 16.dp
private val HEADER_MARK_INSET = 26.dp
private val HEADER_MARK_SIZE = 22.dp
private val HEADER_CHEVRON_CHIP_SIZE = 24.dp
private val HEADER_CHEVRON_GLYPH_SIZE = 16.dp

// One handler for every gesture-launched coroutine in the card: the swipe and
// arrow handlers await the session's suspend verbs, whose Room probes can fail
// on a troubled disk — log and keep the last good card, never crash.
private val gestureExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    Log.e("ReadingCard", "Unhandled error in reading gesture", throwable)
}

// Which action-row controls a host draws. The three reading surfaces derive it
// from the reader's Advanced hide-settings; the tour's practice card passes the
// default, because it teaches the reading controls by having the reader
// practise them. Hiding is cosmetic — the gestures and the swipe keep every
// action reachable, TalkBack gets it as an action on the Mark Read pill (see
// hiddenControlActions), and mark read is never hideable: the weighted slots centre
// the pill around it whatever is hidden.
//
// Distinct from the null-callback pattern: a null onShare/onToggleBookmark
// means the host has no such control at all (the tour's practice card) and its
// long-press gesture no-ops; a control that is merely hidden keeps its
// callback and its gesture.
data class ReadingControlsVisibility(
    val showShare: Boolean = true,
    val showBookmarkToggle: Boolean = true,
    val showPrevNextArrows: Boolean = true,
) {
    companion object {
        fun of(prefs: UserPreferences) = ReadingControlsVisibility(
            showShare = !prefs.hideShareControl,
            showBookmarkToggle = !prefs.hideBookmarkToggle,
            showPrevNextArrows = !prefs.hidePrevNextArrows,
        )
    }
}

@Composable
fun ReadingCard(
    state: ReadingUiState,
    onMarkRead: () -> Unit,
    onNext: suspend () -> Unit,
    onPrevious: suspend () -> Unit,
    onCycleTranslation: (forward: Boolean) -> Unit,
    onResetTranslation: () -> Unit,
    onCompletionDismiss: () -> Unit,
    onStartOver: () -> Unit,
    onSwitchModeAndRestart: () -> Unit,
    onGoToAyah: (() -> Unit)? = null,
    // What the tappable header announces, when it is tappable. Home's header
    // opens the surah picker and the Bookmarks card's opens the bookmarks list,
    // so the destination is the host's and the announcement has to be too — a
    // hardcoded "Surahs & ayahs" would name the wrong screen on the Bookmarks
    // card.
    @StringRes goToAyahLabelRes: Int = R.string.cd_goto_header,
    // Whether the header marks the collection this card walks: a ribbon tile
    // pinned into the pill's left padding, and the collection total in place of
    // the surah's ayah count. Only the Bookmarks tab passes true — the header
    // has to say which of the two cards this is, and Home's is already right.
    // The host states it rather than the card inferring it from
    // goToAyahLabelRes or from the session's sequence: it is a presentation
    // choice, not a fact about either.
    showCollectionMark: Boolean = false,
    // The save control (see CONTEXT.md). null means this host shows no bookmark
    // toggle and the action row keeps its pre-toggle layout; the tour's practice
    // card is the one host that leaves it null, and that is settled rather than
    // pending: the tour teaches the reading controls by having the reader
    // practise them, and the collection needs no such practice. Every reading
    // surface — Home, the Bookmarks tab and the pause screen — passes one.
    onToggleBookmark: (() -> Unit)? = null,
    // The share control (see CONTEXT.md). null means this host shows no share
    // control; every reading surface — Home, the Bookmarks tab and the pause
    // screen — passes one, and the tour's practice card passes none, consistent
    // with its already passing no bookmark toggle.
    onShare: (() -> Unit)? = null,
    // Which action-row controls this host draws — the reader's Advanced
    // hide-settings as a presentation choice, stated by the host the same way
    // showCollectionMark is. See ReadingControlsVisibility for what hiding
    // does and does not mean.
    controls: ReadingControlsVisibility = ReadingControlsVisibility(),
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqfahTheme.colors
    val scope = rememberCoroutineScope { gestureExceptionHandler }

    // Ayah navigation follows the interface's reading direction: the next ayah
    // is reached by dragging left in a left-to-right interface and right in a
    // right-to-left one. This is the x sign of that drag. Read here, outside the
    // header and action row, which override the layout direction for themselves.
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val nextSign = if (isRtl) 1f else -1f

    // Follows the finger 1:1 while dragging; springs back to 0 under threshold,
    // animates to a full page width past it.
    val dragOffset = remember { Animatable(0f) }

    // The pointerInput blocks below are installed once (Unit-keyed) so a drag in
    // progress can never be cut off by recomposition; rememberUpdatedState keeps
    // their callbacks reading fresh values without restarting the blocks.
    val latestOnNext = rememberUpdatedState(onNext)
    val latestOnPrevious = rememberUpdatedState(onPrevious)
    val latestState = rememberUpdatedState(state)
    // The long-press gestures dispatch through these (see the tap detector
    // below); null means the host has no such control and the gesture no-ops.
    val latestOnShare = rememberUpdatedState(onShare)
    val latestOnToggleBookmark = rememberUpdatedState(onToggleBookmark)

    // What a drag commit ends with, and what the auto-next advance plays —
    // one definition so all three are the same motion: the current ayah
    // slides out toward targetOffsetPx, the peeked neighbour slides in, and
    // the awaited swap re-keys the subtree before the offset snaps home. The
    // snap must survive cancellation: the auto-advance effect keys on the
    // very flag its own fired step clears, so it is cancelled right between
    // the swap and the snap every time it fires — and a stranded offset
    // would leave the new ayah off-screen. The pointerInput block reads this
    // through the install-once pattern's stable captures (the Animatable and
    // the rememberUpdatedState delegates), so recomposition never strands it.
    val slideAndSwap: suspend (Float, suspend () -> Unit) -> Unit = { targetOffsetPx, swap ->
        try {
            dragOffset.animateTo(targetOffsetPx, COMMIT_TWEEN)
            swap()
        } finally {
            withContext(NonCancellable) { dragOffset.snapTo(0f) }
        }
    }

    // Bumped on every mark-read so MarkReadPill can play its bounce each time.
    var markReadTrigger by remember { mutableIntStateOf(0) }

    // Read fresh by the switcher's disposal effect in the keyed subtree below,
    // so a recomposition that swaps the callback can't leave a stale capture
    // behind.
    val latestOnResetTranslation = rememberUpdatedState(onResetTranslation)

    val handleMarkRead: () -> Unit = {
        markReadTrigger++
        onMarkRead()
    }
    val latestHandleMarkRead = rememberUpdatedState(handleMarkRead)

    // Completion-popup reset confirmations — both Start Again and switching
    // mode wipe read history, so both route through the same confirm dialog.
    var confirmStartOver by remember { mutableStateOf(false) }
    var confirmSwitchMode by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        if (state.isLoading) {
            ReadingSkeleton(Modifier.weight(1f).fillMaxWidth())
        } else if (state.isEmpty) {
            BookmarkEmptyState(Modifier.weight(1f).fillMaxWidth())
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides state.surahNameDirection) {
                val gotoAyahLabel = if (onGoToAyah != null) stringResource(goToAyahLabelRes) else null
                // The header's second line. The surah's ayah count is what it
                // means on Home, where the header opens the surah picker; on the
                // Bookmarks card the same slot carries the collection total
                // instead, because there the collection is what the card walks.
                val secondaryLabel = if (showCollectionMark) {
                    stringResource(
                        R.string.bookmarks_saved_count_fmt,
                        localizeDigits(state.savedCount, state.surahNameLanguage),
                    )
                } else {
                    state.totalLabel
                }
                // Header tap affordance: the surah block is a floating pill mirroring
                // WaqfahTabBar's capsule (barColor + hairline outline + spring press
                // scale), so the tappable header at the top reads as a sibling of the
                // bottom nav tab bar — symmetrical and on-idiom, no icon or text hint.
                val headerInteractionSource = remember { MutableInteractionSource() }
                val isHeaderPressed by headerInteractionSource.collectIsPressedAsState()
                val headerPressed = onGoToAyah != null && isHeaderPressed
                val isLight = colors.background.luminance() > 0.5f
                val barColor = remember(colors.background) {
                    lerp(colors.background, Color.White, if (isLight) 0.82f else 0.07f)
                }
                val headerScale by animateFloatAsState(
                    targetValue = if (headerPressed) 0.97f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                    label = "reading_header_scale",
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .then(
                                if (onGoToAyah != null) Modifier
                                    .scale(headerScale)
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor)
                                    .then(if (isLight) Modifier.border(1.dp, colors.line.copy(alpha = 0.6f), RoundedCornerShape(50)) else Modifier)
                                    .clickable(
                                        interactionSource = headerInteractionSource,
                                        indication = null,
                                        onClick = onGoToAyah,
                                    )
                                else Modifier
                            )
                            .semantics(mergeDescendants = true) {
                                if (gotoAyahLabel != null) contentDescription = gotoAyahLabel + ", " + state.surahName + ", " + secondaryLabel
                            },
                    ) {
                        Column(
                            Modifier.padding(horizontal = HEADER_SIDE_PADDING, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(state.surahName, color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.5.dp))
                            // Direction from the text itself: the saved count is an
                            // interface-language string inside a block laid out in
                            // the surah-name language's direction.
                            Text(
                                secondaryLabel,
                                color = colors.inkMuted,
                                fontSize = 12.sp,
                                style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                            )
                        }
                        // The block holds the card's centre axis because its
                        // padding is symmetric, and both cues ride inside that
                        // padding rather than in the block's own row — a cue
                        // sharing the row would push the block off the axis.
                        //
                        // Both are pinned physically (left and right) rather than
                        // to start and end: the header flips LocalLayoutDirection
                        // for an Arabic surah name, and these are the two things
                        // that stay put whichever way the name reads.
                        //
                        // Only the chevron wears the accentSoft chip: it is the
                        // one that is tapped, so it carries the affordance, while
                        // the collection mark stays a bare glyph. The chip's 24dp
                        // of colour makes the chevron read bigger than a bare
                        // glyph of the same box, so the mark is drawn larger to
                        // compensate and the two read as one size — the ribbon's
                        // path only fills 8x12 of its 18-unit box, so a 22dp box
                        // is what lands it level with the 24dp chip.
                        //
                        // The mark takes the surah name's own ink rather than the
                        // accent: it is a statement about the ayah, not an
                        // affordance, so it belongs with the text. The accent is
                        // left to the one thing in the pill that is tapped.
                        if (showCollectionMark) {
                            BookmarkRibbonIcon(
                                filled = true,
                                tint = colors.ink,
                                modifier = Modifier
                                    .align(AbsoluteAlignment.CenterLeft)
                                    .absoluteOffset(x = HEADER_MARK_INSET)
                                    .size(HEADER_MARK_SIZE),
                            )
                        }
                        if (onGoToAyah != null) {
                            Box(
                                Modifier
                                    .align(AbsoluteAlignment.CenterRight)
                                    .absoluteOffset(x = -HEADER_CHEVRON_INSET)
                                    .size(HEADER_CHEVRON_CHIP_SIZE)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                ChevronIcon(
                                    direction = ChevronDirection.RIGHT,
                                    tint = colors.accent,
                                    modifier = Modifier
                                        .size(HEADER_CHEVRON_GLYPH_SIZE)
                                        .rotate(90f),
                                    mirrorInRtl = false,
                                )
                            }
                        }
                    }
                }
            }

            // Ayah pager — always shown. Waqfah's on/off toggle governs
            // detection only; it must never gate reading here (see the toggle
            // note in docs/ARCHITECTURE.md).
            run {
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // Horizontal-only dragging: swipe towards nextSign -> next
                        // ayah, the page-turn of the interface's language. Kept separate
                        // from the double-tap detector because merging both into one
                        // block made touches occasionally not register.
                        .pointerInput(nextSign) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    // Read here, not at block-install time, so the value
                                    // stays correct after rotation/config changes.
                                    val pageWidthPx = size.width.toFloat()
                                    val commitThresholdPx = COMMIT_THRESHOLD_DISTANCE.toPx()
                                    // Positive towards the next ayah.
                                    val forwardDrag = dragOffset.value * nextSign
                                    scope.launch {
                                        when {
                                            forwardDrag >= commitThresholdPx && latestState.value.nextPreview != null ->
                                                slideAndSwap(nextSign * pageWidthPx) { latestOnNext.value() }
                                            forwardDrag <= -commitThresholdPx && latestState.value.previousPreview != null ->
                                                slideAndSwap(-nextSign * pageWidthPx) { latestOnPrevious.value() }
                                            else -> dragOffset.animateTo(0f, CANCEL_SPRING)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragOffset.animateTo(0f, CANCEL_SPRING) }
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    val pageWidthPx = size.width.toFloat()
                                    val moved = dragOffset.value + dragAmount
                                    dragOffset.snapTo(moved.coerceIn(-pageWidthPx, pageWidthPx))
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            // Long-press gestures alongside the double-tap: hold
                            // the pager's left half to share the ayah, the right
                            // half to toggle its bookmark — the same surface the
                            // double-tap and swipe own. The press's own half
                            // decides, halved on this box's own width; pointer
                            // coordinates don't flip with the surah name's
                            // direction, so the halves stay physical. Both
                            // actions stay one-handed and reach nothing the
                            // reader has to aim at. Their feedback is the card's
                            // own vocabulary rather than a haptic: the share
                            // sheet answers the left hold, and the right hold is
                            // answered by the saved-mark changing on the ayah
                            // itself — which is why the mark is drawn even where
                            // the bookmark toggle is hidden (Advanced settings).
                            // A null callback (the tour's practice card) no-ops —
                            // the gesture doesn't exist on that host.
                            detectTapGestures(
                                onDoubleTap = { latestHandleMarkRead.value() },
                                onLongPress = { offset ->
                                    val halfWidth = size.width / 2f
                                    when {
                                        offset.x < halfWidth -> latestOnShare.value?.invoke()
                                        offset.x >= halfWidth -> latestOnToggleBookmark.value?.invoke()
                                    }
                                },
                            )
                        },
                ) {
                    val pageWidthPx = constraints.maxWidth.toFloat()

                    // Auto-next's choreography (#33): the session raised the
                    // request at mark time; the card gives it its timing. The
                    // pill's mark confirmation plays against the still-shown
                    // ayah for the hold, then the same slide a swipe commit
                    // plays moves to the next ayah — the advance is seen, not
                    // teleported. Keyed on the flag itself, so a request that
                    // gets consumed mid-hold (a committed step, an unmark)
                    // cancels the wait instead of firing late; the post-hold
                    // check is the last-resort guard against firing into a
                    // step that landed in the same frame. Grabbing the card
                    // mid-slide preempts the animateTo and drops the advance
                    // — the reader took over, and nothing renders from the
                    // stale request, so it harmlessly waits for the next step
                    // to clear it.
                    LaunchedEffect(state.pendingAutoAdvance) {
                        if (!state.pendingAutoAdvance) return@LaunchedEffect
                        delay(AUTO_NEXT_HOLD_MS)
                        if (latestState.value.pendingAutoAdvance) slideAndSwap(nextSign * pageWidthPx) { latestOnNext.value() }
                    }

                    // Peek pages sit just off-screen and slide in alongside the
                    // current ayah as dragOffset moves. A null preview just means
                    // that edge has nothing to reveal.
                    state.previousPreview?.let { preview ->
                        AyahPeekPage(preview = preview, minHeight = maxHeight, offsetPx = { nextSign * pageWidthPx + dragOffset.value })
                    }
                    state.nextPreview?.let { preview ->
                        AyahPeekPage(preview = preview, minHeight = maxHeight, offsetPx = { -nextSign * pageWidthPx + dragOffset.value })
                    }

                    // Keyed per ayah so this whole subtree — including scroll position
                    // and the translation-switcher state below — is rebuilt fresh on every
                    // swap. Without the key, a switcher left open on the previous ayah
                    // replayed its exit animation over the first frames of the incoming one.
                    key(state.ayahLabel) {
                        var translationSwitcherOpen by remember { mutableStateOf(false) }

                        // The close-tap is not the only way this subtree ends:
                        // a tab switch or a pushed screen disposes it outright.
                        // Disposing with the switcher open must revert the peek,
                        // or the next composition renders the peeked translation
                        // styled exactly like the user's default. (Ayah swaps
                        // dispose too, but step() already cleared the peek and
                        // resetTranslationSource() no-ops on a null override.)
                        DisposableEffect(Unit) {
                            onDispose {
                                if (translationSwitcherOpen) latestOnResetTranslation.value()
                            }
                        }

                        // The shown ayah's page, from the one definition this
                        // and the peek pages share (AyahPage) — so the ayah the
                        // reader drags towards is laid out by the same code as
                        // the one it becomes. The key above is what makes the
                        // mark's animators snap on a swap rather than tween.
                        AyahPage(
                            label = state.ayahLabel,
                            arabicText = state.arabicText,
                            arabicFont = state.arabicFont,
                            arabicFontSize = state.arabicFontSize,
                            translitText = state.translitText,
                            translitFontSize = state.translitFontSize,
                            isSaved = state.isSaved,
                            minHeight = maxHeight,
                            offsetPx = { dragOffset.value },
                            // The one place this page differs from a peek: its
                            // translation is interactive.
                            translation = state.translationText?.let { translationText ->
                                {
                                    if (state.translationHasAlternates) {
                                        AnimatedVisibility(
                                            visible = translationSwitcherOpen,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically(),
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    (state.translationSourceName ?: "").uppercase(),
                                                    color = colors.accent,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 0.6.sp,
                                                )
                                                Spacer(Modifier.height(10.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AyahTranslationText(
                                                translationText,
                                                state.translationFontSize,
                                                // Tapping toggles compare mode for this ayah only;
                                                // closing reverts to the default. Claims single taps
                                                // landing on the text, so double-tapping here won't
                                                // also trigger mark-read.
                                                modifier = Modifier
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                    ) {
                                                        translationSwitcherOpen = !translationSwitcherOpen
                                                        if (!translationSwitcherOpen) onResetTranslation()
                                                    }
                                                    .padding(horizontal = 28.dp),
                                            )
                                            if (translationSwitcherOpen) {
                                                TranslationSwitchArrow(
                                                    direction = ChevronDirection.LEFT,
                                                    onClick = { onCycleTranslation(false) },
                                                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp),
                                                )
                                                TranslationSwitchArrow(
                                                    direction = ChevronDirection.RIGHT,
                                                    onClick = { onCycleTranslation(true) },
                                                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp),
                                                )
                                            }
                                        }
                                    } else {
                                        AyahTranslationText(translationText, state.translationFontSize)
                                    }
                                }
                            },
                        )
                    }
                }
                // Mark Read is centred by construction rather than by luck: the
                // two weighted slots either side of it are always the same
                // width, so the pill lands on the card's centre line, and the
                // arrows keep the exact distance from it they had before the
                // bookmark toggle existed. Each slot aligns its own content
                // towards the pill, which is what puts the arrows 10dp away
                // without any of them knowing about the others.
                //
                // The toggle rides inside the right slot, after the right arrow,
                // which is what makes it outermost without displacing anything:
                // a wider right slot's *content* does not move the slot's edge,
                // so neither the pill nor either arrow can feel it. The share
                // control mirrors it inside the left slot, before the left
                // arrow, outermost on the left — the two together bracket the
                // row, and both are host choices: a host passing neither (the
                // tour's practice card) keeps the row's pre-toggle shape.
                // The row's two insets, deliberately not equal. Above, 2dp
                // matches the header's bottom inset so the ayah's gap to the
                // header and its gap to this row come out the same (see the
                // page's content column). Below, 18dp puts the gap to whichever
                // bottom chrome the host draws — the tab bar's own 6dp, the
                // interstitial's button block — at 24dp on every surface.
                // Laid out left to right in every interface language: the
                // long-press halves are physical (left half shares, right half
                // saves), so those two buttons stay on the same sides as their
                // gestures. The arrows alone trade places in right-to-left, to
                // match the swipe: next is on the side the reading goes towards.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // The share control, outermost on the left (see CONTEXT.md).
                                if (onShare != null && controls.showShare) {
                                    ShareToggle(onClick = onShare)
                                    Spacer(Modifier.width(10.dp))
                                }
                                if (controls.showPrevNextArrows) {
                                    RemArrow(
                                        direction = ChevronDirection.LEFT,
                                        onClick = if (isRtl) onNext else onPrevious,
                                        contentDescription = stringResource(if (isRtl) R.string.cd_next_ayah else R.string.cd_prev_ayah),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        MarkReadPill(
                            marked = state.isMarkedRead,
                            markReadTrigger = markReadTrigger,
                            verseKey = state.ayahLabel,
                            onClick = handleMarkRead,
                            hiddenActions = hiddenControlActions(
                                controls = controls,
                                isSaved = state.isSaved,
                                onShare = onShare,
                                onToggleBookmark = onToggleBookmark,
                                onNext = { scope.launch { onNext() } },
                                onPrevious = { scope.launch { onPrevious() } },
                            ),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (controls.showPrevNextArrows) {
                                    RemArrow(
                                        direction = ChevronDirection.RIGHT,
                                        onClick = if (isRtl) onPrevious else onNext,
                                        contentDescription = stringResource(if (isRtl) R.string.cd_prev_ayah else R.string.cd_next_ayah),
                                    )
                                }
                                // The save control, outermost on the right (see CONTEXT.md).
                                if (onToggleBookmark != null && controls.showBookmarkToggle) {
                                    Spacer(Modifier.width(10.dp))
                                    BookmarkToggle(
                                        saved = state.isSaved,
                                        verseKey = state.ayahLabel,
                                        onClick = onToggleBookmark,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        bottomBar()
    }

    // Shown whenever every ayah is marked read (a fresh session landing in a
    // finished state, or just having marked the final one). Close only hides
    // it for this session; Start Again / Switch make reading possible again
    // by resetting progress.
    if (!state.isLoading && state.isCompleted) {
        AlertDialog(
            // WaqfahTheme does not override MaterialTheme.colorScheme, so
            // without these the dialog keeps M3 default white surface in
            // every theme.
            containerColor = colors.background,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            onDismissRequest = onCompletionDismiss,
            title = { Text(stringResource(R.string.completion_title), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.completion_body),
                        color = colors.inkMuted,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    WaqfahPrimaryButton(text = stringResource(R.string.start_again), onClick = { confirmStartOver = true })
                    if (state.offersModeSwitch) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { confirmSwitchMode = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (state.readingMode == ReadingMode.SEQUENTIAL) stringResource(R.string.switch_to_random_mode) else stringResource(R.string.switch_to_sequential_mode),
                                fontSize = 13.5.sp,
                                color = colors.accent,
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCompletionDismiss) { Text(stringResource(R.string.close), color = colors.inkMuted) }
            },
        )
    }

    if (confirmStartOver || confirmSwitchMode) {
        val willSwitch = confirmSwitchMode
        AlertDialog(
            containerColor = colors.background,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            onDismissRequest = { confirmStartOver = false; confirmSwitchMode = false },
            title = { Text(stringResource(R.string.reset_dialog_title), fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    stringResource(R.string.reset_dialog_body) +
                        if (willSwitch) stringResource(R.string.reset_mode_note) else "",
                    color = colors.inkMuted,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmStartOver = false
                    confirmSwitchMode = false
                    if (willSwitch) onSwitchModeAndRestart() else onStartOver()
                }) { Text(stringResource(R.string.yes_reset), color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStartOver = false; confirmSwitchMode = false }) {
                    Text(stringResource(R.string.cancel), color = colors.inkMuted)
                }
            },
        )
    }
}

// One ayah as a page: the frame, the label, the Arabic, the pen slot, the aids
// and the saved-mark, inside the scroll and the centring that hold them. The
// current page and the neighbouring-ayah peek pages both draw this, because they
// draw the same ayah — the peek is the page the reader is dragging towards, so
// anything reserved here and not there moves the ayah at the moment it lands.
// That is exactly what the saved-mark once did by being added to the current
// page alone, and why this geometry is stated once.
//
// The callers differ in two things, and both are parameters: where the page sits
// (offsetPx) and what its translation is (the slot — the current page hands over
// its interactive compare switcher, a peek plain text).
//
// The saved-mark (see CONTEXT.md): while the ayah is bookmarked, the accent star
// sits just above the ayah reference and a pen stroke underlines the Arabic, so
// the ayah reads as kept. The mark is the bookmark state's indicator even where
// the bookmark toggle is hidden (Advanced settings), and its change is the
// bookmark long-press's feedback; its geometry is reserved in both states, so
// toggling never shifts the text. State is not content: none of it is ever
// mirrored into the share image (ADR-0007). The snap is positional — it holds
// only because the caller keys this subtree per ayah; a control outside that
// key, like MarkReadPill, needs its own explicit snap().
@Composable
private fun AyahPage(
    label: String,
    arabicText: String,
    arabicFont: ArabicFont,
    arabicFontSize: Int,
    translitText: String?,
    translitFontSize: Int,
    isSaved: Boolean,
    minHeight: Dp,
    offsetPx: () -> Float,
    // The column's own scope, because that is where the body is placed: the
    // current page's switcher needs it (AnimatedVisibility is a ColumnScope
    // extension), and a peek's plain text simply ignores it.
    translation: (@Composable ColumnScope.() -> Unit)?,
) {
    val colors = WaqfahTheme.colors
    val markAlpha by animateFloatAsState(
        if (isSaved) 1f else 0f,
        tween(160),
        label = "saved_mark_alpha",
    )

    // heightIn(min = viewport height) lets Arrangement.Center center short
    // content while long content still lays out top-to-bottom and scrolls.
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            // Layout-phase read: dragging updates position/redraw only,
            // no recomposition per frame.
            // Absolute, because the drag it follows is physical: a plain offset
            // mirrors x in a right-to-left layout and runs against the finger.
            .absoluteOffset { IntOffset(offsetPx().roundToInt(), 0) }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The clearance the card reserves around the ayah, and the number that
        // makes the two gaps it sits between equal: 10dp here plus the header's
        // own 2dp bottom inset above it, and 10dp here plus the Mark Read row's
        // 2dp top inset below it. Symmetric on purpose — an extra bottom padding
        // here (the card used to carry 30dp against 4dp) pushes the ayah off the
        // centre line the header, the divider and the Mark Read pill share, so
        // the gap above it stops matching the gap below.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 10.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The star crowns the ayah reference, sitting just above it so the
            // two read as one mark. Its space is always reserved — only its
            // alpha changes — so toggling the bookmark never shifts the text.
            StarOrnament(
                colors.accent,
                15.dp,
                Modifier.graphicsLayer(alpha = markAlpha),
            )
            Spacer(Modifier.height(6.dp))
            NumDivider(label)
            Spacer(Modifier.height(24.dp))
            AyahArabicText(arabicText, arabicFont, arabicFontSize)
            PenUnderline(
                colors.accent,
                Modifier
                    .fillMaxWidth(0.72f)
                    .padding(top = 5.dp)
                    .height(8.dp)
                    .graphicsLayer(alpha = markAlpha),
            )
            translitText?.let {
                Spacer(Modifier.height(12.dp))
                AyahTranslitText(it, translitFontSize)
            }
            if (translation != null) {
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(modifier = Modifier.width(32.dp), color = colors.line)
                Spacer(Modifier.height(24.dp))
                translation()
            }
        }
    }
}

// A non-interactive ayah, positioned just off to one side and animated in
// lockstep with the drag gesture: a peek at a neighbour, drawn by the same page
// the neighbour becomes once it lands. Its translation is plain text — a peeked
// ayah isn't in compare mode — which is the only thing it passes differently.
//
// Keyed per ayah for a reason the current page does not have: a step does not
// rebuild this subtree, so without the key the mark's animators would tween from
// the *previous* neighbour's state instead of snapping, and a scroll position
// would leak into whichever ayah is peeked next.
@Composable
private fun AyahPeekPage(preview: AyahPreview, minHeight: Dp, offsetPx: () -> Float) {
    key(preview.ayahLabel) {
        AyahPage(
            label = preview.ayahLabel,
            arabicText = preview.arabicText,
            arabicFont = preview.arabicFont,
            arabicFontSize = preview.arabicFontSize,
            translitText = preview.translitText,
            translitFontSize = preview.translitFontSize,
            isSaved = preview.isSaved,
            minHeight = minHeight,
            offsetPx = offsetPx,
            translation = preview.translationText?.let { translationText ->
                { AyahTranslationText(translationText, preview.translationFontSize) }
            },
        )
    }
}

// One shared skeleton with one shared pulse for the loading state.
@Composable
private fun ReadingSkeleton(modifier: Modifier = Modifier) {
    val colors = WaqfahTheme.colors
    val pulseAlpha = skeletonPulseAlpha()
    val barColor = colors.line.copy(alpha = pulseAlpha)

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        SkeletonBar(width = 88.dp, height = 13.dp, color = barColor)
        Spacer(Modifier.height(9.dp))
        SkeletonBar(width = 56.dp, height = 11.dp, color = barColor)
        Spacer(Modifier.weight(1f))
        SkeletonBar(width = 220.dp, height = 22.dp, color = barColor)
        Spacer(Modifier.height(10.dp))
        SkeletonBar(width = 170.dp, height = 22.dp, color = barColor)
        Spacer(Modifier.height(22.dp))
        SkeletonBar(width = 190.dp, height = 13.dp, color = barColor)
        Spacer(Modifier.height(22.dp))
        SkeletonBar(width = 230.dp, height = 11.dp, color = barColor)
        Spacer(Modifier.height(8.dp))
        SkeletonBar(width = 170.dp, height = 11.dp, color = barColor)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun SkeletonBar(width: Dp, height: Dp, color: Color) {
    Box(Modifier.width(width).height(height).clip(RoundedCornerShape(6.dp)).background(color))
}

// internal so the share image (ui/sharing) can reuse the card's exact
// ayah-reference divider rather than a copy that could drift from it.
@Composable
internal fun NumDivider(label: String) {
    val colors = WaqfahTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(modifier = Modifier.width(20.dp), color = colors.line)
        Text(label, color = colors.inkMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp)
        HorizontalDivider(modifier = Modifier.width(20.dp), color = colors.line)
    }
}

// onClick is suspend because onNext/onPrevious are awaited mid-gesture; the
// scope lives here so call sites stay plain.
@Composable
private fun RemArrow(direction: ChevronDirection, onClick: suspend () -> Unit, contentDescription: String) {
    val scope = rememberCoroutineScope { gestureExceptionHandler }
    IconButton(onClick = { scope.launch { onClick() } }, modifier = Modifier.size(44.dp)) {
        ChevronIcon(
            direction = direction,
            tint = WaqfahTheme.colors.inkMuted,
            modifier = Modifier.size(18.dp).semantics { this.contentDescription = contentDescription },
        )
    }
}

// Smaller, accent-tinted secondary affordance next to the translation text.
@Composable
private fun TranslationSwitchArrow(direction: ChevronDirection, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val contentDescription = if (direction == ChevronDirection.LEFT) stringResource(R.string.cd_prev_translation) else stringResource(R.string.cd_next_translation)
    IconButton(onClick = onClick, modifier = modifier.size(28.dp)) {
        ChevronIcon(
            direction = direction,
            tint = WaqfahTheme.colors.accent,
            modifier = Modifier.size(13.dp).semantics { this.contentDescription = contentDescription },
        )
    }
}

// The share control (see CONTEXT.md): opens the system share sheet carrying
// the ayah as a share image. Rendered in the same voice as the row's other
// controls — a bare glyph in inkMuted, named on the icon the way RemArrow and
// the toggle name theirs.
@Composable
private fun ShareToggle(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(ACTION_TOGGLE_SIZE)) {
        Icon(
            Icons.Default.Share,
            contentDescription = stringResource(R.string.cd_share),
            tint = WaqfahTheme.colors.inkMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

// The controls the reader has hidden, as TalkBack actions. The gestures that
// replace a hidden button are raw pointer input, which TalkBack cannot perform,
// so without these hiding a button would remove the action for its users. They
// ride on the Mark Read pill because it is the one control that is always there.
// A control still on screen is not repeated, and one the host never had (a null
// callback) is not offered.
@Composable
private fun hiddenControlActions(
    controls: ReadingControlsVisibility,
    isSaved: Boolean,
    onShare: (() -> Unit)?,
    onToggleBookmark: (() -> Unit)?,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
): List<CustomAccessibilityAction> = buildList {
    fun offer(label: String, action: () -> Unit) = add(CustomAccessibilityAction(label) { action(); true })

    if (!controls.showPrevNextArrows) {
        offer(stringResource(R.string.cd_next_ayah), onNext)
        offer(stringResource(R.string.cd_prev_ayah), onPrevious)
    }
    if (!controls.showBookmarkToggle && onToggleBookmark != null) {
        // The state rides in the label: with the ribbon hidden, nothing else
        // on the card announces it.
        val stateLabel = stringResource(if (isSaved) R.string.cd_bookmark_saved else R.string.cd_bookmark_not_saved)
        offer(stringResource(R.string.cd_bookmark) + ", " + stateLabel, onToggleBookmark)
    }
    if (!controls.showShare && onShare != null) offer(stringResource(R.string.cd_share), onShare)
}

@Composable
private fun MarkReadPill(
    marked: Boolean,
    markReadTrigger: Int,
    verseKey: Any?,
    onClick: () -> Unit,
    hiddenActions: List<CustomAccessibilityAction>,
) {
    val colors = WaqfahTheme.colors
    val markedReadLabel = stringResource(R.string.cd_marked_read)
    val markReadLabel = stringResource(R.string.mark_read)

    // Swiping to another ayah swaps the marked state too — that swap must SNAP,
    // otherwise the new ayah's pill visibly cross-fades away from the previous
    // ayah's state and reads as lag. Only direct taps get the smooth transition.
    var lastVerseKey by remember { mutableStateOf<Any?>(null) }
    var verseJustChanged by remember { mutableStateOf(false) }
    if (verseKey != lastVerseKey) {
        lastVerseKey = verseKey
        verseJustChanged = true
    } else {
        verseJustChanged = false
    }

    val colorSpec: AnimationSpec<Color> = if (verseJustChanged) snap() else tween(160)
    val alphaSpec: AnimationSpec<Float> = if (verseJustChanged) snap() else tween(160)

    // Pending is the call-to-action (solid accent); marked recedes to soft accent.
    val backgroundColor by animateColorAsState(if (marked) colors.accentSoft else colors.accent, colorSpec, label = "mark_read_bg")
    val contentColor by animateColorAsState(if (marked) colors.accent else colors.accentInk, colorSpec, label = "mark_read_content")

    // Text and icon stay permanently composed in one centered Box; animating
    // only their alpha means nothing moves and each frame is a pure redraw.
    val checkAlpha by animateFloatAsState(if (marked) 1f else 0f, alphaSpec, label = "mark_read_check_alpha")
    val textAlpha by animateFloatAsState(if (marked) 0f else 1f, alphaSpec, label = "mark_read_text_alpha")

    // Bounce on every tap, including repeat taps on an already-marked ayah.
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(markReadTrigger) {
        if (markReadTrigger == 0) return@LaunchedEffect
        bounce.snapTo(0.86f)
        bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = backgroundColor,
        contentColor = contentColor,
        modifier = Modifier
            .scale(bounce.value)
            .defaultMinSize(minWidth = 124.dp)
            .semantics {
                contentDescription = if (marked) markedReadLabel else markReadLabel
                if (hiddenActions.isNotEmpty()) customActions = hiddenActions
            },
    ) {
        Box(Modifier.padding(horizontal = 22.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
            // Text keeps the pill's footprint; its semantics are cleared since
            // the Surface announces both states.
            Text(
                markReadLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alpha(textAlpha).clearAndSetSemantics {},
            )
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(17.dp).alpha(checkAlpha),
            )
        }
    }
}

// The bookmark toggle (see CONTEXT.md). A ribbon, not a heart: the action reads
// as "keep this for later", not "like this".
//
// Both ribbon states stay permanently composed in one fixed-size button and
// only their alpha animates — the technique MarkReadPill uses — so the toggle
// never changes width and cannot nudge Mark Read off the centre line as it
// fills and empties. The state itself is never decided here: it arrives in
// `saved`, which the session reads back from the store, so a failed write
// leaves the ribbon showing what is actually saved rather than what the tap
// hoped for.
@Composable
private fun BookmarkToggle(saved: Boolean, verseKey: Any?, onClick: () -> Unit) {
    val colors = WaqfahTheme.colors
    val bookmarkLabel = stringResource(R.string.cd_bookmark)
    val savedLabel = stringResource(R.string.cd_bookmark_saved)
    val notSavedLabel = stringResource(R.string.cd_bookmark_not_saved)

    // Same snap-on-ayah-change rule as MarkReadPill: swiping swaps the saved
    // state too, and a cross-fade there would read as the incoming ayah's
    // ribbon animating away from the previous ayah's. Only taps tween.
    var lastVerseKey by remember { mutableStateOf<Any?>(null) }
    var verseJustChanged by remember { mutableStateOf(false) }
    if (verseKey != lastVerseKey) {
        lastVerseKey = verseKey
        verseJustChanged = true
    } else {
        verseJustChanged = false
    }

    val alphaSpec: AnimationSpec<Float> = if (verseJustChanged) snap() else tween(160)
    val filledAlpha by animateFloatAsState(if (saved) 1f else 0f, alphaSpec, label = "bookmark_filled_alpha")
    val outlineAlpha by animateFloatAsState(if (saved) 0f else 1f, alphaSpec, label = "bookmark_outline_alpha")

    IconButton(onClick = onClick, modifier = Modifier.size(ACTION_TOGGLE_SIZE)) {
        // Both ribbons sit in one node whose semantics are replaced wholesale,
        // the way RemArrow hangs its label on the icon rather than on the
        // button: the clickable node merges what is inside it, so a name set
        // on the button's own modifier would sit above the node TalkBack
        // actually focuses. Name and state are announced separately — the name
        // says what the control is, the state says which way it currently
        // points — and only one of the two ribbons ever contributes a word.
        Box(
            Modifier.clearAndSetSemantics {
                contentDescription = bookmarkLabel
                stateDescription = if (saved) savedLabel else notSavedLabel
            },
        ) {
            BookmarkRibbonIcon(
                filled = true,
                tint = colors.accent,
                modifier = Modifier.size(18.dp).alpha(filledAlpha),
            )
            BookmarkRibbonIcon(
                filled = false,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp).alpha(outlineAlpha),
            )
        }
    }
}

// The accent four-point star, drawn as a path (ADR-0007) so it cannot fall
// back to tofu on a device without the character. The path is the mockup's
// 24-unit symbol, scaled to the requested size. internal so the share image
// and the card's saved-mark render the exact same star — one path, no drift
// between the page and the card.
@Composable
internal fun StarOrnament(accent: Color, starSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(starSize)) {
        val s = size.width / 24f
        val star = Path().apply {
            moveTo(12f * s, 1.6f * s)
            lineTo(14.3f * s, 9.7f * s)
            lineTo(22.4f * s, 12f * s)
            lineTo(14.3f * s, 14.3f * s)
            lineTo(12f * s, 22.4f * s)
            lineTo(9.7f * s, 14.3f * s)
            lineTo(1.6f * s, 12f * s)
            lineTo(9.7f * s, 9.7f * s)
            close()
        }
        drawPath(star, accent)
    }
}

// The saved-mark's pen stroke under the Arabic: two slightly wavering accent
// lines, as if the reader had drawn them by hand. The 190x7-unit path scales
// to whatever width the caller gives it.
@Composable
private fun PenUnderline(accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 190f
        val sy = size.height / 7f
        fun x(v: Float) = v * sx
        fun y(v: Float) = v * sy

        val main = Path().apply {
            moveTo(x(2f), y(4f))
            cubicTo(x(30f), y(1.5f), x(55f), y(5.5f), x(88f), y(3.5f))
            cubicTo(x(112f), y(2.2f), x(150f), y(2f), x(188f), y(4.2f))
        }
        drawPath(main, accent, style = Stroke(width = 2.2f * sy, cap = StrokeCap.Round))

        val echo = Path().apply {
            moveTo(x(14f), y(5.6f))
            cubicTo(x(48f), y(4.4f), x(90f), y(6f), x(128f), y(4.6f))
            cubicTo(x(150f), y(3.9f), x(172f), y(4.8f), x(182f), y(5.4f))
        }
        drawPath(echo, accent.copy(alpha = accent.alpha * 0.55f), style = Stroke(width = 1.4f * sy, cap = StrokeCap.Round))
    }
}
