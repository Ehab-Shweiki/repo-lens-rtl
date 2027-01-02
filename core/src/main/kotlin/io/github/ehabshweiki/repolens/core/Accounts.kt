package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.Serializable
import org.eclipse.jgit.transport.URIish
import java.net.URI
import java.util.Locale

/**
 * حساب على موقع git واحد (P4.43): GitHub أو GitLab أو Bitbucket أو Gitea (ومنه Codeberg وForgejo)، على
 * الموقع العام أو على خادم ذاتي. قد يكون للمستخدم أكثر من حساب على الموقع نفسه وحسابات على عدة مواقع.
 *
 * الرمز نفسه لا يُحفظ هنا أبداً: يُحفظ مشفَّراً وحده باسم [id] ([TokenVaults])، ولا يُرسَل إلا إلى [host]
 * عبر https ([GitCredentials.forAccount]، [HostApis])، ولا يُستعمل إلا لمستودع رُبط بهذا الحساب
 * ([AccountBinding]).
 */
@Serializable
data class HostAccount(
    /** معرّف ثابت يُولَّد عند الإضافة: به يُربط المستودع بالحساب ويُحفظ رمزه. */
    val id: String,
    val kind: WebHostKind,
    /** أساس صفحات الموقع، بلا شرطة أخيرة: https://github.com، https://gitlab.example.com. */
    val webBase: String,
    /** أساس واجهة REST، بلا شرطة أخيرة. */
    val apiBase: String,
    val login: String,
    val name: String? = null,
    /** اسم المستخدم الذي يُرسَل مع الرمز في git عبر https. */
    val gitUser: String,
    /** بريد حساب Atlassian: اسم المستخدم في واجهة Bitbucket مع رمزه. null لغيره. */
    val email: String? = null,
    /** موعد انتهاء الرمز بالميلي ثانية، إن أعلنه الموقع. */
    val tokenExpiresAt: Long? = null,
    /** صلاحيات رمز GitHub الكلاسيكي؛ null لغيره. */
    val scopes: List<String>? = null,
    /** دخول بتطبيق GitHub (رمز يتجدد وحده). */
    val viaApp: Boolean = false,
    val addedAt: Long = 0,
    /**
     * الموقع رفض رمزه (انتهى أو أُلغي): حُذف الرمز وبقي الحساب وربط مستودعاته، إلى أن يُدخل رمز جديد للحساب
     * نفسه فيعود كما كان.
     */
    val signedOut: Boolean = false,
) {
    private val uri: URI? get() = runCatching { URI(webBase) }.getOrNull()

    /** الخادم الذي يُرسَل إليه الرمز، بأحرف صغيرة. */
    val host: String get() = uri?.host?.lowercase(Locale.ROOT).orEmpty()

    /** المنفذ إن كُتب في [webBase]، وإلا -1. */
    val port: Int get() = uri?.port ?: -1

    /** للخادم الوهمي في الاختبارات فقط: يسمح بـ http. */
    val insecure: Boolean get() = webBase.startsWith("http://")

    /** «login · host»: يفرّق بين حسابين على موقعين أو حسابين على الموقع نفسه. */
    val label: String get() = "$login · ${host + if (port > 0) ":$port" else ""}"

    /**
     * رمز GitHub كلاسيكي ملصوق بلا صلاحية repo لا يفتح المستودعات الخاصة. دخول تطبيق GitHub يعلن ترويسة صلاحيات
     * فارغة، وما يفتحه تحدده أماكن تثبيت التطبيق لا الصلاحيات، فلا يُحذَّر منه (P4.44).
     */
    val lacksRepoScope: Boolean get() = kind == WebHostKind.GITHUB && !viaApp && scopes != null && "repo" !in scopes

    /** رابط المستودع [url] على خادم هذا الحساب نفسه (الخادم والمنفذ)، عبر https. */
    fun serves(url: String): Boolean {
        val u = runCatching { URIish(url.trim()) }.getOrNull() ?: return false
        val scheme = u.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https" && !(insecure && scheme == "http")) return false
        return u.host.equals(host, ignoreCase = true) && samePort(u.port)
    }

    private fun samePort(other: Int): Boolean {
        val defaultPort = if (insecure) 80 else 443
        val a = if (port <= 0) defaultPort else port
        val b = if (other <= 0) defaultPort else other
        return a == b
    }

    companion object {
        /** حساب GitHub كما يعيده GitHub، على عناوين [endpoints]. */
        fun gitHub(id: String, user: Account, endpoints: GitHubEndpoints, addedAt: Long): HostAccount = HostAccount(
            id = id,
            kind = WebHostKind.GITHUB,
            webBase = endpoints.loginBase.trimEnd('/'),
            apiBase = endpoints.apiBase.trimEnd('/'),
            login = user.login,
            name = user.name,
            gitUser = "x-access-token",
            tokenExpiresAt = user.tokenExpiresAt,
            scopes = user.scopes,
            viaApp = user.viaApp,
            addedAt = addedAt,
        )
    }
}

/**
 * موقع يُضاف عليه حساب: نوعه وأساس صفحاته وواجهته. المواقع العامة معروفة؛ الخادم الذاتي (GitLab أو Gitea)
 * يُكتب أساسه ([selfHosted]).
 */
data class HostSite(val kind: WebHostKind, val webBase: String, val apiBase: String, val name: String) {
    val host: String get() = runCatching { URI(webBase).host }.getOrNull()?.lowercase(Locale.ROOT).orEmpty()

    /**
     * صفحة الموقع التي يُنشأ فيها الرمز. على github.com رمز دقيق الصلاحيات معبّأ بما يحتاجه التطبيق
     * ([GITHUB_NEW_TOKEN])، في التطبيقين (P5.12).
     */
    val tokenPage: String
        get() = when (kind) {
            WebHostKind.GITHUB -> if (host == "github.com") GITHUB_NEW_TOKEN else "$webBase/settings/tokens"
            WebHostKind.GITLAB -> "$webBase/-/user_settings/personal_access_tokens"
            WebHostKind.BITBUCKET -> "https://id.atlassian.com/manage-profile/security/api-tokens"
            WebHostKind.GITEA -> "$webBase/user/settings/applications"
            WebHostKind.OTHER -> webBase
        }

    /**
     * الصلاحيات التي يحتاجها التطبيق من الرمز، كما يسمّيها الموقع. على GitHub ما يحتاجه للتعليق وإضافة الملفات
     * والملاحظات عبره والـ gist (docs/github-token.md)؛ وعلى غيره قراءة الحساب والمستودعات وحدها.
     */
    val scopes: String
        get() = when (kind) {
            WebHostKind.GITHUB -> "Contents, Pull requests, Issues, Gists: Read and write (classic: repo, gist)"
            WebHostKind.GITLAB -> "read_user, read_api, read_repository"
            WebHostKind.BITBUCKET -> "read:user:bitbucket, read:workspace:bitbucket, read:repository:bitbucket"
            WebHostKind.GITEA -> "read:user, read:repository"
            WebHostKind.OTHER -> ""
        }

    /** Bitbucket يطلب بريد حساب Atlassian مع رمزه. */
    val needsEmail: Boolean get() = kind == WebHostKind.BITBUCKET

    companion object {
        /**
         * صفحة إنشاء رمز GitHub دقيق الصلاحيات، معبّأة بالاسم وبما يحتاجه التطبيق: Contents للكتابة لإضافة الملفات
         * (P4.55)، والتعليق، والملاحظات عبر GitHub والـ gist (P4.52، P4.56). كانت في أندرويد وحده حتى P5.12.
         */
        const val GITHUB_NEW_TOKEN =
            "https://github.com/settings/personal-access-tokens/new?name=RepoLens+RTL" +
                "&description=Read+private+repositories%2C+add+files%2C+comment+and+sync+notes+from+RepoLens+RTL" +
                "&contents=write&pull_requests=write&issues=write&gists=write"

        val GITLAB = HostSite(WebHostKind.GITLAB, "https://gitlab.com", "https://gitlab.com/api/v4", "GitLab")
        val BITBUCKET = HostSite(WebHostKind.BITBUCKET, "https://bitbucket.org", "https://api.bitbucket.org/2.0", "Bitbucket")
        val CODEBERG = HostSite(WebHostKind.GITEA, "https://codeberg.org", "https://codeberg.org/api/v1", "Codeberg")

        fun gitHub(endpoints: GitHubEndpoints = GitHubEndpoints()) =
            HostSite(WebHostKind.GITHUB, endpoints.loginBase.trimEnd('/'), endpoints.apiBase.trimEnd('/'), "GitHub")

        /**
         * خادم ذاتي من نوع [kind] (GitLab أو Gitea/Forgejo) بأساسه كما كتبه المستخدم، مثل
         * «git.example.com» أو «https://git.example.com/gitea». https وحده: الرمز لا يُرسَل بلا تشفير.
         * null لأساس غير صالح أو لنوع لا خادم ذاتي له هنا.
         */
        fun selfHosted(kind: WebHostKind, raw: String): HostSite? {
            if (kind != WebHostKind.GITLAB && kind != WebHostKind.GITEA) return null
            var text = raw.trim().trimEnd('/')
            if (text.isEmpty()) return null
            if (!text.contains("://")) text = "https://$text"
            val u = runCatching { URI(text) }.getOrNull() ?: return null
            if (!u.scheme.equals("https", ignoreCase = true) || u.host.isNullOrEmpty() || u.userInfo != null) return null
            if (u.query != null || u.fragment != null) return null
            val base = "https://" + u.host.lowercase(Locale.ROOT) + (if (u.port > 0) ":${u.port}" else "") + u.path.orEmpty().trimEnd('/')
            return when (kind) {
                WebHostKind.GITLAB -> HostSite(kind, base, "$base/api/v4", u.host)
                else -> HostSite(kind, base, "$base/api/v1", u.host)
            }
        }

        /** الموقع العام لحساب ([HostAccount]) أُضيف عليه. */
        fun of(account: HostAccount): HostSite = HostSite(account.kind, account.webBase, account.apiBase, siteName(account))

        private fun siteName(a: HostAccount): String = when {
            a.kind == WebHostKind.GITHUB -> "GitHub"
            a.kind == WebHostKind.BITBUCKET -> "Bitbucket"
            a.host == "gitlab.com" -> "GitLab"
            a.host == "codeberg.org" -> "Codeberg"
            else -> a.host
        }
    }
}

/**
 * أيّ حساب يفتح مستودعاً (P4.43). القاعدة: مستودع يستعمل الحساب الذي رُبط به وحده، ولا يُجرَّب حساب آخر ولا
 * يُرسَل رمز إلى غير خادم الحساب؛ مستودع بلا حساب يُستنسخ ويُحدَّث بلا رمز (عام).
 */
object AccountBinding {
    /** الحسابات التي على خادم [url] نفسه: ما يُعرض للاختيار عند إضافة المستودع أو تغيير حسابه. */
    fun candidates(accounts: List<HostAccount>, url: String): List<HostAccount> = accounts.filter { it.serves(url) }

    /** الحساب الذي يُقترح لرابط جديد: الوحيد على خادمه، وإلا لا شيء (يختار المستخدم). */
    fun suggested(accounts: List<HostAccount>, url: String): HostAccount? = candidates(accounts, url).singleOrNull()

    /**
     * حساب المستودع [entry]: الذي رُبط به إن بقي موجوداً وكان على خادم رابطه، وإلا null. لا يُختار حساب آخر
     * بدلاً منه أبداً.
     */
    fun of(accounts: List<HostAccount>, entry: RepoEntry): HostAccount? {
        val id = entry.accountId ?: return null
        return accounts.firstOrNull { it.id == id }?.takeIf { it.serves(entry.url) }
    }

    /** المستودعات بعد حذف الحساب [id]: يُفكّ ربطها، فتُحدَّث بلا رمز إلى أن يُختار لها حساب. */
    fun unbind(repos: List<RepoEntry>, id: String): List<RepoEntry> = repos.map { if (it.accountId == id) it.copy(accountId = null) else it }
}

/** مخزن الرموز: مخزن مشفَّر لكل حساب باسم معرّفه، لا يرى أحدها رمز غيره. */
fun interface TokenVaults {
    fun of(accountId: String): TokenVault
}

/**
 * حساب GitHub الوحيد في 0.3.3 وما قبله ([AppState.legacyAccount]) يصير حساباً بين الحسابات عند أول تشغيل لما بعده
 * (P4.44): رمزه من مخزنه القديم [old] إلى مخزن الحساب الجديد، ومستودعات GitHub التي كانت تستعمله تُربط به، فلا
 * يُطلب الدخول من جديد ولا يضيع شيء. ومن له حسابات (P4.43) لا يُنقل له شيء.
 */
object LegacyAccount {
    /**
     * الحالة بعد النقل، أو [state] نفسها إن لم يكن ما يُنقل. لا يمسح [old]: يمسحه المستدعي بعد حفظ الحالة، فلا يضيع
     * الرمز إن تعذّر الحفظ. رمز تعذّرت قراءته يترك الحساب «خارج الحساب» بمستودعاته حتى يُدخل رمز جديد.
     */
    fun migrate(state: AppState, id: String, endpoints: GitHubEndpoints, old: TokenVault, vaults: TokenVaults, now: Long): AppState {
        val legacy = state.legacyAccount ?: return state
        if (state.accounts.isNotEmpty()) return state.copy(legacyAccount = null)
        val text = runCatching { old.load() }.getOrNull()?.takeIf { it.isNotBlank() }
        if (text != null) vaults.of(id).save(text)
        val account = HostAccount.gitHub(id, legacy, endpoints, now).copy(
            scopes = if (legacy.viaApp) null else legacy.scopes,
            tokenExpiresAt = if (legacy.viaApp) null else legacy.tokenExpiresAt,
            viaApp = legacy.viaApp,
            signedOut = text == null,
        )
        val repos = state.repos.map { if (it.accountId == null && account.serves(it.url)) it.copy(accountId = id) else it }
        return state.copy(accounts = listOf(account), repos = repos, legacyAccount = null)
    }
}

/**
 * جلسة لكل حساب ([GitHubSession]): رمزه في الذاكرة وتجديده إن كان دخول تطبيق GitHub. جلسة واحدة لكل حساب في
 * العملية كلها (الواجهة والتحديث في الخلفية): رمز التجديد لا يصلح إلا مرة.
 */
class AccountSessions(
    private val vaults: TokenVaults,
    /** عميل الدخول بتطبيق GitHub لتجديد رموزه؛ null إن لم يُهيَّأ هذا البناء له. */
    private val auth: () -> GitHubAuth?,
) {
    private val sessions = HashMap<String, GitHubSession>()

    @Synchronized
    fun of(account: HostAccount): GitHubSession = sessions.getOrPut(account.id) {
        // رمز ملصوق لا يتجدد: لا يُسأل GitHub عنه، ولا يُرسَل رمز موقع آخر إلى GitHub أبداً
        val renew: () -> GitHubAuth? = if (account.kind == WebHostKind.GITHUB && account.viaApp) auth else { -> null }
        GitHubSession(vaults.of(account.id), renew)
    }

    /**
     * يحفظ [tokens] رمزاً للحساب [account] (إضافته أو رمز جديد له)، بجلسة جديدة تعرف هل يتجدد رمزه: دخول بتطبيق
     * GitHub بعد رمز ملصوق، أو العكس.
     */
    @Synchronized
    fun set(account: HostAccount, tokens: TokenSet) {
        sessions.remove(account.id)
        of(account).set(tokens)
    }

    /** يحذف رمز الحساب [id] من الجهاز ومن الذاكرة. */
    @Synchronized
    fun forget(id: String) {
        (sessions.remove(id) ?: GitHubSession(vaults.of(id), { null })).clear()
    }
}

/**
 * ينفّذ استنساخاً أو تحديثاً لـ [url] بحساب [account] (أو بلا رمز إن كان null): الرمز لا يُعطى إلا لخادم
 * الحساب عبر https، ورمز رُفض قبل موعده يُجدَّد (دخول تطبيق GitHub) وتُعاد العملية مرة واحدة. لا يُستدعى من
 * الخيط الرئيسي.
 */
fun <T> AccountSessions.withGit(url: String, account: HostAccount?, block: (GitCredentials?) -> T): T {
    if (account == null) return block(null)
    val session = of(account)
    val token = session.token()
    val credentials = GitCredentials.forAccount(url, account, token)
    return try {
        block(credentials)
    } catch (e: Exception) {
        if (token == null || credentials == null || gitErrorKind(e) != GitErrorKind.AUTH) throw e
        val fresh = session.renewAfterRejection(token) ?: throw e
        block(GitCredentials.forAccount(url, account, fresh))
    }
}
