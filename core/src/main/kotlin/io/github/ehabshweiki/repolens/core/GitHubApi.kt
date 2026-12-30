package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * عناوين GitHub. القيم الافتراضية هي GitHub نفسه، ولا تتغيّر إلا في الاختبارات ونسخة debug
 * التي توجَّه إلى خادم وهمي محلي (انظر docs/testing/README.md).
 */
data class GitHubEndpoints(
    /** أساس واجهة REST، بلا شرطة أخيرة. */
    val apiBase: String = "https://api.github.com",
    /** اسم الخادم الذي يُرسَل إليه الرمز عند الاستنساخ والتحديث. */
    val gitHost: String = "github.com",
    /** أساس صفحات تسجيل الدخول (رمز الجهاز وتجديد الرمز)، بلا شرطة أخيرة. */
    val loginBase: String = "https://github.com",
) {
    /** صحيح للخادم الوهمي فقط: يسمح بإرسال الرمز عبر http إلى gitHost. */
    val insecure: Boolean get() = apiBase.startsWith("http://")

    val isReal: Boolean get() = this == GitHubEndpoints()
}

/** حساب GitHub كما يُعرض في التطبيق ويُحفظ في الحالة. الرمز نفسه لا يُحفظ هنا أبداً. */
@Serializable
data class Account(
    val login: String,
    val name: String? = null,
    /** موعد انتهاء الرمز بالميلي ثانية، إن أعلنه GitHub. */
    val tokenExpiresAt: Long? = null,
    /** صلاحيات الرمز الكلاسيكي (مثل repo). null للرمز الدقيق (fine-grained) الذي لا يعلن صلاحياته. */
    val scopes: List<String>? = null,
    /** الدخول تمّ بتطبيق GitHub (رمز يتجدد وحده)، لا برمز وصول شخصي لصقه المستخدم. */
    val viaApp: Boolean = false,
) {
    /** رمز كلاسيكي بلا صلاحية repo لا يفتح المستودعات الخاصة. */
    val lacksRepoScope: Boolean get() = scopes != null && "repo" !in scopes
}

@Serializable
enum class GitHubErrorKind {
    /** 401: الرمز خاطئ أو منتهٍ أو مُلغى. */
    UNAUTHORIZED,
    /** 403: الرمز صحيح لكن لا يملك الصلاحية المطلوبة. */
    FORBIDDEN,
    NOT_FOUND,
    RATE_LIMITED,
    /** لا اتصال بالخادم. */
    NETWORK,
    /** خطأ في خادم GitHub (5xx). */
    SERVER,
    /** رد غير متوقع. */
    INVALID,
}

/** فشل طلب إلى GitHub. الرسالة من GitHub نفسه ولا تحوي الرمز أبداً. */
class GitHubException(
    val kind: GitHubErrorKind,
    message: String,
    val status: Int? = null,
    /** الصلاحية التي يطلبها GitHub لهذا الطلب، كما يعلنها (مثل pull_requests=write). */
    val requiredPermission: String? = null,
    /** متى يُسمح بالمحاولة من جديد بعد تجاوز حد الطلبات، بالميلي ثانية. */
    val retryAt: Long? = null,
    cause: Throwable? = null,
) : IOException(message, cause)

/** Pull Request مفتوح. */
data class PullRef(val number: Int, val url: String)

/** ما أنشأه GitHub: رابطه، ورقمه (Pull Request أو Issue)، ومعرّفه. */
data class Posted(val url: String, val number: Int? = null, val id: Long? = null)

/** Issue كما يعيده GitHub (بلا الـ Pull Requests التي يعيدها المسار نفسه). */
data class RawIssue(
    /** المعرّف العام، وهو ما يعيده GitHub عند إنشاء الـ Issue: به يُطابَق ما أرسله المستخدم. */
    val id: Long,
    val number: Int,
    val title: String,
    val body: String,
    val author: String,
    val createdAt: Long,
    val url: String,
    val closed: Boolean,
    /** عدد التعليقات عليه: ما لا تعليق عليه لا يُطلب تعليقاته. */
    val comments: Int,
)

/** تعليق على Issue أو على محادثة Pull Request. */
data class RawIssueComment(val id: Long, val author: String, val body: String, val createdAt: Long, val url: String)

/** تعليق على commit كما يعيده GitHub: موضعه رقم في diff الـ commit ([position]). */
data class RawCommitComment(
    val id: Long,
    /** الـ commit الذي عُلِّق عليه (commit_id). */
    val sha: String,
    val path: String?,
    val position: Int?,
    val line: Int?,
    val author: String,
    val body: String,
    val createdAt: Long,
    val url: String,
)

/** تعليق ضمن مراجعة من عدة تعليقات. */
data class ReviewItem(val path: String, val range: LineRange, val body: String)

/** تعليق مراجعة كما أنشأه GitHub ضمن مراجعة. */
data class ReviewCommentMade(val id: Long, val path: String, val body: String, val url: String)

/**
 * gist كما يعيده GitHub (P4.52): ملفاته بأسمائها ونصوصها. ملف أكبر من أن يعيده GitHub كله (truncated) لا
 * يُقرأ هنا، فلا يُفهم نصفه على أنه كله.
 */
data class Gist(
    val id: String,
    val description: String?,
    /** صاحبه (login)، إن أعلنه GitHub. */
    val owner: String?,
    val url: String,
    val files: Map<String, String>,
    val updatedAt: Long?,
)

/** ما للمستخدم في مستودع (P4.55): الكتابة فيه، وفرعه الافتراضي، وصفحته على GitHub. */
data class RepoAccess(val canPush: Boolean, val defaultBranch: String? = null, val webUrl: String? = null)

/** نسخة متفرعة (fork) من مستودع في حساب المستخدم (P4.56): مكانها، وهل يكتب فيها الدخول. */
data class ForkInfo(val repo: RemoteIdentity, val canPush: Boolean, val webUrl: String? = null)

/** gist كما يعيده GitHub بعد إنشائه أو تعديله (P4.56): بلا نصوص ملفاته، فلا يرفضه ملف كبير فيه. */
data class GistRef(val id: String, val owner: String?, val url: String, val public: Boolean, val files: Set<String>)

/** gist في قائمة المستخدم: أسماء ملفاته بلا نصوصها. */
data class GistSummary(val id: String, val description: String?, val files: Set<String>, val url: String)

/** مستودع يصل إليه الدخول، كما يعيده GitHub في قائمة مستودعات الحساب. */
data class RepoInfo(
    /** owner/name. */
    val fullName: String,
    val private: Boolean,
    val cloneUrl: String,
    val defaultBranch: String? = null,
    val description: String? = null,
    /** آخر push بالميلي ثانية. */
    val pushedAt: Long? = null,
)

/** مكان ثُبّت فيه تطبيق GitHub: حساب المستخدم أو مؤسسة. */
data class Installation(
    val id: Long,
    /** اسم الحساب أو المؤسسة. */
    val account: String,
    /** صحيح إن أُعطي التطبيق كل مستودعات الحساب، لا مستودعات مختارة. */
    val allRepos: Boolean,
)

/** ما يصل إليه الدخول: المستودعات (الأحدث تغييراً أولاً)، وأين ثُبّت تطبيق GitHub (فارغة للرمز الملصوق). */
data class Reachable(val repos: List<RepoInfo>, val installations: List<Installation> = emptyList())

class HttpRequest(val method: String, val url: String, val headers: Map<String, String>, val body: String? = null)

/** @param headers بأسماء صغيرة الأحرف. */
class HttpResponse(val status: Int, val headers: Map<String, String>, val body: String)

/** طبقة النقل: مفصولة ليُختبر العميل على JVM وليبقى بلا مكتبات إضافية. لا تتبع التحويلات (3xx) بنفسها. */
fun interface HttpTransport {
    @Throws(IOException::class)
    fun execute(request: HttpRequest): HttpResponse
}

/** نقل فوق HttpURLConnection، يعمل على JVM وعلى Android. */
class UrlConnectionTransport(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) : HttpTransport {
    override fun execute(request: HttpRequest): HttpResponse {
        val conn = URL(request.url).openConnection() as HttpURLConnection
        try {
            try {
                conn.requestMethod = request.method
            } catch (e: java.net.ProtocolException) {
                // HttpURLConnection في JVM لا يعرف PATCH (أندرويد يعرفه): سطح المكتب يضع نقلاً يعرفه
                val other = fallback ?: throw e
                return other.execute(request)
            }
            conn.connectTimeout = connectTimeoutMs
            conn.readTimeout = readTimeoutMs
            // التحويل إلى خادم آخر كان سيحمل ترويسة Authorization معه: العميل يقرّر
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            request.headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (request.body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(request.body.toByteArray()) }
            }
            val status = conn.responseCode
            val stream = if (status >= 400) conn.errorStream else conn.inputStream
            val body = stream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            val headers = conn.headerFields
                .filterKeys { it != null }
                .map { (k, v) -> k.lowercase(Locale.ROOT) to v.joinToString(", ") }
                .toMap()
            return HttpResponse(status, headers, body)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        /**
         * نقل لما لا يعرفه HttpURLConnection من الطرق (PATCH في JVM، لتعديل gist في P4.52). يضعه سطح المكتب عند
         * التشغيل (java.net.http)، والاختبارات؛ أندرويد لا يحتاجه.
         */
        @Volatile
        var fallback: HttpTransport? = null
    }
}

/**
 * عميل واجهة GitHub REST بما يحتاجه التطبيق فقط.
 * الرمز يُرسَل إلى [GitHubEndpoints.apiBase] وحده: أي تحويل إلى خادم آخر يُرفض.
 */
class GitHubApi(
    private val token: String,
    private val endpoints: GitHubEndpoints = GitHubEndpoints(),
    private val transport: HttpTransport = UrlConnectionTransport(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** صاحب الرمز. يُستخدم للتحقق من الرمز عند تسجيل الدخول وعند الشك في صلاحيته. */
    fun user(): Account {
        val res = call("GET", "/user")
        val o = res.json().jsonObject
        val login = o.string("login") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no login", res.status)
        return Account(
            login = login,
            name = o.string("name")?.takeIf { it.isNotBlank() },
            tokenExpiresAt = res.headers["github-authentication-token-expiration"]?.let(::parseExpiry),
            // الترويسة موجودة للرموز الكلاسيكية فقط
            scopes = res.headers["x-oauth-scopes"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() },
        )
    }

    /**
     * المستودعات التي يصل إليها هذا الدخول.
     * دخول تطبيق GitHub ([viaApp]) يصل إلى ما ثُبّت عليه التطبيق فقط، فتُسأل أماكن التثبيت ثم مستودعات كل منها.
     * الرمز الملصوق يُسأل عن مستودعات صاحبه.
     */
    /**
     * اسم المستودع الكامل الآن («owner/name»): مستودع أُعيدت تسميته أو نُقل يحوّل GitHub طلبه إلى اسمه الجديد
     * (P4.47).
     */
    fun fullName(repo: RemoteIdentity): String =
        (call("GET", repo.apiPath).json() as? JsonObject)?.string("full_name")?.takeIf { '/' in it }
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no full_name")

    fun reachable(viaApp: Boolean): Reachable {
        if (!viaApp) return Reachable(sorted(pages("/user/repos?sort=pushed").mapNotNull(::repoInfo)))
        val installations = pages("/user/installations", "installations").mapNotNull { o ->
            Installation(
                id = o.long("id") ?: return@mapNotNull null,
                account = (o["account"] as? JsonObject)?.string("login").orEmpty(),
                allRepos = o.string("repository_selection") == "all",
            )
        }
        val repos = installations.flatMap { pages("/user/installations/${it.id}/repositories", "repositories").mapNotNull(::repoInfo) }
        return Reachable(sorted(repos.distinctBy { it.fullName.lowercase(Locale.ROOT) }), installations)
    }

    private fun sorted(repos: List<RepoInfo>) = repos.sortedByDescending { it.pushedAt ?: 0 }

    private fun repoInfo(o: JsonObject): RepoInfo? {
        val fullName = o.string("full_name")?.takeIf { '/' in it } ?: return null
        return RepoInfo(
            fullName = fullName,
            private = (o["private"] as? JsonPrimitive)?.contentOrNull == "true",
            cloneUrl = o.string("clone_url")?.takeIf { it.isNotBlank() } ?: "https://${endpoints.gitHost}/$fullName.git",
            defaultBranch = o.string("default_branch")?.takeIf { it.isNotBlank() },
            description = o.string("description")?.takeIf { it.isNotBlank() },
            pushedAt = o.string("pushed_at")?.let(::parseTime),
        )
    }

    /** الـ Pull Request المفتوح الذي فرعه [branch] في المستودع نفسه، أو null. */
    fun openPull(repo: RemoteIdentity, branch: String): PullRef? {
        val head = URLEncoder.encode("${repo.owner}:$branch", "UTF-8")
        val list = call("GET", "${repo.apiPath}/pulls?state=open&per_page=1&head=$head").json() as? JsonArray
        val o = list?.firstOrNull() as? JsonObject ?: return null
        return PullRef(o.int("number") ?: return null, o.string("html_url").orEmpty())
    }

    /**
     * تعليق مراجعة على سطور من ملف في Pull Request. السطور من نسخة [commit] (الجهة الجديدة من المقارنة).
     * GitHub يرفضه بـ 422 إن لم تكن السطور ضمن ما غيّره الـ Pull Request.
     */
    fun createReviewComment(repo: RemoteIdentity, pull: Int, commit: String, path: String, range: LineRange, body: String): Posted {
        val payload = buildJsonObject {
            put("body", body)
            put("commit_id", commit)
            put("path", path)
            put("line", range.lineEnd)
            put("side", "RIGHT")
            if (range.count > 1) {
                put("start_line", range.line)
                put("start_side", "RIGHT")
            }
        }
        return posted(call("POST", "${repo.apiPath}/pulls/$pull/comments", payload), pull)
    }

    /**
     * مراجعة واحدة بتعليقات عدة على الـ Pull Request (event=COMMENT: تعليقات بلا موافقة ولا طلب تعديل)،
     * كلها على [commit]. يرفضها GitHub بـ 422 كلها إن لم يكن سطر منها ضمن ما غيّره الـ Pull Request.
     * [Posted.id] معرّف المراجعة.
     */
    fun createReview(repo: RemoteIdentity, pull: Int, commit: String, items: List<ReviewItem>): Posted {
        val payload = buildJsonObject {
            put("commit_id", commit)
            put("event", "COMMENT")
            put("comments", buildJsonArray {
                for (i in items) add(buildJsonObject {
                    put("path", i.path)
                    put("body", i.body)
                    put("line", i.range.lineEnd)
                    put("side", "RIGHT")
                    if (i.range.count > 1) {
                        put("start_line", i.range.line)
                        put("start_side", "RIGHT")
                    }
                })
            })
        }
        return posted(call("POST", "${repo.apiPath}/pulls/$pull/reviews", payload), pull)
    }

    /** تعليقات مراجعة بعينها (لمعرفة معرّف كل تعليق أُرسل ضمنها). */
    fun reviewCommentsOf(repo: RemoteIdentity, pull: Int, review: Long): List<ReviewCommentMade> =
        pages("${repo.apiPath}/pulls/$pull/reviews/$review/comments").mapNotNull { o ->
            ReviewCommentMade(o.long("id") ?: return@mapNotNull null, o.string("path").orEmpty(), o.string("body").orEmpty(), o.string("html_url").orEmpty())
        }

    /**
     * تعليقات المراجعة على Pull Request، على الجهة الجديدة من المقارنة. ما كان على سطر محذوف
     * (الجهة القديمة) أو على الملف كله لا يُعاد: لا سطر له في النسخة المعروضة.
     */
    fun reviewComments(repo: RemoteIdentity, pull: Int): List<RemoteComment> {
        val all = pages("${repo.apiPath}/pulls/$pull/comments")
        // الردّ يحمل موضع أول تعليق في نقاشه
        val roots = all.filter { it.long("in_reply_to_id") == null }.mapNotNull { o -> reviewComment(o, pull, null)?.let { it.id to it } }.toMap()
        return all.mapNotNull { o ->
            val replyTo = o.long("in_reply_to_id") ?: return@mapNotNull roots[o.long("id")]
            val root = roots[replyTo] ?: return@mapNotNull null
            reviewComment(o, pull, root)
        }
    }

    private fun reviewComment(o: JsonObject, pull: Int, root: RemoteComment?): RemoteComment? {
        val id = o.long("id") ?: return null
        val author = (o["user"] as? JsonObject)?.string("login").orEmpty()
        val body = o.string("body").orEmpty()
        val at = o.string("created_at")?.let(::parseTime) ?: 0
        val url = o.string("html_url").orEmpty()
        if (root != null) return root.copy(id = id, author = author, body = body, createdAt = at, url = url, replyTo = root.id)
        if (o.string("side") == "LEFT") return null
        val path = o.string("path") ?: return null
        fun anchor(commit: String?, start: Int?, end: Int?): Anchor? {
            if (commit == null || end == null || end < 1) return null
            // بداية على الجهة القديمة: يبقى آخر سطر وحده
            val first = start?.takeIf { it in 1..end && o.string("start_side") != "LEFT" } ?: end
            return Anchor(commit, first, end)
        }
        val current = anchor(o.string("commit_id"), o.int("start_line"), o.int("line"))
        val original = anchor(o.string("original_commit_id"), o.int("original_start_line"), o.int("original_line"))
        val first = original ?: current ?: return null
        return RemoteComment(
            id = id, target = CommentTarget.REVIEW, path = path, anchor = first, current = current?.takeIf { it != first },
            author = author, body = body, createdAt = at, url = url, pull = pull,
        )
    }

    /** ردّ في نقاش مراجعة. [comment] أول تعليق في النقاش: GitHub لا يقبل الردّ على ردّ. */
    fun replyToReviewComment(repo: RemoteIdentity, pull: Int, comment: Long, body: String): Posted {
        val payload = buildJsonObject { put("body", body) }
        return posted(call("POST", "${repo.apiPath}/pulls/$pull/comments/$comment/replies", payload), pull)
    }

    /**
     * الـ Issues في المستودع، الأحدث تحديثاً أولاً، مفتوحها ومغلقها. الـ Pull Requests تعيدها واجهة GitHub
     * في القائمة نفسها فتُستبعد هنا: تعليقاتها العامة تُقرأ بـ [issueComments].
     */
    fun issues(repo: RemoteIdentity): List<RawIssue> =
        pages("${repo.apiPath}/issues?state=all&sort=updated&direction=desc").mapNotNull { o ->
            if (o["pull_request"] != null) return@mapNotNull null
            RawIssue(
                id = o.long("id") ?: return@mapNotNull null,
                number = o.int("number") ?: return@mapNotNull null,
                title = o.string("title").orEmpty(),
                body = o.string("body").orEmpty(),
                author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
                createdAt = o.string("created_at")?.let(::parseTime) ?: 0,
                url = o.string("html_url").orEmpty(),
                closed = o.string("state") == "closed",
                comments = o.int("comments") ?: 0,
            )
        }

    /** تعليقات Issue، أو المحادثة العامة لـ Pull Request (GitHub يرقّمها بالرقم نفسه). غير تعليقات المراجعة على السطور. */
    fun issueComments(repo: RemoteIdentity, number: Int): List<RawIssueComment> =
        pages("${repo.apiPath}/issues/$number/comments").mapNotNull { o ->
            RawIssueComment(
                id = o.long("id") ?: return@mapNotNull null,
                author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
                body = o.string("body").orEmpty(),
                createdAt = o.string("created_at")?.let(::parseTime) ?: 0,
                url = o.string("html_url").orEmpty(),
            )
        }

    /** تعليق جديد على Issue أو على محادثة Pull Request. */
    fun createIssueComment(repo: RemoteIdentity, number: Int, body: String): Posted =
        posted(call("POST", "${repo.apiPath}/issues/$number/comments", buildJsonObject { put("body", body) }), number)

    // ───────── الـ Issues والـ Pull Requests: قوائمها وصفحاتها داخل التطبيق ─────────

    /**
     * صفحة من الـ Issues أو الـ Pull Requests، المفتوحة أو المغلقة، الأحدث تحديثاً أولاً. بكلمات بحث تُسأل
     * واجهة البحث في GitHub عن المستودع نفسه، وإلا تُقرأ القائمة نفسها.
     */
    fun items(repo: RemoteIdentity, pulls: Boolean, closed: Boolean, words: String = "", page: Int = 1): ItemPage {
        val state = if (closed) "closed" else "open"
        if (words.isNotBlank()) {
            val q = URLEncoder.encode(GitHubLinks.searchQuery(repo, pulls, closed, words), "UTF-8")
            val o = call("GET", "/search/issues?q=$q&sort=updated&order=desc&per_page=$ITEMS_PER_PAGE&page=$page").json() as? JsonObject
                ?: return ItemPage(emptyList(), false)
            val list = (o["items"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::issueItem) }
            val total = o.int("total_count") ?: list.size
            return ItemPage(list, page * ITEMS_PER_PAGE < total && list.isNotEmpty())
        }
        val path = if (pulls) "${repo.apiPath}/pulls" else "${repo.apiPath}/issues"
        val raw = (call("GET", "$path?state=$state&sort=updated&direction=desc&per_page=$ITEMS_PER_PAGE&page=$page").json() as? JsonArray)
            .orEmpty().mapNotNull { it as? JsonObject }
        // قائمة الـ Issues تعيد الـ Pull Requests معها (بالمفتاح pull_request): تُستبعد
        val list = if (pulls) raw.mapNotNull(::pullItem) else raw.filter { it["pull_request"] == null }.mapNotNull(::issueItem)
        return ItemPage(list, raw.size >= ITEMS_PER_PAGE)
    }

    /** Issue أو Pull Request برقمه (GitHub يرقّمهما معاً): للـ Pull Request فرعاه وأعداد ما غيّره. */
    fun item(repo: RemoteIdentity, number: Int): GitHubItem {
        val o = call("GET", "${repo.apiPath}/issues/$number").json() as? JsonObject
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not an issue")
        val issue = issueItem(o) ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not an issue")
        if (!issue.pull) return issue
        val p = call("GET", "${repo.apiPath}/pulls/$number").json() as? JsonObject ?: return issue
        // تسميات الـ Pull Request وعدد تعليقات محادثته من صفحته كـ Issue
        return pullItem(p)?.copy(labels = issue.labels, comments = issue.comments) ?: issue
    }

    /** محادثة [item]: تعليقاتها العامة، وللـ Pull Request مراجعاته وتعليقاتها على السطور. */
    fun conversation(repo: RemoteIdentity, item: GitHubItem): List<ItemEntry> {
        val comments = issueComments(repo, item.number).map { ItemEntry(TalkKind.COMMENT, it.id, it.author, it.body, it.createdAt, it.url) }
        if (!item.pull) return comments
        val reviews = pages("${repo.apiPath}/pulls/${item.number}/reviews").mapNotNull { o ->
            ItemEntry(
                kind = TalkKind.REVIEW,
                id = o.long("id") ?: return@mapNotNull null,
                author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
                body = o.string("body").orEmpty(),
                at = o.string("submitted_at")?.let(::parseTime) ?: 0,
                url = o.string("html_url").orEmpty(),
                reviewState = o.string("state"),
            )
        }
        val lines = pages("${repo.apiPath}/pulls/${item.number}/comments").mapNotNull { o ->
            ItemEntry(
                kind = TalkKind.REVIEW_COMMENT,
                id = o.long("id") ?: return@mapNotNull null,
                author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
                body = o.string("body").orEmpty(),
                at = o.string("created_at")?.let(::parseTime) ?: 0,
                url = o.string("html_url").orEmpty(),
                path = o.string("path"),
                line = o.int("line") ?: o.int("original_line"),
                replyTo = o.long("in_reply_to_id"),
            )
        }
        return comments + reviews + lines
    }

    private fun labels(o: JsonObject): List<String> =
        (o["labels"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.string("name") ?: (it as? JsonPrimitive)?.contentOrNull }

    /** عنصر من قائمة الـ Issues أو من البحث (والـ Pull Request فيهما بالمفتاح pull_request). */
    private fun issueItem(o: JsonObject): GitHubItem? {
        val number = o.int("number") ?: return null
        val pr = o["pull_request"] as? JsonObject
        val merged = pr?.string("merged_at") != null
        return GitHubItem(
            number = number,
            pull = pr != null,
            title = o.string("title").orEmpty(),
            body = o.string("body").orEmpty(),
            author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
            createdAt = o.string("created_at")?.let(::parseTime) ?: 0,
            updatedAt = o.string("updated_at")?.let(::parseTime) ?: o.string("created_at")?.let(::parseTime) ?: 0,
            url = o.string("html_url").orEmpty(),
            state = when {
                merged -> ItemState.MERGED
                o.string("state") == "closed" -> ItemState.CLOSED
                else -> ItemState.OPEN
            },
            draft = o.string("draft") == "true",
            comments = o.int("comments") ?: 0,
            labels = labels(o),
        )
    }

    /** Pull Request من قائمة الـ Pull Requests أو من صفحته. */
    private fun pullItem(o: JsonObject): GitHubItem? {
        val number = o.int("number") ?: return null
        val head = o["head"] as? JsonObject
        val base = o["base"] as? JsonObject
        fun repoName(side: JsonObject?) = ((side?.get("repo") as? JsonObject)?.string("full_name"))?.lowercase(Locale.ROOT)
        return GitHubItem(
            number = number,
            pull = true,
            title = o.string("title").orEmpty(),
            body = o.string("body").orEmpty(),
            author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
            createdAt = o.string("created_at")?.let(::parseTime) ?: 0,
            updatedAt = o.string("updated_at")?.let(::parseTime) ?: o.string("created_at")?.let(::parseTime) ?: 0,
            url = o.string("html_url").orEmpty(),
            state = when {
                o.string("merged_at") != null -> ItemState.MERGED
                o.string("state") == "closed" -> ItemState.CLOSED
                else -> ItemState.OPEN
            },
            draft = o.string("draft") == "true",
            comments = o.int("comments") ?: 0,
            labels = labels(o),
            head = head?.string("ref"),
            base = base?.string("ref"),
            headSha = head?.string("sha"),
            baseSha = base?.string("sha"),
            // مستودع الفرع حُذف (null) أو غير مستودع الهدف
            fromFork = head != null && repoName(head) != repoName(base),
            changedFiles = o.int("changed_files"),
            additions = o.int("additions"),
            deletions = o.int("deletions"),
        )
    }

    /** التعليقات على commit. */
    fun commitComments(repo: RemoteIdentity, sha: String): List<RawCommitComment> =
        pages("${repo.apiPath}/commits/$sha/comments").mapNotNull { rawCommitComment(it) }

    /** كل تعليقات الـ commits في المستودع، على أي commit كانت، ولو لم يكتبها المستخدم. */
    fun repoCommitComments(repo: RemoteIdentity): List<RawCommitComment> =
        pages("${repo.apiPath}/comments").mapNotNull { rawCommitComment(it) }

    private fun rawCommitComment(o: JsonObject): RawCommitComment? {
        val id = o.long("id") ?: return null
        val sha = o.string("commit_id") ?: return null
        return RawCommitComment(
            id = id,
            sha = sha,
            path = o.string("path"),
            position = o.int("position"),
            line = o.int("line"),
            author = (o["user"] as? JsonObject)?.string("login").orEmpty(),
            body = o.string("body").orEmpty(),
            createdAt = o.string("created_at")?.let(::parseTime) ?: 0,
            url = o.string("html_url").orEmpty(),
        )
    }

    /**
     * قائمة من عدة صفحات، بحدّ أعلى: نقاشات مستودع وثائق ومستودعات حساب لا تبلغه.
     * @param key اسم الحقل الذي فيه القائمة حين يعيد GitHub كائناً لا قائمة.
     */
    private fun pages(path: String, key: String? = null): List<JsonObject> {
        val all = ArrayList<JsonObject>()
        val join = if ('?' in path) '&' else '?'
        for (page in 1..MAX_LIST_PAGES) {
            val answer = call("GET", "$path${join}per_page=$LIST_PER_PAGE&page=$page").json()
            val array = if (key == null) answer as? JsonArray else (answer as? JsonObject)?.get(key) as? JsonArray
            val list = array.orEmpty().mapNotNull { it as? JsonObject }
            all += list
            if (list.size < LIST_PER_PAGE) break
        }
        return all
    }

    /** ما غيّره commit في ملف، بصيغة diff كما يحسبها GitHub؛ null إن لم يغيّر الملف أو كان التغيير أكبر من أن يُعرض. */
    fun commitPatch(repo: RemoteIdentity, sha: String, path: String): String? {
        for (page in 1..MAX_FILE_PAGES) {
            val o = call("GET", "${repo.apiPath}/commits/$sha?per_page=$FILES_PER_PAGE&page=$page").json() as? JsonObject ?: return null
            val files = (o["files"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            files.firstOrNull { it.string("filename") == path }?.let { return it.string("patch") }
            if (files.size < FILES_PER_PAGE) return null
        }
        return null
    }

    /** تعليق على commit عند سطر من diff ملف فيه ([position] يبدأ من 1 بعد أول @@). */
    fun createCommitComment(repo: RemoteIdentity, sha: String, path: String, position: Int, body: String): Posted {
        val payload = buildJsonObject {
            put("body", body)
            put("path", path)
            put("position", position)
        }
        return posted(call("POST", "${repo.apiPath}/commits/$sha/comments", payload), null)
    }

    fun createIssue(repo: RemoteIdentity, title: String, body: String): Posted {
        val payload = buildJsonObject {
            put("title", title)
            put("body", body)
        }
        val res = call("POST", "${repo.apiPath}/issues", payload)
        return posted(res, (res.json() as? JsonObject)?.int("number"))
    }

    // ───────── إضافة ملفات إلى المستودع (P4.55): commit واحد عبر Git Data API، مباشرة أو في Pull Request ─────────

    /** ما للمستخدم في المستودع: الكتابة فيه (push)، وفرعه الافتراضي. */
    fun access(repo: RemoteIdentity): RepoAccess {
        val o = call("GET", repo.apiPath).json() as? JsonObject ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a repository")
        val push = ((o["permissions"] as? JsonObject)?.get("push") as? JsonPrimitive)?.contentOrNull == "true"
        return RepoAccess(canPush = push, defaultBranch = o.string("default_branch"), webUrl = o.string("html_url"))
    }

    // ───────── طلب سحب من نسخة متفرعة (P4.56): لمن لا يكتب في المستودع ─────────

    /**
     * نسخة [login] المتفرعة من [repo]، أو null إن لم تكن له. تُطلب أولاً باسم المستودع نفسه في حسابه، ثم في
     * قائمة نسخ [repo] (نسخة سُمّيت باسم آخر). نسخة من نسخة في الشبكة نفسها تصلح كذلك: منها يُفتح طلب السحب.
     */
    fun forkOf(repo: RemoteIdentity, login: String): ForkInfo? {
        val direct = try {
            call("GET", RemoteIdentity(repo.host, login, repo.name).apiPath).json() as? JsonObject
        } catch (e: GitHubException) {
            if (e.kind != GitHubErrorKind.NOT_FOUND) throw e
            null
        }
        direct?.let { o -> if (forkFrom(o, repo)) return forkInfo(o, repo.host) }
        // القائمة لا تحمل الأصل، فكل ما فيها نسخة من [repo] نفسه
        return pages("${repo.apiPath}/forks?sort=newest")
            .firstOrNull { (it["owner"] as? JsonObject)?.string("login").equals(login, ignoreCase = true) }
            ?.let { forkInfo(it, repo.host) }
    }

    /**
     * ينشئ نسخة متفرعة من [repo] في حساب صاحب الدخول، أو يعيد نسخته الموجودة. ينشئها GitHub في الخلفية: قد لا
     * تُكتب ملفاتها إلا بعد قليل. يرفضه GitHub لرمز دقيق أو تطبيق بلا صلاحية Administration: write.
     */
    fun createFork(repo: RemoteIdentity): ForkInfo {
        val o = call("POST", "${repo.apiPath}/forks", buildJsonObject { put("default_branch_only", false) }).json() as? JsonObject
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a repository")
        return forkInfo(o, repo.host)
    }

    private fun forkFrom(o: JsonObject, upstream: RemoteIdentity): Boolean {
        if ((o["fork"] as? JsonPrimitive)?.contentOrNull != "true") return false
        val wanted = "${upstream.owner}/${upstream.name}"
        return listOf("parent", "source").any { (o[it] as? JsonObject)?.string("full_name").equals(wanted, ignoreCase = true) }
    }

    private fun forkInfo(o: JsonObject, host: String): ForkInfo {
        val full = o.string("full_name")?.takeIf { it.count { c -> c == '/' } == 1 }
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a repository")
        // نسخة المستخدم يكتب فيها ما لم يقل GitHub غير ذلك (القائمة لا تحمل الصلاحيات دائماً)
        val push = ((o["permissions"] as? JsonObject)?.get("push") as? JsonPrimitive)?.contentOrNull != "false"
        return ForkInfo(RemoteIdentity(host, full.substringBefore('/'), full.substringAfter('/')), push, o.string("html_url"))
    }

    /** هل الفرع محمي (قد يرفض GitHub تحريكه مباشرة)؟ */
    fun branchProtected(repo: RemoteIdentity, branch: String): Boolean {
        val o = call("GET", "${repo.apiPath}/branches/${segment(branch)}").json() as? JsonObject
        return (o?.get("protected") as? JsonPrimitive)?.contentOrNull == "true"
    }

    /** آخر commit على الفرع الآن. */
    fun branchHead(repo: RemoteIdentity, branch: String): String {
        val o = call("GET", "${repo.apiPath}/git/ref/heads/${refPath(branch)}").json() as? JsonObject
        return (o?.get("object") as? JsonObject)?.string("sha") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no commit")
    }

    /** شجرة الـ commit [sha]. */
    fun commitTree(repo: RemoteIdentity, sha: String): String {
        val o = call("GET", "${repo.apiPath}/git/commits/${hex(sha)}").json() as? JsonObject
        return (o?.get("tree") as? JsonObject)?.string("sha") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no tree")
    }

    /** معرّف الملف [path] في الـ commit [ref]، أو null إن لم يكن فيه. */
    fun fileId(repo: RemoteIdentity, path: String, ref: String): String? = try {
        val o = call("GET", "${repo.apiPath}/contents/${path.split('/').joinToString("/") { segment(it) }}?ref=${segment(ref)}").json()
        // مجلد بهذا الاسم: قائمة لا ملف
        (o as? JsonObject)?.takeIf { it.string("type") == "file" }?.string("sha")
    } catch (e: GitHubException) {
        if (e.kind == GitHubErrorKind.NOT_FOUND) null else throw e
    }

    /** محتوى ملف (أي نوع) في المستودع، ومعرّفه. */
    fun createBlob(repo: RemoteIdentity, bytes: ByteArray): String {
        val payload = buildJsonObject {
            put("content", java.util.Base64.getEncoder().encodeToString(bytes))
            put("encoding", "base64")
        }
        return (call("POST", "${repo.apiPath}/git/blobs", payload).json() as? JsonObject)?.string("sha")
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no blob")
    }

    /** شجرة [base] وفيها [files] (مسار → معرّف المحتوى)، جديدةً أو مكان القديمة. */
    fun createTree(repo: RemoteIdentity, base: String, files: Map<String, String>): String {
        val payload = buildJsonObject {
            put("base_tree", hex(base))
            put("tree", buildJsonArray {
                files.forEach { (path, blob) ->
                    add(buildJsonObject {
                        put("path", path)
                        put("mode", "100644")
                        put("type", "blob")
                        put("sha", hex(blob))
                    })
                }
            })
        }
        return (call("POST", "${repo.apiPath}/git/trees", payload).json() as? JsonObject)?.string("sha")
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no tree")
    }

    /** commit بالشجرة [tree] بعد [parent]؛ كاتبه صاحب الدخول. */
    fun createCommit(repo: RemoteIdentity, message: String, tree: String, parent: String): String {
        val payload = buildJsonObject {
            put("message", message)
            put("tree", hex(tree))
            put("parents", buildJsonArray { add(hex(parent)) })
        }
        return (call("POST", "${repo.apiPath}/git/commits", payload).json() as? JsonObject)?.string("sha")
            ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no commit")
    }

    /** يحرّك الفرع إلى [sha] بلا قوة: GitHub يرفضه إن لم يكن [sha] بعد رأسه (تغيّر الفرع في الأثناء). */
    fun moveBranch(repo: RemoteIdentity, branch: String, sha: String) {
        val payload = buildJsonObject {
            put("sha", hex(sha))
            put("force", false)
        }
        call("PATCH", "${repo.apiPath}/git/refs/heads/${refPath(branch)}", payload)
    }

    /** فرع جديد عند [sha]. */
    fun createBranch(repo: RemoteIdentity, branch: String, sha: String) {
        val payload = buildJsonObject {
            put("ref", "refs/heads/$branch")
            put("sha", hex(sha))
        }
        call("POST", "${repo.apiPath}/git/refs", payload)
    }

    /**
     * Pull Request من الفرع [head] إلى [base]: في المستودع نفسه، أو «owner:branch» من نسخة متفرعة (P4.56)، ومعه
     * [maintainerCanModify] ليعدّل أصحاب المستودع الفرع قبل الدمج.
     */
    fun createPull(repo: RemoteIdentity, title: String, head: String, base: String, body: String, maintainerCanModify: Boolean? = null): Posted {
        val payload = buildJsonObject {
            put("title", title)
            put("head", head)
            put("base", base)
            put("body", body)
            maintainerCanModify?.let { put("maintainer_can_modify", it) }
        }
        val res = call("POST", "${repo.apiPath}/pulls", payload)
        return posted(res, (res.json() as? JsonObject)?.int("number"))
    }

    /** اسم فرع في مسار: أجزاؤه مرمَّزة، والفواصل باقية. */
    private fun refPath(branch: String): String = branch.split('/').joinToString("/") { segment(it) }

    private fun hex(sha: String): String {
        if (!SHA.matches(sha)) throw GitHubException(GitHubErrorKind.INVALID, "Not a git object id")
        return sha
    }

    // ───────── gist (P4.52): ملاحظات مشفّرة تُزامَن وتُشارَك بلا commits ─────────

    /** gists المستخدم كلها (العامة والسرية)، بأسماء ملفاتها. */
    fun gists(): List<GistSummary> = pages("/gists").mapNotNull { o ->
        val id = o.string("id") ?: return@mapNotNull null
        GistSummary(id, o.string("description"), (o["files"] as? JsonObject)?.keys.orEmpty(), o.string("html_url").orEmpty())
    }

    /** gist بملفاته؛ السرّي يُقرأ بمعرّفه، حتى بلا رمز. */
    fun gist(id: String): Gist = gistOf(call("GET", "/gists/${gistId(id)}"))

    /** gist سرّي جديد ([public] false): لا يظهر في البحث ولا في صفحة صاحبه، ويقرؤه من يعرف رابطه. */
    fun createGist(description: String, files: Map<String, String>, public: Boolean = false): Gist {
        val payload = buildJsonObject {
            put("description", description)
            put("public", public)
            put("files", buildJsonObject { files.forEach { (name, text) -> put(name, buildJsonObject { put("content", text) }) } })
        }
        return gistOf(call("POST", "/gists", payload))
    }

    /** يغيّر ملفات gist: نص جديد لكل اسم، وnull يحذف الملف. ما لم يُذكر يبقى كما هو. */
    fun updateGist(id: String, files: Map<String, String?>, description: String? = null): Gist {
        val payload = buildJsonObject {
            description?.let { put("description", it) }
            put("files", buildJsonObject {
                files.forEach { (name, text) -> put(name, if (text == null) JsonNull else buildJsonObject { put("content", text) }) }
            })
        }
        return gistOf(call("PATCH", "/gists/${gistId(id)}", payload))
    }

    fun deleteGist(id: String) {
        call("DELETE", "/gists/${gistId(id)}")
    }

    /**
     * يضع [files] (اسم → نص) في gist (P4.56): جديد إن كان [id] null ([public] له وحده)، وإلا يعدّل الموجود فيبقى
     * ما لم يُذكر من ملفاته كما هو. الجواب يُقرأ بلا نصوص الملفات.
     */
    fun saveGist(id: String?, description: String?, files: Map<String, String>, public: Boolean = false): GistRef {
        val payload = buildJsonObject {
            description?.let { put("description", it) }
            if (id == null) put("public", public)
            put("files", buildJsonObject { files.forEach { (name, text) -> put(name, buildJsonObject { put("content", text) }) } })
        }
        val res = if (id == null) call("POST", "/gists", payload) else call("PATCH", "/gists/${gistId(id)}", payload)
        val o = res.json() as? JsonObject
        val got = o?.string("id") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a gist", res.status)
        return GistRef(
            got, (o["owner"] as? JsonObject)?.string("login"), o.string("html_url").orEmpty(),
            (o["public"] as? JsonPrimitive)?.contentOrNull == "true", (o["files"] as? JsonObject)?.keys.orEmpty(),
        )
    }

    private fun gistId(id: String): String {
        if (!GIST_ID.matches(id)) throw GitHubException(GitHubErrorKind.INVALID, "Not a gist id")
        return id
    }

    private fun gistOf(res: HttpResponse): Gist {
        val o = res.json() as? JsonObject ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a gist", res.status)
        val id = o.string("id") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not a gist", res.status)
        val files = (o["files"] as? JsonObject).orEmpty().mapNotNull { (name, v) ->
            val f = v as? JsonObject ?: return@mapNotNull null
            if ((f["truncated"] as? JsonPrimitive)?.contentOrNull == "true") {
                throw GitHubException(GitHubErrorKind.INVALID, "The gist file $name is too large to read", res.status)
            }
            name to (f.string("content") ?: return@mapNotNull null)
        }.toMap()
        val owner = (o["owner"] as? JsonObject)?.string("login")
        return Gist(id, o.string("description"), owner, o.string("html_url").orEmpty(), files, o.string("updated_at")?.let(::parseTime))
    }

    private fun posted(res: HttpResponse, number: Int?): Posted {
        val o = res.json() as? JsonObject
        val url = o?.string("html_url") ?: throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer has no link", res.status)
        return Posted(url, number, o.long("id"))
    }

    private val RemoteIdentity.apiPath: String get() = "/repos/${segment(owner)}/${segment(name)}"

    private fun segment(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

    private fun call(method: String, path: String, body: JsonElement? = null): HttpResponse {
        var url = endpoints.apiBase + path
        val headers = buildMap {
            // بلا رمز (لا حساب): واجهة GitHub العامة تجيب عن المستودعات العامة بحدّ أدنى من الطلبات
            if (token.isNotBlank()) put("Authorization", "Bearer $token")
            put("Accept", "application/vnd.github+json")
            put("X-GitHub-Api-Version", API_VERSION)
            put("User-Agent", USER_AGENT)
            if (body != null) put("Content-Type", "application/json; charset=utf-8")
        }
        repeat(MAX_REDIRECTS + 1) {
            val res = try {
                transport.execute(HttpRequest(method, url, headers, body?.toString()))
            } catch (e: GitHubException) {
                throw e
            } catch (e: IOException) {
                throw GitHubException(GitHubErrorKind.NETWORK, e.message ?: e.javaClass.simpleName, cause = e)
            }
            if (res.status !in 300..399 || res.status == 304) return check(res)
            // مستودع أُعيدت تسميته: GitHub يحوّل داخل الخادم نفسه. غير ذلك لا يُتبع
            val next = res.headers["location"]?.let { runCatching { URI(url).resolve(it).toString() }.getOrNull() }
            if (next == null || !sameOrigin(next, endpoints.apiBase)) {
                throw GitHubException(GitHubErrorKind.INVALID, "Redirect to another server refused", res.status)
            }
            url = next
        }
        throw GitHubException(GitHubErrorKind.INVALID, "Too many redirects")
    }

    private fun check(res: HttpResponse): HttpResponse {
        if (res.status in 200..299) return res
        val message = runCatching { res.json().jsonObject.string("message") }.getOrNull() ?: "HTTP ${res.status}"
        val limited = res.status == 429 ||
            (res.status == 403 && (res.headers["x-ratelimit-remaining"] == "0" || res.headers.containsKey("retry-after")))
        val kind = when {
            limited -> GitHubErrorKind.RATE_LIMITED
            res.status == 401 -> GitHubErrorKind.UNAUTHORIZED
            res.status == 403 -> GitHubErrorKind.FORBIDDEN
            res.status == 404 || res.status == 410 -> GitHubErrorKind.NOT_FOUND
            res.status >= 500 -> GitHubErrorKind.SERVER
            else -> GitHubErrorKind.INVALID
        }
        val retryAt = if (!limited) null else {
            res.headers["retry-after"]?.toLongOrNull()?.let { System.currentTimeMillis() + it * 1000 }
                ?: res.headers["x-ratelimit-reset"]?.toLongOrNull()?.let { it * 1000 }
        }
        throw GitHubException(kind, message, res.status, res.headers["x-accepted-github-permissions"], retryAt)
    }

    private fun HttpResponse.json(): JsonElement = try {
        json.parseToJsonElement(body)
    } catch (e: Exception) {
        throw GitHubException(GitHubErrorKind.INVALID, "GitHub's answer is not JSON", status, cause = e)
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull

    companion object {
        const val API_VERSION = "2022-11-28"
        const val USER_AGENT = "repo-lens-rtl"
        private const val MAX_REDIRECTS = 3
        private const val FILES_PER_PAGE = 100
        private const val MAX_FILE_PAGES = 10
        private const val LIST_PER_PAGE = 100
        private const val MAX_LIST_PAGES = 10
        private const val ITEMS_PER_PAGE = 30
        private val GIST_ID = Regex("[0-9A-Za-z]{1,64}")
        private val SHA = Regex("[0-9a-f]{40}|[0-9a-f]{64}")

        /** وقت بصيغة ISO 8601 كما يكتبه GitHub (2026-12-06T10:00:00Z). */
        internal fun parseTime(text: String): Long? = runCatching { java.time.OffsetDateTime.parse(text.trim()).toInstant().toEpochMilli() }.getOrNull()

        private fun sameOrigin(a: String, b: String): Boolean {
            val x = URI(a)
            val y = URI(b)
            return x.scheme.equals(y.scheme, true) && x.host.equals(y.host, true) && x.port == y.port
        }

        /** GitHub يكتب الموعد مثل "2026-12-31 00:00:00 UTC" أو بإزاحة "+0200". */
        internal fun parseExpiry(text: String): Long? {
            for (pattern in listOf("yyyy-MM-dd HH:mm:ss z", "yyyy-MM-dd HH:mm:ss Z")) {
                runCatching { SimpleDateFormat(pattern, Locale.ROOT).parse(text.trim())?.time }.getOrNull()?.let { return it }
            }
            return null
        }
    }
}
