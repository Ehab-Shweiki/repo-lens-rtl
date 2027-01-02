@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.ehabshweiki.repolens.ui

import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.OpenedFile
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.OpKind
import io.github.ehabshweiki.repolens.Operation
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.FolderSummary
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoFolder
import io.github.ehabshweiki.repolens.core.RepoFolders
import io.github.ehabshweiki.repolens.core.RepoGroup
import io.github.ehabshweiki.repolens.core.RepoGroups
import io.github.ehabshweiki.repolens.core.RepoSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * الصفحة الرئيسية: المجلدات ثم المستودعات التي ليست في مجلد؛ أو، بـ [folderId]، مستودعات ذلك المجلد
 * وحدها. ما يُعرض وترتيبه من [RepoFolders.list].
 */
@Composable
fun HomeScreen(env: ScreenEnv, folderId: String? = null) {
    val vm = env.vm
    val ops by vm.operations.collectAsStateWithLifecycle()
    val comments by vm.comments.collectAsStateWithLifecycle()
    val remote by vm.remoteComments.collectAsStateWithLifecycle()
    var branchFor by remember { mutableStateOf<RepoEntry?>(null) }
    var deleteFor by remember { mutableStateOf<RepoEntry?>(null) }
    var moveFor by remember { mutableStateOf<RepoEntry?>(null) }
    var storageFor by remember { mutableStateOf<RepoEntry?>(null) }
    var accountFor by remember { mutableStateOf<RepoEntry?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    var renameFor by remember { mutableStateOf<RepoFolder?>(null) }
    var removeFor by remember { mutableStateOf<RepoFolder?>(null) }
    // مجلد حُذف (من تبويب آخر) يُعرض كالمستوى الأعلى
    val folder = env.state.folders.firstOrNull { it.id == folderId }
    val settings = env.state.settings
    val list = remember(env.state.repos, env.state.folders, folder, settings.repoSort, settings.repoSortAscending) {
        RepoFolders.list(env.state, folder?.id, settings.repoSort, settings.repoSortAscending)
    }
    // المستودعات مجموعةً بحسابها (P4.46)، وبين الحسابات خط ملوّن باسم الحساب ما دام هناك أكثر من مجموعة
    val groups = remember(list.repos, env.state.accounts, settings.groupByAccount, settings.repoSort, settings.repoSortAscending) {
        if (settings.groupByAccount) RepoGroups.of(list.repos, env.state.accounts, settings.repoSort, settings.repoSortAscending)
        else listOf(RepoGroup(null, list.repos))
    }
    val headers = settings.groupByAccount && groups.size > 1
    val context = LocalContext.current
    val localChanges by vm.localChanges.collectAsStateWithLifecycle()
    val opened by produceState(emptyList<OpenedFile>(), localChanges) { value = withContext(Dispatchers.IO) { vm.openedFiles() } }
    var openedList by remember { mutableStateOf(false) }
    if (openedList) {
        OpenedFilesDialog(opened, onDismiss = { openedList = false }) { name ->
            openedList = false
            vm.navigate(OpenedFiles.location(name))
        }
    }

    ScreenScaffold(
        title = folder?.name ?: stringResource(R.string.app_name),
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = ops.values.any { it.kind == OpKind.FETCH },
        actions = {
            // الفرز بلا معنى لعنصر واحد، ويبقى في الشريط دائماً
            val sortable = list.folders.size + list.repos.size > 1
            if (sortable) {
                RepoSortButton(settings.repoSort, settings.repoSortAscending, vm::chooseRepoSort, settings.groupByAccount, vm::toggleGroupByAccount)
            }
            // الأهم أولاً، وما لا يتسع في هاتف ضيّق ينتقل إلى ⋮ فلا يدخل الشريط في زرّ الرجوع (P4.54)
            val items = buildList {
                if (folder == null) {
                    if (env.state.repos.isNotEmpty()) add(BarAction(Icons.Filled.Refresh, stringResource(R.string.update_all)) { vm.fetchAll() })
                } else if (list.repos.isNotEmpty()) {
                    add(BarAction(Icons.Filled.Refresh, stringResource(R.string.update_folder)) { vm.fetchFolder(folder.id) })
                }
                // يظهر ما دام هناك ما يُعرض: تعليقات المستخدم، أو نقاشات قُرئت من GitHub؛ والعدد لما لم يُرسل بعد
                if (comments.isNotEmpty() || remote.values.any { it.isNotEmpty() }) {
                    add(BarAction(Icons.AutoMirrored.Outlined.Comment, stringResource(R.string.comments), badge = comments.count { !it.isSent }) { vm.navigate(Location.Comments) })
                }
                if (folder == null) {
                    // ملفات فُتحت من خارج التطبيق (P4.51): يظهر ما دام منها شيء
                    if (opened.isNotEmpty()) add(BarAction(Icons.Outlined.FileOpen, stringResource(R.string.opened_files)) { openedList = true })
                    add(BarAction(Icons.Outlined.CreateNewFolder, stringResource(R.string.new_folder)) { newFolder = true })
                    add(BarAction(Icons.Filled.Settings, stringResource(R.string.settings), divider = true) { vm.openSettings() })
                } else {
                    // قائمة المجلد المفتوح: تغيير الاسم، والإزالة، والإعدادات
                    add(BarAction(Icons.Outlined.Edit, stringResource(R.string.rename_folder), inMenu = true, divider = true) { renameFor = folder })
                    add(BarAction(Icons.Outlined.FolderOff, stringResource(R.string.remove_folder), inMenu = true) { removeFor = folder })
                    add(BarAction(Icons.Outlined.Settings, stringResource(R.string.settings), inMenu = true, divider = true) { vm.openSettings() })
                }
            }
            BarActions(items, reserved = if (sortable) 1 else 0)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Location.AddRepo) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(R.string.add_repo)) },
            )
        },
    ) {
        if (list.folders.isEmpty() && list.repos.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(if (folder != null) R.string.folder_empty else R.string.no_repos), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                state = rememberEntryList(env),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list.folders, key = { "folder:" + it.folder.id }) { f ->
                    FolderCard(
                        summary = f,
                        onOpen = { vm.navigate(Location.Folder(f.folder.id)) },
                        onOpenNewTab = { vm.navigate(Location.Folder(f.folder.id), newTab = true, background = true) },
                        onRename = { renameFor = f.folder },
                        onRemove = { removeFor = f.folder },
                    )
                }
                groups.forEach { group ->
                if (headers) {
                    item(key = "account:" + (group.account?.id ?: "-")) {
                        AccountDivider(group.account?.label ?: stringResource(R.string.group_no_account))
                    }
                }
                items(group.repos, key = { it.id }) { repo ->
                    val site = vm.site(repo)
                    RepoCard(
                        repo = repo,
                        op = ops[repo.id],
                        onOpen = { vm.navigate(Location.Dir(repo.id)) },
                        onOpenNewTab = { vm.navigate(Location.Dir(repo.id), newTab = true, background = true) },
                        onUpdate = { vm.fetch(repo.id) },
                        onCancel = { vm.cancelOperation(repo.id) },
                        onBranch = { branchFor = repo },
                        onLog = { vm.navigate(Location.Log(repo.id)) },
                        onDelete = { deleteFor = repo },
                        onMove = { moveFor = repo },
                        onStorage = { storageFor = repo },
                        onAccount = { accountFor = repo },
                        showCounts = env.state.settings.showLineCounts,
                        onShowUpdate = {
                            repo.lastUpdate?.let { u -> vm.navigate(Location.Changes(repo.id, u.fromRev, u.toRev, repo.name)) }
                        },
                        site = site?.name,
                        onWeb = { vm.openOnWeb(repo, Location.Dir(repo.id)) },
                        onShare = { shareLink(context, RepoGroups.shareLink(repo, site), repo.name) },
                    )
                }
                }
            }
        }
    }

    branchFor?.let { repo ->
        BranchDialog(env, repo, onDismiss = { branchFor = null }) { b ->
            vm.switchBranch(repo.id, b)
            branchFor = null
        }
    }
    if (newFolder) {
        FolderNameDialog(stringResource(R.string.new_folder), "", onDismiss = { newFolder = false }) { name ->
            vm.createFolder(name)
            newFolder = false
        }
    }
    renameFor?.let { f ->
        FolderNameDialog(stringResource(R.string.rename_folder), f.name, onDismiss = { renameFor = null }) { name ->
            vm.renameFolder(f.id, name)
            renameFor = null
        }
    }
    removeFor?.let { f ->
        AlertDialog(
            onDismissRequest = { removeFor = null },
            title = { Text(f.name) },
            text = { Text(stringResource(R.string.remove_folder_confirm, f.name)) },
            confirmButton = { TextButton(onClick = { vm.deleteFolder(f.id); removeFor = null }) { Text(stringResource(R.string.remove_folder)) } },
            dismissButton = { TextButton(onClick = { removeFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    accountFor?.let { repo -> RepoAccountDialog(vm, repo, env.state.accounts) { accountFor = null } }
    storageFor?.let { repo ->
        StorageDialog(repo, vm.repos.dirFor(repo), vm.repos.localDirFor(repo), onCopy = vm::copyToClipboard, onDismiss = { storageFor = null })
    }
    moveFor?.let { repo ->
        MoveToFolderDialog(
            folders = env.state.folders.sortedBy { it.name.lowercase() },
            current = RepoFolders.folderOf(env.state, repo)?.id,
            onDismiss = { moveFor = null },
            onNew = { name -> vm.createFolder(name, moveRepo = repo.id); moveFor = null },
        ) { target ->
            vm.moveRepo(repo.id, target)
            moveFor = null
        }
    }
    deleteFor?.let { repo ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text(repo.name) },
            text = {
                val n = comments.count { it.repoId == repo.id && !it.isSent }
                val question = stringResource(R.string.delete_repo_confirm, repo.name)
                val alsoComments = stringResource(R.string.delete_repo_comments, n)
                Text(if (n > 0) "$question $alsoComments" else question)
            },
            confirmButton = { TextButton(onClick = { vm.deleteRepo(repo.id); deleteFor = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * زر الفرز: أولاً «جمع بحسب الحساب» بعلامة اختيار (P4.46)، ثم الترتيبات الثلاثة؛ اختيار القائم منها يعكس اتجاهه،
 * والسهم يبيّن الاتجاه الحالي.
 */
@Composable
private fun RepoSortButton(sort: RepoSort, ascending: Boolean, onChoose: (RepoSort) -> Unit, grouped: Boolean, onGroup: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.sort_repos)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.group_by_account)) },
                leadingIcon = { Checkbox(checked = grouped, onCheckedChange = null) },
                onClick = { open = false; onGroup() },
            )
            HorizontalDivider()
            listOf(
                RepoSort.ADDED to R.string.sort_added,
                RepoSort.OPENED to R.string.sort_opened,
                RepoSort.NAME to R.string.sort_name,
            ).forEach { (option, label) ->
                val chosen = option == sort
                DropdownMenuItem(
                    text = { Text(stringResource(label), fontWeight = if (chosen) FontWeight.SemiBold else null) },
                    trailingIcon = if (!chosen) null else ({
                        // السهم للأعلى: تصاعدي (الأقدم أو أول الأبجدية أولاً)، وللأسفل: تنازلي
                        Icon(
                            if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                            stringResource(if (ascending) R.string.sort_ascending else R.string.sort_descending),
                            Modifier.size(18.dp),
                        )
                    }),
                    onClick = { open = false; onChoose(option) },
                )
            }
        }
    }
}

/** فاصل بين حسابين في قائمة المستودعات (P4.46): اسم الحساب وخط بلون غير لون البطاقات. */
@Composable
private fun AccountDivider(label: String) {
    val color = MaterialTheme.colorScheme.tertiary
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = color)
    }
}

@Composable
private fun RepoCard(
    repo: RepoEntry,
    op: Operation?,
    onOpen: () -> Unit,
    onOpenNewTab: () -> Unit,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
    onBranch: () -> Unit,
    onLog: () -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit,
    onStorage: () -> Unit,
    onAccount: () -> Unit,
    onShowUpdate: () -> Unit,
    showCounts: Boolean,
    /** اسم موقع المستودع لـ«فتح على …»، أو null لمستودع بلا موقع. */
    site: String?,
    onWeb: () -> Unit,
    onShare: () -> Unit,
) {
    val cloning = op?.kind == OpKind.CLONE
    var menu by remember { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth().clickable(enabled = !cloning, onClick = onOpen)) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(repo.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        // مجلد مستورد (P4.58): موضعه على الجهاز، لا رابط content://
                        repo.source?.let { stringResource(R.string.imported_folder, folderLabel(it.location)) } ?: repo.url.removePrefix("https://"),
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!cloning) {
                    IconButton(onClick = onUpdate, enabled = op == null) { Icon(Icons.Filled.Refresh, stringResource(R.string.update)) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.open_in_new_tab)) }, onClick = { menu = false; onOpenNewTab() })
                            if (site != null) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.open_on_site, site)) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) }, onClick = { menu = false; onWeb() })
                            }
                            if (repo.source == null || repo.remote != null) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.share_repo)) }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { menu = false; onShare() })
                            }
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text(stringResource(R.string.commits)) }, leadingIcon = { Icon(Icons.Filled.History, null) }, onClick = { menu = false; onLog() })
                            DropdownMenuItem(text = { Text(stringResource(R.string.switch_branch)) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallSplit, null) }, onClick = { menu = false; onBranch() })
                            DropdownMenuItem(text = { Text(stringResource(R.string.move_to_folder)) }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, null) }, onClick = { menu = false; onMove() })
                            DropdownMenuItem(text = { Text(stringResource(R.string.storage_location)) }, leadingIcon = { Icon(Icons.Outlined.SdStorage, null) }, onClick = { menu = false; onStorage() })
                            // مجلد مستورد لا يُجلب بحساب
                            if (repo.source == null) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.repo_account)) }, leadingIcon = { Icon(Icons.Outlined.AccountCircle, null) }, onClick = { menu = false; onAccount() })
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, leadingIcon = { Icon(Icons.Outlined.Delete, null) }, onClick = { menu = false; onDelete() })
                        }
                    }
                }
            }
            if (op != null) {
                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            op.progress.task.ifEmpty { stringResource(if (cloning) R.string.cloning else R.string.fetching) },
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val p = op.progress.percent
                        if (p != null) LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth())
                        else LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                }
            } else {
                // FlowRow: حين يضيق السطر ينزل نص «آخر تحديث» إلى سطر تحته بدل أن يلتف حرفاً حرفاً،
                // والفرع الطويل يُقتطع بنقاط ولا يتمدد رأسياً
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    AssistChip(
                        onClick = onBranch,
                        label = { Text(repo.branch, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallSplit, null, Modifier.size(16.dp)) },
                    )
                    Text(
                        repo.lastFetchedAt?.let { stringResource(R.string.last_updated, relativeTime(it)) } ?: stringResource(R.string.never_updated),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                repo.lastUpdate?.takeIf { it.changedFiles > 0 && it.branch == repo.branch }?.let { u ->
                    // الأعداد تنزل تحت الجملة حين يضيق السطر
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onShowUpdate, contentPadding = PaddingValues(horizontal = 0.dp)) {
                            Icon(Icons.Outlined.NewReleases, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            // ما جاء في الخلفية ولم يُفتح المستودع بعده: بارز، ويقول إنه منذ آخر فتح
                            if (u.unseen) Text(stringResource(R.string.files_changed_unseen, u.changedFiles), fontWeight = FontWeight.Bold)
                            else Text(stringResource(R.string.files_changed, u.changedFiles))
                        }
                        if (showCounts) LineCounts(u.added, u.removed)
                    }
                }
            }
        }
    }
}

/** بطاقة مجلد: اسمه، وعدد مستودعاته، وكم منها فيه جديد لم يُرَ. */
@Composable
private fun FolderCard(summary: FolderSummary, onOpen: () -> Unit, onOpenNewTab: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Folder, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(summary.folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.folder_repos, summary.repos), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (summary.unseen > 0) {
                Icon(Icons.Outlined.NewReleases, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(" " + stringResource(R.string.folder_unseen, summary.unseen), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.open_in_new_tab)) }, onClick = { menu = false; onOpenNewTab() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.rename_folder)) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.remove_folder)) }, leadingIcon = { Icon(Icons.Outlined.FolderOff, null) }, onClick = { menu = false; onRemove() })
                }
            }
        }
    }
}

/** اسم مجلد جديد أو اسمه الجديد. Enter يحفظ. */
@Composable
private fun FolderNameDialog(title: String, initial: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.folder_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onDone(name) }),
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** نقل مستودع: إلى المستوى الأعلى، أو إلى مجلد، أو إلى مجلد جديد يُكتب اسمه هنا. */
@Composable
private fun MoveToFolderDialog(folders: List<RepoFolder>, current: String?, onDismiss: () -> Unit, onNew: (String) -> Unit, onMove: (String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.move_to_folder)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val choices = listOf<Pair<String?, String>>(null to stringResource(R.string.top_level)) + folders.map { it.id to it.name }
                choices.forEach { (id, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onMove(id) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = id == current, onClick = { onMove(id) })
                        Icon(if (id == null) Icons.Outlined.Home else Icons.Outlined.Folder, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.new_folder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onNew(name) }),
                    trailingIcon = {
                        IconButton(onClick = { onNew(name) }, enabled = name.isNotBlank()) { Icon(Icons.Outlined.CreateNewFolder, stringResource(R.string.new_folder)) }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun BranchDialog(env: ScreenEnv, repo: RepoEntry, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val branches by produceState<List<String>?>(null, repo.id) {
        value = withContext(Dispatchers.IO) { env.vm.repos.get(repo.id)?.branches().orEmpty() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.switch_branch)) },
        text = {
            val list = branches
            if (list == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(list) { b ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = b == repo.branch, onClick = { onSelect(b) }).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = b == repo.branch, onClick = { onSelect(b) })
                        Text(b, style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** موضع مجلد مستورد للعرض: «Documents/notes» من رابط شجرة SAF، أو المسار كما هو. */
internal fun folderLabel(location: String): String =
    if (location.startsWith("content://")) io.github.ehabshweiki.repolens.data.SafFolder.label(android.net.Uri.parse(location)) else location
