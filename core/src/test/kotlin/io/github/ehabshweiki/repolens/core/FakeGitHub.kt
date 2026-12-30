package io.github.ehabshweiki.repolens.core

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * خادم GitHub وهمي للاختبارات: واجهة REST تحت /api، ومستودعات git عبر HTTP (بـ git http-backend)
 * تطلب رمز الدخول للمستودعات الخاصة كما يفعل GitHub.
 * يُشغَّل أيضاً وحده (main) ليتصل به التطبيق على المحاكي: انظر docs/testing/README.md.
 */
class FakeGitHub(
    /** مجلد فيه owner/name.git لكل مستودع، أو null لواجهة REST فقط. */
    private val reposRoot: File? = null,
    port: Int = 0,
    anyAddress: Boolean = false,
    private val verbose: Boolean = false,
) : Closeable {
    class User(val login: String, val name: String? = null, val scopes: String? = null, val expires: String? = null)

    class Seen(val method: String, val path: String, val headers: Map<String, String>, val query: String? = null) {
        val authorization: String? get() = headers["authorization"]
    }

    /** الرموز المقبولة وأصحابها. */
    val users = ConcurrentHashMap<String, User>()

    /** المستودعات الخاصة، بصيغة owner/name. */
    val privateRepos: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** مستودعات لا يصل إليها رمز معيّن (رمز دقيق لم يُمنح هذا المستودع). */
    val denied = ConcurrentHashMap<String, Set<String>>()

    /** Pull Request مفتوح: فرعه [head] وهدفه [base]، في المستودع [repo] (owner/name). */
    class Pull(
        val repo: String,
        val number: Int,
        val head: String,
        val base: String,
        val body: String = "",
        val title: String = "Pull $number",
        /** open أو closed، و[merged] لما دُمج منه. */
        val state: String = "open",
        val merged: Boolean = false,
        val login: String = "ana",
        /** مستودع الفرع [head] إن كان نسخة متفرعة (P4.56)، أو null: [repo] نفسه. */
        val headRepo: String? = null,
    )

    /** ما أنشأه التطبيق: review أو commit أو issue، مع ما أُرسل فيه. */
    class Created(val kind: String, val repo: String, val body: JsonObject, val url: String) {
        fun string(key: String): String? = (body[key] as? JsonPrimitive)?.contentOrNull
        fun int(key: String): Int? = (body[key] as? JsonPrimitive)?.intOrNull
    }

    val pulls = CopyOnWriteArrayList<Pull>()

    /** صلاحيات لم تُمنح لرمز دقيق: pull_requests أو issues أو contents. */
    val missing = ConcurrentHashMap<String, Set<String>>()

    /** مستودعات لا يكتب فيها رمز معيّن (permissions.push false)، بصيغة owner/name (P4.55). */
    val readOnly = ConcurrentHashMap<String, Set<String>>()

    /** فروع محمية لا تُحرَّك مباشرة: owner/name:branch (P4.55). */
    val protectedBranches: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** النسخ المتفرعة: owner/name للنسخة → owner/name لأصلها (P4.56). */
    val forks = ConcurrentHashMap<String, String>()

    /** رموز لا ينشئ بها GitHub نسخة متفرعة: رمز دقيق أو تطبيق بلا Administration: write (P4.56). */
    val forkRefused: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** كم محتوى يُرفض في نسخة أُنشئت للتو قبل أن تجهز (P4.56): GitHub ينشئها في الخلفية. */
    @Volatile var forkReadyAfter = 0
    private val notReady = ConcurrentHashMap<String, AtomicInteger>()

    /** مستودعات أُطفئت فيها الـ Issues. */
    val issuesDisabled: MutableSet<String> = ConcurrentHashMap.newKeySet()

    val created = CopyOnWriteArrayList<Created>()

    /** الفروع التي حُرّكت عبر الواجهة: owner/name:branch (P4.55). */
    val moved = CopyOnWriteArrayList<String>()

    /**
     * التعليقات الموجودة «على GitHub» كما تُعاد في القوائم: ما أنشأه أي مستخدم عبر الواجهة، وما يضيفه
     * الاختبار مباشرة. في كل عنصر الحقل _repo، ومع تعليق المراجعة _pull.
     */
    val reviewComments = CopyOnWriteArrayList<JsonObject>()
    val commitComments = CopyOnWriteArrayList<JsonObject>()

    /** الـ Issues (ما أنشأه التطبيق وما يضيفه الاختبار)، والتعليقات عليها وعلى محادثات الـ Pull Requests (_repo و_issue). */
    val issues = CopyOnWriteArrayList<JsonObject>()
    val issueComments = CopyOnWriteArrayList<JsonObject>()

    /** مراجعات الـ Pull Requests «على GitHub» (_repo و_pull). */
    val reviews = CopyOnWriteArrayList<JsonObject>()

    /** يضيف مراجعة على Pull Request كأن شخصاً كتبها: حكمها [state] (APPROVED…) ونصها. */
    fun addReview(repo: String, number: Int, state: String, body: String = "", login: String = "rev", at: String = "2026-01-04T03:04:05Z"): Long {
        val id = ids.incrementAndGet()
        reviews += buildJsonObject {
            put("_repo", repo); put("_pull", "$number"); put("id", id); put("body", body); put("state", state)
            put("html_url", "http://fake/$repo/pull/$number#pullrequestreview-$id")
            putJsonObject("user") { put("login", login) }
            put("submitted_at", at)
        }
        return id
    }

    /** يضيف تعليق مراجعة على سطر كأن شخصاً كتبه، أو رداً عليه ([replyTo]). */
    fun addReviewComment(repo: String, number: Int, path: String, line: Int, body: String, login: String = "rev", replyTo: Long? = null, at: String = "2026-01-05T03:04:05Z"): Long {
        val id = ids.incrementAndGet()
        reviewComments += buildJsonObject {
            put("_repo", repo); put("_pull", "$number"); put("id", id); put("body", body)
            put("path", path); put("line", line); put("original_line", line)
            replyTo?.let { put("in_reply_to_id", it) }
            put("html_url", "http://fake/$repo/pull/$number#discussion_r$id")
            putJsonObject("user") { put("login", login) }
            put("created_at", at)
        }
        return id
    }

    /** يضيف Issue «على GitHub» كأن شخصاً كتبه، ويعيد معرّفه العام. */
    fun addIssue(repo: String, number: Int, title: String, body: String, login: String = "ana", closed: Boolean = false, at: String = "2026-01-02T03:04:05Z"): Long {
        val id = ids.incrementAndGet()
        issues += buildJsonObject {
            put("_repo", repo); put("id", id); put("number", number); put("title", title); put("body", body)
            put("state", if (closed) "closed" else "open")
            put("html_url", "http://fake/$repo/issues/$number")
            putJsonObject("user") { put("login", login) }
            put("created_at", at)
        }
        return id
    }

    /** يضيف تعليقاً على Issue أو على محادثة Pull Request «على GitHub»، ويعيد معرّفه. */
    fun addIssueComment(repo: String, number: Int, body: String, login: String = "bob", at: String = "2026-01-03T03:04:05Z"): Long {
        val id = ids.incrementAndGet()
        val kind = if (pulls.any { it.repo == repo && it.number == number }) "pull" else "issues"
        issueComments += buildJsonObject {
            put("_repo", repo); put("_issue", "$number"); put("id", id); put("body", body)
            put("html_url", "http://fake/$repo/$kind/$number#issuecomment-$id")
            putJsonObject("user") { put("login", login) }
            put("created_at", at)
        }
        return id
    }

    private val ids = AtomicLong(1000)

    // ───────── تسجيل الدخول برمز الجهاز (تطبيق GitHub) ─────────

    /** معرّفات التطبيقات التي يُقبل الدخول بها. */
    val clients: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** طلب دخول ينتظر أن يكتب المستخدم [userCode] «على GitHub»: [approve] أو [deny]. */
    class Device(val deviceCode: String, val userCode: String, val expiresAt: Long) {
        @Volatile var login: String? = null
        @Volatile var denied = false
    }

    val devices = CopyOnWriteArrayList<Device>()

    /** المهلة بين سؤالين كما تُعلن للتطبيق، بالثواني. الخادم لا يفرضها إلا بـ [slowDownOnce]. */
    @Volatile var deviceInterval = 5
    @Volatile var deviceLifetime = 900L

    /** عمر الرمز الصادر بالثواني (8 ساعات عند GitHub)، وعمر رمز التجديد. */
    @Volatile var tokenLifetime = 28_800L
    @Volatile var refreshLifetime = 15_897_600L

    /** السؤال التالي يُجاب بـ slow_down مرة واحدة. */
    @Volatile var slowDownOnce = false

    /** كأن «Enable Device Flow» غير مفعّل في التطبيق المسجَّل. */
    @Volatile var deviceFlowDisabled = false

    /**
     * أين ثُبّت تطبيق GitHub: لكل مستخدم (login) المستودعات التي اختارها. رمز صادر عن تسجيل الدخول
     * لا يصل إلى مستودع خاص إلا إن كان هنا، كما في GitHub.
     */
    val installed = ConcurrentHashMap<String, Set<String>>()

    /** الرمز صادر عن تسجيل الدخول بتطبيق GitHub، لا رمز وصول شخصي. */
    private fun isAppToken(token: String) = expiry.containsKey(token)

    /** هل يصل الرمز إلى المستودع (قراءة)؟ */
    private fun reaches(token: String, user: User, repo: String): Boolean = when {
        repo in denied[token].orEmpty() -> false
        repo !in privateRepos -> true
        isAppToken(token) -> repo in installed[user.login].orEmpty()
        else -> true
    }

    /** كل المستودعات الموجودة في [reposRoot]، بصيغة owner/name. */
    private fun allRepos(): List<String> = reposRoot?.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.flatMap { owner ->
        owner.listFiles().orEmpty().filter { it.isDirectory && it.name.endsWith(".git") }.sortedBy { it.name }.map { "${owner.name}/${it.name.removeSuffix(".git")}" }
    }

    private fun repoJson(repo: String, host: String): JsonObject {
        val dir = File(reposRoot, "$repo.git")
        val branch = git(dir, "symbolic-ref", "--short", "HEAD").second.trim()
        val pushed = git(dir, "log", "-1", "--all", "--format=%cI").second.trim()
        // مستودع bare، أو مجلد عمل (في الاختبارات)
        val description = listOf(File(dir, "description"), File(dir, ".git/description")).firstOrNull { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() && !it.startsWith("Unnamed repository") }
        return buildJsonObject {
            put("id", repo.hashCode().toLong() and 0xfffffff)
            put("name", repo.substringAfter('/'))
            put("full_name", repo)
            put("private", repo in privateRepos)
            put("owner", buildJsonObject { put("login", repo.substringBefore('/')) })
            put("html_url", "http://$host/$repo")
            put("clone_url", "http://$host/$repo.git")
            put("description", description)
            put("default_branch", branch.ifEmpty { "main" })
            if (pushed.isNotEmpty()) put("pushed_at", java.time.OffsetDateTime.parse(pushed).toInstant().toString())
            // نسخة متفرعة: أصلها المباشر (parent)، وأول الشبكة (source)
            put("fork", forks.containsKey(repo))
            forks[repo]?.let { parent ->
                var source = parent
                while (true) source = forks[source] ?: break
                for ((key, value) in listOf("parent" to parent, "source" to source)) {
                    putJsonObject(key) {
                        put("full_name", value)
                        put("html_url", "http://$host/$value")
                        putJsonObject("owner") { put("login", value.substringBefore('/')) }
                    }
                }
            }
        }
    }

    /** اسم لنسخة [login] من [repo]: اسم المستودع، أو «-1» و«-2» إن أخذه مستودع آخر في حسابه، كما في GitHub. */
    private fun forkName(login: String, repo: String): String {
        val name = repo.substringAfter('/')
        var candidate = "$login/$name"
        var n = 0
        while (File(reposRoot, "$candidate.git").exists()) candidate = "$login/$name-${++n}"
        return candidate
    }

    /** أماكن التثبيت لمستخدم: واحد لكل مالك من مالكي المستودعات المختارة، بمعرّف ثابت. */
    private fun installationsOf(user: User): Map<Long, List<String>> =
        installed[user.login].orEmpty().filter { it in allRepos() }.groupBy { it.substringBefore('/') }
            .mapKeys { (owner, _) -> 5000L + (owner.hashCode() and 0xfff) }

    private fun paged(ex: HttpExchange, items: List<JsonObject>): List<JsonObject> {
        val q = query(ex)
        val per = q["per_page"]?.toIntOrNull() ?: 30
        val page = q["page"]?.toIntOrNull() ?: 1
        return items.drop((page - 1) * per).take(per)
    }

    /** قوائم مستودعات الحساب. يعيد false إن لم يكن المسار منها. */
    private fun accountApi(ex: HttpExchange, token: String, user: User, path: String): Boolean {
        if (ex.requestMethod != "GET") return false
        val host = ex.requestHeaders.getFirst("Host")
        val appOnly = """{"message":"You must authenticate with an access token authorized to a GitHub App in order to list installations","documentation_url":"https://docs.github.com/rest"}"""
        if (path == "/user/repos") {
            val repos = allRepos().filter { reaches(token, user, it) && (!isAppToken(token) || it in installed[user.login].orEmpty()) }
            ex.reply(200, JsonArray(paged(ex, repos.map { repoJson(it, host) })).toString())
            return true
        }
        if (path == "/user/installations") {
            if (!isAppToken(token)) return true.also { ex.reply(403, appOnly) }
            val all = installationsOf(user).map { (id, repos) ->
                buildJsonObject {
                    put("id", id)
                    put("account", buildJsonObject { put("login", repos.first().substringBefore('/')) })
                    put("app_slug", APP_SLUG)
                    put("repository_selection", "selected")
                    put("html_url", "http://$host/settings/installations/$id")
                }
            }
            ex.reply(200, buildJsonObject { put("total_count", all.size); put("installations", JsonArray(paged(ex, all))) }.toString())
            return true
        }
        INSTALLATION_REPOS.matchEntire(path)?.let { m ->
            if (!isAppToken(token)) return true.also { ex.reply(403, appOnly) }
            val repos = installationsOf(user)[m.groupValues[1].toLong()] ?: return true.also { ex.reply(404, NOT_FOUND) }
            val all = repos.map { repoJson(it, host) }
            ex.reply(200, buildJsonObject { put("total_count", all.size); put("repositories", JsonArray(paged(ex, all))) }.toString())
            return true
        }
        return false
    }

    /** رمز تجديد صالح: صاحبه، والرمز الذي صدر معه. */
    class Grant(val user: User, val access: String)

    val refreshTokens = ConcurrentHashMap<String, Grant>()

    /** متى ينتهي كل رمز صادر عن تسجيل الدخول، بالميلي ثانية. */
    private val expiry = ConcurrentHashMap<String, Long>()

    private val random = java.security.SecureRandom()

    private fun randomText(length: Int, alphabet: String) = String(CharArray(length) { alphabet[random.nextInt(alphabet.length)] })

    /** المستخدم أذن للتطبيق: يكتب الرمز على صفحة GitHub. يعيد false إن لم يُعرف الرمز. */
    fun approve(userCode: String, login: String): Boolean {
        val device = devices.firstOrNull { it.userCode == userCode && !it.denied } ?: return false
        device.login = login
        return true
    }

    /** المستخدم ضغط «إلغاء» على صفحة GitHub. */
    fun deny(userCode: String): Boolean {
        val device = devices.firstOrNull { it.userCode == userCode } ?: return false
        device.denied = true
        return true
    }

    /** الرمز انتهى عمره، كما بعد 8 ساعات. */
    fun expire(token: String) {
        expiry[token] = 0
    }

    /** صاحب الرمز، أو null إن لم يُعرف أو انتهى. */
    fun userOf(token: String): User? {
        val user = users[token] ?: return null
        val until = expiry[token] ?: return user
        return user.takeIf { System.currentTimeMillis() < until }
    }

    private fun issue(user: User): JsonObject {
        val access = "ghu_" + randomText(36, ALNUM)
        val refresh = "ghr_" + randomText(40, ALNUM)
        users[access] = user
        expiry[access] = System.currentTimeMillis() + tokenLifetime * 1000
        refreshTokens[refresh] = Grant(user, access)
        return buildJsonObject {
            put("access_token", access)
            put("expires_in", tokenLifetime)
            put("refresh_token", refresh)
            put("refresh_token_expires_in", refreshLifetime)
            put("token_type", "bearer")
            put("scope", "")
        }
    }

    private fun form(ex: HttpExchange): Map<String, String> {
        val text = listOf(ex.requestURI.rawQuery.orEmpty(), ex.requestBody.readBytes().toString(Charsets.UTF_8)).filter { it.isNotEmpty() }.joinToString("&")
        return text.split('&').filter { '=' in it }.associate { URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
    }

    private fun error(ex: HttpExchange, code: String, extra: Map<String, Int> = emptyMap()) = ex.reply(
        200,
        buildJsonObject {
            put("error", code)
            put("error_description", "fake: $code")
            extra.forEach { (k, v) -> put(k, v) }
        }.toString(),
    )

    /** صفحات تسجيل الدخول: بلا رمز، وأخطاؤها تعود بـ 200 وحقل error كما في GitHub. */
    private fun login(ex: HttpExchange, path: String): Boolean {
        when ("${ex.requestMethod} $path") {
            "POST /login/device/code" -> {
                val f = form(ex)
                if (f["client_id"] !in clients) return true.also { error(ex, "incorrect_client_credentials") }
                if (deviceFlowDisabled) return true.also { error(ex, "device_flow_disabled") }
                val device = Device(randomText(40, "0123456789abcdef"), randomText(4, LETTERS) + "-" + randomText(4, LETTERS), System.currentTimeMillis() + deviceLifetime * 1000)
                devices += device
                if (verbose) println("device code issued: user_code=${device.userCode}")
                ex.reply(
                    200,
                    buildJsonObject {
                        put("device_code", device.deviceCode)
                        put("user_code", device.userCode)
                        put("verification_uri", "http://${ex.requestHeaders.getFirst("Host")}/login/device")
                        put("expires_in", deviceLifetime)
                        put("interval", deviceInterval)
                    }.toString(),
                )
            }
            "POST /login/oauth/access_token" -> {
                val f = form(ex)
                if (f["client_id"] !in clients) return true.also { error(ex, "incorrect_client_credentials") }
                when (f["grant_type"]) {
                    GitHubAuth.DEVICE_GRANT -> {
                        val device = devices.firstOrNull { it.deviceCode == f["device_code"] } ?: return true.also { error(ex, "incorrect_device_code") }
                        val login = device.login
                        when {
                            slowDownOnce -> {
                                slowDownOnce = false
                                deviceInterval += 5
                                error(ex, "slow_down", mapOf("interval" to deviceInterval))
                            }
                            device.denied -> error(ex, "access_denied")
                            System.currentTimeMillis() >= device.expiresAt -> error(ex, "expired_token")
                            login == null -> error(ex, "authorization_pending")
                            else -> {
                                // الرمز يُصرف مرة واحدة
                                devices -= device
                                val user = users.values.firstOrNull { it.login == login } ?: User(login, "Fake $login")
                                ex.reply(200, issue(user).toString())
                            }
                        }
                    }
                    "refresh_token" -> {
                        // رمز التجديد يُستعمل مرة: يبطل هو والرمز الذي صدر معه
                        val grant = f["refresh_token"]?.let { refreshTokens.remove(it) } ?: return true.also { error(ex, "bad_refresh_token") }
                        users.remove(grant.access)
                        ex.reply(200, issue(grant.user).toString())
                    }
                    else -> error(ex, "unsupported_grant_type")
                }
            }
            // ما يفعله المستخدم في المتصفح، للتشغيل المستقل: ?user_code=ABCD-EFGH&login=octo أو &deny=1
            "POST /_fake/device" -> {
                val f = form(ex)
                val code = f["user_code"].orEmpty()
                val ok = if (f["deny"] != null) deny(code) else approve(code, f["login"] ?: "octo")
                ex.reply(if (ok) 200 else 404, """{"ok":$ok}""")
            }
            // ?login=octo: رموز هذا المستخدم الصادرة عن تسجيل الدخول تنتهي الآن، كما بعد 8 ساعات
            "POST /_fake/expire" -> {
                val login = form(ex)["login"]
                val ended = users.filter { (token, u) -> u.login == login && expiry.containsKey(token) }.keys.onEach(::expire)
                ex.reply(200, """{"expired":${ended.size}}""")
            }
            // ?login=octo: المستخدم سحب الإذن على GitHub: رموزه ورموز تجديدها تبطل
            "POST /_fake/revoke" -> {
                val login = form(ex)["login"]
                users.filter { (token, u) -> u.login == login && expiry.containsKey(token) }.keys.forEach(::expire)
                refreshTokens.entries.removeIf { it.value.user.login == login }
                ex.reply(200, """{"revoked":true}""")
            }
            // ?login=octo&repos=team/handbook,team/notes: المستخدم اختار على GitHub المستودعات التي يصل إليها التطبيق (فارغة: أزال التطبيق)
            "POST /_fake/install" -> {
                val f = form(ex)
                val login = f["login"] ?: return true.also { ex.reply(404, """{"ok":false}""") }
                val repos = f["repos"].orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                if (repos.isEmpty()) installed.remove(login) else installed[login] = repos
                ex.reply(200, """{"installed":${repos.size}}""")
            }
            "GET /apps/$APP_SLUG/installations/new" -> ex.reply(200, "<html><body><h1>Fake GitHub</h1><p>Choose the repositories this app may see.</p></body></html>", "text/html; charset=utf-8")
            "GET /login/device" -> ex.reply(200, "<html><body><h1>Fake GitHub</h1><p>Enter the code shown in the app.</p></body></html>", "text/html; charset=utf-8")
            else -> return false
        }
        return true
    }

    /** كل طلب وصل، ليتحقق الاختبار مما أُرسل فعلاً. */
    val requests = CopyOnWriteArrayList<Seen>()

    /** ردود خاصة باختبار، بمفتاح مثل "GET /api/user". */
    val routes = ConcurrentHashMap<String, (HttpExchange) -> Unit>()

    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "fake-github").apply { isDaemon = true } }
    private val server: HttpServer = HttpServer.create(
        InetSocketAddress(if (anyAddress) InetAddress.getByName("0.0.0.0") else InetAddress.getLoopbackAddress(), port), 0,
    )

    val port: Int get() = server.address.port

    fun endpoints(host: String = "127.0.0.1") = GitHubEndpoints(apiBase = "http://$host:$port/api", gitHost = host, loginBase = "http://$host:$port")

    fun repoUrl(repo: String, host: String = "127.0.0.1") = "http://$host:$port/$repo.git"

    init {
        server.executor = pool
        server.createContext("/") { ex ->
            try {
                handle(ex)
            } catch (e: Exception) {
                if (verbose) e.printStackTrace()
                runCatching { ex.reply(500, """{"message":"fake server error"}""") }
            } finally {
                ex.close()
            }
        }
        server.start()
    }

    override fun close() {
        server.stop(0)
        pool.shutdownNow()
    }

    private fun handle(ex: HttpExchange) {
        val path = ex.requestURI.path
        val headers = ex.requestHeaders.map { (k, v) -> k.lowercase() to v.joinToString(", ") }.toMap()
        requests += Seen(ex.requestMethod, path, headers, ex.requestURI.rawQuery)
        if (verbose) println("${ex.requestMethod} ${ex.requestURI} auth=${if (headers["authorization"] != null) "yes" else "no"}")

        routes["${ex.requestMethod} $path"]?.let { return it(ex) }
        GIT_PATH.matchEntire(path)?.let { return git(ex, it.groupValues[1], it.groupValues[2]) }
        if (login(ex, path)) return
        if (!path.startsWith("/api/")) return ex.reply(404, """{"message":"Not Found"}""")
        if (path == "/api/gists" || path.startsWith("/api/gists/")) {
            return gistApi(ex, path.removePrefix("/api"), headers["authorization"]?.removePrefix("Bearer ")?.trim())
        }

        val token = headers["authorization"]?.removePrefix("Bearer ")?.trim()
        val user = token?.let(::userOf)
            ?: return ex.reply(401, """{"message":"Bad credentials","documentation_url":"https://docs.github.com/rest"}""")
        REPO_ROOT.matchEntire(path.removePrefix("/api"))?.takeIf { ex.requestMethod == "GET" }?.let { m ->
            val repo = m.groupValues[1]
            if (reposRoot == null || !File(reposRoot, "$repo.git").isDirectory || !reaches(token, user, repo)) return ex.reply(404, NOT_FOUND)
            val o = repoJson(repo, ex.requestHeaders.getFirst("Host"))
            return ex.reply(200, JsonObject(o + ("permissions" to buildJsonObject { put("admin", false); put("push", repo !in readOnly[token].orEmpty()); put("pull", true) })).toString())
        }
        REPO_API.matchEntire(path.removePrefix("/api"))?.let { return repoApi(ex, token, user, it.groupValues[1], it.groupValues[2]) }
        if (ex.requestMethod == "GET" && path == "/api/search/issues") return search(ex, token, user)
        if (accountApi(ex, token, user, path.removePrefix("/api"))) return
        when ("${ex.requestMethod} ${path.removePrefix("/api")}") {
            "GET /user" -> {
                user.scopes?.let { ex.responseHeaders.add("X-OAuth-Scopes", it) }
                user.expires?.let { ex.responseHeaders.add("github-authentication-token-expiration", it) }
                val name = user.name?.let { "\"$it\"" } ?: "null"
                ex.reply(200, """{"login":"${user.login}","id":1,"name":$name,"type":"User"}""")
            }
            else -> ex.reply(404, """{"message":"Not Found"}""")
        }
    }

    // ───────── gist (P4.52) ─────────

    /** gist «على GitHub»: صاحبه وملفاته. */
    class FakeGist(val id: String, val owner: String, @Volatile var description: String, val public: Boolean, val files: ConcurrentHashMap<String, String>) {
        @Volatile var updatedAt: String = now()

        companion object {
            fun now(): String = java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS).toString()
        }
    }

    val gists = ConcurrentHashMap<String, FakeGist>()

    private fun gistJson(g: FakeGist, host: String, content: Boolean): JsonObject = buildJsonObject {
        put("id", g.id)
        put("description", g.description)
        put("public", g.public)
        put("html_url", "http://$host/gist/${g.id}")
        put("updated_at", g.updatedAt)
        putJsonObject("owner") { put("login", g.owner) }
        putJsonObject("files") {
            g.files.toSortedMap().forEach { (name, text) ->
                putJsonObject(name) {
                    put("filename", name)
                    put("size", text.toByteArray().size)
                    if (content) {
                        put("content", text)
                        put("truncated", false)
                    }
                }
            }
        }
    }

    /**
     * واجهة gist كما في GitHub: السرّي يُقرأ بمعرّفه بلا رمز، والإنشاء والتعديل والحذف برمز صاحبه. رمز لم
     * تُمنح له صلاحية Gists (gists في [missing]) يُرفض بـ 403 ومعه الصلاحية المطلوبة.
     */
    private fun gistApi(ex: HttpExchange, path: String, token: String?) {
        val host = ex.requestHeaders.getFirst("Host")
        val user = token?.let(::userOf)
        val method = ex.requestMethod
        val id = path.removePrefix("/gists").removePrefix("/").takeIf { it.isNotEmpty() }
        if (method == "GET" && id != null) {
            val g = gists[id] ?: return ex.reply(404, NOT_FOUND)
            return ex.reply(200, gistJson(g, host, content = true).toString())
        }
        if (token != null && user == null) return ex.reply(401, """{"message":"Bad credentials","documentation_url":"https://docs.github.com/rest"}""")
        if (user == null) return ex.reply(401, """{"message":"Requires authentication","documentation_url":"https://docs.github.com/rest"}""")
        if (method != "GET" && "gists" in missing[token].orEmpty()) {
            ex.responseHeaders.add("X-Accepted-GitHub-Permissions", "gists=write")
            return ex.reply(403, """{"message":"Resource not accessible by integration","documentation_url":"https://docs.github.com/rest"}""")
        }
        fun body(): JsonObject? = runCatching { Json.parseToJsonElement(ex.requestBody.readBytes().toString(Charsets.UTF_8)) as JsonObject }.getOrNull()
        when {
            method == "GET" -> {
                val mine = gists.values.filter { it.owner == user.login }.sortedBy { it.id }.map { gistJson(it, host, content = false) }
                ex.reply(200, JsonArray(paged(ex, mine)).toString())
            }
            method == "POST" && id == null -> {
                val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
                val files = ConcurrentHashMap<String, String>()
                (sent["files"] as? JsonObject).orEmpty().forEach { (name, v) ->
                    val text = ((v as? JsonObject)?.get("content") as? JsonPrimitive)?.contentOrNull
                    if (!text.isNullOrEmpty()) files[name] = text
                }
                if (files.isEmpty()) return ex.reply(422, """{"message":"Validation Failed"}""")
                val g = FakeGist(randomText(32, "0123456789abcdef"), user.login, sent.text("description").orEmpty(), sent.text("public") == "true", files)
                gists[g.id] = g
                ex.reply(201, gistJson(g, host, content = true).toString())
            }
            method == "PATCH" && id != null -> {
                val g = gists[id]?.takeIf { it.owner == user.login } ?: return ex.reply(404, NOT_FOUND)
                val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
                sent.text("description")?.let { g.description = it }
                (sent["files"] as? JsonObject).orEmpty().forEach { (name, v) ->
                    val text = ((v as? JsonObject)?.get("content") as? JsonPrimitive)?.contentOrNull
                    if (text.isNullOrEmpty()) g.files.remove(name) else g.files[name] = text
                }
                g.updatedAt = FakeGist.now()
                ex.reply(200, gistJson(g, host, content = true).toString())
            }
            method == "DELETE" && id != null -> {
                gists[id]?.takeIf { it.owner == user.login } ?: return ex.reply(404, NOT_FOUND)
                gists.remove(id)
                ex.reply(204, "")
            }
            else -> ex.reply(404, NOT_FOUND)
        }
    }

    // ───────── واجهة المستودع: ما يحتاجه إرسال التعليقات ─────────

    private fun repoApi(ex: HttpExchange, token: String, user: User, repo: String, rest: String) {
        val dir = reposRoot?.let { File(it, "$repo.git") }
        // مستودع غير موجود أو لم يُمنح للرمز: الجواب واحد، كما في GitHub
        if (dir == null || !dir.isDirectory || !reaches(token, user, repo)) return ex.reply(404, NOT_FOUND)
        val web = "http://${ex.requestHeaders.getFirst("Host")}/$repo"

        fun allowed(permission: String, level: String): Boolean {
            if (permission !in missing[token].orEmpty()) return true
            ex.responseHeaders.add("X-Accepted-GitHub-Permissions", "$permission=$level")
            ex.reply(403, """{"message":"Resource not accessible by personal access token","documentation_url":"https://docs.github.com/rest"}""")
            return false
        }

        fun body(): JsonObject? = runCatching { Json.parseToJsonElement(ex.requestBody.readBytes().toString(Charsets.UTF_8)) as JsonObject }.getOrNull()
        fun invalid(resource: String, field: String, message: String) = ex.reply(
            422,
            buildJsonObject {
                put("message", "Validation Failed")
                put("errors", buildJsonArray { add(buildJsonObject { put("resource", resource); put("code", "custom"); put("field", field); put("message", message) }) })
            }.toString(),
        )

        /** يسجّل ما أُنشئ ويجيب به. [stored] ما يُحفظ ليُعاد في القوائم (للتعليقات). */
        fun created(kind: String, sent: JsonObject, url: String, number: Int? = null, store: MutableList<JsonObject>? = null, stored: JsonObject? = null) {
            val id = ids.incrementAndGet()
            created += Created(kind, repo, sent, url)
            if (verbose) println("created $kind in $repo by ${user.login}: $sent")
            val answer = buildJsonObject {
                stored?.forEach { (k, v) -> if (!k.startsWith("_")) put(k, v) }
                put("id", id)
                put("html_url", url)
                number?.let { put("number", it) }
                put("body", sent["body"] ?: JsonPrimitive(""))
                putJsonObject("user") { put("login", user.login) }
                put("created_at", java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS).toString())
            }
            if (store != null && stored != null) store += JsonObject(answer + stored.filterKeys { it.startsWith("_") })
            ex.reply(201, answer.toString())
        }

        /** قائمة بصفحات، بلا الحقول الداخلية. */
        fun list(items: List<JsonObject>) {
            val q = query(ex)
            val per = q["per_page"]?.toIntOrNull() ?: 30
            val page = q["page"]?.toIntOrNull() ?: 1
            val slice = items.drop((page - 1) * per).take(per)
            ex.reply(200, JsonArray(slice.map { o -> JsonObject(o.filterKeys { !it.startsWith("_") }) }).toString())
        }

        val method = ex.requestMethod
        PULL_COMMENTS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("pull_requests", "read")) return
            val number = m.groupValues[1].toInt()
            if (pulls.none { it.repo == repo && it.number == number }) return ex.reply(404, NOT_FOUND)
            return list(reviewComments.filter { it.text("_repo") == repo && it.text("_pull") == "$number" })
        }
        PULL_REPLIES.matchEntire(rest)?.takeIf { method == "POST" }?.let { m ->
            if (!allowed("pull_requests", "write")) return
            val number = m.groupValues[1].toInt()
            val root = reviewComments.firstOrNull { it.text("_repo") == repo && it.text("_pull") == "$number" && it.text("id") == m.groupValues[2] }
                ?: return ex.reply(404, NOT_FOUND)
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            if (sent.text("body").isNullOrBlank()) return invalid("PullRequestReviewComment", "body", "body is required")
            // GitHub لا يقبل الردّ على ردّ
            if (root["in_reply_to_id"] != null) return invalid("PullRequestReviewComment", "in_reply_to_id", "in_reply_to_id is not a top-level comment")
            val id = ids.get() + 1
            val stored = JsonObject(root.filterKeys { it !in setOf("id", "body", "user", "created_at", "html_url") } + ("in_reply_to_id" to root["id"]!!))
            return created("reply", sent, "$web/pull/$number#discussion_r$id", store = reviewComments, stored = stored)
        }
        if (rest == "issues" && method == "GET") {
            if (repo in issuesDisabled) return ex.reply(410, """{"message":"Issues are disabled for this repo","documentation_url":"https://docs.github.com/v3/issues/"}""")
            if (!allowed("issues", "read")) return
            fun count(number: Int) = issueComments.count { it.text("_repo") == repo && it.text("_issue") == "$number" }
            // كما يفعل GitHub: الـ Pull Requests في قائمة الـ Issues نفسها، بالمفتاح pull_request
            val own = issues.filter { it.text("_repo") == repo }.map { o -> JsonObject(o + ("comments" to JsonPrimitive(count((o["number"] as JsonPrimitive).int)))) }
            val prs = pulls.filter { it.repo == repo }.map { p ->
                buildJsonObject {
                    put("id", 900000L + p.number); put("number", p.number); put("title", p.title); put("body", p.body); put("state", p.state)
                    put("html_url", "$web/pull/${p.number}"); put("comments", count(p.number)); put("created_at", "2026-01-01T00:00:00Z")
                    putJsonObject("user") { put("login", "ana") }
                    putJsonObject("pull_request") { put("url", "$web/pull/${p.number}") }
                }
            }
            // كما يفعل GitHub: المفتوحة وحدها ما لم يُطلب غيرها
            val state = query(ex)["state"] ?: "open"
            return list((own + prs).filter { state == "all" || it.text("state") == state }.sortedByDescending { (it["number"] as JsonPrimitive).int })
        }
        ISSUE.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            val number = m.groupValues[1].toInt()
            pulls.firstOrNull { it.repo == repo && it.number == number }?.let { p ->
                if (!allowed("pull_requests", "read")) return
                return ex.reply(200, JsonObject(pullJson(dir, web, p) + ("pull_request" to buildJsonObject { put("url", "$web/pull/${p.number}"); if (p.merged) put("merged_at", "2026-01-06T00:00:00Z") })).toString())
            }
            if (repo in issuesDisabled) return ex.reply(410, """{"message":"Issues are disabled for this repo"}""")
            if (!allowed("issues", "read")) return
            val o = issues.firstOrNull { it.text("_repo") == repo && it.text("number") == "$number" } ?: return ex.reply(404, NOT_FOUND)
            val count = issueComments.count { it.text("_repo") == repo && it.text("_issue") == "$number" }
            return ex.reply(200, JsonObject(o.filterKeys { !it.startsWith("_") } + ("comments" to JsonPrimitive(count))).toString())
        }
        PULL.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("pull_requests", "read")) return
            val p = pulls.firstOrNull { it.repo == repo && it.number == m.groupValues[1].toInt() } ?: return ex.reply(404, NOT_FOUND)
            val stat = git(dir, "diff", "--numstat", "${p.base}...${p.head}").second.lines().filter { it.isNotBlank() }
            return ex.reply(200, JsonObject(pullJson(dir, web, p) + mapOf(
                "changed_files" to JsonPrimitive(stat.size),
                "additions" to JsonPrimitive(stat.sumOf { it.split('\t')[0].toIntOrNull() ?: 0 }),
                "deletions" to JsonPrimitive(stat.sumOf { it.split('\t')[1].toIntOrNull() ?: 0 }),
            )).toString())
        }
        PULL_REVIEWS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("pull_requests", "read")) return
            return list(reviews.filter { it.text("_repo") == repo && it.text("_pull") == m.groupValues[1] })
        }
        ISSUE_COMMENTS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            val number = m.groupValues[1].toInt()
            val isPull = pulls.any { it.repo == repo && it.number == number }
            if (!isPull && repo in issuesDisabled) return ex.reply(410, """{"message":"Issues are disabled for this repo"}""")
            if (!allowed(if (isPull) "pull_requests" else "issues", "read")) return
            if (!isPull && issues.none { it.text("_repo") == repo && it.text("number") == "$number" }) return ex.reply(404, NOT_FOUND)
            return list(issueComments.filter { it.text("_repo") == repo && it.text("_issue") == "$number" })
        }
        ISSUE_COMMENTS.matchEntire(rest)?.takeIf { method == "POST" }?.let { m ->
            val number = m.groupValues[1].toInt()
            val isPull = pulls.any { it.repo == repo && it.number == number }
            if (!isPull && repo in issuesDisabled) return ex.reply(410, """{"message":"Issues are disabled for this repo"}""")
            if (!allowed(if (isPull) "pull_requests" else "issues", "write")) return
            if (!isPull && issues.none { it.text("_repo") == repo && it.text("number") == "$number" }) return ex.reply(404, NOT_FOUND)
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            if (sent.text("body").isNullOrBlank()) return invalid("IssueComment", "body", "body is required")
            val id = ids.get() + 1
            val stored = buildJsonObject { put("_repo", repo); put("_issue", "$number") }
            return created(if (isPull) "conversation" else "issue-comment", sent, "$web/${if (isPull) "pull" else "issues"}/$number#issuecomment-$id", number, store = issueComments, stored = stored)
        }
        if (rest == "comments" && method == "GET") {
            if (!allowed("contents", "read")) return
            return list(commitComments.filter { it.text("_repo") == repo })
        }
        COMMIT_COMMENTS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("contents", "read")) return
            val sha = m.groupValues[1]
            return list(commitComments.filter { it.text("_repo") == repo && it.text("commit_id") == sha })
        }
        PULL_COMMENTS.matchEntire(rest)?.takeIf { method == "POST" }?.let { m ->
            if (!allowed("pull_requests", "write")) return
            val pull = pulls.firstOrNull { it.repo == repo && it.number == m.groupValues[1].toInt() } ?: return ex.reply(404, NOT_FOUND)
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            fun string(key: String) = (sent[key] as? JsonPrimitive)?.contentOrNull
            fun int(key: String) = (sent[key] as? JsonPrimitive)?.intOrNull
            val commit = string("commit_id")
            val file = string("path")
            val line = int("line")
            if (string("body").isNullOrBlank() || commit == null || file == null || line == null) return invalid("PullRequestReviewComment", "body", "body, commit_id, path and line are required")
            // الـ commit من فرع الـ Pull Request وليس من الفرع الهدف
            if (git(dir, "merge-base", "--is-ancestor", commit, pull.head).first != 0 || git(dir, "merge-base", "--is-ancestor", commit, pull.base).first == 0) {
                return invalid("PullRequestReviewComment", "commit_id", "commit_id is not part of the pull request")
            }
            val patch = patchOf(git(dir, "diff", "--no-color", "--no-ext-diff", "-U3", "${pull.base}...$commit", "--", file).second)
            val range = runCatching { LineRange(int("start_line") ?: line, line) }.getOrNull()
            if (patch == null || range == null || !Patch.contains(patch, range)) {
                return invalid("PullRequestReviewComment", "pull_request_review_thread.line", "pull_request_review_thread.line must be part of the diff")
            }
            val id = ids.get() + 1
            val stored = buildJsonObject {
                put("_repo", repo)
                put("_pull", "${pull.number}")
                put("path", file)
                put("side", "RIGHT")
                put("commit_id", commit)
                put("original_commit_id", commit)
                put("line", line)
                put("original_line", line)
                int("start_line")?.let { put("start_line", it); put("original_start_line", it); put("start_side", "RIGHT") }
            }
            return created("review", sent, "$web/pull/${pull.number}#discussion_r$id", store = reviewComments, stored = stored)
        }
        PULL_REVIEWS.matchEntire(rest)?.takeIf { method == "POST" }?.let { m ->
            if (!allowed("pull_requests", "write")) return
            val pull = pulls.firstOrNull { it.repo == repo && it.number == m.groupValues[1].toInt() } ?: return ex.reply(404, NOT_FOUND)
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val commit = (sent["commit_id"] as? JsonPrimitive)?.contentOrNull
            val items = (sent["comments"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            if (commit == null || items.isEmpty()) return invalid("PullRequestReview", "comments", "commit_id and comments are required")
            if (git(dir, "merge-base", "--is-ancestor", commit, pull.head).first != 0 || git(dir, "merge-base", "--is-ancestor", commit, pull.base).first == 0) {
                return invalid("PullRequestReview", "commit_id", "commit_id is not part of the pull request")
            }
            // كل التعليقات تُفحص قبل إنشاء أي منها: يرفض GitHub المراجعة كلها بسطر واحد غير صالح
            for (c in items) {
                val file = (c["path"] as? JsonPrimitive)?.contentOrNull
                val line = (c["line"] as? JsonPrimitive)?.intOrNull
                val first = (c["start_line"] as? JsonPrimitive)?.intOrNull ?: line
                if (file == null || line == null || (c["body"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank()) return invalid("PullRequestReviewComment", "body", "body, path and line are required")
                val patch = patchOf(git(dir, "diff", "--no-color", "--no-ext-diff", "-U3", "${pull.base}...$commit", "--", file).second)
                val range = runCatching { LineRange(first!!, line) }.getOrNull()
                if (patch == null || range == null || !Patch.contains(patch, range)) {
                    return invalid("PullRequestReviewComment", "pull_request_review_thread.line", "pull_request_review_thread.line must be part of the diff")
                }
            }
            val reviewId = ids.incrementAndGet()
            for (c in items) {
                val id = ids.incrementAndGet()
                val line = (c["line"] as JsonPrimitive).intOrNull!!
                val start = (c["start_line"] as? JsonPrimitive)?.intOrNull
                reviewComments += buildJsonObject {
                    put("_repo", repo); put("_pull", "${pull.number}"); put("_review", "$reviewId")
                    put("id", id)
                    put("html_url", "$web/pull/${pull.number}#discussion_r$id")
                    put("body", c["body"]!!)
                    put("path", c["path"]!!)
                    put("side", "RIGHT"); put("commit_id", commit); put("original_commit_id", commit)
                    put("line", line); put("original_line", line)
                    start?.let { put("start_line", it); put("original_start_line", it); put("start_side", "RIGHT") }
                    putJsonObject("user") { put("login", user.login) }
                    put("created_at", java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS).toString())
                }
            }
            created += Created("review-group", repo, sent, "$web/pull/${pull.number}#pullrequestreview-$reviewId")
            if (verbose) println("created review-group in $repo by ${user.login}: ${items.size} comments")
            return ex.reply(200, buildJsonObject {
                put("id", reviewId); put("state", "COMMENTED")
                put("html_url", "$web/pull/${pull.number}#pullrequestreview-$reviewId")
                putJsonObject("user") { put("login", user.login) }
            }.toString())
        }
        PULL_REVIEW_COMMENTS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("pull_requests", "read")) return
            val number = m.groupValues[1]
            return list(reviewComments.filter { it.text("_repo") == repo && it.text("_pull") == number && it.text("_review") == m.groupValues[2] })
        }
        COMMIT_COMMENTS.matchEntire(rest)?.takeIf { method == "POST" }?.let { m ->
            if (!allowed("contents", "read")) return
            val sha = m.groupValues[1]
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val file = (sent["path"] as? JsonPrimitive)?.contentOrNull
            val position = (sent["position"] as? JsonPrimitive)?.intOrNull
            if ((sent["body"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank()) return invalid("CommitComment", "body", "body is required")
            if (git(dir, "cat-file", "-e", "$sha^{commit}").first != 0) return invalid("CommitComment", "commit_id", "No commit found for SHA: $sha")
            val patch = file?.let { commitPatch(dir, sha, it) }
            if (file != null && position != null) {
                val lines = patch?.split('\n')?.size ?: 0
                // الموضع 1 هو السطر الذي يلي أول @@
                if (position < 1 || position > lines - 1) return invalid("CommitComment", "position", "position is not part of the diff")
            }
            val id = ids.get() + 1
            val stored = buildJsonObject {
                put("_repo", repo)
                put("commit_id", sha)
                file?.let { put("path", it) }
                position?.let { put("position", it) }
                if (patch != null && position != null) Patch.lineAt(patch, position)?.let { put("line", it) }
            }
            return created("commit", sent, "$web/commit/$sha#commitcomment-$id", store = commitComments, stored = stored)
        }
        COMMIT.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("contents", "read")) return
            val sha = m.groupValues[1]
            if (git(dir, "cat-file", "-e", "$sha^{commit}").first != 0) return invalid("Commit", "sha", "No commit found for SHA: $sha")
            val names = git(dir, "-c", "core.quotePath=false", "diff-tree", "--no-commit-id", "--name-only", "-r", "--root", sha).second.lines().filter { it.isNotEmpty() }
            return ex.reply(
                200,
                buildJsonObject {
                    put("sha", sha)
                    put("files", buildJsonArray {
                        for (name in names) add(buildJsonObject { put("filename", name); commitPatch(dir, sha, name)?.let { put("patch", it) } })
                    })
                }.toString(),
            )
        }
        // ───────── النسخ المتفرعة (P4.56): نسخة bare تشارك الأصل كائناته، كشبكة النسخ في GitHub ─────────
        if (method == "POST" && rest == "forks") {
            if (token in forkRefused) {
                ex.responseHeaders.add("X-Accepted-GitHub-Permissions", "administration=write; contents=read")
                return ex.reply(403, """{"message":"Resource not accessible by personal access token","documentation_url":"https://docs.github.com/rest"}""")
            }
            val host = ex.requestHeaders.getFirst("Host")
            // نسخته الموجودة تُعاد كما هي
            val existing = forks.entries.firstOrNull { it.value == repo && it.key.substringBefore('/') == user.login }?.key
            val name = existing ?: forkName(user.login, repo).also { name ->
                val target = File(reposRoot, "$name.git")
                if (git(dir, "clone", "--bare", "--shared", "--quiet", dir.absolutePath, target.absolutePath).first != 0) return ex.reply(500, """{"message":"fork failed"}""")
                forks[name] = repo
                if (repo in privateRepos) privateRepos += name
                if (forkReadyAfter > 0) notReady[name] = AtomicInteger(forkReadyAfter)
            }
            return ex.reply(202, JsonObject(repoJson(name, host) + ("permissions" to buildJsonObject { put("admin", true); put("push", true); put("pull", true) })).toString())
        }
        if (method == "GET" && rest == "forks") {
            val host = ex.requestHeaders.getFirst("Host")
            return ex.reply(200, JsonArray(paged(ex, forks.filterValues { it == repo }.keys.sorted().map { repoJson(it, host) })).toString())
        }
        // ───────── Git Data API (P4.55): على المستودع نفسه بـ git، فيُرى ما أُرسل باستنساخه وتحديثه ─────────
        /** الكتابة في المستودع: بلا push يجيب GitHub 404، وبلا صلاحية Contents للكتابة 403 بالصلاحية المطلوبة. */
        fun writable(): Boolean {
            if (repo in readOnly[token].orEmpty()) { ex.reply(404, NOT_FOUND); return false }
            if ("contents_write" in missing[token].orEmpty()) {
                ex.responseHeaders.add("X-Accepted-GitHub-Permissions", "contents=write")
                ex.reply(403, """{"message":"Resource not accessible by integration","documentation_url":"https://docs.github.com/rest"}""")
                return false
            }
            return true
        }
        fun revParse(rev: String): String? = git(dir, "rev-parse", "--verify", "-q", rev).let { (code, out) -> out.trim().takeIf { code == 0 && it.isNotEmpty() } }
        HEAD_REF.matchEntire(rest)?.takeIf { method == "GET" && rest.startsWith("git/ref/") }?.let { m ->
            if (!allowed("contents", "read")) return
            val sha = revParse("refs/heads/${m.groupValues[1]}") ?: return ex.reply(404, NOT_FOUND)
            return ex.reply(200, buildJsonObject {
                put("ref", "refs/heads/${m.groupValues[1]}")
                putJsonObject("object") { put("sha", sha); put("type", "commit") }
            }.toString())
        }
        GIT_COMMIT.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("contents", "read")) return
            val tree = revParse("${m.groupValues[1]}^{tree}") ?: return ex.reply(404, NOT_FOUND)
            return ex.reply(200, buildJsonObject { put("sha", m.groupValues[1]); putJsonObject("tree") { put("sha", tree) } }.toString())
        }
        CONTENTS.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            if (!allowed("contents", "read")) return
            val ref = query(ex)["ref"] ?: "HEAD"
            val wanted = m.groupValues[1]
            // القائمة كاملة بـ -z لا الاسم في سطر الأوامر: JVM بلا لغة UTF-8 يمرّر الحروف غير اللاتينية علامات «?»
            val entries = git(dir, "ls-tree", "-r", "-z", "--full-tree", ref).second.split('\u0000').filter { '\t' in it }
                .associate { e -> e.substringAfter('\t') to e.substringBefore('\t').split(' ')[2] }
            entries[wanted]?.let { sha -> return ex.reply(200, buildJsonObject { put("type", "file"); put("path", wanted); put("sha", sha) }.toString()) }
            return if (entries.keys.any { it.startsWith("$wanted/") }) ex.reply(200, "[]") else ex.reply(404, NOT_FOUND)
        }
        BRANCH.matchEntire(rest)?.takeIf { method == "GET" }?.let { m ->
            val sha = revParse("refs/heads/${m.groupValues[1]}") ?: return ex.reply(404, """{"message":"Branch not found"}""")
            return ex.reply(200, buildJsonObject {
                put("name", m.groupValues[1])
                put("protected", "$repo:${m.groupValues[1]}" in protectedBranches)
                putJsonObject("commit") { put("sha", sha) }
            }.toString())
        }
        if (method == "POST" && rest == "git/blobs") {
            if (!writable()) return
            // نسخة لم تجهز بعد
            if ((notReady[repo]?.getAndDecrement() ?: 0) > 0) return ex.reply(409, """{"message":"Git Repository is empty.","documentation_url":"https://docs.github.com/rest"}""")
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            if (sent.text("encoding") != "base64") return invalid("Blob", "encoding", "base64 only here")
            val bytes = java.util.Base64.getDecoder().decode(sent.text("content").orEmpty())
            val sha = gitWith(dir, emptyMap(), bytes, "hash-object", "-w", "--stdin").second.trim()
            created += Created("blob", repo, buildJsonObject { put("size", bytes.size) }, sha)
            return ex.reply(201, buildJsonObject { put("sha", sha) }.toString())
        }
        if (method == "POST" && rest == "git/trees") {
            if (!writable()) return
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val index = File.createTempFile("fake-index", null).apply { delete() }
            try {
                val env = mapOf("GIT_INDEX_FILE" to index.absolutePath)
                sent.text("base_tree")?.let { base -> if (gitWith(dir, env, null, "read-tree", base).first != 0) return invalid("Tree", "base_tree", "Invalid tree") }
                val lines = StringBuilder()
                for (e in (sent["tree"] as? JsonArray).orEmpty()) {
                    val o = e as JsonObject
                    val blob = o.text("sha").orEmpty()
                    if (git(dir, "cat-file", "-e", "$blob^{blob}").first != 0) return invalid("Tree", "tree.sha", "$blob is not a blob")
                    lines.append(o.text("mode")).append(' ').append(blob).append('\t').append(o.text("path")).append('\u0000')
                }
                // المسارات من المدخل بـ -z: تبقى الحروف كما هي
                gitWith(dir, env, lines.toString().toByteArray(), "update-index", "--add", "-z", "--index-info")
                val sha = gitWith(dir, env, null, "write-tree").second.trim()
                return ex.reply(201, buildJsonObject { put("sha", sha) }.toString())
            } finally {
                index.delete()
            }
        }
        if (method == "POST" && rest == "git/commits") {
            if (!writable()) return
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val parents = (sent["parents"] as? JsonArray).orEmpty().flatMap { listOf("-p", (it as JsonPrimitive).content) }
            val who = mapOf(
                "GIT_AUTHOR_NAME" to user.login, "GIT_AUTHOR_EMAIL" to "${user.login}@users.noreply.github.com",
                "GIT_COMMITTER_NAME" to "GitHub", "GIT_COMMITTER_EMAIL" to "noreply@github.com",
            )
            val (code, out) = gitWith(dir, who, sent.text("message").orEmpty().toByteArray(), "commit-tree", sent.text("tree").orEmpty(), *parents.toTypedArray(), "-F", "-")
            if (code != 0) return invalid("Commit", "tree", "Invalid tree or parent")
            created += Created("commit", repo, sent, out.trim())
            return ex.reply(201, buildJsonObject { put("sha", out.trim()) }.toString())
        }
        HEAD_REF.matchEntire(rest)?.takeIf { method == "PATCH" && rest.startsWith("git/refs/") }?.let { m ->
            if (!writable()) return
            val branch = m.groupValues[1]
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val new = sent.text("sha").orEmpty()
            val old = revParse("refs/heads/$branch") ?: return ex.reply(422, """{"message":"Reference does not exist"}""")
            if ("$repo:$branch" in protectedBranches) return ex.reply(422, """{"message":"Protected branch update failed for refs/heads/$branch."}""")
            val force = sent.text("force") == "true"
            if (!force && git(dir, "merge-base", "--is-ancestor", old, new).first != 0) return ex.reply(422, """{"message":"Update is not a fast forward"}""")
            git(dir, "update-ref", "refs/heads/$branch", new, old)
            moved += "$repo:$branch"
            return ex.reply(200, buildJsonObject { put("ref", "refs/heads/$branch"); putJsonObject("object") { put("sha", new) } }.toString())
        }
        if (method == "POST" && rest == "git/refs") {
            if (!writable()) return
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val ref = sent.text("ref").orEmpty()
            if (!ref.startsWith("refs/")) return invalid("Reference", "ref", "ref must start with refs/")
            if (revParse(ref) != null) return ex.reply(422, """{"message":"Reference already exists"}""")
            if (git(dir, "update-ref", ref, sent.text("sha").orEmpty(), "").first != 0) return invalid("Reference", "sha", "Object does not exist")
            return ex.reply(201, buildJsonObject { put("ref", ref); putJsonObject("object") { put("sha", sent.text("sha").orEmpty()) } }.toString())
        }
        if (method == "POST" && rest == "pulls") {
            if (!allowed("pull_requests", "write")) return
            val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
            val wanted = sent.text("head").orEmpty()
            // «owner:branch» من نسخة متفرعة (P4.56): يكفيه أن يقرأ المستودع، كما في GitHub
            val headRepo = wanted.substringBefore(':', "").takeIf { it.isNotEmpty() && it != repo.substringBefore('/') }?.let { owner ->
                forks.entries.firstOrNull { it.value == repo && it.key.substringBefore('/') == owner }?.key
                    ?: return invalid("PullRequest", "head", "head is invalid")
            }
            if (headRepo == null && repo in readOnly[token].orEmpty()) return ex.reply(404, NOT_FOUND)
            val head = wanted.substringAfter(':')
            val base = sent.text("base").orEmpty()
            val headDir = headRepo?.let { File(reposRoot, "$it.git") } ?: dir
            if (git(headDir, "rev-parse", "--verify", "-q", "refs/heads/$head").first != 0) return invalid("PullRequest", "head", "head is invalid")
            if (revParse("refs/heads/$base") == null) return invalid("PullRequest", "base", "base is invalid")
            val number = (pulls.filter { it.repo == repo }.maxOfOrNull { it.number } ?: 0) + 1
            pulls += Pull(repo, number, head, base, sent.text("body").orEmpty(), sent.text("title").orEmpty(), login = user.login, headRepo = headRepo)
            return created("pull", sent, "$web/pull/$number", number)
        }
        when ("$method $rest") {
            "GET pulls" -> {
                if (!allowed("pull_requests", "read")) return
                val head = query(ex)["head"]?.substringAfter(':')
                val state = query(ex)["state"] ?: "open"
                val chosen = pulls.filter { it.repo == repo && (head == null || it.head == head) && (state == "all" || it.state == state) }
                list(chosen.map { pullJson(dir, web, it) })
            }
            "POST issues" -> {
                if (repo in issuesDisabled) return ex.reply(410, """{"message":"Issues are disabled for this repo","documentation_url":"https://docs.github.com/v3/issues/"}""")
                if (!allowed("issues", "write")) return
                val sent = body() ?: return ex.reply(400, """{"message":"Problems parsing JSON"}""")
                if ((sent["title"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank()) return invalid("Issue", "title", "title is required")
                val number = (issues.filter { it.text("_repo") == repo }.maxOfOrNull { (it["number"] as JsonPrimitive).int } ?: 0) + 1
                val stored = buildJsonObject {
                    put("_repo", repo); put("title", sent["title"] ?: JsonPrimitive("")); put("state", "open")
                }
                created("issue", sent, "$web/issues/$number", number, store = issues, stored = stored)
            }
            else -> ex.reply(404, NOT_FOUND)
        }
    }

    private fun query(ex: HttpExchange): Map<String, String> = ex.requestURI.rawQuery.orEmpty().split('&').filter { '=' in it }
        .associate { URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8") }

    /** يشغّل git في مستودع، ويعيد رمز الخروج وما كتبه. */
    /** Pull Request كما تعيده قائمة الـ Pull Requests وصفحته. */
    private fun pullJson(dir: File, web: String, p: Pull): JsonObject = buildJsonObject {
        put("id", 900000L + p.number)
        put("number", p.number)
        put("title", p.title)
        put("body", p.body)
        put("html_url", "$web/pull/${p.number}")
        put("state", p.state)
        put("draft", false)
        if (p.merged) put("merged_at", "2026-01-06T00:00:00Z")
        put("created_at", "2026-01-01T00:00:00Z")
        put("updated_at", "2026-01-02T00:00:00Z")
        putJsonObject("user") { put("login", p.login) }
        put("comments", issueComments.count { it.text("_repo") == p.repo && it.text("_issue") == "${p.number}" })
        putJsonObject("head") {
            val headDir = p.headRepo?.let { File(reposRoot, "$it.git") } ?: dir
            put("ref", p.head); put("sha", git(headDir, "rev-parse", p.head).second.trim())
            putJsonObject("repo") { put("full_name", p.headRepo ?: p.repo) }
        }
        putJsonObject("base") {
            put("ref", p.base); put("sha", git(dir, "rev-parse", p.base).second.trim())
            putJsonObject("repo") { put("full_name", p.repo) }
        }
    }

    /** البحث في الـ Issues والـ Pull Requests (repo: وis:pr أو is:issue وis:open أو is:closed، ثم كلمات في العنوان أو النص). */
    private fun search(ex: HttpExchange, token: String, user: User) {
        val words = query(ex)["q"].orEmpty().split(' ').filter { it.isNotBlank() }
        val repo = words.firstOrNull { it.startsWith("repo:") }?.removePrefix("repo:") ?: return ex.reply(422, """{"message":"Validation Failed"}""")
        if (!reaches(token, user, repo)) return ex.reply(422, """{"message":"Validation Failed"}""")
        val pullsOnly = "is:pr" in words
        val state = if ("is:closed" in words) "closed" else "open"
        val text = words.filter { ':' !in it }.map { it.lowercase() }
        val host = ex.requestHeaders.getFirst("Host")
        val dir = File(reposRoot, "$repo.git")
        val found = if (pullsOnly) {
            pulls.filter { it.repo == repo && it.state == state }.map { p ->
                JsonObject(pullJson(dir, "http://$host/$repo", p) + ("pull_request" to buildJsonObject { put("url", "x"); if (p.merged) put("merged_at", "2026-01-06T00:00:00Z") }))
            }
        } else {
            issues.filter { it.text("_repo") == repo && it.text("state") == state }.map { JsonObject(it.filterKeys { k -> !k.startsWith("_") }) }
        }.filter { o -> text.all { w -> (o.text("title").orEmpty() + " " + o.text("body").orEmpty()).lowercase().contains(w) } }
        val per = query(ex)["per_page"]?.toIntOrNull() ?: 30
        val page = query(ex)["page"]?.toIntOrNull() ?: 1
        ex.reply(200, buildJsonObject {
            put("total_count", found.size)
            put("incomplete_results", false)
            put("items", JsonArray(found.drop((page - 1) * per).take(per)))
        }.toString())
    }

    /** git بمتغيرات بيئة ([env]) ومدخل ([input]). */
    private fun gitWith(dir: File, env: Map<String, String>, input: ByteArray?, vararg args: String): Pair<Int, String> {
        val pb = ProcessBuilder(listOf("git", "-C", dir.absolutePath) + args)
        pb.environment().keys.filter { it.startsWith("GIT_") }.forEach { pb.environment().remove(it) }
        pb.environment().putAll(env)
        pb.redirectError(ProcessBuilder.Redirect.DISCARD)
        val process = pb.start()
        process.outputStream.use { out -> input?.let(out::write) }
        val out = process.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        return process.waitFor() to out
    }

    private fun git(dir: File, vararg args: String): Pair<Int, String> {
        val pb = ProcessBuilder(listOf("git", "-C", dir.absolutePath) + args)
        pb.environment().keys.filter { it.startsWith("GIT_") }.forEach { pb.environment().remove(it) }
        pb.redirectError(ProcessBuilder.Redirect.DISCARD)
        val process = pb.start()
        val out = process.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        return process.waitFor() to out
    }

    /** ما يلي ترويسة الملف من diff: من أول @@، كما في الحقل patch عند GitHub. null إن لم يكن فيه تغيير نصي. */
    private fun patchOf(diff: String): String? {
        val at = Regex("^@@ ", RegexOption.MULTILINE).find(diff) ?: return null
        return diff.substring(at.range.first).trimEnd('\n')
    }

    private fun commitPatch(dir: File, sha: String, file: String): String? =
        patchOf(git(dir, "diff-tree", "-p", "--no-color", "--no-ext-diff", "--no-commit-id", "--root", "-U3", sha, "--", file).second)

    /** خدمة git الذكية عبر HTTP: يتحقق من الدخول كما يفعل GitHub ثم يسلّم الطلب إلى git http-backend. */
    private fun git(ex: HttpExchange, repo: String, service: String) {
        val root = reposRoot ?: return ex.reply(404, "Repository not found.")
        if (!File(root, "$repo.git").isDirectory) {
            // GitHub يطلب الدخول حتى لمستودع غير موجود، كي لا يكشف وجود المستودعات الخاصة
            return if (basicPassword(ex) == null) ex.askForLogin() else ex.reply(404, "Repository not found.")
        }
        if (repo in privateRepos) {
            val token = basicPassword(ex) ?: return ex.askForLogin()
            val user = userOf(token) ?: return ex.askForLogin()
            if (!reaches(token, user, repo)) return ex.reply(404, "Repository not found.")
        }
        val pb = ProcessBuilder("git", "http-backend")
        pb.environment().apply {
            keys.filter { it.startsWith("GIT_") }.forEach { remove(it) }
            put("GIT_PROJECT_ROOT", root.absolutePath)
            put("GIT_HTTP_EXPORT_ALL", "1")
            put("REQUEST_METHOD", ex.requestMethod)
            put("PATH_INFO", "/$repo.git/$service")
            put("QUERY_STRING", ex.requestURI.rawQuery.orEmpty())
            put("REMOTE_ADDR", "127.0.0.1")
            ex.requestHeaders.getFirst("Content-Type")?.let { put("CONTENT_TYPE", it) }
            ex.requestHeaders.getFirst("Content-Encoding")?.let { put("HTTP_CONTENT_ENCODING", it) }
            ex.requestHeaders.getFirst("Git-Protocol")?.let { put("HTTP_GIT_PROTOCOL", it) }
        }
        pb.redirectError(if (verbose) ProcessBuilder.Redirect.INHERIT else ProcessBuilder.Redirect.DISCARD)
        val process = pb.start()
        val feeder = Thread {
            runCatching { process.outputStream.use { ex.requestBody.copyTo(it) } }
        }.apply { isDaemon = true; start() }
        process.inputStream.use { out ->
            var status = 200
            while (true) {
                val line = out.readLine() ?: break
                if (line.isEmpty()) break
                val name = line.substringBefore(':').trim()
                val value = line.substringAfter(':').trim()
                if (name.equals("Status", ignoreCase = true)) status = value.substringBefore(' ').toInt()
                else ex.responseHeaders.add(name, value)
            }
            ex.sendResponseHeaders(status, 0)
            ex.responseBody.use { out.copyTo(it) }
        }
        feeder.join(5_000)
        process.waitFor()
    }

    private fun basicPassword(ex: HttpExchange): String? {
        val header = ex.requestHeaders.getFirst("Authorization") ?: return null
        if (!header.startsWith("Basic ")) return null
        val decoded = runCatching { String(Base64.getDecoder().decode(header.substring(6).trim())) }.getOrNull() ?: return null
        return decoded.substringAfter(':', "").takeIf { it.isNotEmpty() }
    }

    private fun HttpExchange.askForLogin() {
        responseHeaders.add("WWW-Authenticate", "Basic realm=\"GitHub\"")
        reply(401, "Repository not found or login required.")
    }

    private fun InputStream.readLine(): String? {
        val sb = StringBuilder()
        while (true) {
            val b = read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) return sb.toString().removeSuffix("\r")
            sb.append(b.toChar())
        }
    }

    companion object {
        private val GIT_PATH = Regex("""^/([^/]+/[^/]+?)(?:\.git)?/(info/refs|git-upload-pack)$""")
        private val INSTALLATION_REPOS = Regex("""^/user/installations/(\d+)/repositories$""")
        const val APP_SLUG = "fake-app"
        private val REPO_API = Regex("""^/repos/([^/]+/[^/]+)/(.+)$""")
        private val REPO_ROOT = Regex("""^/repos/([^/]+/[^/]+)$""")
        private val HEAD_REF = Regex("""^git/refs?/heads/(.+)$""")
        private val GIT_COMMIT = Regex("""^git/commits/([0-9a-f]{40})$""")
        private val CONTENTS = Regex("""^contents/(.+)$""")
        private val BRANCH = Regex("""^branches/(.+)$""")
        private val PULL_COMMENTS = Regex("""^pulls/(\d+)/comments$""")
        private val PULL = Regex("""^pulls/(\d+)$""")
        private val ISSUE = Regex("""^issues/(\d+)$""")
        private val PULL_REVIEWS = Regex("""^pulls/(\d+)/reviews$""")
        private val PULL_REVIEW_COMMENTS = Regex("""^pulls/(\d+)/reviews/(\d+)/comments$""")
        private val PULL_REPLIES = Regex("""^pulls/(\d+)/comments/(\d+)/replies$""")
        private val ISSUE_COMMENTS = Regex("""^issues/(\d+)/comments$""")
        private val COMMIT_COMMENTS = Regex("""^commits/([0-9a-f]+)/comments$""")
        private val COMMIT = Regex("""^commits/([0-9a-f]+)$""")
        private const val LETTERS = "BCDFGHJKLMNPQRSTVWXZ"
        private const val ALNUM = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        private const val NOT_FOUND = """{"message":"Not Found","documentation_url":"https://docs.github.com/rest"}"""

        fun gitAvailable(): Boolean = runCatching {
            ProcessBuilder("git", "http-backend").redirectErrorStream(true).start().apply { outputStream.close() }.waitFor()
            true
        }.getOrDefault(false)

        /**
         * تشغيل مستقل: --port 8099 --repos <dir> --user <token>=<login> --private owner/name --deny <token>=owner/name
         *   --pull owner/name=<head>:<base> (Pull Request مفتوح) --without <token>=<permission> --no-issues owner/name
         *   --client <id> (معرّف تطبيق يُقبل الدخول به برمز الجهاز) --token-life <ثوانٍ> (عمر الرمز الصادر)
         *   --installed <login>=owner/name,owner/name (المستودعات التي ثُبّت عليها تطبيق GitHub لهذا المستخدم)
         * الرموز تُعطى عند التشغيل، ولا يُكتب أي رمز في المستودع.
         */
        @JvmStatic
        fun main(args: Array<String>) {
            fun values(flag: String) = args.toList().windowed(2).filter { it[0] == flag }.map { it[1] }
            val fake = FakeGitHub(
                reposRoot = values("--repos").firstOrNull()?.let(::File),
                port = values("--port").firstOrNull()?.toInt() ?: 8099,
                anyAddress = true,
                verbose = true,
            )
            values("--user").forEach { fake.users[it.substringBefore('=')] = User(it.substringAfter('='), "Fake ${it.substringAfter('=')}") }
            fake.privateRepos += values("--private")
            values("--deny").forEach { fake.denied[it.substringBefore('=')] = setOf(it.substringAfter('=')) }
            values("--pull").forEach { v ->
                val repo = v.substringBefore('=')
                val number = fake.pulls.count { it.repo == repo } + 1
                fake.pulls += Pull(repo, number, v.substringAfter('=').substringBefore(':'), v.substringAfter(':'))
            }
            values("--without").forEach { v -> fake.missing.merge(v.substringBefore('='), setOf(v.substringAfter('='))) { a, b -> a + b } }
            fake.issuesDisabled += values("--no-issues")
            fake.clients += values("--client")
            values("--installed").forEach { v -> fake.installed[v.substringBefore('=')] = v.substringAfter('=').split(',').filter { it.isNotEmpty() }.toSet() }
            values("--token-life").firstOrNull()?.let { fake.tokenLifetime = it.toLong() }
            println("fake GitHub on port ${fake.port}: api at /api, repositories at /<owner>/<name>.git")
            Thread.currentThread().join()
        }
    }
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

fun HttpExchange.reply(status: Int, body: String, contentType: String = "application/json; charset=utf-8") {
    val bytes = body.toByteArray()
    responseHeaders.add("Content-Type", contentType)
    sendResponseHeaders(status, bytes.size.toLong().let { if (it == 0L) -1 else it })
    if (bytes.isNotEmpty()) responseBody.use { it.write(bytes) }
}
