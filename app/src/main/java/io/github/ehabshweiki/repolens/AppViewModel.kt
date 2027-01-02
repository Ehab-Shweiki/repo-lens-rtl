package io.github.ehabshweiki.repolens

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.content.Intent
import io.github.ehabshweiki.repolens.core.FolderImport
import io.github.ehabshweiki.repolens.core.FolderSource
import io.github.ehabshweiki.repolens.data.SafFolder
import java.io.File
import android.os.Build
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.ehabshweiki.repolens.core.AppLanguage
import io.github.ehabshweiki.repolens.core.WebHostKind
import io.github.ehabshweiki.repolens.core.HostSite
import io.github.ehabshweiki.repolens.core.HostApis
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.LocalUpload
import io.github.ehabshweiki.repolens.core.RepoUpload
import io.github.ehabshweiki.repolens.core.RepoLinks
import io.github.ehabshweiki.repolens.core.UploadException
import io.github.ehabshweiki.repolens.core.UploadMode
import io.github.ehabshweiki.repolens.core.UploadNames
import io.github.ehabshweiki.repolens.core.UploadOptions
import io.github.ehabshweiki.repolens.core.UploadProblem
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.ButtonsSpot
import io.github.ehabshweiki.repolens.core.Comment
import io.github.ehabshweiki.repolens.core.CommentFetcher
import io.github.ehabshweiki.repolens.core.CommentLines
import io.github.ehabshweiki.repolens.core.CommentMark
import io.github.ehabshweiki.repolens.core.CommentPlacement
import io.github.ehabshweiki.repolens.core.CommentQueue
import io.github.ehabshweiki.repolens.core.CommentRead
import io.github.ehabshweiki.repolens.core.GitHubCalls
import io.github.ehabshweiki.repolens.core.CommentSender
import io.github.ehabshweiki.repolens.core.CommentTarget
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.FileHistory
import io.github.ehabshweiki.repolens.core.SendFailure
import io.github.ehabshweiki.repolens.core.Sent
import io.github.ehabshweiki.repolens.core.LineRange
import io.github.ehabshweiki.repolens.core.GitCredentials
import io.github.ehabshweiki.repolens.core.GitErrorKind
import io.github.ehabshweiki.repolens.core.DevicePoll
import io.github.ehabshweiki.repolens.core.GitHubApi
import io.github.ehabshweiki.repolens.core.GitHubAuth
import io.github.ehabshweiki.repolens.core.GitHubEndpoints
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.GitHubException
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.GitHubItem
import io.github.ehabshweiki.repolens.core.GitHubLinks
import io.github.ehabshweiki.repolens.core.PathParts
import io.github.ehabshweiki.repolens.core.RepoSite
import io.github.ehabshweiki.repolens.core.RepoRenames
import io.github.ehabshweiki.repolens.core.WebLinks
import io.github.ehabshweiki.repolens.core.ItemEntry
import io.github.ehabshweiki.repolens.core.ItemsProblem
import io.github.ehabshweiki.repolens.core.withGit
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.LocalVersion
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.OpenedFile
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.PathType
import io.github.ehabshweiki.repolens.core.Reachable
import io.github.ehabshweiki.repolens.core.Part
import io.github.ehabshweiki.repolens.core.Note
import io.github.ehabshweiki.repolens.core.NotePlace
import io.github.ehabshweiki.repolens.core.NotePlacement
import io.github.ehabshweiki.repolens.core.NotesSyncState
import io.github.ehabshweiki.repolens.core.GistNames
import io.github.ehabshweiki.repolens.core.GistTarget
import io.github.ehabshweiki.repolens.core.GistTargets
import io.github.ehabshweiki.repolens.core.GistUnfit
import io.github.ehabshweiki.repolens.core.GistUpload
import io.github.ehabshweiki.repolens.core.UploadFile
import io.github.ehabshweiki.repolens.core.SharedNotes
import io.github.ehabshweiki.repolens.core.NotesSync
import io.github.ehabshweiki.repolens.core.NotesSharing
import io.github.ehabshweiki.repolens.core.NotesLinks
import io.github.ehabshweiki.repolens.core.NotesMerge
import io.github.ehabshweiki.repolens.core.NotesCrypto
import io.github.ehabshweiki.repolens.core.NotesCryptoException
import io.github.ehabshweiki.repolens.core.NotesRepo
import io.github.ehabshweiki.repolens.core.SharedNotesView
import io.github.ehabshweiki.repolens.core.notesKey
import io.github.ehabshweiki.repolens.core.NoteStage
import io.github.ehabshweiki.repolens.core.NoteStages
import io.github.ehabshweiki.repolens.core.RemoteComment
import io.github.ehabshweiki.repolens.core.RemoteIdentity
import io.github.ehabshweiki.repolens.core.RepoFolders
import io.github.ehabshweiki.repolens.core.RemoteMark
import io.github.ehabshweiki.repolens.core.RemotePlacement
import io.github.ehabshweiki.repolens.core.RemoteThread
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoSort
import io.github.ehabshweiki.repolens.core.RepoSorting
import io.github.ehabshweiki.repolens.core.Tab
import io.github.ehabshweiki.repolens.core.TableWidths
import io.github.ehabshweiki.repolens.core.TextDirection
import io.github.ehabshweiki.repolens.core.TokenSet
import io.github.ehabshweiki.repolens.core.ViewSettings
import io.github.ehabshweiki.repolens.core.Workspace
import io.github.ehabshweiki.repolens.core.gitErrorKind
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import io.github.ehabshweiki.repolens.background.UpdateNotifications
import io.github.ehabshweiki.repolens.background.UpdateSchedule
import io.github.ehabshweiki.repolens.data.Progress
import io.github.ehabshweiki.repolens.data.ProgressReporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class OpKind { CLONE, FETCH }

/** تبويبات الإعدادات (P4.32). */
enum class SettingsTab { DISPLAY, ACCOUNT, NOTES, GENERAL }

/**
 * نتيجة آخر قراءة لتعليقات GitHub: الـ Pull Request المفتوح للفرع (null إن لم يكن له) وعدد تعليقات المراجعة،
 * وعدد تعليقات الـ commits (null إن فشلت قراءتها).
 */
data class ReadSummary(
    val branch: String,
    val pull: Int?,
    val reviewComments: Int,
    val commitComments: Int?,
    val at: Long,
    /** تعليقات المحادثة العامة للـ Pull Request؛ null إن تعذّرت قراءتها. */
    val conversation: Int? = null,
    /** الـ Issues المربوطة بسطر؛ null إن تعذّرت قراءتها (مثلاً الـ Issues مطفأة في المستودع). */
    val issues: Int? = null,
)

data class Operation(val kind: OpKind, val progress: Progress = Progress(), val reporter: ProgressReporter? = null)

sealed interface SignInState {
    data object Idle : SignInState
    data object Checking : SignInState

    /** ينتظر أن يكتب المستخدم [userCode] في الصفحة [uri] على GitHub. */
    data class Device(val userCode: String, val uri: String) : SignInState
    data class Failed(val text: String) : SignInState
}

/** مستودعات حساب كما تُعرض في شاشة الإضافة (لكل حساب قائمته، P4.43). */
sealed interface AccountRepos {
    /** لم تُقرأ بعد، أو لا دخول. */
    data object None : AccountRepos
    data object Loading : AccountRepos
    data class Loaded(val reachable: Reachable) : AccountRepos
    data class Failed(val text: String) : AccountRepos
}

/** قائمة رابط ضُغط عليه مطوّلاً في العارض: موضع في المستودع ([location])، أو عنوان خارجي ([url]). */
data class LinkMenu(val tabId: String, val location: Location? = null, val url: String? = null)

/** قائمة Issues أو Pull Requests كما قُرئت: عناصرها، وآخر صفحة قُرئت، وهل بعدها صفحة. */
data class ItemsView(
    val items: List<GitHubItem> = emptyList(),
    val page: Int = 0,
    val more: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
)

/** Issue أو Pull Request كما قُرئ مع محادثته، ووقت قراءته (يتغيّر فيُعاد عرضه). */
data class ItemView(
    val item: GitHubItem? = null,
    val entries: List<ItemEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val readAt: Long = 0,
)

/** رسالة قصيرة أسفل الشاشة، مع إجراء اختياري. */
/** رسالة أسفل الشاشة، بزر [actionLabel] إن وُجد. مع [tap] يفعل اللمس على الرسالة نفسها ما يفعله زرها. */
data class UiMessage(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null, val tap: Boolean = false)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val docs = app as RepoLensApp
    val repos get() = docs.repos

    // الحالة المشتركة في العملية (يكتب فيها التحديث في الخلفية أيضاً)
    private val _state = docs.state.also { it.update(::sanitize) }
    val state: StateFlow<AppState> = _state

    private val _operations = MutableStateFlow<Map<String, Operation>>(emptyMap())
    val operations: StateFlow<Map<String, Operation>> = _operations

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages

    /** روابط خارجية يفتحها النشاط في المتصفح. */
    private val _external = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val external: SharedFlow<String> = _external

    /**
     * ملف بدأ منه المستخدم مقارنة ملفين ([FileCompare])، ينتظر أن يختار الآخر من شجرة مستودعه: لمسة
     * ملف فيها تفتح المقارنة. لا يُحفظ، ويُلغى بالخروج من شجرة ذلك المستودع.
     */
    private val _comparePick = MutableStateFlow<CompareSide?>(null)
    val comparePick: StateFlow<CompareSide?> = _comparePick

    /** قائمة رابط ضُغط عليه مطوّلاً في العارض (بدل فتحه في تبويب جديد مباشرة). */
    private val _linkMenu = MutableStateFlow<LinkMenu?>(null)
    val linkMenu: StateFlow<LinkMenu?> = _linkMenu

    /** رابط مستودع وصل بالمشاركة، لتعبئة نافذة الإضافة. */
    val addRepoPrefill = MutableStateFlow<String?>(null)

    private val _signIn = MutableStateFlow<SignInState>(SignInState.Idle)
    val signIn: StateFlow<SignInState> = _signIn

    /** مستودعات كل حساب بمعرّفه ([HostAccount.id]). */
    private val _accountRepos = MutableStateFlow<Map<String, AccountRepos>>(emptyMap())
    val accountRepos: StateFlow<Map<String, AccountRepos>> = _accountRepos
    private val accountReposJobs = ConcurrentHashMap<String, Job>()

    /** تعليقات المستخدم المحفوظة على الجهاز (comments.json)، الأقدم أولاً. */
    private val _comments = MutableStateFlow(docs.comments.load())
    val comments: StateFlow<List<Comment>> = _comments

    /** الملاحظات السريعة (notes.json): على الجهاز وحده، لا تُرسَل. */
    private val _notes = MutableStateFlow(docs.notes.load())
    val notes: StateFlow<List<Note>> = _notes

    /** الملاحظات عبر GitHub (P4.52): حال المزامنة والمشاركة، وما قُرئ من روابط الآخرين. */
    private val _notesSync = MutableStateFlow(docs.notesSync.load())
    val notesSync: StateFlow<NotesSyncState> = _notesSync
    private val _sharedNotes = MutableStateFlow(docs.sharedNotes.load())
    val sharedNotes: StateFlow<List<SharedNotes>> = _sharedNotes
    private val _notesSyncing = MutableStateFlow(false)
    val notesSyncing: StateFlow<Boolean> = _notesSyncing

    /** الـ gist الذي تُرسل إليه ملفات كل مستودع المحلية (P4.56). */
    private val _gistTargets = MutableStateFlow(docs.gistTargets.load())
    private val notesSyncLock = Mutex()

    /** الملاحظات كما كانت بعد آخر مزامنة: تغيّر الملاحظات بالمزامنة نفسها لا يطلب مزامنة أخرى. */
    @Volatile private var notesAtSync: List<Note>? = null

    /** تعليقات قُرئت من GitHub، لكل مستودع (remote-comments.json): تبقى للقراءة بلا اتصال. */
    private val _remote = MutableStateFlow(docs.remoteComments.load())
    val remoteComments: StateFlow<Map<String, List<RemoteComment>>> = _remote

    private val _readSummary = MutableStateFlow<Map<String, ReadSummary>>(emptyMap())
    /** ماذا قُرئ من GitHub في آخر قراءة لكل مستودع (لا يُحفظ). */
    val readSummary: StateFlow<Map<String, ReadSummary>> = _readSummary

    /** ما قُرئت تعليقاته من الـ commits في هذا التشغيل ("repoId sha"): يُقرأ كل منها مرة، ومن جديد بعد كل تحديث. */
    private val commitsRead: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** معرّفات التعليقات التي تُرسَل في هذه اللحظة. */
    private val _sending = MutableStateFlow<Set<String>>(emptySet())
    val sending: StateFlow<Set<String>> = _sending

    // إرسال واحد في كل مرة: الطابور يُقرأ من جديد بعد كل تعليق
    private val sendLock = Mutex()

    private val connectivity: ConnectivityManager? = app.getSystemService(ConnectivityManager::class.java)

    /** عند عودة الاتصال (وعند بدء التطبيق إن وُجد اتصال): يُرسَل ما ينتظر في الطابور. */
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (_comments.value.any { it.queued }) flushQueue()
        }
    }

    /** عناوين GitHub: الحقيقية دائماً في نسخة الإصدار. */
    val endpoints: GitHubEndpoints get() = docs.endpoints

    /** معرّف تطبيق GitHub لتسجيل الدخول، أو null إن لم يُهيَّأ هذا البناء له. */
    private val clientId: String? get() = docs.clientId

    val canSignInWithGitHub: Boolean get() = clientId != null

    // جلسة لكل حساب، واحدة في العملية مع التحديث في الخلفية (RepoLensApp.sessions)
    private val sessions get() = docs.sessions

    private var deviceJob: Job? = null

    /** موضع التمرير لكل تبويب: يُحدَّث كثيراً، فيُحفظ خارج الحالة ويُدمج عند التنقل أو الحفظ. */
    private val scrolls = ConcurrentHashMap<String, Int>()

    /** موضع قائمة الموضع المفتوح في كل تبويب، ورقم الموضع في السجلّ الذي كُتب له (P4.27). */
    private data class ListPos(val entry: Int, val first: Int, val offset: Int)
    private val lists = ConcurrentHashMap<String, ListPos>()

    init {
        // استنساخ لم يكتمل (أُغلق التطبيق أثناءه) لا يُستأنف: نحذفه ليُضاف من جديد
        val unfinished = _state.value.repos.filter { it.lastFetchedAt == null }
        if (unfinished.isNotEmpty()) _state.update { s -> s.copy(repos = s.repos - unfinished.toSet()) }
        repos.register(_state.value.repos)
        val startedAt = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) { repos.removeOrphans(startedAt) }
        viewModelScope.launch(Dispatchers.IO) {
            // حساب في الحالة بلا رمز يُفتح (نسخة احتياطية على جهاز آخر، مفتاح مُسح): يبقى بربط مستودعاته
            // ويُطلب رمزه من جديد
            val unreadable = _state.value.accounts.filter { !it.signedOut && !sessions.of(it).signedIn() }.map { it.id }.toSet()
            if (unreadable.isNotEmpty()) {
                _state.update { s -> s.copy(accounts = s.accounts.map { if (it.id in unreadable) it.copy(signedOut = true) else it }) }
                message(str(R.string.sign_in_again), str(R.string.sign_in)) { openSettings(SettingsTab.ACCOUNT) }
            }
        }
        @OptIn(FlowPreview::class)
        viewModelScope.launch(Dispatchers.IO) {
            _state.drop(1).debounce(400).collect { docs.store.save(withScrolls(it)) }
        }
        // التعليقات تُكتب فور تغيّرها وبالترتيب: نص كتبه المستخدم لا ينتظر
        viewModelScope.launch(Dispatchers.IO) {
            _comments.drop(1).collect { docs.comments.save(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _remote.drop(1).collect { docs.remoteComments.save(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _notes.drop(1).collect { docs.notes.save(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _notesSync.drop(1).collect { docs.notesSync.save(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _sharedNotes.drop(1).collect { docs.sharedNotes.save(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _gistTargets.drop(1).collect { docs.gistTargets.save(it) }
        }
        // المزامنة التلقائية: بعد فتح التطبيق بقليل، وبعد كل تغيير في الملاحظات بنصف دقيقة
        viewModelScope.launch {
            delay(3_000)
            if (notesSyncWanted()) syncNotes(manual = false)
        }
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            _notes.drop(1).debounce(30_000).collect { n -> if (n != notesAtSync && notesSyncWanted()) syncNotes(manual = false) }
        }
        // اختيار الملف الثاني للمقارنة يجري في شجرة مستودعه: الخروج منها إلى غيرها يلغيه
        viewModelScope.launch {
            _state.map { it.workspace.activeTab?.location }.distinctUntilChanged().collect { l ->
                val p = _comparePick.value ?: return@collect
                if (l !is Location.Dir || l.repoId != p.repoId) _comparePick.value = null
            }
        }
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback) }
        // الجدولة تبقى بعد إعادة التشغيل، وتُصحَّح هنا إن اختلفت عن الإعداد (نسخة احتياطية مستعادة مثلاً)
        UpdateSchedule.apply(app, _state.value.settings.background)
    }

    override fun onCleared() {
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = localized().getString(id, *args)

    /** سياق بلغة الواجهة المختارة (P4.48)، يُعاد إنشاؤه حين تتغيّر. */
    private var localizedFor: Pair<AppLanguage, Context>? = null

    private fun localized(): Context {
        val language = _state.value.settings.language
        localizedFor?.takeIf { it.first == language }?.let { return it.second }
        return AppLocale.wrap(getApplication<Application>(), language).also { localizedFor = language to it }
    }

    /** رسالة قصيرة أسفل الشاشة من نص في الموارد (لما تفعله الشاشات بنفسها، كالتصدير). */
    fun say(@StringRes id: Int) = message(str(id))

    /** رسالة يفتح اللمس عليها، أو على زرها [action]، ما يفعله [run]: كفتح صفحة حُفظت للتو (P4.36). */
    fun sayTapToRun(@StringRes id: Int, @StringRes action: Int, run: () -> Unit) {
        _messages.tryEmit(UiMessage(str(id), str(action), run, tap = true))
    }

    private fun message(text: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
        _messages.tryEmit(UiMessage(text, actionLabel, action))
    }

    private fun sanitize(s: AppState): AppState {
        val ids = s.repos.map { it.id }.toSet()
        // تبويبات تشير إلى مستودع محذوف تعود إلى الصفحة الرئيسية
        val tabs = s.workspace.tabs.map { t ->
            if (t.entries.any { e ->
                    val l = e.location
                    (l.repoId != null && l.repoId !in ids) || (l is Location.Folder && s.folders.none { it.id == l.folderId })
                }
            ) Tab.new(t.id, Location.Home) else t
        }
        val ws = if (tabs.isEmpty()) Workspace().open(Tab.new(newId(), Location.Home)) else s.workspace.copy(tabs = tabs, active = s.workspace.active.coerceIn(0, tabs.lastIndex))
        return s.copy(workspace = ws)
    }

    private fun withScrolls(s: AppState): AppState {
        if (scrolls.isEmpty() && lists.isEmpty()) return s
        return s.copy(workspace = s.workspace.copy(tabs = s.workspace.tabs.map { t -> withList(scrolls[t.id]?.let { t.withScroll(it) } ?: t) }))
    }

    /** موضع القائمة المؤقت إن كُتب للموضع الحالي من السجلّ، لا لموضع غادره التبويب. */
    private fun withList(t: Tab): Tab = lists[t.id]?.takeIf { it.entry == t.index }?.let { t.withList(it.first, it.offset) } ?: t

    /** يدمج موضع التمرير المؤقت لتبويب (العارض أو القائمة) في سجلّه قبل التنقل منه. */
    private fun flushScroll(tabId: String) {
        val y = scrolls.remove(tabId)
        val list = lists.remove(tabId)
        if (y == null && list == null) return
        _state.update {
            it.copy(workspace = it.workspace.update(tabId) { t ->
                val scrolled = y?.let(t::withScroll) ?: t
                if (list != null && list.entry == t.index) scrolled.withList(list.first, list.offset) else scrolled
            })
        }
    }

    fun saveNow() {
        val s = withScrolls(_state.value)
        viewModelScope.launch(Dispatchers.IO) { docs.store.save(s) }
    }

    private fun newId() = UUID.randomUUID().toString().take(12)

    fun repoEntry(id: String?): RepoEntry? = _state.value.repo(id)

    // ───────── التبويبات والتنقل ─────────

    val activeTab: Tab? get() = _state.value.workspace.activeTab

    /** تبويب الإعدادات المعروض: يبقى ما اختير آخر مرة، ورسائل الدخول تفتح على الحساب. */
    val settingsTab = MutableStateFlow(SettingsTab.DISPLAY)

    /**
     * يفتح الإعدادات من أي شاشة (P4.32): تُدفع على سجلّ التبويب فيعود الرجوع منها إلى حيث كانت. وإن كانت
     * الإعدادات هي المعروضة اكتفى بتبديل التبويب.
     */
    fun openSettings(tab: SettingsTab? = null) {
        tab?.let { settingsTab.value = it }
        if (activeTab?.location != Location.Settings) navigate(Location.Settings)
    }

    fun navigate(location: Location, newTab: Boolean = false, background: Boolean = false) {
        if (newTab) {
            val tab = Tab.new(newId(), location)
            _state.update { it.copy(workspace = it.workspace.open(tab, activate = !background)) }
            if (background) {
                message(str(R.string.opened_in_new_tab), str(R.string.open)) { selectTab(tab.id) }
            }
            return
        }
        val tab = activeTab ?: return navigate(location, newTab = true)
        flushScroll(tab.id)
        _state.update { it.copy(workspace = it.workspace.update(tab.id) { t -> t.push(location) }) }
        markOpened(location.repoId)
    }

    private var lastOpenedRepo: String? = null

    /**
     * يسجّل أن المستودع فُتح الآن، لترتيب «آخر فتح». الفتح المتتابع للمستودع نفسه لا يعيد الكتابة
     * (وإلا حُفظت الحالة عند كل تنقل داخله) إلا إن مضت خمس دقائق على آخر تسجيل.
     */
    private fun markOpened(repoId: String?) {
        if (repoId == null) return
        // ما جاء في الخلفية صار مرئياً: الفحص التالي يبدأ من آخره، والإشعار لا يذكره
        if (_state.value.repo(repoId)?.lastUpdate?.unseen == true) {
            updateRepo(repoId) { it.copy(lastUpdate = it.lastUpdate?.copy(unseen = false)) }
            // الإشعار يزول حين لا يبقى فيه مستودع لم يُرَ
            if (_state.value.repos.none { it.lastUpdate?.unseen == true }) UpdateNotifications.cancel(getApplication())
        }
        val now = System.currentTimeMillis()
        val last = _state.value.repo(repoId)?.lastOpenedAt
        if (repoId == lastOpenedRepo && last != null && now - last < OPENED_REFRESH_MS) return
        lastOpenedRepo = repoId
        updateRepo(repoId) { it.copy(lastOpenedAt = now) }
    }

    /** يستبدل الموضع الحالي (لتغيير خيار عرض دون إضافة خطوة في السجلّ). */
    fun replace(location: Location) {
        val tab = activeTab ?: return
        _state.update { it.copy(workspace = it.workspace.update(tab.id) { t -> t.replace(location) }) }
    }

    fun back(): Boolean {
        val tab = activeTab ?: return false
        if (!tab.canGoBack) return false
        flushScroll(tab.id)
        _state.update { it.copy(workspace = it.workspace.update(tab.id) { t -> t.back() }) }
        markOpened(activeTab?.location?.repoId)
        return true
    }

    fun forward() {
        val tab = activeTab ?: return
        flushScroll(tab.id)
        _state.update { it.copy(workspace = it.workspace.update(tab.id) { t -> t.forward() }) }
        markOpened(activeTab?.location?.repoId)
    }

    fun selectTab(id: String) {
        activeTab?.let { flushScroll(it.id) }
        _state.update { it.copy(workspace = it.workspace.select(id)) }
        markOpened(activeTab?.location?.repoId)
    }

    fun newTab(location: Location = Location.Home) = navigate(location, newTab = true)

    fun closeTab(id: String) {
        scrolls.remove(id)
        lists.remove(id)
        _state.update {
            var ws = it.workspace.close(id)
            if (ws.tabs.isEmpty()) ws = ws.open(Tab.new(newId(), Location.Home))
            it.copy(workspace = ws)
        }
    }

    fun setScroll(tabId: String, y: Int) {
        scrolls[tabId] = y
    }

    /** أول عنصر ظاهر من قائمة الموضع [entry] في التبويب وإزاحته: يُحفظ في السجلّ عند التنقل منه. */
    fun setList(tabId: String, entry: Int, first: Int, offset: Int) {
        lists[tabId] = ListPos(entry, first, offset)
    }

    // ───────── الروابط من العارض ─────────

    /**
     * يفتح هدف رابط ضغطه المستخدم في العارض: ملف أو مجلد في المستودع، أو رابط خارجي. الضغط المطوّل
     * ([longPress]) يعرض قائمته ([linkMenu]) بدل فتحه.
     */
    fun openLink(tabId: String, target: JSONObject, longPress: Boolean) {
        when (target.optString("kind")) {
            "external" -> {
                val url = target.getString("url")
                // Issue أو Pull Request في المستودع نفسه: صفحته في التطبيق
                val item = itemLink(tabId, url)
                when {
                    longPress -> _linkMenu.value = LinkMenu(tabId, location = item, url = url)
                    item != null -> if (_state.value.workspace.activeTab?.id == tabId) navigate(item)
                    else -> _external.tryEmit(url)
                }
            }
            "repo" -> viewModelScope.launch {
                val tab = _state.value.workspace.tabs.firstOrNull { it.id == tabId } ?: return@launch
                val current = tab.location
                val repoId = current.repoId ?: return@launch
                val link = RepoLinks.Link(
                    path = target.getString("path"),
                    ref = target.optString("ref").takeIf { it.isNotEmpty() },
                    anchor = target.optString("anchor").takeIf { it.isNotEmpty() },
                    line = target.optInt("line", -1).takeIf { it > 0 },
                    lineEnd = target.optInt("lineEnd", -1).takeIf { it > 0 },
                )
                // ملف فُتح من خارج التطبيق: رابطه إلى ملف فُتح معه يُفتح، ولا مستودع وراءه (P4.51)
                if (OpenedFiles.isOpened(repoId)) {
                    val found = withContext(Dispatchers.IO) { RepoLinks.resolveOpened(repos.local(repoId), link) }
                    if (found != null && _state.value.workspace.activeTab?.id == tabId) navigate(found, newTab = longPress)
                    return@launch
                }
                val entry = repoEntry(repoId) ?: return@launch
                // في النسخة المعروضة أو مرجع الرابط، أو ملف محلي على رأس الفرع (مشترك مع سطح المكتب، P5.12)
                val target2 = withContext(Dispatchers.IO) {
                    repos.get(repoId)?.let { repo -> RepoLinks.resolve(repoId, entry.branch, repo, repos.local(repoId), current, link) }
                }
                if (target2 == null) {
                    message(str(R.string.link_not_found, link.path))
                    return@launch
                }
                if (longPress) _linkMenu.value = LinkMenu(tabId, location = target2)
                else if (_state.value.workspace.activeTab?.id == tabId) navigate(target2)
            }
        }
    }

    fun closeLinkMenu() {
        _linkMenu.value = null
    }

    // ───────── الـ Issues والـ Pull Requests ─────────

    private val _itemLists = MutableStateFlow<Map<Location.Issues, ItemsView>>(emptyMap())
    val itemLists: StateFlow<Map<Location.Issues, ItemsView>> = _itemLists

    private val _items = MutableStateFlow<Map<String, ItemView>>(emptyMap())
    val items: StateFlow<Map<String, ItemView>> = _items

    fun itemKey(repoId: String, number: Int) = "$repoId#$number"

    /** المستودع على GitHub (أو على الخادم الوهمي في نسخة الاختبار): له Issues وPull Requests. */
    fun onGitHub(entry: RepoEntry): Boolean = GitHubLinks.onGitHub(entry, endpoints)

    /** أساس صفحات GitHub في المتصفح. */
    val gitHubWeb: String get() = endpoints.loginBase

    /** موقع المستودع على الويب (P4.33): GitHub أو GitLab أو Bitbucket أو Codeberg أو غيرها، لاسم الزر وروابطه. */
    fun site(entry: RepoEntry): RepoSite? = WebLinks.site(entry, endpoints, AccountBinding.of(_state.value.accounts, entry))

    /**
     * صفحة الموقع لما هو مفتوح ([loc]): المجلد أو الملف أو المقارنة أو السجلّ، لا المستودع وحده (P4.28)،
     * بصيغة موقع المستودع (P4.33). أصل الـ commit يُقرأ من النسخة على الجهاز، لتُفتح صفحة الـ commit حين
     * تكون المقارنة معه.
     */
    fun webAt(entry: RepoEntry, loc: Location): String? = site(entry)?.let { s ->
        WebLinks.at(s, entry, loc) { rev -> runCatching { repos.get(entry.id)?.parentOf(rev) }.getOrNull() }
    }

    fun openOnWeb(entry: RepoEntry, loc: Location) {
        webAt(entry, loc)?.let(::openUrl)
    }

    /** ينسخ مساراً في المستودع [repoId] مسبوقاً باسمه (P4.33). */
    fun copyPath(repoId: String?, path: String) {
        val name = repoEntry(repoId)?.name
        copyToClipboard(if (name == null) path else PathParts.withRepo(name, path))
    }

    /** يطلب من GitHub بحساب المستودع إن كان له حساب على GitHub، وإلا بلا رمز (المستودعات العامة، بحدّ أدنى من الطلبات). */
    private fun <T> withGitHubOrPublic(entry: RepoEntry, block: (GitHubApi) -> T): Result<T> =
        withGitHub(entry, block) ?: runCatching { block(GitHubApi("", endpoints)) }

    private fun itemsError(entry: RepoEntry, e: Throwable?): String = when (ItemsProblem.of(e, signedIn = gitHubAccountOf(entry) != null)) {
        ItemsProblem.ISSUES_OFF -> str(R.string.gh_issues_disabled)
        ItemsProblem.NETWORK -> str(R.string.error_network)
        ItemsProblem.RATE_LIMITED -> str(R.string.error_rate_limited)
        ItemsProblem.SIGN_IN_FOR_MORE -> str(R.string.gh_limited_sign_in)
        ItemsProblem.NO_ACCESS -> str(R.string.gh_no_access)
        ItemsProblem.SIGN_IN_TO_READ -> str(R.string.gh_sign_in_to_read)
        ItemsProblem.OTHER -> str(R.string.error_generic, e?.message ?: e?.javaClass?.simpleName.orEmpty())
    }

    /** يقرأ أول صفحة من القائمة (أو التالية بـ [more]). ما قُرئ يبقى حتى يُطلب من جديد ([force]). */
    fun loadItems(loc: Location.Issues, more: Boolean = false, force: Boolean = false) {
        val entry = repoEntry(loc.repoId) ?: return
        val remote = entry.remote ?: return
        val now = _itemLists.value[loc]
        if (now?.loading == true) return
        if (!more && !force && now != null && now.error == null) return
        val page = if (more) (now?.page ?: 0) + 1 else 1
        _itemLists.update { it + (loc to (if (more) now ?: ItemsView() else ItemsView()).copy(loading = true, error = null)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { withGitHubOrPublic(entry) { it.items(remote, loc.pulls, loc.closed, loc.query, page) } }
            _itemLists.update { all ->
                val before = if (more) all[loc] ?: ItemsView() else ItemsView()
                all + (loc to result.fold(
                    { p -> ItemsView((before.items + p.items).distinctBy { it.number }, page, p.more) },
                    { e -> before.copy(loading = false, error = itemsError(entry, e)) },
                ))
            }
        }
    }

    /** يقرأ Issue أو Pull Request ومحادثته. */
    fun loadItem(repoId: String, number: Int, force: Boolean = false) {
        val entry = repoEntry(repoId) ?: return
        val remote = entry.remote ?: return
        val key = itemKey(repoId, number)
        val now = _items.value[key]
        if (now?.loading == true) return
        if (!force && now?.item != null && now.error == null) return
        _items.update { it + (key to (now ?: ItemView()).copy(loading = true, error = null)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                withGitHubOrPublic(entry) { api -> api.item(remote, number).let { item -> item to api.conversation(remote, item) } }
            }
            _items.update { all ->
                val before = all[key] ?: ItemView()
                all + (key to result.fold(
                    { (item, entries) -> ItemView(item, entries, readAt = System.currentTimeMillis()) },
                    { e -> before.copy(loading = false, error = itemsError(entry, e)) },
                ))
            }
        }
    }

    /** يكتب تعليقاً في محادثة Issue أو Pull Request بحساب المستخدم، ثم يقرؤها من جديد. [done] بالنجاح أو الفشل. */
    fun replyToItem(repoId: String, number: Int, body: String, done: (Boolean) -> Unit) {
        val entry = repoEntry(repoId) ?: return
        val remote = entry.remote ?: return
        if (gitHubAccountOf(entry) == null) {
            message(str(R.string.gh_sign_in_to_reply), str(R.string.repo_account)) { chooseAccountFor.value = entry.id }
            done(false)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { withGitHub(entry) { it.createIssueComment(remote, number, body.trim()) } }
            when {
                result == null -> done(false)
                result.isSuccess -> {
                    done(true)
                    message(str(R.string.gh_reply_sent))
                    loadItem(repoId, number, force = true)
                }
                else -> {
                    done(false)
                    message(itemsError(entry, result.exceptionOrNull()))
                }
            }
        }
    }

    /**
     * ملفات Pull Request مقارنةً في التطبيق: يجلب فرعه (`refs/pull/<n>/head`، ولو من مستودع آخر) ثم يفتح
     * الملفات المتغيرة بين نقطة تفرّعه وآخر commit فيه، كما يعرضها GitHub.
     */
    fun openPullFiles(repoId: String, item: GitHubItem) {
        val entry = repoEntry(repoId) ?: return
        if (_operations.value.containsKey(repoId)) return
        val reporter = ProgressReporter { p -> updateOp(repoId) { it.copy(progress = p) } }
        _operations.update { it + (repoId to Operation(OpKind.FETCH, reporter = reporter)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val repo = repos.get(repoId) ?: error("repository not found")
                    repos.exclusive(repoId) {
                        withGit(entry.url, accountOf(entry)) { repo.fetchPull(item.number, listOfNotNull(item.baseSha, item.base), it) }
                    }
                }
            }
            _operations.update { it - repoId }
            result.onSuccess { range ->
                if (range == null) message(str(R.string.gh_pull_not_found, item.number))
                else navigate(Location.Changes(repoId, range.first.name, range.second.name, "#${item.number} ${item.title}"))
            }.onFailure { e -> if (!reporter.cancelled) reportGitFailure(e, entry.url, accountOf(entry), entry.id) }
        }
    }

    /** رابط إلى Issue أو Pull Request في المستودع المعروض نفسه: يُفتح في التطبيق. */
    private fun itemLink(tabId: String, url: String): Location.Issue? {
        val tab = _state.value.workspace.tabs.firstOrNull { it.id == tabId } ?: return null
        val entry = tab.location.repoId?.let(::repoEntry) ?: return null
        if (!onGitHub(entry)) return null
        val number = GitHubLinks.item(url, entry.remote) ?: return null
        return Location.Issue(entry.id, number)
    }

    // ───────── مقارنة ملفين ─────────

    /**
     * يبدأ مقارنة [side] بملف آخر يختاره المستخدم من شجرة المستودع. من ملف مفتوح ([browse]) تُفتح
     * أولاً شجرة مجلده بنسخته؛ ومن الشجرة يبقى حيث هو.
     */
    fun startComparePick(side: CompareSide, browse: Boolean = false) {
        if (browse) navigate(Location.Dir(side.repoId, side.path.substringBeforeLast('/', ""), side.rev))
        _comparePick.value = side
    }

    fun cancelComparePick() {
        _comparePick.value = null
    }

    /** يكمل المقارنة التي بدأت بـ [startComparePick] بالملف [other]: الملف الأول جهتها الجديدة، و[other] أصلها. */
    fun finishComparePick(other: CompareSide, newTab: Boolean = false) {
        val first = _comparePick.value ?: return
        val entry = repoEntry(first.repoId) ?: return
        val d = FileCompare.diff(first, other, entry.branch)
        if (d == null) {
            message(str(R.string.compare_same_file))
            return
        }
        _comparePick.value = null
        navigate(d, newTab = newTab, background = newTab)
    }

    /** يفتح مقارنة [main] بـ [other] مباشرة (من قائمة رابط في العارض). */
    fun compareFiles(main: CompareSide, other: CompareSide) {
        val entry = repoEntry(main.repoId) ?: return
        FileCompare.diff(main, other, entry.branch)?.let { navigate(it) } ?: message(str(R.string.compare_same_file))
    }

    /** يبدّل جهتي مقارنة ملفين في موضعها (لا خطوة جديدة في السجلّ). */
    fun swapCompare(d: Location.Diff) {
        val entry = repoEntry(d.repoId) ?: return
        FileCompare.swap(d, entry.branch)?.let(::replace)
    }

    fun brokenAnchor(anchor: String) = message(str(R.string.anchor_not_found, anchor))

    // ───────── المستودعات ─────────

    /**
     * يستنسخ مستودعاً. [accountId] الحساب الذي يُستنسخ به ويُحدَّث (P4.43): ما اختاره المستخدم، أو null بلا
     * حساب. حساب ليس على خادم الرابط لا يُربط به.
     */
    fun addRepo(rawUrl: String, branch: String?, shallow: Boolean, accountId: String?) {
        val url = normalizeRepoUrl(rawUrl)
        if (_state.value.repos.any { normalizeRepoUrl(it.url).equals(url, ignoreCase = true) }) {
            message(str(R.string.repo_exists))
            return
        }
        val id = newId()
        val remote = RemoteIdentity.parse(url)
        // فُتحت الإضافة من داخل مجلد: يُضاف المستودع إليه
        val into = activeTab?.takeIf { it.location == Location.AddRepo && it.canGoBack }
            ?.let { t -> t.entries[t.index - 1].location as? Location.Folder }?.folderId
            ?.takeIf { f -> _state.value.folders.any { it.id == f } }
        val entry = RepoEntry(
            id = id,
            name = remote?.name ?: url.substringAfterLast('/').removeSuffix(".git"),
            url = url,
            branch = branch?.takeIf { it.isNotBlank() }?.trim().orEmpty(),
            dirName = id,
            shallow = shallow,
            addedAt = System.currentTimeMillis(),
            remote = remote,
            folder = into,
            accountId = AccountBinding.candidates(_state.value.accounts, url).firstOrNull { it.id == accountId }?.id,
        )
        val account = AccountBinding.of(_state.value.accounts, entry)
        _state.update { it.copy(repos = it.repos + entry) }
        repos.register(_state.value.repos)
        val reporter = ProgressReporter { p -> updateOp(id) { it.copy(progress = p) } }
        _operations.update { it + (id to Operation(OpKind.CLONE, reporter = reporter)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val repo = withGit(url, account) { repos.clone(entry, entry.branch.ifEmpty { null }, reporter, it) }
                    repo.defaultBranch() ?: repo.branches().firstOrNull().orEmpty()
                }
            }
            _operations.update { it - id }
            result.onSuccess { def ->
                updateRepo(id) { it.copy(branch = it.branch.ifEmpty { def }, lastFetchedAt = System.currentTimeMillis()) }
                readComments(id)
                val tab = activeTab
                // من القائمة التي أُضيف إليها (الرئيسية أو مجلده) يُفتح المستودع الجديد
                if (tab?.location == Location.Home || (into != null && tab?.location == Location.Folder(into))) navigate(Location.Dir(id))
            }.onFailure { e ->
                _state.update { s -> s.copy(repos = s.repos.filterNot { it.id == id }) }
                repos.register(_state.value.repos)
                if (!reporter.cancelled) reportGitFailure(e, url, account) else message(str(R.string.cancelled))
            }
        }
    }

    /**
     * يستورد مجلداً اختير بـ SAF مستودعاً (P4.58): فيه git فيُستنسخ منه ويُحدَّث من commits فروعه، أو ملفات فقط
     * فتُحفظ لقطة تتجدد عند كل تحديث تغيّر فيه شيء ([FolderImport]). إذن قراءته يُحفظ، ولا يُكتب فيه شيء.
     */
    fun importFolder(tree: Uri) {
        val location = tree.toString()
        _state.value.repos.firstOrNull { it.source?.location == location }?.let {
            message(str(R.string.folder_already_imported, it.name))
            return
        }
        val app = getApplication<Application>()
        runCatching { app.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val id = newId()
        val into = activeTab?.location.let { it as? Location.Folder }?.folderId?.takeIf { f -> _state.value.folders.any { it.id == f } }
        val label = SafFolder.label(tree)
        val entry = RepoEntry(
            id = id, name = label.substringAfterLast('/').ifBlank { label }, url = location, branch = "", dirName = id,
            addedAt = System.currentTimeMillis(), folder = into, source = FolderSource(location, git = false),
        )
        _state.update { it.copy(repos = it.repos + entry) }
        repos.register(_state.value.repos)
        val reporter = ProgressReporter { p -> updateOp(id) { it.copy(progress = p) } }
        _operations.update { it + (id to Operation(OpKind.CLONE, reporter = reporter)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { repos.importFolder(entry, SafFolder.root(app, tree), importCache(id), reporter) }
            }
            _operations.update { it - id }
            result.onSuccess { r ->
                updateRepo(id) {
                    it.copy(
                        name = FolderImport.displayName(it.name, r.origin), branch = r.branch, lastFetchedAt = System.currentTimeMillis(),
                        remote = r.origin?.let { o -> RemoteIdentity.parse(o) }, source = FolderSource(location, git = r.git),
                    )
                }
                if (r.skipped.isNotEmpty()) message(str(R.string.folder_skipped, r.skipped.size, r.skipped.take(3).joinToString(", ")))
                val tab = activeTab
                if (tab?.location == Location.Home || (into != null && tab?.location == Location.Folder(into))) navigate(Location.Dir(id))
            }.onFailure { e ->
                _state.update { s -> s.copy(repos = s.repos.filterNot { it.id == id }) }
                repos.register(_state.value.repos)
                importCache(id).deleteRecursively()
                runCatching { app.contentResolver.releasePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                if (reporter.cancelled || e is java.util.concurrent.CancellationException) message(str(R.string.cancelled))
                else message(str(R.string.folder_import_failed, folderFailure(e)))
            }
        }
    }

    /** نسخة `.git` من مجلد مستورد بـ SAF (P4.58): مؤقتة، يُعاد بناؤها إن مُسحت. */
    private fun importCache(id: String) = File(getApplication<Application>().cacheDir, "imports/$id")

    /** سبب تعذّر استيراد مجلد أو تحديثه منه. */
    private fun folderFailure(e: Throwable): String = when {
        e is FolderImport.FolderGone && e.notGit -> str(R.string.folder_not_git)
        e is FolderImport.FolderGone -> str(R.string.folder_gone)
        else -> e.message ?: e.javaClass.simpleName
    }

    /** يترك شاشة الإضافة: إلى ما قبلها، أو إلى قائمة المستودعات إن فُتحت في تبويب وحدها. */
    fun leaveAddRepo() {
        if (!back()) replace(Location.Home)
    }

    /**
     * يقرأ من موقع الحساب [accountId] المستودعات التي يصل إليها (P4.43). تبقى القائمة المقروءة إلى أن يُطلب
     * تحديثها ([force]) أو يتغيّر الحساب.
     */
    fun loadAccountRepos(accountId: String, force: Boolean = false) {
        val account = _state.value.accounts.firstOrNull { it.id == accountId && !it.signedOut } ?: return
        val now = _accountRepos.value[accountId]
        if (now == AccountRepos.Loading || (!force && now is AccountRepos.Loaded)) return
        _accountRepos.update { it + (accountId to AccountRepos.Loading) }
        accountReposJobs[accountId] = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { withAccount(account) { token -> HostApis.forAccount(account, token).reachable() } }
            // null: الدخول انتهى أثناء الطلب، وقيل ذلك في رسالته
            val failure = result?.exceptionOrNull() as? Exception
            val state = when {
                result == null -> AccountRepos.None
                failure == null -> AccountRepos.Loaded(result.getOrThrow())
                (failure as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED -> {
                    signedOutBySite(account)
                    AccountRepos.None
                }
                (failure as? GitHubException)?.kind == GitHubErrorKind.NETWORK -> AccountRepos.Failed(str(R.string.error_network))
                (failure as? GitHubException)?.kind == GitHubErrorKind.RATE_LIMITED -> AccountRepos.Failed(str(R.string.error_rate_limited))
                else -> AccountRepos.Failed(str(R.string.account_repos_failed, failure.message ?: failure.javaClass.simpleName))
            }
            _accountRepos.update { it + (accountId to state) }
        }
    }

    /** صفحة GitHub التي يختار فيها المستخدم المستودعات التي يراها التطبيق. */
    val chooseReposUrl: String
        get() = DebugHooks.appSlug(getApplication())?.let { "${endpoints.loginBase}/apps/$it/installations/new" }
            ?: "${endpoints.loginBase}/settings/installations"

    fun cancelOperation(id: String) {
        _operations.value[id]?.reporter?.cancelled = true
    }

    private fun updateOp(id: String, f: (Operation) -> Operation) {
        _operations.update { ops -> ops[id]?.let { ops + (id to f(it)) } ?: ops }
    }

    private fun updateRepo(id: String, f: (RepoEntry) -> RepoEntry) {
        _state.update { s -> s.copy(repos = s.repos.map { if (it.id == id) f(it) else it }) }
    }

    fun fetch(id: String, quiet: Boolean = false) {
        val entry = repoEntry(id) ?: return
        if (_operations.value.containsKey(id)) return
        val reporter = ProgressReporter { p -> updateOp(id) { it.copy(progress = p) } }
        _operations.update { it + (id to Operation(OpKind.FETCH, reporter = reporter)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val repo = repos.get(id) ?: error("repository not found")
                    // لا يجلب التحديث في الخلفية في المستودع نفسه في الأثناء
                    repos.exclusive(id) {
                        val source = entry.source
                        // مستودع من مجلد على الجهاز: من المجلد، لا من الشبكة (P4.58)
                        val updates = if (source != null) {
                            FolderImport.refresh(repo, source, SafFolder.root(getApplication(), Uri.parse(source.location)), importCache(id), System.currentTimeMillis(), reporter).updates
                        } else withGit(entry.url, accountOf(entry)) { repo.fetch(credentials = it, monitor = reporter) }
                        // ما جاء في الخلفية ولم يُرَ يُضَمّ إلى هذا التحديث، ويراه المستخدم الآن في الرسالة
                        repo.updateRecord(updates, entry.branch, repoEntry(id)?.lastUpdate, System.currentTimeMillis(), unseen = false)
                    }
                }
            }
            _operations.update { it - id }
            result.onSuccess { record ->
                updateRepo(id) { it.copy(lastFetchedAt = System.currentTimeMillis(), lastUpdate = record ?: it.lastUpdate) }
                // اسمه على موقعه، مرة في اليوم: إن تغيّر يتبعه (P4.47)
                viewModelScope.launch(Dispatchers.IO) { followRename(id) }
                // التحديث يجلب أيضاً ما كُتب على GitHub من تعليقات
                readComments(id)
                if (record == null) {
                    if (!quiet) message("${entry.name}: ${str(R.string.up_to_date)}")
                } else {
                    message(str(R.string.updated_files, entry.name, record.changedFiles), str(R.string.view_changes)) {
                        navigate(Location.Changes(id, record.fromRev, record.toRev, entry.name))
                    }
                }
            }.onFailure { e -> if (!reporter.cancelled) reportGitFailure(e, entry.url, accountOf(entry), entry.id) }
        }
    }

    fun fetchAll() = _state.value.repos.forEach { fetch(it.id, quiet = true) }

    /**
     * يسأل موقع المستودع [id] عن اسمه الآن، مرة في اليوم على الأكثر، بحسابه أو بلا رمز إن لم يكن له حساب (P4.47).
     * إن تغيّر اسمه أو مالكه صار رابطه وهويته واسمه الظاهر الجديدين، ورابط origin في نسخته، وبقي كل ما فيه. يُستدعى
     * خارج الخيط الرئيسي.
     */
    private fun followRename(id: String) {
        val entry = repoEntry(id) ?: return
        val site = site(entry)
        val now = System.currentTimeMillis()
        if (!RepoRenames.due(entry, site, now) || site == null) return
        val remote = entry.remote ?: return
        val account = accountOf(entry)
        val fullName = account?.let { a -> withAccount(a) { token -> HostApis.forAccount(a, token).fullName(remote.owner, remote.name) }?.getOrNull() }
            ?: HostApis.anonymous(site, endpoints)?.let { RepoRenames.ask(entry, it) }
        updateRepo(id) { it.copy(renameCheckedAt = now) }
        val after = fullName?.let { name -> repoEntry(id)?.let { RepoRenames.follow(it, name) } } ?: return
        runCatching { repos.get(id)?.setOriginUrl(after.url) }
        updateRepo(id) { it.copy(url = after.url, remote = after.remote, name = after.name) }
        val (old, new) = RepoRenames.describe(entry, after)
        message(str(R.string.repo_renamed, old, new))
    }

    // ───────── مجلدات المستودعات ─────────

    /** ينشئ مجلداً (أو يجد الموجود بالاسم نفسه)، وينقل إليه [moveRepo] إن أُعطي. يعيد معرّفه، أو null لاسم فارغ. */
    fun createFolder(name: String, moveRepo: String? = null): String? {
        val newId = newId()
        val now = System.currentTimeMillis()
        var folder: String? = null
        _state.update { s ->
            val (created, id) = RepoFolders.create(s, newId, name, now)
            folder = id
            if (moveRepo != null && id != null) RepoFolders.move(created, moveRepo, id) else created
        }
        return folder
    }

    fun renameFolder(id: String, name: String) = _state.update { RepoFolders.rename(it, id, name) }

    /** يزيل المجلد وحده: مستودعاته تعود إلى المستوى الأعلى. والتبويب المفتوح عليه يعود خطوة. */
    fun deleteFolder(id: String) {
        _state.update { RepoFolders.delete(it, id) }
        if (activeTab?.location == Location.Folder(id) && !back()) replace(Location.Home)
    }

    fun moveRepo(repoId: String, folderId: String?) = _state.update { RepoFolders.move(it, repoId, folderId) }

    fun fetchFolder(folderId: String) = _state.value.repos.filter { it.folder == folderId }.forEach { fetch(it.id, quiet = true) }

    fun deleteRepo(id: String) {
        val entry = repoEntry(id) ?: return
        _state.update { s ->
            val ws = s.workspace.tabs.filter { t -> t.entries.any { it.location.repoId == id } }
                .fold(s.workspace) { w, t -> w.close(t.id) }
            s.copy(
                repos = s.repos.filterNot { it.id == id },
                workspace = if (ws.tabs.isEmpty()) ws.open(Tab.new(newId(), Location.Home)) else ws,
                readMarks = s.readMarks.filterKeys { !it.startsWith("$id\u0000") },
                directions = s.directions.filterKeys { !it.startsWith("$id\u0000") },
                tableWidths = s.tableWidths.filterKeys { !it.startsWith("$id\u0000") },
            )
        }
        _comments.update { list -> list.filterNot { it.repoId == id } }
        _notes.update { list -> list.filterNot { it.repoId == id } }
        _remote.update { it - id }
        // الـ gist نفسه يبقى على GitHub؛ ما يُنسى هو أنه لهذا المستودع
        _gistTargets.update { GistTargets.remove(it, id) }
        viewModelScope.launch(Dispatchers.IO) {
            repos.delete(entry)
            repos.register(_state.value.repos)
            // مجلد مستورد (P4.58): تُترك قراءته، ونسخة `.git` المؤقتة تُحذف. المجلد نفسه لا يُمسّ
            entry.source?.let { s ->
                importCache(id).deleteRecursively()
                if (_state.value.repos.none { it.source?.location == s.location }) {
                    runCatching { getApplication<Application>().contentResolver.releasePersistableUriPermission(Uri.parse(s.location), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                }
            }
        }
    }

    fun switchBranch(id: String, branch: String) {
        updateRepo(id) { it.copy(branch = branch, lastUpdate = null) }
        // تعليقات المراجعة تخص الـ Pull Request الخاص بالفرع السابق
        _remote.update { all -> all[id]?.let { list -> all + (id to list.filter { it.target != CommentTarget.REVIEW }) } ?: all }
        readComments(id)
    }

    /**
     * يشرح فشل استنساخ أو تحديث بما يستطيع المستخدم فعله (P4.43): الاتصال، أو اختيار حساب للمستودع [repoId]
     * أو إضافة حساب على موقعه، أو رمز حسابه [account] وصلاحياته. [repoId] null: فشل الاستنساخ عند الإضافة،
     * فلم يبقَ المستودع ليُختار له حساب.
     */
    private suspend fun reportGitFailure(e: Throwable, url: String, account: HostAccount?, repoId: String? = null) {
        if (e is FolderImport.FolderGone) return message(str(R.string.folder_update_failed, folderFailure(e)))
        val kind = gitErrorKind(e)
        val openAccounts: () -> Unit = { openSettings(SettingsTab.ACCOUNT) }
        val host = RemoteIdentity.parse(url)?.host ?: url
        when {
            kind == GitErrorKind.NETWORK -> message(str(R.string.error_network))
            kind == GitErrorKind.OTHER -> message(str(R.string.error_generic, e.message ?: e.javaClass.simpleName))
            account == null -> {
                val candidates = AccountBinding.candidates(_state.value.accounts, url)
                when {
                    candidates.isNotEmpty() && repoId != null ->
                        message(str(R.string.error_pick_account, host), str(R.string.repo_account)) { chooseAccountFor.value = repoId }
                    candidates.isNotEmpty() -> message(str(R.string.error_pick_account_adding, host))
                    url.startsWith("https://") -> message(str(R.string.error_sign_in_needed, host), str(R.string.add_account), openAccounts)
                    else -> message(str(if (kind == GitErrorKind.AUTH) R.string.error_auth_other_host else R.string.error_not_found))
                }
            }
            // الموقع يجيب «غير موجود» أو «غير مصرّح» للحالتين: يُسأل هل الرمز نفسه ما زال مقبولاً
            tokenRejected(account) -> signedOutBySite(account)
            // دخول تطبيق GitHub يصل إلى ما اختاره المستخدم فقط: يُدلّ على صفحة الاختيار
            account.kind == WebHostKind.GITHUB && account.viaApp ->
                message(str(R.string.error_not_chosen), str(R.string.choose_repos)) { openUrl(chooseReposUrl) }
            else -> message(str(R.string.error_no_access, account.label), str(R.string.settings_account), openAccounts)
        }
    }

    // ───────── الحسابات (P4.43) ─────────

    /** المستودع الذي تُعرض نافذة اختيار حسابه الآن، أو null. */
    val chooseAccountFor = MutableStateFlow<String?>(null)

    /** الحساب الذي تعرض شاشة الإضافة مستودعاته أولاً: آخر حساب أُضيف. */
    val addRepoAccount = MutableStateFlow<String?>(null)

    /** معرّف كل حساب أُضيف أو أُدخل له رمز جديد: به يُغلق نموذج الإضافة. */
    private val _accountAdded = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val accountAdded: SharedFlow<String> = _accountAdded

    /** حساب المستودع [entry]: الذي رُبط به وحده، أو null (بلا رمز). حساب خرج لا يُستعمل حتى يعود. */
    fun accountOf(entry: RepoEntry?): HostAccount? = entry?.let { AccountBinding.of(_state.value.accounts, it) }?.takeIf { !it.signedOut }

    /** حساب المستودع على GitHub: به وحده تُقرأ تعليقاته وتُرسَل ويُكتب في Issues. */
    private fun gitHubAccountOf(entry: RepoEntry?): HostAccount? = accountOf(entry)?.takeIf { it.kind == WebHostKind.GITHUB }

    fun hasGitHubAccount(repoId: String): Boolean = gitHubAccountOf(repoEntry(repoId)) != null

    /** رمز [account] الآن. قد يتصل بـ GitHub ليجدّده: يُستدعى خارج الخيط الرئيسي. */
    private fun token(account: HostAccount): String? {
        val session = sessions.of(account)
        val token = session.token()
        // رمز التجديد رُفض: الحساب خرج دون طلب المستخدم
        if (token == null && session.lapsed) signedOutBySite(account)
        return token
    }

    /**
     * الموقع لم يعد يقبل رمز [account] (انتهى أو أُلغي، أو سُحب الإذن): يُحذف رمزه ويبقى الحساب وربط مستودعاته
     * إلى أن يُدخل له رمز جديد. يُقال مرة واحدة. حساب آخر لا يُستعمل بدلاً منه.
     */
    private fun signedOutBySite(account: HostAccount) {
        val now = _state.value.accounts.firstOrNull { it.id == account.id } ?: return
        if (now.signedOut) return
        val lapsed = sessions.of(account).lapsed
        _state.update { s -> s.copy(accounts = s.accounts.map { if (it.id == account.id) it.copy(signedOut = true) else it }) }
        _accountRepos.update { it - account.id }
        viewModelScope.launch(Dispatchers.IO) { sessions.of(account).clear() }
        message(str(if (lapsed) R.string.account_lapsed else R.string.account_rejected, account.label), str(R.string.sign_in)) { openSettings(SettingsTab.ACCOUNT) }
    }

    /**
     * طلب إلى موقع [account] برمزه. رمز رُفض قبل موعده يُجدَّد (دخول تطبيق GitHub) ويُعاد الطلب مرة واحدة.
     * null إن لم يكن له رمز. يُستدعى خارج الخيط الرئيسي.
     */
    private fun <T> withAccount(account: HostAccount, block: (String) -> T): Result<T>? {
        val token = token(account) ?: return null
        val first = runCatching { block(token) }
        if ((first.exceptionOrNull() as? GitHubException)?.kind != GitHubErrorKind.UNAUTHORIZED) return first
        val fresh = sessions.of(account).renewAfterRejection(token) ?: return first
        return runCatching { block(fresh) }
    }

    /** طلب إلى GitHub بحساب المستودع [entry] على GitHub وحده؛ null إن لم يكن له. */
    private fun <T> withGitHub(entry: RepoEntry?, block: (GitHubApi) -> T): Result<T>? {
        val account = gitHubAccountOf(entry) ?: return null
        return withAccount(account) { token -> block(GitHubApi(token, HostApis.endpoints(account))) }
    }

    /**
     * استنساخ أو تحديث بحساب المستودع [account] وحده، أو بلا رمز إن كان null: الرمز لا يُعطى إلا لخادم حسابه
     * عبر https، ورمز رُفض قبل موعده يُجدَّد وتُعاد العملية مرة. يُستدعى خارج الخيط الرئيسي.
     */
    private fun <T> withGit(url: String, account: HostAccount?, block: (GitCredentials?) -> T): T =
        try {
            sessions.withGit(url, account, block)
        } finally {
            if (account != null && sessions.of(account).lapsed) signedOutBySite(account)
        }

    private suspend fun tokenRejected(account: HostAccount): Boolean = withContext(Dispatchers.IO) {
        val result = withAccount(account) { token -> HostApis.forAccount(account, token).user() } ?: return@withContext true
        (result.exceptionOrNull() as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED
    }

    /**
     * يضيف حساباً برمز ملصوق على [site] ([email]: بريد حساب Atlassian لـ Bitbucket): يُتحقق منه عند الموقع،
     * ثم يُحفظ مشفَّراً. رمز جديد لحساب موجود (الموقع والاسم نفسهما) يحلّ محل رمزه ويبقي ربط مستودعاته.
     */
    fun addAccount(site: HostSite, rawToken: String, email: String? = null) {
        val token = rawToken.trim()
        if (token.isEmpty() || _signIn.value != SignInState.Idle && _signIn.value !is SignInState.Failed) return
        if (site.needsEmail && email.isNullOrBlank()) return
        _signIn.value = SignInState.Checking
        viewModelScope.launch { finishAddAccount(site, TokenSet(token), email?.trim(), viaApp = false) }
    }

    /**
     * تسجيل الدخول بتطبيق GitHub: يُطلب رمز قصير يكتبه المستخدم على GitHub في متصفحه، ثم يُسأل GitHub
     * إلى أن يأذن. التطبيق لا يرى كلمة المرور، ولا سرّ فيه (docs/adr/0006-github-app-sign-in.md).
     * يُضاف حساب GitHub جديد، أو يتجدد دخول الحساب نفسه إن كان مضافاً.
     */
    fun signInWithGitHub() {
        val id = clientId ?: return
        if (_signIn.value != SignInState.Idle && _signIn.value !is SignInState.Failed) return
        _signIn.value = SignInState.Checking
        deviceJob = viewModelScope.launch {
            val auth = GitHubAuth(id, endpoints)
            val code = withContext(Dispatchers.IO) { runCatching { auth.start() } }.getOrElse { e ->
                _signIn.value = SignInState.Failed(signInError(e))
                return@launch
            }
            _signIn.value = SignInState.Device(code.userCode, code.verificationUri)
            var interval = code.interval
            while (true) {
                delay(interval * 1000L)
                if (System.currentTimeMillis() >= code.expiresAt) {
                    _signIn.value = SignInState.Failed(str(R.string.device_expired))
                    return@launch
                }
                val poll = withContext(Dispatchers.IO) { runCatching { auth.poll(code) } }.getOrElse { e ->
                    // انقطاع عابر والمستخدم في المتصفح: يُعاد السؤال إلى أن تنتهي مهلة الرمز
                    if ((e as? GitHubException)?.kind == GitHubErrorKind.NETWORK) return@getOrElse DevicePoll.Pending
                    _signIn.value = SignInState.Failed(signInError(e))
                    return@launch
                }
                when (poll) {
                    DevicePoll.Pending -> Unit
                    is DevicePoll.SlowDown -> interval = poll.interval
                    DevicePoll.Denied -> {
                        _signIn.value = SignInState.Failed(str(R.string.device_denied))
                        return@launch
                    }
                    DevicePoll.Expired -> {
                        _signIn.value = SignInState.Failed(str(R.string.device_expired))
                        return@launch
                    }
                    is DevicePoll.Granted -> {
                        _signIn.value = SignInState.Checking
                        finishAddAccount(HostSite.gitHub(endpoints), poll.tokens, null, viaApp = true)
                        return@launch
                    }
                }
            }
        }
    }

    /** يترك طلب الدخول الجاري: الرمز المعروض يبطل وحده بعد مهلته. */
    fun cancelSignIn() {
        deviceJob?.cancel()
        deviceJob = null
        if (_signIn.value is SignInState.Device || _signIn.value == SignInState.Checking) _signIn.value = SignInState.Idle
    }

    private suspend fun finishAddAccount(site: HostSite, tokens: TokenSet, email: String?, viaApp: Boolean) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val user = HostApis.forSite(site, tokens.access, email, viaApp = viaApp).user()
                val same = _state.value.accounts.firstOrNull {
                    it.kind == site.kind && it.webBase.equals(site.webBase, ignoreCase = true) && it.login.equals(user.login, ignoreCase = true)
                }
                val account = HostAccount(
                    id = same?.id ?: newId(),
                    kind = site.kind,
                    webBase = site.webBase,
                    apiBase = site.apiBase,
                    login = user.login,
                    name = user.name,
                    gitUser = user.gitUser,
                    email = email?.takeIf { site.needsEmail },
                    // رمز التطبيق يتجدد وحده: موعد انتهائه (8 ساعات) لا يهم المستخدم
                    tokenExpiresAt = if (viaApp) null else user.tokenExpiresAt,
                    // ترويسة صلاحيات رمز التطبيق فارغة ولا تعني شيئاً (P4.44)
                    scopes = if (viaApp) null else user.scopes,
                    viaApp = viaApp,
                    addedAt = same?.addedAt ?: System.currentTimeMillis(),
                )
                sessions.set(account, tokens)
                (same == null) to account
            }
        }
        result.onSuccess { (isNew, account) ->
            _state.update { s ->
                val list = if (isNew) s.accounts + account else s.accounts.map { if (it.id == account.id) account else it }
                s.copy(accounts = list)
            }
            _signIn.value = SignInState.Idle
            _accountRepos.update { it - account.id }
            _accountAdded.tryEmit(account.id)
            message(str(R.string.signed_in_as, account.label))
            if (isNew) {
                // بعد الإضافة يُسأل المستخدم عن المستودع: شاشة الإضافة تعرض مستودعات هذا الحساب
                addRepoAccount.value = account.id
                if (activeTab?.location != Location.AddRepo) navigate(Location.AddRepo)
                // مستودعات على خادمه بلا حساب: لا تُربط به إلا بطلب المستخدم
                val loose = _state.value.repos.filter { it.accountId == null && account.serves(it.url) }
                if (loose.isNotEmpty()) message(str(R.string.account_use_for, loose.size, account.label), str(R.string.use_account)) { bindLoose(account.id) }
            }
            // ما طُلب إرساله قبل الدخول (أو قبل انتهاء الرمز السابق) يُرسَل الآن
            flushQueue()
            _state.value.repos.filter { it.accountId == account.id }.forEach { readComments(it.id) }
        }.onFailure { e -> _signIn.value = SignInState.Failed(signInError(e, pasted = !viaApp)) }
    }

    /** يربط بالحساب [accountId] المستودعات التي على خادمه ولا حساب لها. */
    private fun bindLoose(accountId: String) {
        val account = _state.value.accounts.firstOrNull { it.id == accountId } ?: return
        val ids = _state.value.repos.filter { it.accountId == null && account.serves(it.url) }.map { it.id }.toSet()
        _state.update { s -> s.copy(repos = s.repos.map { if (it.id in ids) it.copy(accountId = accountId) else it }) }
        ids.forEach(::readComments)
    }

    /** يغيّر حساب المستودع [repoId] إلى [accountId] (حساب على خادم رابطه)، أو إلى لا حساب إن كان null. */
    fun setRepoAccount(repoId: String, accountId: String?) {
        val entry = repoEntry(repoId) ?: return
        val account = accountId?.let { id -> AccountBinding.candidates(_state.value.accounts, entry.url).firstOrNull { it.id == id } }
        updateRepo(repoId) { it.copy(accountId = account?.id) }
        chooseAccountFor.value = null
        // تعليقات GitHub تُقرأ بحسابه الجديد، وما في الطابور يُرسَل به
        _remote.update { it - repoId }
        commitsRead.removeAll { it.startsWith("$repoId ") }
        readComments(repoId)
        if (_comments.value.any { it.repoId == repoId && it.queued }) flushQueue()
    }

    private fun signInError(e: Throwable, pasted: Boolean = false): String = when ((e as? GitHubException)?.kind) {
        GitHubErrorKind.UNAUTHORIZED -> str(if (pasted) R.string.token_not_accepted else R.string.token_rejected)
        GitHubErrorKind.NETWORK -> str(R.string.error_network)
        GitHubErrorKind.RATE_LIMITED -> str(R.string.error_rate_limited)
        GitHubErrorKind.NOT_FOUND -> str(R.string.site_not_found)
        // التطبيق المسجَّل على GitHub غير مهيأ: لا يصلحه المستخدم، فيُدلّ على الطريق الآخر
        GitHubErrorKind.FORBIDDEN -> if (pasted) str(R.string.error_generic, e.message.orEmpty()) else str(R.string.sign_in_not_set_up, e.message.orEmpty().substringBefore(':'))
        else -> str(R.string.error_generic, e.message ?: e.javaClass.simpleName)
    }

    fun clearSignInError() {
        if (_signIn.value is SignInState.Failed) _signIn.value = SignInState.Idle
    }

    /**
     * يحذف الحساب [id] ورمزه من الجهاز. مستودعاته تبقى للقراءة بلا حساب، وتحديث الخاص منها يطلب اختيار حساب؛
     * لا يُربط بها حساب آخر وحده.
     */
    fun removeAccount(id: String) {
        _state.update { s -> s.copy(accounts = s.accounts.filterNot { it.id == id }, repos = AccountBinding.unbind(s.repos, id)) }
        accountReposJobs.remove(id)?.cancel()
        _accountRepos.update { it - id }
        if (addRepoAccount.value == id) addRepoAccount.value = null
        viewModelScope.launch(Dispatchers.IO) { sessions.forget(id) }
    }

    fun openUrl(url: String) {
        _external.tryEmit(url)
    }

    // ───────── التعليقات ─────────

    fun newCommentId(): String = newId()

    /** يحفظ تعليقاً جديداً، أو يستبدل تعليقاً بالمعرّف نفسه بعد تعديله. */
    fun saveComment(comment: Comment) {
        val isNew = _comments.value.none { it.id == comment.id }
        _comments.update { list -> if (isNew) list + comment else list.map { if (it.id == comment.id) comment else it } }
        val text = str(if (isNew) R.string.comment_saved else R.string.comment_updated)
        if (canSend(comment.repoId) && !comment.queued) message(text, str(R.string.send)) { sendComments(listOf(comment.id)) } else message(text)
    }

    /**
     * يضيف عنصراً إلى تعليق محفوظ. الرسالة تعرض «تراجع» تعيد التعليق كما كان، ما دام لم يُعدَّل بعدها:
     * عنصر أُضيف بلمسة خطأ لا يحتاج فتح التعليق وإزالته.
     */
    fun addElement(id: String, part: Part) {
        val before = _comments.value.firstOrNull { it.id == id } ?: return
        val after = before.copy(more = before.more + part, updatedAt = System.currentTimeMillis())
        _comments.update { list -> list.map { if (it.id == id) after else it } }
        message(str(R.string.comment_element_added), str(R.string.undo)) {
            _comments.update { list -> list.map { if (it.id == id && it == after) before else it } }
        }
    }

    /** يحذف التعليق من الجهاز. ما أُرسل منه يبقى على GitHub. */
    fun deleteComment(id: String) {
        val index = _comments.value.indexOfFirst { it.id == id }
        if (index < 0) return
        val removed = _comments.value[index]
        _comments.update { list -> list.filterNot { it.id == id } }
        message(str(if (removed.isSent) R.string.comment_removed_sent else R.string.comment_deleted), str(R.string.undo)) {
            _comments.update { list -> if (list.any { it.id == id }) list else list.toMutableList().apply { add(index.coerceAtMost(size), removed) } }
        }
    }

    // ───────── الملاحظات السريعة ─────────

    /** يحفظ ملاحظة جديدة، أو يستبدل ملاحظة بالمعرّف نفسه بعد تعديلها. */
    fun saveNote(note: Note) {
        val isNew = _notes.value.none { it.id == note.id }
        _notes.update { list -> if (isNew) list + note else list.map { if (it.id == note.id) note else it } }
        message(str(if (isNew) R.string.note_saved else R.string.note_updated))
    }

    fun deleteNote(id: String) {
        val index = _notes.value.indexOfFirst { it.id == id }
        if (index < 0) return
        val removed = _notes.value[index]
        _notes.update { list -> list.filterNot { it.id == id } }
        // يُحذف من أجهزته الأخرى ومن مشاركاته في المزامنة التالية (P4.52)
        _notesSync.update { it.deleted(id, System.currentTimeMillis()) }
        message(str(R.string.note_deleted), str(R.string.undo)) {
            _notes.update { list -> if (list.any { it.id == id }) list else list.toMutableList().apply { add(index.coerceAtMost(size), removed) } }
            _notesSync.update { it.restored(id) }
        }
    }

    /** أين صارت ملاحظات ملف في نسخة [commit] منه: سطورها، أو ما حلّ محلها ليبحث العارض فيه. */
    suspend fun placeNotes(repoId: String, path: String, commit: String, notes: List<Note>): List<NotePlace> {
        if (notes.isEmpty()) return emptyList()
        return withContext(Dispatchers.IO) {
            val git = repos.get(repoId) ?: return@withContext notes.map { NotePlace(it, null, it.more.map { null }) }
            NotePlacement.place(notes, commit) { c -> git.readFile(c, path)?.toString(Charsets.UTF_8) }
        }
    }

    /** مراحل النص الذي كُتبت عليه كل عبارة من [note] حتى رأس فرع المستودع (P4.51)؛ null إن لم يوجد المستودع. */
    suspend fun noteStages(note: Note): List<List<NoteStage>?>? = withContext(Dispatchers.IO) {
        val entry = repoEntry(note.repoId) ?: return@withContext null
        val git = repos.get(note.repoId) ?: return@withContext null
        runCatching { NoteStages.of(note, git, entry.branch) }.getOrNull()
    }

    // ───────── الملاحظات عبر GitHub (P4.52) ─────────

    /** حسابات GitHub التي تصلح للمزامنة والمشاركة. */
    fun gitHubAccounts(): List<HostAccount> = _state.value.accounts.filter { it.kind == WebHostKind.GITHUB && !it.signedOut }

    /** حساب الملاحظات: الذي اختاره المستخدم، وإلا أول حساب GitHub. */
    fun notesAccount(): HostAccount? = gitHubAccounts().let { all -> all.firstOrNull { it.id == _notesSync.value.accountId } ?: all.firstOrNull() }

    /** حساب آخر للملاحظات: gist آخر، فالمزامنة تُفعَّل له من جديد بعبارة المرور. */
    fun chooseNotesAccount(id: String) {
        if (id == notesAccount()?.id && _notesSync.value.accountId != null) return
        viewModelScope.launch(Dispatchers.IO) { docs.notesKey.clear() }
        _notesSync.update { it.copy(accountId = id, gistId = null, lastSync = null, lastError = null) }
    }

    private fun notesSyncWanted(): Boolean {
        val s = _notesSync.value
        return s.auto && (s.connected || s.activeShares().isNotEmpty() || s.activeLinks().isNotEmpty())
    }

    /** مستودعات هذا الجهاز بهويتها: ما لا رابط له لا يُزامَن. */
    private fun notesRepos(): List<NotesRepo> = _state.value.repos.mapNotNull { e -> e.remote?.let { NotesRepo(e.id, it.notesKey) } }

    /** هوية المستودع [repoId] في المزامنة، إن كان له رابط. */
    fun notesKeyOf(repoId: String): String? = repoEntry(repoId)?.remote?.notesKey

    /** يفعّل المزامنة بعبارة المرور: يفتح gist المزامنة في الحساب، أو ينشئه إن كان هذا أول جهاز. */
    fun connectNotes(passphrase: String) {
        val account = notesAccount() ?: return say(R.string.notes_no_account)
        viewModelScope.launch {
            _notesSyncing.value = true
            val result = withContext(Dispatchers.IO) {
                withAccount(account) { token -> NotesSync(GitHubApi(token, HostApis.endpoints(account))).connect(passphrase) }
            }
            _notesSyncing.value = false
            val c = result?.getOrElse { e -> return@launch notesFailed(e) } ?: return@launch say(R.string.notes_no_account)
            withContext(Dispatchers.IO) { docs.notesKey.save(NotesCrypto.keyText(c.key)) }
            _notesSync.update { it.copy(accountId = account.id, gistId = c.gistId, lastError = null) }
            say(if (c.created) R.string.notes_sync_created else R.string.notes_sync_joined)
            syncNotes(manual = true)
        }
    }

    /** يوقف المزامنة على هذا الجهاز: يُنسى المفتاح، ويبقى الـ gist وما فيه للأجهزة الأخرى. */
    fun disconnectNotes() {
        viewModelScope.launch(Dispatchers.IO) { docs.notesKey.clear() }
        _notesSync.update { it.copy(gistId = null, lastSync = null, lastError = null) }
        say(R.string.notes_sync_stopped)
    }

    fun setNotesAuto(on: Boolean) = _notesSync.update { it.copy(auto = on) }

    /** مزامنة واحدة: ملاحظات المستخدم بين أجهزته (إن فُعّلت)، ثم ما يشاركه، ثم روابط الآخرين. */
    fun syncNotes(manual: Boolean) {
        viewModelScope.launch {
            if (!notesSyncLock.tryLock()) return@launch
            _notesSyncing.value = true
            try {
                runNotesSync(manual)
            } finally {
                _notesSyncing.value = false
                notesSyncLock.unlock()
            }
        }
    }

    private suspend fun runNotesSync(manual: Boolean) = withContext(Dispatchers.IO) {
        val s = _notesSync.value
        val account = notesAccount()
        var failure: Throwable? = null
        var received = 0
        if (s.connected && account != null && account.id == s.accountId) {
            val key = docs.notesKey.load()?.let(NotesCrypto::keyOf)
            if (key == null) {
                // المفتاح لا يُفتح (نسخة احتياطية على جهاز آخر): تُطلب عبارة المرور من جديد
                _notesSync.update { it.copy(gistId = null) }
                message(str(R.string.notes_sync_key_lost))
                return@withContext
            }
            val snapshot = _notes.value
            withAccount(account) { token -> NotesSync(GitHubApi(token, HostApis.endpoints(account))).sync(s.gistId!!, key, notesRepos(), snapshot, s) }
                ?.onSuccess { r ->
                    _notes.update { NotesMerge.rebase(snapshot, it, r.notes) }
                    _notesSync.update { it.after(r.state) }
                    received = r.received
                }
                ?.onFailure { failure = it }
        }
        if (account != null) pushShares(account)?.let { failure = failure ?: it }
        refreshLinks(null)
        notesAtSync = _notes.value
        val f = failure
        if (f != null) {
            _notesSync.update { it.copy(lastError = notesError(f)) }
            if (manual) notesFailed(f)
        } else if (manual) {
            message(str(R.string.notes_synced, received))
        }
    }

    /** يرفع ملاحظات كل مستودع يشاركه المستخدم بهذا الحساب إن تغيّرت. */
    private fun pushShares(account: HostAccount): Throwable? {
        val repos = notesRepos()
        var failure: Throwable? = null
        for (sh in _notesSync.value.activeShares().filter { it.ownedBy(account) }) {
            val ids = repos.filter { it.key == sh.repo }.mapTo(HashSet()) { it.id }
            if (ids.isEmpty()) continue
            val bundle = NotesSharing.bundleOf(sh.repo, _notes.value.filter { it.repoId in ids }, account.login, account.name, System.currentTimeMillis())
            withAccount(account) { token -> NotesSharing(GitHubApi(token, HostApis.endpoints(account))).push(sh, bundle, _notesSync.value.sent[sh.gistId]) }
                ?.onSuccess { print ->
                    _notesSync.update { st ->
                        if (print == null) st.copy(shares = st.shares.map { if (it.gistId == sh.gistId) it.copy(removed = true, at = System.currentTimeMillis()) else it }, sent = st.sent - sh.gistId)
                        else st.copy(sent = st.sent + (sh.gistId to print))
                    }
                }
                ?.onFailure { failure = it }
        }
        return failure
    }

    /** يقرأ روابط الآخرين ([only]: رابطاً واحداً): بحساب GitHub لخادمها إن وُجد، وإلا بلا رمز. */
    private fun refreshLinks(only: String?) {
        val accounts = _state.value.accounts
        for (l in _notesSync.value.activeLinks().filter { only == null || it.gistId == only }) {
            val base = NotesLinks.apiBase(l.url, accounts) ?: continue
            val account = NotesLinks.accountFor(l.url, accounts)
            val result = account?.let { a -> withAccount(a) { token -> NotesSharing(GitHubApi(token, HostApis.endpoints(a))).read(l) } }
                ?: runCatching { NotesSharing(GitHubApi("", GitHubEndpoints(apiBase = base))).read(l) }
            val now = System.currentTimeMillis()
            _sharedNotes.update { list ->
                val old = list.firstOrNull { it.gistId == l.gistId }
                val next = result.fold(
                    { b -> SharedNotes(l.gistId, b, now, null) },
                    { e -> SharedNotes(l.gistId, old?.bundle, old?.fetchedAt, linkError(e)) },
                )
                list.filterNot { it.gistId == l.gistId } + next
            }
        }
    }

    /** يضيف رابط ملاحظات غيره (نصاً لصقه المستخدم) ويقرؤه. false إن لم يكن رابط ملاحظات. */
    fun addNotesLink(text: String): Boolean {
        val link = NotesLinks.parse(text, System.currentTimeMillis())
        if (link == null || NotesLinks.apiBase(link.url, _state.value.accounts) == null) {
            say(R.string.notes_link_bad)
            return false
        }
        if (_notesSync.value.activeShares().any { it.gistId == link.gistId }) {
            say(R.string.notes_link_own)
            return false
        }
        _notesSync.update { s -> s.copy(links = s.links.filterNot { it.gistId == link.gistId } + link) }
        viewModelScope.launch(Dispatchers.IO) {
            refreshLinks(link.gistId)
            val got = _sharedNotes.value.firstOrNull { it.gistId == link.gistId }
            val b = got?.bundle
            message(
                if (b != null) str(R.string.notes_link_added, b.notes.size, b.authorName ?: b.author ?: "?")
                else got?.error ?: str(R.string.notes_link_gone),
            )
        }
        return true
    }

    /** يُخفي ملاحظات رابط أو يُظهرها، في أجهزته كلها. */
    fun setLinkHidden(gistId: String, hidden: Boolean) = _notesSync.update { s ->
        s.copy(links = s.links.map { if (it.gistId == gistId) it.copy(hidden = hidden, at = System.currentTimeMillis()) else it })
    }

    fun removeLink(gistId: String) {
        _notesSync.update { s -> s.copy(links = s.links.map { if (it.gistId == gistId) it.copy(removed = true, at = System.currentTimeMillis()) else it }) }
        _sharedNotes.update { list -> list.filterNot { it.gistId == gistId } }
    }

    /** ملاحظات الآخرين الظاهرة في ملف [path] من المستودع [repoId]: للقراءة فقط. */
    fun sharedNotesFor(repoId: String, path: String, shared: List<SharedNotes>, sync: NotesSyncState, own: List<Note>): List<Note> {
        val key = notesKeyOf(repoId) ?: return emptyList()
        return SharedNotesView.forRepo(shared, sync.links, repoId, key, own.mapTo(HashSet()) { it.id }).filter { it.path == path }
    }

    /**
     * يشارك ملاحظات المستودع [repoId] مع غيره: gist سرّي مشفَّر، ورابطه (بمفتاحه) يُنسخ ليُرسَل لمن يريد.
     * مشاركة قائمة: يُنسخ رابطها.
     */
    fun shareRepoNotes(repoId: String) {
        val key = notesKeyOf(repoId) ?: return say(R.string.notes_share_no_remote)
        _notesSync.value.shareOf(key)?.let { return copyNotesLink(it.link) }
        val account = notesAccount() ?: return say(R.string.notes_no_account)
        viewModelScope.launch {
            _notesSyncing.value = true
            val ids = notesRepos().filter { it.key == key }.mapTo(HashSet()) { it.id }
            val bundle = NotesSharing.bundleOf(key, _notes.value.filter { it.repoId in ids }, account.login, account.name, System.currentTimeMillis())
            val result = withContext(Dispatchers.IO) {
                withAccount(account) { token -> NotesSharing(GitHubApi(token, HostApis.endpoints(account))).share(bundle, account.apiBase) }
            }
            _notesSyncing.value = false
            val share = result?.getOrElse { e -> return@launch notesFailed(e) } ?: return@launch say(R.string.notes_no_account)
            _notesSync.update { it.copy(shares = it.shares.filterNot { s -> s.gistId == share.gistId } + share, sent = it.sent + (share.gistId to NotesSharing.fingerprint(bundle))) }
            copyNotesLink(share.link)
            if (_notesSync.value.connected) syncNotes(manual = false)
        }
    }

    private fun copyNotesLink(link: String) {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("notes", link))
        say(R.string.notes_share_copied)
    }

    /** يوقف مشاركة: يُحذف الـ gist فيبطل الرابط عند كل من أخذه. */
    fun stopSharing(gistId: String) {
        val share = _notesSync.value.shares.firstOrNull { it.gistId == gistId } ?: return
        val account = gitHubAccounts().firstOrNull { share.ownedBy(it) } ?: notesAccount() ?: return say(R.string.notes_no_account)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                withAccount(account) { token -> NotesSharing(GitHubApi(token, HostApis.endpoints(account))).stop(share) }
            }
            result?.exceptionOrNull()?.let { return@launch notesFailed(it) }
            _notesSync.update { s ->
                s.copy(shares = s.shares.map { if (it.gistId == gistId) it.copy(removed = true, at = System.currentTimeMillis()) else it }, sent = s.sent - gistId)
            }
            say(R.string.notes_share_stopped)
            if (_notesSync.value.connected) syncNotes(manual = false)
        }
    }

    /** وصف قصير لفشل المزامنة أو المشاركة، يُحفظ في الحال ويُعرض. */
    private fun notesError(e: Throwable): String = when {
        e is NotesCryptoException && e.wrongKey -> str(R.string.notes_wrong_passphrase)
        e is NotesCryptoException -> str(R.string.notes_broken)
        e is GitHubException && (e.kind == GitHubErrorKind.FORBIDDEN || e.kind == GitHubErrorKind.NOT_FOUND) -> str(R.string.notes_no_gists)
        e is GitHubException && e.kind == GitHubErrorKind.NETWORK -> str(R.string.notes_offline)
        else -> str(R.string.notes_failed, e.message ?: e.javaClass.simpleName)
    }

    private fun notesFailed(e: Throwable) = message(notesError(e))

    private fun linkError(e: Throwable): String = when {
        e is NotesCryptoException -> str(R.string.notes_link_wrong_key)
        e is GitHubException && e.kind == GitHubErrorKind.NOT_FOUND -> str(R.string.notes_link_gone)
        e is GitHubException && e.kind == GitHubErrorKind.NETWORK -> str(R.string.notes_offline)
        else -> str(R.string.notes_failed, e.message ?: e.javaClass.simpleName)
    }

    // ───────── إرسال التعليقات إلى GitHub ─────────

    /** الإرسال لمستودعات GitHub وحدها (وللخادم الوهمي في نسخة debug). */
    fun canSend(repoId: String): Boolean {
        val entry = repoEntry(repoId) ?: return false
        return entry.remote != null && GitCredentials.forUrl(entry.url, "-", endpoints) != null
    }

    private fun updateComment(id: String, f: (Comment) -> Comment) {
        _comments.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    /**
     * يضع التعليقات في طابور الإرسال ويبدأ به. [asIssue] يرسلها Issue مهما كان موضعها،
     * و null يُبقي لكل تعليق ما اختير له من قبل (لزر «إرسال الكل»).
     * ما لا يُرسَل الآن لانقطاع الاتصال يبقى في الطابور ويخرج عند عودته.
     */
    fun sendComments(ids: List<String>, asIssue: Boolean? = false) {
        // تعليقات مستودع بلا حساب على GitHub لا تُرسَل بحساب غيره: يُطلب اختيار حسابه
        val orphan = _comments.value.firstOrNull { it.id in ids && canSend(it.repoId) && !hasGitHubAccount(it.repoId) }
        if (orphan != null) {
            message(str(R.string.send_sign_in, repoEntry(orphan.repoId)?.name.orEmpty()), str(R.string.repo_account)) { chooseAccountFor.value = orphan.repoId }
            return
        }
        _comments.update { list -> CommentQueue.enqueue(list, ids, asIssue, ::canSend) }
        flushQueue()
    }

    private fun flushQueue() {
        viewModelScope.launch {
            if (!sendLock.tryLock()) return@launch
            try {
                sendQueued()
            } finally {
                sendLock.unlock()
            }
        }
    }

    private suspend fun sendQueued() {
        // الطابور نفسه في النواة، يستعمله سطح المكتب أيضاً
        val out = withContext(Dispatchers.IO) {
            CommentQueue(
                comments = { _comments.value },
                update = ::updateComment,
                remoteOf = { id -> repoEntry(id)?.takeIf { canSend(it.id) }?.remote },
                sending = { ids, on -> _sending.update { if (on) it + ids else it - ids.toSet() } },
                github = object : GitHubCalls {
                    override fun <T> call(repoId: String, block: (GitHubApi) -> T): Result<T>? = withGitHub(repoEntry(repoId), block)
                },
            ).run()
        }
        val sentCount = out.sent
        val grouped = out.grouped
        val groupedPull = out.groupedPull
        val refused = out.refused
        val stopped = out.stopped
        val waiting = out.waiting
        val showAll: () -> Unit = { if (activeTab?.location != Location.Comments) navigate(Location.Comments) }
        val one = out.last
        when {
            sentCount == 1 && one != null -> message(str(R.string.comments_sent_one, sentLabel(one)), str(R.string.open)) { openUrl(one.url) }
            grouped > 1 && grouped == sentCount -> message(str(R.string.comments_sent_review, grouped, groupedPull ?: 0), str(R.string.show), showAll)
            sentCount > 1 -> message(str(R.string.comments_sent_many, sentCount), str(R.string.show), showAll)
        }
        if (refused > 0) message(str(R.string.comments_refused, refused), str(R.string.show), showAll)
        when (stopped) {
            GitHubErrorKind.NETWORK -> message(str(R.string.comments_wait_network, waiting), str(R.string.show), showAll)
            GitHubErrorKind.RATE_LIMITED, GitHubErrorKind.SERVER -> message(str(R.string.comments_wait_github, waiting), str(R.string.show), showAll)
            GitHubErrorKind.UNAUTHORIZED -> gitHubAccountOf(repoEntry(out.stoppedRepo))?.let(::signedOutBySite)
            else -> Unit
        }
    }

    // ───────── التعليقات الموجودة على GitHub ─────────

    private fun replaceRemote(repoId: String, drop: (RemoteComment) -> Boolean, add: List<RemoteComment>) {
        _remote.update { all -> all + (repoId to (all[repoId].orEmpty().filterNot(drop) + add)) }
    }

    /**
     * يقرأ من GitHub تعليقات المراجعة على الـ Pull Request المفتوح لفرع المستودع ومحادثته العامة، وتعليقات الـ commits،
     * والـ Issues التي ربطت سطراً في ملف. يُستدعى بعد كل تحديث للمستودع وبعد تسجيل الدخول.
     */
    private fun readComments(repoId: String) {
        val entry = repoEntry(repoId) ?: return
        val remote = entry.remote?.takeIf { canSend(repoId) } ?: return
        val account = gitHubAccountOf(entry) ?: return
        val login = account.login
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { withGitHub(entry) { api -> CommentRead.read(api, remote, entry.branch) } } ?: return@launch
            result.onSuccess { read ->
                // بُدّل الفرع أثناء القراءة: ما وصل يخص الفرع السابق
                if (repoEntry(repoId)?.branch != entry.branch) return@onSuccess
                val before = _remote.value[repoId].orEmpty()
                _remote.update { all -> all + (repoId to read.merge(all[repoId].orEmpty())) }
                read.commits.onSuccess { list ->
                    commitsRead.removeAll { it.startsWith("$repoId ") }
                    list.forEach { commitsRead.add("$repoId ${it.anchor.commit}") }
                }
                val commitList = read.commits.getOrNull()
                val issueList = read.issues.getOrNull()
                _readSummary.update {
                    it + (
                        repoId to ReadSummary(
                            entry.branch, read.review.pull, read.review.comments.size, commitList?.size, System.currentTimeMillis(),
                            conversation = read.review.conversation?.size, issues = issueList?.count { c -> c.replyTo == null },
                        )
                        )
                }
                val fresh = read.fresh(before, login)
                if (fresh > 0) {
                    message(str(R.string.comments_new_on_github, entry.name, fresh), str(R.string.show)) {
                        if (activeTab?.location != Location.Comments) navigate(Location.Comments)
                    }
                }
                read.commits.exceptionOrNull()?.let { reportCommentsReadFailure(account, it) }
                read.issues.exceptionOrNull()?.let { reportCommentsReadFailure(account, it) }
            }.onFailure { reportCommentsReadFailure(account, it) }
        }
    }

    private fun reportCommentsReadFailure(account: HostAccount, e: Throwable) {
        val github = e as? GitHubException
        when {
            github?.kind == GitHubErrorKind.UNAUTHORIZED -> signedOutBySite(account)
            // صلاحية ناقصة: يُقال مرة مع التحديث. انقطاع الاتصال لا يُذكر: المحفوظ يبقى معروضاً
            github?.kind == GitHubErrorKind.FORBIDDEN && github.requiredPermission != null ->
                message(str(R.string.comments_read_permission, github.requiredPermission.orEmpty()), str(R.string.github_account)) { openSettings(SettingsTab.ACCOUNT) }
        }
    }

    /** تعليقات commit معروض. بصمت: القراءة بلا اتصال لا تُقاطَع برسائل. */
    fun readCommitComments(repoId: String, sha: String) {
        val entry = repoEntry(repoId) ?: return
        val remote = entry.remote?.takeIf { canSend(repoId) } ?: return
        if (gitHubAccountOf(entry) == null) return
        val key = "$repoId $sha"
        if (!commitsRead.add(key)) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                withGitHub(entry) { CommentFetcher(it, remote).commit(sha) }
            }
            val list = result?.getOrNull()
            if (list == null) commitsRead.remove(key)
            else replaceRemote(repoId, { it.target == CommentTarget.COMMIT && it.anchor.commit == sha }, list)
        }
    }

    /** أين تُرسم نقاشات GitHub لملف على النسخة المعروضة منه. */
    suspend fun placeRemote(repoId: String, path: String, commit: String): List<RemoteMark> {
        val threads = RemoteThread.of(_remote.value[repoId].orEmpty().filter { it.path == path })
        if (threads.isEmpty()) return emptyList()
        return withContext(Dispatchers.IO) {
            val git = repos.get(repoId) ?: return@withContext emptyList()
            RemotePlacement.place(threads, commit) { c -> git.readFile(c, path)?.toString(Charsets.UTF_8) }
        }
    }

    /** يفتح الملف عند سطور نقاش: على الفرع الحالي إن بقيت كما هي، وإلا على نسخته، وإلا على GitHub. */
    fun openThread(repoId: String, thread: RemoteThread) {
        val entry = repoEntry(repoId) ?: return
        val root = thread.root
        // تعليق على الـ commit كله أو في محادثة Pull Request بلا رابط سطر: لا ملف يُفتح، فيُفتح على GitHub
        if (!root.onFile) return openUrl(root.url)
        viewModelScope.launch {
            val target = withContext(Dispatchers.IO) {
                val git = repos.get(entry.id) ?: return@withContext null
                val read = { c: String -> git.readFile(c, root.path)?.toString(Charsets.UTF_8) }
                val tip = runCatching { git.resolveCommit(entry.branch)?.name }.getOrNull()
                val onBranch = tip?.let { RemotePlacement.place(listOf(thread), it, read).firstOrNull()?.range }
                if (onBranch != null) return@withContext Location.File(entry.id, root.path, null, line = onBranch.line, lineEnd = onBranch.lineEnd)
                root.anchors.firstOrNull { a -> runCatching { read(a.commit) }.getOrNull() != null }
                    ?.let { Location.File(entry.id, root.path, it.commit, line = it.line, lineEnd = it.lineEnd) }
            }
            if (target != null) navigate(target) else openUrl(root.url)
        }
    }

    /** «تعليق مراجعة على Pull Request #7» وما شابه. */
    fun sentLabel(sent: Sent): String = when (sent.target) {
        CommentTarget.REVIEW -> str(R.string.comment_sent_review, sent.number ?: 0)
        CommentTarget.COMMIT -> str(R.string.comment_sent_commit)
        CommentTarget.ISSUE -> str(R.string.comment_sent_issue, sent.number ?: 0)
    }

    /** أين تُرسم تعليقات (كلها على الملف نفسه) على النسخة المعروضة منه؛ ما تغيّرت سطوره لا يعود هنا. */
    suspend fun placeComments(repoId: String, path: String, commit: String, comments: List<Comment>): List<CommentMark> {
        if (comments.isEmpty()) return emptyList()
        return withContext(Dispatchers.IO) {
            val git = repos.get(repoId) ?: return@withContext emptyList()
            CommentPlacement.place(comments, commit) { c -> git.readFile(c, path)?.toString(Charsets.UTF_8) }
        }
    }

    /**
     * السطور التي اختارها المستخدم في العارض كما ستُحفظ: بلا أسطر فارغة في طرفيها، مع نصها.
     * null إن لم يكن فيها نص.
     */
    suspend fun quoteLines(repoId: String, path: String, commit: String, range: LineRange): Pair<LineRange, String>? =
        withContext(Dispatchers.IO) {
            val text = runCatching { repos.get(repoId)?.readFile(commit, path)?.toString(Charsets.UTF_8) }.getOrNull()
                ?: return@withContext null
            val trimmed = CommentLines.trim(text, range) ?: return@withContext null
            CommentLines.source(text, trimmed)?.let { trimmed to it }
        }

    /** يفتح الملف عند سطور تعليق: على الفرع الحالي إن بقيت السطور كما هي، وإلا على النسخة التي كُتب عليها. */
    fun openComment(comment: Comment) {
        val entry = repoEntry(comment.repoId) ?: return
        viewModelScope.launch {
            val onBranch = withContext(Dispatchers.IO) {
                val git = repos.get(entry.id) ?: return@withContext null
                val tip = runCatching { git.resolveCommit(entry.branch)?.name }.getOrNull() ?: return@withContext null
                CommentPlacement.place(listOf(comment), tip) { c -> git.readFile(c, comment.path)?.toString(Charsets.UTF_8) }.firstOrNull()?.range
            }
            navigate(
                if (onBranch != null) Location.File(entry.id, comment.path, null, line = onBranch.line, lineEnd = onBranch.lineEnd)
                else Location.File(entry.id, comment.path, comment.commit, line = comment.line, lineEnd = comment.lineEnd),
            )
        }
    }

    // ───────── القراءة والإعدادات ─────────

    fun markRead(repoId: String, path: String, commit: String, blob: String) {
        _state.update { FileHistory.markRead(it, repoId, path, commit, blob, System.currentTimeMillis()) }
    }

    fun setDirection(repoId: String, path: String, dir: TextDirection) {
        val key = AppState.fileKey(repoId, path)
        _state.update {
            it.copy(directions = if (dir == it.settings.defaultDirection) it.directions - key else it.directions + (key to dir))
        }
    }

    /** الأزرار العائمة فوق العارض سُحبت إلى [spot] (P4.35)؛ تبقى فيه لكل ملف بعده. */
    fun moveViewerButtons(spot: ButtonsSpot) {
        _state.update { it.copy(viewerButtons = spot.clamped()) }
    }

    fun updateSettings(f: (ViewSettings) -> ViewSettings) {
        val before = _state.value.settings.background
        _state.update { it.copy(settings = f(it.settings)) }
        val after = _state.value.settings.background
        if (after != before) UpdateSchedule.apply(getApplication(), after)
    }

    /** من الإشعار: تغييرات مستودع واحد، أو الصفحة الرئيسية إن كانت لأكثر من مستودع. */
    fun openFromNotification(repoId: String?) {
        val entry = repoEntry(repoId)
        val record = entry?.lastUpdate
        val target = if (entry != null && record != null) Location.Changes(entry.id, record.fromRev, record.toRev, entry.name) else Location.Home
        val at = activeTab?.location
        if (at != target) navigate(target, newTab = at != Location.Home && target != Location.Home)
    }

    /** يحفظ عروض أعمدة جدول غيّرها المستخدم في الملف المعروض في التبويب. */
    fun setTableWidths(tabId: String, path: String, key: String, widths: List<Float?>) {
        _state.update { s ->
            val repoId = s.workspace.tabs.firstOrNull { it.id == tabId }?.location?.repoId ?: return@update s
            if (path.isEmpty()) return@update s
            TableWidths.set(s, repoId, path, key, widths, System.currentTimeMillis())
        }
    }

    /**
     * ينسخ نصاً (مساراً) إلى الحافظة. أندرويد 13 فما فوق يعرض تأكيده بنفسه، وما قبله لا يعرض شيئاً فتُظهر الرسالة ما نُسخ.
     */
    fun copyToClipboard(text: String) {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("path", text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) message(str(R.string.path_copied_value, text))
    }

    /** اختيار ترتيب المستودعات: اختيار الترتيب القائم يعكس اتجاهه، واختيار غيره يبدأ باتجاهه الطبيعي. */
    /** يجمع المستودعات بحسابها أو يلغي جمعها (P4.46). */
    fun toggleGroupByAccount() = updateSettings { it.copy(groupByAccount = !it.groupByAccount) }

    fun chooseRepoSort(sort: RepoSort) = updateSettings {
        if (it.repoSort == sort) it.copy(repoSortAscending = !it.repoSortAscending)
        else it.copy(repoSort = sort, repoSortAscending = RepoSorting.defaultAscending(sort))
    }

    /** للعارض: المستودع المفتوح بالمعرّف (يُستدعى من خيط الشبكة في WebView). */
    fun repoForViewer(id: String): GitRepo? = repos.get(id)

    // ───────── الملفات المحلية (خارج git) ─────────

    /** يزيد كلما أُضيف ملف محلي أو حُذف، فتعيد الشاشات قراءة ما تعرضه. */
    private val _localChanges = MutableStateFlow(0)
    val localChanges: StateFlow<Int> = _localChanges

    /**
     * ما يطلبه العارض لملف محلي (`~local`): الملف المحلي، وإلا الملف نفسه في git على رأس الفرع، فيرى
     * المستند المحلي صور المستودع وملفاته. يُستدعى خارج الخيط الرئيسي.
     */
    fun readLocal(repoId: String, path: String, version: Int? = null): ByteArray? {
        // نسخة سابقة من ملف محلي (P4.50): هي وحدها، لا ملف git باسمها
        if (version != null) return repos.local(repoId)?.read(path, version)
        repos.local(repoId)?.read(path)?.let { return it }
        val entry = repoEntry(repoId) ?: return null
        return runCatching { repos.get(repoId)?.readFile(entry.branch, path) }.getOrNull()
    }

    /**
     * ينسخ ملفات اختارها المستخدم من جهازه إلى [dir] في المستودع، خارج git. ملف باسم ملف محلي موجود يصير
     * نسخته الجديدة وتُحفظ التي قبله (P4.50)؛ واسم يأخذه مجلد أو ملف في git يُعطى رقماً، فلا يُكتب فوق شيء
     * ولا يُخفى ملف من git.
     */
    fun addLocalFiles(repoId: String, dir: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val entry = repoEntry(repoId) ?: return
        val files = repos.local(repoId) ?: return
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            val (added, failed) = withContext(Dispatchers.IO) {
                val git = repos.get(repoId)
                val taken = { p: String ->
                    files.isFile(p) || files.isDir(p) ||
                        (git != null && runCatching { git.pathType(entry.branch, p) != PathType.NONE }.getOrDefault(false))
                }
                val added = ArrayList<String>()
                val failed = ArrayList<String>()
                for (uri in uris) {
                    val raw = displayName(uri) ?: uri.lastPathSegment.orEmpty()
                    val name = LocalFiles.cleanName(raw)
                    if (name == null) {
                        failed += raw
                        continue
                    }
                    val same = LocalFiles.join(dir, name)
                    if (files.isFile(same)) {
                        val ok = runCatching {
                            resolver.openInputStream(uri)?.use { files.addVersion(same, it) } ?: error("no stream")
                        }.isSuccess
                        if (ok) added += same else failed += name
                        continue
                    }
                    val path = LocalFiles.freePath(dir, name, taken)
                    val ok = runCatching {
                        resolver.openInputStream(uri)?.use { files.add(path, it) } ?: error("no stream")
                    }.isSuccess
                    if (ok) added += path else failed += name
                }
                added to failed
            }
            _localChanges.update { it + 1 }
            when {
                failed.isNotEmpty() -> message(str(R.string.local_add_failed, failed.joinToString("، ")))
                added.size == 1 -> navigate(Location.File(repoId, added.single(), local = true))
                else -> message(str(R.string.local_added, added.size))
            }
            // تُحفظ على الجهاز أولاً، ثم يُختار أن تبقى عليه وحده أو تذهب إلى GitHub بطلب سحب أو commit (P4.55)
            if (added.isNotEmpty() && canUpload(repoId)) _uploadAsk.value = UploadAsk(repoId, added, added = true)
        }
    }

    /** النسخ السابقة من ملف محلي (P4.50)، الأقدم أولاً. */
    fun localVersions(repoId: String, path: String): List<LocalVersion> = repos.local(repoId)?.versions(path).orEmpty()

    /** يكتب [uri] نسخةً جديدة من الملف المحلي [path] ويعرضها، وتبقى التي قبله نسخةً سابقة (P4.50). */
    fun addLocalVersion(repoId: String, path: String, uri: Uri) {
        val files = repos.local(repoId) ?: return
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            val before = withContext(Dispatchers.IO) { files.current(path) }
            val n = withContext(Dispatchers.IO) {
                runCatching { resolver.openInputStream(uri)?.use { files.addVersion(path, it) } }.getOrNull()
            }
            _localChanges.update { it + 1 }
            message(
                when (n) {
                    null -> str(R.string.local_add_failed, path.substringAfterLast('/'))
                    before -> str(R.string.local_version_same)
                    else -> str(R.string.local_version_added, n)
                },
            )
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    /** يحذف ملفاً محلياً من الجهاز؛ والتبويب المفتوح عليه يعود خطوة. */
    fun deleteLocalFile(repoId: String, path: String) {
        val files = repos.local(repoId) ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { files.delete(path) }
            _localChanges.update { it + 1 }
            if (!ok) return@launch
            message(str(R.string.local_deleted, path.substringAfterLast('/')))
            val at = activeTab?.location
            if (at is Location.File && at.local && at.repoId == repoId && at.path == path && !back()) {
                replace(if (OpenedFiles.isOpened(repoId)) Location.Home else Location.Dir(repoId))
            }
        }
    }

    // ───── إضافة الملفات إلى المستودع على GitHub (P4.55) ─────

    /**
     * طلب إرسال ملفات محلية من المستودع [repoId] إلى GitHub: تفتح له نافذة الإرسال أينما كان المستخدم. [paths] ما
     * يُختار أولاً، و[added] أنها أُضيفت للتو (فخيارها الأول أن تبقى على الجهاز وحده).
     */
    data class UploadAsk(val repoId: String, val paths: List<String>, val added: Boolean = false)

    private val _uploadAsk = MutableStateFlow<UploadAsk?>(null)
    val uploadAsk: StateFlow<UploadAsk?> = _uploadAsk

    /** المستودعات التي تُرسل منها ملفات الآن: لا يُرسل منها غيرها حتى تنتهي. */
    private val _uploading = MutableStateFlow<Set<String>>(emptySet())
    val uploading: StateFlow<Set<String>> = _uploading

    /** المستودع على GitHub وله حساب GitHub: تُرسل إليه ملفاته المحلية. */
    fun canUpload(repoId: String): Boolean = repoEntry(repoId)?.remote != null && canSend(repoId) && hasGitHubAccount(repoId)

    fun askUpload(repoId: String, paths: List<String>, added: Boolean = false) {
        if (!canUpload(repoId)) {
            message(str(R.string.upload_needs_account), str(R.string.repo_account)) { chooseAccountFor.value = repoId }
            return
        }
        _uploadAsk.value = UploadAsk(repoId, paths, added)
    }

    fun dismissUpload() {
        _uploadAsk.value = null
    }

    /** كل الملفات المحلية في [repoId] بمساراتها. */
    fun localPaths(repoId: String): List<String> = repos.local(repoId)?.all().orEmpty()

    /** ما كان من [paths] في فرع المستودع: رسالته «Update» لا «Add». */
    suspend fun inBranch(repoId: String, paths: List<String>): Set<String> = withContext(Dispatchers.IO) {
        val entry = repoEntry(repoId) ?: return@withContext emptySet()
        val git = repos.get(repoId) ?: return@withContext emptySet()
        paths.filterTo(HashSet()) { runCatching { git.blobId(entry.branch, it) != null }.getOrDefault(false) }
    }

    /** ما يسمح به GitHub لحساب المستودع: Pull Request، وcommit مباشر على فرعه. يتصل بالموقع. */
    suspend fun uploadOptions(repoId: String): Result<UploadOptions> = withContext(Dispatchers.IO) {
        val entry = repoEntry(repoId)
        val remote = entry?.remote ?: return@withContext Result.failure(IllegalStateException("not on GitHub"))
        withGitHub(entry) { api -> RepoUpload(api).options(remote, entry.branch) }
            ?: Result.failure(IllegalStateException("no GitHub account"))
    }

    /** سبب لا يُرسل معه شيء إلى الفرع [branch]، يُعرض في النافذة أو في رسالة. */
    fun uploadProblem(e: Throwable, branch: String): String {
        val github = e as? GitHubException
        return when {
            e is UploadException -> when (e.problem) {
                UploadProblem.BAD_FILES -> str(R.string.upload_bad_files)
                UploadProblem.NOTHING_CHANGED -> str(R.string.upload_nothing_changed, branch)
                UploadProblem.CHANGED_ON_SITE -> str(R.string.upload_changed_on_site, e.paths.joinToString("، ") { it.substringAfterLast('/') })
                UploadProblem.BRANCH_REFUSED -> str(R.string.upload_branch_refused)
                UploadProblem.FORK_REFUSED -> str(R.string.upload_fork_refused, refusal(e.cause))
                UploadProblem.FORK_NOT_WRITABLE -> str(R.string.upload_fork_not_writable, forkName(e.url))
                UploadProblem.FORK_NOT_READY -> str(R.string.upload_fork_not_ready, forkName(e.url))
                UploadProblem.NOT_TEXT -> str(R.string.upload_not_text, e.paths.joinToString("، ") { it.substringAfterLast('/') })
            }
            // صلاحية أخرى غير Contents (فتح طلب السحب): تُسمّى كما طلبها GitHub
            github?.kind == GitHubErrorKind.FORBIDDEN && github.requiredPermission?.contains("contents") == false ->
                str(R.string.upload_no_permission_named, github.requiredPermission.orEmpty())
            github?.kind == GitHubErrorKind.FORBIDDEN -> str(R.string.upload_no_permission)
            // بلا حق الكتابة يجيب GitHub «غير موجود» لا «ممنوع»
            github?.kind == GitHubErrorKind.NOT_FOUND -> str(R.string.upload_no_access)
            github?.kind == GitHubErrorKind.NETWORK -> str(R.string.error_network)
            github?.kind == GitHubErrorKind.RATE_LIMITED -> str(R.string.error_rate_limited)
            else -> str(R.string.error_generic, e.message ?: e.javaClass.simpleName)
        }
    }

    /** ما طلبه GitHub حين رفض (الصلاحية إن سمّاها)، أو رسالته. */
    private fun refusal(e: Throwable?): String = (e as? GitHubException)?.requiredPermission ?: e?.message ?: "?"

    /** «owner/name» من صفحة مستودع على GitHub. */
    private fun forkName(url: String?): String = url?.trimEnd('/')?.split('/')?.takeLast(2)?.joinToString("/").orEmpty()

    /**
     * يرسل الملفات المحلية [paths] إلى فرع المستودع بـ [mode] في commit واحد رسالته [text]. بعد الـ commit المباشر يُحدَّث
     * المستودع، وإن طُلب [removeAfter] تُحذف من الجهاز النسخ التي صار في الفرع مثلها تماماً. بعد Pull Request تبقى.
     */
    fun sendLocalFiles(repoId: String, paths: List<String>, mode: UploadMode, text: String, removeAfter: Boolean) {
        val entry = repoEntry(repoId) ?: return
        val remote = entry.remote ?: return
        val local = repos.local(repoId) ?: return
        if (paths.isEmpty() || repoId in _uploading.value) return
        _uploadAsk.value = null
        _uploading.update { it + repoId }
        message(str(R.string.upload_sending, paths.size))
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val prepared = LocalUpload.prepare(local, repos.get(repoId), entry.branch, paths)
                val message = text.ifBlank { UploadNames.message(prepared.files.map { it.path }, prepared.existing) }
                withGitHub(entry) { api ->
                    RepoUpload(api).send(remote, entry.branch, prepared.files, mode, message, seenHead = prepared.seenHead, seen = prepared.seen)
                } ?: Result.failure(IllegalStateException("no GitHub account"))
            }
            _uploading.update { it - repoId }
            result.onFailure { e ->
                val account = gitHubAccountOf(entry)
                when {
                    (e as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED && account != null -> signedOutBySite(account)
                    (e as? GitHubException)?.kind == GitHubErrorKind.FORBIDDEN ->
                        message(uploadProblem(e, entry.branch), str(R.string.github_account)) { openSettings(SettingsTab.ACCOUNT) }
                    // تغيّر الفرع على الموقع: التحديث يُري ما تغيّر قبل المحاولة مرة أخرى
                    (e as? UploadException)?.problem.let { it == UploadProblem.CHANGED_ON_SITE || it == UploadProblem.BRANCH_REFUSED } ->
                        message(uploadProblem(e, entry.branch), str(R.string.gh_refresh)) { fetch(repoId) }
                    // لا نسخة متفرعة ولم ينشئها GitHub: تُنشأ من صفحته، ثم يُعاد الإرسال
                    e is UploadException && e.problem == UploadProblem.FORK_REFUSED && e.url != null -> {
                        val page = e.url!!
                        message(uploadProblem(e, entry.branch), str(R.string.upload_fork_on_github)) { openUrl(page) }
                    }
                    e is UploadException && e.problem == UploadProblem.FORK_NOT_WRITABLE ->
                        message(uploadProblem(e, entry.branch), str(R.string.github_account)) { openSettings(SettingsTab.ACCOUNT) }
                    else -> message(uploadProblem(e, entry.branch))
                }
            }.onSuccess { done ->
                val pull = done.pull
                val fork = done.fork?.let { "${it.owner}/${it.name}" }
                if (pull != null) {
                    val text = when {
                        fork == null -> str(R.string.upload_pull_opened, pull.number ?: 0, entry.name)
                        done.forkCreated -> str(R.string.upload_fork_created_pull, fork, pull.number ?: 0, entry.name)
                        else -> str(R.string.upload_fork_pull_opened, pull.number ?: 0, entry.name, fork)
                    }
                    message(text, str(R.string.open)) { openUrl(pull.url) }
                    return@onSuccess
                }
                // الفرع في النسخة، ولم يفتح GitHub طلب السحب لهذا الدخول: يُفتح من صفحة المقارنة
                val compare = done.compareUrl
                if (fork != null && compare != null) {
                    message(str(R.string.upload_fork_pull_refused, done.branch, fork, refusal(done.pullRefused)), str(R.string.open)) { openUrl(compare) }
                    return@onSuccess
                }
                message(str(R.string.upload_committed, done.branch, done.commit.take(7)))
                // ما أُرسل يصل بالتحديث، ثم تُحذف نسخه المحلية إن طُلب
                fetchAndWait(repoId)
                if (removeAfter) {
                    val git = repos.get(repoId) ?: return@onSuccess
                    val removed = withContext(Dispatchers.IO) { LocalUpload.removeSent(local, git, entry.branch, paths) }
                    _localChanges.update { it + 1 }
                    if (removed.size < paths.size) message(str(R.string.upload_kept_local, paths.size - removed.size))
                    closeRemovedLocal(repoId, removed)
                }
            }
        }
    }

    // ───── إرسال الملفات المحلية إلى gist خارج المستودع (P4.56) ─────

    /** الـ gist الذي أُرسلت إليه ملفات [repoId] من قبل، أو null. */
    fun gistTarget(repoId: String): GistTarget? = GistTargets.of(_gistTargets.value, repoId)

    /** الوصف المقترح لـ gist [repoId]: وصفه السابق، أو «Local files of owner/name». */
    fun gistDescription(repoId: String): String {
        val entry = repoEntry(repoId)
        val name = entry?.remote?.takeIf { it.isGitHub }?.let { "${it.owner}/${it.name}" } ?: entry?.name.orEmpty()
        return gistTarget(repoId)?.description?.takeIf { it.isNotBlank() } ?: GistNames.description(name)
    }

    /** ما لا يُرسل من [paths] إلى gist، وسببه. */
    suspend fun gistUnfit(repoId: String, paths: List<String>): Map<String, GistUnfit> = withContext(Dispatchers.IO) {
        val local = repos.local(repoId) ?: return@withContext emptyMap()
        GistNames.unfitLocal(local, paths)
    }

    /**
     * يرسل الملفات المحلية [paths] إلى gist المستودع: ينشئه أول مرة (عاماً إن طُلب [public])، ويحدّثه بعدها. الملفات
     * تبقى على الجهاز كما هي.
     */
    fun sendToGist(repoId: String, paths: List<String>, description: String, public: Boolean) {
        val entry = repoEntry(repoId) ?: return
        val local = repos.local(repoId) ?: return
        if (paths.isEmpty() || repoId in _uploading.value) return
        _uploadAsk.value = null
        _uploading.update { it + repoId }
        message(str(R.string.upload_sending, paths.size))
        viewModelScope.launch {
            val target = gistTarget(repoId)
            val about = description.ifBlank { gistDescription(repoId) }
            val result = withContext(Dispatchers.IO) {
                val files = paths.distinct().mapNotNull { p -> local.read(p)?.let { UploadFile(p, it) } }
                withGitHub(entry) { api -> GistUpload(api).send(repoId, target, about, files, public) }
                    ?: Result.failure(IllegalStateException("no GitHub account"))
            }
            _uploading.update { it - repoId }
            result.onFailure { e ->
                val account = gitHubAccountOf(entry)
                when {
                    (e as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED && account != null -> signedOutBySite(account)
                    (e as? GitHubException)?.kind == GitHubErrorKind.FORBIDDEN ->
                        message(uploadProblem(e, entry.branch), str(R.string.github_account)) { openSettings(SettingsTab.ACCOUNT) }
                    else -> message(uploadProblem(e, entry.branch))
                }
            }.onSuccess { done ->
                _gistTargets.update { GistTargets.put(it, done.target) }
                val text = if (done.replaced) str(R.string.upload_gist_replaced, done.sent.size) else str(R.string.upload_gist_sent, done.sent.size)
                message(text, str(R.string.open)) { openUrl(done.target.url) }
            }
        }
    }

    /** تحديث [id] وانتظاره حتى ينتهي (وما كان يجري فيه قبله). */
    private suspend fun fetchAndWait(id: String) {
        _operations.first { id !in it }
        fetch(id, quiet = true)
        _operations.first { id !in it }
    }

    /** تبويب على ملف محلي حُذف بعد إرساله يصير الملف نفسه في الفرع. */
    private fun closeRemovedLocal(repoId: String, removed: List<String>) {
        val at = activeTab?.location
        if (at is Location.File && at.local && at.repoId == repoId && at.path in removed) replace(Location.File(repoId, at.path))
    }

    // ───── ملفات تُفتح من خارج التطبيق (P4.51) ─────

    /**
     * ملف وصل من خارج التطبيق (فتحٌ من مدير الملفات أو من تنزيل، أو مشاركة): يُنسخ إلى الملفات المفتوحة
     * ويُعرض، في تبويب جديد إن لم يكن المعروض الصفحة الرئيسية. ملف بالاسم نفسه فُتح قبلُ يصير نسخته الجديدة.
     */
    fun openExternal(uri: Uri, mime: String?) {
        val files = repos.local(OpenedFiles.REPO) ?: return
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) { displayName(uri) } ?: uri.lastPathSegment
            val name = OpenedFiles.nameFor(raw, mime ?: resolver.getType(uri))
            val path = name?.let { n ->
                withContext(Dispatchers.IO) { runCatching { resolver.openInputStream(uri)?.use { OpenedFiles.open(files, n, it) } }.getOrNull() }
            }
            _localChanges.update { it + 1 }
            if (path == null) message(str(R.string.local_add_failed, raw.orEmpty())) else showOpened(path)
        }
    }

    /** نص شاركه تطبيق آخر بلا رابط مستودع: يُفتح ملفاً باسم يومه ووقته، فيُعرض ويُحفظ في مستودع إن شاء. */
    fun openSharedText(text: String, subject: String?) {
        val files = repos.local(OpenedFiles.REPO) ?: return
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HHmm", java.util.Locale.ROOT).format(java.util.Date())
        val name = subject?.takeIf { it.isNotBlank() }?.let { OpenedFiles.nameFor(it.take(60), "text/markdown") } ?: "shared $stamp.md"
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { runCatching { OpenedFiles.open(files, name, text.byteInputStream()) }.getOrNull() }
            _localChanges.update { it + 1 }
            if (path != null) showOpened(path)
        }
    }

    private fun showOpened(path: String) {
        val at = activeTab?.location
        navigate(OpenedFiles.location(path), newTab = at != null && at != Location.Home)
    }

    /** الملفات المفتوحة من خارج التطبيق، الأحدث أولاً؛ يُستدعى خارج الخيط الرئيسي. */
    fun openedFiles(): List<OpenedFile> = repos.local(OpenedFiles.REPO)?.let(OpenedFiles::list).orEmpty()

    /** مجلدات مستودع يُحفظ فيها ملف: مجلدات git على رأس الفرع ومجلدات ملفاته المحلية، والجذر أولاً. */
    fun repoFolders(repoId: String): List<String> {
        val entry = repoEntry(repoId) ?: return emptyList()
        val git = runCatching { repos.get(repoId)?.allFiles(entry.branch) }.getOrNull().orEmpty()
        val local = repos.local(repoId)?.all().orEmpty()
        val dirs = HashSet<String>()
        for (p in git + local) {
            var d = p.substringBeforeLast('/', "")
            while (d.isNotEmpty() && dirs.add(d)) d = d.substringBeforeLast('/', "")
        }
        return listOf("") + dirs.sorted()
    }

    /**
     * «حفظ في مستودع…»: ينسخ الملف المفتوح [path] إلى المجلد [dir] في الملفات المحلية للمستودع [repoId]
     * ويفتحه هناك. ملف محلي بالاسم نفسه يصير نسخته الجديدة (P4.50)، واسم ملف في git يُعطى رقماً.
     */
    fun saveOpenedTo(path: String, repoId: String, dir: String) {
        val files = repos.local(OpenedFiles.REPO) ?: return
        val entry = repoEntry(repoId) ?: return
        val target = repos.local(repoId) ?: return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val git = repos.get(repoId)
                val inGit = { p: String -> git != null && runCatching { git.pathType(entry.branch, p) != PathType.NONE }.getOrDefault(false) }
                runCatching { OpenedFiles.saveTo(files, path, target, dir, inGit) }.getOrNull()
            }
            _localChanges.update { it + 1 }
            if (saved == null) {
                message(str(R.string.local_add_failed, path.substringAfterLast('/')))
                return@launch
            }
            message(str(R.string.opened_saved, entry.name))
            navigate(Location.File(repoId, saved, local = true))
            // وعلى GitHub إن أراد: طلب سحب أو commit (P4.55)
            if (canUpload(repoId)) _uploadAsk.value = UploadAsk(repoId, listOf(saved), added = true)
        }
    }

    private companion object {
        const val MAX_COMMITS_READ = 20
        const val OPENED_REFRESH_MS = 5 * 60_000L
    }
}
