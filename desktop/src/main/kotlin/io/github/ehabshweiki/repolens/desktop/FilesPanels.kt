package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.OutlinedTextField
import io.github.ehabshweiki.repolens.core.OpenedFile
import io.github.ehabshweiki.repolens.core.OpenedFiles
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.LocalEntry
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.LocalVersion
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.TreeFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.ComponentOrientation
import java.awt.FileDialog
import javax.swing.JFileChooser
import javax.swing.UIManager
import java.awt.Frame
import java.io.File

/** شارة صغيرة لملف أو مجلد محلي: خارج git، بلا تاريخ. */
@Composable
fun LocalBadge() {
    Text(
        tr("محلي", "Local"),
        Modifier.background(MaterialTheme.colorScheme.tertiaryContainer).padding(horizontal = 6.dp, vertical = 1.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
    )
}

/**
 * شجرة كل ملفات الفرع بجانب الملف المعروض (ومعها الملفات المحلية بشارتها)، كلوحة الشجرة في أندرويد: نقرة
 * على مجلد تفتحه أو تطويه، ونقرة على ملف تفتحه (ومع Ctrl في تبويب جديد). مجلدات الملف المعروض مفتوحة.
 */
@Composable
fun FileTreePane(model: DesktopModel, modifier: Modifier) {
    val tree = model.tree
    val open = model.treeOpen
    val rows = remember(tree, open) { tree?.rows(open).orEmpty() }
    val ctrl = ctrlPressed()
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                tree?.let { tr("${it.size} ملفاً", if (it.size == 1) "1 file" else "${it.size} files") } ?: "",
                Modifier.weight(1f).padding(start = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = model::expandAll) { Icon(Icons.Filled.UnfoldMore, tr("فتح الكل", "Expand all")) }
            IconButton(onClick = model::collapseAll) { Icon(Icons.Filled.UnfoldLess, tr("طيّ الكل", "Collapse all")) }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(rows, key = { (if (it is TreeFolder) "d:" else "f:") + it.path }) { r ->
                val shown = r is TreeFile && model.shownPath == r.path && model.location?.repoId == model.selectedId &&
                    ((model.location as? Location.File)?.local ?: false) == r.local
                ContextMenuArea(items = {
                    when (r) {
                        is TreeFolder -> listOf(
                            ContextMenuItem(if (r.open) tr("طيّ", "Collapse") else tr("فتح", "Expand")) { model.toggleFolder(r.path) },
                            ContextMenuItem(tr("نسخ المسار", "Copy path")) { model.copyPath(model.selectedId, r.path) },
                        )
                        is TreeFile -> fileMenu(model, r.path, isDir = false, local = r.local) { model.openTreeFile(r) } +
                            // الملف المحلي في الشجرة كما في قائمة المجلد (P5.12): إلى GitHub، أو يُحذف بعد سؤال
                            (if (!r.local) emptyList() else listOfNotNull(
                                model.selectedId?.takeIf(model::canUpload)?.let { id -> ContextMenuItem(tr("إرسال إلى GitHub…", "Send to GitHub…")) { model.askUpload(id, listOf(r.path)) } },
                                ContextMenuItem(tr("حذف الملف المحلي…", "Delete local file…")) { model.deleteLocalFor = r.path },
                            ))
                    }
                }) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (shown) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                        .clickable {
                            when (r) {
                                is TreeFolder -> model.toggleFolder(r.path)
                                is TreeFile -> model.openTreeFile(r, newTab = ctrl() && model.comparing == null)
                            }
                        }
                        .padding(start = (8 + r.depth * 16).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (r is TreeFolder) {
                        // مفتوحاً يشير إلى الأسفل، ومطويّاً إلى اتجاه القراءة: «›» في اللغات من اليسار، و«‹» في العربية (يُعكس وحده)
                        Icon(if (r.open) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
                        Icon(Icons.Filled.Folder, null, Modifier.size(18.dp))
                    } else {
                        Spacer(Modifier.width(18.dp))
                        Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        r.name,
                        Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (shown) FontWeight.Bold else FontWeight.Normal,
                        style = LocalTextStyle.current.copy(textDirection = directionOf(r.name)),
                    )
                    if (r is TreeFolder) {
                        Spacer(Modifier.width(6.dp))
                        Text("${r.files}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (r.local) {
                        Spacer(Modifier.width(6.dp))
                        LocalBadge()
                    }
                }
                }
            }
        }
    }
}

/** صف ملف أو مجلد محلي في قائمة المجلد: بشارته، ولملفٍّ زرّ حذف يسأل قبل الحذف. */
@Composable
fun LocalEntryRow(model: DesktopModel, e: LocalEntry) {
    val ctrl = ctrlPressed()
    var ask by remember { mutableStateOf(false) }
    val shown = (model.location as? Location.File)?.let { it.local && it.path == e.path } == true
    ContextMenuArea(items = {
        fileMenu(model, e.path, e.isDir, local = true) { model.openLocal(e) } +
            // إلى المستودع على GitHub: طلب سحب أو commit (P4.55)
            (if (e.isDir || !model.canUpload(model.selectedId.orEmpty())) emptyList() else listOf(ContextMenuItem(tr("إرسال إلى GitHub…", "Send to GitHub…")) { model.askUpload(model.selectedId.orEmpty(), listOf(e.path)) })) +
            (if (e.isDir) emptyList() else listOf(ContextMenuItem(tr("حذف الملف المحلي…", "Delete local file…")) { ask = true }))
    }) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (shown) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
            .clickable { model.openLocal(e, newTab = !e.isDir && ctrl() && model.comparing == null) }
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (e.isDir) Icons.Filled.Folder else Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            e.name,
            Modifier.weight(1f, fill = false).padding(vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(textDirection = directionOf(e.name)),
        )
        Spacer(Modifier.width(6.dp))
        LocalBadge()
        Spacer(Modifier.weight(1f))
        if (!e.isDir) IconButton(onClick = { ask = true }, Modifier.size(32.dp)) { Icon(Icons.Filled.Delete, tr("حذف الملف المحلي", "Delete local file"), Modifier.size(18.dp)) }
    }
    }
    if (ask) {
        AppAlertDialog(
            onDismissRequest = { ask = false },
            title = { Text(tr("حذف الملف المحلي", "Delete local file")) },
            text = { Text(tr("يُحذف «${e.name}» من هذا الجهاز. ليس في git، فلا يعود بتحديث.", "“${e.name}” will be deleted from this device. It isn't in git, so an update won't bring it back.")) },
            confirmButton = { TextButton(onClick = { ask = false; model.deleteLocal(e.path) }) { Text(tr("حذف", "Delete")) } },
            dismissButton = { TextButton(onClick = { ask = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}

/**
 * نسخ الملف المحلي المعروض (P4.50): الحالية ثم السابقة الأحدث أولاً، كلٌّ بوقته وحجمه، مع مقارنته بالحالية
 * وبالتي بعده وفتحه وحده؛ و«إضافة نسخة جديدة…» تكتب ملفاً من الجهاز فوقه وتحفظ الذي قبله. لا commit ولا git.
 */
@Composable
fun LocalVersionsMenu(model: DesktopModel, loc: Location.File) {
    var open by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val shown = LocalFiles.versionOf(loc.rev)
    val listing by produceState(emptyList<LocalVersion>() to 0L, loc, open) {
        value = withContext(Dispatchers.IO) { model.localVersions(loc.repoId, loc.path) }
    }
    val (versions, stamp) = listing
    val current = (versions.lastOrNull()?.n ?: 0) + 1
    val label = if (versions.isEmpty()) tr("النسخ", "Versions") else tr("النسخ ($current)", "Versions ($current)")
    Box {
        TextButton(onClick = { open = true }) { Text(label, maxLines = 1, softWrap = false) }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val when_ = { at: Long -> if (at > 0) java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(at)) else "" }
            DropdownMenuItem(
                text = { Text(tr("النسخة $current · الحالية", "Version $current · current") + "  " + when_(stamp)) },
                leadingIcon = { RadioButton(selected = shown == null, onClick = null) },
                onClick = { open = false; model.navigate(loc.copy(rev = null)) },
            )
            if (versions.isEmpty()) {
                DropdownMenuItem(text = { Text(tr("لا نسخ سابقة بعد: أضف نسخة جديدة لتقارن بينهما.", "No earlier versions yet: add a new version to compare them."), style = MaterialTheme.typography.bodySmall) }, onClick = {}, enabled = false)
            }
            for (v in versions.asReversed()) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(tr("النسخة ${v.n}", "Version ${v.n}") + "  " + when_(v.at) + "  · " + formatSize(v.size)) },
                    leadingIcon = { RadioButton(selected = shown == v.n, onClick = null) },
                    onClick = { open = false; model.navigate(loc.copy(rev = LocalFiles.versionRev(v.n))) },
                )
                Row(Modifier.padding(start = 40.dp, end = 8.dp)) {
                    TextButton(onClick = { open = false; model.compareLocalVersions(loc.repoId, loc.path, null, v.n) }) { Text(tr("مع الحالية", "With current")) }
                    // التي بعدها: النسخة التالية، أو الحالية للأخيرة
                    if (v.n + 1 < current) {
                        TextButton(onClick = { open = false; model.compareLocalVersions(loc.repoId, loc.path, v.n + 1, v.n) }) { Text(tr("مع التالية", "With next")) }
                    }
                }
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(tr("إضافة نسخة جديدة…", "Add a new version…")) },
                onClick = {
                    open = false
                    chooseLocalFiles().firstOrNull()?.let { f -> scope.launch { model.addLocalVersion(loc.repoId, loc.path, f) } }
                },
            )
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
}

/**
 * زر الملفات المفتوحة من خارج التطبيق في الشريط العلوي (P4.51): «فتح ملف…» من الجهاز، ثم الملفات التي فُتحت
 * من قبلُ الأحدث أولاً. والملف يُفتح أيضاً بالنقر المزدوج عليه (ارتباط .md) أو بسحبه إلى النافذة.
 */
@Composable
fun OpenedFilesButton(model: DesktopModel) {
    var open by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val files by produceState(emptyList<OpenedFile>(), open) {
        if (open) value = withContext(Dispatchers.IO) { model.openedFiles() }
    }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.FileOpen, tr("فتح ملف من الجهاز", "Open a file from this computer"))
        }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(tr("فتح ملف…", "Open a file…")) },
                onClick = {
                    open = false
                    val chosen = chooseFilesToOpen()
                    if (chosen.isNotEmpty()) scope.launch { model.openExternal(chosen) }
                },
            )
            DropdownMenuItem(
                text = { Text(tr("أو اسحبه إلى النافذة، أو افتحه بالنقر المزدوج", "Or drag it onto the window, or double-click it"), style = MaterialTheme.typography.bodySmall) },
                onClick = {},
                enabled = false,
            )
            if (files.isNotEmpty()) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text(tr("فُتحت من قبل", "Opened before"), style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
                for (f in files.take(30)) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val versions = if (f.versions > 0) tr(" · النسخة ${f.versions + 1}", " · version ${f.versions + 1}") else ""
                                Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(f.at)) + versions, style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        onClick = { open = false; model.openInNewTab(OpenedFiles.location(f.name)) },
                    )
                }
            }
        }
    }
}

/**
 * «حفظ في مستودع…» للملف المفتوح من خارج التطبيق [path]: يُختار المستودع (آخرها فتحاً أولاً) ثم مجلد فيه من
 * مجلدات git ومجلدات ملفاته المحلية، ويُضاف ملفاً محلياً هناك.
 */
@Composable
fun SaveToRepoDialog(model: DesktopModel, path: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val repos = remember(model.state.repos) { model.state.repos.sortedByDescending { it.lastOpenedAt ?: it.addedAt } }
    var repoId by remember { mutableStateOf(model.selected?.id ?: repos.firstOrNull()?.id) }
    var dir by remember(repoId) { mutableStateOf("") }
    var filter by remember(repoId) { mutableStateOf("") }
    val folders by produceState(emptyList<String>(), repoId) {
        value = repoId?.let { id -> withContext(Dispatchers.IO) { model.repoFolders(id) } }.orEmpty()
    }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("حفظ «${path.substringAfterLast('/')}» في مستودع", "Save “${path.substringAfterLast('/')}” to a repository")) },
        text = {
            Column(Modifier.width(460.dp)) {
                Text(
                    tr(
                        "يُضاف إلى المجلد المختار ملفاً محلياً، على هذا الجهاز وخارج git. وملف محلي بالاسم نفسه هناك يصير هذا نسخته الجديدة.",
                        "It is added to the chosen folder as a local file, on this computer and outside git. A local file of the same name there gets it as its new version.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (repos.isEmpty()) {
                    Text(tr("أضف مستودعاً أولاً، ثم احفظ الملف فيه.", "Add a repository first, then save the file to it."), Modifier.padding(top = 12.dp))
                    return@Column
                }
                Text(tr("المستودع", "Repository"), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelLarge)
                LazyColumn(Modifier.heightIn(max = 150.dp)) {
                    items(repos, key = { it.id }) { r ->
                        Row(Modifier.fillMaxWidth().clickable { repoId = r.id }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = repoId == r.id, onClick = { repoId = r.id })
                            Text(r.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(tr("المجلد", "Folder"), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
                if (folders.size > 8) {
                    OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), label = { Text(tr("تصفية المجلدات", "Filter folders")) }, singleLine = true)
                }
                val shown = folders.filter { filter.isBlank() || it.contains(filter.trim(), ignoreCase = true) }
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(shown) { f ->
                        Row(Modifier.fillMaxWidth().clickable { dir = f }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = dir == f, onClick = { dir = f })
                            Text(if (f.isEmpty()) tr("جذر المستودع", "The repository’s root") else f, maxLines = 2)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val id = repoId ?: return@TextButton
                onDismiss()
                scope.launch { model.saveOpenedTo(path, id, dir) }
            }, enabled = repoId != null) { Text(tr("حفظ", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) } },
    )
}

/** نافذة النظام لاختيار ملفات تُفتح في التطبيق (P4.51). */
fun chooseFilesToOpen(): List<File> {
    val d = FileDialog(null as Frame?, tr("فتح ملف", "Open a file"), FileDialog.LOAD)
    d.isMultipleMode = true
    d.isVisible = true
    return d.files?.toList().orEmpty()
}

/**
 * اختيار مجلد يُستورد مستودعاً (P4.58). نافذة الملفات في AWT لا تختار مجلداً في ويندوز، فهي نافذة Swing بشكل
 * النظام، ومن اليمين حين تكون الواجهة عربية؛ null إن أُلغيت.
 */
fun chooseFolderToImport(): File? {
    runCatching { if (UIManager.getLookAndFeel()?.id == "Metal") UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    val c = JFileChooser().apply {
        dialogTitle = tr("استيراد مجلد", "Import a folder")
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        isAcceptAllFileFilterUsed = false
        approveButtonText = tr("استيراد", "Import")
        if (!Lang.english) applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT)
    }
    return if (c.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) c.selectedFile else null
}

/** نافذة النظام لاختيار ملفات تُضاف محلياً إلى المجلد المفتوح. */
fun chooseLocalFiles(): List<File> {
    val d = FileDialog(null as Frame?, tr("إضافة ملفات محلية", "Add local files"), FileDialog.LOAD)
    d.isMultipleMode = true
    d.isVisible = true
    return d.files?.toList().orEmpty()
}

/** نافذة النظام لاختيار مكان الصفحة المصدَّرة، باسمها المقترح؛ null إن أُلغيت. */
fun chooseExportFile(name: String): File? {
    val d = FileDialog(null as Frame?, tr("حفظ الصفحة", "Save page"), FileDialog.SAVE)
    d.file = name
    d.isVisible = true
    val file = d.file ?: return null
    val dir = d.directory ?: return null
    return File(dir, file)
}

/**
 * تصدير المعروض صفحة HTML تُفتح في أي متصفح، كما في أندرويد: شكل المقارنة (يبدأ بما يُعرض)، وتفاصيل
 * المستودع (لا تُضمَّن إلا بإذن)، ثم نافذة الحفظ.
 */
@Composable
fun ExportDialog(model: DesktopModel, viewer: ChromiumViewer, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var layout by remember { mutableStateOf(viewer.ui.layout) }
    var details by remember { mutableStateOf(false) }
    val diff = model.location is Location.Diff
    AppAlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("تصدير صفحة HTML", "Export HTML page")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("صفحة واحدة بالتنسيق والألوان، تُفتح في أي متصفح دون التطبيق.", "A single page with formatting and colors that opens in any browser, without the app."))
                if (diff && layout != null) {
                    Text(tr("شكل المقارنة", "Comparison layout"), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(layout == "inline", { layout = "inline" }, label = { Text(tr("موحّد", "Unified")) })
                        FilterChip(layout == "under", { layout = "under" }, label = { Text(tr("موحّد، تحت السطر", "Unified, below the line")) })
                        FilterChip(layout == "split", { layout = "split" }, label = { Text(tr("جنباً إلى جنب", "Side by side")) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(details, { details = it })
                    Text(tr("تضمين تفاصيل المستودع: اسمه، والفروع والـ commits المقارَنة، وروابط ملفاته على المنصة", "Include repository details: its name, the compared branches and commits, and links to its files on the platform"), style = MaterialTheme.typography.bodyMedium)
                }
                model.exportName(details)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val name = model.exportName(details) ?: return@TextButton onClose()
                onClose()
                val file = chooseExportFile(name) ?: return@TextButton
                scope.launch { model.export(details, layout.takeIf { diff }, file) { viewer.export(it) } }
            }) { Text(tr("حفظ…", "Save…")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("إلغاء", "Cancel")) } },
    )
}
