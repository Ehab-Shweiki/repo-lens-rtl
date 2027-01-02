package io.github.ehabshweiki.repolens.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.DevicePoll
import io.github.ehabshweiki.repolens.core.FileChange
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.GitHubApi
import io.github.ehabshweiki.repolens.core.GitHubAuth
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.GitHubException
import io.github.ehabshweiki.repolens.core.GitHubItem
import io.github.ehabshweiki.repolens.core.GitHubLinks
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.HostApis
import io.github.ehabshweiki.repolens.core.HostSite
import io.github.ehabshweiki.repolens.core.RepoSite
import io.github.ehabshweiki.repolens.core.WebLinks
import io.github.ehabshweiki.repolens.core.ItemDocs
import io.github.ehabshweiki.repolens.core.ItemEntry
import io.github.ehabshweiki.repolens.core.ItemsProblem
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.Reachable
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.TokenSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

/**
 * GitHub على سطح المكتب (P5.3): الحساب ودخوله، ومستودعاته، والـ Issues والـ Pull Requests للمستودع
 * المختار. القرارات والطلبات من core كما في أندرويد ([GitHubApi]، [ItemDocs]، [GitHubLinks]، [ItemsProblem])؛
 * هنا حالتها للنافذة ونصوصها بالعربية.
 */
class DesktopGitHub(private val model: DesktopModel) {

    /** الحسابات على المواقع كلها (P4.43). */
    val accounts: List<HostAccount> get() = model.state.accounts

    /** هذا البناء يعرف الدخول برمز قصير (معرّف تطبيق GitHub فيه). */
    val canUseApp: Boolean get() = DesktopBuild.clientId != null

    /** صفحة GitHub التي يُختار فيها ما يصل إليه التطبيق من مستودعات. */
    val chooseReposUrl: String? get() = DesktopBuild.appSlug?.let { "${model.endpoints.loginBase}/apps/$it/installations/new" }

    fun onGitHub(entry: RepoEntry): Boolean = GitHubLinks.onGitHub(entry, model.endpoints)

    /** ما يُعرض في الشريط الجانبي لهذا المستودع: الملفات لمستودع خارج GitHub، وقائمة الـ Pull Requests إن لم تبقَ ملفات مفتوحة. */
    fun paneFor(entry: RepoEntry): Pane = when {
        // ما تغيّر في آخر تحديث، لأي مستودع، ما دامت قائمته له
        pane == Pane.UPDATE -> if (model.updateFiles?.repoId == entry.id) Pane.UPDATE else Pane.FILES
        // تعليقات المستودع تُكتب وتُعرض لأي مستودع؛ إرسالها لمستودعات GitHub وحدها
        pane == Pane.COMMENTS -> Pane.COMMENTS
        // سجلّ المستودع وملفات commit منه (P5.7)، لأي مستودع، ما داما له
        pane == Pane.LOG -> if (model.commits.log?.repoId == entry.id) Pane.LOG else Pane.FILES
        pane == Pane.COMMIT -> if (model.commits.changes?.repoId == entry.id) Pane.COMMIT else Pane.FILES
        !onGitHub(entry) -> Pane.FILES
        pane == Pane.CHANGES && pullFiles == null -> Pane.PULLS
        else -> pane
    }

    // ───── الحسابات (P4.43) ─────

    sealed interface SignIn {
        data object Idle : SignIn
        data object Checking : SignIn
        /** يكتب المستخدم [userCode] في [uri] على GitHub. */
        data class Device(val userCode: String, val uri: String) : SignIn
        data class Failed(val message: String) : SignIn
    }

    var signIn by mutableStateOf<SignIn>(SignIn.Idle)

    /** الحساب الذي تُعرض مستودعاته في نافذة الحسابات: آخر حساب أُضيف أو اختير. */
    var listAccount by mutableStateOf<String?>(null)

    /** يزيد بكل حساب أُضيف أو أُدخل له رمز جديد: به يُغلق نموذج الإضافة. */
    var added by mutableStateOf(0)
        private set

    /**
     * الدخول بتطبيق GitHub: رمز قصير يكتبه المستخدم على GitHub في متصفحه، ثم يُسأل GitHub إلى أن يأذن.
     * يُضاف حساب GitHub جديد، أو يتجدد دخول الحساب نفسه. يعمل في مجال من استدعاه: إلغاؤه (إغلاق النافذة أو
     * «إلغاء») يوقف السؤال.
     */
    suspend fun signInWithGitHub() {
        val id = DesktopBuild.clientId ?: return
        signIn = SignIn.Checking
        val auth = GitHubAuth(id, model.endpoints)
        val code = withContext(Dispatchers.IO) { runCatching { auth.start() } }.getOrElse { e ->
            signIn = SignIn.Failed(signInError(e, pasted = false))
            return
        }
        signIn = SignIn.Device(code.userCode, code.verificationUri)
        var interval = code.interval
        while (true) {
            delay(interval * 1000L)
            if (System.currentTimeMillis() >= code.expiresAt) {
                signIn = SignIn.Failed(tr("انتهت مهلة الرمز قبل الموافقة؛ «الدخول بحساب GitHub» يطلب رمزاً جديداً.", "The code expired before approval; “Sign in with GitHub” requests a new one."))
                return
            }
            val poll = withContext(Dispatchers.IO) { runCatching { auth.poll(code) } }.getOrElse { e ->
                // انقطاع عابر والمستخدم في المتصفح: يُعاد السؤال إلى أن تنتهي مهلة الرمز
                if ((e as? GitHubException)?.kind == GitHubErrorKind.NETWORK) DevicePoll.Pending
                else {
                    signIn = SignIn.Failed(signInError(e, pasted = false))
                    return
                }
            }
            when (poll) {
                DevicePoll.Pending -> Unit
                is DevicePoll.SlowDown -> interval = poll.interval
                DevicePoll.Denied -> { signIn = SignIn.Failed(tr("رُفض الطلب على GitHub.", "The request was denied on GitHub.")); return }
                DevicePoll.Expired -> { signIn = SignIn.Failed(tr("انتهت مهلة الرمز قبل الموافقة؛ «الدخول بحساب GitHub» يطلب رمزاً جديداً.", "The code expired before approval; “Sign in with GitHub” requests a new one.")); return }
                is DevicePoll.Granted -> { finish(HostSite.gitHub(model.endpoints), poll.tokens, null, viaApp = true); return }
            }
        }
    }

    /**
     * يضيف حساباً برمز ملصوق على [site] ([email]: بريد حساب Atlassian لـ Bitbucket): يُتحقق منه عند الموقع، ثم
     * يُحفظ مشفَّراً. رمز جديد لحساب موجود (الموقع والاسم نفسهما) يحلّ محل رمزه ويبقي ربط مستودعاته.
     */
    suspend fun addAccount(site: HostSite, raw: String, email: String? = null) {
        val token = raw.trim()
        if (token.isEmpty() || signIn == SignIn.Checking) return
        if (site.needsEmail && email.isNullOrBlank()) return
        finish(site, TokenSet(token), email?.trim(), viaApp = false)
    }

    fun cancelSignIn() {
        if (signIn !is SignIn.Failed) signIn = SignIn.Idle
    }

    fun clearSignInError() {
        if (signIn is SignIn.Failed) signIn = SignIn.Idle
    }

    private suspend fun finish(site: HostSite, tokens: TokenSet, email: String?, viaApp: Boolean) {
        signIn = SignIn.Checking
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val user = HostApis.forSite(site, tokens.access, email, viaApp = viaApp).user()
                val same = model.state.accounts.firstOrNull {
                    it.kind == site.kind && it.webBase.equals(site.webBase, ignoreCase = true) && it.login.equals(user.login, ignoreCase = true)
                }
                val account = HostAccount(
                    id = same?.id ?: UUID.randomUUID().toString().take(12),
                    kind = site.kind,
                    webBase = site.webBase,
                    apiBase = site.apiBase,
                    login = user.login,
                    name = user.name,
                    gitUser = user.gitUser,
                    email = email?.takeIf { site.needsEmail },
                    // رمز التطبيق يتجدد وحده: موعد انتهائه لا يهم المستخدم
                    tokenExpiresAt = if (viaApp) null else user.tokenExpiresAt,
                    // ترويسة صلاحيات رمز التطبيق فارغة ولا تعني شيئاً (P4.44)
                    scopes = if (viaApp) null else user.scopes,
                    viaApp = viaApp,
                    addedAt = same?.addedAt ?: System.currentTimeMillis(),
                )
                model.sessions.set(account, tokens)
                (same == null) to account
            }
        }
        result.onSuccess { (isNew, a) ->
            model.updateState { s -> s.copy(accounts = if (isNew) s.accounts + a else s.accounts.map { if (it.id == a.id) a else it }) }
            signIn = SignIn.Idle
            forget(a.id)
            listAccount = a.id
            added++
            // مستودعات على خادمه بلا حساب: لا تُربط به إلا بطلب المستخدم
            val loose = model.state.repos.filter { it.accountId == null && a.serves(it.url) }
            if (isNew && loose.isNotEmpty()) {
                model.say(tr("أُضيف ${a.label}. على موقعه ${repoCount(loose.size)} بلا حساب: أتستعمله لها؟", "Added ${a.label}. Its site has ${repoCount(loose.size)} without an account: use it for them?"), tr("استعمله", "Use it")) { bindLoose(a.id) }
            } else {
                model.message = tr("أُضيف ${a.label}.", "Added ${a.label}.")
            }
            // ما انتظر حسابه من تعليقات يُرسل، ونقاشات مستودعاته تُقرأ به
            model.comments.resume()
            model.state.repos.filter { it.accountId == a.id }.forEach { model.comments.read(it.id) }
        }.onFailure { e -> signIn = SignIn.Failed(signInError(e, pasted = !viaApp)) }
    }

    /** يربط بالحساب [accountId] المستودعات التي على خادمه ولا حساب لها. */
    private fun bindLoose(accountId: String) {
        val a = model.state.accounts.firstOrNull { it.id == accountId } ?: return
        val ids = model.state.repos.filter { it.accountId == null && a.serves(it.url) }.map { it.id }.toSet()
        model.updateState { s -> s.copy(repos = s.repos.map { if (it.id in ids) it.copy(accountId = accountId) else it }) }
        ids.forEach {
            forgetRepo(it)
            model.comments.accountChanged(it)
        }
    }

    private fun repoCount(n: Int): String = if (n == 1) tr("مستودع واحد", "1 repository") else if (n == 2) tr("مستودعان", "2 repositories") else tr("$n مستودعات", "$n repositories")

    private fun signInError(e: Throwable, pasted: Boolean): String = when ((e as? GitHubException)?.kind) {
        GitHubErrorKind.UNAUTHORIZED -> if (pasted) tr("لم يقبل الموقع هذا الرمز: يُتحقق من نسخه كاملاً، ومن أنه لم ينتهِ، ومن صلاحياته (ومن البريد في Bitbucket).", "The site did not accept this token: check that it was copied in full, has not expired, and has the right scopes (and the email, for Bitbucket).") else tr("رفض GitHub الدخول.", "GitHub refused the sign-in.")
        GitHubErrorKind.NETWORK -> tr("لا يوجد اتصال بالخادم.", "No connection to the server.")
        GitHubErrorKind.RATE_LIMITED -> tr("الموقع يحدّ عدد الطلبات الآن؛ المحاولة ممكنة بعد دقائق.", "The site is rate-limiting requests right now; try again in a few minutes.")
        GitHubErrorKind.NOT_FOUND -> tr("لم يجب شيء على هذا العنوان: يُتحقق من عنوان الخادم.", "Nothing answered at this address: check the server address.")
        GitHubErrorKind.FORBIDDEN -> if (pasted) tr("فشلت العملية: ${e.message.orEmpty()}", "The operation failed: ${e.message.orEmpty()}") else tr("الدخول برمز قصير غير مهيّأ في تطبيق GitHub (${e.message.orEmpty().substringBefore(':')}). الرمز الشخصي يعمل.", "Sign-in with a short code isn't set up in the GitHub app (${e.message.orEmpty().substringBefore(':')}). A personal token works.")
        else -> tr("فشلت العملية: ${e.message ?: e.javaClass.simpleName}", "The operation failed: ${e.message ?: e.javaClass.simpleName}")
    }

    /**
     * يحذف الحساب [id] ورمزه من الجهاز. مستودعاته تبقى للقراءة بلا حساب، وتحديث الخاص منها يطلب اختيار حساب؛
     * لا يُربط بها حساب آخر وحده.
     */
    suspend fun removeAccount(id: String) {
        val a = model.state.accounts.firstOrNull { it.id == id } ?: return
        val used = model.state.repos.filter { it.accountId == id }.map { it.id }
        model.updateState { s -> s.copy(accounts = s.accounts.filterNot { it.id == id }, repos = AccountBinding.unbind(s.repos, id)) }
        forget(id)
        used.forEach(::forgetRepo)
        if (listAccount == id) listAccount = null
        withContext(Dispatchers.IO) { model.sessions.forget(id) }
        model.message = tr("أُزيل ${a.label}، وحُذف رمزه من هذا الجهاز.", "Removed ${a.label} and deleted its token from this device.")
    }

    // ───── مستودعات الحساب ─────

    var reachable by mutableStateOf<Map<String, Reachable>>(emptyMap())
        private set
    var reachableError by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var reachableLoading by mutableStateOf<Set<String>>(emptySet())
        private set

    /**
     * المستودعات التي يصل إليها الحساب [accountId] على موقعه: لتطبيق GitHub ما اختاره المستخدم له، وللرمز
     * مستودعاته. تبقى إلى أن يُطلب تحديثها ([force]).
     */
    suspend fun loadReachable(accountId: String, force: Boolean = false) {
        val a = model.state.accounts.firstOrNull { it.id == accountId && !it.signedOut } ?: return
        if (accountId in reachableLoading || (!force && accountId in reachable)) return
        reachableLoading = reachableLoading + accountId
        reachableError = reachableError - accountId
        val result = withContext(Dispatchers.IO) { model.withAccount(a) { token -> HostApis.forAccount(a, token).reachable() } }
        reachableLoading = reachableLoading - accountId
        when {
            result == null -> Unit
            result.isSuccess -> reachable = reachable + (accountId to result.getOrThrow())
            (result.exceptionOrNull() as? GitHubException)?.kind == GitHubErrorKind.UNAUTHORIZED -> Unit
            else -> reachableError = reachableError + (accountId to reposProblem(result.exceptionOrNull()))
        }
    }

    private fun reposProblem(e: Throwable?): String = when ((e as? GitHubException)?.kind) {
        GitHubErrorKind.NETWORK -> tr("لا يوجد اتصال بالخادم.", "No connection to the server.")
        GitHubErrorKind.RATE_LIMITED -> tr("الموقع يحدّ عدد الطلبات الآن؛ المحاولة ممكنة بعد دقائق.", "The site is rate-limiting requests right now; try again in a few minutes.")
        else -> tr("تعذّرت قراءة مستودعات الحساب؛ الاستنساخ من رابط ممكن. جواب الموقع: ${e?.message ?: e?.javaClass?.simpleName.orEmpty()}", "Couldn't read the account's repositories; cloning from a link still works. The site replied: ${e?.message ?: e?.javaClass?.simpleName.orEmpty()}")
    }

    /** ما قُرئ بالحساب [accountId]: يُنسى حين يتغيّر رمزه أو يُزال. */
    fun forget(accountId: String) {
        reachable = reachable - accountId
        reachableError = reachableError - accountId
    }

    /** ما قُرئ من GitHub للمستودع [repoId] بحسابه السابق: يُقرأ من جديد بحسابه الجديد. */
    fun forgetRepo(repoId: String) {
        lists = lists.filterKeys { it.repoId != repoId }
        items = items.filterKeys { !it.startsWith("$repoId#") }
    }

    // ───── الـ Issues والـ Pull Requests ─────

    /** ما في الشريط الجانبي: الملفات، أو الـ Issues، أو الـ PRs، أو ملفات PR، أو التعليقات، أو ما تغيّر في آخر تحديث. */
    enum class Pane { FILES, ISSUES, PULLS, CHANGES, COMMENTS, UPDATE, LOG, COMMIT }

    var pane by mutableStateOf(Pane.FILES)

    /** القائمة المعروضة: المغلق بدل المفتوح، وكلمات البحث المرسلة. */
    var closed by mutableStateOf(false)
    var words by mutableStateOf("")

    data class ListKey(val repoId: String, val pulls: Boolean, val closed: Boolean, val words: String)

    data class ItemsView(
        val items: List<GitHubItem> = emptyList(),
        val page: Int = 0,
        val more: Boolean = false,
        val loading: Boolean = false,
        val error: String? = null,
    )

    data class ItemView(
        val item: GitHubItem? = null,
        val entries: List<ItemEntry> = emptyList(),
        val loading: Boolean = false,
        val error: String? = null,
        val readAt: Long = 0,
    )

    var lists by mutableStateOf<Map<ListKey, ItemsView>>(emptyMap())
        private set
    var items by mutableStateOf<Map<String, ItemView>>(emptyMap())
        private set

    /** صفحة معروفة دون سؤال GitHub: للفحص الآلي، حيث لا شبكة ولا حساب. */
    internal fun keep(loc: Location.Issue, view: ItemView) {
        items = items + (key(loc.repoId, loc.number) to view)
    }

    fun key(repoId: String, number: Int) = "$repoId#$number"

    fun currentKey(): ListKey? {
        val entry = model.selected ?: return null
        val pulls = when (pane) {
            Pane.ISSUES -> false
            Pane.PULLS -> true
            else -> return null
        }
        return ListKey(entry.id, pulls, closed, words.trim())
    }

    fun view(loc: Location.Issue): ItemView? = items[key(loc.repoId, loc.number)]

    /** يطلب من GitHub بحساب المستودع إن كان له حساب على GitHub، وإلا بلا رمز (المستودعات العامة، بحدّ أدنى من الطلبات). */
    private fun <T> withGitHubOrPublic(entry: RepoEntry, block: (GitHubApi) -> T): Result<T> =
        model.withGitHub(entry, block) ?: runCatching { block(GitHubApi("", model.endpoints)) }

    fun problemText(entry: RepoEntry?, e: Throwable?): String = when (ItemsProblem.of(e, signedIn = model.gitHubAccountOf(entry) != null)) {
        ItemsProblem.ISSUES_OFF -> tr("الـ Issues معطّلة في هذا المستودع.", "Issues are disabled in this repository.")
        ItemsProblem.NETWORK -> tr("لا يوجد اتصال بالخادم.", "No connection to the server.")
        ItemsProblem.RATE_LIMITED -> tr("GitHub يحدّ عدد الطلبات الآن؛ المحاولة ممكنة بعد دقائق.", "GitHub is rate-limiting requests right now; try again in a few minutes.")
        ItemsProblem.SIGN_IN_FOR_MORE -> tr("GitHub يحدّ الطلبات بلا حساب؛ اختيار حساب GitHub للمستودع يرفع هذا الحد.", "GitHub limits requests without an account; choosing a GitHub account for the repository raises this limit.")
        ItemsProblem.NO_ACCESS -> tr("حساب GitHub المختار لهذا المستودع لا يملك قراءته.", "The GitHub account chosen for this repository can't read it.")
        ItemsProblem.SIGN_IN_TO_READ -> tr("غير موجود، أو المستودع خاص: قراءته تحتاج حساب GitHub يُختار للمستودع.", "Not found, or the repository is private: reading it needs a GitHub account chosen for the repository.")
        ItemsProblem.OTHER -> tr("فشلت العملية: ${e?.message ?: e?.javaClass?.simpleName.orEmpty()}", "The operation failed: ${e?.message ?: e?.javaClass?.simpleName.orEmpty()}")
    }

    /** يقرأ أول صفحة من القائمة المعروضة (أو التالية بـ [more]). ما قُرئ يبقى حتى يُطلب من جديد ([force]). */
    suspend fun loadList(more: Boolean = false, force: Boolean = false) {
        val k = currentKey() ?: return
        val entry = model.state.repo(k.repoId) ?: return
        val remote = entry.remote ?: return
        val now = lists[k]
        if (now?.loading == true) return
        if (!more && !force && now != null && now.error == null) return
        val page = if (more) (now?.page ?: 0) + 1 else 1
        val before = if (more) now ?: ItemsView() else ItemsView()
        lists = lists + (k to before.copy(loading = true, error = null))
        val result = withContext(Dispatchers.IO) { withGitHubOrPublic(entry) { it.items(remote, k.pulls, k.closed, k.words, page) } }
        lists = lists + (k to result.fold(
            { p -> ItemsView((before.items + p.items).distinctBy { it.number }, page, p.more) },
            { e -> before.copy(loading = false, error = problemText(entry, e)) },
        ))
    }

    /** يقرأ Issue أو Pull Request ومحادثته. */
    suspend fun loadItem(repoId: String, number: Int, force: Boolean = false) {
        val entry = model.state.repo(repoId) ?: return
        val remote = entry.remote ?: return
        val k = key(repoId, number)
        val now = items[k]
        if (now?.loading == true) return
        if (!force && now?.item != null && now.error == null) return
        items = items + (k to (now ?: ItemView()).copy(loading = true, error = null))
        val result = withContext(Dispatchers.IO) {
            withGitHubOrPublic(entry) { api -> api.item(remote, number).let { item -> item to api.conversation(remote, item) } }
        }
        items = items + (k to result.fold(
            { (item, entries) -> ItemView(item, entries, readAt = System.currentTimeMillis()) },
            { e -> (items[k] ?: ItemView()).copy(loading = false, error = problemText(entry, e)) },
        ))
    }

    /** يكتب تعليقاً في المحادثة بحساب المستودع على GitHub وحده، ثم يقرؤها من جديد. صحيح إن أُرسل. */
    suspend fun reply(repoId: String, number: Int, body: String): Boolean {
        val entry = model.state.repo(repoId) ?: return false
        val remote = entry.remote ?: return false
        if (model.gitHubAccountOf(entry) == null) {
            model.say(tr("كتابة الرد تحتاج حساب GitHub يُختار لهذا المستودع.", "Replying needs a GitHub account chosen for this repository."), tr("الحساب…", "Account…")) { model.accountFor = repoId }
            return false
        }
        val result = withContext(Dispatchers.IO) { model.withGitHub(entry) { it.createIssueComment(remote, number, body.trim()) } }
        return when {
            result == null -> false
            result.isSuccess -> {
                model.message = tr("أُرسل الرد.", "Reply sent.")
                loadItem(repoId, number, force = true)
                true
            }
            else -> { model.message = problemText(entry, result.exceptionOrNull()); false }
        }
    }

    /** ملفات Pull Request مقارنةً في التطبيق: بين نقطة تفرّعه وآخر commit فيه، كما يعرضها GitHub. */
    data class PullFiles(val repoId: String, val item: GitHubItem, val from: String, val to: String, val files: List<FileChange>)

    var pullFiles by mutableStateOf<PullFiles?>(null)
        private set

    /** يجلب فرع الـ Pull Request (`refs/pull/<n>/head`، ولو من fork) ثم يعرض ملفاته في الشريط الجانبي. */
    suspend fun openPullFiles(item: GitHubItem) {
        val loc = model.location as? Location.Issue ?: return
        val entry = model.state.repo(loc.repoId) ?: return
        val repo = model.repoForId(entry.id) ?: return
        if (model.progress != null) return
        model.progress = tr("يُجلب فرع #${item.number}…", "Fetching the branch of #${item.number}…")
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val range = model.withGit(entry.url, model.accountOf(entry)) { creds ->
                    repo.fetchPull(item.number, listOfNotNull(item.baseSha, item.base), creds)
                } ?: return@runCatching null
                val (from, to) = range.first.name to range.second.name
                PullFiles(entry.id, item, from, to, repo.changedFiles(from, to, withStats = true))
            }
        }
        model.progress = null
        result.onSuccess { files ->
            if (files == null) {
                model.message = tr("تعذّر جلب الـ Pull Request رقم ${item.number} من GitHub.", "Couldn't fetch pull request #${item.number} from GitHub.")
                return@onSuccess
            }
            pullFiles = files
            pane = Pane.CHANGES
        }.onFailure { e -> model.message = model.gitFailure(e, entry.url, model.accountOf(entry)) }
    }

    /** ملف من ملفات الـ Pull Request مقارنةً بما كان عند نقطة التفرّع. */
    fun openPullFile(change: FileChange, newTab: Boolean = false) {
        val p = pullFiles ?: return
        // الجانب القديم فرع الهدف عند نقطة التفرّع
        val diff = FileCompare.ofChange(p.repoId, change, p.from, p.to, p.item.base ?: p.from.take(7))
        if (newTab) model.openInNewTab(diff) else model.navigate(diff)
    }

    /** رابط إلى Issue أو Pull Request في المستودع المعروض نفسه: يُفتح في التطبيق. */
    fun itemLink(url: String): Location.Issue? {
        val entry = model.location?.repoId?.let { model.state.repo(it) } ?: model.selected ?: return null
        if (!onGitHub(entry)) return null
        val number = GitHubLinks.item(url, entry.remote) ?: return null
        return Location.Issue(entry.id, number)
    }

    fun openItem(number: Int, newTab: Boolean = false) {
        val entry = model.selected ?: return
        val loc = Location.Issue(entry.id, number)
        if (newTab) model.openInNewTab(loc) else model.navigate(loc)
    }

    fun webUrl(loc: Location.Issue): String? {
        val remote = model.state.repo(loc.repoId)?.remote ?: return null
        return GitHubLinks.item(model.endpoints.loginBase, remote, loc.number, view(loc)?.item?.pull == true)
    }

    fun listUrl(): String? {
        val k = currentKey() ?: return null
        val remote = model.state.repo(k.repoId)?.remote ?: return null
        return GitHubLinks.list(model.endpoints.loginBase, remote, k.pulls, k.closed, k.words)
    }

    /** صفحة المستودع على موقعه (GitHub أو GitLab أو غيرهما، P4.33). */
    fun repoUrl(entry: RepoEntry): String? = site(entry)?.let { WebLinks.at(it, entry, Location.Dir(entry.id)) }

    /** موقع المستودع على الويب، لاسم الزر وروابطه (P4.33)، بالدالة نفسها التي في أندرويد. */
    fun site(entry: RepoEntry): RepoSite? = WebLinks.site(entry, model.endpoints, AccountBinding.of(model.state.accounts, entry))

    /**
     * صفحة الموقع للموضع [loc] من المستودع [entry]: المجلد أو الملف أو المقارنة أو السجلّ (P4.28)، بصيغة
     * موقعه (P4.33)، بالدالة نفسها التي في أندرويد. null لمستودع بلا موقع.
     */
    fun pageAt(entry: RepoEntry, loc: Location): String? = site(entry)?.let { s ->
        WebLinks.at(s, entry, loc) { rev -> runCatching { model.repoForId(entry.id)?.parentOf(rev) }.getOrNull() }
    }

    /** ما هو معروض: الملف أو المقارنة أو الصفحة في التبويب، وإلا المجلد المفتوح في الشريط الجانبي. */
    fun pageHere(): String? {
        val loc = model.location
        val entry = loc?.repoId?.let { model.state.repo(it) }
        if (loc != null && entry != null) return pageAt(entry, loc)
        val selected = model.selected ?: return null
        return pageAt(selected, Location.Dir(selected.id, model.dir))
    }

    /**
     * رابط الملف المعروض بنسخته على موقع المستودع، ليُنسخ ويُرسل (كـ «مشاركة الرابط» في أندرويد، P5.12). null
     * لملف محلي أو لمقارنة جهتها الجديدة محلية أو لموقع لا تُعرف صيغته.
     */
    fun fileLinkHere(): String? {
        val loc = model.location ?: return null
        if (OpenedFiles.isOpened(loc.repoId)) return null
        val entry = loc.repoId?.let { model.state.repo(it) } ?: return null
        val s = site(entry) ?: return null
        return when (loc) {
            is Location.File -> if (loc.local) null else WebLinks.file(s, loc.rev ?: entry.branch, loc.path)
            is Location.Diff -> if (loc.localNew) null else WebLinks.file(s, loc.rev ?: entry.branch, loc.path)
            else -> null
        }
    }

    /** موقع المعروض، إن كان له موقع: يُعرض زرّه باسمه دون قراءة git في كل رسم. */
    fun siteHere(): RepoSite? {
        // ملف فُتح من خارج التطبيق (P4.51): لا موقع له
        if (OpenedFiles.isOpened(model.location?.repoId)) return null
        return (model.location?.repoId?.let { model.state.repo(it) } ?: model.selected)?.let(::site)
    }

    companion object {
        private val ARABIC = Locale.forLanguageTag("ar")
        private val TIME = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(ARABIC)
        private val TIME_EN = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale.ENGLISH)

        /** كلمات صفحة الـ Issue بالعربية، كما في أندرويد (values-ar). */
        val WORDS: ItemDocs.Words get() = ItemDocs.Words(
            open = tr("مفتوح", "Open"),
            closed = tr("مغلق", "Closed"),
            merged = tr("مدموج", "Merged"),
            draft = tr("مسودة", "Draft"),
            noDescription = tr("لا وصف.", "No description."),
            approved = tr("موافقة", "Approved"),
            changesRequested = tr("طلب تغييرات", "Changes requested"),
            reviewed = tr("مراجعة", "Reviewed"),
            dismissed = tr("مراجعة مُلغاة", "Review dismissed"),
            files = tr("ملفات", "files"),
            noComments = tr("لا تعليقات بعد.", "No comments yet."),
        )

        fun time(ms: Long): String = (if (Lang.english) TIME_EN else TIME).format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

        /** ما يُعرض في مكان الصفحة قبل أن تُقرأ، أو حين تعذّرت قراءتها. */
        fun waiting(loc: Location.Issue, error: String?): String = "# #${loc.number}\n\n" + (error ?: tr("تُقرأ من GitHub…", "Loading from GitHub…")) + "\n"

        /** صفحة الـ Issue أو الـ Pull Request كما يعرضها العارض. */
        fun page(view: ItemView, entry: RepoEntry): String? {
            val item = view.item ?: return null
            return ItemDocs.markdown(item, view.entries, entry.remote, WORDS, ::time)
        }

        fun stateWord(item: GitHubItem): String = when {
            item.state == io.github.ehabshweiki.repolens.core.ItemState.MERGED -> WORDS.merged
            item.state == io.github.ehabshweiki.repolens.core.ItemState.CLOSED -> WORDS.closed
            item.draft -> WORDS.draft
            else -> WORDS.open
        }
    }
}
