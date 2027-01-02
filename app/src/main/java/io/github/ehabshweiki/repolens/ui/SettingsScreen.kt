@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.ehabshweiki.repolens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.ehabshweiki.repolens.core.ColorTheme
import io.github.ehabshweiki.repolens.core.DesignTokens
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.BuildConfig
import io.github.ehabshweiki.repolens.SettingsTab
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.background.UpdateNotifications
import io.github.ehabshweiki.repolens.core.AppLanguage
import io.github.ehabshweiki.repolens.core.BackgroundUpdates
import io.github.ehabshweiki.repolens.core.DiffInline
import io.github.ehabshweiki.repolens.core.DiffLayout
import io.github.ehabshweiki.repolens.core.HistoryCounts
import io.github.ehabshweiki.repolens.core.NoteFilter
import io.github.ehabshweiki.repolens.core.NoteHistoryView
import io.github.ehabshweiki.repolens.core.TableFit
import io.github.ehabshweiki.repolens.core.TextDirection
import io.github.ehabshweiki.repolens.core.ThemeMode
import io.github.ehabshweiki.repolens.core.ViewSettings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlin.math.roundToInt

/** أشكال المقارنة بأسمائها: في الإعدادات وفي قائمة ⋮ داخل المقارنة. */
internal val DIFF_LAYOUTS = listOf(
    DiffLayout.AUTO to R.string.diff_layout_auto,
    DiffLayout.INLINE to R.string.diff_layout_inline,
    DiffLayout.SIDE_BY_SIDE to R.string.diff_layout_split,
)

/** المقارنة الموحّدة: في السطر أو تحته (P4.29). */
internal val DIFF_INLINES = listOf(
    DiffInline.IN_LINE to R.string.diff_inline_line,
    DiffInline.UNDER to R.string.diff_inline_under,
)

/**
 * ألوان الواجهة والروابط (P4.57): ألوان الجهاز (أندرويد 12 وما بعده)، ثم دائرة بلون كل لوحة من [DesignTokens]،
 * كما في تطبيق ويندوز. المختارة بعلامة.
 */
@Composable
private fun ColorThemeChoice(value: ColorTheme, onPick: (ColorTheme) -> Unit) {
    val dark = LocalDarkTheme.current
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val chosen = if (value == ColorTheme.DEVICE && !deviceColorsAvailable) ColorTheme.BLUE else value
    Text(stringResource(R.string.colors), style = MaterialTheme.typography.titleSmall)
    FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (deviceColorsAvailable) {
            val scheme = MaterialTheme.colorScheme
            // ألوان الجهاز: لونها الحالي إن كانت المختارة، وإلا أيقونة عامة
            Swatch(stringResource(R.string.colors_device), if (chosen == ColorTheme.DEVICE) scheme.primary else scheme.surfaceVariant, if (chosen == ColorTheme.DEVICE) scheme.onPrimary else scheme.onSurfaceVariant, chosen == ColorTheme.DEVICE, Icons.Filled.Palette) { onPick(ColorTheme.DEVICE) }
        }
        DesignTokens.palettes.forEach { p ->
            val r = p.roles(dark)
            Swatch(if (arabic) p.ar else p.en, Color(r.primary), Color(r.onPrimary), chosen == p.theme, null) { onPick(p.theme) }
        }
    }
}

@Composable
private fun Swatch(name: String, fill: Color, on: Color, selected: Boolean, icon: ImageVector?, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp).clickable(onClick = onClick).semantics { contentDescription = name; this.selected = selected }) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(fill)
                .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                selected -> Icon(Icons.Filled.Check, null, tint = on, modifier = Modifier.size(22.dp))
                icon != null -> Icon(icon, null, tint = on, modifier = Modifier.size(22.dp))
            }
        }
        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** الخيار من قائمة واحدة: أزرار متجاورة، وتحتها شرح إن كان. */
@Composable
private fun <T> Choice(title: Int, value: T, options: List<Pair<T, Int>>, hint: Int? = null, onPick: (T) -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (v, label) ->
            SegmentedButton(
                selected = value == v,
                onClick = { onPick(v) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) { Text(stringResource(label), maxLines = 1) }
        }
    }
    hint?.let { Hint(it) }
}

@Composable
internal fun Switched(label: Int, checked: Boolean, hint: Int? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
    hint?.let { Hint(it) }
}

@Composable
internal fun Hint(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Section(title: Int) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
}

/**
 * الإعدادات في ثلاثة تبويبات (P4.32): العرض (كل ما يغيّر شكل الملف والمقارنة والقوائم)، والحساب، وعام (التحديث
 * في الخلفية والإصدار). تُفتح من ⋮ في كل شاشة على تبويب العرض، ومن رسائل الدخول على الحساب؛ والرجوع منها
 * يعود إلى حيث كانت.
 */
@Composable
fun SettingsScreen(env: ScreenEnv) {
    val vm = env.vm
    val s = env.state.settings
    val tab by vm.settingsTab.collectAsStateWithLifecycle()
    ScreenScaffold(
        title = stringResource(R.string.settings),
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
    ) {
        PrimaryTabRow(selectedTabIndex = tab.ordinal) {
            for (t in SettingsTab.entries) {
                Tab(
                    selected = tab == t,
                    onClick = { vm.settingsTab.value = t },
                    text = { Text(stringResource(SETTINGS_TABS.getValue(t)), maxLines = 1) },
                )
            }
        }
        // لكل تبويب موضع تمريره
        key(tab) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tab) {
                    SettingsTab.DISPLAY -> DisplaySettings(s) { f -> vm.updateSettings(f) }
                    SettingsTab.ACCOUNT -> AccountSection(vm, env.state.accounts, env.state.repos)
                    SettingsTab.NOTES -> NotesSyncSection(vm, env.state.accounts, env.state.repos)
                    SettingsTab.GENERAL -> {
                        BackgroundSettings(s.background) { b -> vm.updateSettings { it.copy(background = b) } }
                        HorizontalDivider()
                        Text(stringResource(R.string.about), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private val SETTINGS_TABS = mapOf(
    SettingsTab.DISPLAY to R.string.settings_display,
    SettingsTab.ACCOUNT to R.string.settings_account,
    SettingsTab.NOTES to R.string.settings_notes,
    SettingsTab.GENERAL to R.string.settings_general,
)

/**
 * تبويب العرض: النص، ثم المقارنة (ومنها خط الشطب على المحذوف)، ثم الملاحظات المعروضة (وهي في ⋮ العارض
 * أيضاً، والقيمة واحدة). ما يُختار أثناء التصفح وحده لا يتكرر هنا (P4.37): أعداد السجلّ وأرقامه، والسطور
 * المضافة والمحذوفة، والقوائم الجانبية، وقائمة التغييرات أو شجرتها؛ والمقارنة تُبرز الكلمات دائماً.
 */
@Composable
private fun DisplaySettings(s: ViewSettings, update: ((ViewSettings) -> ViewSettings) -> Unit) {
    Section(R.string.display_text)
    Text(stringResource(R.string.font_size, s.fontSize))
    Slider(
        value = s.fontSize.toFloat(),
        onValueChange = { v -> update { it.copy(fontSize = v.roundToInt()) } },
        valueRange = 12f..26f,
        steps = 13,
    )
    Text(stringResource(R.string.line_height, String.format(Locale.ROOT, "%.1f", s.lineHeight)))
    Slider(
        value = s.lineHeight,
        onValueChange = { v -> update { it.copy(lineHeight = (v * 10).roundToInt() / 10f) } },
        valueRange = 1.2f..2.4f,
        steps = 11,
    )
    // أسماء اللغتين بلغتيهما، في كل واجهة (P4.48)
    Choice(R.string.language, s.language, listOf(AppLanguage.SYSTEM to R.string.language_system, AppLanguage.ARABIC to R.string.language_arabic, AppLanguage.ENGLISH to R.string.language_english)) { v -> update { it.copy(language = v) } }
    Choice(R.string.theme, s.theme, listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)) { v -> update { it.copy(theme = v) } }
    ColorThemeChoice(s.colorTheme) { v -> update { it.copy(colorTheme = v) } }
    Choice(R.string.default_direction, s.defaultDirection, listOf(TextDirection.AUTO to R.string.dir_auto, TextDirection.RTL to R.string.dir_rtl, TextDirection.LTR to R.string.dir_ltr)) { v -> update { it.copy(defaultDirection = v) } }
    Switched(R.string.wrap_code, s.wrapCode) { c -> update { it.copy(wrapCode = c) } }
    TableSettings(s.tableFit, s.tableFactor) { fit, factor -> update { it.copy(tableFit = fit, tableFactor = factor) } }

    HorizontalDivider()
    Section(R.string.display_compare)
    Choice(R.string.diff_layout, s.diffLayout, DIFF_LAYOUTS, hint = R.string.diff_layout_hint) { v -> update { it.copy(diffLayout = v) } }
    Choice(R.string.diff_inline, s.diffInline, DIFF_INLINES, hint = R.string.diff_inline_hint) { v -> update { it.copy(diffInline = v) } }
    Switched(R.string.strike_removed, s.strikeRemoved, hint = R.string.strike_removed_hint) { c -> update { it.copy(strikeRemoved = c) } }

    HorizontalDivider()
    Section(R.string.display_notes)
    Choice(R.string.notes_shown, s.noteFilter, NOTE_FILTERS_SHORT) { v -> update { it.copy(noteFilter = v) } }
    Choice(R.string.note_history, s.noteHistory, NOTE_HISTORIES, hint = R.string.note_history_hint) { v -> update { it.copy(noteHistory = v) } }
    if (s.noteHistory == NoteHistoryView.LAST_N) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.note_history_count, s.noteHistoryCount), Modifier.weight(1f))
            TextButton(enabled = s.noteHistoryCount > 1, onClick = { update { it.copy(noteHistoryCount = it.noteHistoryCount - 1) } }) { Text("−") }
            TextButton(enabled = s.noteHistoryCount < 20, onClick = { update { it.copy(noteHistoryCount = it.noteHistoryCount + 1) } }) { Text("+") }
        }
    }
}

/** ما يُعرض من سجلّ كل ملاحظة (P4.51). */
private val NOTE_HISTORIES = listOf(
    NoteHistoryView.LATEST to R.string.note_history_latest,
    NoteHistoryView.PREVIOUS to R.string.note_history_previous,
    NoteHistoryView.LAST_N to R.string.note_history_last_n,
)

/** أعداد السطور في السجلّ، في ⋮ السجلّ. */
internal val HISTORY_COUNTS = listOf(
    HistoryCounts.BOTH to R.string.history_counts_both,
    HistoryCounts.COMMIT to R.string.history_counts_commit,
    HistoryCounts.CUMULATIVE to R.string.history_counts_cumulative,
)

/** الملاحظات المعروضة بأسماء قصيرة تسعها أزرار متجاورة (الشرح في ⋮ العارض). */
private val NOTE_FILTERS_SHORT = listOf(
    NoteFilter.CURRENT to R.string.notes_current_short,
    NoteFilter.PREVIOUS to R.string.notes_previous_short,
    NoteFilter.BOTH to R.string.notes_both,
)

/** ملاءمة الجداول العريضة: تمرير كما كانت، أو عرض الشاشة، أو مضاعف منه بمعامل يختاره المستخدم. */
@Composable
private fun TableSettings(fit: TableFit, factor: Float, onChange: (TableFit, Float) -> Unit) {
    Text(stringResource(R.string.tables), style = MaterialTheme.typography.titleSmall)
    val fits = listOf(TableFit.OFF to R.string.table_fit_off, TableFit.SCREEN to R.string.table_fit_screen, TableFit.FACTOR to R.string.table_fit_factor)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        fits.forEachIndexed { i, (value, label) ->
            SegmentedButton(
                selected = fit == value,
                onClick = { onChange(value, factor) },
                shape = SegmentedButtonDefaults.itemShape(i, fits.size),
            ) { Text(stringResource(label), maxLines = 1) }
        }
    }
    if (fit == TableFit.FACTOR) {
        Text(stringResource(R.string.table_factor, String.format(Locale.ROOT, "%.2f", factor).trimEnd('0').trimEnd('.')))
        Slider(
            value = factor,
            onValueChange = { v -> onChange(fit, (v * 4).roundToInt() / 4f) },
            valueRange = 1.25f..3f,
            steps = 6,
        )
    }
    Text(stringResource(R.string.tables_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * التحديث في الخلفية: تشغيله، وكل كم ساعة، وعلى Wi-Fi فقط. عند تشغيله في أندرويد 13 فأحدث يُطلب إذن
 * الإشعارات؛ وإن رُفض يبقى التحديث بلا إشعار، ويُقال ذلك تحت الخيارات.
 */
@Composable
private fun BackgroundSettings(b: BackgroundUpdates, onChange: (BackgroundUpdates) -> Unit) {
    val context = LocalContext.current
    var notificationsOn by remember { mutableStateOf(UpdateNotifications.enabled(context)) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsOn = UpdateNotifications.enabled(context)
    }
    Text(stringResource(R.string.bg_title), style = MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.bg_enable), Modifier.weight(1f))
        Switch(checked = b.enabled, onCheckedChange = { on ->
            onChange(b.copy(enabled = on))
            if (on && Build.VERSION.SDK_INT >= 33 && !notificationsOn) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        })
    }
    if (!b.enabled) return
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        BackgroundUpdates.HOURS.forEachIndexed { i, h ->
            SegmentedButton(
                selected = b.everyHours == h,
                onClick = { onChange(b.copy(everyHours = h)) },
                shape = SegmentedButtonDefaults.itemShape(i, BackgroundUpdates.HOURS.size),
            ) { Text(stringResource(R.string.bg_hours, h), maxLines = 1) }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.bg_unmetered), Modifier.weight(1f))
        Switch(checked = b.unmeteredOnly, onCheckedChange = { c -> onChange(b.copy(unmeteredOnly = c)) })
    }
    Text(stringResource(R.string.bg_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (!notificationsOn) {
        Text(stringResource(R.string.bg_notifications_off), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}
