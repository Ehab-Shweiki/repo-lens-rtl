package io.github.ehabshweiki.repolens.core

import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** ملف يُرسل إلى المستودع (P4.55): مساره فيه ومحتواه. */
class UploadFile(val path: String, val bytes: ByteArray)

/** أين يذهب ما يُضاف (P4.55): Pull Request يراجعه صاحب المستودع، أو commit على الفرع مباشرة. */
enum class UploadMode { PULL_REQUEST, COMMIT }

/** ما يسمح به المستودع والفرع لهذا الحساب. */
data class UploadOptions(val canPush: Boolean, val branchProtected: Boolean) {
    /** فرع جديد في المستودع نفسه: يلزمه حق الكتابة. */
    val pullRequest: Boolean get() = canPush

    /** الفرع المحمي قد يرفض التحريك المباشر، فيُقترح Pull Request. */
    val commit: Boolean get() = canPush && !branchProtected

    /** الوجهة المقترحة: Pull Request ما أمكن، فهو الأسلم. */
    val suggested: UploadMode? get() = when {
        pullRequest -> UploadMode.PULL_REQUEST
        commit -> UploadMode.COMMIT
        else -> null
    }
}

/** ما أُنشئ: الـ commit، والفرع الذي هو عليه، والـ Pull Request إن كان. */
data class UploadResult(val commit: String, val branch: String, val pull: Posted?)

enum class UploadProblem {
    /** لا ملف، أو مسار غير صالح. */
    BAD_FILES,

    /** الملفات على الفرع كما هي: لا تغيير يُرسل. */
    NOTHING_CHANGED,

    /** تغيّر ملف منها على الموقع بعد آخر تحديث، فلا يُكتب فوقه دون أن يُرى. */
    CHANGED_ON_SITE,

    /** رفض الموقع تحريك الفرع: تغيّر في الأثناء، أو هو محمي. */
    BRANCH_REFUSED,
}

/** فشل الإرسال لسبب يُشرح للمستخدم، لا لخطأ في الشبكة أو الصلاحية (تلك [GitHubException]). */
class UploadException(val problem: UploadProblem, message: String, val paths: List<String> = emptyList()) : IOException(message)

/**
 * إضافة ملفات إلى مستودع على GitHub بلا استنساخ ولا push (P4.55): محتوى كل ملف، ثم شجرة فوق شجرة الفرع، ثم
 * commit واحد يجمعها كلها. ثم إما يُحرَّك الفرع إليه بلا قوة، أو يوضع على فرع جديد ومنه Pull Request إلى الفرع.
 * لا يُكتب فوق شيء لم يره المستخدم: الـ commit المباشر يُرفض إن تغيّر أحد ملفاته على الموقع بعد ما رآه.
 */
class RepoUpload(private val api: GitHubApi, private val now: () -> Long = System::currentTimeMillis) {

    /** ما يمكن في [repo] وفرعه [branch]. */
    fun options(repo: RemoteIdentity, branch: String): UploadOptions {
        val access = api.access(repo)
        val protected = access.canPush && api.branchProtected(repo, branch)
        return UploadOptions(access.canPush, protected)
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
        }
    }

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
