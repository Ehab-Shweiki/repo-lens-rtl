@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package io.github.ehabshweiki.repolens.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import io.github.ehabshweiki.repolens.core.GitHubLinks
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.ehabshweiki.repolens.core.FileTree
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.TreeFolder
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.OpKind
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.AppViewModel
import io.github.ehabshweiki.repolens.core.ChangeKind
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.core.EntryKind
import io.github.ehabshweiki.repolens.core.FileChange
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.FileFilterMode
import io.github.ehabshweiki.repolens.core.FileFilters
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.PathFound
import io.github.ehabshweiki.repolens.core.PathParts
import io.github.ehabshweiki.repolens.core.PathSearch
import io.github.ehabshweiki.repolens.core.TextFound
import io.github.ehabshweiki.repolens.core.SearchOptions
import io.github.ehabshweiki.repolens.core.TextHit
import io.github.ehabshweiki.repolens.core.TextMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** صف في قائمة مجلد: ما فيه، وعلامة تغييره إن كانت الشجرة معلَّمة. ما حُذف يُعرض شبحاً (ghost) في مجلده. */
internal data class DirRow(
    val name: String,
    val path: String,
    val kind: EntryKind,
    val change: ChangeKind? = null,
    val ghost: Boolean = false,
    /** للمجلد: عدد الملفات المتغيرة تحته. */
    val files: Int = 0,
    val added: Int? = null,
    val removed: Int? = null,
    /** الاسم السابق لملف أُعيدت تسميته: بدايته في المقارنة. */
    val oldPath: String? = null,
    /** ملف أو مجلد محلي أُضيف باليد خارج git ([LocalFiles]). */
    val local: Boolean = false,
)

private class DirData(val rows: List<DirRow>, val tip: String?, val totals: Pair<Int, Int>?, val changedFiles: Int)

/** ما يُبحث فيه تحت المسار المفتوح: أسماء ملفات النسخة، وما حُذف في المقارنة، وتغييراتها لتلوين النتائج. */
private class SearchIndex(val files: List<String>, val deleted: List<String>, val changes: List<FileChange>)

/** نتيجة البحث في النص مع النص الذي بُحث به، ليُعرف أن ما يُرى قديم إن تغيّر النص. */
private class TextResult(val query: String, val options: SearchOptions, val found: TextFound, val error: String? = null)

/** نتائج البحث صفوفاً كصفوف الشجرة (بعلاماتها وأعدادها)، و[total] عدد المطابقات كلها. */
internal class SearchResult(val rows: List<DirRow>, val total: Int)

@Composable
fun DirScreen(env: ScreenEnv, loc: Location.Dir) {
    val vm = env.vm
    val repo = env.state.repo(loc.repoId) ?: return
    val ops by vm.operations.collectAsStateWithLifecycle()
    val op = ops[repo.id]
    val rev = loc.rev ?: repo.branch
    val s = env.state.settings
    var branchDialog by remember { mutableStateOf(false) }
    var storageDialog by remember { mutableStateOf(false) }
    var deleteLocal by remember { mutableStateOf<DirRow?>(null) }
    val context = LocalContext.current
    // الملفات المحلية على رأس الفرع وحده، لا في commit قديم ولا في مقارنة
    val showLocal = loc.rev == null && !loc.mark
    val localChanges by vm.localChanges.collectAsStateWithLifecycle()
    val localAll = remember(repo.id, localChanges) { vm.localPaths(repo.id) }
    val pickLocal = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.addLocalFiles(repo.id, loc.path, uris)
    }

    val data by produceState<DirData?>(null, loc, repo.branch, repo.lastFetchedAt, s.fileFilter, s.customFilter, if (showLocal) localChanges else 0) {
        value = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext DirData(emptyList(), null, null, 0)
            val tip = git.resolveCommit(rev)?.name
            val listing = git.listDir(rev, loc.path) ?: emptyList()
            val filtering = s.fileFilter != FileFilterMode.ALL
            val matches = { p: String -> FileFilters.matches(s.fileFilter, s.customFilter, p) }
            // مجلد بلا ملف يطابق التصفية لا يظهر: تُحسب المجلدات التي فيها مطابق من أسماء كل الملفات
            val matchDirs: Set<String>? = if (!filtering) null else FileFilters.foldersWithMatches(s.fileFilter, s.customFilter, git.allFiles(rev))
            val changes = if (loc.mark) git.changedFiles(loc.base, rev, withStats = true).filter { matches(it.path) } else emptyList()
            val byPath = changes.associateBy { it.path }
            val prefix = if (loc.path.isEmpty()) "" else loc.path + "/"
            fun under(dir: String) = changes.filter { it.path.startsWith("$dir/") }

            val rows = ArrayList<DirRow>()
            for (e in listing) {
                when (e.kind) {
                    EntryKind.DIR -> {
                        if (matchDirs != null && e.path !in matchDirs) continue
                        val inside = under(e.path)
                        val t = totals(inside)
                        rows += DirRow(e.name, e.path, e.kind, files = inside.size, added = t?.first, removed = t?.second)
                    }
                    EntryKind.FILE, EntryKind.SYMLINK -> {
                        if (filtering && !matches(e.path)) continue
                        rows += DirRow(e.name, e.path, e.kind, change = byPath[e.path]?.kind, added = byPath[e.path]?.added, removed = byPath[e.path]?.removed, oldPath = byPath[e.path]?.oldPath)
                    }
                    EntryKind.SUBMODULE -> if (!filtering) rows += DirRow(e.name, e.path, e.kind)
                }
            }
            // المحذوفات في هذا المجلد (ملفات) أو تحته (مجلد كله حُذف)
            val known = rows.mapTo(HashSet()) { it.path }
            for (d in changes.filter { it.kind == ChangeKind.DELETED && it.path.startsWith(prefix) }) {
                val rel = d.path.removePrefix(prefix)
                if ('/' !in rel) {
                    if (d.path !in known) rows += DirRow(rel, d.path, EntryKind.FILE, ChangeKind.DELETED, ghost = true, added = d.added, removed = d.removed)
                } else {
                    val dir = prefix + rel.substringBefore('/')
                    if (known.add(dir)) {
                        val inside = under(dir)
                        val t = totals(inside)
                        rows += DirRow(rel.substringBefore('/'), dir, EntryKind.DIR, ChangeKind.DELETED, ghost = true, files = inside.size, added = t?.first, removed = t?.second)
                    }
                }
            }
            // الملفات المحلية في هذا المجلد؛ ومجلد محلي ليس في git يظهر مجلداً
            if (showLocal) {
                val inGit = rows.mapTo(HashSet()) { it.path }
                for (le in vm.repos.local(repo.id)?.list(loc.path).orEmpty()) {
                    if (le.isDir) {
                        if (le.path !in inGit) rows += DirRow(le.name, le.path, EntryKind.DIR, local = true)
                    } else if (!filtering || matches(le.path)) {
                        rows += DirRow(le.name, le.path, EntryKind.FILE, local = true)
                    }
                }
            }
            val sorted = rows.sortedWith(compareBy<DirRow> { it.kind != EntryKind.DIR }.thenBy { it.name.lowercase() })
            DirData(sorted, tip, totals(changes), changes.size)
        }
    }

    // مقارنة ملفين: الملف الأول اختير، ولمسة ملف هنا (في الشجرة أو في نتائج البحث) تفتح المقارنة به
    val pickAny by vm.comparePick.collectAsStateWithLifecycle()
    val picking = pickAny?.takeIf { it.repoId == repo.id }
    // الرجوع يلغي الاختيار أولاً، والبحث المفتوح يُغلق قبله (معالجه مسجَّل بعده)
    BackHandler(enabled = picking != null) { vm.cancelComparePick() }

    // البحث بالاسم: يُغلق عند الانتقال إلى موضع آخر (مجلد من نتيجة مثلاً)
    // بحث فُتحت منه نتيجة ثم رجع المستخدم: يعود مفتوحاً بنصه ووضعه (محفوظاً في الموضع نفسه)
    var searching by remember(loc) { mutableStateOf(loc.search != null) }
    var query by rememberSaveable(loc) { mutableStateOf(loc.search.orEmpty()) }
    // الوضع يبقى ما دامت الشاشة، فينتقل مع المستخدم من مجلد إلى مجلد
    var textMode by rememberSaveable { mutableStateOf(loc.searchInText) }
    val closeSearch = {
        searching = false
        if (loc.search != null) vm.replace(loc.copy(search = null, searchInText = false))
    }
    BackHandler(enabled = searching) { closeSearch() }

    val index by produceState<SearchIndex?>(null, searching, textMode, loc, repo.branch, repo.lastFetchedAt, s.fileFilter, s.customFilter) {
        if (!searching || textMode) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext SearchIndex(emptyList(), emptyList(), emptyList())
            val matches = { p: String -> FileFilters.matches(s.fileFilter, s.customFilter, p) }
            val changes = if (loc.mark) git.changedFiles(loc.base, rev, withStats = true).filter { matches(it.path) } else emptyList()
            SearchIndex(
                git.allFiles(rev).filter(matches),
                changes.filter { it.kind == ChangeKind.DELETED }.map { it.path },
                changes,
            )
        }
    }
    val result by produceState<SearchResult?>(null, index, query) {
        val ix = index
        if (ix == null || query.isBlank()) {
            value = null
            return@produceState
        }
        delay(150) // ينتظر انقطاع الكتابة قبل أن يبحث
        value = withContext(Dispatchers.Default) {
            val found = PathSearch.find(ix.files, ix.deleted, loc.path, query)
            SearchResult(searchRows(found, ix), found.total)
        }
    }

    val options = s.searchOptions
    val textResult by produceState<TextResult?>(null, searching, textMode, query, options, loc, repo.branch, repo.lastFetchedAt, s.fileFilter, s.customFilter) {
        val q = query.trim()
        if (!searching || !textMode || q.length < MIN_TEXT_QUERY) {
            value = null
            return@produceState
        }
        val none = TextFound(emptyList(), 0, false, 0)
        val matcher = TextMatcher(q, options)
        // تعبير غير صالح: يُقال لماذا فوراً، بلا بحث
        if (matcher.error != null) {
            value = TextResult(q, options, none, matcher.error)
            return@produceState
        }
        delay(400) // نص يُقرأ كل ملف تحت المسار: ينتظر انقطاع الكتابة أطول من البحث بالاسم
        value = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext TextResult(q, options, none)
            val job = currentCoroutineContext()[Job]
            TextResult(
                q,
                options,
                git.searchText(
                    rev, loc.path, matcher,
                    include = { FileFilters.matches(s.fileFilter, s.customFilter, it) },
                    cancelled = { job?.isActive == false },
                ),
            )
        }
    }

    // شجرة ملفات النسخة بجانب المجلد (P4.20): في الشاشة الواسعة بإعدادها، وفي الهاتف فوق القائمة
    val wide = wideForSidePanel()
    var overlay by remember(loc) { mutableStateOf(false) }
    val treeOn = if (wide) s.treePanel else overlay
    fun toggleTree() {
        if (wide) vm.updateSettings { it.copy(treePanel = !it.treePanel) } else overlay = !overlay
    }
    val tree = rememberFileTree(env, repo, loc.rev, treeOn)
    var treeOpen by rememberTreeOpen(repo.id, loc.rev, FileTree.ancestors(loc.path) + listOfNotNull(loc.path.ifEmpty { null }))
    fun treeTarget(f: TreeFile) = Location.File(repo.id, f.path, if (f.local) null else loc.rev, local = f.local)
    fun treeSide(f: TreeFile) = CompareSide(repo.id, f.path, if (f.local) null else loc.rev, local = f.local)
    val treePanel: @Composable (Modifier) -> Unit = { m ->
        FileTreePanel(
            tree = tree,
            selected = loc.path,
            open = treeOpen,
            onToggle = { p -> treeOpen = if (p in treeOpen) treeOpen - p else treeOpen + p },
            onExpandAll = { tree?.let { treeOpen = it.folders } },
            onCollapseAll = { treeOpen = emptySet() },
            onOpen = { f ->
                overlay = false
                if (picking != null) vm.finishComparePick(treeSide(f)) else vm.navigate(treeTarget(f))
            },
            menu = { r, close ->
                val done = { close(); overlay = false }
                when (r) {
                    is TreeFolder -> {
                        val folder = loc.copy(path = r.path, search = null, searchInText = false)
                        DropdownMenuItem(text = { Text(stringResource(R.string.open_folder)) }, onClick = { done(); vm.navigate(folder) })
                        EntryMenuItems(vm, repo.branch, null, picking, folder, r.path, done)
                    }
                    is TreeFile -> EntryMenuItems(vm, repo.branch, treeSide(r), picking, treeTarget(r), r.path, done)
                }
            },
            onHide = ::toggleTree,
            modifier = m,
        )
    }

    val tipLabel = data?.tip?.let { shortSha(it) }
    ScreenScaffold(
        title = if (loc.path.isEmpty()) repo.name else baseName(loc.path),
        subtitle = when {
            loc.rev == null -> joinParts(repo.name, repo.branch, tipLabel?.let { "@$it" })
            else -> joinParts(repo.name, "@" + shortSha(data?.tip ?: loc.rev))
        },
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = op?.kind == OpKind.FETCH || data == null,
        details = commitDetails(
            vm, repo.id, data?.tip, repo.name,
            listOf(stringResource(R.string.detail_path) to loc.path.ifEmpty { "/" }) +
                (if (loc.mark && loc.base == null) listOf(stringResource(R.string.detail_compared) to stringResource(R.string.commit_root)) else emptyList()),
            compareRev = if (loc.mark) loc.base else null,
            branch = repo.branch,
        ),
        actions = {
            val search = BarAction(Icons.Filled.Search, stringResource(R.string.search_names)) { searching = true }
            val refresh = BarAction(Icons.Filled.Refresh, stringResource(R.string.update), enabled = op == null) { vm.fetch(repo.id) }
            val history = BarAction(Icons.Filled.History, stringResource(R.string.history)) {
                vm.navigate(if (loc.path.isEmpty()) Location.Log(repo.id, loc.rev) else Location.History(repo.id, loc.path, loc.rev))
            }
            // في هاتف ضيّق ينتقل ما لا يتسع إلى ⋮ المستودع (P4.54)، والتصفية و⋮ ثابتان: يبقى البحث ثم السجلّ ثم
            // التحديث، كلٌّ في مكانه
            val all = listOf(search, refresh, history)
            val kept = listOf(search, history, refresh).take((LocalBarSlots.current - 2).coerceAtLeast(0))
            all.filter { it in kept }.forEach { BarButton(it) }
            FilesOptions(env, withCounts = loc.mark)
            RepoMenu(
                extra = all.filter { it !in kept },
                treeShown = treeOn,
                onTree = ::toggleTree,
                onBranch = if (loc.rev == null) ({ branchDialog = true }) else null,
                onAddLocal = if (showLocal) ({ pickLocal.launch(arrayOf("*/*")) }) else null,
                onStorage = { storageDialog = true },
                // ما في المجلد المفتوح وتحته مختار أولاً، وإلا كل الملفات المحلية (P4.55)
                onSendLocal = localAll.takeIf { showLocal && loc.rev == null && it.isNotEmpty() && vm.canUpload(repo.id) }?.let { all ->
                    {
                        val here = all.filter { loc.path.isEmpty() || it.startsWith(loc.path + "/") }
                        vm.askUpload(repo.id, here.ifEmpty { all })
                    }
                },
                github = if (vm.onGitHub(repo)) GitHubEntry(
                    onIssues = { vm.navigate(Location.Issues(repo.id)) },
                    onPulls = { vm.navigate(Location.Issues(repo.id, pulls = true)) },
                ) else null,
                // المجلد المفتوح بنسخته، لا صفحة المستودع وحدها (P4.28)، على موقع المستودع وباسمه (P4.33)
                site = vm.site(repo)?.name,
                onWeb = { vm.openOnWeb(repo, loc) },
                onShare = { shareLink(context, io.github.ehabshweiki.repolens.core.RepoGroups.shareLink(repo, vm.site(repo)), repo.name) },
                shareable = repo.source == null || repo.remote != null,
            )
        },
    ) {
      SidePanelLayout(treeOn, wide, onDismiss = { overlay = false }, panel = treePanel, modifier = Modifier.weight(1f).fillMaxWidth()) {
       Column(Modifier.fillMaxSize()) {
        Breadcrumbs(repo.name, loc.path, onOpen = { path -> vm.navigate(loc.copy(path = path)) }, onCopy = vm::copyToClipboard)
        HorizontalDivider()
        picking?.let { p -> ComparePickBar(baseName(p.path), onCancel = vm::cancelComparePick) }
        if (loc.path.isEmpty() && loc.rev == null && !searching && vm.onGitHub(repo)) {
            // المستودع على GitHub: الـ Issues والـ Pull Requests في التطبيق، وصفحته في المتصفح
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = { vm.navigate(Location.Issues(repo.id)) },
                    label = { Text(stringResource(R.string.gh_issues)) },
                    leadingIcon = { Icon(Icons.Outlined.BugReport, null, Modifier.size(18.dp)) },
                )
                AssistChip(
                    onClick = { vm.navigate(Location.Issues(repo.id, pulls = true)) },
                    label = { Text(stringResource(R.string.gh_pulls)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, null, Modifier.size(18.dp)) },
                )
                AssistChip(
                    onClick = { repo.remote?.let { vm.openUrl(GitHubLinks.repo(vm.gitHubWeb, it)) } },
                    label = { Text(stringResource(R.string.gh_on_github)) },
                    trailingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp)) },
                )
            }
        }
        if (loc.path.isEmpty() && loc.rev == null && !searching) {
            repo.lastUpdate?.takeIf { it.changedFiles > 0 && it.branch == repo.branch }?.let { u ->
                TextButton(
                    onClick = { vm.navigate(Location.Changes(repo.id, u.fromRev, u.toRev, repo.name)) },
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(Icons.Outlined.NewReleases, null, Modifier.size(18.dp))
                    Text("  " + joinParts(stringResource(R.string.files_changed, u.changedFiles), relativeTime(u.at)))
                    if (s.showLineCounts) LineCounts(u.added, u.removed, Modifier.padding(start = 8.dp))
                }
            }
        }
        val d = data
        if (loc.mark && d != null) {
            // ماذا تعني العلامات، ومقارنةً بماذا
            Text(
                joinParts(
                    stringResource(R.string.marked_against, loc.base?.let { shortSha(it) } ?: stringResource(R.string.commit_root)),
                    stringResource(R.string.files_count, d.changedFiles),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (s.showLineCounts) d.totals?.let { LineCounts(it.first, it.second, Modifier.padding(horizontal = 16.dp)) }
        }
        val rootLabel = stringResource(R.string.commit_root)
        // اللمسة تفتح الصف، أو تكمل مقارنة ملفين إن كان الأول قد اختير؛ والضغط المطوّل يعرض قائمته
        val openRow: (DirRow) -> Unit = { e ->
            val side = if (picking != null) rowSide(repo.id, loc, e) else null
            if (side != null) vm.finishComparePick(side)
            else rowTarget(repo.id, loc, e, rootLabel)?.let { vm.navigate(it) }
        }
        val rowMenu: @Composable (DirRow, () -> Unit) -> Unit = { e, close ->
            EntryMenuItems(vm, repo.branch, rowSide(repo.id, loc, e), picking, rowTarget(repo.id, loc, e, rootLabel), e.path, close)
        }
        val isPicked = { e: DirRow -> picking != null && rowSide(repo.id, loc, e)?.let { FileCompare.sameFile(picking, it, repo.branch) } == true }
        val prefix = if (loc.path.isEmpty()) "" else loc.path + "/"
        when {
            searching -> {
                val names = result
                val texts = textResult?.takeIf { it.query == query.trim() && it.options == options }
                val q = query.trim()
                // النتيجة تفتح ملفها والبحث فيه جارٍ بالنص نفسه؛ والبحث هنا يُحفظ في الموضع فيعود عند الرجوع
                val keepSearch = { inText: Boolean -> vm.replace(loc.copy(search = query, searchInText = inText)) }
                val hitTarget = { h: TextHit -> Location.File(repo.id, h.path, loc.rev, line = h.line, lineEnd = h.line, find = q) }
                val openHit: (TextHit) -> Unit = { h ->
                    keepSearch(true)
                    if (picking != null) vm.finishComparePick(CompareSide(repo.id, h.path, loc.rev)) else vm.navigate(hitTarget(h))
                }
                val hitMenu: @Composable (TextHit, () -> Unit) -> Unit = { h, close ->
                    EntryMenuItems(vm, repo.branch, CompareSide(repo.id, h.path, loc.rev), picking, hitTarget(h), h.path, close)
                }
                val openFound: (DirRow) -> Unit = { e ->
                    keepSearch(false)
                    openRow(e)
                }
                val notes = ArrayList<String>()
                var empty: String? = null
                var hint: String? = null
                if (!textMode) {
                    if (query.isBlank()) hint = stringResource(R.string.search_hint)
                    else if (names != null) {
                        if (names.total == 0) empty = stringResource(R.string.search_none)
                        else notes += if (names.total > names.rows.size) stringResource(R.string.search_count_limited, names.rows.size, names.total)
                        else stringResource(R.string.search_count, names.total)
                    }
                } else {
                    if (q.length < MIN_TEXT_QUERY) hint = stringResource(R.string.search_hint_text)
                    else if (texts?.error != null) empty = stringResource(R.string.search_regex_error, texts.error)
                    else if (texts != null) {
                        val f = texts.found
                        if (f.hits.isEmpty()) empty = stringResource(R.string.search_text_none)
                        else {
                            notes += stringResource(R.string.search_text_count, f.hits.size, f.files)
                            if (f.truncated) notes += stringResource(R.string.search_text_more)
                        }
                        if (f.tooLarge > 0) notes += stringResource(R.string.search_text_skipped, f.tooLarge)
                    }
                }
                DirSearchPane(
                    scope = loc.path.ifEmpty { repo.name },
                    query = query,
                    onQuery = { query = it },
                    onClose = closeSearch,
                    mode = if (textMode) SearchMode.TEXT else SearchMode.NAMES,
                    onMode = { textMode = it == SearchMode.TEXT },
                    options = options,
                    onOptions = { o -> vm.updateSettings { it.copy(searchOptions = o) } },
                    loading = if (textMode) q.length >= MIN_TEXT_QUERY && texts == null else index == null || (query.isNotBlank() && names == null),
                    filterOn = s.fileFilter != FileFilterMode.ALL,
                    hint = hint,
                    notes = notes,
                    empty = empty,
                    onOpenFirst = {
                        if (textMode) texts?.found?.hits?.firstOrNull()?.let(openHit)
                        else names?.rows?.firstOrNull()?.let(openFound)
                    },
                    // نتائج بحث فُتحت منها نتيجة تعود حيث كانت؛ وبحث جديد يبدأ من أولها
                    state = rememberEntryList(env, "search", restore = loc.search != null),
                ) {
                    if (textMode) {
                        items(texts?.found?.hits.orEmpty(), key = { "${it.path}:${it.line}" }) { h -> TextHitItem(h, openHit, hitMenu) }
                    } else {
                        // أين يقع داخل المسار المفتوح: مجلده، إن لم يكن في المجلد المفتوح نفسه
                        items(names?.rows.orEmpty(), key = { (if (it.ghost) "g:" else "") + it.path }) { e ->
                            val parent = e.path.removePrefix(prefix).substringBeforeLast('/', "").ifEmpty { null }
                            DirRowItem(e, loc.mark, s.showLineCounts, parent, openFound, rowMenu, picked = isPicked(e))
                        }
                    }
                }
            }
            d == null -> Unit
            d.rows.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(if (s.fileFilter != FileFilterMode.ALL) R.string.filter_none else R.string.empty_dir))
            }
            else -> LazyColumn(state = rememberEntryList(env), contentPadding = PaddingValues(bottom = 48.dp)) {
                items(d.rows, key = { (if (it.ghost) "g:" else if (it.local) "l:" else "") + it.path }) { e ->
                    DirRowItem(e, loc.mark, s.showLineCounts, null, openRow, rowMenu, picked = isPicked(e), onDelete = { deleteLocal = it })
                }
            }
        }
       }
      }
    }
    // يُسجَّل بعد غيره: اللوحة فوق القائمة تُطوى أولاً
    BackHandler(enabled = overlay && !wide) { overlay = false }
    if (storageDialog) StorageDialog(repo, vm.repos.dirFor(repo), vm.repos.localDirFor(repo), onCopy = vm::copyToClipboard, onDismiss = { storageDialog = false })
    deleteLocal?.let { e ->
        DeleteLocalDialog(e.name, onDismiss = { deleteLocal = null }) {
            deleteLocal = null
            vm.deleteLocalFile(repo.id, e.path)
        }
    }
    if (branchDialog) {
        BranchDialog(env, repo, onDismiss = { branchDialog = false }) { b ->
            vm.switchBranch(repo.id, b)
            branchDialog = false
        }
    }
}

/** الموضع الذي يفتحه صف: يتبع القواعد نفسها في الشجرة وفي نتائج البحث. */
private fun rowTarget(repoId: String, loc: Location.Dir, e: DirRow, rootLabel: String): Location? {
    val baseLabel = loc.base?.let { shortSha(it) } ?: rootLabel
    return when {
        e.ghost && e.kind == EntryKind.DIR -> Location.Dir(repoId, e.path, loc.base)
        e.ghost -> Location.Diff(repoId, e.path, loc.rev, baseRev = loc.base, basePath = e.path, baseLabel = baseLabel, deleted = true)
        e.kind == EntryKind.DIR -> loc.copy(path = e.path)
        // في شجرة commit: الملف الذي تغيّر يُفتح مقارنةً مباشرة بما قبله؛ وبلا مقارنة من «عرض هذه النسخة»
        (e.kind == EntryKind.FILE || e.kind == EntryKind.SYMLINK) && loc.mark && e.change != null ->
            Location.Diff(repoId, e.path, loc.rev, baseRev = loc.base, basePath = e.oldPath ?: e.path, baseLabel = baseLabel)
        e.local && e.kind == EntryKind.FILE -> Location.File(repoId, e.path, local = true)
        e.kind == EntryKind.FILE || e.kind == EntryKind.SYMLINK -> Location.File(repoId, e.path, loc.rev)
        else -> null
    }
}

/** الملف الذي يقارَن من صف: لا مجلد ولا محذوف. الملف المحلي بلا نسخة. */
private fun rowSide(repoId: String, loc: Location.Dir, e: DirRow): CompareSide? = when {
    e.ghost || (e.kind != EntryKind.FILE && e.kind != EntryKind.SYMLINK) -> null
    e.local -> CompareSide(repoId, e.path, local = true)
    else -> CompareSide(repoId, e.path, loc.rev)
}

/**
 * شريط اختيار الملف الثاني لمقارنة ملفين: يقول ما تفعله اللمسة الآن، ويلغيها. يبقى ما دام المستخدم
 * في شجرة المستودع؛ الخروج منها أو الرجوع يلغيه.
 */
@Composable
private fun ComparePickBar(name: String, onCancel: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, null, Modifier.size(18.dp))
            Text(
                stringResource(R.string.compare_pick_banner, name),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

/**
 * قائمة الضغط المطوّل على صف أو نتيجة بحث: فتحه في تبويب جديد، ومقارنته بملف آخر، ونسخ مساره.
 * وأثناء اختيار الملف الثاني لمقارنة: مقارنته بالأول صراحة، أو فتحه دون مقارنة.
 * [side]: الملف الذي يقارَن (null لمجلد أو محذوف)؛ [target]: ما يفتحه الصف.
 */
@Composable
private fun EntryMenuItems(
    vm: AppViewModel,
    branch: String,
    side: CompareSide?,
    picking: CompareSide?,
    target: Location?,
    path: String,
    close: () -> Unit,
) {
    if (picking != null && side != null && !FileCompare.sameFile(picking, side, branch)) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.compare_with_picked, baseName(picking.path))) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, null) },
            onClick = { close(); vm.finishComparePick(side) },
        )
        if (target != null) DropdownMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { close(); vm.navigate(target) })
    }
    if (target != null) {
        DropdownMenuItem(text = { Text(stringResource(R.string.open_in_new_tab)) }, onClick = { close(); vm.navigate(target, newTab = true, background = true) })
    }
    if (side != null && picking == null) {
        DropdownMenuItem(text = { Text(stringResource(R.string.compare_with_file)) }, onClick = { close(); vm.startComparePick(side) })
    }
    DropdownMenuItem(text = { Text(stringResource(R.string.copy_path)) }, onClick = { close(); vm.copyPath(target?.repoId ?: side?.repoId, path) })
}

/** صف في الشجرة أو في نتائج البحث. [parent]: مجلده داخل المسار المفتوح، يُعرض في النتائج وحدها. */
@Composable
internal fun DirRowItem(
    e: DirRow,
    mark: Boolean,
    showCounts: Boolean,
    parent: String?,
    open: (DirRow) -> Unit,
    /** عناصر قائمة الضغط المطوّل، و[close] يغلقها. */
    menu: @Composable (DirRow, close: () -> Unit) -> Unit,
    /** الملف الأول في مقارنة ملفين يُختار ثانيها: يُميَّز. */
    picked: Boolean = false,
    /** حذف ملف محلي (زر في طرف صفه). */
    onDelete: ((DirRow) -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val color = when (e.change) {
        ChangeKind.ADDED, ChangeKind.COPIED -> AddedColor
        ChangeKind.DELETED -> RemovedColor
        ChangeKind.MODIFIED, ChangeKind.RENAMED -> ModifiedColor
        null -> if (e.kind == EntryKind.DIR && e.files > 0) ModifiedColor else null
    }
    val status: (@Composable () -> Unit)? = when {
        e.local -> ({ LocalBadge(Modifier.padding(top = 2.dp)) })
        e.kind == EntryKind.SUBMODULE -> ({ Text(stringResource(R.string.submodule)) })
        e.kind == EntryKind.DIR && e.files > 0 -> ({ Text(stringResource(R.string.dir_changed_files, e.files), style = MaterialTheme.typography.bodySmall) })
        e.change != null -> ({
            Text(
                stringResource(when (e.change) {
                    ChangeKind.ADDED, ChangeKind.COPIED -> R.string.added
                    ChangeKind.DELETED -> R.string.removed
                    else -> R.string.modified
                }),
                style = MaterialTheme.typography.bodySmall,
                color = color ?: Color.Unspecified,
            )
        })
        else -> null
    }
    Box {
    ListItem(
        headlineContent = {
            Text(
                e.name,
                fontWeight = if (e.name.startsWith("README", ignoreCase = true)) FontWeight.SemiBold else null,
                textDecoration = if (e.ghost) TextDecoration.LineThrough else null,
                color = if (e.ghost) RemovedColor else Color.Unspecified,
            )
        },
        supportingContent = if (parent == null && status == null) null else ({
            Column {
                if (parent != null) {
                    Text(
                        parent,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                status?.invoke()
            }
        }),
        leadingContent = {
            Icon(
                entryIcon(e.name, e.kind),
                null,
                tint = color ?: if (e.kind == EntryKind.DIR) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = when {
            e.local && e.kind == EntryKind.FILE && onDelete != null -> ({
                IconButton(onClick = { onDelete(e) }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete_local_file)) }
            })
            mark && showCounts && (e.added != null) -> ({ LineCounts(e.added, e.removed) })
            else -> null
        },
        colors = if (picked) ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else ListItemDefaults.colors(),
        modifier = Modifier.combinedClickable(
            enabled = e.kind != EntryKind.SUBMODULE,
            onClick = { open(e) },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        ),
    )
    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) { menu(e) { menuOpen = false } }
    }
}

/** أقل عدد من الحروف يُبحث به في النص: حرف واحد يطابق كل الملفات. */
private const val MIN_TEXT_QUERY = 2

/** تطابق في نص ملف: السطر والتطابق فيه مظلَّل، ومسار الملف ورقم السطر تحته. */
@Composable
private fun TextHitItem(h: TextHit, open: (TextHit) -> Unit, menu: @Composable (TextHit, close: () -> Unit) -> Unit) {
    val mark = MaterialTheme.colorScheme.tertiaryContainer
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box {
    ListItem(
        headlineContent = {
            Text(
                buildAnnotatedString {
                    append(h.text)
                    addStyle(SpanStyle(background = mark, fontWeight = FontWeight.Bold), h.start, h.end)
                },
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                "${h.path}:${h.line}",
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = { Icon(entryIcon(baseName(h.path), EntryKind.FILE), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        modifier = Modifier.combinedClickable(
            onClick = { open(h) },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        ),
    )
    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) { menu(h) { menuOpen = false } }
    }
}

/** يحوّل نتائج البحث إلى صفوف كصفوف الشجرة، بعلامات التغيير وأعداده إن كانت المقارنة معلَّمة. */
private fun searchRows(found: PathFound, ix: SearchIndex): List<DirRow> {
    val byPath = ix.changes.associateBy { it.path }
    return found.hits.map { h ->
        if (h.isDir) {
            val inside = ix.changes.filter { it.path.startsWith(h.path + "/") }
            val t = totals(inside)
            DirRow(h.name, h.path, EntryKind.DIR, if (h.deleted) ChangeKind.DELETED else null, ghost = h.deleted, files = inside.size, added = t?.first, removed = t?.second)
        } else {
            val c = byPath[h.path]
            DirRow(h.name, h.path, EntryKind.FILE, c?.kind, ghost = h.deleted, added = c?.added, removed = c?.removed, oldPath = c?.oldPath)
        }
    }
}

/**
 * مسار المجلد كأزرار: الضغط على أي جزء يفتحه، والضغط المطوّل ينسخ المسار حتى ذلك الجزء ([PathParts.copyText]).
 * [onCopy] يستلم النص ليضعه في الحافظة؛ الشريط لا يلمس خدمات النظام بنفسه.
 */
@Composable
fun Breadcrumbs(root: String, path: String, onOpen: (String) -> Unit, onCopy: (String) -> Unit) {
    val parts = PathParts.split(path)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), reverseScrolling = false).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crumb(root, current = parts.isEmpty(), onClick = { onOpen("") }, onLongClick = { onCopy(PathParts.copyText(root, path, -1)) })
        parts.forEachIndexed { i, part ->
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, // ينقلب تلقائياً في الواجهة العربية
                null,
                Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Crumb(
                part,
                current = i == parts.lastIndex,
                onClick = { onOpen(parts.take(i + 1).joinToString("/")) },
                onLongClick = { onCopy(PathParts.copyText(root, path, i)) },
            )
        }
    }
}

/**
 * جزء من شريط المسار. الجزء الأخير (المفتوح الآن) لا ينتقل عند لمسه لكنه ينسخ عند الضغط المطوّل،
 * ولذلك لا يُعطَّل كما يُعطَّل الزر العادي (فالمعطَّل لا يستقبل أي ضغط).
 */
@Composable
private fun Crumb(text: String, current: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .heightIn(min = 40.dp)
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                role = Role.Button,
                onClick = { if (!current) onClick() },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
            color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            fontWeight = if (current) FontWeight.SemiBold else null,
        )
    }
}

/** ما يفتحه المستودع على GitHub من قائمته: الـ Issues والـ Pull Requests في التطبيق، وصفحته في المتصفح. */
private class GitHubEntry(val onIssues: () -> Unit, val onPulls: () -> Unit)

/**
 * قائمة المستودع في شاشة الملفات (⋮): الـ Issues والـ Pull Requests إن كان على GitHub، وشجرة الملفات الجانبية، وتبديل الفرع
 * (على رأس الفرع فقط)، وإضافة ملفات محلية إلى المجلد المفتوح (على رأس الفرع، لا في مقارنة)، ومكان الحفظ على الجهاز.
 */
@Composable
private fun RepoMenu(
    /** أزرار الشريط التي لم يتسع لها (P4.54)، في أول القائمة. */
    extra: List<BarAction> = emptyList(),
    treeShown: Boolean,
    onTree: () -> Unit,
    onBranch: (() -> Unit)?,
    onAddLocal: (() -> Unit)?,
    onStorage: () -> Unit,
    /** إرسال الملفات المحلية إلى المستودع على GitHub (P4.55)، أو null. */
    onSendLocal: (() -> Unit)? = null,
    github: GitHubEntry? = null,
    /** اسم موقع المستودع على الزر («فتح على GitLab»)، أو null لمستودع بلا موقع. */
    site: String? = null,
    onWeb: () -> Unit = {},
    /** مشاركة رابط المستودع بجانب «فتح على …» (P4.46). */
    onShare: () -> Unit = {},
    /** false: مجلد مستورد بلا موقع (P4.58)، فلا رابط يُشارك. */
    shareable: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (a in extra) MenuIconItem(a.label, a.icon, a.badge, a.enabled) { open = false; a.onClick() }
            if (extra.isNotEmpty()) HorizontalDivider()
            if (github != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.gh_issues)) },
                    leadingIcon = { Icon(Icons.Outlined.BugReport, null) },
                    onClick = { open = false; github.onIssues() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.gh_pulls)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, null) },
                    onClick = { open = false; github.onPulls() },
                )
            }
            if (site != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.open_on_site, site)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                    onClick = { open = false; onWeb() },
                )
            }
            if (shareable) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.share_repo)) },
                    leadingIcon = { Icon(Icons.Filled.Share, null) },
                    onClick = { open = false; onShare() },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(if (treeShown) R.string.hide_files_tree else R.string.show_files_tree)) },
                leadingIcon = { Icon(Icons.Outlined.AccountTree, null) },
                onClick = { open = false; onTree() },
            )
            if (onBranch != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.switch_branch)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallSplit, null) },
                    onClick = { open = false; onBranch() },
                )
            }
            if (onAddLocal != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_local_files)) },
                    leadingIcon = { Icon(Icons.Outlined.UploadFile, null) },
                    onClick = { open = false; onAddLocal() },
                )
            }
            if (onSendLocal != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.send_local_to_github)) },
                    leadingIcon = { Icon(Icons.Outlined.CloudUpload, null) },
                    onClick = { open = false; onSendLocal() },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.storage_location)) },
                leadingIcon = { Icon(Icons.Outlined.SdStorage, null) },
                onClick = { open = false; onStorage() },
            )
            SettingsMenuItem { open = false }
        }
    }
}
