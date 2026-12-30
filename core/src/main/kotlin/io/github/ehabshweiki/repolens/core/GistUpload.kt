package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.Serializable
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * الـ gist الذي تُرسل إليه ملفات مستودع المحلية (P4.56): واحد لكل مستودع في التطبيق ([repoId])، يحدّثه كل إرسال
 * بعده فيحفظ GitHub نسخه السابقة. [owner] صاحبه، و[paths] ما أُرسل إليه من مسارات المستودع.
 */
@Serializable
data class GistTarget(
    val repoId: String,
    val gistId: String,
    val owner: String,
    val url: String,
    val public: Boolean = false,
    val description: String = "",
    val paths: List<String> = emptyList(),
    val at: Long = 0,
)

/** لماذا لا يحمل gist ملفاً. */
enum class GistUnfit {
    /** فيه بايت صفر، كما يحكم git. */
    BINARY,

    /** فارغ، أو مسافات فقط: يرفضه GitHub. */
    EMPTY,

    /** أكبر من [GistNames.MAX_BYTES]: يقطعه GitHub عند قراءته. */
    TOO_LARGE,

    /** ليس نصاً بـ UTF-8: لا يحمل gist إلا النص. */
    NOT_UTF8,
}

/** ما أُرسل: الـ gist الآن، والمسارات المرسلة، وأنه أُنشئ الآن، وأن القديم لم يُجد فأُنشئ غيره. */
class GistSendResult(val target: GistTarget, val sent: List<String>, val created: Boolean, val replaced: Boolean)

/**
 * أسماء الملفات في gist (P4.56): لا يحمل الـ gist مجلدات ولا «/» في الاسم، فيصير كل «/» في المسار «∕» (U+2215)،
 * ثابتاً بين الإرسالات فيحدّث الملفُّ نفسَه.
 */
object GistNames {
    const val SLASH = '\u2215'

    /** يقطع GitHub نص الملف فوق 1 MB عند قراءته. */
    const val MAX_BYTES = 1_000_000

    fun name(path: String): String = path.replace('/', SLASH)

    fun path(name: String): String = name.replace(SLASH, '/')

    /** الوصف المقترح لـ gist المستودع [repo] (owner/name). */
    fun description(repo: String): String = "Local files of $repo (RepoLens RTL)"

    /** نص [bytes] بـ UTF-8، أو null إن لم يكن نصاً سليماً. */
    fun text(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        null
    }

    /** لماذا لا يُرسل [bytes] إلى gist، أو null إن صلح. */
    fun unfit(bytes: ByteArray): GistUnfit? = when {
        bytes.size > MAX_BYTES -> GistUnfit.TOO_LARGE
        bytes.any { it == 0.toByte() } -> GistUnfit.BINARY
        else -> when (val t = text(bytes)) {
            null -> GistUnfit.NOT_UTF8
            else -> if (t.isBlank()) GistUnfit.EMPTY else null
        }
    }

    /** ما لا يُرسل من ملفات [paths] المحلية، وسببه. الكبير يُعرف بحجمه، والثنائي بأوله، بلا قراءته كله. */
    fun unfitLocal(local: LocalFiles, paths: List<String>): Map<String, GistUnfit> = paths.mapNotNull { p ->
        val size = local.length(p)
        val why = when {
            size < 0 -> null
            size > MAX_BYTES -> GistUnfit.TOO_LARGE
            local.isBinary(p) -> GistUnfit.BINARY
            else -> local.read(p)?.let(::unfit)
        }
        why?.let { p to it }
    }.toMap()
}

/** ما حُفظ من أهداف gist: هدف كل مستودع. */
object GistTargets {
    fun of(all: List<GistTarget>, repoId: String): GistTarget? = all.firstOrNull { it.repoId == repoId }

    fun put(all: List<GistTarget>, target: GistTarget): List<GistTarget> = all.filterNot { it.repoId == target.repoId } + target

    fun remove(all: List<GistTarget>, repoId: String): List<GistTarget> = all.filterNot { it.repoId == repoId }
}

/**
 * إرسال ملفات محلية إلى gist خارج المستودع (P4.56): لا commit ولا فرع. أول إرسال ينشئ gist (سرّياً ما لم يُطلب
 * العام)، وما بعده يحدّث الـ gist نفسه: الملف نفسه باسمه، والجديد يُضاف، وما لم يُرسل يبقى كما هو. gist لم يعد
 * موجوداً، أو ليس لهذا الحساب (لا يعدّله غير صاحبه)، يُنشأ غيره.
 */
class GistUpload(private val api: GitHubApi, private val now: () -> Long = System::currentTimeMillis) {

    fun send(repoId: String, target: GistTarget?, description: String, files: List<UploadFile>, public: Boolean = false): GistSendResult {
        val clean = files.map { f -> UploadNames.path(f.path)?.let { UploadFile(it, f.bytes) } }
        if (clean.isEmpty() || clean.any { it == null }) throw UploadException(UploadProblem.BAD_FILES, "No file, or a path that cannot be sent")
        val sent = clean.filterNotNull().associateBy { it.path }.values.toList()
        val unfit = sent.filter { GistNames.unfit(it.bytes) != null }.map { it.path }
        if (unfit.isNotEmpty()) throw UploadException(UploadProblem.NOT_TEXT, "A gist holds text only: ${unfit.joinToString()}", unfit)
        val named = sent.associate { GistNames.name(it.path) to GistNames.text(it.bytes)!! }
        if (named.size != sent.size) throw UploadException(UploadProblem.BAD_FILES, "Two paths with the same gist name")
        var replaced = false
        val updated = target?.let {
            try {
                api.saveGist(it.gistId, description, named)
            } catch (e: GitHubException) {
                // حُذف، أو لحساب آخر: GitHub يجيب «غير موجود» لمن لا يعدّله
                if (e.kind != GitHubErrorKind.NOT_FOUND) throw e
                replaced = true
                null
            }
        }
        val ref = updated ?: api.saveGist(null, description, named, public)
        val before = if (updated != null) target.paths else emptyList()
        val next = GistTarget(
            repoId = repoId,
            gistId = ref.id,
            owner = ref.owner ?: target?.owner.orEmpty(),
            url = ref.url,
            public = ref.public,
            description = description,
            paths = (before + sent.map { it.path }).distinct().sorted(),
            at = now(),
        )
        return GistSendResult(next, sent.map { it.path }, created = updated == null, replaced = replaced)
    }
}
