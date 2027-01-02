package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoFolders
import java.awt.Cursor
import kotlin.math.roundToInt

/**
 * ما يُطلب تركيزه من لوحة المفاتيح: خانة رابط المستودع (Ctrl+L)، وخانة البحث في المجلد (Ctrl+P وCtrl+Shift+F).
 * خانة البحث لا تُرسم في كل الأحوال (قائمة الـ Issues مثلاً)، فيُطلب تركيزها بعدّاد تقرؤه حين تُرسم.
 */
class AppFocus {
    val link = FocusRequester()
    val search = FocusRequester()
    var searchAsked by mutableIntStateOf(0)
}

/** القوائم عند النقر الأيمن (وقوائم خانات النص) بألوان السمة، فاتحة أو داكنة. */
@Composable
fun ThemedContextMenus(content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    CompositionLocalProvider(
        LocalContextMenuRepresentation provides CountedContextMenus(DefaultContextMenuRepresentation(c.surfaceContainer, c.onSurface, c.secondaryContainer)),
        content = content,
    )
}

/**
 * حدّ بين لوحتين يُسحب لتغيير عرض [panel]: يحلّ محل الخط الفاصل، ويتغيّر المؤشر فوقه. العرض الجديد يُحفظ
 * حين يُترك الحدّ.
 */
@Composable
fun PaneHandle(model: DesktopModel, panel: Panel) {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val state = rememberDraggableState { px -> model.resize(panel, px / density.density, rtl) }
    Box(
        Modifier.fillMaxHeight().width(7.dp)
            .pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR)))
            .draggable(state, Orientation.Horizontal, onDragStopped = { model.saveLayout() }),
        contentAlignment = Alignment.Center,
    ) {
        VerticalDivider()
    }
}

/**
 * قائمة الرابط الذي نُقر بالزر الأيمن في العارض، عند موضع النقر، فوق صورة العارض ([OpenPopups]) كبقية
 * القوائم، وعنوانها مسار الرابط أو عنوانه.
 */
@Composable
fun BoxScope.LinkMenuPopup(model: DesktopModel) {
    val m = model.linkMenu ?: return
    val density = LocalDensity.current.density
    // موضع النقر من أعلى العارض وأيسره، مهما كان اتجاه الواجهة
    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset { IntOffset((m.x * density).roundToInt(), (m.y * density).roundToInt()) }.size(1.dp)) {
        AppDropdownMenu(expanded = true, onDismissRequest = { model.linkMenu = null }) {
            Text(
                m.title,
                Modifier.widthIn(max = 360.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            m.actions.forEach { a -> DropdownMenuItem(text = { Text(a.label) }, onClick = { model.linkAction(m, a) }) }
        }
    }
}

/** قائمة النقر الأيمن على ملف أو مجلد في القوائم (المجلد، والشجرة، ونتائج البحث). */
fun fileMenu(model: DesktopModel, path: String, isDir: Boolean, local: Boolean = false, onOpen: () -> Unit): List<ContextMenuItem> = buildList {
    add(ContextMenuItem(tr("فتح", "Open"), onOpen))
    if (!isDir) {
        add(ContextMenuItem(tr("فتح في تبويب جديد", "Open in new tab")) { model.openFileInNewTab(path, local) })
        if (model.location is io.github.ehabshweiki.repolens.core.Location.File && model.comparing == null) {
            add(ContextMenuItem(tr("مقارنة الملف المفتوح به", "Compare the open file with it")) { model.compareWith(path, local) })
        }
        // مقارنة ملفين تبدأ من القائمة أو الشجرة (P5.9): هذا جهة، والملف الذي يُنقر بعده الجهة الأخرى
        if (model.comparing == null) add(ContextMenuItem(tr("مقارنة بملف آخر…", "Compare with another file…")) { model.startCompareFrom(path, local) })
    }
    // سجلّ المجلد في الشريط الجانبي (P5.7)
    if (isDir && !local) add(ContextMenuItem(tr("سجلّ المجلد", "Folder history")) { model.commits.openLogLater(path) })
    add(ContextMenuItem(tr("نسخ المسار", "Copy path")) { model.copyPath(model.selectedId, path) })
    // الملف أو المجلد في الفرع على موقع المستودع وباسمه (P4.28، P4.33)؛ الملف المحلي ليس هناك
    if (!local) model.selected?.let { entry ->
        val loc = if (isDir) Location.Dir(entry.id, path) else Location.File(entry.id, path)
        model.github.pageAt(entry, loc)?.let { url -> add(ContextMenuItem(tr("فتح على ${model.github.site(entry)?.name}", "Open on ${model.github.site(entry)?.name}")) { model.browse(url) }) }
    }
}

/**
 * قائمة النقر الأيمن على مستودع في الشريط الجانبي: تحديثه، وفرعه، ونقله بين المجلدات (P5.8)، وموقعه،
 * ومكان حفظه.
 */
fun repoMenu(
    model: DesktopModel,
    entry: RepoEntry,
    onUpdate: () -> Unit,
    onBranch: () -> Unit,
    onNewFolder: () -> Unit,
    onStorage: () -> Unit,
): List<ContextMenuItem> = buildList {
    add(ContextMenuItem(tr("تحديث", "Update")) {
        model.select(entry.id)
        onUpdate()
    })
    add(ContextMenuItem(tr("الفرع: ${ltr(entry.branch)}…", "Branch: ${ltr(entry.branch)}…"), onBranch))
    // المجلدات: نقله إلى أيٍّ منها، أو إخراجه إلى المستوى الأعلى، أو إلى مجلد جديد
    val current = RepoFolders.folderOf(model.state, entry)
    model.state.folders.filter { it.id != current?.id }.sortedBy { it.name.lowercase() }.forEach { f ->
        add(ContextMenuItem(tr("نقل إلى «${f.name}»", "Move to “${f.name}”")) { model.moveToFolder(entry.id, f.id) })
    }
    if (current != null) add(ContextMenuItem(tr("إخراج من «${current.name}»", "Move out of “${current.name}”")) { model.moveToFolder(entry.id, null) })
    add(ContextMenuItem(tr("نقل إلى مجلد جديد…", "Move to new folder…"), onNewFolder))
    model.github.repoUrl(entry)?.let { url -> add(ContextMenuItem(tr("فتح على ${model.github.site(entry)?.name}", "Open on ${model.github.site(entry)?.name}")) { model.browse(url) }) }
    // مجلد مستورد بلا موقع (P4.58): لا رابط يُشارك، ويُنسخ مسار المجلد
    if (entry.source == null || entry.remote != null) {
        add(ContextMenuItem(tr("مشاركة رابط المستودع…", "Share repository link…")) { model.shareFor = entry.id })
        add(ContextMenuItem(tr("نسخ رابط المستودع", "Copy repository link")) { copy(model.shareLink(entry)) })
    }
    entry.source?.let { s -> add(ContextMenuItem(tr("نسخ مسار المجلد المستورد منه", "Copy the path of the imported folder")) { copy(s.location) }) }
    // الحساب الذي يُستنسخ به ويُحدَّث وتُرسل به تعليقاته (P4.43)
    val account = io.github.ehabshweiki.repolens.core.AccountBinding.of(model.state.accounts, entry)
    add(ContextMenuItem(tr("الحساب: ", "Account: ") + (account?.let(::accountText) ?: tr("بلا حساب", "No account")) + "…") { model.accountFor = entry.id })
    add(ContextMenuItem(tr("تفاصيل التخزين", "Storage details")) { onStorage() })
    add(ContextMenuItem(tr("فتح مجلد النسخة على الجهاز", "Open the local copy's folder")) { model.showStorage(entry) })
    add(ContextMenuItem(tr("حذف المستودع…", "Delete repository…")) { model.removeFor = entry.id })
}

/** قائمة الاختصارات (F1)، وما تفعله الفأرة. */
@Composable
fun ShortcutsDialog(onClose: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("تم", "Done")) } },
        title = { Text(tr("لوحة المفاتيح والفأرة", "Keyboard and mouse")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Shortcuts.help().forEach { (s, keys) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(s.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        // المفاتيح بحروف لاتينية من اليسار، ولو كانت الواجهة بالعربية
                        Text(ltr(keys.joinToString("  ·  ")), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                listOf(
                    tr("النقر الأيمن على ملف أو مجلد أو مستودع أو مجلد مستودعات أو تبويب أو commit في السجلّ، أو على رابط في العارض: قائمة أفعاله.", "Right-click a file, folder, repository, repository folder, tab, a commit in the history, or a link in the viewer: its actions menu."),
                    tr("شريط المسار فوق العارض: نقرة على جزء تفتح مجلده، ونقرة يمنى تنسخ المسار حتى هناك.", "Path bar above the viewer: click a part to open its folder; right-click to copy the path up to there."),
                    tr("Ctrl+نقرة على ملف أو رابط، أو نقرة بالزر الأوسط على رابط: في تبويب جديد.", "Ctrl+click a file or link, or middle-click a link: open in a new tab."),
                    tr("اسحب الحدّ بين الشريط الجانبي والعارض، أو بين العارض ولوحة السجلّ أو التعليق أو الملاحظات، لتغيير عرضها. يبقى العرض كما تُرك، وكذلك حجم النافذة.", "Drag the border between the sidebar and the viewer, or between the viewer and the history, comment or notes panel, to resize it. The width stays as you leave it, and so does the window size."),
                    tr("في العارض: F3 وShift+F3 بين نتائج البحث، وEscape يغلقه.", "In the viewer: F3 and Shift+F3 move between search results; Escape closes the search."),
                ).forEach { Text(it, Modifier.padding(vertical = 3.dp), style = MaterialTheme.typography.bodySmall) }
            }
        },
    )
}
