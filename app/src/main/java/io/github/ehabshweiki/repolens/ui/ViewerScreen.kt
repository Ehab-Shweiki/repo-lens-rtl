@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.ehabshweiki.repolens.ui

import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import io.github.ehabshweiki.repolens.core.Note
import io.github.ehabshweiki.repolens.core.NotePlacement
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ListItemDefaults
import io.github.ehabshweiki.repolens.core.FileChange
import io.github.ehabshweiki.repolens.core.FileFilters
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import io.github.ehabshweiki.repolens.core.FileCompare
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.ehabshweiki.repolens.core.NoteFilter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.FormatTextdirectionLToR
import androidx.compose.material.icons.filled.FormatTextdirectionRToL
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.LinkMenu
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.SettingsTab
import kotlinx.coroutines.delay
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.Comment
import io.github.ehabshweiki.repolens.core.SentIndex
import io.github.ehabshweiki.repolens.core.Part
import io.github.ehabshweiki.repolens.core.CommentMark
import io.github.ehabshweiki.repolens.core.CommentMarks
import io.github.ehabshweiki.repolens.core.CommentTarget
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.LocalVersion
import io.github.ehabshweiki.repolens.core.CommentText
import io.github.ehabshweiki.repolens.core.CommentType
import io.github.ehabshweiki.repolens.core.LineRange
import io.github.ehabshweiki.repolens.core.FileCommit
import io.github.ehabshweiki.repolens.core.FileKind
import io.github.ehabshweiki.repolens.core.FileKinds
import io.github.ehabshweiki.repolens.core.FileHistory
import io.github.ehabshweiki.repolens.core.FileTree
import io.github.ehabshweiki.repolens.core.PageExport
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.TreeFolder
import io.github.ehabshweiki.repolens.core.TreeRow
import io.github.ehabshweiki.repolens.core.DiffLayout
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.WebLinks
import io.github.ehabshweiki.repolens.core.ReadMark
import io.github.ehabshweiki.repolens.core.RemoteMark
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.TextDirection
import io.github.ehabshweiki.repolens.web.ViewerRequests
import io.github.ehabshweiki.repolens.web.ViewerSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ViewerScreen(env: ScreenEnv, loc: Location) {
    val vm = env.vm
    val repo = env.state.repo(loc.repoId) ?: return
    val context = LocalContext.current
    val path = when (loc) {
        is Location.File -> loc.path
        is Location.Diff -> loc.path
        else -> return
    }
    val rev = when (loc) {
        is Location.File -> loc.rev
        is Location.Diff -> loc.rev
        else -> null
    }
    val webView = remember(env.tab.id) { env.pool.get(env.tab.id) }
    val ui = webView.ui
    // ملف محلي أُضيف باليد خارج git: لا تاريخ له ولا تعليق، ويقارَن بملف آخر وحده
    val isLocal = loc is Location.File && loc.local
    // مقارنة ملفين (لا نسختين من ملف)، وقد تكون إحدى جهتيها ملفاً محلياً
    val filesDiff = (loc as? Location.Diff)?.takeIf { it.files }
    val localNew = (loc as? Location.Diff)?.localNew == true
    val usesLocal = isLocal || localNew || (loc as? Location.Diff)?.localBase == true
    val localChanges by vm.localChanges.collectAsStateWithLifecycle()
    var deleteLocal by remember(loc) { mutableStateOf(false) }
    // نسخ الملف المحلي (P4.50): السابقة ووقت الحالية، وتُقرأ من جديد كلما تغيّرت الملفات المحلية
    var versionsOpen by remember(loc) { mutableStateOf(false) }
    val localVersion = LocalFiles.versionOf((loc as? Location.File)?.rev)
    val versions by produceState<Pair<List<LocalVersion>, Long>>(emptyList<LocalVersion>() to 0L, loc, localChanges) {
        value = if (!isLocal) emptyList<LocalVersion>() to 0L else withContext(Dispatchers.IO) {
            vm.localVersions(repo.id, path) to (vm.repos.local(repo.id)?.stamp(path, null) ?: 0L)
        }
    }
    val pickVersion = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.addLocalVersion(repo.id, path, it) }
    }
    val isMarkdown = FileKinds.isMarkdown(path)
    val direction = ViewerRequests.direction(env.state, repo.id, path)
    var sinceRead by remember(loc) { mutableStateOf<ReadMark?>(null) }
    var picker by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var menuPage by remember { mutableStateOf(MenuPage.MAIN) }
    val openSettings = LocalOpenSettings.current
    val labels = remember { ViewerRequests.labels(context) }
    // النسخة المعروضة فعلاً: التعليق يُربط بها (commit محدَّد) لا باسم الفرع
    var shown by remember(loc) { mutableStateOf<ViewerSpec?>(null) }
    // لنسختين من ملف واحد: هل للملف أصل في القديمة، فيُعرض «عرض النسخة القديمة» (P4.38)
    val baseExists by produceState(true, loc) {
        val d = loc as? Location.Diff
        val base = d?.baseRev
        value = if (d == null || d.files || base == null) true else withContext(Dispatchers.IO) {
            vm.repos.get(repo.id)?.blobId(base, d.basePath ?: d.path) != null
        }
    }

    // بناء طلب العرض (قراءة من Git خارج الخيط الرئيسي) ثم عرضه
    val dark = LocalDarkTheme.current
    val accent = LocalViewerAccent.current
    LaunchedEffect(loc, env.state.settings, direction, repo.branch, repo.lastFetchedAt, dark, accent, if (usesLocal) localChanges else 0) {
        val spec: ViewerSpec? = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext null
            ViewerRequests.build(env.state, git, repo, loc, env.tab.current.scrollY, labels, dark, accent = accent, local = if (usesLocal) vm.repos.local(repo.id) else null)
        }
        if (spec == null) {
            ui.loading = false
            ui.error = context.getString(R.string.label_missing)
            return@LaunchedEffect
        }
        webView.show(spec.key, spec.json)
        shown = spec
        // «ما تغيّر منذ آخر قراءة» للملفات المعروضة بآخر نسخة من الفرع
        if (loc is Location.File && loc.rev == null && spec.blob != null && spec.kind != FileKind.BINARY) {
            FileHistory.changedSinceRead(env.state.readMarks[AppState.fileKey(repo.id, path)], spec.blob)?.let { sinceRead = it }
            vm.markRead(repo.id, path, spec.commit, spec.blob)
        }
    }

    // ───── التعليقات: علاماتها على المعروض، والسطور المختارة، ولوحة الكتابة ─────
    val allComments by vm.comments.collectAsStateWithLifecycle()
    // تحديث المستودع من داخل العارض: يُعاد العرض وحده عند انتهائه (repo.lastFetchedAt)
    val fetching = vm.operations.collectAsStateWithLifecycle().value.containsKey(repo.id)
    val allRemote by vm.remoteComments.collectAsStateWithLifecycle()
    val sending by vm.sending.collectAsStateWithLifecycle()
    val fileRemote = remember(allRemote, repo.id, path) { allRemote[repo.id].orEmpty().filter { it.path == path } }
    // ما أرسله المستخدم من التطبيق ثم قُرئ من GitHub: يبقى بهيئته (لون نوعه، بلا @)، وما كتبه غيره بهيئة GitHub
    val sentIndex = remember(allComments, repo.id) { SentIndex(allComments.filter { it.repoId == repo.id }) }
    // تعليق أرسله المستخدم ثم قُرئ من GitHub: يُعرض مرة واحدة، في نقاشه
    val fileComments = remember(allComments, fileRemote, repo.id, path) { CommentMarks.own(allComments, fileRemote, repo.id, path) }
    val commentable = shown?.let { it.kind != FileKind.IMAGE && it.kind != FileKind.BINARY } == true && !(loc is Location.Diff && loc.deleted) && !isLocal && !localNew
    var marks by remember(loc) { mutableStateOf<List<CommentMark>>(emptyList()) }
    var remoteMarks by remember(loc) { mutableStateOf<List<RemoteMark>>(emptyList()) }
    var editing by remember(loc) { mutableStateOf<Comment?>(null) }
    var replying by remember(loc) { mutableStateOf<RemoteMark?>(null) }
    // تعليق محفوظ يُضاف إليه عنصر جديد: العارض في وضع التعليق ينتظر اللمسة
    var addingTo by remember(loc) { mutableStateOf<Comment?>(null) }
    // الخروج من وضع التعليق بأي طريق ينهي إضافة العنصر
    LaunchedEffect(ui.commentMode) { if (!ui.commentMode) addingTo = null }

    // ───── البحث داخل الملف: يُفتح من الشريط العلوي أو Ctrl+F، أو مفتوحاً بنص نتيجة البحث في الملفات ─────
    val carried = (loc as? Location.File)?.find?.takeIf { it.isNotBlank() }
    var findOpen by remember(loc) { mutableStateOf(carried != null) }
    var findQuery by remember(loc) { mutableStateOf(carried.orEmpty()) }
    var findFocus by remember(loc) { mutableStateOf(false) }
    val searchOptions = env.state.settings.searchOptions
    val findable = shown?.let { it.kind != FileKind.IMAGE && it.kind != FileKind.BINARY } == true
    // طلبات الصفحة (Ctrl+F وEscape) تُعدّ من لحظة فتح هذا الموضع، لا ما سبقه في التبويب
    val opensBefore = remember(loc) { ui.findOpenAsks }
    val closesBefore = remember(loc) { ui.findCloseAsks }
    LaunchedEffect(ui.findOpenAsks) { if (ui.findOpenAsks > opensBefore && findable) { findOpen = true; findFocus = true } }
    LaunchedEffect(ui.findCloseAsks) { if (ui.findCloseAsks > closesBefore) findOpen = false }
    LaunchedEffect(findOpen, findQuery, searchOptions, ui.loading) {
        if (ui.loading) return@LaunchedEffect
        if (!findOpen || findQuery.isBlank()) {
            webView.findClear()
            ui.findCount = 0
            ui.findIndex = -1
            ui.findError = null
            return@LaunchedEffect
        }
        delay(150) // ينتظر انقطاع الكتابة
        webView.find(ViewerRequests.findJson(findQuery, searchOptions), scroll = true)
    }
    val draft = remember(loc, editing?.id, replying?.thread?.id, ui.commentMode) { CommentDraft(editing) }
    val selection = ui.selection
    // ردود المستخدم تُعرض داخل نقاشها ما دام النقاش مرسوماً، لا تعليقاً مستقلاً بجانبه
    val threadIds = remoteMarks.map { it.thread.id }.toSet()
    fun inThread(c: Comment): Boolean = c.replyTo?.id in threadIds
    // علامات العناصر الإضافية تحمل معرّف التعليق ثم #رقم
    val tappedIds = ui.tappedComments.map { it.substringBefore('#') }.toSet()
    val tapped = fileComments.filter { it.id in tappedIds && !inThread(it) }
    val tappedThreads = remoteMarks.filter { "r${it.thread.id}" in ui.tappedComments }
    val panelOpen = tapped.isNotEmpty() || tappedThreads.isNotEmpty()
    // تعليقات على هذا الملف تغيّرت سطورها في النسخة المعروضة (يُحسب مع المواضع، فلا يومض أثناء الحساب)
    var outdated by remember(loc) { mutableIntStateOf(0) }
    // سطور التعليق كما هي في النسخة المعروضة (قد تكون تحرّكت عمّا كُتب عليه)
    fun shownRange(c: Comment): LineRange = marks.firstOrNull { it.comment.id == c.id }?.range ?: c.range

    // تعليقات الـ commit المعروض تُقرأ من GitHub مرة (بصمت إن لم يكن اتصال)
    LaunchedEffect(shown?.commit, repo.accountId, env.state.accounts.firstOrNull { it.id == repo.accountId }?.signedOut) {
        shown?.takeIf { !isLocal && !localNew }?.let { vm.readCommitComments(repo.id, it.commit) }
    }

    // بعد كل عرض وكلما تغيّرت التعليقات: تُحسب مواضعها على النسخة المعروضة وتُرسم
    LaunchedEffect(shown?.key, ui.renderCount, fileComments, fileRemote) {
        val spec = shown ?: return@LaunchedEffect
        if (ui.loading || !commentable) return@LaunchedEffect
        val mine = fileComments
        val placedRemote = vm.placeRemote(repo.id, path, spec.commit)
        val placed = vm.placeComments(repo.id, path, spec.commit, mine)
        // كل عنصر إضافي علامة مستقلة تُتبَّع كما يُتبَّع التعليق، ولمستها تفتح التعليق نفسه
        val parts = CommentMarks.parts(mine)
        val placedParts = if (parts.isEmpty()) emptyList() else vm.placeComments(repo.id, path, spec.commit, parts)
        remoteMarks = placedRemote
        marks = placed
        outdated = (mine.size - placed.size) + (fileRemote.map { it.thread }.toSet().size - placedRemote.size)
        // نقاش بدأه المستخدم من التطبيق يأخذ لون نوع تعليقه؛ ونقاش بدأه غيره (أو بدأه هو على GitHub) بنفسجي (النواة، كسطح المكتب)
        val all = JSONArray()
        for (m in CommentMarks.viewerList(placedRemote, placed + placedParts, sentIndex)) {
            all.put(JSONObject().put("id", m.id).put("line", m.line).put("lineEnd", m.lineEnd).put("type", m.type))
        }
        webView.setComments(all)
    }
    // ───── الملاحظات السريعة: تُرسم على عباراتها في المعروض، وتُكتب على عبارة يظلّلها المستخدم ─────
    val allNotes by vm.notes.collectAsStateWithLifecycle()
    // ومعها ملاحظات الآخرين من روابط المشاركة (P4.52): للقراءة فقط، باسم كاتبها
    val sharedNotes by vm.sharedNotes.collectAsStateWithLifecycle()
    val notesSync by vm.notesSync.collectAsStateWithLifecycle()
    val fileNotes = remember(allNotes, sharedNotes, notesSync.links, repo.id, path) {
        allNotes.filter { it.repoId == repo.id && it.path == path } + vm.sharedNotesFor(repo.id, path, sharedNotes, notesSync, allNotes)
    }
    val noteFilter = env.state.settings.noteFilter
    var noteDraft by remember(loc) { mutableStateOf<NoteDraft?>(null) }
    // «ملاحظات هذا الملف» من ⋮: كلها في اللوحة، لا ملاحظات عبارة ملموسة فقط
    var allNotesOpen by remember(loc) { mutableStateOf(false) }
    val tappedNotes = fileNotes.filter { it.id in ui.tappedNotes }
    val notesShown = if (allNotesOpen) fileNotes else tappedNotes
    val notesOpen = notesShown.isNotEmpty()
    // ترتيب الـ commits على الفرع لما تذكره الملاحظات (P4.53): حين تُفتح لوحتها، ولا في استنساخ سطحي
    val showNumbers = env.state.settings.showCommitNumbers
    val noteNumbers by produceState(emptyMap<String, Int>(), notesOpen, repo.id, repo.branch, repo.lastFetchedAt, showNumbers) {
        value = if (!notesOpen || !showNumbers) emptyMap() else withContext(Dispatchers.IO) {
            vm.repos.get(repo.id)?.let { g -> if (g.isShallow) null else runCatching { g.commitNumbers(repo.branch) }.getOrNull() }.orEmpty()
        }
    }
    fun closeNotes() {
        ui.tappedNotes = emptyList()
        allNotesOpen = false
    }
    // لمسة على شارة تعليق تغلق قائمة الملاحظات كلها أيضاً
    LaunchedEffect(ui.tappedComments) { if (ui.tappedComments.isNotEmpty()) allNotesOpen = false }
    fun cancelNote() {
        // العبارات المضافة ولم تُحفظ يزول تظليلها، وإبراز عبارات الملاحظة المعدَّلة
        webView.releaseNoteSelection()
        webView.focusNotes(emptyList())
        noteDraft = null
    }
    LaunchedEffect(shown?.key, ui.renderCount, fileNotes, noteFilter) {
        val spec = shown ?: return@LaunchedEffect
        if (ui.loading || !commentable) return@LaunchedEffect
        val placed = vm.placeNotes(repo.id, path, spec.commit, fileNotes)
        // كل عبارة وحدها، بترتيبها في ملاحظتها وعدد عباراتها (كما في سطح المكتب)
        webView.setNotes(JSONArray(NotePlacement.viewerList(placed).toString()), noteFilter.name.lowercase())
    }

    // نص السطور المختارة كما سيُحفظ (بلا أسطر فارغة في الطرفين)
    // null ما دام يُقرأ؛ ومدى null إن لم يكن في السطور نص
    val quoted by produceState<Quoted?>(null, shown?.commit, selection) {
        val spec = shown
        value = null
        if (spec != null && selection != null) {
            val q = vm.quoteLines(repo.id, path, spec.commit, selection)
            value = Quoted(q?.first, q?.second)
        }
    }

    // نصوص العناصر الأخرى المختارة للتعليق الجديد
    // كل عنصر مع سطوره كما أبلغ بها العارض (تُحذف الأسطر الفارغة من طرفيها في Part): بها يُزال من العارض
    val quotedExtraPairs by produceState(emptyList<Pair<LineRange, Part>>(), shown?.commit, ui.extras) {
        val spec = shown
        value = if (spec == null) emptyList() else ui.extras.mapNotNull { r ->
            vm.quoteLines(repo.id, path, spec.commit, r)?.let { (range, text) -> r to Part(range.line, range.lineEnd, text) }
        }
    }
    val quotedExtras = quotedExtraPairs.map { it.second }

    // جهة في مقارنة ملفين: اسم الملف، ونسخته إن كانت commit بعينه، أو أنه محلي
    val localShort = stringResource(R.string.local_short)
    fun revLabel(r: String?): String? = when {
        LocalFiles.isLocalRev(r) -> LocalFiles.versionOf(r)?.let { "$localShort v$it" } ?: localShort
        r == null || r == repo.branch -> null
        else -> shortSha(r)
    }
    fun sideLabel(p: String, r: String?): String = joinParts(baseName(p), revLabel(r))
    val subtitle = when (loc) {
        is Location.Diff -> stringResource(
            R.string.compare_with_label,
            if (loc.files) sideLabel(loc.basePath ?: loc.path, loc.baseRev) else loc.baseLabel ?: shortSha(loc.baseRev).ifEmpty { "∅" },
        )
        else -> joinParts(
            repo.name,
            if (isLocal) stringResource(R.string.local_badge) + (localVersion?.let { " · v$it" } ?: "") else rev?.let { shortSha(it) } ?: repo.branch,
            path.substringBeforeLast('/', ""),
        )
    }

    // اللوحة الجانبية: الملفات المتغيرة في مقارنة نسختين (لا في مقارنة ملفين)، وشجرة ملفات النسخة
    // بجانب ملف مفتوح. في الشاشة الواسعة (لوح، سطح مكتب) بجانب العارض، وتبقى بإعدادها؛ وفي الهاتف
    // تُفتح من ⋮ فوق العارض حتى يُختار ملف
    val diffLoc = loc as? Location.Diff
    val fileLoc = loc as? Location.File
    val wide = wideForSidePanel()
    val changesPanel = diffLoc?.baseRev != null && !diffLoc.files && shown != null
    val treePanel = fileLoc != null
    var overlay by remember(loc) { mutableStateOf(false) }
    val panelSetting = if (changesPanel) env.state.settings.sidePanel else env.state.settings.treePanel
    val panelOn = (changesPanel || treePanel) && (if (wide) panelSetting else overlay)
    fun togglePanel() {
        when {
            !wide -> overlay = !overlay
            changesPanel -> vm.updateSettings { it.copy(sidePanel = !it.sidePanel) }
            else -> vm.updateSettings { it.copy(treePanel = !it.treePanel) }
        }
    }
    val panelChanges by produceState<List<FileChange>?>(null, repo.id, diffLoc?.baseRev, shown?.commit, panelOn, env.state.settings.fileFilter, env.state.settings.customFilter) {
        value = null
        val base = diffLoc?.baseRev
        val commit = shown?.commit
        if (panelOn && changesPanel && base != null && commit != null) {
            val s = env.state.settings
            value = withContext(Dispatchers.IO) {
                vm.repos.get(repo.id)?.changedFiles(base, commit, withStats = true)
                    ?.filter { FileFilters.matches(s.fileFilter, s.customFilter, it.path) }
            }
        }
    }
    // الشجرة بنسخة الملف المفتوح؛ على رأس الفرع ومعها الملفات المحلية. مجلدات الملف تُفتح ليظهر
    val treeRev = fileLoc?.rev?.takeIf { !LocalFiles.isLocalRev(it) }
    val tree = rememberFileTree(env, repo, treeRev, panelOn && treePanel)
    var treeOpen by rememberTreeOpen(repo.id, treeRev, FileTree.ancestors(path))
    fun treeTarget(f: TreeFile) = Location.File(repo.id, f.path, if (f.local) null else treeRev, local = f.local)
    val panel: @Composable (Modifier) -> Unit = { m ->
        if (changesPanel && diffLoc != null) {
            ChangedFilesPanel(
                changes = panelChanges,
                selected = path,
                counts = env.state.settings.showLineCounts,
                onOpen = { c -> overlay = false; vm.replace(diffLoc.copy(path = c.path, basePath = c.oldPath ?: c.path, deleted = c.newPath == null)) },
                onHide = ::togglePanel,
                modifier = m,
            )
        } else {
            FileTreePanel(
                tree = tree,
                selected = path,
                open = treeOpen,
                onToggle = { p -> treeOpen = if (p in treeOpen) treeOpen - p else treeOpen + p },
                onExpandAll = { tree?.let { treeOpen = it.folders } },
                onCollapseAll = { treeOpen = emptySet() },
                onOpen = { f -> overlay = false; vm.navigate(treeTarget(f)) },
                menu = { r, close -> TreeMenuItems(env, repo.id, r, treeRev, CompareSide.of(loc), path, isLocal, ::treeTarget) { close(); overlay = false } },
                onHide = ::togglePanel,
                modifier = m,
            )
        }
    }

    // ───── تصدير المعروض صفحةً (HTML) تُفتح بلا التطبيق: مشاركة، أو حفظ في ملف يختاره المستخدم ─────
    val canExport = PageExport.exportable(shown?.kind) && !ui.loading && ui.error == null
    var exportAsk by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    // خيارا التصدير: شكل المقارنة (يبدأ بما يُعرض)، وتفاصيل المستودع (لا تُضمَّن إلا بإذن)
    var exportLayout by remember(loc) { mutableStateOf<String?>(null) }
    var exportDetails by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val exportName = PageExport.fileName(loc, repo.branch, exportDetails)
    val exportTitle = PageExport.title(loc)
    fun runExport(write: suspend (String) -> Unit) {
        if (exporting) return
        exporting = true
        scope.launch {
            val ok = runCatching {
                val layout = ui.layout?.let { exportLayout ?: it }
                val request = withContext(Dispatchers.IO) { PageExporter.request(context, vm.repos.get(repo.id), repo, loc, exportTitle, rtl, exportDetails, layout) }
                val html = suspendCancellableCoroutine<String?> { c -> webView.exportPage(request) { h, _ -> if (c.isActive) c.resume(h) } }
                    ?: return@runCatching false
                write(html)
                true
            }.getOrDefault(false)
            if (!ok) vm.say(R.string.export_failed)
            exporting = false
        }
    }
    val saveExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PageExport.MIME)) { uri ->
        if (uri != null) runExport { html ->
            withContext(Dispatchers.IO) { PageExporter.writeTo(context, uri, html) }
            // لمس الرسالة يفتح الصفحة المحفوظة
            vm.sayTapToRun(R.string.export_saved, R.string.open) {
                if (!PageExporter.open(context, uri)) vm.say(R.string.export_no_viewer)
            }
        }
    }
    if (exportAsk) {
        ExportDialog(
            layout = ui.layout?.let { exportLayout ?: it },
            onLayout = { exportLayout = it },
            details = exportDetails,
            onDetails = { exportDetails = it },
            onDismiss = { exportAsk = false },
            onShare = {
                exportAsk = false
                runExport { html ->
                    val uri = withContext(Dispatchers.IO) { PageExporter.writeShared(context, exportName, html) }
                    PageExporter.share(context, uri, exportName)
                }
            },
            onSave = {
                exportAsk = false
                saveExport.launch(exportName)
            },
        )
    }

    val details = commitDetails(
        vm, repo.id, shown?.commit?.takeIf { !isLocal && !LocalFiles.isLocalRev(it) }, repo.name,
        // مقارنة ملفين (P4.42): مسار كل جهة في صفّها، فلا صفّ «المسار» عام
        if (filesDiff != null) emptyList() else listOf(stringResource(R.string.detail_path) to path) +
            (if (loc is Location.Diff && loc.baseRev == null) listOf(stringResource(R.string.detail_compared) to (loc.baseLabel ?: "∅")) else emptyList()),
        // مقارنة ملفين: الأصل ملف آخر لا commit آخر
        compareRev = (loc as? Location.Diff)?.takeIf { !it.files }?.baseRev,
        branch = repo.branch,
        files = filesDiff,
    )
    ScreenScaffold(
        title = baseName(path),
        subtitle = subtitle,
        details = details,
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = ui.loading || fetching || exporting,
        avoidKeyboard = true,
        actions = {
            // الاتجاه لما يُرسم منسَّقاً وحده (لا للمصدر ولا لفروق النص)
            val directable = isMarkdown && !(loc is Location.File && loc.asSource) && !(loc is Location.Diff && loc.asText)
            @Composable
            fun DirectionItem() {
                val label = if (ui.dirSource == "frontmatter") stringResource(R.string.dir_from_file)
                else stringResource(DIRECTION_LABELS.first { it.first == direction }.second)
                SubMenuItem(
                    stringResource(R.string.direction), label,
                    if (ui.dir == "ltr") Icons.Filled.FormatTextdirectionLToR else Icons.Filled.FormatTextdirectionRToL,
                ) { menuPage = MenuPage.DIRECTION }
            }
            // في هاتف ضيّق ينتقل ما لا يتسع إلى ⋮ فلا يدخل الشريط في زرّ الرجوع (P4.54): في المقارنة السجلّ ثم
            // ترتيب التغيير (يُحسب له مكان قبل أن يظهر، فلا يقفز السجلّ بعد أول ضغطة)، وفي الملف المقارنة ثم البحث
            val slots = LocalBarSlots.current
            val hasHistory = isLocal || !localNew
            val diffNeeds = 4 + (if (hasHistory) 1 else 0) // ↑ والترتيب و↓ و⋮
            val historyInMenu = loc is Location.Diff && hasHistory && diffNeeds > slots
            val counterFits = diffNeeds - (if (historyInMenu) 1 else 0) <= slots
            val fileNeeds = (if (findable) 1 else 0) + 1 + (if (hasHistory) 1 else 0) + 1
            val compareInMenu = loc !is Location.Diff && fileNeeds > slots
            val findInMenu = loc !is Location.Diff && findable && fileNeeds - 1 > slots
            // الملف المحلي لا نسخ له: المقارنة تبدأ مباشرة باختيار ملف آخر
            fun startCompare() {
                if (isLocal) CompareSide.of(loc)?.let { vm.startComparePick(it, browse = true) } else picker = true
            }
            if (loc is Location.Diff) {
                IconButton(onClick = { webView.gotoChange(-1) }) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.prev_change)) }
                // ترتيب التغيير الحالي من عدد المواضع، بعد أول ضغطة
                if (counterFits && ui.changeIndex >= 0 && ui.changeTotal > 0) {
                    Text("${ui.changeIndex + 1}/${ui.changeTotal}", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
                IconButton(onClick = { webView.gotoChange(1) }) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.next_change)) }
            } else {
                if (findable && !findInMenu) IconButton(onClick = { findOpen = true; findFocus = true }) { Icon(Icons.Filled.Search, stringResource(R.string.find_in_file)) }
                if (!compareInMenu) IconButton(onClick = { startCompare() }) { Icon(Icons.AutoMirrored.Filled.CompareArrows, stringResource(R.string.compare_with)) }
            }
            // سجلّ الملف في مكان زرّ الاتجاه (P4.40)، فيبقى ظاهراً في الملف وفي المقارنة؛ والاتجاه في ⋮
            if (!historyInMenu && !isLocal && !localNew) {
                IconButton(onClick = { vm.navigate(Location.History(repo.id, path, rev)) }) { Icon(Icons.Filled.History, stringResource(R.string.file_history)) }
            } else if (!historyInMenu && isLocal) {
                // سجلّ الملف المحلي نسخه (P4.50)
                IconButton(onClick = { versionsOpen = true }) { Icon(Icons.Filled.History, stringResource(R.string.local_versions)) }
            }
            // قائمة ⋮ للملف (P4.34): لكل عنصر رمزه الذي في بقية التطبيق، في آخر سطره (أقصى اليسار بالعربية)؛
            // والعناصر في مجموعات، الأكثر استعمالاً أولاً، والاختيارات الطويلة (شكل المقارنة، الملاحظات
            // المعروضة) في صفحة فرعية من القائمة نفسها
            Box {
                IconButton(onClick = { menuPage = MenuPage.MAIN; menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun close() { menu = false }
                    val s = env.state.settings
                    when (menuPage) {
                    MenuPage.LAYOUT -> {
                        SubMenuHeader(stringResource(R.string.diff_layout)) { menuPage = MenuPage.MAIN }
                        for ((value, label) in DIFF_LAYOUTS) {
                            DropdownMenuItem(
                                text = { Text(stringResource(label)) },
                                leadingIcon = { RadioButton(selected = s.diffLayout == value, onClick = null) },
                                onClick = { close(); vm.updateSettings { it.copy(diffLayout = value) } },
                            )
                        }
                        // الموحّدة في السطر أو تحته (P4.29): لا معنى لها إن كانت جنباً إلى جنب دائماً
                        if (s.diffLayout != DiffLayout.SIDE_BY_SIDE) {
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text(stringResource(R.string.diff_inline), style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
                            for ((value, label) in DIFF_INLINES) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(label)) },
                                    leadingIcon = { RadioButton(selected = s.diffInline == value, onClick = null) },
                                    onClick = { close(); vm.updateSettings { it.copy(diffInline = value) } },
                                )
                            }
                        }
                    }
                    // اتجاه النص لهذا الملف (P4.40): كان زرّاً في الشريط، وصار صفحة من ⋮ ليظهر زرّ السجلّ مكانه
                    MenuPage.DIRECTION -> {
                        SubMenuHeader(stringResource(R.string.direction)) { menuPage = MenuPage.MAIN }
                        val fromFile = ui.dirSource == "frontmatter"
                        if (fromFile) DropdownMenuItem(text = { Text(stringResource(R.string.dir_from_file)) }, onClick = { close() }, enabled = false)
                        for ((d, label) in DIRECTION_LABELS) {
                            DropdownMenuItem(
                                text = { Text(stringResource(label)) },
                                leadingIcon = { RadioButton(selected = direction == d, onClick = null) },
                                onClick = { close(); vm.setDirection(repo.id, path, d) },
                                enabled = !fromFile,
                            )
                        }
                    }
                    MenuPage.NOTES -> {
                        SubMenuHeader(stringResource(R.string.notes_shown)) { menuPage = MenuPage.MAIN }
                        for ((value, label) in NOTE_FILTERS) {
                            DropdownMenuItem(
                                text = { Text(stringResource(label)) },
                                leadingIcon = { RadioButton(selected = noteFilter == value, onClick = null) },
                                onClick = { close(); vm.updateSettings { it.copy(noteFilter = value) } },
                            )
                        }
                    }
                    MenuPage.MAIN -> {
                    // ── العرض: ما يُبدَّل كثيراً
                    when (loc) {
                        is Location.File -> {
                            if (isMarkdown) {
                                FileMenuItem(
                                    stringResource(if (loc.asSource) R.string.view_rendered else R.string.view_source),
                                    if (loc.asSource) Icons.AutoMirrored.Outlined.Article else Icons.Outlined.Code,
                                ) { close(); vm.replace(loc.copy(asSource = !loc.asSource)) }
                            }
                            if (directable) DirectionItem()
                            // ما لم يتسع له الشريط (P4.54)
                            if (findInMenu) FileMenuItem(stringResource(R.string.find_in_file), Icons.Filled.Search) { close(); findOpen = true; findFocus = true }
                            if (compareInMenu) FileMenuItem(stringResource(R.string.compare_with), Icons.AutoMirrored.Filled.CompareArrows) { close(); startCompare() }
                            FileMenuItem(stringResource(if (panelOn) R.string.hide_files_tree else R.string.show_files_tree), Icons.Outlined.AccountTree) { close(); togglePanel() }
                        }
                        is Location.Diff -> {
                            // الاسمان موحّدان: «عرض فروق النص» و«عرض المنسّق»
                            if (isMarkdown) {
                                FileMenuItem(
                                    stringResource(if (loc.asText) R.string.view_rendered else R.string.view_text_diff),
                                    if (loc.asText) Icons.AutoMirrored.Outlined.Article else Icons.Outlined.Code,
                                ) { close(); vm.replace(loc.copy(asText = !loc.asText)) }
                            }
                            val layout = stringResource(DIFF_LAYOUTS.first { it.first == s.diffLayout }.second) +
                                (if (s.diffLayout != DiffLayout.SIDE_BY_SIDE) " · " + stringResource(DIFF_INLINES.first { it.first == s.diffInline }.second) else "")
                            SubMenuItem(stringResource(R.string.diff_layout), layout, Icons.Outlined.VerticalSplit) { menuPage = MenuPage.LAYOUT }
                            if (directable) DirectionItem()
                            if (findable) FileMenuItem(stringResource(R.string.find_in_file), Icons.Filled.Search) { close(); findOpen = true; findFocus = true }
                            if (!localNew) FileMenuItem(stringResource(R.string.compare_with), Icons.AutoMirrored.Filled.CompareArrows) { close(); picker = true }
                            if (loc.files) FileMenuItem(stringResource(R.string.swap_sides), Icons.Filled.SwapHoriz) { close(); vm.swapCompare(loc) }
                            HorizontalDivider()
                            // ── الملف وسجلّه؛ والسجلّ هنا إن لم يتسع له الشريط (P4.54)
                            if (historyInMenu) {
                                if (isLocal) FileMenuItem(stringResource(R.string.local_versions), Icons.Filled.History) { close(); versionsOpen = true }
                                else FileMenuItem(stringResource(R.string.file_history), Icons.Filled.History) { close(); vm.navigate(Location.History(repo.id, path, rev)) }
                            }
                            if (loc.files) {
                                // كل ملف من الجهتين يُفتح وحده بنسخته
                                for ((p, r) in listOf(path to loc.rev, (loc.basePath ?: path) to loc.baseRev)) {
                                    FileMenuItem(stringResource(R.string.open_file_named, sideLabel(p, r)), Icons.AutoMirrored.Filled.InsertDriveFile) {
                                        close(); vm.navigate(sideFile(repo.id, p, r, repo.branch))
                                    }
                                }
                            } else {
                                // نسختان من ملف واحد: كلٌّ منهما تُفتح وحدها، كما في مقارنة ملفين (P4.38)
                                val (old, new) = FileCompare.sides(loc, repo.branch, baseExists)
                                old?.let { o -> FileMenuItem(stringResource(R.string.view_old_version), Icons.AutoMirrored.Outlined.InsertDriveFile) { close(); vm.navigate(o) } }
                                new?.let { n -> FileMenuItem(stringResource(R.string.view_new_version), Icons.AutoMirrored.Filled.InsertDriveFile) { close(); vm.navigate(n) } }
                            }
                            if (changesPanel) {
                                FileMenuItem(stringResource(if (panelOn) R.string.hide_files_panel else R.string.show_files_panel), Icons.AutoMirrored.Filled.List) { close(); togglePanel() }
                            }
                        }
                        else -> Unit
                    }
                    // ── الملاحظات السريعة: كلها في لوحة، وأيها يُرسم في صفحة فرعية
                    if (commentable) {
                        HorizontalDivider()
                        if (fileNotes.isNotEmpty()) {
                            FileMenuItem(stringResource(R.string.notes_of_file, fileNotes.size), Icons.AutoMirrored.Outlined.StickyNote2) {
                                close(); ui.tappedComments = emptyList(); allNotesOpen = true
                            }
                        }
                        SubMenuItem(stringResource(R.string.notes_shown), stringResource(NOTE_FILTERS_SHORT_LABELS.getValue(noteFilter)), Icons.Filled.FilterList) { menuPage = MenuPage.NOTES }
                        // المزامنة بين الأجهزة ومشاركة ملاحظات المستودع وروابط الآخرين (P4.52)
                        FileMenuItem(stringResource(R.string.notes_on_github), Icons.Outlined.CloudSync) { close(); vm.openSettings(SettingsTab.NOTES) }
                    }
                    // ── المسار والرابط والتصدير
                    HorizontalDivider()
                    FileMenuItem(stringResource(R.string.copy_path), Icons.Outlined.ContentCopy) { close(); vm.copyPath(repo.id, path) }
                    // الملف بنسخته وسطوره، أو المقارنة على ملفها، على موقع المستودع وباسمه (P4.28، P4.33)
                    val site = vm.site(repo)
                    if (site != null) {
                        FileMenuItem(stringResource(R.string.open_on_site, site.name), Icons.AutoMirrored.Filled.OpenInNew) { close(); vm.openOnWeb(repo, loc) }
                    }
                    site?.let { WebLinks.file(it, rev ?: repo.branch, path) }?.takeIf { !isLocal && !localNew }?.let { url ->
                        FileMenuItem(stringResource(R.string.share_link), Icons.Filled.Share) { close(); share(context, url) }
                    }
                    if (canExport) FileMenuItem(stringResource(R.string.export_page), Icons.Filled.SaveAlt) { close(); exportAsk = true }
                    // ── المستودع والإعدادات
                    HorizontalDivider()
                    FileMenuItem(stringResource(R.string.refresh_repo), Icons.Filled.Refresh, enabled = !fetching) { close(); vm.fetch(repo.id) }
                    if (loc is Location.File && isLocal) {
                        // إلى المستودع على GitHub: طلب سحب أو commit (P4.55)
                        if (vm.canUpload(repo.id)) {
                            FileMenuItem(stringResource(R.string.send_to_github), Icons.Outlined.CloudUpload) { close(); vm.askUpload(repo.id, listOf(path)) }
                        }
                        FileMenuItem(stringResource(R.string.delete_local_file), Icons.Outlined.Delete) { close(); deleteLocal = true }
                    }
                    FileMenuItem(stringResource(R.string.settings), Icons.Outlined.Settings) { close(); openSettings() }
                    }
                    }
                }
            }
        },
    ) {
        if (loc is Location.Diff) DiffInfoBar(ui.stats, ui.loading)
        if (isLocal) LocalFileBar(versions.first.size, onVersions = { versionsOpen = true }, onAdd = { pickVersion.launch(arrayOf("*/*")) })
        sinceRead?.let { mark ->
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NewReleases, null, Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.changed_since_read, relativeTime(mark.at)),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    TextButton(onClick = {
                        sinceRead = null
                        vm.navigate(FileHistory.sinceRead(repo.id, path, mark, context.getString(R.string.last_read)))
                    }) { Text(stringResource(R.string.show_changes)) }
                }
            }
        }
        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        if (outdated > 0) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.comments_outdated, outdated), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.navigate(Location.Comments) }) { Text(stringResource(R.string.show)) }
                }
            }
        }
        // العارض ولوحة التعليق يتقاسمان ما بقي من الشاشة. حين تضيق المساحة (لوحة المفاتيح ظاهرة)
        // تأخذ اللوحة ما تحتاجه كله: المهم حينها حقول الكتابة، ونص السطور معروض في اللوحة نفسها.
        SidePanelLayout(panelOn, wide, onDismiss = { overlay = false }, panel = panel, modifier = Modifier.weight(1f).fillMaxWidth()) {
            val panelMax = if (maxHeight < 420.dp) maxHeight else 360.dp
            Column(Modifier.fillMaxSize()) {
                if (findOpen) {
                    FindBar(
                        query = findQuery,
                        onQuery = { findQuery = it },
                        count = ui.findCount,
                        index = ui.findIndex,
                        error = ui.findError,
                        options = searchOptions,
                        onOptions = { o -> vm.updateSettings { it.copy(searchOptions = o) } },
                        onStep = { webView.findStep(it) },
                        onClose = { findOpen = false },
                        focusOnOpen = findFocus,
                    )
                }
                // الأزرار العائمة فوق العارض نفسه، تُسحب إلى حيث لا تحجب ما يُقرأ (P4.35)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    key(env.tab.id) {
                        AndroidView(
                            factory = { webView.apply { detach() } },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    val idle = commentable && !ui.loading && !ui.commentMode && editing == null && replying == null && !panelOpen && noteDraft == null
                    // عبارة محدَّدة: ملاحظة سريعة عليها، لا تُرسَل إلى GitHub
                    val sel = ui.noteSelection
                    val at = shown?.commit
                    val noteButton = idle && sel != null && at != null
                    val commentButton = idle && !notesOpen
                    if (noteButton || commentButton) {
                        MovableButtons(env.state.viewerButtons, onMoved = vm::moveViewerButtons) {
                            if (noteButton) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        closeNotes()
                                        noteDraft = NoteDraft(sel!!, null, at!!)
                                        webView.holdNoteSelection("k0")
                                    },
                                    icon = { Icon(Icons.AutoMirrored.Outlined.StickyNote2, null) },
                                    text = { Text(stringResource(R.string.note_add)) },
                                )
                            }
                            if (commentButton) {
                                SmallFloatingActionButton(onClick = { webView.setCommentMode(true) }) {
                                    Icon(Icons.Outlined.AddComment, stringResource(R.string.comment_add))
                                }
                            }
                        }
                    }
                }
                // لوحات التعليق تحت العارض: يبقى النص المعلَّق عليه ظاهراً فوقها
                val edited = editing
                val answered = replying
                val spec = shown
                when {
                    noteDraft != null -> NoteComposer(
                        draft = noteDraft!!,
                        selection = ui.noteSelection.takeIf { spec != null },
                        maxHeight = panelMax,
                        // عبارة أخرى تُضاف: من النسخة المعروضة، وتبقى مظلَّلة حتى الحفظ
                        onAdd = { s -> spec?.let { webView.holdNoteSelection(noteDraft!!.add(s, it.commit)) } },
                        onRemove = { i ->
                            val d = noteDraft!!
                            d.parts.getOrNull(i)?.let { p ->
                                p.key?.let(webView::dropNoteSelection)
                                d.parts.removeAt(i)
                            }
                        },
                        onCancel = { cancelNote() },
                        onSave = {
                            val d = noteDraft ?: return@NoteComposer
                            val now = System.currentTimeMillis()
                            val parts = d.parts.map { it.part }
                            val e = d.editing
                            if (e != null) {
                                vm.saveNote(e.edited(d.body, parts, now, spec?.commit?.takeIf { it != LocalFiles.REV }))
                            } else if (parts.isNotEmpty()) {
                                vm.saveNote(Note.create(vm.newCommentId(), repo.id, path, parts, d.body, now))
                            }
                            webView.releaseNoteSelection()
                            webView.focusNotes(emptyList())
                            noteDraft = null
                        },
                    )
                    notesOpen && !ui.commentMode && edited == null && answered == null -> NoteList(
                        title = if (allNotesOpen) stringResource(R.string.notes_of_file, fileNotes.size) else stringResource(R.string.notes),
                        notes = notesShown,
                        states = ui.noteStates,
                        partStates = ui.notePartStates,
                        drawn = ui.drawnNotes,
                        maxHeight = panelMax,
                        onEdit = { n ->
                            closeNotes()
                            noteDraft = NoteDraft(null, n, shown?.commit)
                            webView.focusNotes(listOf(n.id))
                        },
                        onDelete = { n -> vm.deleteNote(n.id) },
                        // تُغلق اللوحة ليظهر موضعها في وسط الشاشة
                        onGoTo = { n -> closeNotes(); webView.revealNote(n.id) },
                        onOpenVersion = { n -> closeNotes(); vm.navigate(Location.File(repo.id, path, n.commit, line = n.line, lineEnd = n.lineEnd)) },
                        onClose = { closeNotes() },
                        history = env.state.settings.noteHistory,
                        historyCount = env.state.settings.noteHistoryCount,
                        loadStages = { n -> vm.noteStages(n) },
                        onOpenCommit = { c -> closeNotes(); vm.navigate(Location.File(repo.id, path, c)) },
                        numbers = noteNumbers,
                    )
                    edited != null -> CommentComposer(
                        draft = draft,
                        range = shownRange(edited),
                        // لردّ: يُعرض التعليق المردود عليه إن بقي نقاشه
                        quote = if (edited.replyTo == null) edited.quote
                        else remoteMarks.firstOrNull { it.thread.id == edited.replyTo?.id }?.thread?.comments?.last()?.let { CommentText.parse(it.body).second }.orEmpty(),
                        onExtend = null,
                        maxHeight = panelMax,
                        replyTo = edited.replyTo?.author,
                        elements = draft.more,
                        onRemoveElement = { draft.more.removeAt(it) },
                        // العناصر الجديدة تُختار من النسخة التي كُتب عليها التعليق فقط، فسطورها منها
                        onAddElement = if (edited.replyTo == null && spec != null && edited.commit == spec.commit) {
                            {
                                val saved = edited.copy(
                                    type = draft.type, body = draft.body.trim(), more = draft.more.toList(), sentence = draft.sentence,
                                    suggestion = draft.suggestion?.takeIf { draft.type == CommentType.SUGGESTION && it != edited.quote },
                                    updatedAt = System.currentTimeMillis(),
                                )
                                vm.saveComment(saved)
                                editing = null
                                addingTo = saved
                                webView.setCommentMode(true)
                            }
                        } else null,
                        onCancel = { editing = null },
                        onSave = {
                            vm.saveComment(
                                edited.copy(
                                    type = draft.type,
                                    body = draft.body.trim(),
                                    more = draft.more.toList(),
                                    sentence = draft.sentence,
                                    suggestion = draft.suggestion?.takeIf { edited.replyTo == null && draft.type == CommentType.SUGGESTION && it != edited.quote },
                                    updatedAt = System.currentTimeMillis(),
                                ),
                            )
                            editing = null
                        },
                    )
                    answered != null -> CommentComposer(
                        draft = draft,
                        range = answered.range,
                        quote = CommentText.parse(answered.thread.comments.last().body).second,
                        onExtend = null,
                        maxHeight = panelMax,
                        replyTo = answered.thread.comments.last().author,
                        onCancel = { replying = null },
                        onSave = {
                            // الردّ يُربط بالموضع الذي عُثر على النقاش منه: به يُرسَل الردّ على تعليق commit
                            vm.saveComment(
                                Comment(
                                    id = vm.newCommentId(), repoId = repo.id, path = path, commit = answered.anchor.commit,
                                    line = answered.anchor.line, lineEnd = answered.anchor.lineEnd, type = CommentType.NOTE,
                                    body = draft.body.trim(), quote = "", createdAt = System.currentTimeMillis(),
                                    replyTo = answered.thread.replyTo(),
                                ),
                            )
                            replying = null
                        },
                    )
                    panelOpen -> CommentList(
                        threads = tappedThreads,
                        repliesOf = { mark -> fileComments.filter { it.replyTo?.id == mark.thread.id } },
                        originOf = sentIndex::of,
                        comments = tapped,
                        rangeOf = ::shownRange,
                        maxHeight = panelMax,
                        sending = sending,
                        sendable = vm.canSend(repo.id),
                        actions = CommentActions(
                            onEdit = { ui.tappedComments = emptyList(); webView.setCommentMode(false); editing = it },
                            onDelete = { vm.deleteComment(it.id) },
                            onSend = { vm.sendComments(listOf(it.id)) },
                            onOpen = { c -> c.sent?.let { vm.openUrl(it.url) } },
                        ),
                        onReply = { webView.setCommentMode(false); replying = it },
                        onOpenUrl = { vm.openUrl(it) },
                        onClose = { ui.tappedComments = emptyList() },
                    )
                    // عنصر جديد لتعليق محفوظ: يُعرض نصه ويُضاف بزر
                    ui.commentMode && addingTo != null && selection != null && spec != null -> {
                        val target = addingTo
                        AddElementPanel(
                            range = quoted?.range,
                            quote = quoted?.text,
                            maxHeight = panelMax,
                            onCancel = { webView.setCommentMode(false); addingTo = null },
                            onAdd = {
                                val range = quoted?.range ?: return@AddElementPanel
                                val text = quoted?.text ?: return@AddElementPanel
                                // الرسالة تعرض «تراجع» إن كان العنصر لمسة خطأ
                                if (target != null) vm.addElement(target.id, Part(range.line, range.lineEnd, text))
                                webView.setCommentMode(false)
                                addingTo = null
                            },
                        )
                    }
                    ui.commentMode && addingTo == null && selection != null && spec != null -> CommentComposer(
                        draft = draft,
                        range = quoted?.range,
                        quote = quoted?.text,
                        noText = quoted != null && quoted?.range == null,
                        onExtend = { webView.extendSelection(it) },
                        maxHeight = panelMax,
                        elements = quotedExtras,
                        // كل عنصر يُزال بزره، وما أُضيف خطأً يُتراجع عنه (لا لمسة خفية في العارض وحدها)
                        onRemoveElement = { i -> quotedExtraPairs.getOrNull(i)?.let { webView.removeElement(it.first) } },
                        onRemoveSelection = { selection?.let { webView.removeElement(it) } },
                        onUndoAdd = { webView.undoAdd() },
                        onAddElement = if (quoted?.range != null) ({ webView.addSelection() }) else null,
                        waitingElement = ui.adding,
                        selectedText = ui.selectedText,
                        onCancel = { webView.setCommentMode(false) },
                        onSave = {
                            val range = quoted?.range ?: return@CommentComposer
                            val quote = quoted?.text ?: return@CommentComposer
                            val now = System.currentTimeMillis()
                            vm.saveComment(
                                Comment(
                                    id = vm.newCommentId(), repoId = repo.id, path = path, commit = spec.commit,
                                    line = range.line, lineEnd = range.lineEnd, type = draft.type, body = draft.body.trim(), quote = quote,
                                    suggestion = draft.suggestion?.takeIf { draft.type == CommentType.SUGGESTION && it != quote },
                                    more = quotedExtras,
                                    sentence = draft.sentence,
                                    createdAt = now,
                                    // على آخر نسخة من الفرع: قد يُرسَل تعليق مراجعة على الـ Pull Request الخاص به
                                    branch = if (rev == null) repo.branch else null,
                                ),
                            )
                            webView.setCommentMode(false)
                        },
                    )
                    ui.commentMode -> CommentHint(addingTo != null) { webView.setCommentMode(false); addingTo = null }
                }
            }
        }
    }

    BackHandler(enabled = findOpen && !(ui.commentMode || editing != null || replying != null || panelOpen)) { findOpen = false }
    BackHandler(enabled = ui.commentMode || editing != null || replying != null || panelOpen) {
        when {
            editing != null -> editing = null
            replying != null -> replying = null
            panelOpen -> ui.tappedComments = emptyList()
            else -> webView.setCommentMode(false)
        }
    }

    BackHandler(enabled = overlay && !wide) { overlay = false }
    BackHandler(enabled = noteDraft != null || notesOpen) {
        if (noteDraft != null) cancelNote() else closeNotes()
    }

    if (picker) {
        ComparePicker(env, repo, loc, path, rev) { picker = false }
    }
    // الضغط المطوّل على رابط في هذا التبويب: قائمته بدل فتحه في تبويب جديد
    val linkMenu by vm.linkMenu.collectAsStateWithLifecycle()
    linkMenu?.takeIf { it.tabId == env.tab.id }?.let { m -> LinkMenuSheet(env, m, CompareSide.of(loc)) }
    if (versionsOpen) {
        LocalVersionsDialog(
            name = baseName(path),
            versions = versions.first,
            currentAt = versions.second,
            shown = localVersion,
            onDismiss = { versionsOpen = false },
            onOpen = { n -> versionsOpen = false; vm.navigate(Location.File(repo.id, path, n?.let(LocalFiles::versionRev), local = true)) },
            onCompare = { newer, older ->
                versionsOpen = false
                FileCompare.diff(
                    CompareSide(repo.id, path, newer?.let(LocalFiles::versionRev), local = true),
                    CompareSide(repo.id, path, LocalFiles.versionRev(older), local = true),
                    repo.branch,
                )?.let(vm::navigate)
            },
            onAdd = { versionsOpen = false; pickVersion.launch(arrayOf("*/*")) },
        )
    }
    if (deleteLocal) {
        DeleteLocalDialog(baseName(path), onDismiss = { deleteLocal = false }) {
            deleteLocal = false
            vm.deleteLocalFile(repo.id, path)
        }
    }
}

/**
 * قائمة الضغط المطوّل على صف في شجرة الملفات. ملف: فتحه في تبويب جديد، أو مقارنة الملف المفتوح
 * ([current]) به، أو نسخ مساره. مجلد: فتحه في شاشة الملفات، أو نسخ مساره. [done] يغلق القائمة.
 */
@Composable
private fun TreeMenuItems(
    env: ScreenEnv,
    repoId: String,
    r: TreeRow,
    rev: String?,
    current: CompareSide?,
    openPath: String,
    openLocal: Boolean,
    target: (TreeFile) -> Location.File,
    done: () -> Unit,
) {
    val vm = env.vm
    when (r) {
        is TreeFile -> {
            val to = target(r)
            val other = CompareSide.of(to)
            val same = r.path == openPath && r.local == openLocal
            DropdownMenuItem(text = { Text(stringResource(R.string.open_in_new_tab)) }, onClick = { done(); vm.navigate(to, newTab = true, background = true) })
            if (current != null && other != null && !same) {
                DropdownMenuItem(text = { Text(stringResource(R.string.compare_open_with_link)) }, onClick = { done(); vm.compareFiles(current, other) })
            }
        }
        is TreeFolder -> DropdownMenuItem(text = { Text(stringResource(R.string.open_folder)) }, onClick = { done(); vm.navigate(Location.Dir(repoId, r.path, rev)) })
    }
    DropdownMenuItem(text = { Text(stringResource(R.string.copy_path)) }, onClick = { done(); vm.copyPath(repoId, r.path) })
}

/**
 * خيارات التصدير وطريقته: شكل المقارنة ([layout]: «inline» أو «split»، null لغير المقارنات)، وتضمين
 * تفاصيل المستودع؛ ثم مشاركة الصفحة أو حفظها في ملف على الجهاز.
 */
@Composable
private fun ExportDialog(
    layout: String?,
    onLayout: (String) -> Unit,
    details: Boolean,
    onDetails: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.export_note))
                if (layout != null) {
                    Text(stringResource(R.string.diff_layout), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                    for ((value, label) in listOf("inline" to R.string.diff_layout_inline, "under" to R.string.diff_layout_under, "split" to R.string.diff_layout_split)) {
                        Row(
                            Modifier.fillMaxWidth().clickable { onLayout(value) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = layout == value, onClick = { onLayout(value) })
                            Text(stringResource(label))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clickable { onDetails(!details) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = details, onCheckedChange = onDetails)
                    Text(stringResource(R.string.export_details), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onShare) { Text(stringResource(R.string.export_share)) } },
        dismissButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.export_save)) } },
    )
}

/** موضع ملف من جهة في مقارنة ملفين: المحلي بعلامته، ورأس الفرع بلا نسخة (فيتبع التحديث). */
private fun sideFile(repoId: String, path: String, rev: String?, branch: String): Location.File = when {
    LocalFiles.isLocalRev(rev) -> Location.File(repoId, path, rev.takeIf { it != LocalFiles.REV }, local = true)
    rev == branch -> Location.File(repoId, path)
    else -> Location.File(repoId, path, rev)
}

/**
 * قائمة الضغط المطوّل على رابط في العارض. رابط في المستودع: فتحه، أو في تبويب جديد، أو مقارنة الملف
 * المفتوح ([current]) به، أو نسخ مساره. ورابط خارجي: فتحه في المتصفح، أو نسخه، أو مشاركته.
 */
@Composable
private fun LinkMenuSheet(env: ScreenEnv, m: LinkMenu, current: CompareSide?) {
    val vm = env.vm
    val context = LocalContext.current
    val l = m.location
    val title = m.url ?: when (l) {
        is Location.File -> l.path
        is Location.Dir -> l.path.ifEmpty { "/" }
        else -> ""
    }
    fun item(text: String, action: () -> Unit): @Composable () -> Unit = {
        ListItem(headlineContent = { Text(text) }, modifier = Modifier.clickable { vm.closeLinkMenu(); action() })
    }
    ModalBottomSheet(onDismissRequest = vm::closeLinkMenu) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            val items = ArrayList<@Composable () -> Unit>()
            if (l != null) {
                items += item(stringResource(R.string.open)) { vm.navigate(l) }
                items += item(stringResource(R.string.open_in_new_tab)) { vm.navigate(l, newTab = true, background = true) }
                val other = CompareSide.of(l)
                if (current != null && other != null) items += item(stringResource(R.string.compare_open_with_link)) { vm.compareFiles(current, other) }
                if (m.url == null) items += item(stringResource(R.string.copy_path)) {
                    vm.copyPath(l.repoId, when (l) { is Location.File -> l.path; is Location.Dir -> l.path; else -> title })
                }
            }
            m.url?.let { url ->
                items += item(stringResource(R.string.open_in_browser)) { vm.openUrl(url) }
                items += item(stringResource(R.string.copy_link)) { vm.copyToClipboard(url) }
                items += item(stringResource(R.string.share_link)) { share(context, url) }
            }
            items.forEach { it() }
        }
    }
}

/**
 * شريط تحت عنوان الملف المحلي: أنه أُضيف باليد خارج git فلا تعليق عليه، وزرّا نسخه (P4.50): «النسخ» بعددها،
 * و«إضافة نسخة جديدة».
 */
@Composable
private fun LocalFileBar(versions: Int, onVersions: () -> Unit, onAdd: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LocalBadge()
                Text(
                    "  " + stringResource(R.string.local_file_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (versions > 0) TextButton(onClick = onVersions) { Text(stringResource(R.string.local_versions) + " ($versions)") }
                TextButton(onClick = onAdd) { Text(stringResource(R.string.local_version_add)) }
            }
        }
    }
}

/**
 * نسخ ملف محلي (P4.50): الحالية ثم السابقة من الأحدث، لكلٍّ تاريخها وحجمها. كل سابقة تُفتح وحدها، أو تُقارن
 * بالحالية أو بالتي بعدها. [shown] النسخة المعروضة الآن (null: الحالية). [onCompare] (الأحدث، الأقدم):
 * الأحدث null للحالية.
 */
@Composable
internal fun LocalVersionsDialog(
    name: String,
    versions: List<LocalVersion>,
    currentAt: Long,
    shown: Int?,
    onDismiss: () -> Unit,
    onOpen: (Int?) -> Unit,
    onCompare: (Int?, Int) -> Unit,
    onAdd: () -> Unit,
) {
    val current = (versions.lastOrNull()?.n ?: 0) + 1
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.local_versions_title, name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                @Composable
                fun Head(text: String, sub: String, mine: Boolean) {
                    Text(text, style = MaterialTheme.typography.titleSmall, color = if (mine) MaterialTheme.colorScheme.primary else Color.Unspecified, modifier = Modifier.padding(top = 8.dp))
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Head(stringResource(R.string.local_version_current, current), relativeTime(currentAt), shown == null)
                if (shown != null) TextButton(onClick = { onOpen(null) }) { Text(stringResource(R.string.local_version_open)) }
                if (versions.isEmpty()) {
                    Text(stringResource(R.string.local_versions_none), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                versions.asReversed().forEach { v ->
                    HorizontalDivider(Modifier.padding(top = 8.dp))
                    Head(stringResource(R.string.local_version_n, v.n), joinParts(relativeTime(v.at), android.text.format.Formatter.formatShortFileSize(LocalContext.current, v.size)), shown == v.n)
                    Row {
                        TextButton(onClick = { onCompare(null, v.n) }) { Text(stringResource(R.string.local_version_with_current)) }
                        val next = versions.firstOrNull { it.n > v.n }?.n
                        if (next != null) TextButton(onClick = { onCompare(next, v.n) }) { Text(stringResource(R.string.local_version_with_next)) }
                        if (shown != v.n) TextButton(onClick = { onOpen(v.n) }) { Text(stringResource(R.string.local_version_open)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAdd) { Text(stringResource(R.string.local_version_add)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** تأكيد حذف ملف محلي: لا نسخة له في git فلا يعود. */
@Composable
fun DeleteLocalDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_local_file)) },
        text = { Text(stringResource(R.string.delete_local_confirm, name)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** إحصاءات المقارنة: مضاف / معدّل / محذوف. */
@Composable
internal fun DiffInfoBar(stats: io.github.ehabshweiki.repolens.web.DiffStats?, loading: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            stats == null -> if (!loading) Text("—")
            stats.total == 0 -> Text(stringResource(R.string.no_changes), style = MaterialTheme.typography.labelLarge)
            else -> {
                StatChip("+${stats.added} ${stringResource(R.string.added)}", AddedColor)
                StatChip("~${stats.modified} ${stringResource(R.string.modified)}", ModifiedColor)
                StatChip("−${stats.removed} ${stringResource(R.string.removed)}", RemovedColor)
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun StatChip(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** اختيار الجهة الأخرى للمقارنة: آخر قراءة، فرع آخر، أو أي commit من سجلّ الملف. */
@Composable
private fun ComparePicker(env: ScreenEnv, repo: RepoEntry, loc: Location, path: String, rev: String?, onDismiss: () -> Unit) {
    val vm = env.vm
    val context = LocalContext.current
    data class Options(val branches: List<String>, val history: List<FileCommit>)
    val options by produceState<Options?>(null, repo.id, path, rev) {
        value = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext Options(emptyList(), emptyList())
            Options(git.branches().filter { it != repo.branch || rev != null }, git.fileHistory(rev ?: repo.branch, path, 200))
        }
    }
    val mark = env.state.readMarks[AppState.fileKey(repo.id, path)]

    fun choose(baseRev: String, basePath: String, label: String) {
        onDismiss()
        val target = Location.Diff(repo.id, path, rev, baseRev = baseRev, basePath = basePath, baseLabel = label)
        if (loc is Location.Diff) vm.replace(target.copy(asText = loc.asText)) else vm.navigate(target)
    }

    // ارتفاع ثابت منذ البداية: الورقة لا تعيد حساب موضعها حين يكبر محتواها بعد التحميل
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
      Column(Modifier.fillMaxHeight(0.85f)) {
        Text(stringResource(R.string.compare_with), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
        // ملف آخر في المستودع: تُفتح شجرة مجلد هذا الملف، ولمسة ملف فيها تفتح المقارنة
        CompareSide.of(loc)?.let { side ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.compare_with_file)) },
                leadingContent = { Icon(Icons.Outlined.FileOpen, null) },
                modifier = Modifier.clickable { onDismiss(); vm.startComparePick(side, browse = true) },
            )
        }
        val o = options
        if (o == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
            return@Column
        }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            if (mark != null) {
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.last_read)) },
                        supportingContent = { Text(joinParts(relativeTime(mark.at), shortSha(mark.commit))) },
                        modifier = Modifier.clickable { choose(mark.commit, path, context.getString(R.string.last_read)) },
                    )
                }
            }
            if (o.branches.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.branches)) }
                items(o.branches) { b ->
                    ListItem(headlineContent = { Text(b) }, modifier = Modifier.clickable { choose(b, path, b) })
                }
            }
            item { SectionHeader(stringResource(R.string.file_history)) }
            items(o.history) { fc ->
                CommitRow(fc) { choose(fc.commit.id, fc.path, shortSha(fc.commit.id) + " " + fc.commit.shortMessage.take(40)) }
            }
        }
      }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun CommitRow(
    fc: FileCommit,
    /** أعداد هذا الـ commit وحده. */
    own: Pair<Int, Int>? = null,
    /** الأعداد التراكمية بينه وبين مرجع (يسبقها Σ). */
    cumulative: Pair<Int, Int>? = null,
    /** وسم المرجع تحت أعداده («الحالية» أو «المرجع»)، والسطر مظلَّل به (P4.39). */
    tag: String? = null,
    /** رقمه تراكمياً على الفرع. */
    number: Int? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = fc.commit
    ListItem(
        headlineContent = { Text(c.shortMessage, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            // السطور المضافة والمحذوفة في أسفل الرسالة بجوار رقم الـ commit، وتحتها التراكمية بسطر ثانٍ
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        joinParts(c.authorName, relativeTime(c.time * 1000), c.shortId + (number?.let { " #$it" } ?: "")),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (own != null) LineCounts(own.first, own.second, Modifier.padding(start = 8.dp))
                }
                if (cumulative != null || tag != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        if (tag != null) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (cumulative != null) LineCounts(cumulative.first, cumulative.second, Modifier.padding(start = 8.dp), prefix = "Σ")
                    }
                }
            }
        },
        colors = when {
            selected -> ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            tag != null -> ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            else -> ListItemDefaults.colors()
        },
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
    )
}

fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("path", text))
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}

/** صفحات قائمة ⋮ للملف: الرئيسية، وشكل المقارنة، والملاحظات المعروضة (P4.34). */
private enum class MenuPage { MAIN, LAYOUT, NOTES, DIRECTION }

private val DIRECTION_LABELS = listOf(TextDirection.AUTO to R.string.dir_auto, TextDirection.RTL to R.string.dir_rtl, TextDirection.LTR to R.string.dir_ltr)

/**
 * عنصر في قائمة ⋮ للملف: رمزه في أقصى يسار السطر بأي لغة (P4.34، P4.37)؛ في الواجهة العربية هو
 * آخر السطر، وفي الإنجليزية أوله.
 */
@Composable
private fun FileMenuItem(text: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    val left: @Composable () -> Unit = { Icon(icon, null) }
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        DropdownMenuItem(text = { Text(text) }, trailingIcon = left, enabled = enabled, onClick = onClick)
    } else {
        DropdownMenuItem(text = { Text(text) }, leadingIcon = left, enabled = enabled, onClick = onClick)
    }
}

/**
 * عنصر يفتح صفحة فرعية من القائمة: عنوانه وتحته القيمة المختارة، ورمزه في أقصى اليسار كما في
 * [FileMenuItem]، وسهم الدخول بجانبه في العربية أو في آخر السطر في الإنجليزية.
 */
@Composable
private fun SubMenuItem(title: String, value: String, icon: ImageVector, onClick: () -> Unit) {
    val text: @Composable () -> Unit = {
        Column {
            Text(title)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val enter: @Composable () -> Unit = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp)) }
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        DropdownMenuItem(
            text = text,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    enter()
                    Icon(icon, null)
                }
            },
            onClick = onClick,
        )
    } else {
        DropdownMenuItem(text = text, leadingIcon = { Icon(icon, null) }, trailingIcon = enter, onClick = onClick)
    }
}

/** رأس الصفحة الفرعية: الرجوع إلى القائمة الرئيسية، وعنوانها. */
@Composable
private fun SubMenuHeader(title: String, onBack: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title, style = MaterialTheme.typography.titleSmall) },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) },
        onClick = onBack,
    )
    HorizontalDivider()
}

/** أسماء قصيرة للملاحظات المعروضة، تحت عنوانها في القائمة. */
private val NOTE_FILTERS_SHORT_LABELS = mapOf(
    NoteFilter.CURRENT to R.string.notes_current_short,
    NoteFilter.PREVIOUS to R.string.notes_previous_short,
    NoteFilter.BOTH to R.string.notes_both,
)
