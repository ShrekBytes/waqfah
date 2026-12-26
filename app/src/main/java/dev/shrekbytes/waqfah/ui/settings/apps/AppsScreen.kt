package dev.shrekbytes.waqfah.ui.settings.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.shrekbytes.waqfah.R
import dev.shrekbytes.waqfah.data.model.PreferenceLimits
import dev.shrekbytes.waqfah.ui.components.EmptyListNote
import dev.shrekbytes.waqfah.ui.components.InlineField
import dev.shrekbytes.waqfah.ui.components.Stepper
import dev.shrekbytes.waqfah.ui.components.WaqfahBackButton
import dev.shrekbytes.waqfah.ui.components.WaqfahSearchField
import dev.shrekbytes.waqfah.ui.components.rowHighlight
import dev.shrekbytes.waqfah.ui.components.skeletonPulseAlpha
import dev.shrekbytes.waqfah.ui.theme.WaqfahTheme

@Composable
fun AppsScreen(viewModel: AppsViewModel = hiltViewModel(), onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WaqfahTheme.colors
    RefreshAppsOnResume(viewModel)

    // Not SettingsScaffold: the app list needs a LazyColumn rather than one big
    // scrolling Column.
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        WaqfahBackButton(onClick = onBack)
        Text(
            stringResource(R.string.apps_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.apps_subtitle),
            color = colors.inkMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
        )

        InlineField(stringResource(R.string.cooldown_field), showDivider = false) {
            // Resolved outside the non-composable valueLabel lambda.
            val offLabel = stringResource(R.string.cooldown_off)
            val minutesFormat = stringResource(R.string.cooldown_value)
            Stepper(
                value = state.cooldownMinutes,
                min = PreferenceLimits.COOLDOWN_MIN_MINUTES,
                max = PreferenceLimits.COOLDOWN_MAX_MINUTES,
                valueLabel = { if (it == 0) offLabel else minutesFormat.format(it) },
                onChange = viewModel::setCooldown,
            )
        }
        Text(
            stringResource(R.string.cooldown_explanation),
            color = colors.inkMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )

        WaqfahSearchField(value = state.searchQuery, onValueChange = viewModel::setSearchQuery, placeholder = stringResource(R.string.search_apps_hint))
        // The same gap the surah picker puts after its search field: both are
        // "field, then the results list", so the two must not differ.
        Spacer(Modifier.height(12.dp))

        when {
            state.isLoading -> AppsListSkeleton(Modifier.weight(1f))
            state.apps.isEmpty() -> EmptyListNote(stringResource(R.string.no_apps_found))
            else -> LazyColumn(Modifier.weight(1f)) {
                // Unkeyed on purpose: with keys the list holds its place by row, so
                // the apps pinned as it opens would land above the visible top.
                items(state.apps) { row ->
                    AppRow(row, onClick = { viewModel.toggle(row.app) })
                }
            }
        }
    }
}

// internal, not private: reused by OnboardChooseAppsScreen. The saved token is
// what tells one opening of the list from the next: it survives a rotation and
// goes when the screen is popped.
@Composable
internal fun RefreshAppsOnResume(viewModel: AppsViewModel) {
    val opening = rememberSaveable { System.nanoTime() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onListResumed(opening) }
}

// internal, not private: reused by OnboardChooseAppsScreen. Rows sized to match
// AppRow exactly so nothing visibly shifts once real rows swap in.
@Composable
internal fun AppsListSkeleton(modifier: Modifier = Modifier) {
    val colors = WaqfahTheme.colors
    val pulseAlpha = skeletonPulseAlpha()
    val barColor = colors.line.copy(alpha = pulseAlpha)

    Column(modifier) {
        repeat(10) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(barColor))
                Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(barColor))
                Box(Modifier.size(21.dp).clip(RoundedCornerShape(7.dp)).background(barColor))
            }
        }
    }
}

// internal, not private: reused by OnboardChooseAppsScreen.
@Composable
internal fun AppRow(row: AppRowState, onClick: () -> Unit) {
    val colors = WaqfahTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .rowHighlight(onClick)
            .padding(horizontal = 4.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            val icon = row.app.icon
            if (icon != null) {
                // The Box's clip masks square launcher icons to match the letter avatar.
                Image(bitmap = icon.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
            } else {
                Text(row.app.label.take(1).uppercase(), color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(row.app.label, color = colors.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        AppCheckbox(
            checked = row.isMonitored,
            // The row itself is the click target; the checkbox announces state.
            contentDescription = stringResource(
                if (row.isMonitored) R.string.cd_monitored else R.string.cd_not_monitored,
            ),
        )
    }
}

// Compact rounded-square checkbox instead of Material3's larger default shape.
@Composable
private fun AppCheckbox(checked: Boolean, contentDescription: String) {
    val colors = WaqfahTheme.colors
    Box(
        Modifier
            .size(21.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (checked) colors.accent else colors.background)
            .border(1.5.dp, if (checked) colors.accent else colors.inkSoft, RoundedCornerShape(7.dp))
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(Icons.Default.Check, contentDescription = null, tint = colors.accentInk, modifier = Modifier.size(13.dp))
        }
    }
}
