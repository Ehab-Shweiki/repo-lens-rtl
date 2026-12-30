package io.github.ehabshweiki.repolens.core

import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** ملف يُرسل إلى المستودع (P4.55): مساره فيه ومحتواه. */
class UploadFile(val path: String, val bytes: ByteArray)

/**
 * أين يذهب ما يُضاف (P4.55): Pull Request يراجعه صاحب المستودع، أو commit على الفرع مباشرة. ولمن لا يكتب في
 * المستودع (P4.56): Pull Request من فرع في نسخته المتفرعة (fork).
 */
enum class UploadMode { PULL_REQUEST, COMMIT, FORK_PULL_REQUEST }

/**
 * ما يسمح به المستودع والفرع لهذا الحساب. بلا حق الكتابة ([canPush] false): [login] صاحب الدخول، و[fork] نسخته
 * المتفرعة الموجودة، أو null فتُنشأ عند الإرسال إن سمح GitHub.
 */
data class UploadOptions(
    val canPush: Boolean,
    val branchProtected: Boolean,
    val login: String? = null,
    val fork: RemoteIdentity? = null,
) {
    /** فرع جديد في المستودع نفسه: يلزمه حق الكتابة. */
    val pullRequest: Boolean get() = canPush

    /** الفرع المحمي قد يرفض التحريك المباشر، فيُقترح Pull Request. */
    val commit: Boolean get() = canPush && !branchProtected

    /** فرع في نسخة الحساب المتفرعة، ومنه Pull Request: لمن لا يكتب في المستودع وحده. */
    val forkPullRequest: Boolean get() = !canPush && login != null

    /** الوجهة المقترحة: Pull Request ما أمكن، فهو الأسلم. */
    val suggested: UploadMode? get() = when {
        pullRequest -> UploadMode.PULL_REQUEST
        commit -> UploadMode.COMMIT
        forkPullRequest -> UploadMode.FORK_PULL_REQUEST
        else -> null
    }
}

/**
 * ما أُنشئ: الـ commit، والفرع الذي هو عليه، والـ Pull Request إن كان. من نسخة متفرعة (P4.56): [fork] مكان الفرع،
 * و[forkCreated] أنها أُنشئت الآن. وإن لم يفتح GitHub طلب السحب لهذا الدخول ([pullRefused]) بقي الفرع في النسخة،
 * و[compareUrl] صفحة GitHub التي يُفتح منها هناك.
 */
data class UploadResult(
    val commit: String,
    val branch: String,
    val pull: Posted?,
    val fork: RemoteIdentity? = null,
    val forkCreated: Boolean = false,
    val compareUrl: String? = null,
    val pullRefused: GitHubException? = null,
)

enum class UploadProblem {
    /** لا ملف، أو مسار غير صالح. */
    BAD_FILES,

    /** الملفات على الفرع كما هي: لا تغيير يُرسل. */
    NOTHING_CHANGED,

    /** تغيّر ملف منها على الموقع بعد آخر تحديث، فلا يُكتب فوقه دون أن يُرى. */
    CHANGED_ON_SITE,

    /** رفض الموقع تحريك الفرع: تغيّر في الأثناء، أو هو محمي. */
    BRANCH_REFUSED,

    /** لا نسخة متفرعة للحساب، ولم ينشئها GitHub لهذا الدخول (P4.56): تُنشأ من صفحته ([UploadException.url]). */
    FORK_REFUSED,

    /** النسخة المتفرعة موجودة، ولا يكتب فيها هذا الدخول (P4.56). */
    FORK_NOT_WRITABLE,

    /** أُنشئت النسخة المتفرعة ولم تجهز بعد دقيقة (P4.56): يُعاد الإرسال بعد قليل. */
    FORK_NOT_READY,

    /** ملف لا يحمله gist: ثنائي، أو فارغ، أو أكبر من حدّه، أو ليس نصاً بـ UTF-8 (P4.56). */
    NOT_TEXT,
}

/**
 * فشل الإرسال لسبب يُشرح للمستخدم، لا لخطأ في الشبكة أو الصلاحية (تلك [GitHubException]). [url]: صفحة على GitHub
 * يُكمل منها (صفحة إنشاء النسخة المتفرعة)، و[cause] جواب GitHub إن كان.
 */
class UploadException(
    val problem: UploadProblem,
    message: String,
    val paths: List<String> = emptyList(),
    val url: String? = null,
    cause: Throwable? = null,
) : IOException(message, cause)

/**
 * إضافة ملفات إلى مستودع على GitHub بلا استنساخ ولا push (P4.55): محتوى كل ملف، ثم شجرة فوق شجرة الفرع، ثم
 * commit واحد يجمعها كلها. ثم إما يُحرَّك الفرع إليه بلا قوة، أو يوضع على فرع جديد ومنه Pull Request إلى الفرع.
 * لا يُكتب فوق شيء لم يره المستخدم: الـ commit المباشر يُرفض إن تغيّر أحد ملفاته على الموقع بعد ما رآه.
 */
class RepoUpload(
    private val api: GitHubApi,
    private val now: () -> Long = System::currentTimeMillis,
    /** الانتظار بين محاولات الكتابة في نسخة متفرعة أُنشئت للتو، بالميلي ثانية. */
    private val pause: (Long) -> Unit = { Thread.sleep(it) },
) {

    /** ما يمكن في [repo] وفرعه [branch]؛ وبلا حق الكتابة: صاحب الدخول ونسخته المتفرعة إن كانت. */
    fun options(repo: RemoteIdentity, branch: String): UploadOptions {
        val access = api.access(repo)
        if (access.canPush) return UploadOptions(true, api.branchProtected(repo, branch))
        val login = api.user().login
        return UploadOptions(false, false, login, api.forkOf(repo, login)?.repo)
    }

    /**
     * يرسل [files] إلى [branch] بالوجهة [mode]. [seenHead]: آخر commit للفرع رآه المستخدم، و[seen] معرّف كل ملف
     * فيه (null: لم يكن فيه)؛ إن تقدّم الفرع بعده وتغيّر ملف منها رُفض الـ commit المباشر ([UploadProblem.CHANGED_ON_SITE]).
     */
    fun send(
        repo: RemoteIdentity,
        branch: String,
        files: List<UploadFile>,
        mode: UploadMode,
        message: String,
        pullTitle: String = message,
        pullBody: String = UploadNames.body(files.map { it.path }),
        seenHead: String? = null,
        seen: Map<String, String?> = emptyMap(),
    ): UploadResult {
        val clean = files.map { f -> UploadNames.path(f.path)?.let { UploadFile(it, f.bytes) } }
        if (clean.isEmpty() || clean.any { it == null }) throw UploadException(UploadProblem.BAD_FILES, "No file, or a path that cannot be in a repository")
        val sent = clean.filterNotNull().associateBy { it.path }.values.toList()
        val head = api.branchHead(repo, branch)
        if (mode == UploadMode.COMMIT && seenHead != null && head != seenHead) {
            val changed = sent.filter { it.path in seen && api.fileId(repo, it.path, head) != seen[it.path] }.map { it.path }
            if (changed.isNotEmpty()) {
                throw UploadException(UploadProblem.CHANGED_ON_SITE, "Changed on the site since the last refresh: ${changed.joinToString()}", changed)
            }
        }
        val base = api.commitTree(repo, head)
        if (mode == UploadMode.FORK_PULL_REQUEST) return sendFromFork(repo, branch, sent, head, base, message, pullTitle, pullBody)
        val blobs = sent.associate { it.path to api.createBlob(repo, it.bytes) }
        val tree = api.createTree(repo, base, blobs)
        if (tree == base) throw UploadException(UploadProblem.NOTHING_CHANGED, "The files are already on $branch as they are")
        val commit = api.createCommit(repo, message.ifBlank { UploadNames.message(sent.map { it.path }, emptySet()) }, tree, head)
        return when (mode) {
            UploadMode.COMMIT -> {
                try {
                    api.moveBranch(repo, branch, commit)
                } catch (e: GitHubException) {
                    // 422: ليس بعد رأس الفرع (تغيّر في الأثناء)، أو فرع محمي
                    if (e.status == 422 || e.status == 409) throw UploadException(UploadProblem.BRANCH_REFUSED, e.message ?: "The branch was not moved")
                    throw e
                }
                UploadResult(commit, branch, null)
            }
            UploadMode.PULL_REQUEST -> {
                val name = newBranch(repo, UploadNames.branch(sent.map { it.path }, now()), commit)
                val pull = api.createPull(repo, pullTitle.ifBlank { message }, name, branch, pullBody)
                UploadResult(commit, name, pull)
            }
            UploadMode.FORK_PULL_REQUEST -> error("sent from the fork above")
        }
    }

    /**
     * من نسخة الحساب المتفرعة (P4.56): الـ commit فيها فوق رأس [branch] في المستودع نفسه ([head]، فشبكة النسخ على
     * GitHub تتشارك الكائنات، ولا يلزم أن تكون النسخة محدّثة)، على فرع جديد فيها، ومنه Pull Request إلى [branch].
     */
    private fun sendFromFork(
        repo: RemoteIdentity,
        branch: String,
        sent: List<UploadFile>,
        head: String,
        base: String,
        message: String,
        pullTitle: String,
        pullBody: String,
    ): UploadResult {
        val (fork, created) = forkFor(repo)
        val target = fork.repo
        val blobs = LinkedHashMap<String, String>()
        for (f in sent) blobs[f.path] = if (created && blobs.isEmpty()) firstBlob(repo, target, f.bytes) else inFork(repo, target) { api.createBlob(target, f.bytes) }
        val tree = inFork(repo, target) { api.createTree(target, base, blobs) }
        if (tree == base) throw UploadException(UploadProblem.NOTHING_CHANGED, "The files are already on $branch as they are")
        val commit = inFork(repo, target) { api.createCommit(target, message.ifBlank { UploadNames.message(sent.map { it.path }, emptySet()) }, tree, head) }
        val name = inFork(repo, target) { newBranch(target, UploadNames.branch(sent.map { it.path }, now()), commit) }
        // «owner:branch»: يجد GitHub الفرع في نسخة الحساب من شبكة المستودع، أياً كان اسمها
        val headRef = "${target.owner}:$name"
        return try {
            val pull = api.createPull(repo, pullTitle.ifBlank { message }, headRef, branch, pullBody, maintainerCanModify = true)
            UploadResult(commit, name, pull, target, created)
        } catch (e: GitHubException) {
            // تطبيق GitHub غير مثبّت على المستودع، أو رمز لا يكتب فيه: الفرع في النسخة، وطلب السحب يُفتح من صفحة GitHub
            if (e.status != 403 && e.status != 404 && e.status != 422) throw e
            UploadResult(commit, name, null, target, created, UploadNames.compare(repo, branch, target, name), e)
        }
    }

    /** نسخة الحساب المتفرعة من [repo]، أو نسخة يُنشئها GitHub الآن (الثاني true). */
    private fun forkFor(repo: RemoteIdentity): Pair<ForkInfo, Boolean> {
        val login = api.user().login
        api.forkOf(repo, login)?.let { fork ->
            if (!fork.canPush) throw UploadException(UploadProblem.FORK_NOT_WRITABLE, "The account may not write in its fork ${fork.repo.owner}/${fork.repo.name}", url = fork.webUrl ?: UploadNames.web(fork.repo))
            return fork to false
        }
        val made = try {
            api.createFork(repo)
        } catch (e: GitHubException) {
            // رمز دقيق أو تطبيق بلا Administration: write، أو مستودع لا تُنشأ منه نسخ
            if (e.kind != GitHubErrorKind.FORBIDDEN && e.kind != GitHubErrorKind.NOT_FOUND && e.status != 422) throw e
            throw UploadException(UploadProblem.FORK_REFUSED, "GitHub did not fork ${repo.owner}/${repo.name} for this sign-in", url = UploadNames.forkPage(repo), cause = e)
        }
        return made to true
    }

    /** أول محتوى في نسخة أُنشئت للتو: ينشئها GitHub في الخلفية، فيُعاد حتى تجهز، نحو دقيقة. */
    private fun firstBlob(repo: RemoteIdentity, target: RemoteIdentity, bytes: ByteArray): String {
        for (i in 0..FORK_WAITS.size) {
            try {
                return api.createBlob(target, bytes)
            } catch (e: GitHubException) {
                // 404: النسخة لم تظهر بعد، و409: مستودعها فارغ بعد
                if (e.status != 404 && e.status != 409) throw inFork(repo, target, e)
            }
            if (i < FORK_WAITS.size) pause(FORK_WAITS[i])
        }
        throw UploadException(UploadProblem.FORK_NOT_READY, "The new fork ${target.owner}/${target.name} is not ready yet", url = UploadNames.web(target))
    }

    /** ما يرفضه GitHub في النسخة المتفرعة (غير موجودة لهذا الدخول، أو ممنوع): لا يكتب فيها. */
    private inline fun <T> inFork(repo: RemoteIdentity, target: RemoteIdentity, block: () -> T): T = try {
        block()
    } catch (e: GitHubException) {
        throw inFork(repo, target, e)
    }

    private fun inFork(repo: RemoteIdentity, target: RemoteIdentity, e: GitHubException): IOException =
        if (e.kind != GitHubErrorKind.NOT_FOUND && e.kind != GitHubErrorKind.FORBIDDEN) e
        else UploadException(UploadProblem.FORK_NOT_WRITABLE, "The account may not write in its fork ${target.owner}/${target.name} of ${repo.owner}/${repo.name}", url = UploadNames.web(target), cause = e)

    /** فرع جديد باسم [name]، أو بلاحقة رقم إن أخذه فرع آخر. */
    private fun newBranch(repo: RemoteIdentity, name: String, sha: String): String {
        for (n in 1..MAX_BRANCH_TRIES) {
            val candidate = if (n == 1) name else "$name-$n"
            try {
                api.createBranch(repo, candidate, sha)
                return candidate
            } catch (e: GitHubException) {
                // 422: الاسم مأخوذ
                if (e.status != 422 || n == MAX_BRANCH_TRIES) throw e
            }
        }
        error("unreachable")
    }

    private companion object {
        const val MAX_BRANCH_TRIES = 5

        /** الانتظار بين محاولات الكتابة في نسخة جديدة: نحو دقيقة كلها. */
        val FORK_WAITS = longArrayOf(1_000, 2_000, 3_000, 5_000, 8_000, 10_000, 10_000, 10_000, 10_000)
    }
}

/** الأسماء المقترحة لما يُرسل (P4.55): رسالة الـ commit، والفرع الجديد، ووصف الـ Pull Request. */
object UploadNames {
    private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT).withZone(ZoneOffset.UTC)

    /** مسار صالح في مستودع، أو null: بلا «..» ولا «.git» ولا جزء فارغ. */
    fun path(path: String): String? {
        val p = LocalFiles.normalize(path)?.takeIf { it.isNotEmpty() } ?: return null
        if (p.split('/').any { it.equals(".git", ignoreCase = true) || it.any(Char::isISOControl) }) return null
        return p
    }

    /** «Add a.md» أو «Update a.md» لملف واحد، و«Add 3 files» أو «Update 3 files» أو «Add and update 3 files» لعدة. */
    fun message(paths: List<String>, existing: Set<String>): String {
        if (paths.size == 1) return (if (paths[0] in existing) "Update " else "Add ") + paths[0].substringAfterLast('/')
        val updated = paths.count { it in existing }
        return when (updated) {
            0 -> "Add ${paths.size} files"
            paths.size -> "Update ${paths.size} files"
            else -> "Add and update ${paths.size} files"
        }
    }

    /** فرع جديد: `repolens/<اسم أول ملف>-<الوقت>`، بحروف لاتينية وأرقام وشرطات فقط. */
    fun branch(paths: List<String>, at: Long): String {
        val stem = paths.firstOrNull()?.substringAfterLast('/')?.substringBeforeLast('.').orEmpty()
        val slug = stem.lowercase(Locale.ROOT).map { if (it in 'a'..'z' || it in '0'..'9') it else '-' }.joinToString("")
            .replace(Regex("-+"), "-").trim('-').take(MAX_SLUG).trim('-').ifEmpty { "files" }
        return "repolens/$slug-${STAMP.format(Instant.ofEpochMilli(at))}"
    }

    /** وصف الـ Pull Request: الملفات المضافة. */
    fun body(paths: List<String>): String =
        "Files added with RepoLens RTL:\n\n" + paths.joinToString("\n") { "- `$it`" }

    /** صفحة المستودع على موقعه. */
    fun web(repo: RemoteIdentity): String = "https://${repo.host}/${enc(repo.owner)}/${enc(repo.name)}"

    /** صفحة GitHub التي تُنشأ منها نسخة متفرعة من [repo] (P4.56). */
    fun forkPage(repo: RemoteIdentity): String = "${web(repo)}/fork"

    /**
     * مقارنة [base] في [repo] بالفرع [branch] في النسخة [fork]، وفيها زر فتح طلب السحب (P4.56). نسخة باسم غير اسم
     * المستودع يُذكر اسمها: «owner:name:branch».
     */
    fun compare(repo: RemoteIdentity, base: String, fork: RemoteIdentity, branch: String): String {
        val head = if (fork.name.equals(repo.name, ignoreCase = true)) "${enc(fork.owner)}:${ref(branch)}" else "${enc(fork.owner)}:${enc(fork.name)}:${ref(branch)}"
        return "${web(repo)}/compare/${ref(base)}...$head?expand=1"
    }

    private fun enc(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

    /** اسم فرع في رابط: أجزاؤه مرمَّزة، والفواصل باقية. */
    private fun ref(branch: String): String = branch.split('/').joinToString("/") { enc(it) }

    private const val MAX_SLUG = 40
}

/**
 * إرسال ملفات محلية من نسخة مستودع (P4.55): ما يُرسل من [LocalFiles]، وما رآه المستخدم من الفرع في نسخته (رأسه
 * ومعرّف كل ملف فيه)، وبعد الـ commit والتحديث حذف النسخ المحلية التي صار في الفرع مثلها تماماً.
 */
object LocalUpload {
    /** [existing]: ما كان منها في الفرع (فرسالته «Update»). */
    class Prepared(val files: List<UploadFile>, val seenHead: String?, val seen: Map<String, String?>, val existing: Set<String>)

    /** ملفات [paths] المحلية كما هي الآن؛ ملف لم يعد موجوداً يُترك. */
    fun prepare(local: LocalFiles, git: GitRepo?, branch: String, paths: List<String>): Prepared {
        val files = paths.distinct().mapNotNull { p -> local.read(p)?.let { UploadFile(p, it) } }
        val seen = files.associate { f -> f.path to git?.let { runCatching { it.blobId(branch, f.path) }.getOrNull() } }
        return Prepared(files, git?.resolveCommit(branch)?.name, seen, seen.filterValues { it != null }.keys)
    }

    /** يحذف من [paths] كل ملف محلي صار في [branch] بالمحتوى نفسه، ويعيد ما حُذف. ما اختلف يبقى. */
    fun removeSent(local: LocalFiles, git: GitRepo, branch: String, paths: List<String>): List<String> =
        paths.filter { p ->
            val mine = local.read(p) ?: return@filter false
            val there = runCatching { git.readFile(branch, p) }.getOrNull() ?: return@filter false
            mine.contentEquals(there) && local.delete(p)
        }
}
