package io.github.ehabshweiki.repolens

import android.app.Application
import io.github.ehabshweiki.repolens.core.AccountSessions
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.CommentStore
import io.github.ehabshweiki.repolens.core.NoteStore
import io.github.ehabshweiki.repolens.core.GitHubAuth
import io.github.ehabshweiki.repolens.core.GitHubEndpoints
import io.github.ehabshweiki.repolens.core.JsonFile
import io.github.ehabshweiki.repolens.core.LegacyAccount
import io.github.ehabshweiki.repolens.core.NotesSyncState
import io.github.ehabshweiki.repolens.core.GistTarget
import io.github.ehabshweiki.repolens.core.SharedNotes
import io.github.ehabshweiki.repolens.core.RemoteCommentStore
import io.github.ehabshweiki.repolens.core.RepoStorage
import io.github.ehabshweiki.repolens.core.StateStore
import io.github.ehabshweiki.repolens.data.RepoManager
import io.github.ehabshweiki.repolens.data.TokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.util.UUID

class RepoLensApp : Application() {
    lateinit var repos: RepoManager
        private set
    lateinit var store: StateStore
        private set
    lateinit var comments: CommentStore
        private set
    lateinit var remoteComments: RemoteCommentStore
        private set
    lateinit var notes: NoteStore
        private set

    /** الملاحظات عبر GitHub (P4.52): حال المزامنة والمشاركة، وما قُرئ من روابط الآخرين. */
    lateinit var notesSync: JsonFile<NotesSyncState>
        private set
    lateinit var sharedNotes: JsonFile<List<SharedNotes>>
        private set

    /** أين أُرسلت ملفات كل مستودع المحلية إلى gist (P4.56). */
    lateinit var gistTargets: JsonFile<List<GistTarget>>
        private set

    /** مفتاح المزامنة (من عبارة المرور) مشفَّراً بمفتاح في Android Keystore، كرموز الحسابات. */
    val notesKey: TokenStore by lazy { TokenStore(File(filesDir, "notes-sync.bin"), "notes-sync-key") }

    /**
     * حالة التطبيق، واحدة في العملية: تقرؤها الواجهة ويكتب فيها التحديث في الخلفية، فلا تحفظ إحداهما
     * نسخة قديمة فوق ما كتبته الأخرى.
     */
    val state: MutableStateFlow<AppState> by lazy { MutableStateFlow(migrated(store.load())) }

    /**
     * حساب GitHub الذي حفظه 0.3.3 (رمزه في account.bin بمفتاح github-token) يصير حساباً بين الحسابات (P4.44)،
     * فيبقى الدخول بعد التحديث. الرمز القديم يُمسح بعد حفظ الحالة الجديدة.
     */
    private fun migrated(loaded: AppState): AppState {
        if (loaded.legacyAccount == null) return loaded
        val old = TokenStore(File(filesDir, "account.bin"))
        val next = LegacyAccount.migrate(
            loaded, UUID.randomUUID().toString().take(12), endpoints, old,
            { id -> TokenStore.forAccount(filesDir, id) }, System.currentTimeMillis(),
        )
        return runCatching { store.save(next); old.clear(); next }.getOrDefault(next)
    }

    /** عناوين GitHub: الحقيقية دائماً في نسخة الإصدار. */
    val endpoints: GitHubEndpoints get() = DebugHooks.endpoints(this)

    /** معرّف تطبيق GitHub لتسجيل الدخول، أو null إن لم يُهيَّأ هذا البناء له. */
    val clientId: String? get() = DebugHooks.clientId(this)

    /**
     * جلسة لكل حساب (P4.43)، واحدة في العملية: رمز كل حساب في ملف مشفَّر وحده بمفتاح وحده في Android Keystore
     * ([TokenStore.forAccount])، يُقرأ مرة ويبقى في الذاكرة، ويتجدد قبل انتهائه إن كان من تطبيق GitHub. رمز
     * التجديد لا يصلح إلا مرة، فلا تكون جلستان للحساب نفسه.
     */
    val sessions: AccountSessions by lazy {
        AccountSessions({ id -> TokenStore.forAccount(filesDir, id) }, { clientId?.let { GitHubAuth(it, endpoints) } })
    }

    override fun onCreate() {
        super.onCreate()
        repos = RepoManager(RepoStorage.reposRoot(filesDir), RepoStorage.localRoot(filesDir))
        store = StateStore(File(filesDir, "state.json"))
        comments = CommentStore(File(filesDir, "comments.json"))
        remoteComments = RemoteCommentStore(File(filesDir, "remote-comments.json"))
        notes = NoteStore(File(filesDir, "notes.json"))
        notesSync = JsonFile.syncState(File(filesDir, "notes-sync.json"))
        sharedNotes = JsonFile.shared(File(filesDir, "shared-notes.json"))
        gistTargets = JsonFile.gistTargets(File(filesDir, "gist-targets.json"))
    }
}
