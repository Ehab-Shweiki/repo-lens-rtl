package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.ChangeKind
import io.github.ehabshweiki.repolens.core.ChangeRow
import io.github.ehabshweiki.repolens.core.CommitInfo
import io.github.ehabshweiki.repolens.core.FileFilterMode
import io.github.ehabshweiki.repolens.core.HistoryCounts
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.TreeFolder
import io.github.ehabshweiki.repolens.core.changeFolders
import io.github.ehabshweiki.repolens.core.changeRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ADDED = Color(0xFF1A7F37)
private val REMOVED = Color(0xFFCF222E)

/** «+12 −3» بلونيهما، وقبلها Σ للتراكمية. */
@Composable
fun LineCountsText(counts: Pair<Int, Int>, prefix: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (prefix.isNotEmpty()) Text(prefix + " ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("+${counts.first}", style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr), color = ADDED)
        Text(" −${counts.second}", style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr), color = REMOVED)
    }
}

/**
 * سجلّ المستودع أو مجلد منه في الشريط الجانبي (P5.7): نقرة على commit تعرض ما غيّره، ومن قائمته مقارنته
 * بـ commit آخر، وجعله مرجع الأعداد التراكمية، ووصفه، وشجرته كاملة. تحت كلٍّ أعداد سطوره وحده، والتراكمية
 * حتى المرجع، ورقمه على الفرع؛ وما يظهر منها يُختار من ⋮ كما في أندرويد.
 */
@Composable
fun LogPane(model: DesktopModel, modifier: Modifier) {
    val c = model.commits
    val view = c.log ?: return
    val entry = model.selected ?: return
    val s = model.state.settings
    val scope = rememberCoroutineScope()
    var options by remember { mutableStateOf(false) }
    val refIndex = c.referenceIndex()
    val ownOn = s.showLineCounts && s.historyCounts != HistoryCounts.CUMULATIVE
    val cumulativeOn = s.showLineCounts && s.historyCounts != HistoryCounts.COMMIT
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { model.github.pane = DesktopGitHub.Pane.FILES }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, tr("الملفات", "Files")) }
            Column(Modifier.weight(1f)) {
                Text(view.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull("${view.commits.size} commit", view.path.takeIf { it.isNotEmpty() }?.let(::ltr), entry.branch).joinToString(" · "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { options = true }) { Icon(Icons.Filled.MoreVert, tr("خيارات السجلّ", "History options")) }
                AppDropdownMenu(expanded = options, onDismissRequest = { options = false }) {
                    for ((mode, label) in HISTORY_COUNT_CHOICES) {
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { if (s.historyCounts == mode) Icon(Icons.Filled.Check, null) },
                            onClick = { options = false; model.updateSettings { it.copy(historyCounts = mode) } },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(tr("السطور المضافة والمحذوفة", "Added and removed lines")) },
                        leadingIcon = { if (s.showLineCounts) Icon(Icons.Filled.Check, null) },
                        onClick = { options = false; model.updateSettings { it.copy(showLineCounts = !it.showLineCounts) } },
                    )
                    DropdownMenuItem(
                        text = { Text(tr("أرقام الـ commits على الفرع", "Commit numbers on the branch")) },
                        leadingIcon = { if (s.showCommitNumbers) Icon(Icons.Filled.Check, null) },
                        onClick = { options = false; model.updateSettings { it.copy(showCommitNumbers = !it.showCommitNumbers) } },
                    )
                    if (c.reference != null) {
                        DropdownMenuItem(text = { Text(tr("إعادة المرجع إلى الأحدث", "Reset reference to latest")) }, onClick = { options = false; c.useReference(null) })
                    }
                    model.github.site(entry)?.let { site ->
                        val here = if (view.path.isEmpty()) Location.Log(entry.id) else Location.History(entry.id, view.path)
                        model.github.pageAt(entry, here)?.let { url ->
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(tr("فتح على ${site.name}", "Open on ${site.name}")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                                onClick = { options = false; model.browse(url) },
                            )
                        }
                    }
                }
            }
        }
        c.pick?.let { first ->
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.tertiaryContainer).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr("اختر الـ commit الآخر للمقارنة مع ${first.shortId}", "Choose the other commit to compare with ${first.shortId}"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                TextButton(onClick = c::cancelPick) { Text(tr("إلغاء", "Cancel")) }
            }
        }
        if (view.commits.isEmpty()) {
            Text(tr("لا commits هنا.", "No commits here."), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            itemsIndexed(view.commits, key = { _, commit -> commit.id }) { i, commit ->
                val own by produceState<Pair<Int, Int>?>(null, commit.id, view.path, ownOn) {
                    value = if (ownOn) withContext(Dispatchers.IO) { c.ownCounts(commit) } else null
                }
                val cumulative by produceState<Pair<Int, Int>?>(null, commit.id, view.path, cumulativeOn, refIndex) {
                    value = if (cumulativeOn) withContext(Dispatchers.IO) { c.cumulativeCounts(i) } else null
                }
                ContextMenuArea(items = { commitMenu(model, scope, commit, entry.id) }) {
                    CommitLine(
                        commit,
                        number = view.numbers[commit.id]?.takeIf { s.showCommitNumbers },
                        own = own,
                        cumulative = cumulative,
                        tag = if (c.reference != null && i == refIndex) tr("المرجع", "Reference") else null,
                        picked = c.pick?.id == commit.id,
                    ) { scope.launch { c.tap(commit) } }
                }
                HorizontalDivider()
            }
            if (view.shallow) {
                item {
                    Text(
                        tr("استنساخ سطحي: السجلّ يبدأ من حدّه، فلا تُعرض أرقام الـ commits.", "Shallow clone: history starts at its depth limit, so commit numbers aren't shown."),
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

internal val HISTORY_COUNT_CHOICES get() = listOf(
    HistoryCounts.BOTH to tr("أعداد كل commit والتراكمية", "Per-commit and cumulative counts"),
    HistoryCounts.COMMIT to tr("أعداد كل commit وحده", "Per-commit counts only"),
    HistoryCounts.CUMULATIVE to tr("الأعداد التراكمية وحدها", "Cumulative counts only"),
)

/** قائمة الزر الأيمن لـ commit في السجلّ. */
private fun commitMenu(model: DesktopModel, scope: CoroutineScope, commit: CommitInfo, repoId: String): List<ContextMenuItem> = buildList {
    val c = model.commits
    val parent = commit.parents.firstOrNull()
    add(ContextMenuItem(tr("ما غيّره هذا الـ commit", "Changes in this commit")) { scope.launch { c.openChanges(parent, commit.id, commit.shortMessage, fromLog = true) } })
    add(ContextMenuItem(tr("مقارنة مع commit آخر…", "Compare with another commit…")) { c.startPick(commit) })
    add(ContextMenuItem(tr("اجعله مرجع الأعداد التراكمية", "Use as reference for cumulative counts")) { c.useReference(commit) })
    add(ContextMenuItem(tr("وصف المقارنة", "Describe comparison")) { scope.launch { c.describe(commit) } })
    add(ContextMenuItem(tr("تصفّح شجرة الـ commit", "Browse commit tree")) {
        scope.launch {
            c.openChanges(parent, commit.id, commit.shortMessage, fromLog = true)
            c.showWhole(true)
        }
    })
    add(ContextMenuItem(tr("نسخ معرّف الـ commit", "Copy commit ID")) { copy(commit.id) })
    model.state.repo(repoId)?.let { entry ->
        model.github.pageAt(entry, Location.Changes(entry.id, null, commit.id))?.let { url ->
            add(ContextMenuItem(tr("فتح على ${model.github.site(entry)?.name}", "Open on ${model.github.site(entry)?.name}")) { model.browse(url) })
        }
    }
}

/** سطر commit: عنوانه، ومؤلفه وتاريخه ومعرّفه ورقمه وأعداده، وتحتها وسم المرجع والتراكمية. */
@Composable
fun CommitLine(
    commit: CommitInfo,
    number: Int?,
    own: Pair<Int, Int>?,
    cumulative: Pair<Int, Int>?,
    tag: String?,
    picked: Boolean,
    onClick: () -> Unit,
) {
    val shade = when {
        picked -> MaterialTheme.colorScheme.secondaryContainer
        tag != null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    Column(Modifier.fillMaxWidth().background(shade).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            commit.shortMessage,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(commit.shortMessage)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${commit.authorName} · ${formatTime(commit.time)} · ${commit.shortId}" + (number?.let { " #$it" } ?: ""),
                Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            own?.let { LineCountsText(it) }
        }
        if (tag != null || cumulative != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                tag?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                cumulative?.let {
                    Spacer(Modifier.width(8.dp))
                    LineCountsText(it, "Σ")
                }
            }
        }
    }
}

/**
 * الملفات التي تغيّرت بين نسختين (P5.7)، في الشريط الجانبي بجانب ما يُفتح منها: قائمة أو شجرة أو الـ commit
 * كاملاً بعلامات ما تغيّر، بتصفية الملفات ومجاميع السطور. نقرة على العنوان تصف المقارنة.
 */
@Composable
fun CommitFilesPane(model: DesktopModel, modifier: Modifier) {
    val c = model.commits
    val v = c.changes ?: return
    val entry = model.state.repo(v.repoId) ?: return
    val s = model.state.settings
    val scope = rememberCoroutineScope()
    val ctrl = ctrlPressed()
    var filterMenu by remember { mutableStateOf(false) }
    var collapsed by remember(v) { mutableStateOf(emptySet<String>()) }
    val shown = remember(v, s.fileFilter, s.customFilter) { c.shown() }
    val shownPath = (model.location as? Location.Diff)?.takeIf { it.rev == v.to && it.repoId == v.repoId }?.path
        ?: (model.location as? Location.File)?.takeIf { it.rev == v.to && it.repoId == v.repoId }?.path
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = c::back) { Icon(Icons.AutoMirrored.Filled.ArrowForward, if (v.fromLog) tr("السجلّ", "History") else tr("الملفات", "Files")) }
            // نقرة على العنوان تصف المقارنة، كرأس شاشة التغييرات في أندرويد
            Column(Modifier.weight(1f).clickable { scope.launch { c.describe() } }) {
                Text(v.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall.copy(textDirection = directionOf(v.title)))
                Text(
                    listOfNotNull(ltr(v.range), v.between?.takeIf { it > 0 }?.let { tr("بينهما $it commits", "$it commits between them") }).joinToString(" · "),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            model.github.pageAt(entry, Location.Changes(entry.id, v.from, v.to))?.let { url ->
                IconButton(onClick = { model.browse(url) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, tr("فتح على ${model.github.site(entry)?.name}", "Open on ${model.github.site(entry)?.name}")) }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(selected = !c.whole && !s.changesAsTree, onClick = { c.showWhole(false); model.updateSettings { it.copy(changesAsTree = false) } }, label = { Text(tr("قائمة", "List")) })
            FilterChip(selected = !c.whole && s.changesAsTree, onClick = { c.showWhole(false); model.updateSettings { it.copy(changesAsTree = true) } }, label = { Text(tr("شجرة", "Tree")) })
            FilterChip(selected = c.whole, onClick = { c.showWhole(true) }, label = { Text(tr("الـ commit كاملاً", "Whole commit")) })
            Box {
                IconButton(onClick = { filterMenu = true }) { Icon(Icons.Filled.FilterList, tr("تصفية الملفات", "Filter files")) }
                AppDropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                    for ((mode, label) in FILTER_CHOICES) {
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { if (s.fileFilter == mode) Icon(Icons.Filled.Check, null) },
                            onClick = { filterMenu = false; model.updateSettings { it.copy(fileFilter = mode) } },
                        )
                    }
                }
            }
            if (!c.whole && s.changesAsTree) {
                IconButton(onClick = { collapsed = emptySet() }) { Icon(Icons.Filled.UnfoldMore, tr("فتح الكل", "Expand all")) }
                IconButton(onClick = { collapsed = changeFolders(shown) }) { Icon(Icons.Filled.UnfoldLess, tr("طيّ الكل", "Collapse all")) }
            }
        }
        if (s.fileFilter == FileFilterMode.CUSTOM) {
            OutlinedTextField(
                value = s.customFilter,
                onValueChange = { t -> model.updateSettings { it.copy(customFilter = t) } },
                singleLine = true,
                placeholder = { Text("md, txt, *.json") },
                label = { Text(tr("الأنواع المعروضة", "Shown types")) },
                textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                fileCount(shown.size) + (if (shown.size != v.files.size) tr(" · يظهر ${shown.size} من ${v.files.size}", " · showing ${shown.size} of ${v.files.size}") else ""),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (s.showLineCounts) c.totals(shown)?.let { LineCountsText(it) }
        }
        HorizontalDivider()
        when {
            c.whole -> WholeCommitTree(model, shownPath, Modifier.fillMaxWidth().weight(1f))
            shown.isEmpty() -> Text(if (v.files.isEmpty()) tr("لا تغييرات.", "No changes.") else tr("لا ملفات بهذه التصفية.", "No files match this filter."), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            s.changesAsTree -> LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(changeRows(shown, collapsed), key = { r -> if (r is ChangeRow.Folder) "d:" + r.path else "f:" + (r as ChangeRow.Leaf).change.path + r.change.kind }) { r ->
                    when (r) {
                        is ChangeRow.Folder -> Row(
                            Modifier.fillMaxWidth()
                                .clickable { collapsed = if (r.path in collapsed) collapsed - r.path else collapsed + r.path }
                                .padding(start = (8 + r.depth * 16).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (r.collapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
                            Icon(Icons.Filled.Folder, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val name = r.path.substringAfterLast('/')
                            Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(name)))
                            Text("${r.files}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (s.showLineCounts && r.added != null) {
                                Spacer(Modifier.width(6.dp))
                                LineCountsText(r.added!! to (r.removed ?: 0))
                            }
                        }
                        is ChangeRow.Leaf -> ChangeLine(
                            mark = r.change.kind,
                            name = r.change.path.substringAfterLast('/'),
                            depth = r.depth,
                            counts = r.change.added?.takeIf { s.showLineCounts }?.let { it to (r.change.removed ?: 0) },
                            shown = r.change.path == shownPath,
                            menu = { changeMenu(model, r.change.path) { c.openChange(r.change, newTab = true) } },
                        ) { c.openChange(r.change, newTab = ctrl()) }
                    }
                }
            }
            else -> ChangedFilesList(shown, shownPath, onCopy = { model.copyPath(v.repoId, it) }, onNewTab = { f -> c.openChange(f, newTab = true) }) { f -> c.openChange(f, newTab = ctrl()) }
        }
    }
}

internal val FILTER_CHOICES get() = listOf(
    FileFilterMode.ALL to tr("كل الملفات", "All files"),
    FileFilterMode.MARKDOWN to tr("ملفات Markdown وحدها", "Markdown files only"),
    FileFilterMode.CUSTOM to tr("أنواع مختارة…", "Selected types…"),
)

private fun changeMenu(model: DesktopModel, path: String, onNewTab: () -> Unit): List<ContextMenuItem> = listOf(
    ContextMenuItem(tr("فتح في تبويب جديد", "Open in new tab"), onNewTab),
    ContextMenuItem(tr("نسخ المسار", "Copy path")) { model.copyPath(model.commits.changes?.repoId, path) },
)

/** سطر ملف في شجرة: علامة تغيّره بلونها، واسمه، وأعداده. */
@Composable
private fun ChangeLine(
    mark: ChangeKind?,
    name: String,
    depth: Int,
    counts: Pair<Int, Int>?,
    shown: Boolean,
    menu: () -> List<ContextMenuItem>,
    onClick: () -> Unit,
) {
    ContextMenuArea(items = menu) {
        Row(
            Modifier.fillMaxWidth()
                .background(if (shown) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(start = (8 + depth * 16).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(18.dp))
            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                name,
                Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (mark != null) FontWeight.SemiBold else FontWeight.Normal,
                style = LocalTextStyle.current.copy(textDirection = directionOf(name)),
            )
            mark?.let {
                val (sign, color) = changeSign(it)
                Spacer(Modifier.width(6.dp))
                Text(sign, color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            counts?.let { LineCountsText(it) }
        }
    }
}

fun changeSign(kind: ChangeKind): Pair<String, Color> = when (kind) {
    ChangeKind.ADDED, ChangeKind.COPIED -> "+" to ADDED
    ChangeKind.DELETED -> "−" to REMOVED
    ChangeKind.RENAMED -> "→" to Color(0xFF0969DA)
    ChangeKind.MODIFIED -> "~" to Color(0xFF0969DA)
}

/**
 * الـ commit كاملاً (P5.7، «تصفّح شجرة الـ commit» في أندرويد): كل ملفات النسخة، وما تغيّر منها بعلامته،
 * والمجلدات التي فيها تغيير بنقطة ومفتوحة أولاً. ما تغيّر يُفتح مقارنةً، والباقي بنسخته.
 */
@Composable
private fun WholeCommitTree(model: DesktopModel, shownPath: String?, modifier: Modifier) {
    val c = model.commits
    val v = c.changes ?: return
    LaunchedEffect(v.to) { c.loadAllFiles() }
    val tree = c.allFiles?.takeIf { it.first == v.to }?.second
    val marks = remember(v) { c.marks() }
    val changedDirs = remember(v) { changeFolders(v.files) }
    var open by remember(v) { mutableStateOf(changedDirs) }
    val ctrl = ctrlPressed()
    if (tree == null) {
        Text(tr("تُقرأ ملفات الـ commit…", "Loading commit files…"), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
        return
    }
    val rows = remember(tree, open) { tree.rows(open) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("${tree.size} ملفاً في الـ commit", "${tree.size} files in the commit"), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = { open = allFolders(tree) }) { Icon(Icons.Filled.UnfoldMore, tr("فتح الكل", "Expand all")) }
            IconButton(onClick = { open = emptySet() }) { Icon(Icons.Filled.UnfoldLess, tr("طيّ الكل", "Collapse all")) }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(rows, key = { (if (it is TreeFolder) "d:" else "f:") + it.path }) { r ->
                when (r) {
                    is TreeFolder -> Row(
                        Modifier.fillMaxWidth()
                            .clickable { open = if (r.path in open) open - r.path else open + r.path }
                            .padding(start = (8 + r.depth * 16).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (r.open) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
                        Icon(Icons.Filled.Folder, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(r.name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(r.name)))
                        if (r.path in changedDirs) {
                            Spacer(Modifier.width(6.dp))
                            Text("●", color = Color(0xFF0969DA), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    is TreeFile -> ChangeLine(
                        mark = marks[r.path],
                        name = r.name,
                        depth = r.depth,
                        counts = null,
                        shown = r.path == shownPath,
                        menu = { changeMenu(model, r.path) { c.openTreeFile(r.path, newTab = true) } },
                    ) { c.openTreeFile(r.path, newTab = ctrl()) }
                }
            }
        }
    }
}

/** كل مجلدات الشجرة، لفتح الكل. */
private fun allFolders(tree: io.github.ehabshweiki.repolens.core.FileTree): Set<String> {
    val out = HashSet<String>()
    var rows = tree.rows(emptySet())
    // كل دورة تفتح مستوى أعمق، إلى أن لا يظهر مجلد جديد
    while (true) {
        val folders = rows.filterIsInstance<TreeFolder>().map { it.path }.toSet()
        if (out.containsAll(folders)) return out
        out += folders
        rows = tree.rows(out)
    }
}
