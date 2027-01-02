package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoFolder
import io.github.ehabshweiki.repolens.core.RepoSort
import kotlinx.coroutines.launch

/** «مستودع واحد»، «مستودعان»، «3 مستودعات»، «11 مستودعاً». */
fun repoCount(n: Int): String = when {
    n == 1 -> tr("مستودع واحد", "1 repository")
    n == 2 -> tr("مستودعان", "2 repositories")
    n % 100 in 3..10 -> tr("$n مستودعات", "$n repositories")
    else -> tr("$n مستودعاً", "$n repositories")
}

/** اسم يُطلب في نافذة صغيرة: مجلد جديد (ويُنقل إليه مستودع إن طُلب)، أو اسم جديد لمجلد. */
private sealed interface NameAsk {
    data class NewFolder(val moveRepo: String?) : NameAsk
    data class Rename(val folder: RepoFolder) : NameAsk
}

private val SORT_CHOICES get() = listOf(RepoSort.ADDED to tr("تاريخ الإضافة", "Date added"), RepoSort.OPENED to tr("آخر فتح", "Last opened"), RepoSort.NAME to tr("الاسم", "Name"))

/**
 * قائمة المستودعات في الشريط الجانبي (P5.8)، كالصفحة الرئيسية في أندرويد: المجلدات أولاً، يُفتح كلٌّ منها
 * في مكانه، ثم المستودعات خارجها؛ والكل بالترتيب المختار. في رأسها: الترتيب، ومجلد جديد، و«تحديث الكل».
 */
@Composable
fun RepoListPane(model: DesktopModel, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var ask by remember { mutableStateOf<NameAsk?>(null) }
    var branchFor by remember { mutableStateOf<RepoEntry?>(null) }
    var removing by remember { mutableStateOf<RepoFolder?>(null) }
    var sortOpen by remember { mutableStateOf(false) }
    val settings = model.state.settings
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("المستودعات", "Repositories"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { sortOpen = true }) {
                Icon(Icons.AutoMirrored.Filled.Sort, tr("ترتيب المستودعات", "Sort repositories"))
                AppDropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                    // أولاً: جمع المستودعات بحسابها (P4.46)، ثم الترتيبات
                    DropdownMenuItem(
                        text = { Text(tr("جمع بحسب الحساب", "Group by account")) },
                        leadingIcon = { Checkbox(checked = settings.groupByAccount, onCheckedChange = null) },
                        onClick = { model.toggleGroupByAccount(); sortOpen = false },
                    )
                    HorizontalDividerSmall()
                    SORT_CHOICES.forEach { (sort, label) ->
                        val current = settings.repoSort == sort
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (!current) label
                                    else label + if (settings.repoSortAscending) tr("  ↑ تصاعدي", "  ↑ ascending") else tr("  ↓ تنازلي", "  ↓ descending"),
                                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = { model.sortRepos(sort); sortOpen = false },
                        )
                    }
                    HorizontalDividerSmall()
                    Text(
                        tr("اختيار الترتيب نفسه مرة أخرى يعكس اتجاهه.", "Choosing the same order again reverses it."),
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // مستودع من مجلد على الجهاز (P4.58)، فيه git أو ملفات فقط
            IconButton(onClick = { chooseFolderToImport()?.let { model.startImport(it) } }, enabled = model.progress == null) {
                Icon(Icons.Filled.DriveFolderUpload, tr("استيراد مجلد من الجهاز…", "Import a folder from this computer…"))
            }
            IconButton(onClick = { ask = NameAsk.NewFolder(null) }) { Icon(Icons.Filled.CreateNewFolder, tr("مجلد جديد…", "New folder…")) }
            IconButton(onClick = { model.startUpdateAll() }, enabled = model.progress == null && model.state.repos.isNotEmpty()) {
                Icon(Icons.Filled.Sync, tr("تحديث الكل", "Update all"))
            }
        }
        val list = model.repoList()
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (list.folders.isEmpty() && list.repos.isEmpty()) {
                item {
                    Text(
                        tr("لا مستودعات بعد: الصق رابطاً في الأعلى ثم «استنساخ»، أو اختر من حساب GitHub، أو استورد مجلداً من الجهاز (زر المجلد أعلاه، أو اسحبه إلى النافذة).", "No repositories yet: paste a link above and choose “Clone”, pick one from a GitHub account, or import a folder from this computer (the folder button above, or drag it onto the window)."),
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            list.folders.forEach { f ->
                val open = f.folder.id in model.openFolders
                item(key = "folder:" + f.folder.id) {
                    ContextMenuArea(items = {
                        listOf(
                            androidx.compose.foundation.ContextMenuItem(if (open) tr("طيّ", "Collapse") else tr("فتح", "Expand")) { model.toggleRepoFolder(f.folder.id) },
                            // مستودعات هذا المجلد وحدها (P5.12، كأندرويد)
                            androidx.compose.foundation.ContextMenuItem(tr("تحديث مستودعات المجلد", "Update this folder's repositories")) { model.startUpdateAll(f.folder.id) },
                            androidx.compose.foundation.ContextMenuItem(tr("إعادة التسمية…", "Rename…")) { ask = NameAsk.Rename(f.folder) },
                            androidx.compose.foundation.ContextMenuItem(tr("إزالة المجلد (تبقى مستودعاته)…", "Remove folder (keeps its repositories)…")) { removing = f.folder },
                        )
                    }) {
                        Row(
                            Modifier.fillMaxWidth().clickable { model.toggleRepoFolder(f.folder.id) }.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (open) Icons.Filled.FolderOpen else Icons.Filled.Folder, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    f.folder.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium,
                                    style = LocalTextStyle.current.copy(textDirection = directionOf(f.folder.name)),
                                )
                                Text(
                                    if (f.repos == 0) tr("فارغ", "Empty") else repoCount(f.repos),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (f.unseen > 0) {
                                    Text(
                                        tr("جديد في ", "New in ") + repoCount(f.unseen),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (open) tr("طيّ", "Collapse") else tr("فتح", "Expand"))
                        }
                    }
                }
                if (open) {
                    val inside = model.reposIn(f.folder.id)
                    if (inside.isEmpty()) {
                        item(key = "empty:" + f.folder.id) {
                            Text(
                                tr("المجلد فارغ: انقل إليه مستودعاً من قائمته (النقر الأيمن ← نقل إلى…).", "This folder is empty: move a repository into it from the repository's menu (right-click → Move to…)."),
                                Modifier.padding(start = 42.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val groups = model.repoGroups(inside)
                    groups.forEach { g ->
                        if (groups.size > 1) item(key = "account:" + f.folder.id + ":" + (g.account?.id ?: "-")) { AccountHeader(g.account, indent = true) }
                        items(g.repos, key = { it.id }) { r ->
                            RepoRow(model, r, indent = true, onBranch = { branchFor = r }, onNewFolder = { ask = NameAsk.NewFolder(r.id) })
                        }
                    }
                }
            }
            // المستودعات خارج المجلدات، مجموعةً بحسابها وبين الحسابات خط ملوّن باسم الحساب (P4.46)
            val groups = model.repoGroups(list.repos)
            groups.forEach { g ->
                if (groups.size > 1) item(key = "account:" + (g.account?.id ?: "-")) { AccountHeader(g.account, indent = false) }
                items(g.repos, key = { it.id }) { r ->
                    RepoRow(model, r, indent = false, onBranch = { branchFor = r }, onNewFolder = { ask = NameAsk.NewFolder(r.id) })
                }
            }
        }
    }
    when (val a = ask) {
        is NameAsk.NewFolder -> NameDialog(
            title = if (a.moveRepo == null) tr("مجلد جديد", "New folder") else tr("نقل إلى مجلد جديد", "Move to new folder"),
            initial = "",
            confirm = tr("إنشاء", "Create"),
            onDone = { name -> model.createFolder(name, a.moveRepo) },
        ) { ask = null }
        is NameAsk.Rename -> NameDialog(title = tr("إعادة تسمية المجلد", "Rename folder"), initial = a.folder.name, confirm = tr("حفظ", "Save"), onDone = { name -> model.renameFolder(a.folder.id, name) }) { ask = null }
        null -> {}
    }
    branchFor?.let { r -> BranchDialog(model, r) { branchFor = null } }
    removing?.let { f ->
        AppAlertDialog(
            onDismissRequest = { removing = null },
            confirmButton = { TextButton(onClick = { model.deleteFolder(f.id); removing = null }) { Text(tr("إزالة", "Remove")) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("إلغاء", "Cancel")) } },
            title = { Text(tr("إزالة المجلد «${f.name}»؟", "Remove folder “${f.name}”?")) },
            text = { Text(tr("مستودعاته تعود إلى المستوى الأعلى، ولا يُحذف منها شيء.", "Its repositories move back to the top level; nothing is deleted from them.")) },
        )
    }
}

@Composable
private fun HorizontalDividerSmall() = androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 4.dp))

/** فاصل بين حسابين في قائمة المستودعات (P4.46): اسم الحساب وخط بلون غير لون القائمة. */
@Composable
private fun AccountHeader(account: HostAccount?, indent: Boolean) {
    val color = MaterialTheme.colorScheme.tertiary
    Row(
        Modifier.fillMaxWidth().padding(start = if (indent) 34.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            account?.let(::accountText) ?: tr("بلا حساب", "No account"),
            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Content),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = color)
    }
}

/**
 * مشاركة رابط المستودع (P4.46): صفحته على موقعه (أو رابط استنساخه)، تُنسخ كما هي أو رابطاً بصيغة Markdown، أو
 * تُرسل ببرنامج البريد.
 */
@Composable
fun ShareRepoDialog(model: DesktopModel, entry: RepoEntry, onClose: () -> Unit) {
    val link = model.shareLink(entry)
    AppAlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("مشاركة رابط «${entry.name}»", "Share link to “${entry.name}”")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(link, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { copy(link); model.message = tr("نُسخ الرابط", "Link copied"); onClose() }) { Text(tr("نسخ الرابط", "Copy link")) }
                    TextButton(onClick = { copy("[${entry.name}]($link)"); model.message = tr("نُسخ الرابط بصيغة Markdown", "Link copied as Markdown"); onClose() }) { Text(tr("نسخ بصيغة Markdown", "Copy as Markdown")) }
                    TextButton(onClick = { model.mail(entry.name, link); onClose() }) { Text(tr("إرسال بالبريد", "Send by email")) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(tr("إغلاق", "Close")) } },
    )
}

/** سطر مستودع: اسمه وفرعه، و«جديد» إن جاءه في الخلفية ما لم يُفتح؛ والمختار بزرَّي التحديث والحذف. */
@Composable
private fun RepoRow(model: DesktopModel, r: RepoEntry, indent: Boolean, onBranch: () -> Unit, onNewFolder: () -> Unit) {
    val scope = rememberCoroutineScope()
    val selected = r.id == model.selectedId
    ContextMenuArea(items = {
        repoMenu(model, r, onUpdate = { model.startUpdate() }, onBranch = onBranch, onNewFolder = onNewFolder) {
            scope.launch { model.storageDetails(r) }
        }
    }) {
        Row(
            Modifier.fillMaxWidth()
                .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background)
                .clickable {
                    model.select(r.id)
                    model.markSeen(r.id)
                }
                .padding(start = if (indent) 34.dp else 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Inventory2, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    r.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    style = LocalTextStyle.current.copy(textDirection = directionOf(r.name)),
                )
                // الفرع: النقر عليه يبدّله
                Text(
                    r.branch + if (r.shallow) tr("  · سطحي", "  · shallow") else "",
                    Modifier.clickable(onClick = onBranch),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = directionOf(r.branch)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // جاءه في الخلفية جديد لم يُفتح بعد
                r.lastUpdate?.takeIf { it.unseen && it.changedFiles > 0 }?.let { u ->
                    Text(
                        tr("جديد: تغيّر " + fileCount(u.changedFiles), "New: " + fileCount(u.changedFiles) + " changed"),
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (selected) {
                IconButton(onClick = { model.startUpdate() }, enabled = model.progress == null) { Icon(Icons.Filled.Refresh, tr("تحديث (F5)", "Update (F5)")) }
                IconButton(onClick = { model.removeFor = r.id }) { Icon(Icons.Filled.Delete, tr("حذف المستودع…", "Delete repository…")) }
            }
        }
    }
}

/**
 * تأكيد حذف المستودع (P5.12، كما في أندرويد): نسخته على الجهاز تُحذف وتبويباته تُغلق، ومعها تعليقاته التي لم
 * تُرسل. كان الحذف في سطح المكتب بنقرة واحدة بلا سؤال.
 */
@Composable
fun RemoveRepoDialog(model: DesktopModel, entry: RepoEntry, onClose: () -> Unit) {
    val unsent = model.comments.all.count { it.repoId == entry.id && !it.isSent }
    AppAlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("حذف المستودع", "Delete repository")) },
        text = {
            val question = tr("حذف النسخة المحلية من ${entry.name}؟ ستُغلق التبويبات التي تعرضه.", "Delete the local copy of ${entry.name}? Tabs showing it will be closed.")
            val also = tr("وستُحذف معه تعليقاته التي لم تُرسل ($unsent).", "Its comments that were not sent ($unsent) will be deleted too.")
            Text(if (unsent > 0) "$question $also" else question)
        },
        confirmButton = {
            TextButton(onClick = { onClose(); model.remove(entry.id) }) { Text(tr("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("إلغاء", "Cancel")) } },
    )
}

/** نافذة اسم: Enter يحفظ، والاسم الفارغ لا يُقبل. */
@Composable
private fun NameDialog(title: String, initial: String, confirm: String, onDone: (String) -> Unit, onClose: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    val submit = {
        if (name.isNotBlank()) {
            onDone(name)
            onClose()
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = submit, enabled = name.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("إلغاء", "Cancel")) } },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(tr("اسم المجلد", "Folder name")) },
                modifier = Modifier.width(360.dp).focusRequester(focus).onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) {
                        submit()
                        true
                    } else {
                        false
                    }
                },
            )
        },
    )
}

/**
 * تبديل فرع المستودع بين فروع نسخته. نسخة استُنسخ فيها فرع واحد لا تعرف غيره، فيُقال كيف تُضاف بفروعها كلها.
 */
@Composable
private fun BranchDialog(model: DesktopModel, entry: RepoEntry, onClose: () -> Unit) {
    val branches = remember(entry.id) { model.branchesOf(entry.id) }
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("إغلاق", "Close")) } },
        title = { Text(tr("فرع ${entry.name}", "Branch of ${entry.name}")) },
        text = {
            Column(Modifier.width(420.dp)) {
                if (branches.isEmpty()) Text(tr("تعذّرت قراءة فروع النسخة.", "Couldn't read the clone's branches."), style = MaterialTheme.typography.bodyMedium)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(branches, key = { it }) { b ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                model.switchBranch(entry.id, b)
                                onClose()
                            }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = b == entry.branch, onClick = {
                                model.switchBranch(entry.id, b)
                                onClose()
                            })
                            Text(b, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
                        }
                    }
                }
                if (branches.size <= 1) {
                    Text(
                        tr(
                            "في النسخة هذا الفرع وحده، لأنه اختير عند الاستنساخ. لفروع أخرى: احذف المستودع وأضفه من جديد بلا فرع محدد.",
                            "This clone has only this branch, because it was chosen when cloning. For other branches, delete the repository and add it again without a specific branch.",
                        ),
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

/**
 * خيارا الاستنساخ (P5.8)، كما في أندرويد: فرع واحد يُستنسخ وحده (فارغ: الافتراضي والفروع كلها)، و«سطحي»
 * لآخر commit وحده.
 */
@Composable
fun CloneDialog(
    initialUrl: String,
    accounts: List<HostAccount>,
    onClone: (url: String, branch: String?, shallow: Boolean, accountId: String?) -> Unit,
    onClose: () -> Unit,
) {
    var url by remember { mutableStateOf(initialUrl) }
    var branch by remember { mutableStateOf("") }
    var shallow by remember { mutableStateOf(false) }
    // حساب الرابط (P4.43): null لم يُختر (يُقترح الوحيد على خادمه)، "" بلا حساب، أو معرّف حساب
    var pick by remember { mutableStateOf<String?>(null) }
    val candidates = AccountBinding.candidates(accounts, normalizeRepoUrl(url.trim()))
    val accountId: String? = when {
        pick == "" -> null
        pick != null && candidates.any { it.id == pick } -> pick
        else -> candidates.singleOrNull()?.id
    }
    // أكثر من حساب على الخادم: يختار المستخدم أحدها أو «بلا حساب» صراحةً
    val undecided = candidates.size > 1 && pick == null
    val submit = {
        if (url.isNotBlank() && !undecided) {
            onClone(url, branch.trim().ifEmpty { null }, shallow, accountId)
            onClose()
        }
    }
    AppAlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = submit, enabled = url.isNotBlank() && !undecided) { Text(tr("استنساخ", "Clone")) } },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("إلغاء", "Cancel")) } },
        title = { Text(tr("استنساخ مستودع", "Clone repository")) },
        text = {
            Column(Modifier.width(520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    label = { Text(tr("رابط المستودع", "Repository link")) },
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (candidates.isNotEmpty()) {
                    Text(if (undecided) tr("الحساب: على هذا الخادم أكثر من حساب، يُختار أحدها.", "Account: this server has more than one account; choose one.") else tr("الحساب", "Account"), style = MaterialTheme.typography.titleSmall)
                    (candidates.map { it.id } + listOf("")).forEach { id ->
                        val a = candidates.firstOrNull { it.id == id }
                        val selected = if (id == "") accountId == null && !undecided else accountId == id && !undecided
                        Row(Modifier.fillMaxWidth().clickable { pick = id }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = { pick = id })
                            Text(a?.let(::accountText) ?: tr("بلا حساب (عام)", "No account (public)"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    singleLine = true,
                    label = { Text(tr("الفرع (فارغ: الافتراضي، مع الفروع كلها)", "Branch (empty: default, with all branches)")) },
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    tr("فرع محدد يُستنسخ وحده، فلا تُبدَّل الفروع بعدها.", "A specific branch is cloned alone, so you can't switch branches later."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth().clickable { shallow = !shallow }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = shallow, onCheckedChange = { shallow = it })
                    Column {
                        Text(tr("استنساخ سطحي: آخر commit وحده", "Shallow clone: latest commit only"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            tr("أسرع وأصغر، لكن بلا سجلّ سابق ولا مقارنة مع ما قبله.", "Faster and smaller, but with no earlier history and no comparison with what came before."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}
