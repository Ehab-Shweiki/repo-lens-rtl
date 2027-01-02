package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.Check
import io.github.ehabshweiki.repolens.core.ColorTheme
import io.github.ehabshweiki.repolens.core.DesignTokens
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import io.github.ehabshweiki.repolens.core.NoteFilter
import io.github.ehabshweiki.repolens.core.NoteHistoryView
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.RadioButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.isTraySupported
import io.github.ehabshweiki.repolens.core.BackgroundUpdates
import io.github.ehabshweiki.repolens.core.DiffInline
import io.github.ehabshweiki.repolens.core.DiffLayout
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.SearchOptions
import io.github.ehabshweiki.repolens.core.TableFit
import io.github.ehabshweiki.repolens.core.TextDirection
import io.github.ehabshweiki.repolens.core.AppLanguage
import io.github.ehabshweiki.repolens.core.ThemeMode
import io.github.ehabshweiki.repolens.core.ViewSettings
import io.github.ehabshweiki.repolens.core.ViewerRequests
import kotlinx.coroutines.delay

/** عنوان التبويب: اسم الملف، و⇄ قبله للمقارنة. */
fun tabTitle(location: Location): String = when (location) {
    is Location.File -> location.path.substringAfterLast('/')
    is Location.Diff -> "⇄ " + location.path.substringAfterLast('/')
    is Location.Issue -> "#${location.number}"
    else -> ""
}

/** مسار ملف الموضع (ملف أو مقارنة)، أو null. */
fun pathOf(location: Location): String? = when (location) {
    is Location.File -> location.path
    is Location.Diff -> location.path
    else -> null
}

/** هل Ctrl مضغوط الآن في النافذة: Ctrl+نقرة تفتح في تبويب جديد، كالمتصفح. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ctrlPressed(): () -> Boolean {
    val info = LocalWindowInfo.current
    return { info.keyboardModifiers.isCtrlPressed }
}

/** شريط التبويبات فوق العارض: نقرة تعرض التبويب، و× أو الزر الأوسط تغلقه، و+ تفتح المعروض في تبويب جديد. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TabStrip(model: DesktopModel) {
    val ws = model.workspace
    if (ws.tabs.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ws.tabs.forEachIndexed { i, t ->
            val active = i == ws.active
            ContextMenuArea(items = {
                buildList {
                    add(ContextMenuItem(tr("إغلاق التبويب", "Close tab")) { model.closeTab(t.id) })
                    if (ws.tabs.size > 1) add(ContextMenuItem(tr("إغلاق التبويبات الأخرى", "Close other tabs")) { model.closeOtherTabs(t.id) })
                    add(ContextMenuItem(tr("تكرار التبويب", "Duplicate tab")) { model.openInNewTab(t.location) })
                    pathOf(t.location)?.let { p -> add(ContextMenuItem(tr("نسخ المسار", "Copy path")) { model.copyPath(t.location.repoId, p) }) }
                }
            }) {
            Row(
                Modifier
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    // زرّ الفأرة الأوسط يغلق التبويب (P5.10)، كما في المتصفحات
                    .onPointerEvent(PointerEventType.Release) { e -> if (e.button == PointerButton.Tertiary) model.closeTab(t.id) }
                    .clickable { model.activateTab(t.id) }
                    .padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val title = tabTitle(t.location)
                Text(
                    title,
                    Modifier.widthIn(max = 200.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = directionOf(title)),
                )
                IconButton(onClick = { model.closeTab(t.id) }, Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, tr("إغلاق التبويب (Ctrl+W)", "Close tab (Ctrl+W)"), Modifier.size(16.dp))
                }
            }
            }
        }
        model.location?.let { loc ->
            IconButton(onClick = { model.openInNewTab(loc) }, Modifier.size(32.dp)) { Icon(Icons.Filled.Add, tr("تبويب جديد (Ctrl+T)", "New tab (Ctrl+T)")) }
        }
    }
    HorizontalDivider()
}

/** خيارات البحث في النص: تعبير نمطي، وكلمة كاملة، وحالة الأحرف. تُحفظ، ويشترك فيها البحث في الملفات وداخل الملف. */
@Composable
fun SearchOptionChips(options: SearchOptions, onChange: (SearchOptions) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // سطر واحد لكل رقيقة: لا تنكسر حروفها عمودياً حين يضيق الشريط
        FilterChip(options.regex, { onChange(options.copy(regex = !options.regex)) }, label = { Text(".*", maxLines = 1, softWrap = false) })
        FilterChip(options.wholeWord, { onChange(options.copy(wholeWord = !options.wholeWord)) }, label = { Text(tr("كلمة كاملة", "Whole word"), maxLines = 1, softWrap = false) })
        FilterChip(options.matchCase, { onChange(options.copy(matchCase = !options.matchCase)) }, label = { Text("Aa", maxLines = 1, softWrap = false) })
    }
}

/** البحث في المجلد المفتوح: بالاسم أو في نص الملفات، بعد توقّف قصير عن الكتابة. */
@Composable
fun SearchBox(model: DesktopModel, focus: AppFocus? = null) {
    val options = model.state.settings.searchOptions
    // Ctrl+P وCtrl+Shift+F: التركيز في الخانة، ولو طُلب قبل أن تُرسم
    focus?.let { f -> LaunchedEffect(f.searchAsked) { if (f.searchAsked > 0) runCatching { f.search.requestFocus() } } }
    LaunchedEffect(model.query, model.searchMode, options, model.dir, model.selectedId, model.revision) {
        delay(250)
        model.search()
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        OutlinedTextField(
            value = model.query,
            onValueChange = { model.query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (model.query.isNotEmpty()) IconButton(onClick = { model.query = "" }) { Icon(Icons.Filled.Close, tr("مسح البحث", "Clear search")) }
            },
            placeholder = { Text(if (model.searchMode == DesktopModel.SearchMode.NAMES) tr("ابحث عن ملف أو مجلد هنا", "Search for a file or folder here") else tr("ابحث في نص الملفات هنا", "Search the text of files here")) },
            modifier = Modifier.fillMaxWidth().let { m -> focus?.let { m.focusRequester(it.search) } ?: m },
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(model.searchMode == DesktopModel.SearchMode.NAMES, { model.searchMode = DesktopModel.SearchMode.NAMES }, label = { Text(tr("الأسماء", "Names")) })
            FilterChip(model.searchMode == DesktopModel.SearchMode.TEXT, { model.searchMode = DesktopModel.SearchMode.TEXT }, label = { Text(tr("النص", "Text")) })
            if (model.searchMode == DesktopModel.SearchMode.TEXT) {
                Spacer(Modifier.width(8.dp))
                SearchOptionChips(options) { o -> model.updateSettings { it.copy(searchOptions = o) } }
            }
        }
    }
}

/** نتائج البحث مكان قائمة المجلد: نقرة تفتح، وCtrl+نقرة تفتح الملف في تبويب جديد. */
@Composable
fun SearchResults(model: DesktopModel, modifier: Modifier) {
    val ctrl = ctrlPressed()
    val small = MaterialTheme.typography.bodySmall
    Column(modifier) {
        val status = when {
            model.searchError != null -> tr("تعبير غير صالح: ${model.searchError}", "Invalid regex: ${model.searchError}")
            model.searching -> tr("يُبحث…", "Searching…")
            model.searchMode == DesktopModel.SearchMode.NAMES -> model.pathFound?.let { if (it.total == 0) tr("لا نتائج.", "No results.") else tr("${it.total} نتيجة", if (it.total == 1) "1 result" else "${it.total} results") }
            else -> model.textFound?.let { f ->
                when {
                    f.hits.isEmpty() -> tr("لا نتائج.", "No results.")
                    f.truncated -> tr(
                        "${f.hits.size} سطراً في ${f.files} ملفاً، والنتائج مقطوعة: ضيّق البحث",
                        "${f.hits.size} ${if (f.hits.size == 1) "line" else "lines"} in ${f.files} ${if (f.files == 1) "file" else "files"}; results truncated: narrow the search",
                    )
                    else -> tr(
                        "${f.hits.size} سطراً في ${f.files} ملفاً",
                        "${f.hits.size} ${if (f.hits.size == 1) "line" else "lines"} in ${f.files} ${if (f.files == 1) "file" else "files"}",
                    )
                }
            }
        }
        status?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = small, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(Modifier.fillMaxWidth()) {
            if (model.searchMode == DesktopModel.SearchMode.NAMES) {
                items(model.pathFound?.hits.orEmpty(), key = { "p:" + it.path }) { hit ->
                    ContextMenuArea(items = { fileMenu(model, hit.path, hit.isDir) { model.openHit(hit) } }) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { if (!hit.isDir && ctrl()) model.openFileInNewTab(hit.path) else model.openHit(hit) }
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (hit.isDir) Icons.Filled.Folder else Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(hit.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(hit.name)))
                            val parent = hit.path.substringBeforeLast('/', "")
                            if (parent.isNotEmpty()) Text(parent, maxLines = 1, overflow = TextOverflow.Ellipsis, style = small.copy(textDirection = directionOf(parent)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    }
                }
            } else {
                val hits = model.textFound?.hits.orEmpty()
                items(hits.size, key = { i -> "t:${hits[i].path}:${hits[i].line}:$i" }) { i ->
                    val hit = hits[i]
                    if (i == 0 || hits[i - 1].path != hit.path) {
                        Text(
                            hit.path,
                            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge.copy(textDirection = directionOf(hit.path)),
                        )
                    }
                    val mark = MaterialTheme.colorScheme.tertiaryContainer
                    val line = buildAnnotatedString {
                        append(hit.text)
                        val start = hit.start.coerceIn(0, hit.text.length)
                        val end = hit.end.coerceIn(start, hit.text.length)
                        if (end > start) addStyle(SpanStyle(background = mark, fontWeight = FontWeight.Bold), start, end)
                    }
                    val inNewTab = { model.selectedId?.let { id -> model.openInNewTab(Location.File(id, hit.path, line = hit.line, find = model.query.trim())) } }
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem(tr("فتح", "Open")) { model.openTextHit(hit) },
                            ContextMenuItem(tr("فتح في تبويب جديد", "Open in new tab")) { inNewTab() },
                            ContextMenuItem(tr("نسخ المسار", "Copy path")) { model.copyPath(model.selectedId, hit.path) },
                        )
                    }) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { if (ctrl()) inNewTab() else model.openTextHit(hit) }
                            .padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        Text("${hit.line}", Modifier.width(40.dp), style = small, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(line, maxLines = 2, overflow = TextOverflow.Ellipsis, style = small.copy(textDirection = directionOf(hit.text)))
                    }
                    }
                }
            }
        }
    }
}

/**
 * البحث داخل الملف المعروض (Ctrl+F): يعلّم العارض كل التطابقات، وEnter وShift+Enter (أو F3 في العارض)
 * تنتقل بينها. خياراته هي خيارات البحث في الملفات نفسها.
 */
@Composable
fun FindBar(viewer: ChromiumViewer, options: SearchOptions, onOptions: (SearchOptions) -> Unit) {
    val ui = viewer.ui
    val focus = androidx.compose.runtime.remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(ui.findQuery, options, ui.renderCount) {
        delay(150)
        val q = ui.findQuery.trim()
        if (q.isEmpty()) viewer.findClear() else viewer.find(ViewerRequests.findJson(q, options))
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedTextField(
            value = ui.findQuery,
            onValueChange = { ui.findQuery = it },
            singleLine = true,
            placeholder = { Text(tr("ابحث في هذا الملف", "Find in this file")) },
            // يضيق مع العارض (لوحة بجانبه) حتى 320dp على الأكثر
            modifier = Modifier.weight(2f, fill = false).widthIn(min = 120.dp, max = 320.dp).focusRequester(focus).onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.Enter, Key.NumPadEnter -> { viewer.findStep(if (e.isShiftPressed) -1 else 1); true }
                    Key.Escape -> { ui.findOpen = false; true }
                    else -> false
                }
            },
        )
        val count = when {
            ui.findError != null -> tr("تعبير غير صالح", "Invalid regex")
            ui.findQuery.isBlank() -> ""
            ui.found == 0 -> tr("لا تطابق", "No matches")
            else -> tr("${ui.foundIndex + 1} من ${ui.found}", "${ui.foundIndex + 1} of ${ui.found}")
        }
        Text(count, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        IconButton(onClick = { viewer.findStep(-1) }, enabled = ui.found > 0) { Icon(Icons.Filled.KeyboardArrowUp, tr("السابق (Shift+Enter)", "Previous (Shift+Enter)")) }
        IconButton(onClick = { viewer.findStep(1) }, enabled = ui.found > 0) { Icon(Icons.Filled.KeyboardArrowDown, tr("التالي (Enter)", "Next (Enter)")) }
        SearchOptionChips(options, onOptions)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { ui.findOpen = false }) { Icon(Icons.Filled.Close, tr("إغلاق البحث (Escape)", "Close search (Escape)")) }
    }
}

/** خيار من عدة في صف من الرقائق. */
@Composable
private fun <T> Choice(label: String, value: T, choices: List<Pair<T, String>>, onPick: (T) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            choices.forEach { (v, name) -> FilterChip(v == value, { onPick(v) }, label = { Text(name) }) }
        }
    }
}

/**
 * ألوان الواجهة (P4.57): دائرة بلون كل لوحة من [DesignTokens]، والمختارة بعلامة. ألوان الجهاز في أندرويد وحده،
 * فهي هنا الأزرق.
 */
@Composable
private fun ColorThemeChoice(value: ColorTheme, onPick: (ColorTheme) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val chosen = DesignTokens.palette(value).theme
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(tr("الألوان", "Colours"), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
            DesignTokens.palettes.forEach { p ->
                val selected = p.theme == chosen
                val name = tr(p.ar, p.en)
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(Color(p.roles(dark).primary))
                            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable { onPick(p.theme) }
                            .semantics { contentDescription = name; this.selected = selected },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Filled.Check, null, tint = Color(p.roles(dark).onPrimary), modifier = Modifier.size(20.dp))
                    }
                    Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

/** مفتاح بعنوانه في سطر، وتحته شرح إن كان. */
@Composable
internal fun Switched(label: String, checked: Boolean, hint: String? = null, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Switch(checked, onChange)
    }
    hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
}

/** مضاعفات عرض الجدول المتاحة، كمنزلق أندرويد. */
internal val TABLE_FACTORS = listOf(1.25f, 1.5f, 1.75f, 2f, 2.25f, 2.5f, 2.75f, 3f)

private fun factorText(f: Float): String = String.format(Locale.ROOT, "%.2f", f).trimEnd('0').trimEnd('.')

/** المضاعف التالي أو السابق في [TABLE_FACTORS]؛ قيمة بينها تذهب إلى أقرب جار في الاتجاه المطلوب. */
internal fun stepFactor(f: Float, step: Int): Float =
    if (step > 0) TABLE_FACTORS.firstOrNull { it > f + 0.01f } ?: TABLE_FACTORS.last()
    else TABLE_FACTORS.lastOrNull { it < f - 0.01f } ?: TABLE_FACTORS.first()

/** التبويب المعروض في الإعدادات، يبقى بين فتحها مرة وأخرى ما دام التطبيق يعمل. */
private var settingsTab by mutableStateOf(0)

/** تُفتح الإعدادات التالية على تبويب «الملاحظات» (عبر GitHub)، من قائمة الملاحظات في العارض كأندرويد (P5.12). */
fun showNotesSettingsTab() {
    settingsTab = 1
}

/**
 * إعدادات العرض نفسها التي في أندرويد ([ViewSettings])، ويُعاد رسم المعروض بها فوراً. في تبويبات كأندرويد
 * (P4.32): العرض (النص والمقارنة والملاحظات)، والملاحظات عبر GitHub (P4.52)، وعام (التحديث في الخلفية
 * والاختصارات). الحساب في نافذته من الشريط.
 */
@Composable
fun SettingsDialog(
    settings: ViewSettings,
    onChange: ((ViewSettings) -> ViewSettings) -> Unit,
    onShortcuts: () -> Unit,
    notes: (@Composable () -> Unit)? = null,
    onClose: () -> Unit,
) {
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("تم", "Done")) } },
        title = { Text(tr("الإعدادات", "Settings")) },
        text = {
            Column {
                // الملاحظات عبر GitHub في تبويبها (P4.52)، كأندرويد
                val tabs = listOfNotNull(tr("العرض", "Display"), notes?.let { tr("الملاحظات", "Notes") }, tr("عام", "General"))
                val tab = settingsTab.coerceIn(0, tabs.lastIndex)
                PrimaryTabRow(selectedTabIndex = tab) {
                    tabs.forEachIndexed { i, name ->
                        Tab(selected = tab == i, onClick = { settingsTab = i }, text = { Text(name) })
                    }
                }
                androidx.compose.runtime.key(tab) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                        when {
                            tab == 0 -> DisplaySettings(settings, onChange)
                            notes != null && tab == 1 -> notes()
                            else -> GeneralSettings(settings, onChange, onShortcuts)
                        }
                    }
                }
            }
        },
    )
}

/**
 * تبويب العرض: النص، ثم المقارنة (ومنها خط الشطب على المحذوف)، ثم الملاحظات. ما يُختار أثناء التصفح (شجرة
 * الملفات بمفتاح بجانب اسم المجلد) لا يتكرر هنا، والمقارنة تُبرز الكلمات دائماً (P4.37).
 */
@Composable
private fun DisplaySettings(settings: ViewSettings, onChange: ((ViewSettings) -> ViewSettings) -> Unit) {
    SectionTitle(tr("النص", "Text"))
    Choice(tr("اللغة", "Language"), if (settings.language == AppLanguage.ENGLISH) AppLanguage.ENGLISH else AppLanguage.ARABIC, listOf(AppLanguage.ARABIC to "العربية", AppLanguage.ENGLISH to "English")) { v -> onChange { it.copy(language = v) } }
    Choice(tr("السمة", "Theme"), settings.theme, listOf(ThemeMode.SYSTEM to tr("النظام", "System"), ThemeMode.LIGHT to tr("فاتحة", "Light"), ThemeMode.DARK to tr("داكنة", "Dark"))) { v -> onChange { it.copy(theme = v) } }
    ColorThemeChoice(settings.colorTheme) { v -> onChange { it.copy(colorTheme = v) } }
    Choice(tr("اتجاه النص الافتراضي", "Default text direction"), settings.defaultDirection, listOf(TextDirection.AUTO to tr("تلقائي", "Auto"), TextDirection.RTL to tr("من اليمين", "Right to left"), TextDirection.LTR to tr("من اليسار", "Left to right"))) { v -> onChange { it.copy(defaultDirection = v) } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("حجم الخط: ${settings.fontSize}", "Font size: ${settings.fontSize}"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { onChange { it.copy(fontSize = (it.fontSize - 1).coerceAtLeast(Shortcuts.FONT_MIN)) } }) { Text("−") }
        TextButton(onClick = { onChange { it.copy(fontSize = (it.fontSize + 1).coerceAtMost(Shortcuts.FONT_MAX)) } }) { Text("+") }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("تباعد الأسطر: ${String.format(Locale.ROOT, "%.1f", settings.lineHeight)}", "Line height: ${String.format(Locale.ROOT, "%.1f", settings.lineHeight)}"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { onChange { it.copy(lineHeight = ((it.lineHeight * 10).roundToInt() - 1).coerceAtLeast(12) / 10f) } }) { Text("−") }
        TextButton(onClick = { onChange { it.copy(lineHeight = ((it.lineHeight * 10).roundToInt() + 1).coerceAtMost(24) / 10f) } }) { Text("+") }
    }
    Switched(tr("التفاف أسطر الشيفرة", "Wrap code lines"), settings.wrapCode) { c -> onChange { it.copy(wrapCode = c) } }
    Choice(tr("الجداول العريضة", "Wide tables"), settings.tableFit, listOf(TableFit.SCREEN to tr("بعرض الصفحة", "Fit page width"), TableFit.FACTOR to tr("بمضاعف للصفحة", "Multiple of page width"), TableFit.OFF to tr("تمرير أفقي", "Scroll horizontally"))) { v -> onChange { it.copy(tableFit = v) } }
    // المضاعف نفسه يُختار (P5.9)، كمنزلق أندرويد: من 1.25 إلى 3 بخطوة ربع
    if (settings.tableFit == TableFit.FACTOR) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("عرض الجدول: ×${factorText(settings.tableFactor)} من عرض الصفحة", "Table width: ${factorText(settings.tableFactor)}× page width"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { onChange { it.copy(tableFactor = stepFactor(it.tableFactor, -1)) } }, enabled = settings.tableFactor > TABLE_FACTORS.first()) { Text("−") }
            TextButton(onClick = { onChange { it.copy(tableFactor = stepFactor(it.tableFactor, 1)) } }, enabled = settings.tableFactor < TABLE_FACTORS.last()) { Text("+") }
        }
    }
    Text(
        tr("عرض عمود بعينه يُغيَّر من الجدول نفسه، ويبقى لذلك الملف.", "A single column's width is changed in the table itself, and is kept for that file."),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    SectionTitle(tr("المقارنة", "Comparison"))
    Choice(tr("شكل المقارنة", "Comparison layout"), settings.diffLayout, DIFF_LAYOUTS) { v -> onChange { it.copy(diffLayout = v) } }
    Choice(tr("المقارنة الموحّدة", "Unified comparison"), settings.diffInline, DIFF_INLINES) { v -> onChange { it.copy(diffInline = v) } }
    Switched(tr("خط الشطب على المحذوف", "Strike through removed text"), settings.strikeRemoved, tr("إن أُطفئ ظهر المحذوف بلونه الأحمر وحده، فيسهل قراءته.", "When off, removed text is shown in red only, which makes it easier to read.")) { c -> onChange { it.copy(strikeRemoved = c) } }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    SectionTitle(tr("الملاحظات", "Notes"))
    Choice(tr("الملاحظات المعروضة", "Notes shown"), settings.noteFilter, listOf(NoteFilter.CURRENT to tr("الحالية", "Current"), NoteFilter.PREVIOUS to tr("السابقة", "Previous"), NoteFilter.BOTH to tr("كلاهما", "Both"))) { v -> onChange { it.copy(noteFilter = v) } }
    // ما يُعرض من سجلّ كل ملاحظة (P4.51): نصها والنص الذي كُتبت عليه
    Choice(
        tr("سجلّ كل ملاحظة", "History of each note"),
        settings.noteHistory,
        listOf(NoteHistoryView.LATEST to tr("الأخير", "Latest"), NoteHistoryView.PREVIOUS to tr("وما قبله", "And the one before"), NoteHistoryView.LAST_N to tr("آخر عدد", "Last few")),
    ) { v -> onChange { it.copy(noteHistory = v) } }
    if (settings.noteHistory == NoteHistoryView.LAST_N) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("السابقة المعروضة: ${settings.noteHistoryCount}", "Earlier entries shown: ${settings.noteHistoryCount}"), Modifier.weight(1f))
            TextButton(enabled = settings.noteHistoryCount > 1, onClick = { onChange { it.copy(noteHistoryCount = it.noteHistoryCount - 1) } }) { Text("−") }
            TextButton(enabled = settings.noteHistoryCount < 20, onClick = { onChange { it.copy(noteHistoryCount = it.noteHistoryCount + 1) } }) { Text("+") }
        }
    }
    Text(
        tr(
            "يشمل نص الملاحظة والنص الذي كُتبت عليه. لا تضيف نسخة جديدة من المستودع شيئاً، بل يضيف تعديل ذلك النص وحده، وتُذكر النسخة مرجعاً.",
            "Applies to the note's own text and to the text it was written on. A new version of the repository adds nothing: only an edit to that text does, with the version shown as a reference.",
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** تبويب عام: التحديث في الخلفية، والاختصارات. */
@Composable
private fun GeneralSettings(settings: ViewSettings, onChange: ((ViewSettings) -> ViewSettings) -> Unit, onShortcuts: () -> Unit) {
    // التحديث في الخلفية (P5.4): الإعداد نفسه الذي في أندرويد، بلا خيار الشبكة غير المحسوبة
    val bg = settings.background
    Switched(tr("التحديث في الخلفية", "Background updates"), bg.enabled) { on -> onChange { it.copy(background = it.background.copy(enabled = on)) } }
    if (bg.enabled) {
        Choice(tr("كل", "Every"), bg.everyHours, BackgroundUpdates.HOURS.map { it to DesktopBackground.hoursLabel(it) }) { h -> onChange { it.copy(background = it.background.copy(everyHours = h)) } }
    }
    Text(
        if (isTraySupported) {
            tr(
                "يُفحص كل مستودع في موعده ما دام التطبيق يعمل، ويُخبَر بما تغيّر بإشعار من ويندوز. وإغلاق النافذة يُبقي التطبيق في منطقة الإشعارات (بجانب الساعة)؛ و«خروج» من قائمة أيقونته يغلقه.",
                "Each repository is checked on schedule while the app is running, and changes are reported with a Windows notification. Closing the window keeps the app in the notification area (next to the clock); choose “Quit” from its icon menu to close it.",
            )
        } else {
            tr("يُفحص كل مستودع في موعده ما دامت النافذة مفتوحة، ويُخبَر بما تغيّر برسالة فيها.", "Each repository is checked on schedule while the window is open, and changes are reported with a message in it.")
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    // قائمة الاختصارات وما تفعله الفأرة (P5.5)
    TextButton(onClick = onShortcuts) { Text(tr("لوحة المفاتيح والفأرة (F1)", "Keyboard and mouse (F1)")) }
}

/** المقارنة الموحّدة (P4.29): الكلمات في السطر نفسه، أو القديم ثم الجديد تحته مباشرة. */
val DIFF_INLINES get() = listOf(DiffInline.IN_LINE to tr("في السطر", "In the line"), DiffInline.UNDER to tr("تحت السطر", "Below the line"))

/** أشكال المقارنة بأسمائها، في الإعدادات وفي قائمة شريط العارض. */
val DIFF_LAYOUTS get() = listOf(DiffLayout.AUTO to tr("تلقائي", "Auto"), DiffLayout.INLINE to tr("موحّد", "Unified"), DiffLayout.SIDE_BY_SIDE to tr("جنباً إلى جنب", "Side by side"))

/**
 * زر «شكل المقارنة» في شريط العارض: تلقائي أو موحّد أو جنباً إلى جنب، والموحّدة في السطر أو تحته،
 * دون الخروج إلى الإعدادات (كقائمة ⋮ في أندرويد). يبقى لكل المقارنات.
 */
@Composable
fun LayoutMenu(model: DesktopModel) {
    var open by remember { mutableStateOf(false) }
    val s = model.state.settings
    Box {
        TextButton(onClick = { open = true }) { Text(tr("شكل المقارنة", "Comparison layout"), maxLines = 1, softWrap = false) }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((value, label) in DIFF_LAYOUTS) {
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = { RadioButton(selected = s.diffLayout == value, onClick = null) },
                    onClick = { open = false; model.updateSettings { it.copy(diffLayout = value) } },
                )
            }
            if (s.diffLayout != DiffLayout.SIDE_BY_SIDE) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text(tr("المقارنة الموحّدة", "Unified comparison"), style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
                for ((value, label) in DIFF_INLINES) {
                    DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = { RadioButton(selected = s.diffInline == value, onClick = null) },
                        onClick = { open = false; model.updateSettings { it.copy(diffInline = value) } },
                    )
                }
            }
        }
    }
}


/**
 * وصف المعروض أو مقارنة من السجلّ (P4.38) بصفوف «اسم ← قيمة» بترتيب أندرويد. النص قابل للتحديد والنسخ،
 * وزرّ ينسخ الوصف كله.
 */
@Composable
fun DetailsDialog(details: Details, onClose: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("إغلاق", "Close")) } },
        dismissButton = {
            TextButton(onClick = { copy(details.rows.joinToString("\n") { (k, v) -> "$k: $v" }) }) { Text(tr("نسخ الوصف", "Copy description")) }
        },
        title = {
            Column {
                Text(details.title, maxLines = 2, style = MaterialTheme.typography.titleMedium.copy(textDirection = directionOf(details.title)))
                // الوصف يبدأ بما يخصّ المعروض (P4.40)، بلا سطر عام فوقه؛ العنوان الفرعي لنوافذ أخرى (مكان الحفظ)
                if (details.subtitle.isNotEmpty()) Text(details.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Column(Modifier.widthIn(min = 360.dp, max = 640.dp).verticalScroll(rememberScrollState())) {
                    for ((label, value) in details.rows) {
                        Text(label, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(value, style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(value)))
                    }
                }
            }
        },
    )
}
