package io.github.ehabshweiki.repolens.desktop

import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.ehabshweiki.repolens.core.UrlConnectionTransport
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import io.github.ehabshweiki.repolens.core.FileKinds
import io.github.ehabshweiki.repolens.core.EntryKind
import io.github.ehabshweiki.repolens.core.CommentMarks
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.FileFilterMode
import io.github.ehabshweiki.repolens.core.HistoryCounts
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.SentIndex
import io.github.ehabshweiki.repolens.core.NoteSelection
import io.github.ehabshweiki.repolens.core.ThemeMode
import io.github.ehabshweiki.repolens.core.ColorTheme
import io.github.ehabshweiki.repolens.core.DesignTokens
import io.github.ehabshweiki.repolens.core.UpdateRecord
import kotlinx.coroutines.channels.Channel
import java.io.File
import io.github.ehabshweiki.repolens.core.OpenedFiles
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.system.exitProcess

const val APP_TITLE = "RepoLens RTL Classic"

fun main(args: Array<String>) {
    val base = DesktopDirs.current()
    // أسطر التشغيل إلى ملف أيضاً إن طُلب: البرنامج المثبَّت في ويندوز بلا طرفية (فحص CI)
    Smoke.teeTo(System.getenv(Smoke.LOG))
    val smoke = args.firstOrNull() == "--smoke"
    try {
        // HttpURLConnection في JVM لا يعرف PATCH، وبه يُعدَّل gist الملاحظات (P4.52). قبل الفحص الآلي كي يمرّ به
        // هو أيضاً: غيابه عن بيئة المثبّت أسقط 0.3.5 عند التشغيل والفحص ناجح
        UrlConnectionTransport.fallback = JdkTransport()
        // بيانات 0.3.3 في مجلدها القديم تنتقل إلى الجديد قبل أن يُقرأ شيء (P4.44)
        DesktopDirs.adoptLegacy(DesktopDirs.legacyDir(System.getProperty("os.name"), System.getenv(), System.getProperty("user.home")), base)
        if (smoke) exitProcess(Smoke.run(args.drop(1), base))
        start(args, base)
    } catch (e: Throwable) {
        if (smoke) {
            println("SMOKE startup failed: $e")
            e.printStackTrace(System.out)
            exitProcess(1)
        }
        // لا رسالة المشغّل الفارغة «Failed to launch JVM»: الخطأ في ملف ونافذة (StartupFailure)
        StartupFailure.report(base, e)
    }
}

private fun start(args: Array<String>, base: File) {
    // ملفات فُتح بها التطبيق (النقر المزدوج على .md، أو «فتح باستخدام»، P4.51): إن كانت نسخة تعمل أخذتها هي
    // وأظهرت نافذتها، فلا يبدأ Chromium ثانٍ
    val files = args.filter { !it.startsWith("--") }.map { File(it).absoluteFile }.filter { it.isFile }
    if (SingleInstance.forward(base, files.map { it.path })) exitProcess(0)
    // تشغيل نجح يمحو خطأ تشغيل سابق
    StartupFailure.file(base).delete()
    val incoming = Channel<List<File>>(Channel.UNLIMITED)
    if (files.isNotEmpty()) incoming.trySend(files)
    val listening = SingleInstance.listen(base) { paths -> incoming.trySend(paths.map(::File).filter { it.isFile }) }
    // Chromium قبل أول نافذة: في لينكس يبدأ قبل AWT، وفي أول تشغيل تُفكّ ملفاته
    val cef = Chromium.init(base) { state, percent -> println("Chromium: $state ${if (percent >= 0) "${percent.toInt()}%" else ""}") }
    application {
        val model = remember { DesktopModel(base) }
        val viewer = remember { ChromiumViewer(cef, model) }
        val scope = rememberCoroutineScope()
        val icon = rememberAppIcon()
        var visible by remember { mutableStateOf(true) }
        var bringFront by remember { mutableStateOf(0) }
        // أُخبر بالبقاء في منطقة الإشعارات مرة في كل تشغيل
        var toldTray by remember { mutableStateOf(false) }
        val background = model.state.settings.background
        // التحديث في الخلفية: إغلاق النافذة يُبقي التطبيق في منطقة الإشعارات ليفحص في موعده
        val inTray = background.enabled && isTraySupported
        val quit = {
            listening?.close()
            viewer.close()
            Chromium.dispose()
            exitApplication()
        }
        val show = {
            visible = true
            scope.launch { model.background.openNotice() }
        }
        // إشعار التطبيق: نافذته الصغيرة فوق منطقة الإشعارات، بلغة الواجهة واتجاهها (P5.10)
        var notice by remember { mutableStateOf<AppNotice?>(null) }
        val darkNow = darkFor(model.state.settings.theme)
        notice?.let { n -> NoticeWindow(n, darkNow) { if (notice === n) notice = null } }
        if (inTray || !visible) {
            AppTray(
                icon = icon,
                tooltip = APP_TITLE,
                items = listOf(
                    TrayItem(tr("فتح النافذة", "Open window")) { visible = true },
                    TrayItem(tr("التحديث الآن", "Update now"), enabled = !model.background.checking) {
                        scope.launch { model.background.check(force = true)?.let { notice = AppNotice(DesktopBackground.title(it), DesktopBackground.text(it)) { show() } } }
                    },
                    TrayItem(tr("خروج", "Quit"), separatorBefore = true) { quit() },
                ),
                // نقرة مزدوجة على الأيقونة: النافذة، وما تغيّر
                onAction = { show() },
            )
        }
        // الفحص في موعده ما دام التطبيق يعمل؛ يبدأ من جديد إذا تغيّر الإعداد
        LaunchedEffect(background) {
            model.background.run(background) { n ->
                if (inTray) notice = AppNotice(DesktopBackground.title(n), DesktopBackground.text(n)) { show() }
                model.say(DesktopBackground.title(n), tr("عرض", "View")) { scope.launch { model.background.openNotice() } }
            }
        }
        // مزامنة الملاحظات عند الفتح إن فُعّلت (P4.52)
        LaunchedEffect(Unit) { model.notesSync.start() }
        // ملف وصل من نسخة ثانية أو من سطر الأوامر: النافذة أمام غيرها، والملف فيها
        LaunchedEffect(Unit) {
            for (batch in incoming) {
                visible = true
                bringFront++
                if (batch.isNotEmpty()) model.openExternal(batch)
            }
        }
        val windowState = rememberWindowState(
            size = DpSize((model.layout.windowWidth ?: DesktopLayout.WINDOW_WIDTH).dp, (model.layout.windowHeight ?: DesktopLayout.WINDOW_HEIGHT).dp),
            placement = if (model.layout.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
        )
        Window(
            onCloseRequest = {
                if (inTray) {
                    visible = false
                    if (!toldTray) {
                        toldTray = true
                        notice = AppNotice(APP_TITLE, tr("باقٍ في منطقة الإشعارات ليفحص المستودعات في موعدها. «خروج» من قائمة أيقونته يغلقه.", "Still running in the notification area to check repositories on schedule. Choose “Quit” from its icon menu to close it.")) { visible = true }
                    }
                } else {
                    quit()
                }
            },
            visible = visible,
            title = APP_TITLE,
            icon = icon,
            state = windowState,
        ) {
            // حجم النافذة وهل هي مكبَّرة: يُحفظ بعد أن يستقرّ، فتعود به في التشغيل التالي
            LaunchedEffect(windowState) {
                snapshotFlow { windowState.size to windowState.placement }.collectLatest { (size, placement) ->
                    delay(600)
                    model.keepWindow(size.width.value, size.height.value, placement != WindowPlacement.Floating)
                }
            }
            // النافذة تعود من منطقة الإشعارات أمام غيرها
            LaunchedEffect(visible, bringFront) {
                if (visible) {
                    if (window.extendedState and java.awt.Frame.ICONIFIED != 0) window.extendedState = window.extendedState and java.awt.Frame.ICONIFIED.inv()
                    window.toFront()
                    window.requestFocus()
                }
            }
            // أول رسم للنافذة: التشغيل تمّ (يقرؤه فحص CI للبرنامج المثبَّت)
            LaunchedEffect(Unit) { println("STARTED window shown") }
            DesktopApp(model, viewer)
        }
    }
    exitProcess(0)
}

/** ملفات من الجهاز في ما يُسحب ([peek]: يكفي أن فيه ملفات، قبل الإفلات). */
private fun droppedFiles(t: java.awt.datatransfer.Transferable, peek: Boolean = false, folders: Boolean = false): List<File> {
    if (!t.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor)) return emptyList()
    if (peek) return listOf(File("."))
    val list = runCatching { t.getTransferData(java.awt.datatransfer.DataFlavor.javaFileListFlavor) as? List<*> }.getOrNull().orEmpty()
    return list.filterIsInstance<File>().filter { it.isFile || (folders && it.isDirectory) }
}

/** هل الواجهة داكنة: من الإعداد، أو من النظام إن تُرك له. */
@Composable
fun darkFor(theme: ThemeMode): Boolean {
    val system = isSystemInDarkTheme()
    return when (theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> system
    }
}

@Composable
fun DesktopTheme(dark: Boolean, colors: ColorTheme = ColorTheme.BLUE, content: @Composable () -> Unit) {
    // ألوان اللوحة المختارة كما في أندرويد (P4.57)، لا ألوان Material الافتراضية الباهتة
    MaterialTheme(colorScheme = DesignTokens.palette(colors).roles(dark).colorScheme(dark), typography = ContentDirectionTypography) {
        // الواجهة بالعربية من اليمين إلى اليسار، وبالإنجليزية من اليسار إلى اليمين
        CompositionLocalProvider(LocalLayoutDirection provides if (Lang.english) LayoutDirection.Ltr else LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopApp(model: DesktopModel, viewer: ChromiumViewer) {
    val scope = rememberCoroutineScope()
    val dark = darkFor(model.state.settings.theme)
    // صفحة العارض تُقدَّم بخلفية اللوحة من أولها (P4.57)
    SideEffect { viewer.palette = DesignTokens.palette(model.state.settings.colorTheme).theme.id }
    // الموضع المعروض (ملف أو مقارنة) يُبنى طلبه خارج خيط الواجهة (قراءة من git) ثم يُعرض
    var settingsOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var accountOpen by remember { mutableStateOf(false) }
    var helpOpen by remember { mutableStateOf(false) }
    val focus = remember { AppFocus() }
    // صفحة Issue أو Pull Request: تُقرأ من GitHub عند فتحها، وتُرسم من جديد كلما قُرئت
    val issue = model.location as? Location.Issue
    val issueView = issue?.let { model.github.view(it) }
    var replying by remember(issue) { mutableStateOf(false) }
    LaunchedEffect(issue) { issue?.let { model.github.loadItem(it.repoId, it.number) } }
    LaunchedEffect(model.location, model.revision, model.state.settings, dark, issueView?.readAt, issueView?.error) {
        val loc = model.location ?: return@LaunchedEffect
        // ملف فُتح من خارج التطبيق أو مقارنة بين نسختين منه (P4.51): بلا مستودع
        if (OpenedFiles.isOpened(loc.repoId)) {
            val scrollY = model.tab?.current?.scrollY ?: 0
            val spec = withContext(Dispatchers.IO) { DesktopRequests.opened(model.state, loc, scrollY, dark, model.localFiles(OpenedFiles.REPO)) }
            if (spec == null) {
                viewer.ui.error = tr("الملف غير موجود.", "The file doesn't exist.")
                viewer.placeholder(viewer.ui.error.orEmpty(), dark, DesignTokens.palette(model.state.settings.colorTheme).theme.id)
            } else {
                viewer.show(spec.key, spec.json)
                model.shown(spec)
            }
            return@LaunchedEffect
        }
        // المستودع مستودع الموضع المعروض: قد يكون تبويباً لمستودع غير المختار في القائمة
        val entry = model.state.repo(loc.repoId) ?: return@LaunchedEffect
        val repo = model.repoForId(entry.id) ?: return@LaunchedEffect
        val scrollY = model.tab?.current?.scrollY ?: 0
        val spec = withContext(Dispatchers.IO) {
            if (loc is Location.Issue) {
                val view = model.github.view(loc)
                val text = view?.let { DesktopGitHub.page(it, entry) } ?: DesktopGitHub.waiting(loc, view?.error)
                DesktopRequests.document(model.state, entry, repo, "#${loc.number}", text, (view?.readAt ?: 0).toString(), scrollY, dark)
            } else {
                DesktopRequests.build(model.state, entry, repo, loc, scrollY, dark, model.localFiles(entry.id))
            }
        }
        if (spec == null) {
            viewer.ui.error = tr("الملف غير موجود في هذه النسخة.", "This file doesn't exist in this version.")
            viewer.placeholder(viewer.ui.error.orEmpty(), dark, DesignTokens.palette(model.state.settings.colorTheme).theme.id)
            return@LaunchedEffect
        }
        viewer.show(spec.key, spec.json)
        model.shown(spec)
    }
    // لا ملف معروض: الإرشاد في صفحة العارض نفسها، بخلفية السمة (نصّ يُرسم تحت العارض لا يظهر على ويندوز)
    val empty = model.location == null
    val noRepos = model.state.repos.isEmpty()
    LaunchedEffect(empty, noRepos, dark, Lang.english) {
        viewer.dark = dark
        if (empty) viewer.placeholder(if (noRepos) tr("أضف مستودعاً برابطه في الأعلى، ثم اختر ملفاً.", "Add a repository by its link above, then choose a file.") else tr("اختر ملفاً من القائمة.", "Choose a file from the list."), dark, DesignTokens.palette(model.state.settings.colorTheme).theme.id)
    }
    // سطر من البحث في النص يُفتح والبحث فيه جارٍ: شريط البحث يظهر بالاستعلام نفسه
    LaunchedEffect(model.location) {
        (model.location as? Location.File)?.find?.takeIf { it.isNotBlank() }?.let {
            viewer.ui.findQuery = it
            viewer.ui.findOpen = true
        }
    }
    LaunchedEffect(viewer.ui.findOpen) { if (!viewer.ui.findOpen) viewer.findClear() }
    // ───── الملاحظات السريعة: تُرسم على عباراتها بعد كل رسم، وكلما تغيّرت أو تغيّر ما يُرسم منها ─────
    val fileNotes = model.fileNotes
    val noteFilter = model.state.settings.noteFilter
    // «ملاحظات هذا الملف»: كلها في اللوحة، لا ملاحظات ما نُقر فقط
    var allNotesOpen by remember(model.location) { mutableStateOf(false) }
    LaunchedEffect(viewer.ui.renderCount, fileNotes, noteFilter, model.notable) {
        if (viewer.ui.loading || !model.notable) return@LaunchedEffect
        val list = withContext(Dispatchers.IO) { model.placeNotes(fileNotes) } ?: return@LaunchedEffect
        viewer.setNotes(list, noteFilter.name.lowercase())
    }
    fun closeNotes() {
        viewer.ui.tappedNotes = emptyList()
        allNotesOpen = false
        viewer.focusNotes(emptyList())
    }
    // ───── التعليقات: علاماتها على المعروض بعد كل رسم، ولوحتها بجانب العارض ─────
    val cu = remember(model.location) { CommentUi() }
    val cm = model.comments
    val commentRepo = model.location?.repoId
    val commentPath = model.shownPath
    val fileRemote = cm.remote[commentRepo].orEmpty().filter { it.path == commentPath }
    val fileComments = if (commentRepo == null || commentPath == null) emptyList() else CommentMarks.own(cm.all, fileRemote, commentRepo, commentPath)
    // ما انتظر الإرسال من تشغيل سابق يُرسل
    LaunchedEffect(Unit) { cm.resume() }
    // الخروج من وضع التعليق بأي طريق ينهي إضافة العنصر
    LaunchedEffect(viewer.ui.commentMode) { if (!viewer.ui.commentMode) cu.addingTo = null }
    // تعليقات الـ commit المعروض تُقرأ من GitHub مرة (بصمت إن لم يكن اتصال)
    LaunchedEffect(model.shownCommit, model.gitHubAccountOf(commentRepo?.let { model.state.repo(it) })?.id, model.notable) {
        val c = model.shownCommit ?: return@LaunchedEffect
        if (model.notable && commentRepo != null) cm.readCommit(commentRepo, c)
    }
    LaunchedEffect(viewer.ui.renderCount, fileComments, fileRemote, model.notable) {
        val repoId = commentRepo ?: return@LaunchedEffect
        val path = commentPath ?: return@LaunchedEffect
        val commit = model.shownCommit ?: return@LaunchedEffect
        if (viewer.ui.loading || !model.notable) return@LaunchedEffect
        val sentIndex = SentIndex(cm.all.filter { it.repoId == repoId })
        val (placedRemote, placed, placedParts) = withContext(Dispatchers.IO) {
            // كل عنصر إضافي علامة مستقلة تُتبَّع كما يُتبَّع التعليق، ونقرها يفتح التعليق نفسه
            val parts = CommentMarks.parts(fileComments)
            Triple(cm.placeRemote(repoId, path, commit), cm.place(repoId, path, commit, fileComments), cm.place(repoId, path, commit, parts))
        }
        cu.remoteMarks = placedRemote
        cu.marks = placed
        cu.outdated = (fileComments.size - placed.size) + (fileRemote.map { it.thread }.toSet().size - placedRemote.size)
        viewer.setComments(CommentMarks.viewerList(placedRemote, placed + placedParts, sentIndex))
    }
    val commentOpen = model.location != null && (viewer.ui.commentMode || cu.editing != null || cu.replying != null || viewer.ui.tappedComments.isNotEmpty())
    // ملاحظة جديدة على العبارة المحدَّدة: تبقى مظلَّلة في العارض حتى تُحفظ أو تُلغى
    fun startNote() {
        val sel = viewer.ui.noteSelection ?: return
        val key = model.startNote(sel) ?: return
        viewer.ui.tappedNotes = emptyList()
        allNotesOpen = false
        viewer.holdNoteSelection(key)
    }
    // Ctrl مع تحديد عبارة: تُضاف إلى الملاحظة التي تُكتب، كزرّ «إضافة العبارة»
    LaunchedEffect(viewer.ui.noteAdd) {
        val sel = viewer.ui.noteSelection ?: return@LaunchedEffect
        if (viewer.ui.noteAdd > 0 && model.noteDraft != null) model.addNotePhrase(sel)?.let(viewer::holdNoteSelection)
    }
    fun toggleComment() {
        val on = !viewer.ui.commentMode
        if (on) {
            // لوحة واحدة بجانب العارض: الكتابة تغلق ما نُقر من ملاحظات وتعليقات
            closeNotes()
            viewer.ui.tappedComments = emptyList()
            cu.editing = null
            cu.replying = null
        }
        viewer.setCommentMode(on)
    }
    /** اختصار من لوحة المفاتيح ([Shortcuts])؛ false إن لم يكن له عمل الآن، فيمضي المفتاح إلى غيره. */
    fun perform(s: Shortcut): Boolean {
        val loc = model.location
        when (s) {
            Shortcut.HELP -> helpOpen = true
            Shortcut.UPDATE -> model.startUpdate()
            Shortcut.FOCUS_LINK -> runCatching { focus.link.requestFocus() }
            Shortcut.SEARCH_NAMES, Shortcut.SEARCH_TEXT -> {
                if (model.selected == null) return false
                model.searchMode = if (s == Shortcut.SEARCH_TEXT) DesktopModel.SearchMode.TEXT else DesktopModel.SearchMode.NAMES
                // خانة البحث في قائمة الملفات: تُعرض إن كانت القائمة على غيرها
                model.github.pane = DesktopGitHub.Pane.FILES
                focus.searchAsked++
            }
            Shortcut.FIND -> if (loc != null) viewer.ui.findOpen = true else return false
            Shortcut.NEXT_CHANGE, Shortcut.PREV_CHANGE -> if (loc is Location.Diff) viewer.gotoChange(if (s == Shortcut.NEXT_CHANGE) 1 else -1) else return false
            Shortcut.BACK -> model.back()
            Shortcut.FORWARD -> model.forward()
            Shortcut.UP -> model.up()
            Shortcut.NEW_TAB -> loc?.let(model::openInNewTab) ?: return false
            Shortcut.CLOSE_TAB -> model.tab?.let { model.closeTab(it.id) } ?: return false
            Shortcut.NEXT_TAB -> model.stepTab(1)
            Shortcut.PREV_TAB -> model.stepTab(-1)
            Shortcut.HISTORY -> if (loc != null && issue == null && !(loc is Location.File && loc.local)) model.toggleHistory() else return false
            Shortcut.TREE -> if (model.selected != null) model.setTreeMode(!model.treeMode) else return false
            Shortcut.COMMENT -> if (model.notable) toggleComment() else return false
            Shortcut.NOTE -> if (model.notable && viewer.ui.noteSelection != null && model.noteDraft == null) startNote() else return false
            Shortcut.EXPORT -> if (model.canExport) exportOpen = true else return false
            Shortcut.GITHUB -> model.github.pageHere()?.let(model::browse) ?: return false
            Shortcut.SETTINGS -> settingsOpen = true
            Shortcut.ZOOM_IN -> model.updateSettings { it.copy(fontSize = (it.fontSize + 1).coerceAtMost(Shortcuts.FONT_MAX)) }
            Shortcut.ZOOM_OUT -> model.updateSettings { it.copy(fontSize = (it.fontSize - 1).coerceAtLeast(Shortcuts.FONT_MIN)) }
            Shortcut.ZOOM_RESET -> model.updateSettings { it.copy(fontSize = Shortcuts.FONT_DEFAULT) }
        }
        return true
    }
    // الاختصار والتركيز في العارض: يصل من معالج مفاتيح Chromium، ويُنفَّذ هنا كما لو ضُغط في الواجهة
    val latest = rememberUpdatedState(::perform)
    DisposableEffect(viewer) {
        viewer.onShortcut = { s -> latest.value(s) }
        onDispose { viewer.onShortcut = null }
    }
    // ملفات تُسحب من الجهاز إلى النافذة (P4.51): تُفتح فيها. وما يُفلت على العارض نفسه يبلّغ به Chromium
    val dropTarget = remember(model) {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val dropped = droppedFiles(event.awtTransferable, folders = true)
                if (dropped.isEmpty()) return false
                // مجلد يُفلت على النافذة يُستورد مستودعاً (P4.58)، والملفات تُفتح
                val (folders, files) = dropped.partition { it.isDirectory }
                folders.forEach { model.startImport(it) }
                if (files.isNotEmpty()) scope.launch { model.openExternal(files) }
                return true
            }
        }
    }
    DesktopTheme(dark, model.state.settings.colorTheme) { ThemedContextMenus {
        Column(Modifier.fillMaxSize().dragAndDropTarget(shouldStartDragAndDrop = { droppedFiles(it.awtTransferable, peek = true).isNotEmpty() }, target = dropTarget).onPointerEvent(PointerEventType.Release) { e ->
            // زرّا الفأرة الجانبيان (P5.10): رجوع وتقدّم في كل الواجهة، وفي العارض برسالة منه
            when (e.button) {
                PointerButton.Back -> model.back()
                PointerButton.Forward -> model.forward()
                else -> {}
            }
        }.onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val s = Shortcuts.of(e.key.nativeKeyCode, e.isCtrlPressed, e.isShiftPressed, e.isAltPressed) ?: return@onPreviewKeyEvent false
            perform(s)
        }) {
            TopBar(
                onAdd = { url, branch, shallow, accountId -> model.startAdd(url, branch, shallow, accountId) },
                accounts = model.state.accounts,
                busy = model.progress != null,
                focus = focus,
                onSettings = { settingsOpen = true },
            ) {
                OpenedFilesButton(model)
                AccountButton(model) { accountOpen = true }
            }
            model.details?.let { DetailsDialog(it, model::closeDetails) }
            if (settingsOpen) SettingsDialog(model.state.settings, model::updateSettings, onShortcuts = { settingsOpen = false; helpOpen = true }, notes = { NotesSyncSettings(model, onAccounts = { settingsOpen = false; accountOpen = true }) }) { settingsOpen = false }
            if (helpOpen) ShortcutsDialog { helpOpen = false }
            if (accountOpen) AccountDialog(model) { accountOpen = false }
            // مستودع يحتاج حساباً (خاص، أو تعليقات بلا حساب GitHub): يُختار له من الحسابات التي على خادمه
            model.accountFor?.let { id -> model.state.repo(id) }?.let { entry ->
                RepoAccountDialog(model, entry, onAddAccount = { accountOpen = true }) { model.accountFor = null }
            }
            model.shareFor?.let { id -> model.state.repo(id) }?.let { entry -> ShareRepoDialog(model, entry) { model.shareFor = null } }
            model.removeFor?.let { id -> model.state.repo(id) }?.let { entry -> RemoveRepoDialog(model, entry) { model.removeFor = null } }
            model.deleteLocalFor?.let { path ->
                AppAlertDialog(
                    onDismissRequest = { model.deleteLocalFor = null },
                    title = { Text(tr("حذف الملف المحلي", "Delete local file")) },
                    text = { Text(tr("يُحذف «${path.substringAfterLast('/')}» من هذا الجهاز. ليس في git، فلا يعود بتحديث.", "“${path.substringAfterLast('/')}” will be deleted from this device. It isn't in git, so an update won't bring it back.")) },
                    confirmButton = { TextButton(onClick = { model.deleteLocalFor = null; model.deleteLocal(path) }) { Text(tr("حذف", "Delete"), color = MaterialTheme.colorScheme.error) } },
                    dismissButton = { TextButton(onClick = { model.deleteLocalFor = null }) { Text(tr("إلغاء", "Cancel")) } },
                )
            }
            // إرسال ملفات محلية إلى المستودع على GitHub (P4.55)
            model.uploadAsk?.let { UploadDialog(model, it) }
            if (exportOpen) ExportDialog(model, viewer) { exportOpen = false }
            model.progress?.let {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(it, Modifier.weight(1f).padding(vertical = 4.dp), style = MaterialTheme.typography.bodySmall)
                    // الاستنساخ والتحديث يُلغيان (P5.8)
                    if (model.cancellable) TextButton(onClick = model::cancelOperation) { Text(tr("إلغاء", "Cancel")) }
                }
            }
            model.message?.let { msg ->
                // رسالة يُنقر عليها (حفظ صفحة): النقر عليها كالضغط على زرها
                val tapAction = model.messageAction?.takeIf { it.tap }
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer)
                        .then(
                            if (tapAction == null) Modifier
                            else Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { model.message = null; tapAction.run() },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(msg, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSecondaryContainer)
                    // زر الرسالة: «تراجع» بعد حذف، و«إرسال» بعد حفظ تعليق، وما شابه
                    model.messageAction?.let { a ->
                        TextButton(onClick = {
                            model.message = null
                            a.run()
                        }) { Text(a.label) }
                    }
                    IconButton(onClick = { model.message = null }) { Icon(Icons.Filled.Close, tr("إغلاق", "Close")) }
                }
            }
            HorizontalDivider()
            // لوحة واحدة بجانب العارض (آخر الصف): الرد، أو السجلّ، أو التعليق، أو الملاحظات
            val sidePanel = when {
                issue != null && replying -> Panel.REPLY
                model.showHistory && model.location != null && issue == null -> Panel.HISTORY
                commentOpen -> Panel.COMMENT
                model.location != null && (model.noteDraft != null || allNotesOpen || viewer.ui.tappedNotes.isNotEmpty()) -> Panel.NOTES
                else -> null
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
            // عرض كل لوحة كما سُحب حدّها، ويضيق إن ضاقت النافذة فيبقى للعارض ما يكفيه
            val layout = model.layout
            val (sidebarWidth, sideWidth) = DesktopLayout.fit(
                layout.width(Panel.SIDEBAR), Panel.SIDEBAR.min,
                sidePanel?.let(layout::width) ?: 0f, sidePanel?.min ?: 0f,
                maxWidth.value,
            )
            Row(Modifier.fillMaxSize()) {
                Sidebar(model, focus, onOpenAccount = { model.accountFor = model.selected?.id }, Modifier.width(sidebarWidth.dp).fillMaxHeight())
                PaneHandle(model, Panel.SIDEBAR)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    TabStrip(model)
                    if (issue != null) IssueBar(model, issue, replying) { replying = true }
                    else ViewerBar(
                        model,
                        viewer.ui.stats,
                        change = viewer.ui.changeIndex to viewer.ui.changeTotal,
                        onChange = viewer::gotoChange,
                        onExport = { exportOpen = true },
                        selection = viewer.ui.noteSelection,
                        onNote = ::startNote,
                        onAllNotes = {
                            viewer.ui.tappedNotes = emptyList()
                            viewer.ui.tappedComments = emptyList()
                            allNotesOpen = true
                        },
                        onNotesSync = {
                            showNotesSettingsTab()
                            settingsOpen = true
                        },
                        commentMode = viewer.ui.commentMode,
                        onComment = ::toggleComment,
                        shownDir = viewer.ui.dir,
                        dirFromFile = viewer.ui.dirSource == "frontmatter",
                    )
                    Banners(model)
                    if (viewer.ui.findOpen && model.location != null) {
                        FindBar(viewer, model.state.settings.searchOptions) { o -> model.updateSettings { it.copy(searchOptions = o) } }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        // قائمة أو نافذة حوار مفتوحة: صورة العارض مكانه، فتظهر فوقها (P5.10)
                        val frozen = rememberFrozenViewer(viewer.component, OpenPopups.count > 0)
                        // العارض مكوّن AWT من Chromium، يُضمَّن كما هو. Compose يمسح مكانه بعد رسم كل شيء، فمع الصورة
                        // يُزاح خارج النافذة بحجمه نفسه (لا يُعاد ترتيب الصفحة) ليظهر ما فوقه
                        SwingPanel(
                            factory = { viewer.component },
                            modifier = Modifier.fillMaxSize().then(if (frozen != null) Modifier.offset { OUT_OF_SIGHT } else Modifier),
                        )
                        frozen?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                        // النقر الأيمن على رابط في العارض: قائمة أفعاله عند موضع النقر
                        LinkMenuPopup(model)
                    }
                }
                if (sidePanel != null) {
                    PaneHandle(model, sidePanel)
                    val paneModifier = Modifier.width(sideWidth.dp).fillMaxHeight()
                    when (sidePanel) {
                        Panel.REPLY -> if (issue != null) ReplyPane(model, issue, onOpenAccount = { model.accountFor = issue.repoId }, onClose = { replying = false }, paneModifier)
                        Panel.HISTORY -> HistoryPane(model, paneModifier)
                        // لوحة التعليق: كتابة تعليق أو ردّ، أو ما على كتلة نُقرت شارتها
                        Panel.COMMENT -> CommentPane(model, viewer, cu, onOpenAccount = { model.accountFor = model.location?.repoId }, paneModifier)
                        // لوحة الملاحظات: تُكتب فيها ملاحظة، أو تُعرض ملاحظات ما نُقر في العارض أو الملف كله
                        Panel.NOTES -> NotesPane(model, viewer, allNotesOpen, onClose = ::closeNotes, paneModifier)
                        Panel.SIDEBAR -> {}
                    }
                }
            }
            }
        }
    } }
}

@Composable
private fun TopBar(
    onAdd: (url: String, branch: String?, shallow: Boolean, accountId: String?) -> Unit,
    accounts: List<HostAccount>,
    busy: Boolean,
    focus: AppFocus,
    onSettings: () -> Unit,
    account: @Composable () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(false) }
    val submit = {
        if (url.isNotBlank() && !busy) {
            val candidates = AccountBinding.candidates(accounts, normalizeRepoUrl(url.trim()))
            // أكثر من حساب على خادم الرابط: يُختار أحدها في نافذة الاستنساخ، لا يُختار عن المستخدم
            if (candidates.size > 1) {
                options = true
            } else {
                onAdd(url, null, false, candidates.singleOrNull()?.id)
                url = ""
            }
        }
    }
    if (options) CloneDialog(url, accounts, onClone = { u, branch, shallow, accountId -> onAdd(u, branch, shallow, accountId); url = "" }) { options = false }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(APP_TITLE, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            singleLine = true,
            placeholder = { Text(tr("رابط مستودع git، مثل https://github.com/owner/repo", "Git repository link, e.g. https://github.com/owner/repo")) },
            modifier = Modifier.width(460.dp).focusRequester(focus.link).onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) {
                    submit()
                    true
                } else {
                    false
                }
            },
        )
        Button(onClick = submit, enabled = !busy && url.isNotBlank()) { Text(tr("استنساخ", "Clone")) }
        // فرع واحد، أو استنساخ سطحي (P5.8)
        IconButton(onClick = { options = true }, enabled = !busy) { Icon(Icons.Filled.Tune, tr("خيارات الاستنساخ…", "Clone options…")) }
        account()
        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, tr("الإعدادات (Ctrl+,)", "Settings (Ctrl+,)")) }
    }
}

@Composable
private fun Sidebar(model: DesktopModel, focus: AppFocus, onOpenAccount: () -> Unit, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    Column(modifier) {
        // المستودعات بمجلداتها وترتيبها، و«تحديث الكل» (P5.8)
        RepoListPane(model, Modifier.fillMaxWidth().weight(0.35f))
        HorizontalDivider()
        val entry = model.selected
        if (entry != null) {
            // مستودع على GitHub: ملفاته، أو الـ Issues، أو الـ Pull Requests، أو ملفات Pull Request مفتوح
            PaneChips(model)
            when (model.github.paneFor(entry)) {
                DesktopGitHub.Pane.ISSUES, DesktopGitHub.Pane.PULLS -> {
                    ItemsPane(model, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.CHANGES -> {
                    PullFilesPane(model, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.COMMENTS -> {
                    CommentsPane(model, onOpenAccount, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.UPDATE -> {
                    UpdateFilesPane(model, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.LOG -> {
                    LogPane(model, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.COMMIT -> {
                    CommitFilesPane(model, Modifier.fillMaxWidth().weight(0.65f))
                    return@Column
                }
                DesktopGitHub.Pane.FILES -> {}
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = model::up, enabled = model.dir.isNotEmpty() && !model.treeMode) { Icon(Icons.Filled.ArrowUpward, tr("المجلد الأعلى (Alt+↑)", "Parent folder (Alt+↑)")) }
                val crumbs = listOf(entry.name).plus(model.dir.split('/').filter { it.isNotEmpty() }).joinToString(" / ")
                Text(
                    crumbs,
                    Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = directionOf(crumbs)),
                )
                // سجلّ المجلد المفتوح، أو المستودع كله في جذره (P5.7)
                IconButton(onClick = { scope.launch { model.commits.openLog(if (model.treeMode) "" else model.dir) } }) {
                    Icon(Icons.Filled.History, if (model.dir.isEmpty() || model.treeMode) tr("سجلّ المستودع", "Repository history") else tr("سجلّ هذا المجلد", "Folder history"))
                }
                // تصفية الملفات في القائمة والشجرة والبحث، كأندرويد (P5.12)
                FileFilterButton(model)
                IconButton(onClick = { model.setTreeMode(!model.treeMode) }) {
                    Icon(if (model.treeMode) Icons.AutoMirrored.Filled.List else Icons.Filled.AccountTree, if (model.treeMode) tr("قائمة المجلد (Ctrl+Shift+E)", "Folder list (Ctrl+Shift+E)") else tr("شجرة الملفات (Ctrl+Shift+E)", "File tree (Ctrl+Shift+E)"))
                }
                IconButton(onClick = { chooseLocalFiles().takeIf { it.isNotEmpty() }?.let { scope.launch { model.addLocal(it) } } }) {
                    Icon(Icons.AutoMirrored.Filled.NoteAdd, tr("إضافة ملفات محلية… (خارج git، إلى المجلد المفتوح)", "Add local files… (outside git, to the open folder)"))
                }
                // الملفات المحلية إلى المستودع على GitHub: ما تحت المجلد المفتوح مختار أولاً (P4.55)
                if (model.canUpload(entry.id)) {
                    IconButton(onClick = {
                        val all = model.localPaths(entry.id)
                        val here = all.filter { model.dir.isEmpty() || it.startsWith(model.dir + "/") }
                        if (all.isEmpty()) model.message = tr("لا ملفات محلية في هذا المستودع بعد.", "No local files in this repository yet.")
                        else model.askUpload(entry.id, here.ifEmpty { all })
                    }) {
                        Icon(Icons.Outlined.CloudUpload, tr("إرسال الملفات المحلية إلى GitHub… (طلب سحب أو commit)", "Send local files to GitHub… (pull request or commit)"))
                    }
                }
            }
            SearchBox(model, focus)
            // ما تغيّر في آخر تحديث، كزرّه أعلى جذر المستودع في أندرويد
            model.lastUpdateOf(entry)?.takeIf { model.query.isBlank() && (model.dir.isEmpty() || model.treeMode) }?.let { u ->
                UpdateRow(u) { scope.launch { model.openUpdate(entry.id) } }
            }
            if (model.query.isNotBlank()) {
                SearchResults(model, Modifier.fillMaxWidth().weight(0.65f))
                return@Column
            }
            if (model.treeMode) {
                FileTreePane(model, Modifier.fillMaxWidth().weight(0.65f))
                return@Column
            }
            val ctrl = ctrlPressed()
            // لكل مجلد موضع قائمته: الرجوع إلى مجلد سابق يعود حيث كانت (P4.27)
            val listKey = model.listKey
            val listState = remember(listKey) { model.listPosition(listKey).let { (first, offset) -> LazyListState(first, offset) } }
            LaunchedEffect(listState) {
                snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                    .collect { (first, offset) -> model.keepListPosition(listKey, first, offset) }
            }
            LazyColumn(Modifier.fillMaxWidth().weight(0.65f), state = listState) {
                items(model.localEntries.filter { it.isDir }, key = { "ld:" + it.path }) { e -> LocalEntryRow(model, e) }
                items(model.entries, key = { it.path }) { e ->
                    val shown = model.shownPath == e.path && (model.location as? Location.File)?.local != true
                    ContextMenuArea(items = { fileMenu(model, e.path, e.kind == EntryKind.DIR || e.kind == EntryKind.SUBMODULE) { model.enter(e) } }) {
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (shown) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                            .clickable { if (e.kind == EntryKind.FILE && ctrl() && model.comparing == null) model.openFileInNewTab(e.path) else model.enter(e) }
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (e.kind == EntryKind.DIR) Icons.Filled.Folder else Icons.AutoMirrored.Filled.InsertDriveFile, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            e.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = LocalTextStyle.current.copy(textDirection = directionOf(e.name)),
                        )
                    }
                    }
                }
                items(model.localEntries.filter { !it.isDir }, key = { "lf:" + it.path }) { e -> LocalEntryRow(model, e) }
            }
        }
    }
}

/** «تغيّر N في آخر تحديث» وتاريخه وأعداد سطوره؛ بخط عريض إن جاء في الخلفية ولم يُفتح بعد. */
@Composable
private fun UpdateRow(u: UpdateRecord, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.NewReleases, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            (if (u.unseen) tr("جديد: ", "New: ") else "") + tr("تغيّر ${fileCount(u.changedFiles)} في آخر تحديث · ", "${fileCount(u.changedFiles)} changed in the last update · ") + ltr(formatTime(u.at / 1000)),
            Modifier.weight(1f),
            maxLines = 2,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = if (u.unseen) FontWeight.Bold else FontWeight.Normal,
        )
        if (u.added != null && u.removed != null) {
            Text(ltr("+${u.added} −${u.removed}"), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

/** تاريخ بثوانٍ منذ 1970 ([seconds]) أو بأجزاء الألف منها. */
fun formatTime(seconds: Long): String = DATE.format(Instant.ofEpochSecond(seconds))

/**
 * ما فوق العارض: الرجوع والتقدّم، ومسار المعروض (اسم الملف مرة واحدة) وتحته نسخته أو ما يُقارن به، ثم أعداد
 * التغييرات وأفعال الملف أو المقارنة. الأفعال تلتفّ إلى سطر آخر ولا تُقصّ عند الحافة (P5.10)؛ وحين يضيق العارض
 * (لوحة السجلّ أو الملاحظات بجانبه، أو نافذة صغيرة) تنزل كلها تحت المسار.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ViewerBar(
    model: DesktopModel,
    stats: DiffStats?,
    change: Pair<Int, Int>,
    onChange: (Int) -> Unit,
    onExport: () -> Unit,
    selection: NoteSelection?,
    onNote: () -> Unit,
    onAllNotes: () -> Unit,
    onNotesSync: () -> Unit,
    commentMode: Boolean,
    onComment: () -> Unit,
    shownDir: String?,
    dirFromFile: Boolean,
) {
    val loc = model.location ?: return
    val scope = rememberCoroutineScope()
    var compareOpen by remember { mutableStateOf(false) }
    if (compareOpen) CompareWithDialog(model) { compareOpen = false }
    // جهتا المقارنة لزرّي النسخة القديمة والجديدة: قراءة من git خارج خيط الواجهة
    val sides by produceState<Pair<Location.File?, Location.File?>>(null to null, loc) {
        value = (loc as? Location.Diff)?.let { d -> withContext(Dispatchers.IO) { model.compareSides(d) } } ?: (null to null)
    }
    val opened = OpenedFiles.isOpened(loc.repoId)
    var saveOpen by remember(loc) { mutableStateOf(false) }
    var removeOpen by remember(loc) { mutableStateOf(false) }
    val openedPath = (loc as? Location.File)?.path ?: (loc as? Location.Diff)?.path
    if (saveOpen && openedPath != null) SaveToRepoDialog(model, openedPath) { saveOpen = false }
    if (removeOpen && openedPath != null) {
        AppAlertDialog(
            onDismissRequest = { removeOpen = false },
            title = { Text(tr("إزالة من الملفات المفتوحة", "Remove from the opened files")) },
            text = { Text(tr("إزالة «${openedPath}» ونسخه من التطبيق؟ لا يُمسّ الملف الأصلي.", "Remove “$openedPath” and its versions from the app? The original file is not touched.")) },
            confirmButton = { TextButton(onClick = { removeOpen = false; model.removeOpened(openedPath) }) { Text(tr("إزالة", "Remove")) } },
            dismissButton = { TextButton(onClick = { removeOpen = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
    val describable = !(loc is Location.File && loc.local) && !opened
    val sub = when (loc) {
        // الملف المحلي: شارته في المسار نفسه
        is Location.File -> if (opened) listOfNotNull(tr("مفتوح من خارج التطبيق", "Opened from outside the app"), LocalFiles.versionOf(loc.rev)?.let { tr("النسخة $it", "Version $it") }).joinToString(" · ")
        else if (loc.local) LocalFiles.versionOf(loc.rev)?.let { tr("النسخة $it", "Version $it") } else loc.rev?.let { tr("نسخة ${it.take(7)}", "Version ${it.take(7)}") }
        is Location.Diff -> tr("مقارنة مع: ", "Compared with: ") + (loc.baseLabel ?: loc.baseRev?.take(7) ?: tr("لا أصل (ملف جديد)", "No base (new file)"))
        else -> null
    }
    val nav: @Composable () -> Unit = {
        IconButton(onClick = model::back, enabled = model.tab?.canGoBack == true) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("رجوع (Alt+←)", "Back (Alt+←)")) }
        IconButton(onClick = model::forward, enabled = model.tab?.canGoForward == true) { Icon(Icons.AutoMirrored.Filled.ArrowForward, tr("تقدّم (Alt+→)", "Forward (Alt+→)")) }
    }
    val heading: @Composable (Modifier) -> Unit = { modifier ->
        // نقرة على العنوان تصف المعروض: الـ commit، أو المقارنة بين نسختين بمداها وجهتيها (P4.38)
        val click = if (describable) Modifier.clickable { scope.launch { model.describeHere() } }.pointerHoverIcon(PointerIcon.Hand) else Modifier
        Column(modifier.then(click).padding(horizontal = 4.dp)) {
            // المسار: نقرة على جزء تفتح مجلده، ونقرة يمنى تنسخ المسار حتى هناك (P5.9)
            if (opened) {
                Text(openedPath.orEmpty(), Modifier.padding(horizontal = 2.dp, vertical = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            } else {
                PathBar(model, Modifier.padding(vertical = 2.dp))
            }
            sub?.let { Text(it, Modifier.padding(horizontal = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    val actions: @Composable () -> Unit = {
        if (loc is Location.Diff) {
            stats?.let { Text("+${it.added}  ~${it.modified}  −${it.removed}", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
            // التنقل بين التغييرات: إلى الكلمات التي تغيّرت نفسها، وترتيب الحالي منها
            IconButton(onClick = { onChange(-1) }) { Icon(Icons.Filled.KeyboardArrowUp, tr("التغيير السابق (Shift+F7)", "Previous change (Shift+F7)")) }
            if (change.second > 0) Text(if (change.first >= 0) "${change.first + 1}/${change.second}" else "${change.second}", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            IconButton(onClick = { onChange(1) }) { Icon(Icons.Filled.KeyboardArrowDown, tr("التغيير التالي (F7)", "Next change (F7)")) }
            // الاسمان موحّدان مع أندرويد (P4.34): «عرض فروق النص» و«عرض المنسّق»
            if (FileKinds.isMarkdown(loc.path)) {
                TextButton(onClick = { model.replace(loc.copy(asText = !loc.asText)) }) {
                    Text(if (loc.asText) tr("عرض المنسّق", "Show formatted") else tr("عرض فروق النص", "Show text diff"), maxLines = 1, softWrap = false)
                }
            }
            if (!loc.asText) LayoutMenu(model)
            if (loc.files) TextButton(onClick = model::swap) { Text(tr("تبديل الجهتين", "Swap sides"), maxLines = 1, softWrap = false) }
            // كل جهة تُفتح وحدها بنسختها، كما في أندرويد (P4.38): القديمة إن وُجد الملف فيها، والجديدة إن لم يُحذف
            // ولمقارنة ملفين: كل ملف باسمه
            val open = { f: Location.File, label: String -> if (loc.files) tr("فتح «${f.path.substringAfterLast('/')}»", "Open “${f.path.substringAfterLast('/')}”") else label }
            sides.first?.let { old -> TextButton(onClick = { model.navigate(old) }) { Text(open(old, tr("عرض النسخة القديمة", "Show old version")), maxLines = 1, softWrap = false) } }
            sides.second?.let { new -> TextButton(onClick = { model.navigate(new) }) { Text(open(new, tr("عرض النسخة الجديدة", "Show new version")), maxLines = 1, softWrap = false) } }
        }
        if (loc is Location.File && FileKinds.isMarkdown(loc.path)) {
            TextButton(onClick = { model.replace(loc.copy(asSource = !loc.asSource)) }) {
                Text(if (loc.asSource) tr("عرض المنسّق", "Show formatted") else tr("عرض المصدر", "Show source"), maxLines = 1, softWrap = false)
            }
        }
        // «مقارنة مع…»: ملف آخر، أو آخر قراءة، أو فرع، أو commit من سجلّه (P5.9)؛ والملف المحلي بملف آخر وحده
        if (opened) {
            // الملف المفتوح من خارج التطبيق (P4.51): نسخه، وحفظه في مستودع، وإزالته
            if (loc is Location.File) LocalVersionsMenu(model, loc)
            TextButton(onClick = { saveOpen = true }) { Text(tr("حفظ في مستودع…", "Save to repository…"), maxLines = 1, softWrap = false) }
            if (loc is Location.File && LocalFiles.versionOf(loc.rev) == null) {
                TextButton(onClick = { removeOpen = true }) { Text(tr("إزالة", "Remove"), maxLines = 1, softWrap = false) }
            }
        } else if (loc is Location.File && loc.local) {
            TextButton(onClick = model::startCompare) { Text(tr("مقارنة مع ملف آخر…", "Compare with another file…"), maxLines = 1, softWrap = false) }
            // نسخ الملف المحلي ومقارنتها، بلا commit (P4.50)
            LocalVersionsMenu(model, loc)
            // الملف المحلي نفسه (لا نسخة سابقة منه): إلى المستودع على GitHub (P4.55)، أو يُحذف، كأندرويد (P5.12)
            if (LocalFiles.versionOf(loc.rev) == null) {
                if (model.canUpload(loc.repoId)) {
                    TextButton(onClick = { model.askUpload(loc.repoId, listOf(loc.path)) }) { Text(tr("إرسال إلى GitHub…", "Send to GitHub…"), maxLines = 1, softWrap = false) }
                }
                TextButton(onClick = { model.deleteLocalFor = loc.path }) { Text(tr("حذف…", "Delete…"), maxLines = 1, softWrap = false) }
            }
        } else if (!(loc is Location.Diff && loc.localNew)) {
            TextButton(onClick = { compareOpen = true }) { Text(tr("مقارنة مع…", "Compare with…"), maxLines = 1, softWrap = false) }
        }
        // السجلّ قبل الاتجاه (P4.40)، كما في أندرويد حيث أخذ مكانه؛ والملف المحلي خارج git: لا سجلّ له
        if (!(loc is Location.File && loc.local) && !opened) {
            TextButton(onClick = model::toggleHistory) { Text(if (model.showHistory) tr("إخفاء السجلّ", "Hide history") else tr("السجلّ", "History"), maxLines = 1, softWrap = false) }
        }
        // اتجاه النص لهذا الملف وحده (P5.9)
        if (loc is Location.File || loc is Location.Diff) DirectionButton(model, shownDir, dirFromFile)
        // ملاحظة سريعة على العبارة المظلَّلة في العارض، وقائمة ما يُرسم من الملاحظات
        if (model.notable) {
            // وضع التعليق: نقرة على فقرة أو سطر تختاره للتعليق (يُرسل إلى GitHub لمستودع عليه)
            if (commentMode) {
                Button(onClick = onComment) { Text(tr("إنهاء التعليق", "Done commenting"), maxLines = 1, softWrap = false) }
            } else {
                TextButton(onClick = onComment) {
                    Icon(Icons.Outlined.AddComment, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("تعليق", "Comment"), maxLines = 1, softWrap = false)
                }
            }
            TextButton(onClick = onNote, enabled = selection != null && model.noteDraft == null) {
                Icon(Icons.AutoMirrored.Outlined.StickyNote2, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(noteButtonLabel(selection), maxLines = 1, softWrap = false)
            }
            NotesMenu(model, onAllNotes, onNotesSync)
        }
        IconButton(onClick = onExport, enabled = model.canExport) { Icon(Icons.Filled.SaveAlt, tr("تصدير صفحة HTML… (Ctrl+S)", "Export HTML page… (Ctrl+S)")) }
        // الملف بنسخته وسطوره، أو المقارنة على ملفها، على موقع المستودع وباسمه (P4.28، P4.33)
        model.github.siteHere()?.takeIf { !opened }?.let { site ->
            IconButton(onClick = { model.github.pageHere()?.let(model::browse) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, tr("فتح على ${site.name} (Ctrl+Shift+G)", "Open on ${site.name} (Ctrl+Shift+G)")) }
        }
        // رابط الملف بنسخته، يُنسخ ليُرسل (P5.12، كـ «مشاركة الرابط» في أندرويد)
        model.github.fileLinkHere()?.let { url ->
            IconButton(onClick = { copy(url); model.message = tr("نُسخ رابط الملف.", "File link copied.") }) { Icon(Icons.Filled.Link, tr("نسخ رابط الملف", "Copy file link")) }
        }
    }
    val actionRow: @Composable (Modifier) -> Unit = { modifier ->
        FlowRow(modifier, horizontalArrangement = Arrangement.End, itemVerticalAlignment = Alignment.CenterVertically) { actions() }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth
        if (width >= VIEWER_BAR_ONE_ROW) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                nav()
                heading(Modifier.widthIn(max = width / 3))
                actionRow(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    nav()
                    heading(Modifier.weight(1f))
                }
                actionRow(Modifier.fillMaxWidth())
            }
        }
    }
    HorizontalDivider()
}

/**
 * تصفية الملفات المعروضة (P5.12، كأندرويد): كلها، أو Markdown وحدها، أو أنواع تُكتب. تنطبق على قائمة المجلد
 * والشجرة والبحث بالاسم وفي النص، وعلى قوائم التغييرات كما كانت. الزر ملوّن حين تعمل تصفية.
 */
@Composable
private fun FileFilterButton(model: DesktopModel) {
    val s = model.state.settings
    var open by remember { mutableStateOf(false) }
    val on = s.fileFilter != FileFilterMode.ALL
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.FilterList, tr("تصفية الملفات", "Filter files"), tint = if (on) MaterialTheme.colorScheme.primary else LocalContentColor.current)
        }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((mode, label) in FILTER_CHOICES) {
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = { if (s.fileFilter == mode) Icon(Icons.Filled.Check, null) },
                    // الأنواع المختارة تُكتب في الحقل تحت القائمة، فلا تُغلق
                    onClick = { if (mode != FileFilterMode.CUSTOM) open = false; model.updateSettings { it.copy(fileFilter = mode) } },
                )
            }
            if (s.fileFilter == FileFilterMode.CUSTOM) {
                OutlinedTextField(
                    value = s.customFilter,
                    onValueChange = { t -> model.updateSettings { it.copy(customFilter = t) } },
                    singleLine = true,
                    placeholder = { Text("md, txt, *.json") },
                    label = { Text(tr("الأنواع المعروضة", "Shown types")) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).widthIn(max = 260.dp),
                )
            }
        }
    }
}

/** أقل عرض للعارض تتّسع فيه أفعال شريطه في صف واحد مع اسم الملف. */
private val VIEWER_BAR_ONE_ROW = 900.dp

/** أشرطة فوق العارض: اختيار الملف الآخر لمقارنة ملفين، و«تغيّر منذ آخر قراءة». */
@Composable
private fun Banners(model: DesktopModel) {
    model.comparing?.let { side ->
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                tr("اختر من القائمة الملف الذي تقارن به «${side.path.substringAfterLast('/')}»", "Choose the file from the list to compare with “${side.path.substringAfterLast('/')}”"),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = model::cancelCompare) { Text(tr("إلغاء", "Cancel")) }
        }
    }
    model.sinceRead?.let { mark ->
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.tertiaryContainer).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                tr("تغيّر منذ آخر قراءة لك (${DATE.format(Instant.ofEpochMilli(mark.at))})", "Changed since you last read it (${DATE.format(Instant.ofEpochMilli(mark.at))})"),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            TextButton(onClick = model::showSinceRead) { Text(tr("عرض التغييرات", "Show changes")) }
            IconButton(onClick = model::dismissSinceRead) { Icon(Icons.Filled.Close, tr("إغلاق", "Close")) }
        }
    }
}

/**
 * سجلّ الملف المعروض: نقرة على commit تقارن نسخته بالمرجع، وهو الحالية (أول السجلّ، مظلَّلة) ما لم يُختر غيره،
 * ونقرة على المرجع تعرض ما غيّره commitه (P4.39). تحت كلٍّ أعداد سطور الملف فيه وحده، والتراكمية حتى المرجع،
 * ورقمه على الفرع، وما يظهر منها يُختار من ⋮؛ ومن قائمته ما غيّره الـ commit كله وشجرته، كأندرويد (P5.12).
 */
@Composable
private fun HistoryPane(model: DesktopModel, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val s = model.state.settings
    val entry = model.selected
    var options by remember { mutableStateOf(false) }
    val refIndex = model.historyRefIndex()
    val ownOn = s.showLineCounts && s.historyCounts != HistoryCounts.CUMULATIVE
    val cumulativeOn = s.showLineCounts && s.historyCounts != HistoryCounts.COMMIT
    val history = model.history
    val numbers by produceState(emptyMap<String, Int>(), entry?.id, entry?.branch, entry?.lastFetchedAt, s.showCommitNumbers) {
        value = if (entry == null || !s.showCommitNumbers) emptyMap() else model.commitNumbers(entry.id)
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("سجلّ الملف", "File history"), style = MaterialTheme.typography.titleSmall)
                if (history.isNotEmpty()) Text("${history.size} commit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    if (model.historyReference != null) {
                        DropdownMenuItem(text = { Text(tr("إعادة المرجع إلى الحالية", "Reset reference to current")) }, onClick = { options = false; model.useHistoryReference(null) })
                    }
                    val path = model.shownPath
                    if (entry != null && path != null) {
                        model.github.pageAt(entry, Location.History(entry.id, path))?.let { url ->
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(tr("فتح على ${model.github.site(entry)?.name}", "Open on ${model.github.site(entry)?.name}")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                                onClick = { options = false; model.browse(url) },
                            )
                        }
                    }
                }
            }
        }
        model.historyPick?.let { first ->
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.tertiaryContainer).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr("اختر الـ commit الآخر لمقارنة هذا الملف مع ${first.commit.shortId}", "Choose the other commit to compare this file with ${first.commit.shortId}"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                TextButton(onClick = model::cancelHistoryPick) { Text(tr("إلغاء", "Cancel")) }
            }
        }
        if (history.isEmpty()) {
            Text(tr("لا سجلّ لهذا الملف في هذه النسخة.", "No history for this file in this version."), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(history, key = { _, fc -> fc.commit.id + fc.path }) { i, fc ->
                val own by produceState<Pair<Int, Int>?>(null, fc.commit.id, fc.path, ownOn) {
                    value = if (ownOn) withContext(Dispatchers.IO) { model.historyOwnCounts(fc) } else null
                }
                val cumulative by produceState<Pair<Int, Int>?>(null, fc.commit.id, fc.path, cumulativeOn, refIndex) {
                    value = if (cumulativeOn) withContext(Dispatchers.IO) { model.historyCumulativeCounts(i) } else null
                }
                val parent = fc.commit.parents.firstOrNull()
                ContextMenuArea(items = {
                    buildList {
                        add(ContextMenuItem(tr("مقارنة هذا الملف مع commit آخر…", "Compare this file with another commit…")) { model.startHistoryPick(fc) })
                        add(ContextMenuItem(tr("اجعله المرجع", "Use as reference")) { model.useHistoryReference(fc) })
                        add(ContextMenuItem(tr("مقارنة مع السابقة", "Compare with previous")) { model.historyChanges(fc) })
                        add(ContextMenuItem(tr("عرض هذه النسخة", "Show this version")) { model.historyVersion(fc) })
                        if (i > 0) add(ContextMenuItem(tr("مقارنة مع الحالية", "Compare with current")) { model.historyWithCurrent(fc) })
                        // الـ commit كله: ما غيّره من ملفات، وشجرته كاملة، في الشريط الجانبي (P5.12)
                        add(ContextMenuItem(tr("ما غيّره هذا الـ commit", "Changes in this commit")) { scope.launch { model.commits.openChanges(parent, fc.commit.id, fc.commit.shortMessage) } })
                        add(ContextMenuItem(tr("تصفّح شجرة الـ commit", "Browse commit tree")) {
                            scope.launch {
                                model.commits.openChanges(parent, fc.commit.id, fc.commit.shortMessage)
                                model.commits.showWhole(true)
                            }
                        })
                        add(ContextMenuItem(tr("وصف المقارنة", "Describe comparison")) { scope.launch { model.describeHistory(fc) } })
                        add(ContextMenuItem(tr("نسخ معرّف الـ commit", "Copy commit ID")) { copy(fc.commit.id) })
                        entry?.let { e ->
                            model.github.pageAt(e, Location.Changes(e.id, null, fc.commit.id))?.let { url ->
                                add(ContextMenuItem(tr("فتح على ${model.github.site(e)?.name}", "Open on ${model.github.site(e)?.name}")) { model.browse(url) })
                            }
                        }
                    }
                }) {
                    Column {
                        // المرجع مظلَّل: «الحالية» أول السجلّ، أو ما اختير مرجعاً؛ والمختار أولاً في «مع commit آخر» بلون آخر
                        CommitLine(
                            fc.commit,
                            number = numbers[fc.commit.id],
                            own = own,
                            cumulative = cumulative,
                            tag = when {
                                i != refIndex -> null
                                model.historyReference == null -> tr("الحالية", "Current")
                                else -> tr("المرجع", "Reference")
                            },
                            picked = model.historyPick?.commit?.id == fc.commit.id,
                        ) { model.historyTap(fc) }
                        val older = history.getOrNull(i + 1)
                        if (older != null && older.path != fc.path) {
                            Text(tr("كان اسمه ${older.path}", "Renamed from ${older.path}"), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Row(Modifier.padding(horizontal = 8.dp)) {
                            TextButton(onClick = { model.historyChanges(fc) }) { Text(tr("مقارنة مع السابقة", "Compare with previous")) }
                            TextButton(onClick = { model.historyVersion(fc) }) { Text(tr("عرض", "View")) }
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}
