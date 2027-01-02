package io.github.ehabshweiki.repolens.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.FileNode
import io.github.ehabshweiki.repolens.core.FolderImport
import io.github.ehabshweiki.repolens.core.FolderSource
import io.github.ehabshweiki.repolens.core.LocalUpload
import io.github.ehabshweiki.repolens.core.RepoUpload
import io.github.ehabshweiki.repolens.core.UploadException
import io.github.ehabshweiki.repolens.core.UploadMode
import io.github.ehabshweiki.repolens.core.GistNames
import io.github.ehabshweiki.repolens.core.GistTarget
import io.github.ehabshweiki.repolens.core.GistTargets
import io.github.ehabshweiki.repolens.core.GistUnfit
import io.github.ehabshweiki.repolens.core.GistUpload
import io.github.ehabshweiki.repolens.core.JsonFile
import io.github.ehabshweiki.repolens.core.UploadFile
import io.github.ehabshweiki.repolens.core.UploadNames
import io.github.ehabshweiki.repolens.core.UploadOptions
import io.github.ehabshweiki.repolens.core.UploadProblem
import io.github.ehabshweiki.repolens.core.CompareInfo
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.core.EntryKind
import io.github.ehabshweiki.repolens.core.PathParts
import io.github.ehabshweiki.repolens.core.ExportLabels
import io.github.ehabshweiki.repolens.core.FileChange
import io.github.ehabshweiki.repolens.core.FileCommit
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.FileHistory
import io.github.ehabshweiki.repolens.core.FilesCompareInfo
import io.github.ehabshweiki.repolens.core.FileKind
import io.github.ehabshweiki.repolens.core.FileFilterMode
import io.github.ehabshweiki.repolens.core.FileFilters
import io.github.ehabshweiki.repolens.core.FileTree
import io.github.ehabshweiki.repolens.core.GitErrorKind
import io.github.ehabshweiki.repolens.core.GitHubApi
import io.github.ehabshweiki.repolens.core.GitHubAuth
import io.github.ehabshweiki.repolens.core.GitHubEndpoints
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.GitHubException
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.AccountSessions
import io.github.ehabshweiki.repolens.core.GitCredentials
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.HostApis
import io.github.ehabshweiki.repolens.core.WebHostKind
import io.github.ehabshweiki.repolens.core.gitErrorKind
import io.github.ehabshweiki.repolens.core.withGit
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.LocalEntry
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.LocalVersion
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.RepoLinks
import io.github.ehabshweiki.repolens.core.OpenedFile
import io.github.ehabshweiki.repolens.core.NoteFilter
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.Note
import io.github.ehabshweiki.repolens.core.NoteStage
import io.github.ehabshweiki.repolens.core.NoteStages
import io.github.ehabshweiki.repolens.core.NotePlacement
import io.github.ehabshweiki.repolens.core.NoteSelection
import io.github.ehabshweiki.repolens.core.NoteStore
import io.github.ehabshweiki.repolens.core.PageExport
import io.github.ehabshweiki.repolens.core.PathType
import io.github.ehabshweiki.repolens.core.ReadMark
import io.github.ehabshweiki.repolens.core.RemoteIdentity
import io.github.ehabshweiki.repolens.core.HomeList
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoFolders
import io.github.ehabshweiki.repolens.core.RepoSort
import io.github.ehabshweiki.repolens.core.RepoRenames
import io.github.ehabshweiki.repolens.core.RepoSorting
import io.github.ehabshweiki.repolens.core.RepoStorage
import io.github.ehabshweiki.repolens.core.StateStore
import io.github.ehabshweiki.repolens.core.LegacyAccount
import io.github.ehabshweiki.repolens.core.TableWidths
import io.github.ehabshweiki.repolens.core.TextDirection
import io.github.ehabshweiki.repolens.core.ViewerRequests
import io.github.ehabshweiki.repolens.core.Tab
import io.github.ehabshweiki.repolens.core.TreeEntry
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.UpdateRecord
import io.github.ehabshweiki.repolens.core.ViewerSpec
import io.github.ehabshweiki.repolens.core.PathFound
import io.github.ehabshweiki.repolens.core.PathHit
import io.github.ehabshweiki.repolens.core.PathSearch
import io.github.ehabshweiki.repolens.core.SearchCancelled
import io.github.ehabshweiki.repolens.core.TextFound
import io.github.ehabshweiki.repolens.core.TextHit
import io.github.ehabshweiki.repolens.core.TextMatcher
import io.github.ehabshweiki.repolens.core.ViewSettings
import io.github.ehabshweiki.repolens.core.Workspace
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.eclipse.jgit.lib.ProgressMonitor
import java.awt.Desktop
import java.io.File
import java.net.URI
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.swing.SwingUtilities

/** زر رسالة الشريط واسمه. مع [tap] تفعل النقرة على الرسالة نفسها ما يفعله الزر. */
class MessageAction(val label: String, val tap: Boolean = false, val run: () -> Unit)

/** فعل في قائمة رابط من العارض (النقر الأيمن عليه)، كقائمة الضغط المطوّل في أندرويد. */
enum class LinkAction(private val ar: String, private val en: String) {
    OPEN("فتح", "Open"),
    NEW_TAB("فتح في تبويب جديد", "Open in new tab"),
    COMPARE("مقارنة الملف المفتوح به", "Compare the open file with it"),
    COPY_PATH("نسخ المسار", "Copy path"),
    BROWSER("فتح في المتصفح", "Open in browser"),
    COPY_LINK("نسخ الرابط", "Copy link"),
    ;

    /** اسم الفعل بلغة الواجهة ([tr]). */
    val label: String get() = tr(ar, en)

    companion object {
        /**
         * أفعال رابط إلى [location] في التطبيق (ملف أو مجلد في المستودع، أو Issue)، أو إلى [url] خارجه. ملف
         * يقارَن به الملف المعروض إن كان المعروض ملفاً ([fileShown]).
         */
        fun of(location: Location?, url: String?, fileShown: Boolean): List<LinkAction> = buildList {
            when (location) {
                is Location.File -> {
                    add(OPEN)
                    add(NEW_TAB)
                    if (fileShown) add(COMPARE)
                }
                is Location.Dir -> add(OPEN)
                null -> {}
                else -> {
                    add(OPEN)
                    add(NEW_TAB)
                }
            }
            if (url == null) {
                if (location is Location.File || location is Location.Dir) add(COPY_PATH)
            } else {
                add(BROWSER)
                add(COPY_LINK)
            }
        }
    }
}

/** وصف في نافذته (P4.38): عنوانها وما تحته، ثم صفوف «اسم ← قيمة». */
data class Details(val title: String, val subtitle: String, val rows: List<Pair<String, String>>)

/** قائمة رابط نُقر بالزر الأيمن عند [x] و[y] من العارض (بوحدة CSS)، وعنوانها مساره أو عنوانه. */
data class LinkMenu(val x: Float, val y: Float, val title: String, val location: Location?, val url: String?, val actions: List<LinkAction>)

/**
 * حالة نافذة سطح المكتب فوق core: المستودعات من ملف الحالة نفسه الذي يكتبه أندرويد ([StateStore]) ونسخها
 * تحت `repos/` ([RepoStorage])، والمجلد المفتوح، وما يُعرض: ملف أو مقارنة، في تبويب له رجوع وتقدّم ([Tab]).
 * قرارات السجلّ والمقارنة و«آخر قراءة» من core نفسه الذي يستعمله أندرويد ([FileHistory] و[FileCompare]).
 */
class DesktopModel(val base: File) : ChromiumViewer.Host {
    private val store = StateStore(File(base, "state.json"))

    /** الـ gist الذي تُرسل إليه ملفات كل مستودع المحلية (P4.56)، كما في أندرويد. */
    private val gistStore: JsonFile<List<GistTarget>> = JsonFile.gistTargets(File(base, "gist-targets.json"))
    var gistTargets: List<GistTarget> by mutableStateOf(gistStore.load())
        private set
    var state by mutableStateOf(migrated(store.load()))
        private set

    /**
     * حساب GitHub الذي حفظه 0.3.3 يصير حساباً بين الحسابات (P4.44)، فيبقى الدخول بعد التحديث. الرمز القديم يُمسح
     * بعد حفظ الحالة الجديدة.
     */
    private fun migrated(loaded: AppState): AppState {
        if (loaded.legacyAccount == null) return loaded
        val old = DesktopVault.legacy(base)
        val next = LegacyAccount.migrate(
            loaded, UUID.randomUUID().toString().take(12), GitHubEndpoints(), old,
            { id -> DesktopVault.forAccount(base, id) }, System.currentTimeMillis(),
        )
        return runCatching { store.save(next); old.clear(); next }.getOrDefault(next)
    }
    private val opened = ConcurrentHashMap<String, GitRepo>()

    // ───── الحسابات (P5.3، P4.43) ─────

    /** GitHub الحقيقي؛ الطلبات وما يُرسل إليه الرمز كما في أندرويد. */
    val endpoints = GitHubEndpoints()

    /**
     * رموز الحسابات: لكل حساب ملفه المشفَّر وحده ([DesktopVault.forAccount]، DPAPI في ويندوز بنص خاص به)، ودخول
     * تطبيق GitHub يتجدد قبل انتهائه.
     */
    val sessions = AccountSessions({ id -> DesktopVault.forAccount(base, id) }, { DesktopBuild.clientId?.let { GitHubAuth(it, endpoints) } })

    /** الحساب، والـ Issues والـ Pull Requests. */
    val github = DesktopGitHub(this)

    /** التعليقات: تُكتب على الجهاز، وتُرسل إلى GitHub، ونقاشاته تُقرأ منه (P5.3، الجزء الثاني). */
    val comments = DesktopComments(this)

    /** الملاحظات عبر GitHub: المزامنة بين الأجهزة، والمشاركة برابط، وملاحظات الآخرين (P4.52). */
    val notesSync = DesktopNotesSync(this)

    /** سجلّ المستودع والمجلد والملفات التي غيّرها commit (P5.7). */
    val commits = DesktopCommits(this)

    /** التحديث في الخلفية: فحص في موعده ما دام التطبيق يعمل، وإشعار بما تغيّر (P5.4). */
    val background = DesktopBackground(this)

    // ───── مقاسات الواجهة (P5.5) ─────

    private val layoutStore = DesktopLayoutStore(File(base, "layout.json"))

    /** عرض اللوحات وحجم النافذة على هذا الجهاز ([DesktopLayout]). */
    var layout by mutableStateOf(layoutStore.load())
        private set

    /** سحب حدّ اللوحة [panel] بمقدار [dx] (dp على الشاشة)؛ يُحفظ حين يُترك الحدّ ([saveLayout]). */
    fun resize(panel: Panel, dx: Float, rtl: Boolean) {
        layout = layout.dragged(panel, dx, rtl)
    }

    fun saveLayout() {
        runCatching { layoutStore.save(layout) }
    }

    /** حجم النافذة وهل هي مكبَّرة: يُحفظ، فتعود به في التشغيل التالي. */
    fun keepWindow(width: Float, height: Float, maximized: Boolean) {
        val next = layout.withWindow(width, height, maximized)
        if (next == layout) return
        layout = next
        saveLayout()
    }

    /** حساب المستودع [entry]: الذي رُبط به وحده ولم يخرج، وإلا null (بلا رمز). لا يُختار حساب آخر بدلاً منه. */
    fun accountOf(entry: RepoEntry?): HostAccount? = entry?.let { AccountBinding.of(state.accounts, it) }?.takeIf { !it.signedOut }

    /** حساب المستودع على GitHub: به وحده تُقرأ تعليقاته وتُرسل ويُكتب في الـ Issues. */
    fun gitHubAccountOf(entry: RepoEntry?): HostAccount? = accountOf(entry)?.takeIf { it.kind == WebHostKind.GITHUB }

    /** المستودع الذي تُعرض نافذة اختيار حسابه الآن، أو null. */
    var accountFor by mutableStateOf<String?>(null)

    /** المستودع الذي تُعرض نافذة مشاركة رابطه الآن، أو null (P4.46). */
    var shareFor by mutableStateOf<String?>(null)

    /**
     * المستودع الذي يُسأل عن حذفه الآن، أو null (P5.12): الحذف لا رجعة فيه (نسخته وملفاته المحلية وملاحظاته
     * وتعليقاته)، فيُسأل عنه أولاً كما في أندرويد. [remove] نفسها لا تسأل.
     */
    var removeFor by mutableStateOf<String?>(null)

    /** الملف المحلي (في المستودع المختار) الذي يُسأل عن حذفه الآن، من العارض أو الشجرة (P5.12)، أو null. */
    var deleteLocalFor by mutableStateOf<String?>(null)

    /**
     * طلب إلى موقع [account] برمزه: رمز رُفض قبل موعده يُجدَّد (دخول تطبيق GitHub) ويُعاد الطلب مرة. null إن لم
     * يكن له رمز. لا يُستدعى من خيط الواجهة. رمز رُفض نهائياً يُخرج هذا الحساب وحده، كما في أندرويد.
     */
    fun <T> withAccount(account: HostAccount, block: (String) -> T): Result<T>? {
        val session = sessions.of(account)
        val token = session.token()
        if (token == null) {
            if (session.lapsed) SwingUtilities.invokeLater { signedOutBySite(account) }
            return null
        }
        val first = runCatching { block(token) }
        if ((first.exceptionOrNull() as? GitHubException)?.kind != GitHubErrorKind.UNAUTHORIZED) return first
        val fresh = session.renewAfterRejection(token)
        if (fresh == null) {
            SwingUtilities.invokeLater { signedOutBySite(account) }
            return first
        }
        return runCatching { block(fresh) }
    }

    /** طلب إلى GitHub بحساب المستودع [entry] على GitHub وحده؛ null إن لم يكن له. */
    fun <T> withGitHub(entry: RepoEntry?, block: (GitHubApi) -> T): Result<T>? {
        val account = gitHubAccountOf(entry) ?: return null
        return withAccount(account) { token -> block(GitHubApi(token, HostApis.endpoints(account))) }
    }

    /**
     * استنساخ أو جلب بحساب المستودع [account] وحده، أو بلا رمز إن كان null: الرمز لا يُعطى إلا لخادم حسابه عبر
     * https، ورمز رُفض قبل موعده يُجدَّد وتُعاد العملية مرة. لا يُستدعى من خيط الواجهة.
     */
    fun <T> withGit(url: String, account: HostAccount?, block: (GitCredentials?) -> T): T =
        try {
            sessions.withGit(url, account, block)
        } finally {
            if (account != null && sessions.of(account).lapsed) SwingUtilities.invokeLater { signedOutBySite(account) }
        }

    /**
     * الموقع لم يعد يقبل رمز [account] (انتهى أو أُلغي): يُحذف رمزه ويبقى الحساب وربط مستودعاته إلى أن يُدخل له
     * رمز جديد. يُقال مرة. يُستدعى من خيط الواجهة.
     */
    fun signedOutBySite(account: HostAccount) {
        val now = state.accounts.firstOrNull { it.id == account.id } ?: return
        if (now.signedOut) return
        val lapsed = sessions.of(account).lapsed
        update { s -> s.copy(accounts = s.accounts.map { if (it.id == account.id) it.copy(signedOut = true) else it }) }
        sessions.of(account).clear()
        github.forget(account.id)
        message = if (lapsed) tr("انتهى دخول ${account.label}؛ يلزم الدخول من جديد (زر الحسابات في الأعلى).", "The sign-in for ${account.label} has expired; sign in again (the Accounts button at the top).")
        else tr("لم يعد الموقع يقبل رمز ${account.label} (انتهى أو أُلغي): يُدخل له رمز جديد من زر الحسابات، وتبقى مستودعاته عليه.", "The site no longer accepts the token of ${account.label} (expired or revoked): enter a new token from the Accounts button; its repositories stay with it.")
    }

    /**
     * ما يُقال حين يفشل استنساخ أو تحديث للرابط [url] بحساب المستودع [account]: ما يستطيع المستخدم فعله، لا نص
     * الاستثناء. [adding]: فشل الاستنساخ عند الإضافة، فلا مستودع يُختار له حساب بعد.
     */
    fun gitFailure(e: Throwable, url: String, account: HostAccount?, adding: Boolean = false): String = if (e is FolderImport.FolderGone) folderFailure(e) else when (gitErrorKind(e)) {
        GitErrorKind.AUTH, GitErrorKind.NOT_FOUND -> {
            val host = RemoteIdentity.parse(url)?.host ?: url
            when {
                account != null && account.kind == WebHostKind.GITHUB && account.viaApp ->
                    tr("المستودع غير موجود، أو أن ${account.label} لا يشمله: يُختار من «المستودعات التي يصل إليها التطبيق» في نافذة الحسابات.", "The repository does not exist, or ${account.label} does not include it: choose it under “Repositories the app can access” in the Accounts window.")
                account != null -> tr("المستودع غير موجود، أو أن ${account.label} لا يصل إليه أو انتهى رمزه: يُراجَع في نافذة الحسابات.", "The repository does not exist, or ${account.label} cannot reach it or its token has expired: check it in the Accounts window.")
                AccountBinding.candidates(state.accounts, url).isNotEmpty() ->
                    if (adding) tr("المستودع غير موجود، أو خاص: يُختار له أحد حساباتك على $host في «خيارات الاستنساخ».", "The repository does not exist, or it is private: choose one of your accounts on $host in “Clone options”.")
                    else tr("المستودع غير موجود، أو خاص: يُختار له أحد حساباتك على $host (النقر الأيمن على المستودع ← الحساب…).", "The repository does not exist, or it is private: choose one of your accounts on $host (right-click the repository → Account…).")
                url.startsWith("https://") -> tr("المستودع غير موجود، أو خاص: فتحه يحتاج حساباً على $host (زر الحسابات في الأعلى).", "The repository does not exist, or it is private: opening it needs an account on $host (the Accounts button at the top).")
                else -> tr("المستودع غير موجود، أو يحتاج دخولاً: الحسابات مدعومة على GitHub وGitLab وBitbucket وCodeberg وGitea عبر https.", "The repository does not exist, or it needs a sign-in: accounts are supported on GitHub, GitLab, Bitbucket, Codeberg and Gitea over https.")
            }
        }
        GitErrorKind.NETWORK -> tr("لا يوجد اتصال بالخادم.", "No connection to the server.")
        GitErrorKind.OTHER -> tr("فشلت العملية: ${e.message ?: e.javaClass.simpleName}", "The operation failed: ${e.message ?: e.javaClass.simpleName}")
    }

    /** يغيّر حساب المستودع [repoId] إلى [accountId] (حساب على خادم رابطه)، أو إلى لا حساب إن كان null. */
    fun setRepoAccount(repoId: String, accountId: String?) {
        val entry = state.repo(repoId) ?: return
        val account = accountId?.let { id -> AccountBinding.candidates(state.accounts, entry.url).firstOrNull { it.id == id } }
        update { s -> s.copy(repos = s.repos.map { if (it.id == repoId) it.copy(accountId = account?.id) else it }) }
        accountFor = null
        message = "${entry.name}: " + (account?.let { tr("يُستعمل ${it.label}.", "Using ${it.label}.") } ?: tr("بلا حساب.", "No account."))
        // ما قُرئ من GitHub بالحساب السابق يُقرأ من جديد، وما في الطابور يُرسل بالحساب الجديد
        github.forgetRepo(repoId)
        comments.accountChanged(repoId)
    }

    /** التبويبات المفتوحة، لكلٍّ رجوعه وتقدّمه. تُحفظ مع الحالة، فتعود كما كانت عند فتح التطبيق. */
    var workspace by mutableStateOf(restore(state))
        private set

    var selectedId by mutableStateOf(workspace.activeTab?.location?.repoId ?: state.repos.firstOrNull()?.id)
        private set
    var dir by mutableStateOf("")
        private set
    var entries by mutableStateOf<List<TreeEntry>>(emptyList())
        private set

    /** موضع قائمة كل مجلد فُتح (مستودعه ومساره): الرجوع إليه يعود حيث كانت قائمته (P4.27). */
    private val listPositions = HashMap<String, Pair<Int, Int>>()

    /** مفتاح قائمة المجلد المعروض في الشريط الجانبي. */
    val listKey: String get() = "$selectedId:$dir"

    fun listPosition(key: String): Pair<Int, Int> = listPositions[key] ?: (0 to 0)

    fun keepListPosition(key: String, first: Int, offset: Int) {
        listPositions[key] = first to offset
    }
    /** الملفات والمجلدات المحلية في المجلد المفتوح، مما ليس في git باسمه ([LocalFiles]). */
    var localEntries by mutableStateOf<List<LocalEntry>>(emptyList())
        private set
    /** شجرة كل ملفات الفرع ومعها المحلية، حين تُعرض الشجرة بدل قائمة المجلد ([ViewSettings.treePanel]). */
    var tree by mutableStateOf<FileTree?>(null)
        private set
    /** مجلدات الشجرة المفتوحة. */
    var treeOpen by mutableStateOf<Set<String>>(emptySet())
        private set
    /** مفتاح الشجرة المبنية: المستودع والـ commit وعدد تغييرات الملفات المحلية. */
    private var treeKey: String? = null
    private var localVersion = 0
    /** نوع المعروض كما بناه طلب العارض: التصدير لنصّ منسّق أو شيفرة، لا لصورة أو ملف ثنائي. */
    var shownKind by mutableStateOf<FileKind?>(null)
        private set
    /** نسخة المعروض (الجهة الجديدة في المقارنة): عليها تُكتب الملاحظات، وفيها تُرسم. */
    var shownCommit by mutableStateOf<String?>(null)
        private set
    private val noteStore = NoteStore(File(base, "notes.json"))
    /** الملاحظات السريعة كلها، في notes.json كما في أندرويد: على الجهاز وحده، لا تُرسَل. */
    var notes by mutableStateOf(noteStore.load())
        private set
    /** الملاحظة التي تُكتب الآن، جديدة أو معدَّلة؛ null إن لم تُكتب ملاحظة. */
    var noteDraft by mutableStateOf<NoteDraft?>(null)
        private set
    /** التبويب المعروض؛ null قبل فتح أي ملف. */
    val tab: Tab? get() = workspace.activeTab
    /** سجلّ الملف المعروض، الأحدث أولاً، حين تكون لوحة السجلّ مفتوحة. */
    var history by mutableStateOf<List<FileCommit>>(emptyList())
        private set
    /** الـ commit الأول في «مقارنة هذا الملف مع commit آخر»، ينتظر نقرة على الآخر في السجلّ؛ null دون اختيار. */
    var historyPick by mutableStateOf<FileCommit?>(null)
        private set
    /**
     * مرجع سجلّ الملف (P5.12، كأندرويد): نقرة على سطر تقارن نسخته به، والأعداد التراكمية حتى هو. null للنسخة
     * الحالية (أول السجلّ).
     */
    var historyReference by mutableStateOf<FileCommit?>(null)
        private set
    var showHistory by mutableStateOf(false)
        private set
    /** آخر قراءة للملف المعروض إن تغيّر بعدها: يُعرض شريط «تغيّر منذ قرأته». */
    var sinceRead by mutableStateOf<ReadMark?>(null)
        private set
    /** الملف الذي بدأت منه مقارنة ملفين، ينتظر اختيار الملف الآخر من القائمة. */
    var comparing by mutableStateOf<CompareSide?>(null)
        private set
    /** الموضع الذي فُحصت له «آخر قراءة»: يُفحص مرة لكل فتح، لا عند كل رسم. */
    private var readChecked: Location? = null
    /** وصف عملية جارية (استنساخ)؛ null إن لم توجد. */
    var progress by mutableStateOf<String?>(null)
        internal set
    private var shownMessage by mutableStateOf<String?>(null)
    /** الرسالة في الشريط تحت الأعلى؛ تغييرها يُسقط زر الرسالة السابقة. */
    var message: String?
        get() = shownMessage
        set(value) {
            shownMessage = value
            messageAction = null
        }
    /** زر بجانب الرسالة («تراجع»، «إرسال»، «عرض»)، كما في رسائل أندرويد. */
    var messageAction by mutableStateOf<MessageAction?>(null)
        private set

    /** رسالة بزر: [run] يُنفَّذ عند الضغط عليه (وعند النقر على الرسالة مع [tap])، ثم تُغلق الرسالة. */
    fun say(text: String, label: String, tap: Boolean = false, run: () -> Unit) {
        message = text
        messageAction = MessageAction(label, tap, run)
    }
    /** يزيد بعد كل تحديث جاء بجديد، فيُعاد رسم المعروض من رأس الفرع الجديد ولو بقي موضعه كما هو. */
    var revision by mutableStateOf(0)
        private set

    val selected: RepoEntry? get() = state.repo(selectedId)
    /** تُعرض شجرة الفرع كله بدل قائمة المجلد، كلوحة الشجرة في أندرويد، وتبقى بعد إعادة الفتح. */
    val treeMode: Boolean get() = state.settings.treePanel
    val location: Location? get() = tab?.location

    /** مسار الملف المعروض، ملفاً كان أو مقارنة. */
    val shownPath: String?
        get() = when (val l = location) {
            is Location.File -> l.path
            is Location.Diff -> l.path
            else -> null
        }

    // ───── البحث في المجلد المفتوح ─────

    enum class SearchMode { NAMES, TEXT }

    /** ما يُبحث عنه في المجلد المفتوح؛ فارغ: تُعرض القائمة لا النتائج. */
    var query by mutableStateOf("")
    var searchMode by mutableStateOf(SearchMode.NAMES)
    var pathFound by mutableStateOf<PathFound?>(null)
        private set
    var textFound by mutableStateOf<TextFound?>(null)
        private set
    /** تعبير نمطي غير صالح، أو ما منع البحث. */
    var searchError by mutableStateOf<String?>(null)
        private set
    var searching by mutableStateOf(false)
        private set
    /** أسماء ملفات النسخة التي بُحث فيها آخر مرة، بمفتاح المستودع والـ commit. */
    private var files: Pair<String, List<String>>? = null

    init {
        // لغة الواجهة من الإعداد المحفوظ، قبل أن يُرسم شيء
        Lang.apply(state.settings.language)
        val restored = tab?.location
        if (restored != null) followTab() else selectedId?.let { select(it) }
    }

    fun updateState(f: (AppState) -> AppState) = update(f)

    private fun update(f: (AppState) -> AppState) {
        state = f(state)
        store.save(state)
    }

    override fun repoForId(id: String): GitRepo? {
        opened[id]?.let { return it }
        val entry = state.repo(id) ?: return null
        val dir = RepoStorage.gitDir(base, entry)
        if (!File(dir, "HEAD").exists()) return null
        return runCatching { GitRepo.open(dir) }.getOrNull()?.also { opened[id] = it }
    }

    /** طُلب إيقاف الاستنساخ أو التحديث الجاري (P5.8): يتوقف JGit عند أول فرصة. */
    @Volatile
    private var cancelRequested = false

    /** الجاري الآن استنساخ أو تحديث يُلغى بزرّ «إلغاء» بجانب شريط التقدّم. */
    var cancellable by mutableStateOf(false)
        private set

    /**
     * الاستنساخ الجاري لا يُنتظر بعد «إلغاء» (P5.10): JGit لا يسأل عن الإلغاء إلا حين يتقدّم، فإن علق (شبكة
     * لا تجيب، أو مرحلة بلا تقدّم بعد 100%) بقي الزر بلا أثر. يكتمل هذا فتعود الواجهة فوراً، ويُترك الاستنساخ
     * يتوقف وحده (عند أول تقدّم، أو بمهلة الشبكة [GitRepo.NETWORK_TIMEOUT_S]) ثم يُحذف ما نزل منه.
     */
    private var abandonClone: CompletableDeferred<Unit>? = null

    /** للاستنساخ الذي تُرك بعد «إلغاء»: يعمل خارج نطاق الواجهة حتى يتوقف. */
    private val abandoned = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * نطاق الاستنساخ والتحديث (P5.13): للنموذج لا لنافذة أو لوحة. كانت الإضافة من نافذة الحسابات تبدأ في نطاق
     * النافذة ثم تُغلق النافذة، فيُلغى انتظار الاستنساخ في منتصفه: يبقى شريط التقدّم عند 100% بلا نهاية، ولا يُضاف
     * المستودع، ولا يجد «إلغاء» ما يوقفه. ما يبدأ هنا لا يوقفه إلا «إلغاء» أو إغلاق التطبيق.
     */
    internal var jobs: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** للاختبار: يجري في خيط الاستنساخ قبل أن يبدأ، ليُمسك الاستنساخ جارياً ما شاء الاختبار. */
    internal var beforeClone: () -> Unit = {}

    /** للاختبار: ينتظر كل استنساخ تُرك حتى يتوقف ويُحذف ما نزل منه. */
    internal suspend fun settleAbandoned() {
        abandoned.coroutineContext[Job]?.children?.toList()?.forEach { it.join() }
    }

    /** [add] في نطاق النموذج، فلا يتوقف بإغلاق ما بدأه. */
    fun startAdd(raw: String, branch: String? = null, shallow: Boolean = false, accountId: String? = null): Job =
        jobs.launch { add(raw, branch, shallow, accountId) }

    /** [update] في نطاق النموذج. */
    fun startUpdate(): Job = jobs.launch { update() }
    fun startImport(folder: File): Job = jobs.launch { importFolder(folder) }

    /** [updateAll] في نطاق النموذج. */
    fun startUpdateAll(folderId: String? = null): Job = jobs.launch { updateAll(folderId) }

    /**
     * ينهي شريط التقدّم. ما أرسله JGit من تقدّم قبل هذا يجري أولاً (في الاختبار يُنتظر من خيط آخر)، ثم لا يرسم شيئاً
     * بعد أن رفع المستدعي علَمه، فلا يعود «…100%» بعد انتهاء العملية (P5.13).
     */
    private fun endProgress() {
        if (!SwingUtilities.isEventDispatchThread()) runCatching { SwingUtilities.invokeAndWait {} }
        progress = null
        cancellable = false
    }

    /** يوقف الاستنساخ أو التحديث الجاري، كزرّ «إلغاء» في أندرويد. */
    fun cancelOperation() {
        if (progress != null && cancellable) {
            cancelRequested = true
            abandonClone?.complete(Unit)
        }
    }

    /**
     * يستنسخ مستودعاً من رابطه ويفتحه. [branch] فرع واحد يُستنسخ وحده (فارغ: الافتراضي والفروع كلها)،
     * و[shallow] آخر commit وحده (أسرع وأصغر، بلا سجلّ كامل)، كخيارَي الإضافة في أندرويد (P5.8).
     * يُستدعى من خيط الواجهة.
     */
    suspend fun add(raw: String, branch: String? = null, shallow: Boolean = false, accountId: String? = null) {
        // مسار مجلد على الجهاز في خانة الرابط: يُستورد المجلد (P4.58)
        localFolder(raw)?.let { return importFolder(it) }
        val chosen = branch?.trim()?.takeIf { it.isNotEmpty() }
        val url = normalizeRepoUrl(raw)
        if (raw.isBlank()) return
        if (state.repos.any { it.source == null && normalizeRepoUrl(it.url).equals(url, ignoreCase = true) }) {
            message = tr("المستودع مضاف من قبل.", "This repository is already added.")
            return
        }
        val id = UUID.randomUUID().toString().take(12)
        val remote = RemoteIdentity.parse(url)
        val entry = RepoEntry(
            id = id,
            name = remote?.name ?: url.substringAfterLast('/').removeSuffix(".git"),
            url = url,
            branch = chosen.orEmpty(),
            dirName = id,
            shallow = shallow,
            addedAt = System.currentTimeMillis(),
            remote = remote,
            // الحساب الذي اختير له، إن كان على خادم الرابط؛ وإلا بلا حساب
            accountId = AccountBinding.candidates(state.accounts, url).firstOrNull { it.id == accountId }?.id,
        )
        val account = accountOf(entry)
        addNew(
            entry,
            start = tr("يُستنسخ ${entry.name}…", "Cloning ${entry.name}…"),
            cancelled = tr("أُلغي استنساخ ${entry.name}.", "Cloning ${entry.name} was cancelled."),
            failed = { tr("تعذّر الاستنساخ: ", "Couldn't clone: ") + gitFailure(it, url, account, adding = true) },
        ) { dir, say, stopped ->
            // المستودع الخاص: برمز حسابه وحده، وما رُفض قبل موعده يُجدَّد ويُعاد مرة
            beforeClone()
            val repo = withGit(url, account) { creds ->
                dir.deleteRecursively()
                GitRepo.clone(
                    url, dir, branch = chosen, depth = if (shallow) 1 else null, credentials = creds,
                    monitor = Progress({ p -> say(tr("يُستنسخ ${entry.name}: $p", "Cloning ${entry.name}: $p")) }, stopped),
                )
            }
            // ما بعد الشبكة: يُقال أنه يُفتح، لا تبقى 100% كأن الجلب لم ينته
            say(tr("يُفتح ${entry.name}…", "Opening ${entry.name}…"))
            // الفرع ومحتواه يُقرآن هنا، لا في خيط الواجهة بعد انتهاء الاستنساخ
            val head = chosen ?: repo.defaultBranch() ?: repo.branches().firstOrNull().orEmpty()
            runCatching { repo.listDir(head, "") }
            repo to entry.copy(branch = head)
        }
    }

    /** مجلد موجود على الجهاز كُتب مساره في خانة الرابط، أو null إن كان رابطاً. */
    private fun localFolder(raw: String): File? {
        val text = raw.trim().removeSurrounding("\"")
        if (text.isEmpty() || text.contains("://")) return null
        return File(text).takeIf { it.isAbsolute && it.isDirectory }
    }

    /**
     * يستورد مجلداً على الجهاز مستودعاً (P4.58): مجلد فيه git يُستنسخ منه ويُحدَّث من commits فروعه، ومجلد ملفات
     * تُحفظ ملفاته لقطة تتجدد عند كل تحديث تغيّر فيه شيء ([FolderImport]). لا يُكتب في المجلد شيء.
     */
    suspend fun importFolder(folder: File) {
        val path = folder.absoluteFile.normalize().path
        state.repos.firstOrNull { it.source?.location == path }?.let {
            message = tr("المجلد مستورد من قبل: ${it.name}.", "This folder is already imported: ${it.name}.")
            return
        }
        if (!folder.isDirectory) {
            message = tr("لا مجلد في $path.", "There is no folder at $path.")
            return
        }
        val id = UUID.randomUUID().toString().take(12)
        val label = folder.name.ifBlank { path }
        val entry = RepoEntry(
            id = id, name = label, url = path, branch = "", dirName = id, addedAt = System.currentTimeMillis(),
            source = FolderSource(path, git = false),
        )
        var skipped = emptyList<String>()
        addNew(
            entry,
            start = tr("يُستورد $label…", "Importing $label…"),
            cancelled = tr("أُلغي استيراد $label.", "Importing $label was cancelled."),
            failed = { tr("تعذّر استيراد المجلد: ", "Couldn't import the folder: ") + folderFailure(it) },
        ) { dir, say, stopped ->
            val r = FolderImport.import(
                FileNode(folder), dir, File(base, "imports/$id"), System.currentTimeMillis(),
                Progress({ p -> say(tr("يُستورد $label: $p", "Importing $label: $p")) }, stopped),
            )
            if (stopped()) {
                r.repo.close()
                throw CancellationException("cancelled")
            }
            say(tr("يُفتح $label…", "Opening $label…"))
            runCatching { r.repo.listDir(r.branch, "") }
            skipped = r.skipped
            r.repo to entry.copy(
                name = FolderImport.displayName(label, r.origin),
                branch = r.branch,
                remote = r.origin?.let { RemoteIdentity.parse(it) },
                source = FolderSource(path, git = r.git),
            )
        }
        if (skipped.isNotEmpty() && state.repo(id) != null) {
            message = tr("تُركت ${fileCount(skipped.size)} أكبر من 50 MB: ", "${fileCount(skipped.size)} larger than 50 MB left out: ") + skipped.take(3).joinToString("، ")
        }
    }

    /** سبب تعذّر استيراد مجلد أو تحديثه منه. */
    fun folderFailure(e: Throwable): String = when {
        e is FolderImport.FolderGone && e.notGit -> tr("لم يعد في المجلد مستودع git.", "The folder no longer holds a git repository.")
        e is FolderImport.FolderGone -> tr("المجلد غير موجود أو لا يُقرأ (نُقل، أو حُذف، أو نُزع قرصه).", "The folder is missing or can't be read (moved, deleted, or its drive removed).")
        else -> e.message ?: e.javaClass.simpleName
    }

    /**
     * يضيف [entry] بعد أن تنسخه [job] إلى مجلده: الاستنساخ من رابط واستيراد مجلد (P4.58). تقدّم يُرى، و«إلغاء»
     * يعيد الواجهة في الحال وما نزل يُحذف حين يتوقف العمل؛ وإن أُلغي من ينتظر لا يبقى التقدّم معلّقاً (P5.13).
     * [job] يعمل خارج خيط الواجهة، ويعيد النسخة والمدخل كما يُحفظ.
     */
    private suspend fun addNew(
        entry: RepoEntry,
        start: String,
        cancelled: String,
        failed: (Throwable) -> String,
        job: (dir: File, say: (String) -> Unit, stopped: () -> Boolean) -> Pair<GitRepo, RepoEntry>,
    ) {
        val id = entry.id
        cancelRequested = false
        cancellable = true
        progress = start
        val dir = RepoStorage.gitDir(base, entry)
        // يتوقف هذا العمل وحده عند الإلغاء، ولو بدأ غيره بعده
        var stop = false
        val say: (String) -> Unit = { text -> SwingUtilities.invokeLater { if (!stop) progress = text } }
        val work = abandoned.async { runCatching { job(dir, say) { stop || cancelRequested } } }
        val abandon = CompletableDeferred<Unit>().also { abandonClone = it }
        val result: Result<Pair<GitRepo, RepoEntry>>? = try {
            select {
                work.onAwait { it }
                abandon.onAwait { null }
            }
        } catch (e: CancellationException) {
            // من ينتظر أُلغي (أُغلق التطبيق): لا يبقى التقدّم معلّقاً، وما نزل يُحذف حين يتوقف العمل (P5.13)
            stop = true
            endProgress()
            cancelRequested = false
            work.invokeOnCompletion {
                runCatching { work.getCompleted().getOrNull()?.first?.close() }
                dir.deleteRecursively()
            }
            throw e
        } finally {
            abandonClone = null
        }
        stop = true
        endProgress()
        if (result == null) {
            // أُلغي: الواجهة تعود الآن، وما نزل يُحذف حين يتوقف العمل
            cancelRequested = false
            message = cancelled
            work.invokeOnCompletion {
                runCatching { work.getCompleted().getOrNull()?.first?.close() }
                dir.deleteRecursively()
            }
            return
        }
        result.onSuccess { (repo, added) ->
            opened[id] = repo
            update { it.copy(repos = it.repos + added.copy(lastFetchedAt = System.currentTimeMillis())) }
            select(id)
        }.onFailure {
            dir.deleteRecursively()
            message = if (cancelRequested || it is CancellationException) cancelled else failed(it)
        }
        cancelRequested = false
    }

    /**
     * يجلب جديد المستودع المختار، كزر «تحديث» في أندرويد وبسجلّ التحديث نفسه ([GitRepo.updateRecord]).
     * إن جاء بجديد أُعيد رسم المعروض، فيظهر شريط «تغيّر منذ قرأته» لملف تغيّر. المستودع الخاص يُحدَّث
     * بحساب GitHub.
     */
    suspend fun update() {
        val entry = selected ?: return
        if (progress != null) return
        cancelRequested = false
        cancellable = true
        progress = tr("يُحدَّث ${entry.name}…", "Updating ${entry.name}…")
        var done = false
        val result = try {
            fetchRecord(entry.id, unseen = false) { p -> SwingUtilities.invokeLater { if (!done) progress = tr("يُحدَّث ${entry.name}: $p", "Updating ${entry.name}: $p") } }
        } finally {
            // ولو أُلغي من ينتظر: لا يبقى شريط التقدّم (P5.13)
            done = true
            endProgress()
        }
        if (result.isFailure && cancelRequested) {
            cancelRequested = false
            message = tr("أُلغي تحديث ${entry.name}.", "Updating ${entry.name} was cancelled.")
            return
        }
        result.onSuccess { record ->
            if (record == null) {
                message = tr("${entry.name}: المستودع محدَّث.", "${entry.name}: the repository is up to date.")
                return@onSuccess
            }
            message = tr("${entry.name}: تغيّر ${fileCount(record.changedFiles)}.", "${entry.name}: ${fileCount(record.changedFiles)} changed.")
            if (selectedId != entry.id) return@onSuccess
            load()
            readChecked = null
            if (showHistory) loadHistory()
            revision++
        }.onFailure { message = tr("تعذّر التحديث: ", "Couldn't update: ") + gitFailure(it, entry.url, accountOf(entry)) }
        // بعد التحديث: ما بقي في طابور الإرسال يُرسل، ونقاشات GitHub تُقرأ من جديد
        if (result.isSuccess) {
            comments.resume()
            comments.read(entry.id)
        }
    }

    /**
     * «تحديث الكل» (P5.8): يجلب المستودعات واحداً بعد آخر، بتقدّم «N من M»، ويقف إن أُلغي. ما جاء لغير
     * المفتوح يبقى «جديداً» حتى يُفتح، كتحديث الخلفية؛ والمفتوح يُعاد رسمه. ثم رسالة واحدة بما حدث.
     */
    /** يحدّث المستودعات كلها، أو مستودعات المجلد [folderId] وحدها (P5.12، كأندرويد). */
    suspend fun updateAll(folderId: String? = null) {
        if (progress != null) return
        val ids = state.repos.filter { folderId == null || it.folder == folderId }.map { it.id }
        if (ids.isEmpty()) return
        cancelRequested = false
        cancellable = true
        var changed = 0
        var failed = 0
        var done = 0
        var over = false
        try {
            for ((i, id) in ids.withIndex()) {
                if (cancelRequested) break
                val name = state.repo(id)?.name ?: continue
                progress = tr("يُحدَّث ${i + 1} من ${ids.size}: $name…", "Updating ${i + 1} of ${ids.size}: $name…")
                val r = fetchRecord(id, unseen = id != selectedId) { p -> SwingUtilities.invokeLater { if (!over) progress = tr("يُحدَّث ${i + 1} من ${ids.size}: $name: $p", "Updating ${i + 1} of ${ids.size}: $name: $p") } }
                if (cancelRequested) break
                done++
                r.onSuccess { if (it != null) changed++ }.onFailure { failed++ }
                if (r.getOrNull() != null && id == selectedId) {
                    load()
                    readChecked = null
                    if (showHistory) loadHistory()
                    revision++
                }
            }
        } finally {
            // ولو أُلغي من ينتظر: لا يبقى شريط التقدّم (P5.13)
            over = true
            endProgress()
        }
        val stopped = cancelRequested
        cancelRequested = false
        message = listOfNotNull(
            if (stopped) tr("أُلغي التحديث بعد $done من ${ids.size}.", "Update cancelled after $done of ${ids.size}.") else tr("حُدِّث ${ids.size}.", "Updated ${ids.size}."),
            if (changed > 0) tr("جاء جديد لـ $changed.", "New changes in $changed.") else tr("لا جديد.", "Nothing new."),
            if (failed > 0) tr("تعذّر $failed.", "$failed failed.") else null,
        ).joinToString(" ")
        if (done > failed) comments.resume()
    }

    /** فروع المستودع الموجودة في نسخته، لتبديل الفرع (P5.8). */
    fun branchesOf(id: String): List<String> = runCatching { repoForId(id)?.branches() }.getOrNull().orEmpty()

    /**
     * يبدّل فرع المستودع، كما في أندرويد: ما يُعرض ويُعدّ ويُقارن بعده على الفرع الجديد، وسجلّ آخر تحديث
     * يُنسى لأنه لفرع آخر.
     */
    fun switchBranch(id: String, branch: String) {
        val entry = state.repo(id) ?: return
        if (entry.branch == branch) return
        update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(branch = branch, lastUpdate = null) else it }) }
        if (updateFiles?.repoId == id) updateFiles = null
        commits.forget(id)
        if (selectedId == id) select(id)
        message = tr("${entry.name}: الفرع الآن $branch.", "${entry.name}: the branch is now $branch.")
    }

    /** قفل لكل مستودع: لا يُجلب مستودع واحد مرتين معاً (باليد وفي الخلفية). */
    private val fetchLocks = ConcurrentHashMap<String, Mutex>()

    /**
     * يجلب المستودع ويسجّل ما جاء به في الحالة ([RepoEntry.lastUpdate])؛ يعيد السجلّ، أو null إن لم يأتِ
     * بجديد. [unseen]: جاء في الخلفية، فيبقى «جديداً» حتى يُفتح المستودع، والفحص التالي يضيف إليه
     * ([io.github.ehabshweiki.repolens.core.updateStart]). يُستدعى من خيط الواجهة.
     */
    suspend fun fetchRecord(id: String, unseen: Boolean, onProgress: ((String) -> Unit)? = null): Result<UpdateRecord?> {
        val repo = repoForId(id) ?: return Result.failure(IllegalStateException(tr("نسخة المستودع غير موجودة على هذا الجهاز.", "The repository's copy is not on this device.")))
        return fetchLocks.getOrPut(id) { Mutex() }.withLock {
            val entry = state.repo(id) ?: return@withLock Result.success(null)
            val updates = withContext(Dispatchers.IO) {
                runCatching {
                    val monitor = onProgress?.let { f -> Progress(f) { cancelRequested } }
                    val source = entry.source
                    // مستودع من مجلد على الجهاز: من المجلد، لا من الشبكة (P4.58)
                    if (source != null) FolderImport.refresh(repo, source, FileNode(File(source.location)), File(base, "imports/$id"), System.currentTimeMillis(), monitor).updates
                    else withGit(entry.url, accountOf(entry)) { creds -> repo.fetch(credentials = creds, monitor = monitor) }
                }
            }.getOrElse { return@withLock Result.failure(it) }
            // الحالة الآن، لا كما كانت قبل الجلب: ربما فُتح المستودع أو حُذف في الأثناء
            val latest = state.repo(id) ?: return@withLock Result.success(null)
            val record = withContext(Dispatchers.IO) {
                runCatching { repo.updateRecord(updates, latest.branch, latest.lastUpdate, System.currentTimeMillis(), unseen) }
            }.getOrElse { return@withLock Result.failure(it) }
            val now = System.currentTimeMillis()
            update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(lastFetchedAt = now, lastUpdate = record ?: it.lastUpdate) else it }) }
            // جاء في الخلفية جديد للمستودع المفتوح: قائمة مجلده من الفرع الجديد، والمعروض باقٍ كما هو حتى يُفتح
            if (unseen && record != null && selectedId == id) load()
            // اسمه على موقعه، مرة في اليوم: إن تغيّر يتبعه (P4.47)
            followRename(id)
            Result.success(record)
        }
    }

    /**
     * يسأل موقع المستودع [id] عن اسمه الآن، مرة في اليوم على الأكثر، بحسابه أو بلا رمز إن لم يكن له حساب (P4.47)،
     * كما في أندرويد. إن تغيّر صار رابطه وهويته واسمه الظاهر الجديدين، ورابط origin في نسخته، وبقي كل ما فيه.
     */
    private suspend fun followRename(id: String) {
        val entry = state.repo(id) ?: return
        val site = github.site(entry)
        val now = System.currentTimeMillis()
        if (!RepoRenames.due(entry, site, now) || site == null) return
        val remote = entry.remote ?: return
        val account = accountOf(entry)
        val fullName = withContext(Dispatchers.IO) {
            account?.let { a -> withAccount(a) { token -> HostApis.forAccount(a, token).fullName(remote.owner, remote.name) }?.getOrNull() }
                ?: HostApis.anonymous(site, endpoints)?.let { RepoRenames.ask(entry, it) }
        }
        update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(renameCheckedAt = now) else it }) }
        val after = fullName?.let { name -> state.repo(id)?.let { RepoRenames.follow(it, name) } } ?: return
        withContext(Dispatchers.IO) { runCatching { repoForId(id)?.setOriginUrl(after.url) } }
        update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(url = after.url, remote = after.remote, name = after.name) else it }) }
        val (old, new) = RepoRenames.describe(entry, after)
        message = tr("تغيّر اسم المستودع على موقعه: ${ltr(old)} صار ${ltr(new)}. تبعه رابطه واسمه، ولم يضع منه شيء.", "The repository was renamed on its site: ${ltr(old)} is now ${ltr(new)}. Its link and name were updated, and nothing was lost.")
    }

    /** المستودع فُتح: ما جاء في الخلفية لم يعد «جديداً»، كما في أندرويد. */
    fun markSeen(id: String) {
        if (state.repo(id)?.lastUpdate?.unseen != true) return
        update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(lastUpdate = it.lastUpdate?.copy(unseen = false)) else it }) }
    }

    // ───── ترتيب المستودعات ومجلداتها (P5.8) ─────

    /** المجلدات المفتوحة في الشريط الجانبي: مجلد المستودع المختار يُفتح معه. */
    var openFolders by mutableStateOf(setOf<String>())
        private set

    fun toggleRepoFolder(id: String) {
        openFolders = if (id in openFolders) openFolders - id else openFolders + id
    }

    /** المجلدات ثم المستودعات خارجها، والمستودعات داخل كل مجلد، بالترتيب المختار، كالصفحة الرئيسية في أندرويد. */
    fun repoList(): HomeList = RepoFolders.list(state, null, state.settings.repoSort, state.settings.repoSortAscending)

    fun reposIn(folder: String): List<RepoEntry> =
        RepoFolders.list(state, folder, state.settings.repoSort, state.settings.repoSortAscending).repos

    /** [repos] مجموعةً بحسابها إن كان الجمع مختاراً، وإلا مجموعة واحدة (P4.46)، كما في أندرويد. */
    fun repoGroups(repos: List<RepoEntry>): List<io.github.ehabshweiki.repolens.core.RepoGroup> {
        val s = state.settings
        return if (s.groupByAccount) io.github.ehabshweiki.repolens.core.RepoGroups.of(repos, state.accounts, s.repoSort, s.repoSortAscending)
        else listOf(io.github.ehabshweiki.repolens.core.RepoGroup(null, repos))
    }

    fun toggleGroupByAccount() {
        updateSettings { it.copy(groupByAccount = !it.groupByAccount) }
    }

    /** رابط المستودع للمشاركة: صفحته على موقعه، أو رابط استنساخه بلا اسم مستخدم (P4.46). */
    fun shareLink(entry: RepoEntry): String = io.github.ehabshweiki.repolens.core.RepoGroups.shareLink(entry, github.site(entry))

    /** اختيار الترتيب نفسه مرة أخرى يعكس اتجاهه، واختيار غيره يبدأ باتجاهه المعتاد، كما في أندرويد. */
    fun sortRepos(sort: RepoSort) {
        updateSettings { s ->
            if (s.repoSort == sort) s.copy(repoSortAscending = !s.repoSortAscending)
            else s.copy(repoSort = sort, repoSortAscending = RepoSorting.defaultAscending(sort))
        }
    }

    /** ينشئ مجلداً (اسم موجود يعيد مجلده)، وينقل إليه [moveRepo] إن طُلب. */
    fun createFolder(name: String, moveRepo: String? = null): String? {
        val (next, id) = RepoFolders.create(state, UUID.randomUUID().toString().take(12), name, System.currentTimeMillis())
        if (id == null) return null
        update { _ -> if (moveRepo != null) RepoFolders.move(next, moveRepo, id) else next }
        openFolders = openFolders + id
        return id
    }

    /** يغيّر اسم المجلد؛ اسم مجلد آخر لا يُقبل، ويُذكر ذلك. */
    fun renameFolder(id: String, name: String) {
        val other = RepoFolders.named(state, name)
        if (other != null && other.id != id) {
            message = tr("يوجد مجلد باسم «${other.name}».", "A folder named “${other.name}” already exists.")
            return
        }
        update { RepoFolders.rename(it, id, name) }
    }

    /** يزيل المجلد وحده: مستودعاته تعود إلى المستوى الأعلى. */
    fun deleteFolder(id: String) {
        update { RepoFolders.delete(it, id) }
        openFolders = openFolders - id
    }

    fun moveToFolder(repoId: String, folderId: String?) {
        update { RepoFolders.move(it, repoId, folderId) }
        if (folderId != null) openFolders = openFolders + folderId
    }

    // ───── ما تغيّر في آخر تحديث ─────

    /** ملفات آخر تحديث لمستودع: بين ما كان قبله ([from]) وما جاء به ([to]). */
    data class UpdateFiles(val repoId: String, val record: UpdateRecord, val files: List<FileChange>) {
        val from: String? get() = record.fromRev
        val to: String get() = record.toRev
    }

    /** ما تغيّر في آخر تحديث للمستودع، حين تُعرض قائمته في الشريط الجانبي. */
    var updateFiles by mutableStateOf<UpdateFiles?>(null)
        private set

    /** آخر تحديث للمستودع إن جاء بملفات على فرعه الحالي، كزر «تغيّر N ملفاً» في أندرويد. */
    fun lastUpdateOf(entry: RepoEntry): UpdateRecord? = entry.lastUpdate?.takeIf { it.changedFiles > 0 && it.branch == entry.branch }

    /** يعرض في الشريط الجانبي ملفات آخر تحديث للمستودع، ويعدّه مرئياً. */
    suspend fun openUpdate(id: String) {
        val entry = state.repo(id) ?: return
        val record = lastUpdateOf(entry) ?: return
        val repo = repoForId(id) ?: return
        val files = withContext(Dispatchers.IO) { runCatching { repo.changedFiles(record.fromRev, record.toRev, withStats = true) } }
            .getOrElse {
                message = tr("تعذّرت قراءة ما تغيّر: ${it.message ?: it.javaClass.simpleName}", "Couldn't read what changed: ${it.message ?: it.javaClass.simpleName}")
                return
            }
        if (selectedId != id) select(id)
        updateFiles = UpdateFiles(id, record, files)
        github.pane = DesktopGitHub.Pane.UPDATE
        markSeen(id)
    }

    /** ملف من ملفات التحديث مقارنةً بما كان قبله. */
    fun openUpdateFile(change: FileChange, newTab: Boolean = false) {
        val u = updateFiles ?: return
        val label = u.from?.let { tr("قبل التحديث (${it.take(7)})", "Before the update (${it.take(7)})") } ?: tr("لا أصل", "No base")
        val diff = FileCompare.ofChange(u.repoId, change, u.from, u.to, label)
        if (newTab) openInNewTab(diff) else navigate(diff)
    }

    /** يحذف المستودع من القائمة ومن القرص. */
    fun remove(id: String) {
        val entry = state.repo(id) ?: return
        opened.remove(id)?.close()
        // تبويباته تُغلق معه
        workspace = workspace.tabs.filter { t -> t.entries.any { it.location.repoId == id } }.fold(workspace) { w, t -> w.close(t.id) }
        update { it.copy(repos = it.repos.filterNot { r -> r.id == id }, workspace = workspace) }
        RepoStorage.gitDir(base, entry).deleteRecursively()
        RepoStorage.localDir(base, entry).deleteRecursively()
        // ملاحظاته وتعليقاته تُحذف معه، كما في أندرويد
        if (notes.any { it.repoId == id }) saveNotes(notes.filterNot { it.repoId == id })
        comments.forget(id)
        // الـ gist نفسه يبقى على GitHub؛ ما يُنسى هو أنه لهذا المستودع
        if (GistTargets.of(gistTargets, id) != null) {
            gistTargets = GistTargets.remove(gistTargets, id)
            gistStore.save(gistTargets)
        }
        if (updateFiles?.repoId == id) updateFiles = null
        commits.forget(id)
        if (selectedId == id) {
            selectedId = null
            entries = emptyList()
            localEntries = emptyList()
            tree = null
            treeKey = null
            clearView()
            if (tab != null) followTab() else state.repos.firstOrNull()?.let { select(it.id) }
        }
    }

    private fun clearView() {
        history = emptyList()
        treeOpen = emptySet()
        sinceRead = null
        comparing = null
        readChecked = null
    }

    fun select(id: String) {
        selectedId = id
        // آخر فتح: لترتيب المستودعات به (P5.8)، كما في أندرويد
        val now = System.currentTimeMillis()
        if (state.repo(id) != null) update { s -> s.copy(repos = s.repos.map { if (it.id == id) it.copy(lastOpenedAt = now) else it }) }
        state.repo(id)?.let { e -> RepoFolders.folderOf(state, e)?.let { f -> openFolders = openFolders + f.id } }
        dir = ""
        query = ""
        clearView()
        load()
        // كما في أندرويد: صفحة المستودع الأولى ملف README إن وُجد
        entries.firstOrNull { it.kind == EntryKind.FILE && it.name.equals("README.md", ignoreCase = true) }?.let { open(it.path) }
    }

    /** هل يظهر الملف [path] بتصفية الملفات المختارة ([FileFilters])، كما في أندرويد (P5.12)؟ */
    private fun shows(path: String): Boolean = state.settings.let { FileFilters.matches(it.fileFilter, it.customFilter, path) }

    /** التصفية الحالية، مفتاحاً لما يُقرأ بها (الشجرة). */
    private val filterKey: String get() = state.settings.let { "${it.fileFilter}:${it.customFilter}" }

    private fun load() {
        val entry = selected ?: return
        val repo = repoForId(entry.id)
        val s = state.settings
        // تصفية الملفات (P5.12): الملف يظهر إن طابق، والمجلد إن كان تحته مطابق، والوحدة الفرعية بلا تصفية وحدها
        val filtering = s.fileFilter != FileFilterMode.ALL
        val dirs = if (filtering && repo != null) FileFilters.foldersWithMatches(s.fileFilter, s.customFilter, runCatching { filesOf(entry, repo) }.getOrDefault(emptyList())) else null
        entries = repo?.listDir(entry.branch, dir).orEmpty()
            .filter { e ->
                when (e.kind) {
                    EntryKind.DIR -> dirs == null || e.path in dirs
                    EntryKind.SUBMODULE -> !filtering
                    else -> !filtering || shows(e.path)
                }
            }
            .sortedWith(compareBy<TreeEntry> { it.kind != EntryKind.DIR }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        val inGit = entries.mapTo(HashSet()) { it.path }
        localEntries = localFiles(entry.id)?.list(dir).orEmpty().filter { it.path !in inGit && (it.isDir || !filtering || shows(it.path)) }
            .sortedWith(compareBy<LocalEntry> { !it.isDir }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        if (repo == null) message = tr("نسخة المستودع غير موجودة على هذا الجهاز.", "The repository's copy is not on this device.")
        if (treeMode) loadTree()
    }

    // ───── الشجرة بجانب الملف ─────

    fun setTreeMode(on: Boolean) {
        updateSettings { it.copy(treePanel = on) }
        if (on) loadTree()
    }

    /** يبني شجرة الفرع (مرة لكل commit وتغيير في الملفات المحلية) ويفتح مجلدات الملف المعروض. */
    private fun loadTree() {
        val entry = selected ?: return
        val repo = repoForId(entry.id) ?: return
        val commit = runCatching { repo.repository.resolve(entry.branch)?.name }.getOrNull() ?: entry.branch
        val key = "${entry.id}@$commit#$localVersion#$filterKey"
        if (key != treeKey) {
            tree = FileTree(runCatching { filesOf(entry, repo) }.getOrDefault(emptyList()).filter(::shows), localFiles(entry.id)?.all().orEmpty().filter(::shows))
            treeKey = key
        }
        revealShown()
    }

    /** المجلدات فوق الملف المعروض تُفتح ليظهر فيها. */
    private fun revealShown() {
        if (!treeMode) return
        val path = shownPath ?: return
        if (location?.repoId != selectedId) return
        val up = FileTree.ancestors(path)
        if (!treeOpen.containsAll(up)) treeOpen = treeOpen + up
    }

    fun toggleFolder(path: String) {
        treeOpen = if (path in treeOpen) treeOpen - path else treeOpen + path
    }

    fun expandAll() {
        tree?.let { treeOpen = it.folders }
    }

    fun collapseAll() {
        treeOpen = emptySet()
    }

    /** ملف من الشجرة: يُفتح، أو يُكمل مقارنة ملفين تنتظره، أو يُفتح في تبويب جديد ([newTab]). */
    fun openTreeFile(f: TreeFile, newTab: Boolean = false) {
        val entry = selected ?: return
        when {
            comparing != null -> finishCompare(f.path, local = f.local)
            newTab -> openInNewTab(Location.File(entry.id, f.path, local = f.local))
            else -> navigate(Location.File(entry.id, f.path, local = f.local))
        }
    }

    // ───── الملفات المحلية ─────

    /** ملفات المستودع المحلية: تحت `local/` في مجلد البيانات، كما في أندرويد ([RepoStorage.localDir]). */
    fun localFiles(id: String): LocalFiles? =
        if (OpenedFiles.isOpened(id)) LocalFiles(RepoStorage.openedRoot(base)) else state.repo(id)?.let { LocalFiles(RepoStorage.localDir(base, it)) }

    /** الملف المحلي، وإلا ملف git على رأس الفرع: صورة يذكرها ملف محلي قد تكون في المستودع. */
    override fun readLocal(repoId: String, path: String, version: Int?): ByteArray? {
        // نسخة سابقة من ملف محلي (P4.50): هي وحدها، لا ملف git باسمها
        if (version != null) return localFiles(repoId)?.read(path, version)
        localFiles(repoId)?.read(path)?.let { return it }
        val entry = state.repo(repoId) ?: return null
        return runCatching { repoForId(repoId)?.readFile(entry.branch, path) }.getOrNull()
    }

    /**
     * ينسخ ملفات من الجهاز إلى المجلد المفتوح في المستودع، خارج git، كما في أندرويد: ملف باسم ملف محلي
     * موجود يصير نسخته الجديدة وتُحفظ التي قبله (P4.50)؛ واسم يأخذه مجلد أو ملف في git يُعطى رقماً، فلا
     * يُكتب فوق شيء ولا يُخفى ملف من git. ملف واحد يُفتح بعد نسخه.
     */
    suspend fun addLocal(sources: List<File>) {
        if (sources.isEmpty()) return
        val entry = selected ?: return
        val files = localFiles(entry.id) ?: return
        val at = dir
        val (added, failed) = withContext(Dispatchers.IO) {
            val git = repoForId(entry.id)
            val taken = { p: String ->
                files.isFile(p) || files.isDir(p) ||
                    (git != null && runCatching { git.pathType(entry.branch, p) != PathType.NONE }.getOrDefault(false))
            }
            val added = ArrayList<String>()
            val failed = ArrayList<String>()
            for (src in sources) {
                val name = LocalFiles.cleanName(src.name)
                if (name == null || !src.isFile) {
                    failed += src.name
                    continue
                }
                val same = LocalFiles.join(at, name)
                if (files.isFile(same)) {
                    if (runCatching { src.inputStream().use { files.addVersion(same, it) } }.isSuccess) added += same else failed += name
                    continue
                }
                val path = LocalFiles.freePath(at, name, taken)
                if (runCatching { src.inputStream().use { files.add(path, it) } }.isSuccess) added += path else failed += name
            }
            added to failed
        }
        if (added.isNotEmpty()) localVersion++
        if (selectedId == entry.id) load()
        when {
            failed.isNotEmpty() -> message = tr("تعذّرت إضافة: ${failed.joinToString("، ")}", "Could not add: ${failed.joinToString(", ")}")
            added.size == 1 -> navigate(Location.File(entry.id, added.single(), local = true))
            added.isNotEmpty() -> message = tr("أُضيفت ملفات محلية: ${added.size}", "Local files added: ${added.size}")
        }
        // تُحفظ على الجهاز أولاً، ثم يُختار أن تبقى عليه وحده أو تذهب إلى GitHub (P4.55)
        if (added.isNotEmpty() && canUpload(entry.id)) uploadAsk = UploadAsk(entry.id, added, added = true)
    }

    // ───── ملفات تُفتح من خارج التطبيق (P4.51) ─────

    /**
     * ملفات من الجهاز تُفتح في التطبيق: بالنقر المزدوج (ارتباط .md)، أو بسحبها إلى النافذة، أو بـ «فتح ملف…».
     * تُنسخ إلى الملفات المفتوحة ويُعرض آخرها، في تبويب جديد إن كان شيء معروضاً. ملف بالاسم نفسه فُتح قبلُ
     * يصير نسخته الجديدة (P4.50).
     */
    suspend fun openExternal(sources: List<File>) {
        val files = localFiles(OpenedFiles.REPO) ?: return
        val failed = ArrayList<String>()
        val opened = withContext(Dispatchers.IO) {
            sources.mapNotNull { src ->
                val name = OpenedFiles.nameFor(src.name)
                val path = name?.takeIf { src.isFile }?.let { n -> runCatching { src.inputStream().use { OpenedFiles.open(files, n, it) } }.getOrNull() }
                if (path == null) failed += src.name
                path
            }
        }
        localVersion++
        if (failed.isNotEmpty()) message = tr("تعذّر فتح: ${failed.joinToString("، ")}", "Could not open: ${failed.joinToString(", ")}")
        val last = opened.lastOrNull() ?: return
        if (location == null) navigate(OpenedFiles.location(last)) else openInNewTab(OpenedFiles.location(last))
    }

    /** ملفات أُفلتت على العارض: تصل من خيط Chromium، فتُفتح على خيط الواجهة. */
    override fun onFilesDropped(files: List<File>) {
        CoroutineScope(Dispatchers.Main).launch { openExternal(files) }
    }

    /** الملفات المفتوحة من خارج التطبيق، الأحدث أولاً. */
    fun openedFiles(): List<OpenedFile> = localFiles(OpenedFiles.REPO)?.let(OpenedFiles::list).orEmpty()

    /** مجلدات مستودع يُحفظ فيها ملف: مجلدات git على رأس الفرع ومجلدات ملفاته المحلية، والجذر أولاً. */
    fun repoFolders(repoId: String): List<String> {
        val entry = state.repo(repoId) ?: return emptyList()
        val git = runCatching { repoForId(repoId)?.allFiles(entry.branch) }.getOrNull().orEmpty()
        val local = localFiles(repoId)?.all().orEmpty()
        val dirs = HashSet<String>()
        for (p in git + local) {
            var d = p.substringBeforeLast('/', "")
            while (d.isNotEmpty() && dirs.add(d)) d = d.substringBeforeLast('/', "")
        }
        return listOf("") + dirs.sorted()
    }

    /**
     * «حفظ في مستودع…»: ينسخ الملف المفتوح [path] إلى المجلد [dir] في الملفات المحلية للمستودع [repoId]
     * ويفتحه هناك في تبويب جديد. ملف محلي بالاسم نفسه يصير نسخته الجديدة، واسم ملف في git يُعطى رقماً.
     */
    suspend fun saveOpenedTo(path: String, repoId: String, dir: String) {
        val files = localFiles(OpenedFiles.REPO) ?: return
        val entry = state.repo(repoId) ?: return
        val target = localFiles(repoId) ?: return
        val saved = withContext(Dispatchers.IO) {
            val git = repoForId(repoId)
            val inGit = { p: String -> git != null && runCatching { git.pathType(entry.branch, p) != PathType.NONE }.getOrDefault(false) }
            runCatching { OpenedFiles.saveTo(files, path, target, dir, inGit) }.getOrNull()
        }
        localVersion++
        if (saved == null) {
            message = tr("تعذّر حفظ: ${path.substringAfterLast('/')}", "Could not save: ${path.substringAfterLast('/')}")
            return
        }
        message = tr("حُفظ في ${entry.name} ملفاً محلياً.", "Saved to ${entry.name} as a local file.")
        openInNewTab(Location.File(repoId, saved, local = true))
        if (canUpload(repoId)) uploadAsk = UploadAsk(repoId, listOf(saved), added = true)
    }

    /** يزيل الملف المفتوح [path] ونسخه من التطبيق (لا يُمسّ الأصل)، ويغلق ما عرضه. */
    fun removeOpened(path: String) {
        if (localFiles(OpenedFiles.REPO)?.delete(path) != true) return
        localVersion++
        val t = tab ?: return
        val shown = location
        if (shown != null && OpenedFiles.isOpened(shown.repoId)) {
            if (t.canGoBack) back() else closeTab(t.id)
        }
    }

    /** النسخ السابقة من ملف محلي (P4.50)، الأقدم أولاً، ووقت الحالية. */
    fun localVersions(repoId: String, path: String): Pair<List<LocalVersion>, Long> {
        val files = localFiles(repoId) ?: return emptyList<LocalVersion>() to 0L
        return files.versions(path) to files.stamp(path, null)
    }

    /** يكتب [src] نسخةً جديدة من الملف المحلي [path] ويعرض الحالية، وتبقى التي قبله نسخةً سابقة (P4.50). */
    suspend fun addLocalVersion(repoId: String, path: String, src: File) {
        val files = localFiles(repoId) ?: return
        val (before, n) = withContext(Dispatchers.IO) {
            val before = files.current(path)
            before to runCatching { src.inputStream().use { files.addVersion(path, it) } }.getOrNull()
        }
        localVersion++
        message = when (n) {
            null -> tr("تعذّرت إضافة: ${src.name}", "Could not add: ${src.name}")
            before -> tr("مطابقة للنسخة الحالية: لم يُضف شيء.", "The same as the current version: nothing added.")
            else -> tr("أُضيفت النسخة $n، وحُفظت التي قبلها.", "Version $n added; the one before it is kept.")
        }
        if (n != null && n != before) navigate(Location.File(repoId, path, local = true))
    }

    /**
     * يقارن نسختين من الملف المحلي [path] (P4.50): [newer] (null للحالية) جهةً جديدة و[older] أصلاً،
     * كمقارنة ملفين، فيُبدَّل بينهما ويُفتح كلٌّ وحده.
     */
    fun compareLocalVersions(repoId: String, path: String, newer: Int?, older: Int) {
        // الفرع لا يعني الجهتين المحليتين؛ وللملفات المفتوحة من خارج التطبيق لا فرع أصلاً
        val branch = selected?.branch.orEmpty()
        FileCompare.diff(
            CompareSide(repoId, path, newer?.let(LocalFiles::versionRev), local = true),
            CompareSide(repoId, path, LocalFiles.versionRev(older), local = true),
            branch,
        )?.let(::navigate)
    }

    fun openLocal(e: LocalEntry, newTab: Boolean = false) {
        val entry = selected ?: return
        when {
            e.isDir -> goTo(e.path)
            comparing != null -> finishCompare(e.path, local = true)
            newTab -> openInNewTab(Location.File(entry.id, e.path, local = true))
            else -> navigate(Location.File(entry.id, e.path, local = true))
        }
    }

    /** يحذف ملفاً محلياً من الجهاز؛ والتبويب المعروض عليه يرجع خطوة، أو يُغلق إن لم يكن قبله شيء. */
    fun deleteLocal(path: String) {
        val entry = selected ?: return
        if (localFiles(entry.id)?.delete(path) != true) {
            message = tr("تعذّر حذف الملف المحلي.", "Couldn't delete the local file.")
            return
        }
        localVersion++
        val shown = location as? Location.File
        val t = tab
        if (t != null && shown != null && shown.local && shown.repoId == entry.id && shown.path == path) {
            if (t.canGoBack) back() else closeTab(t.id)
        }
        load()
        message = tr("حُذف الملف المحلي ${path.substringAfterLast('/')}.", "Deleted the local file ${path.substringAfterLast('/')}.")
    }

    // ───── إضافة الملفات إلى المستودع على GitHub (P4.55) ─────

    /** طلب إرسال ملفات محلية إلى GitHub، كما في أندرويد: [paths] مختارة أولاً، و[added] أنها أُضيفت للتو. */
    data class UploadAsk(val repoId: String, val paths: List<String>, val added: Boolean = false)

    /** نافذة الإرسال المعروضة الآن، أو null. */
    var uploadAsk by mutableStateOf<UploadAsk?>(null)

    /** المستودعات التي تُرسل منها ملفات الآن. */
    var uploading by mutableStateOf(setOf<String>())
        private set

    /** المستودع على GitHub وله حساب GitHub: تُرسل إليه ملفاته المحلية. */
    fun canUpload(repoId: String): Boolean = state.repo(repoId)?.let { it.remote != null && gitHubAccountOf(it) != null } == true

    fun askUpload(repoId: String, paths: List<String>, added: Boolean = false) {
        if (!canUpload(repoId)) {
            say(tr("إرسال الملفات إلى المستودع يحتاج حسابه على GitHub.", "Sending files to the repository needs its GitHub account."), tr("الحساب", "Account")) { accountFor = repoId }
            return
        }
        uploadAsk = UploadAsk(repoId, paths, added)
    }

    /** كل الملفات المحلية في [repoId] بمساراتها. */
    fun localPaths(repoId: String): List<String> = localFiles(repoId)?.all().orEmpty()

    /** ما كان من [paths] في فرع المستودع: رسالته «Update» لا «Add». */
    suspend fun inBranch(repoId: String, paths: List<String>): Set<String> = withContext(Dispatchers.IO) {
        val entry = state.repo(repoId) ?: return@withContext emptySet()
        val git = repoForId(repoId) ?: return@withContext emptySet()
        paths.filterTo(HashSet()) { runCatching { git.blobId(entry.branch, it) != null }.getOrDefault(false) }
    }

    /** ما يسمح به GitHub لحساب المستودع: طلب سحب، وcommit مباشر على فرعه. */
    suspend fun uploadOptions(repoId: String): Result<UploadOptions> = withContext(Dispatchers.IO) {
        val entry = state.repo(repoId)
        val remote = entry?.remote ?: return@withContext Result.failure(IllegalStateException("not on GitHub"))
        withGitHub(entry) { api -> RepoUpload(api).options(remote, entry.branch) } ?: Result.failure(IllegalStateException("no GitHub account"))
    }

    /** سبب لا يُرسل معه شيء إلى فرع [branch]، كما في أندرويد. */
    fun uploadProblem(e: Throwable, branch: String): String {
        val github = e as? GitHubException
        return when {
            e is UploadException -> when (e.problem) {
                UploadProblem.BAD_FILES -> tr("لا ملف يُرسل، أو اسم لا يحمله مستودع.", "No file to send, or a name a repository cannot hold.")
                UploadProblem.NOTHING_CHANGED -> tr("الملفات على $branch كما هي: لا شيء يُرسل.", "The files are already on $branch as they are: nothing to send.")
                UploadProblem.CHANGED_ON_SITE -> e.paths.joinToString("، ") { it.substringAfterLast('/') }.let { names ->
                    tr("تغيّر على GitHub بعد آخر تحديث: $names. لم يُكتب فوقه شيء: حدّث المستودع لتراه أولاً.", "Changed on GitHub since the last refresh: $names. Nothing was written over it: refresh to see it first.")
                }
                UploadProblem.BRANCH_REFUSED -> tr("لم يحرّك GitHub الفرع: تحرّك في الأثناء، أو هو محمي. حدّث المستودع، أو افتح طلب سحب.", "GitHub did not move the branch: it moved meanwhile, or it is protected. Refresh, or open a pull request.")
                UploadProblem.FORK_REFUSED -> refusal(e.cause).let {
                    tr("لم ينشئ GitHub نسخة متفرعة لهذا الدخول (يطلب: $it). تُنشأ من صفحته على GitHub، ثم يُعاد الإرسال.", "GitHub did not create a fork for this sign-in (it asks for: $it). Fork it from its page on GitHub, then send again.")
                }
                UploadProblem.FORK_NOT_WRITABLE -> forkName(e.url).let {
                    tr(
                        "لا يكتب الحساب في نسخته المتفرعة $it. تطبيق GitHub: يُثبَّت عليها أيضاً (أو على كل المستودعات) بصلاحية Contents: Read and write. الرمز الدقيق: تُضاف إلى مستودعاته بالصلاحية نفسها. الرمز الكلاسيكي: نطاق repo أو public_repo.",
                        "The account may not write in its fork $it. GitHub app: install it on the fork too (or on all repositories) with Contents: Read and write. Fine-grained token: add the fork to its repositories with the same permission. Classic token: the repo or public_repo scope.",
                    )
                }
                UploadProblem.FORK_NOT_READY -> forkName(e.url).let { tr("النسخة المتفرعة الجديدة $it لم تجهز بعد: يُعاد الإرسال بعد دقيقة.", "The new fork $it is not ready yet: send again in a minute.") }
                UploadProblem.NOT_TEXT -> e.paths.joinToString("، ") { it.substringAfterLast('/') }.let { tr("لا يحمل gist إلا النص: $it.", "A gist holds text only: $it.") }
            }
            // صلاحية أخرى غير Contents (فتح طلب السحب): تُسمّى كما طلبها GitHub
            github?.kind == GitHubErrorKind.FORBIDDEN && github.requiredPermission?.contains("contents") == false ->
                tr("لا يُسمح للحساب بهذا هنا. يطلب GitHub الصلاحية: ${github.requiredPermission}.", "The account may not do this here. GitHub asks for the permission: ${github.requiredPermission}.")
            github?.kind == GitHubErrorKind.FORBIDDEN -> tr(
                "لا يكتب الحساب الملفات هنا. تطبيق GitHub: يمنحه صاحبه صلاحية Contents: Read and write، ثم تقبلها على GitHub. الرمز الدقيق: Repository permissions ← Contents: Read and write. الرمز الكلاسيكي: نطاق repo.",
                "The account may not write files here. GitHub app: its owner gives it Contents: Read and write, then you accept it on GitHub. Fine-grained token: Repository permissions → Contents: Read and write. Classic token: the repo scope.",
            )
            // بلا حق الكتابة يجيب GitHub «غير موجود» لا «ممنوع»
            github?.kind == GitHubErrorKind.NOT_FOUND -> tr("لم يجد GitHub المستودع للكتابة: الحساب يقرؤه فقط.", "GitHub did not find the repository for writing: the account may only read it.")
            github?.kind == GitHubErrorKind.NETWORK -> tr("لا اتصال بـ GitHub.", "No connection to GitHub.")
            github?.kind == GitHubErrorKind.RATE_LIMITED -> tr("تجاوز الحساب حدّ الطلبات على GitHub؛ يُعاد بعد قليل.", "The account hit GitHub's rate limit; try again shortly.")
            else -> e.message ?: e.javaClass.simpleName
        }
    }

    /** ما طلبه GitHub حين رفض (الصلاحية إن سمّاها)، أو رسالته. */
    private fun refusal(e: Throwable?): String = (e as? GitHubException)?.requiredPermission ?: e?.message ?: "?"

    /** «owner/name» من صفحة مستودع على GitHub. */
    private fun forkName(url: String?): String = url?.trimEnd('/')?.split('/')?.takeLast(2)?.joinToString("/").orEmpty()

    /**
     * يرسل الملفات المحلية [paths] إلى فرع المستودع بـ [mode] في commit واحد رسالته [text]، كما في أندرويد. بعد
     * الـ commit المباشر يُحدَّث المستودع، وإن طُلب [removeAfter] تُحذف النسخ المحلية التي صار في الفرع مثلها تماماً.
     */
    suspend fun sendLocalFiles(repoId: String, paths: List<String>, mode: UploadMode, text: String, removeAfter: Boolean) {
        val entry = state.repo(repoId) ?: return
        val remote = entry.remote ?: return
        val local = localFiles(repoId) ?: return
        if (paths.isEmpty() || repoId in uploading) return
        uploadAsk = null
        uploading = uploading + repoId
        message = tr("تُرسل الملفات إلى GitHub: ${paths.size}", "Files being sent to GitHub: ${paths.size}")
        val result = withContext(Dispatchers.IO) {
            val prepared = LocalUpload.prepare(local, repoForId(repoId), entry.branch, paths)
            val msg = text.ifBlank { UploadNames.message(prepared.files.map { it.path }, prepared.existing) }
            withGitHub(entry) { api -> RepoUpload(api).send(remote, entry.branch, prepared.files, mode, msg, seenHead = prepared.seenHead, seen = prepared.seen) }
                ?: Result.failure(IllegalStateException("no GitHub account"))
        }
        uploading = uploading - repoId
        val done = result.getOrElse { e ->
            val problem = (e as? UploadException)?.problem
            when {
                (e as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED -> gitHubAccountOf(entry)?.let(::signedOutBySite)
                (e as? GitHubException)?.kind == GitHubErrorKind.FORBIDDEN -> say(uploadProblem(e, entry.branch), tr("الحسابات", "Accounts")) { accountFor = repoId }
                problem == UploadProblem.CHANGED_ON_SITE || problem == UploadProblem.BRANCH_REFUSED ->
                    say(uploadProblem(e, entry.branch), tr("تحديث", "Refresh")) { CoroutineScope(Dispatchers.Main).launch { if (selectedId == repoId) update() } }
                // لا نسخة متفرعة ولم ينشئها GitHub: تُنشأ من صفحته، ثم يُعاد الإرسال
                e is UploadException && problem == UploadProblem.FORK_REFUSED && e.url != null -> {
                    val page = e.url!!
                    say(uploadProblem(e, entry.branch), tr("إنشاؤها على GitHub", "Fork on GitHub")) { browse(page) }
                }
                problem == UploadProblem.FORK_NOT_WRITABLE -> say(uploadProblem(e, entry.branch), tr("الحسابات", "Accounts")) { accountFor = repoId }
                else -> message = uploadProblem(e, entry.branch)
            }
            return
        }
        val pull = done.pull
        val fork = done.fork?.let { "${it.owner}/${it.name}" }
        if (pull != null) {
            val n = pull.number ?: 0
            val text = when {
                fork == null -> tr("فُتح طلب السحب #$n في ${entry.name}.", "Pull request #$n opened in ${entry.name}.")
                done.forkCreated -> tr("أُنشئت النسخة المتفرعة $fork، وفُتح منها طلب السحب #$n في ${entry.name}.", "Fork $fork created, and pull request #$n opened from it in ${entry.name}.")
                else -> tr("فُتح طلب السحب #$n في ${entry.name} من النسخة المتفرعة $fork.", "Pull request #$n opened in ${entry.name} from the fork $fork.")
            }
            say(text, tr("فتح", "Open")) { browse(pull.url) }
            return
        }
        // الفرع في النسخة، ولم يفتح GitHub طلب السحب لهذا الدخول: يُفتح من صفحة المقارنة
        val compare = done.compareUrl
        if (fork != null && compare != null) {
            val why = refusal(done.pullRefused)
            say(
                tr(
                    "الملفات على الفرع ${done.branch} في $fork، ولم يفتح GitHub طلب السحب لهذا الدخول ($why). تفتحه صفحة المقارنة هناك.",
                    "The files are on the branch ${done.branch} in $fork, and GitHub did not open the pull request for this sign-in ($why). The comparison page opens it there.",
                ),
                tr("فتح", "Open"),
            ) { browse(compare) }
            return
        }
        message = tr("أُضيف commit إلى ${done.branch}: ${done.commit.take(7)}. تُحدَّث النسخة…", "Committed to ${done.branch}: ${done.commit.take(7)}. Refreshing the copy…")
        // ما أُرسل يصل بالتحديث، ثم تُحذف نسخه المحلية إن طُلب
        val fetched = fetchRecord(repoId, unseen = repoId != selectedId)
        if (fetched.isFailure) {
            message = tr("أُرسل الـ commit، وتعذّر تحديث النسخة: ", "The commit was sent, and the copy could not be refreshed: ") + gitFailure(fetched.exceptionOrNull()!!, entry.url, accountOf(entry))
            return
        }
        var kept = 0
        if (removeAfter) {
            val git = repoForId(repoId)
            val removed = if (git == null) emptyList() else withContext(Dispatchers.IO) { LocalUpload.removeSent(local, git, entry.branch, paths) }
            kept = paths.size - removed.size
            localVersion++
            val shown = location as? Location.File
            if (shown != null && shown.local && shown.repoId == repoId && shown.path in removed) replace(Location.File(repoId, shown.path))
        }
        if (selectedId == repoId) {
            load()
            revision++
        }
        message = if (kept > 0) tr("أُضيف commit إلى ${done.branch}، وبقيت نسخ محلية تختلف عمّا في الفرع: $kept", "Committed to ${done.branch}; local copies kept, as they differ from the branch: $kept")
        else tr("أُضيف commit إلى ${done.branch}: ${done.commit.take(7)}.", "Committed to ${done.branch}: ${done.commit.take(7)}.")
    }

    // ───── إرسال الملفات المحلية إلى gist خارج المستودع (P4.56) ─────

    /** الـ gist الذي أُرسلت إليه ملفات [repoId] من قبل، أو null. */
    fun gistTarget(repoId: String): GistTarget? = GistTargets.of(gistTargets, repoId)

    /** الوصف المقترح لـ gist [repoId]: وصفه السابق، أو «Local files of owner/name». */
    fun gistDescription(repoId: String): String {
        val entry = state.repo(repoId)
        val name = entry?.remote?.takeIf { it.isGitHub }?.let { "${it.owner}/${it.name}" } ?: entry?.name.orEmpty()
        return gistTarget(repoId)?.description?.takeIf { it.isNotBlank() } ?: GistNames.description(name)
    }

    /** ما لا يُرسل من [paths] إلى gist، وسببه. */
    suspend fun gistUnfit(repoId: String, paths: List<String>): Map<String, GistUnfit> = withContext(Dispatchers.IO) {
        localFiles(repoId)?.let { GistNames.unfitLocal(it, paths) }.orEmpty()
    }

    /** يرسل الملفات المحلية [paths] إلى gist المستودع، كما في أندرويد: ينشئه أول مرة، ويحدّثه بعدها، والملفات تبقى. */
    suspend fun sendToGist(repoId: String, paths: List<String>, description: String, public: Boolean) {
        val entry = state.repo(repoId) ?: return
        val local = localFiles(repoId) ?: return
        if (paths.isEmpty() || repoId in uploading) return
        uploadAsk = null
        uploading = uploading + repoId
        message = tr("تُرسل الملفات إلى GitHub: ${paths.size}", "Files being sent to GitHub: ${paths.size}")
        val target = gistTarget(repoId)
        val about = description.ifBlank { gistDescription(repoId) }
        val result = withContext(Dispatchers.IO) {
            val files = paths.distinct().mapNotNull { p -> local.read(p)?.let { UploadFile(p, it) } }
            withGitHub(entry) { api -> GistUpload(api).send(repoId, target, about, files, public) }
                ?: Result.failure(IllegalStateException("no GitHub account"))
        }
        uploading = uploading - repoId
        val done = result.getOrElse { e ->
            when {
                (e as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED -> gitHubAccountOf(entry)?.let(::signedOutBySite)
                (e as? GitHubException)?.kind == GitHubErrorKind.FORBIDDEN -> say(uploadProblem(e, entry.branch), tr("الحسابات", "Accounts")) { accountFor = repoId }
                else -> message = uploadProblem(e, entry.branch)
            }
            return
        }
        gistTargets = GistTargets.put(gistTargets, done.target)
        withContext(Dispatchers.IO) { gistStore.save(gistTargets) }
        val n = done.sent.size
        val text = if (done.replaced) tr("لم يُجد الـ gist السابق لهذا الحساب، فحمل الملفات gist جديد: $n", "The earlier gist was not found for this account, so a new gist holds the files: $n")
        else tr("أُرسلت الملفات إلى الـ gist: $n. نسخها على الجهاز باقية.", "Files sent to the gist: $n. Their copies on this device stay.")
        say(text, tr("فتح", "Open")) { browse(done.target.url) }
    }

    // ───── الملاحظات السريعة ─────

    /**
     * تُكتب ملاحظات على المعروض: نص منسّق أو شيفرة من git، ملفاً أو الجهة الجديدة من مقارنة لم يُحذف
     * ملفها. الملف المحلي لا نسخة له تُتبَّع فيها، كما في أندرويد.
     */
    val notable: Boolean
        get() {
            val kind = shownKind ?: return false
            if (kind == FileKind.IMAGE || kind == FileKind.BINARY) return false
            return when (val l = location) {
                is Location.File -> !l.local
                is Location.Diff -> !l.deleted && !l.localNew
                else -> false
            }
        }

    /** ملاحظات الملف المعروض (مساره في المقارنة مسار جهتها الجديدة)، الأقدم أولاً. */
    val fileNotes: List<Note>
        get() {
            val l = location ?: return emptyList()
            val path = shownPath ?: return emptyList()
            val repoId = l.repoId ?: return emptyList()
            // ومعها ملاحظات الآخرين من روابط المشاركة: للقراءة فقط، باسم كاتبها (P4.52)
            return notes.filter { it.repoId == repoId && it.path == path } + notesSync.sharedFor(repoId, path, notes)
        }

    private fun saveNotes(list: List<Note>) {
        notes = list
        noteStore.save(list)
        notesSync.changed(list)
    }

    /** الملاحظات بعد مزامنة: تُحفظ، ولا تطلب مزامنة أخرى. */
    internal fun replaceNotes(list: List<Note>) {
        if (list == notes) return
        notes = list
        noteStore.save(list)
    }

    /** ملاحظة جديدة على العبارة [sel] من النسخة المعروضة. يعيد اسم العبارة لتبقى مظلَّلة في العارض. */
    fun startNote(sel: NoteSelection): String? {
        val c = shownCommit ?: return null
        if (!notable) return null
        noteDraft = NoteDraft(sel, null, c)
        return NoteDraft.FIRST
    }

    /** تعديل ملاحظة محفوظة: نصها، وعباراتها تُزال أو تُضاف إليها. */
    fun editNote(n: Note) {
        noteDraft = NoteDraft(null, n, shownCommit)
    }

    /** عبارة أخرى محدَّدة في المعروض تُضاف إلى الملاحظة التي تُكتب؛ يعود باسمها، أو null إن كانت فيها. */
    fun addNotePhrase(sel: NoteSelection): String? {
        val d = noteDraft ?: return null
        val c = shownCommit ?: return null
        if (d.has(sel)) return null
        return d.add(sel, c)
    }

    /** تُزال عبارة من الملاحظة التي تُكتب؛ يعود باسمها في العارض إن كانت مظلَّلة لم تُحفظ. */
    fun removeNotePhrase(index: Int): String? {
        val d = noteDraft ?: return null
        val p = d.parts.getOrNull(index) ?: return null
        d.parts.removeAt(index)
        return p.key
    }

    fun cancelNote() {
        noteDraft = null
    }

    /** يحفظ الملاحظة التي تُكتب: جديدة بعباراتها وتاريخ واحد، أو المعدَّلة بتاريخ تعديلها. */
    fun saveNote(now: Long = System.currentTimeMillis()): Note? {
        val d = noteDraft ?: return null
        val body = d.body.trim()
        val parts = d.parts.map { it.part }
        if (body.isEmpty() || parts.isEmpty()) return null
        val repoId = location?.repoId ?: return null
        val path = shownPath ?: return null
        val e = d.editing
        val note = if (e != null) e.edited(body, parts, now, shownCommit?.takeIf { it != LocalFiles.REV })
        else Note.create(UUID.randomUUID().toString().take(12), repoId, path, parts, body, now)
        saveNotes(if (notes.any { it.id == note.id }) notes.map { if (it.id == note.id) note else it } else notes + note)
        noteDraft = null
        message = if (e != null) tr("عُدّلت الملاحظة.", "Note updated.") else tr("حُفظت الملاحظة على هذا الجهاز.", "Note saved on this device.")
        return note
    }

    /** مراحل النص الذي كُتبت عليه كل عبارة من [note] حتى رأس فرع المستودع (P4.51)؛ null إن لم يوجد المستودع. */
    /**
     * ترتيب كل commit على فرع المستودع [repoId] (P4.53)، لتذكره الملاحظات مع رمزه. فارغ في استنساخ سطحي:
     * يبدأ العدّ من حدّه فيكون مضلِّلاً.
     */
    suspend fun commitNumbers(repoId: String): Map<String, Int> = withContext(Dispatchers.IO) {
        val entry = state.repo(repoId) ?: return@withContext emptyMap()
        val git = repoForId(repoId) ?: return@withContext emptyMap()
        if (git.isShallow) emptyMap() else runCatching { git.commitNumbers(entry.branch) }.getOrDefault(emptyMap())
    }

    suspend fun noteStages(note: Note): List<List<NoteStage>?>? = withContext(Dispatchers.IO) {
        val entry = state.repo(note.repoId) ?: return@withContext null
        val git = repoForId(note.repoId) ?: return@withContext null
        runCatching { NoteStages.of(note, git, entry.branch) }.getOrNull()
    }

    fun deleteNote(id: String) {
        if (notes.none { it.id == id }) return
        saveNotes(notes.filterNot { it.id == id })
        // يُحذف من الأجهزة الأخرى ومن المشاركات في المزامنة التالية (P4.52)
        notesSync.deleted(id)
        message = tr("حُذفت الملاحظة.", "Note deleted.")
    }

    /** أيّ الملاحظات يُرسم في المقارنة: على نص بقي، أو على نص تغيّر أو حُذف، أو كلاهما. */
    fun setNoteFilter(f: NoteFilter) = updateSettings { it.copy(noteFilter = f) }

    /**
     * ما يرسمه العارض من ملاحظات [list] في النسخة المعروضة ([NotePlacement.viewerList]): كل عبارة في
     * سطورها، أو فيما حلّ محلها إن تغيّرت. يقرأ git، فيُستدعى خارج خيط الواجهة.
     */
    fun placeNotes(list: List<Note>): JsonArray? {
        val repoId = location?.repoId ?: return null
        val path = shownPath ?: return null
        val c = shownCommit ?: return null
        val repo = repoForId(repoId)
        val placed = NotePlacement.place(list, c) { rev -> repo?.readFile(rev, path)?.toString(Charsets.UTF_8) }
        return NotePlacement.viewerList(placed)
    }

    // ───── التصدير ─────

    /** المعروض يُصدَّر إن كان نصاً منسّقاً أو شيفرة، ملفاً أو مقارنة ([PageExport.exportable]). */
    val canExport: Boolean get() = location != null && !OpenedFiles.isOpened(location?.repoId) && PageExport.exportable(shownKind)

    /** اسم الملف المقترح للصفحة المصدَّرة ([PageExport.fileName])؛ بلا تفاصيل المستودع لا فرع فيه ولا commit. */
    fun exportName(details: Boolean): String? {
        val loc = location ?: return null
        val entry = state.repo(loc.repoId) ?: return null
        return PageExport.fileName(loc, entry.branch, details)
    }

    /**
     * طلب التصدير للعارض ([PageExport.request]) بنصوص سطح المكتب: تفاصيل المستودع لا تُضمَّن إلا بإذن
     * ([details])، وشكل المقارنة [layout] («inline» أو «split»). يقرأ git، فيُستدعى خارج خيط الواجهة.
     */
    fun exportRequest(details: Boolean, layout: String?): JsonObject? {
        val loc = location ?: return null
        val entry = state.repo(loc.repoId) ?: return null
        return PageExport.request(repoForId(entry.id), entry, loc, PageExport.title(loc), rtl = !Lang.english, details, layout, if (Lang.english) "en" else "ar", exportLabels())
    }

    /**
     * يصدّر المعروض صفحةً إلى [file]: يبني الطلب، ويأخذ الصفحة من [page] (العارض: `ChromiumViewer.export`)
     * ويكتبها. يعيد true إن كُتبت.
     */
    suspend fun export(details: Boolean, layout: String?, file: File, page: suspend (JsonObject) -> String): Boolean {
        val ok = runCatching {
            val request = withContext(Dispatchers.IO) { exportRequest(details, layout) } ?: error("nothing shown")
            val html = page(request)
            withContext(Dispatchers.IO) { file.writeText(html, Charsets.UTF_8) }
        }.isSuccess
        // النقر على رسالة الحفظ يفتح الصفحة في المتصفح (P4.36)
        if (ok) say(tr("حُفظت الصفحة في ${file.path}", "Page saved to ${file.path}"), tr("فتح", "Open"), tap = true) { openFile(file) }
        else message = tr("تعذّر تصدير الصفحة. حاول مرة أخرى.", "The page could not be exported. Try again.")
        return ok
    }

    fun enter(e: TreeEntry) {
        when (e.kind) {
            EntryKind.DIR -> goTo(e.path)
            // في انتظار الملف الآخر لمقارنة ملفين: اختيار ملف يُكمل المقارنة بدل فتحه
            EntryKind.FILE, EntryKind.SYMLINK -> if (comparing != null) finishCompare(e.path) else open(e.path)
            EntryKind.SUBMODULE -> message = tr("مستودع فرعي (submodule): لا يُعرض داخله.", "Submodule: its contents are not shown.")
        }
    }

    fun goTo(path: String) {
        dir = path
        query = ""
        load()
    }

    fun up() {
        if (dir.isEmpty()) return
        goTo(dir.substringBeforeLast('/', ""))
    }

    fun open(path: String, anchor: String? = null, line: Int? = null, find: String? = null) {
        val entry = selected ?: return
        navigate(Location.File(entry.id, path, anchor = anchor, line = line, find = find))
    }

    /** يفتح موضعاً بعد المعروض في تبويبه، ويُحذف ما كان بعده في التقدّم (كالمتصفح). */
    fun navigate(location: Location) {
        val t = tab
        workspace = if (t == null) workspace.open(Tab.new(newTabId(), location)) else workspace.update(t.id) { it.push(location) }
        moved()
    }

    /** يبدّل المعروض في مكانه دون موضع جديد في الرجوع، كالتبديل بين المنسّق والنص (P4.34). */
    fun replace(location: Location) {
        val t = tab ?: return navigate(location)
        workspace = workspace.update(t.id) { it.replace(location) }
        moved()
    }

    /** يفتح موضعاً في تبويب جديد بعد المعروض (Ctrl+نقرة، أو + في شريط التبويبات). */
    fun openInNewTab(location: Location) {
        workspace = workspace.open(Tab.new(newTabId(), location))
        followTab()
        moved()
    }

    fun openFileInNewTab(path: String, local: Boolean = false) {
        val entry = selected ?: return
        openInNewTab(Location.File(entry.id, path, local = local))
    }

    fun back() {
        val t = tab?.takeIf { it.canGoBack } ?: return
        workspace = workspace.update(t.id) { it.back() }
        moved()
    }

    fun forward() {
        val t = tab?.takeIf { it.canGoForward } ?: return
        workspace = workspace.update(t.id) { it.forward() }
        moved()
    }

    fun activateTab(id: String) {
        if (tab?.id == id) return
        workspace = workspace.select(id)
        followTab()
        moved()
    }

    fun closeTab(id: String) {
        workspace = workspace.close(id)
        followTab()
        moved()
    }

    /** يغلق كل التبويبات إلا [id]، ويعرضه. */
    fun closeOtherTabs(id: String) {
        workspace.tabs.filter { it.id != id }.forEach { workspace = workspace.close(it.id) }
        workspace = workspace.select(id)
        followTab()
        moved()
    }

    /** التبويب التالي (1) أو السابق (-1)، دائرياً. */
    fun stepTab(delta: Int) {
        val n = workspace.tabs.size
        if (n < 2) return
        activateTab(workspace.tabs[(workspace.active + delta).mod(n)].id)
    }

    /** المستودع المختار والمجلد المعروض يتبعان التبويب المعروض إن كان لمستودع آخر. */
    private fun followTab() {
        val loc = location ?: return
        val id = loc.repoId ?: return
        // ملف فُتح من خارج التطبيق (P4.51): لا مستودع له، فيبقى المختار في القائمة كما هو
        if (OpenedFiles.isOpened(id)) return
        if (id == selectedId && entries.isNotEmpty()) return
        selectedId = id
        dir = shownPath?.substringBeforeLast('/', "").orEmpty()
        query = ""
        clearView()
        load()
    }

    private fun moved() {
        sinceRead = null
        // ملاحظة لم تُحفظ تُترك مع الصفحة التي كُتبت عليها
        noteDraft = null
        revealShown()
        if (showHistory) loadHistory()
        // التبويبات تُحفظ عند كل انتقال؛ موضع التمرير يُحفظ معها في الانتقال التالي
        update { it.copy(workspace = workspace) }
    }

    // ───── البحث ─────

    /**
     * يبحث في المجلد المفتوح من رأس الفرع: بالاسم ([PathSearch]) أو في نص الملفات ([GitRepo.searchText])، بخيارات
     * البحث المحفوظة. إلغاء من استدعاه (كتابة حرف آخر) يوقف البحث في النص بين الملفات.
     */
    suspend fun search() {
        val entry = selected ?: return
        val q = query.trim()
        if (q.isEmpty()) {
            pathFound = null
            textFound = null
            searchError = null
            return
        }
        val repo = repoForId(entry.id) ?: return
        val mode = searchMode
        val at = dir
        val options = state.settings.searchOptions
        searching = true
        try {
            val result: Any = withContext(Dispatchers.IO) {
                val scope = this
                // بتصفية الملفات المختارة، كما في أندرويد (P5.12)
                if (mode == SearchMode.NAMES) {
                    PathSearch.find(filesOf(entry, repo).filter(::shows), dir = at, query = q)
                } else {
                    val matcher = TextMatcher(q, options)
                    matcher.error ?: repo.searchText(entry.branch, at, matcher, include = ::shows, cancelled = { !scope.isActive })
                }
            }
            when (result) {
                is PathFound -> { pathFound = result; textFound = null; searchError = null }
                is TextFound -> { textFound = result; pathFound = null; searchError = null }
                else -> { searchError = result.toString(); textFound = null; pathFound = null }
            }
        } catch (_: SearchCancelled) {
            // استعلام أحدث حلّ محله
        } finally {
            searching = false
        }
    }

    private fun filesOf(entry: RepoEntry, repo: GitRepo): List<String> {
        val key = entry.id + "@" + (runCatching { repo.repository.resolve(entry.branch)?.name }.getOrNull() ?: entry.branch)
        files?.takeIf { it.first == key }?.let { return it.second }
        return repo.allFiles(entry.branch).also { files = key to it }
    }

    /** نتيجة بحث بالاسم: المجلد يُفتح في القائمة، والملف في العارض. */
    fun openHit(hit: PathHit) {
        if (hit.isDir) goTo(hit.path) else open(hit.path)
    }

    /** سطر من البحث في النص: يُفتح ملفه عند السطر، والبحث فيه جارٍ بالاستعلام نفسه. */
    fun openTextHit(hit: TextHit) {
        open(hit.path, line = hit.line, find = query.trim().ifEmpty { null })
    }

    fun updateSettings(f: (ViewSettings) -> ViewSettings) {
        val filter = filterKey
        update { it.copy(settings = f(it.settings)) }
        Lang.apply(state.settings.language)
        // تصفية أخرى: قائمة المجلد والشجرة تُقرأ بها من جديد (P5.12)
        if (filterKey != filter) load()
    }

    // ───── السجلّ ─────

    fun toggleHistory() {
        showHistory = !showHistory
        if (showHistory) loadHistory()
    }

    /** سجلّ الملف المعروض من نسخته المعروضة (رأس الفرع إن لم تُحدَّد). */
    fun loadHistory() {
        val entry = selected
        val path = shownPath
        val rev = when (val l = location) {
            is Location.File -> l.rev
            is Location.Diff -> l.rev
            else -> null
        } ?: entry?.branch
        history = if (entry == null || path == null || rev == null) emptyList()
        else runCatching { repoForId(entry.id)?.fileHistory(rev, path) }.getOrNull().orEmpty()
        // اختيار «commit آخر» أو مرجع لسجلّ لم يعد معروضاً (ملف آخر) يُلغى
        if (history.none { it.commit.id == historyPick?.commit?.id }) historyPick = null
        if (history.none { it.commit.id == historyReference?.commit?.id }) historyReference = null
    }

    /** موضع المرجع في السجلّ: الحالية (0) ما لم يُختر غيرها. */
    fun historyRefIndex(): Int = historyReference?.let { r -> history.indexOfFirst { it.commit.id == r.commit.id } }?.takeIf { it >= 0 } ?: 0

    /** يجعل [fc] مرجع السجلّ؛ الحالية (أو null) تعيده إلى الأصل. */
    fun useHistoryReference(fc: FileCommit?) {
        historyReference = fc?.takeIf { it.commit.id != history.firstOrNull()?.commit?.id }
    }

    /** سطور هذا الملف المضافة والمحذوفة في commit [fc] وحده (من خيط خلفي). */
    fun historyOwnCounts(fc: FileCommit): Pair<Int, Int>? {
        val entry = selected ?: return null
        return runCatching { repoForId(entry.id)?.commitLineCounts(fc.commit, fc.path) }.getOrNull()
    }

    /** الأعداد التراكمية بين السطر [index] والمرجع، الأقدم أصل وبمسار الأحدث. null للمرجع نفسه. */
    fun historyCumulativeCounts(index: Int): Pair<Int, Int>? {
        val entry = selected ?: return null
        val ref = historyRefIndex()
        if (index == ref) return null
        val fc = history.getOrNull(index) ?: return null
        val r = history.getOrNull(ref) ?: return null
        val (older, newer) = if (index > ref) fc to r else r to fc
        return runCatching { repoForId(entry.id)?.lineCountsBetween(older.commit.id, newer.commit.id, newer.path) }.getOrNull()
    }

    fun historyVersion(fc: FileCommit) {
        val entry = selected ?: return
        navigate(FileHistory.version(entry.id, fc))
    }

    /** ما غيّره هذا الـ commit في الملف: مقارنةً بالسطر الذي تحته في السجلّ. */
    fun historyChanges(fc: FileCommit) {
        val entry = selected ?: return
        val older = history.getOrNull(history.indexOf(fc) + 1)
        navigate(FileHistory.withPrevious(entry.id, fc, older))
    }

    fun startHistoryPick(fc: FileCommit) {
        historyPick = fc
    }

    fun cancelHistoryPick() {
        historyPick = null
    }

    /**
     * نقرة على سطر في السجلّ (P4.39): في أثناء الاختيار، الملف وحده بين النسختين؛ وإلا الملف بين نسخة السطر
     * والنسخة الحالية (أول السجلّ، مظلَّلة)، ونقرة على الحالية نفسها تعرض ما غيّره commitها.
     */
    fun historyTap(fc: FileCommit) {
        val entry = selected ?: return
        historyPick?.let { first ->
            historyPick = null
            if (first.commit.id != fc.commit.id) navigate(FileHistory.between(entry.id, first, fc, history))
            return
        }
        val (path, rev) = when (val l = location) {
            is Location.File -> l.path to l.rev
            is Location.Diff -> l.path to l.rev
            else -> return
        }
        FileHistory.tap(entry.id, path, rev, history, history.indexOf(fc), historyRefIndex())?.let(::navigate)
    }

    /** الملف المعروض مقارنةً بنسخته في هذا الـ commit. */
    fun historyWithCurrent(fc: FileCommit) {
        val entry = selected ?: return
        val (path, rev) = when (val l = location) {
            is Location.File -> l.path to l.rev
            is Location.Diff -> l.path to l.rev
            else -> return
        }
        navigate(FileHistory.withCurrent(entry.id, path, rev, fc))
    }

    // ───── الوصف (P4.38) ─────

    /** الوصف المعروض في نافذته؛ null حين تكون مغلقة. */
    var details by mutableStateOf<Details?>(null)
        private set

    fun closeDetails() {
        details = null
    }

    fun showDetails(d: Details) {
        details = d
    }

    /**
     * صفوف وصف النسخة [rev] أو مقارنتها بـ [compareRev]، بترتيب أندرويد نفسه: المستودع أولاً، ثم في
     * المقارنة المدى «#رقم معرّف → #رقم معرّف» وما بينهما، ثم القديمة والجديدة كلٌّ بمعرّفها وعنوانها، ثم
     * [rest]، ثم مؤلف الأحدث وتاريخه ورسالته كاملة. ولنسخة واحدة: [rest] ثم معرّفها ورقمها ورسالتها.
     */
    fun detailRows(entry: RepoEntry, rev: String?, rest: List<Pair<String, String>>, compareRev: String? = null): List<Pair<String, String>> {
        val head = tr("المستودع", "Repository") to entry.name
        val out = mutableListOf<Pair<String, String>>()
        val git = repoForId(entry.id)
        val c = rev?.let { r -> git?.let { runCatching { it.commit(r) }.getOrNull() } }
        if (git == null || c == null) return listOf(head) + rest
        // الترتيب كما في أندرويد (P4.40): المقارنة تبدأ بالنسختين، والملف بالمستودع
        val cmp = compareRev?.let { runCatching { CompareInfo.read(git, it, c.id, entry.branch) }.getOrNull() }
        if (cmp != null) {
            val between = cmp.between?.takeIf { it > 0 }?.let { tr("بينهما $it commits", "$it commits between") }
            out += VERSIONS_LABEL to listOfNotNull(cmp.range, between).joinToString("  ·  ")
            out += head
            out += rest
            out += tr("النسخة القديمة", "Old version") to cmp.line(cmp.base)
            out += tr("النسخة الجديدة", "New version") to cmp.line(cmp.head)
            out += tr("المؤلف", "Author") to cmp.newer.authorName
            out += tr("التاريخ", "Date") to formatTime(cmp.newer.time)
            out += tr("رسالة الأحدث", "Message of the newer") to cmp.newer.fullMessage.trim()
            return out
        }
        out += head
        out += rest
        out += tr("الـ commit", "Commit") to c.id + "  (" + c.shortId + ")"
        // في استنساخ سطحي يبدأ العدّ من حدّه فيكون الرقم مضلِّلاً، فلا يُذكر
        if (!git.isShallow) runCatching { git.commitNumber(entry.branch, c.id) }.getOrNull()?.let { (n, total) -> out += tr("رقمه على الفرع", "Number on the branch") to tr("#$n من $total", "#$n of $total") }
        out += tr("المؤلف", "Author") to c.authorName
        out += tr("التاريخ", "Date") to formatTime(c.time)
        out += tr("الرسالة", "Message") to c.fullMessage.trim()
        return out
    }

    /**
     * صفوف وصف مقارنة ملفين مختلفين [d] (P4.42)، بترتيب أندرويد نفسه ويقارب مقارنة نسختين: الملفان
     * «قديم → جديد» ومعهما المدى إن اختلفت نسختاهما، ثم المستودع، ثم الملف القديم بمساره ونسخته والجديد
     * كذلك، ثم مؤلف الأحدث وتاريخه ورسالته (أو الجهة غير المحلية وحدها).
     */
    fun filesRows(entry: RepoEntry, d: Location.Diff): List<Pair<String, String>> {
        val fi = repoForId(entry.id)?.let { git -> runCatching { FilesCompareInfo.read(git, d, entry.branch) }.getOrNull() }
            ?: FilesCompareInfo.unread(d)
        val cmp = fi.compare
        val between = cmp?.between?.takeIf { it > 0 }?.let { tr("بينهما $it commits", "$it commits between") }
        val out = mutableListOf<Pair<String, String>>()
        out += FILES_LABEL to listOfNotNull(fi.names, cmp?.range, between).joinToString("  ·  ")
        out += tr("المستودع", "Repository") to entry.name
        out += tr("الملف القديم", "Old file") to fi.baseLine(tr("محلي", "local"))
        out += tr("الملف الجديد", "New file") to fi.headLine(tr("محلي", "local"))
        fi.newer?.let { n ->
            out += tr("المؤلف", "Author") to n.authorName
            out += tr("التاريخ", "Date") to formatTime(n.time)
            out += (if (fi.twoVersions) tr("رسالة الأحدث", "Message of the newer") else tr("الرسالة", "Message")) to n.fullMessage.trim()
        }
        return out
    }

    /** وصف المعروض عند نقرة على عنوانه: الملف بنسخته، أو المقارنة بين نسختين بمداها وجهتيها. */
    suspend fun describeHere() {
        val entry = selected ?: return
        val loc = location ?: return
        val (path, title) = when (loc) {
            is Location.File -> loc.path to loc.path
            is Location.Diff -> loc.path to loc.path
            else -> return
        }
        if (loc is Location.Diff && loc.files) {
            // مقارنة ملفين: الأصل ملف آخر لا commit آخر، ولكل جهة مسارها ونسختها
            val rows = withContext(Dispatchers.IO) { filesRows(entry, loc) }
            details = Details(title, "", rows)
            return
        }
        val local = (loc as? Location.File)?.local == true
        val rest = buildList {
            add(tr("المسار", "Path") to path)
            if (loc is Location.Diff && loc.baseRev == null) add(tr("المقارنة مع", "Compared with") to (loc.baseLabel ?: "∅"))
        }
        val compareRev = (loc as? Location.Diff)?.baseRev
        val rows = withContext(Dispatchers.IO) { detailRows(entry, shownCommit?.takeIf { !local && !LocalFiles.isLocalRev(it) }, rest, compareRev) }
        details = Details(title, "", rows)
    }

    /** «وصف المقارنة» من قائمة سطر في السجلّ: ما غيّره هذا الـ commit مقارنةً بأبيه الأول. */
    suspend fun describeHistory(fc: FileCommit) {
        val entry = selected ?: return
        val parent = fc.commit.parents.firstOrNull()
        val rest = listOfNotNull(tr("المسار", "Path") to fc.path, if (parent == null) tr("المقارنة مع", "Compared with") to tr("الجذر (أول commit)", "Root (first commit)") else null)
        val rows = withContext(Dispatchers.IO) { detailRows(entry, fc.commit.id, rest, parent) }
        details = Details(fc.commit.shortMessage, "", rows)
    }

    /**
     * جهتا المقارنة لزرّي «النسخة القديمة» و«النسخة الجديدة» (P4.38): القديمة إن كان للملف وجود في
     * الأصل (ملف أُضيف لا قديم له)، والجديدة إن لم يُحذف. يقرأ من git فيُستدعى خارج خيط الواجهة.
     */
    fun compareSides(d: Location.Diff): Pair<Location.File?, Location.File?> {
        val entry = state.repo(d.repoId) ?: return null to null
        val base = d.baseRev
        val baseExists = d.files || base == null || LocalFiles.isLocalRev(base) ||
            runCatching { repoForId(entry.id)?.blobId(base, d.basePath ?: d.path) != null }.getOrDefault(true)
        return FileCompare.sides(d, entry.branch, baseExists)
    }

    // ───── آخر قراءة ─────

    /**
     * يُستدعى بعد عرض [spec]: الملف برأس الفرع يُسجَّل مقروءاً بمحتواه، ويُعرض شريط «تغيّر منذ قرأته» إن
     * اختلف عمّا قُرئ آخر مرة. مرة واحدة لكل فتح، فإعادة الرسم (تغيير السمة مثلاً) لا تخفي الشريط.
     */
    fun shown(spec: ViewerSpec) {
        shownKind = spec.kind
        shownCommit = spec.commit
        val loc = location as? Location.File ?: return
        if (loc == readChecked) return
        readChecked = loc
        val entry = selected ?: return
        val blob = spec.blob ?: return
        if (loc.rev != null || loc.local || spec.kind == FileKind.BINARY) return
        sinceRead = FileHistory.changedSinceRead(state.readMarks[AppState.fileKey(entry.id, loc.path)], blob)
        update { FileHistory.markRead(it, entry.id, loc.path, spec.commit, blob, System.currentTimeMillis()) }
    }

    fun showSinceRead() {
        val entry = selected ?: return
        val mark = sinceRead ?: return
        val path = shownPath ?: return
        sinceRead = null
        navigate(FileHistory.sinceRead(entry.id, path, mark, LAST_READ))
    }

    fun dismissSinceRead() {
        sinceRead = null
    }

    // ───── مقارنة ملفين ─────

    /** يبدأ مقارنة الملف المعروض بملف آخر يُختار من القائمة. */
    fun startCompare() {
        comparing = (location as? Location.File)?.let { CompareSide.of(it) }
    }

    fun cancelCompare() {
        comparing = null
    }

    /** الملف المعروض مقارنةً بـ [path] مباشرة (من قائمة النقر الأيمن)، بلا اختيار من القائمة. */
    fun compareWith(path: String, local: Boolean = false) {
        startCompare()
        finishCompare(path, local)
    }

    /** المعروض (الجهة الجديدة) مقارنةً بـ [path] من رأس الفرع أو من الملفات المحلية ([local]) (الأصل)، كما في أندرويد. */
    fun finishCompare(path: String, local: Boolean = false) {
        val main = comparing ?: return
        val entry = selected ?: return
        comparing = null
        val diff = FileCompare.diff(main, CompareSide(entry.id, path, local = local), entry.branch)
        if (diff == null) message = tr("هذا هو الملف نفسه: اختر ملفاً آخر.", "That is the same file: choose another one.") else navigate(diff)
    }

    /** يبدّل جهتي مقارنة ملفين. */
    fun swap() {
        val branch = (location?.repoId?.let { state.repo(it) } ?: selected)?.branch.orEmpty()
        (location as? Location.Diff)?.let { FileCompare.swap(it, branch) }?.let(::navigate)
    }

    /**
     * رسائل العارض التي تخصّ النموذج: موضع التمرير يُحفظ في التبويب فيعود إليه الرجوع؛ وعروض أعمدة جدول
     * غيّرها المستخدم تُحفظ للملف (P5.9)؛ ورابط إلى عنوان غير موجود في الملف يُقال، كما في أندرويد.
     */
    override fun onMessage(message: JsonObject) {
        when (message["type"]?.jsonPrimitive?.contentOrNull) {
            "scroll" -> {
                val y = message["y"]?.jsonPrimitive?.intOrNull ?: return
                val t = tab ?: return
                workspace = workspace.update(t.id) { it.withScroll(y) }
            }
            "tableWidths" -> {
                val repoId = location?.repoId ?: return
                val path = message["path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val key = message["key"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val widths = (message["widths"] as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.floatOrNull }
                if (path.isNotEmpty()) update { TableWidths.set(it, repoId, path, key, widths, System.currentTimeMillis()) }
            }
            "brokenAnchor" -> message["anchor"]?.jsonPrimitive?.contentOrNull?.let { this.message = tr("العنوان غير موجود: #$it", "Heading not found: #$it") }
        }
    }

    // ───── أدوات الملف المفتوح (P5.9) ─────

    /** ما يُقارن به الملف المفتوح من «مقارنة مع…»: آخر قراءة له، والفروع، وسجلّه. */
    data class CompareChoices(val path: String, val rev: String?, val lastRead: ReadMark?, val branches: List<String>, val history: List<FileCommit>)

    /** الملف المفتوح بنسخته: في عرضه، أو الجهة الجديدة من مقارنة. null لملف محلي أو لغير ملف. */
    private fun shownVersion(): Pair<String, String?>? = when (val l = location) {
        is Location.File -> if (l.local) null else l.path to l.rev
        is Location.Diff -> if (l.localNew) null else l.path to l.rev
        else -> null
    }

    /**
     * خيارات «مقارنة مع…» كما في أندرويد: آخر قراءة إن وُجدت، والفروع (غير الحالي، إلا لنسخة قديمة)، وآخر
     * 200 commit مسّت الملف.
     */
    suspend fun compareChoices(): CompareChoices? {
        val entry = selected ?: return null
        val (path, rev) = shownVersion() ?: return null
        val repo = repoForId(entry.id) ?: return null
        val mark = state.readMarks[AppState.fileKey(entry.id, path)]
        return withContext(Dispatchers.IO) {
            runCatching {
                CompareChoices(path, rev, mark, repo.branches().filter { it != entry.branch || rev != null }, repo.fileHistory(rev ?: entry.branch, path, 200))
            }.getOrNull()
        }
    }

    /**
     * الملف المفتوح بنسخته مقارنةً بـ [basePath] في [baseRev]، وعنوان الأصل [label]. المقارنة المفتوحة تُستبدل
     * بلا خطوة رجوع، وبشكلها (فروق النص أو المنسّق)؛ والملف يُفتح مقارنةً في خطوة جديدة.
     */
    fun compareAgainst(baseRev: String, basePath: String, label: String) {
        val entry = selected ?: return
        val (path, rev) = shownVersion() ?: return
        val target = Location.Diff(entry.id, path, rev, baseRev = baseRev, basePath = basePath, baseLabel = label)
        val l = location
        if (l is Location.Diff) replace(target.copy(asText = l.asText)) else navigate(target)
    }

    /** اسم الأصل لـ commit من سجلّ الملف في «مقارنة مع…»، كما في أندرويد. */
    fun commitLabel(fc: FileCommit): String = fc.commit.shortId + " " + fc.commit.shortMessage.take(40)

    /** اتجاه الملف المعروض كما حُفظ له، أو الافتراضي من الإعدادات. */
    fun fileDirection(): TextDirection? {
        val (repoId, path) = shownPathOf() ?: return null
        return ViewerRequests.direction(state, repoId, path)
    }

    /** مستودع الملف المعروض ومساره، في عرضه أو في مقارنة. */
    private fun shownPathOf(): Pair<String, String>? = when (val l = location) {
        is Location.File -> l.repoId to l.path
        is Location.Diff -> l.repoId to l.path
        else -> null
    }

    /** اتجاه هذا الملف وحده (P5.9)؛ الافتراضي يُنسى فيتبع الإعدادات. يُعاد العرض به. */
    fun setFileDirection(dir: TextDirection) {
        val (repoId, path) = shownPathOf() ?: return
        val key = AppState.fileKey(repoId, path)
        update { it.copy(directions = if (dir == it.settings.defaultDirection) it.directions - key else it.directions + (key to dir)) }
        revision++
    }

    /**
     * شريط المسار (P5.9): مجلد من أجزاء مسار الملف المعروض يُفتح في قائمة الشريط الجانبي، ([dir] فارغ للجذر).
     */
    fun showFolder(dir: String) {
        github.pane = DesktopGitHub.Pane.FILES
        if (treeMode) setTreeMode(false)
        goTo(dir)
    }

    /** يبدأ مقارنة ملفين من القائمة أو الشجرة (P5.9): [path] جهة، والملف الذي يُنقر بعده الجهة الأخرى. */
    fun startCompareFrom(path: String, local: Boolean = false) {
        val entry = selected ?: return
        comparing = CompareSide(entry.id, path, local = local)
    }

    /**
     * هدف رابط في الموضع المعروض ([RepoLinks]، كما في أندرويد، P5.12): في نسخته أو في مرجع الرابط، بسطريه، أو
     * ملف محلي أُضيف باليد، أو ملف فُتح مع ملف من خارج التطبيق. null إن لم يكن رابطاً في مستودع، أو لم يوجد
     * (ويقال ذلك في شريط الرسائل).
     */
    private fun repoTarget(target: JsonObject): Location? {
        if (target["kind"]?.jsonPrimitive?.contentOrNull != "repo") return null
        val link = RepoLinks.Link(
            path = target["path"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            ref = target["ref"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() },
            anchor = target["anchor"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() },
            line = target["line"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
            lineEnd = target["lineEnd"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
        )
        val shown = location
        val repoId = shown?.repoId ?: selected?.id ?: return null
        val found = if (OpenedFiles.isOpened(repoId)) {
            RepoLinks.resolveOpened(localFiles(repoId), link)
        } else {
            val entry = state.repo(repoId) ?: return null
            val repo = repoForId(repoId) ?: return null
            runCatching { RepoLinks.resolve(repoId, entry.branch, repo, localFiles(repoId), shown, link) }.getOrNull()
        }
        if (found == null) message = tr("غير موجود في هذه النسخة: ${link.path}", "Not found in this version: ${link.path}")
        return found
    }

    /**
     * يفتح هدف رابط في التبويب المعروض: المجلد في القائمة (رأس الفرع)، والملف في العارض ومجلده في القائمة. ملف
     * فُتح من خارج التطبيق لا قائمة له، فيُفتح في العارض وحده.
     */
    private fun openTarget(l: Location) {
        val inList = l.repoId == selectedId && !OpenedFiles.isOpened(l.repoId)
        when {
            l is Location.Dir && inList -> goTo(l.path)
            l is Location.File && inList -> {
                dir = l.path.substringBeforeLast('/', "")
                load()
                navigate(l)
            }
            l is Location.Dir -> Unit
            else -> navigate(l)
        }
    }

    /** رابط من العارض: ملف أو مجلد في المستودع، أو صفحة خارجية تُفتح في المتصفح. [newTab]: الملف في تبويب جديد. */
    override fun onLink(target: JsonObject, newTab: Boolean) {
        when (target["kind"]?.jsonPrimitive?.contentOrNull) {
            "repo" -> repoTarget(target)?.let { l -> if (newTab && l !is Location.Dir) openInNewTab(l) else openTarget(l) }
            "external" -> target["url"]?.jsonPrimitive?.contentOrNull?.let { url ->
                // Issue أو Pull Request في المستودع نفسه: صفحته في التطبيق
                val item = github.itemLink(url)
                when {
                    item == null -> browse(url)
                    newTab -> openInNewTab(item)
                    else -> navigate(item)
                }
            }
        }
    }

    /** قائمة الرابط المفتوحة الآن (نقرة يمنى عليه في العارض)، أو null. */
    var linkMenu by mutableStateOf<LinkMenu?>(null)

    override fun onLinkMenu(target: JsonObject, x: Float, y: Float) {
        val url = target["url"]?.jsonPrimitive?.contentOrNull?.takeIf { target["kind"]?.jsonPrimitive?.contentOrNull == "external" }
        val l = if (url != null) github.itemLink(url) else repoTarget(target)
        val title = url ?: when (l) {
            is Location.File -> l.path
            is Location.Dir -> l.path.ifEmpty { "/" }
            else -> return
        }
        linkMenu = LinkMenu(x, y, title, l, url, LinkAction.of(l, url, location is Location.File))
    }

    /** ينسخ مساراً في المستودع [repoId] مسبوقاً باسمه، كما في أندرويد (P4.33). */
    fun copyPath(repoId: String?, path: String) {
        val name = repoId?.let { state.repo(it) }?.name
        copy(if (name == null) path else PathParts.withRepo(name, path))
    }

    fun linkAction(m: LinkMenu, a: LinkAction) {
        linkMenu = null
        when (a) {
            LinkAction.OPEN -> m.location?.let(::openTarget) ?: m.url?.let(::browse)
            LinkAction.NEW_TAB -> m.location?.let(::openInNewTab)
            LinkAction.COMPARE -> (m.location as? Location.File)?.let { compareWith(it.path) }
            LinkAction.COPY_PATH -> copyPath(m.location?.repoId, (m.location as? Location.Dir)?.path ?: (m.location as? Location.File)?.path ?: m.title)
            LinkAction.BROWSER -> m.url?.let(::browse)
            LinkAction.COPY_LINK -> m.url?.let(::copy)
        }
    }

    /** مكان نسخة المستودع على الجهاز وحجمها وحجم ملفاته المحلية (P5.8)، في نافذة الوصف. */
    suspend fun storageDetails(entry: RepoEntry) {
        val git = RepoStorage.gitDir(base, entry)
        val local = RepoStorage.localDir(base, entry)
        val (g, l) = withContext(Dispatchers.IO) { RepoStorage.measure(git) to RepoStorage.measure(local) }
        fun size(u: io.github.ehabshweiki.repolens.core.DiskUsage) = tr("${humanSize(u.bytes)} في ${fileCount(u.files)}", "${humanSize(u.bytes)} in ${fileCount(u.files)}")
        val rows = listOfNotNull(
            tr("المستودع", "Repository") to entry.name,
            tr("المكان", "Location") to git.absolutePath,
            tr("نسخة git", "Git copy") to size(g),
            if (l.files > 0) tr("الملفات المحلية", "Local files") to size(l) + " · " + local.absolutePath else null,
            tr("المجموع", "Total") to humanSize(g.bytes + l.bytes),
            tr("الفرع", "Branch") to entry.branch,
            tr("الاستنساخ", "Clone") to if (entry.shallow) tr("سطحي (آخر commit وحده)", "Shallow (last commit only)") else tr("كامل", "Full"),
        )
        showDetails(Details(entry.name, tr("مكان الحفظ", "Storage location"), rows))
    }

    /** مجلد نسخة المستودع على الجهاز في مستكشف الملفات؛ وإن تعذّر فتحه يُذكر مساره في شريط الرسالة. */
    fun showStorage(entry: RepoEntry) {
        val dir = RepoStorage.gitDir(base, entry)
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) Desktop.getDesktop().open(dir)
            else message = dir.absolutePath
        }.onFailure { message = dir.absolutePath }
    }

    /** يفتح [file] بالتطبيق المعتاد له في النظام (صفحة HTML في المتصفح)؛ وإن تعذّر يُذكر مساره. */
    fun openFile(file: File) {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) Desktop.getDesktop().open(file)
            else message = tr("تعذّر فتح ${file.path}", "Couldn't open ${file.path}")
        }.onFailure { message = tr("تعذّر فتح ${file.path}", "Couldn't open ${file.path}") }
    }

    /** يفتح رسالة جديدة في برنامج البريد بعنوان [subject] ونصّ [body] (P4.46)؛ وإن تعذّر نُسخ النص. */
    fun mail(subject: String, body: String) {
        fun enc(t: String) = java.net.URLEncoder.encode(t, Charsets.UTF_8).replace("+", "%20")
        runCatching {
            Desktop.getDesktop().mail(URI("mailto:?subject=${enc(subject)}&body=${enc(body)}"))
        }.onFailure {
            copy(body)
            message = tr("تعذّر فتح برنامج البريد: نُسخ الرابط", "Couldn't open the mail app: the link was copied")
        }
    }

    fun browse(url: String) {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) Desktop.getDesktop().browse(URI(url))
            else message = url
        }.onFailure { message = url }
    }

    companion object {
        /** اسم جهة الأصل في «ما تغيّر منذ آخر قراءة»، كما في أندرويد. */
        val LAST_READ: String get() = tr("آخر قراءة", "Last read")

        /** أول سطر في وصف مقارنة (P4.40). */
        val VERSIONS_LABEL: String get() = tr("النسختان المقارَنتان", "Compared versions")
        val FILES_LABEL: String get() = tr("الملفان المقارَنان", "Compared files")

        /** شارة الملف المحلي، كما في أندرويد. */
        val LOCAL_BADGE: String get() = tr("محلي · بلا تاريخ", "Local · no history")

        private val ARABIC = Locale.forLanguageTag("ar")

        /** نصوص الصفحة المصدَّرة بالعربية، كما في أندرويد (values-ar)، ووقت التصدير الآن. */
        fun exportLabels(now: LocalDateTime = LocalDateTime.now()): ExportLabels {
            val locale = if (Lang.english) Locale.ENGLISH else ARABIC
            val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            val time = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
            return ExportLabels(
                local = LOCAL_BADGE,
                newSide = { tr("الجديد: $it", "New: $it") },
                baseSide = { tr("الأصل: $it", "Base: $it") },
                noBase = tr("لا شيء (الملف مضاف)", "nothing (the file was added)"),
                footer = tr("صُدّرت من $APP_TITLE في ${time.format(now)}", "Exported from $APP_TITLE on ${time.format(now)}"),
                added = tr("مضاف", "added"),
                removed = tr("محذوف", "removed"),
                modified = tr("معدَّل", "modified"),
                commitDate = { s -> date.format(Instant.ofEpochSecond(s).atZone(ZoneId.systemDefault())) },
            )
        }

        private fun newTabId() = UUID.randomUUID().toString().take(8)

        /** التبويبات المحفوظة التي يستطيع سطح المكتب عرضها: ملفات ومقارنات وصفحات GitHub لمستودعات ما زالت في القائمة. */
        fun restore(s: AppState): Workspace {
            val tabs = s.workspace.tabs.filter { t ->
                t.entries.isNotEmpty() && t.entries.all { e ->
                    val l = e.location
                    (l is Location.File || l is Location.Diff || l is Location.Issue) && s.repo(l.repoId) != null
                }
            }
            return if (tabs.isEmpty()) Workspace() else Workspace(tabs, s.workspace.active.coerceIn(0, tabs.lastIndex))
        }
    }

    /** تقدّم JGit نصاً قصيراً: المرحلة ونسبتها. */
    private class Progress(private val report: (String) -> Unit, private val cancelled: () -> Boolean = { false }) : ProgressMonitor {
        private var task = ""
        private var total = 0
        private var done = 0
        private var last = -1
        override fun start(totalTasks: Int) = Unit
        override fun beginTask(title: String?, totalWork: Int) {
            task = title.orEmpty()
            total = totalWork
            done = 0
            last = -1
            report(task)
        }
        override fun update(completed: Int) {
            done += completed
            if (total <= 0) return
            val p = (done * 100L / total).toInt()
            if (p != last) {
                last = p
                report("$task $p%")
            }
        }
        override fun endTask() = Unit
        override fun isCancelled() = cancelled()
        override fun showDuration(enabled: Boolean) = Unit
    }
}
