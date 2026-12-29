package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import org.eclipse.jgit.diff.Edit
import org.eclipse.jgit.diff.HistogramDiff
import org.eclipse.jgit.diff.RawText
import org.eclipse.jgit.diff.RawTextComparator
import java.io.File

/**
 * ملاحظة سريعة: نص يكتبه المستخدم على عبارة ظلّلها داخل عنصر من ملف، أو على عدة عبارات معاً. تبقى
 * على الجهاز ولا تُرسَل إلى GitHub. موضع كل عبارة commit وسطور عنصرها فيه، والعبارة وترتيب ظهورها في
 * نص العنصر، ونص العنصر كله حين كُتبت: بها تُتبَّع في النسخ الأخرى من الملف.
 * العبارة الأولى في حقول الملاحظة نفسها، والتي أُضيفت معها في [more]؛ تشترك كلها في النص والتاريخ.
 */
@Serializable
data class Note(
    val id: String,
    val repoId: String,
    val path: String,
    /** الـ commit الذي كُتبت عليه (SHA كامل). */
    val commit: String,
    /** سطور العنصر في تلك النسخة: تبدأ من 1، والنهاية داخلة. */
    val line: Int,
    val lineEnd: Int,
    /** العبارة المظلَّلة كما تُقرأ في العارض (لا مصدر Markdown)، بمسافات مضمومة. */
    val phrase: String,
    /** أي ظهور للعبارة في نص العنصر (من 0): العبارة قد تتكرر فيه. */
    val occurrence: Int = 0,
    /** نص العنصر كله حين كُتبت: يُقارَن بالعنصر بعد تغيّره، ويُعرض إن تغيّر أو حُذف. */
    val context: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    /** العبارات الأخرى للملاحظة نفسها، بعد الأولى. */
    val more: List<NotePart> = emptyList(),
    /** النسخة التي كُتبت عليها أول مرة (P4.51)؛ null في ملاحظة سبقت السجلّ: نسختها [commit]. */
    val createdOn: String? = null,
    /** متى كُتب نصها الحالي ([body])؛ null: [updatedAt]. تغيير العبارات وحده لا يغيّره. */
    val bodyAt: Long? = null,
    /** النسخة المعروضة حين كُتب نصها الحالي؛ null: نسخة الملاحظة. */
    val bodyCommit: String? = null,
    /** نصوصها السابقة، الأقدم أولاً: كل تعديل لنصها يضيف ما كان قبله، ولا يضيف تحديثُ المستودع شيئاً. */
    val history: List<NoteRevision> = emptyList(),
    /**
     * كاتبها إن وصلت من رابط مشاركة غيره (P4.52): تُعرض للقراءة فقط، ولا تُحفظ في notes.json. null لملاحظات
     * المستخدم نفسه.
     */
    val author: String? = null,
) {
    val range: LineRange get() = LineRange(line, lineEnd)

    /** من ملاحظات الآخرين: لا تُعدَّل ولا تُحذف هنا. */
    val readOnly: Boolean get() = author != null

    /** أول تسجيل لها: نصها الأول ومتى كُتب وعلى أي نسخة. */
    val first: NoteRevision get() = history.firstOrNull() ?: current

    /** نصها الحالي بتاريخه ونسخته. */
    val current: NoteRevision get() = NoteRevision(body, bodyAt ?: updatedAt, bodyCommit ?: createdOn ?: commit)

    /** نصوصها كلها، الأقدم أولاً والحالي آخراً. */
    val bodies: List<NoteRevision> get() = history + current

    /**
     * الملاحظة بعد تعديلها في [now] وهي معروضة على النسخة [shown]: نصها [body] وعباراتها [parts]. إن تغيّر
     * نصها حُفظ ما كان قبله في [history] بتاريخه ونسخته؛ وإن تغيّرت عباراتها وحدها لم يُضف شيء.
     */
    fun edited(body: String, parts: List<NotePart>, now: Long, shown: String?): Note {
        val text = body.trim()
        val base = if (text == this.body) copy(updatedAt = now, bodyAt = bodyAt ?: updatedAt)
        else copy(
            body = text, updatedAt = now, bodyAt = now, bodyCommit = shown,
            createdOn = createdOn ?: commit, history = history + current,
        )
        return base.withParts(parts)
    }

    /** عباراتها كلها بالترتيب، لكلٍّ نسختها. */
    val parts: List<NotePart>
        get() = listOf(NotePart(line, lineEnd, phrase, occurrence, context, commit)) + more.map { it.copy(commit = it.commit ?: commit) }

    companion object {
        /** ملاحظة جديدة على عبارات [parts] بترتيبها (نسختها نسخة الأولى)، بنص [body] وتاريخ واحد [now]. */
        fun create(id: String, repoId: String, path: String, parts: List<NotePart>, body: String, now: Long): Note {
            require(parts.isNotEmpty()) { "a note has a phrase" }
            val first = parts[0]
            val c = requireNotNull(first.commit) { "the first phrase names its commit" }
            return Note(
                id = id, repoId = repoId, path = path, commit = c, line = first.line, lineEnd = first.lineEnd,
                phrase = first.phrase, occurrence = first.occurrence, context = first.context, body = body.trim(), createdAt = now,
                createdOn = c,
            ).withParts(parts)
        }
    }

    /** الملاحظة نفسها بعبارات [parts] (لكلٍّ نسختها، أو نسخة الملاحظة): الأولى في حقولها والباقي في [more]. */
    fun withParts(parts: List<NotePart>): Note {
        require(parts.isNotEmpty()) { "a note has a phrase" }
        val first = parts[0]
        val c = first.commit ?: commit
        return copy(
            commit = c, line = first.line, lineEnd = first.lineEnd, phrase = first.phrase, occurrence = first.occurrence,
            context = first.context,
            more = parts.drop(1).map { p -> p.copy(commit = (p.commit ?: commit).takeIf { it != c }) },
        )
    }
}

/** نص كانت عليه ملاحظة (P4.51): النص، ومتى كُتب، والنسخة المعروضة حينها (مرجع لا أكثر). */
@Serializable
data class NoteRevision(val body: String, val at: Long, val commit: String? = null)

/**
 * ما يُعرض من سجلّ الملاحظة (P4.51)، في نصها وفي النص الذي كُتبت عليه: الأخير وحده، أو الأخير وما قبل
 * آخر تعديل، أو الأخير ومعه عدد يُختار من التعديلات السابقة.
 */
@Serializable
enum class NoteHistoryView { LATEST, PREVIOUS, LAST_N }

object NoteHistory {
    /** آخر ما يُعرض من [all] (الأقدم أولاً) بالخيار [view]، و[count] عدد السابقة في [NoteHistoryView.LAST_N]. */
    fun <T> pick(all: List<T>, view: NoteHistoryView, count: Int): List<T> = when (view) {
        NoteHistoryView.LATEST -> all.takeLast(1)
        NoteHistoryView.PREVIOUS -> all.takeLast(2)
        NoteHistoryView.LAST_N -> all.takeLast(count.coerceAtLeast(1) + 1)
    }

    /** كم بقي مخفياً من [all] بالخيار نفسه. */
    fun <T> hidden(all: List<T>, view: NoteHistoryView, count: Int): Int = all.size - pick(all, view, count).size

    /**
     * الـ commit كما يُذكر في الملاحظة (P4.53): رمزه القصير ثم ترتيبه على الفرع ([numbers]: من
     * [GitRepo.commitNumbers])، كما في السجلّ: «abc1234 #12». بلا ترتيب إن لم يكن على الفرع أو كان الاستنساخ
     * سطحياً (الخريطة فارغة).
     */
    fun commitTag(sha: String?, numbers: Map<String, Int>): String {
        if (sha.isNullOrEmpty()) return ""
        return sha.take(7) + (numbers[sha]?.let { " #$it" } ?: "")
    }
}

/**
 * مرحلة من النص الذي كُتبت عليه عبارة (P4.51): النص في النسخة التي كُتبت عليها، ثم كل commit غيّره فعلاً.
 * commit لم يمسّه لا يضيف مرحلة. [text] سطور العنصر في الملف بعد ذلك الـ commit، وnull إن حُذف. [hasPhrase]:
 * العبارة ما زالت فيه.
 */
data class NoteStage(
    val commit: String,
    val message: String,
    /** بالثواني منذ 1970، كما في [CommitInfo]. */
    val time: Long,
    val text: String?,
    val hasPhrase: Boolean,
)

object NoteStages {
    /** حروف النص وأرقامه وحدها، بحالة صغيرة: لتُعرف العبارة المقروءة في سطور Markdown. */
    private fun letters(s: String) = buildString { s.forEach { if (it.isLetterOrDigit()) append(it.lowercaseChar()) } }

    /**
     * مراحل نص عبارة [part]: [start] نص الملف في نسختها، و[later] ما بعدها من commits غيّرت الملف (الأقدم أولاً)
     * ونص الملف في كلٍّ منها (null: حُذف). تقف عند حذف العنصر.
     */
    fun of(part: NotePart, start: Pair<CommitInfo, String>, later: List<Pair<CommitInfo, String?>>): List<NoteStage> {
        val phrase = letters(part.phrase)
        fun stage(c: CommitInfo, text: String?) = NoteStage(c.id, c.shortMessage, c.time, text, text != null && letters(text).contains(phrase))
        var text = start.second
        var range = part.range
        val out = arrayListOf(stage(start.first, CommentLines.source(text, range) ?: part.context))
        for ((c, next) in later) {
            if (next == null) {
                out += stage(c, null)
                break
            }
            when (val f = NoteTracking.follow(text, next, range) ?: break) {
                is NoteFollow.Same -> range = f.range
                is NoteFollow.Changed -> {
                    if (f.from == f.to) {
                        out += stage(c, null)
                        break
                    }
                    range = LineRange(f.from + 1, f.to)
                    val now = CommentLines.source(next, range)
                    // سطور تغيّرت حوله والعنصر نفسه كما كان: لا مرحلة جديدة
                    if (now != out.last().text) out += stage(c, now)
                }
            }
            text = next
        }
        return out
    }

    /**
     * مراحل كل عبارة من [note] حتى رأس [tip] في [git]: من سجلّ الملف (مع إعادة التسمية) ما جاء بعد نسخة
     * العبارة. null لعبارة لا تُعرف نسختها في المستودع.
     */
    fun of(note: Note, git: GitRepo, tip: String): List<List<NoteStage>?> {
        val all = git.fileHistory(tip, note.path)
        return note.parts.map { p ->
            val c = p.commit ?: return@map null
            val info = git.commit(c) ?: return@map null
            val before = git.fileHistory(c, note.path).mapTo(HashSet()) { it.commit.id }
            val start = git.readFile(c, note.path)?.toString(Charsets.UTF_8) ?: return@map null
            val later = all.filter { it.commit.id !in before }.reversed()
                .map { fc -> fc.commit to git.readFile(fc.commit.id, fc.path)?.toString(Charsets.UTF_8) }
            of(p, info to start, later)
        }
    }
}

/**
 * عبارة من ملاحظة: سطور عنصرها، والعبارة كما تُقرأ، وأي ظهور لها فيه، ونص العنصر. [commit] نسختها
 * إن خالفت نسخة الملاحظة (أُضيفت وهي معروضة على نسخة أخرى)، وإلا null.
 */
@Serializable
data class NotePart(
    val line: Int,
    val lineEnd: Int,
    val phrase: String,
    val occurrence: Int = 0,
    val context: String,
    val commit: String? = null,
) {
    val range: LineRange get() = LineRange(line, lineEnd)
}

/**
 * عبارة حدّدها المستخدم في العارض (رسالة `noteSelect`): سطور عنصرها (من 1، والنهاية داخلة)، والعبارة كما
 * تُقرأ، وأي ظهور لها في نص العنصر، ونص العنصر كله. عليها تُكتب ملاحظة، أو تُضاف إلى ملاحظة تُكتب.
 */
data class NoteSelection(val line: Int, val lineEnd: Int, val phrase: String, val occurrence: Int, val context: String) {
    /** عبارة من ملاحظة على نسخة [commit]. */
    fun toPart(commit: String) = NotePart(line, lineEnd, phrase, occurrence, context, commit)

    /** هي عبارة [p] نفسها: سطرها، ونصها، وترتيب ظهورها. */
    fun sameAs(p: NotePart) = p.line == line && p.phrase == phrase && p.occurrence == occurrence

    companion object {
        /** من رسالة `noteSelect`؛ null إن لم تحمل عبارة (زال التحديد، أو ليس في عنصر). */
        fun of(msg: JsonObject): NoteSelection? {
            fun str(k: String) = (msg[k] as? JsonPrimitive)?.contentOrNull
            fun int(k: String) = (msg[k] as? JsonPrimitive)?.intOrNull
            val line = int("line") ?: return null
            val lineEnd = int("lineEnd") ?: return null
            val phrase = str("phrase").orEmpty()
            if (line < 1 || lineEnd < line || phrase.isBlank()) return null
            return NoteSelection(line, lineEnd, phrase, int("occurrence") ?: 0, str("context").orEmpty())
        }
    }
}

/** حفظ الملاحظات في ملف JSON مستقل (notes.json)، بكتابة ذرّية. */
class NoteStore(private val file: File) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }
    private val serializer = ListSerializer(Note.serializer())

    fun load(): List<Note> = try {
        if (file.exists()) json.decodeFromString(serializer, file.readText()) else emptyList()
    } catch (_: Exception) {
        // ملف تالف: نحتفظ بنسخة منه، فالملاحظات كتبها المستخدم بيده
        file.copyTo(File(file.parentFile, file.name + ".broken"), overwrite = true)
        emptyList()
    }

    @Synchronized
    fun save(notes: List<Note>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(serializer, notes))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }
}

/** أين صار عنصر في نسخة أخرى من الملف. */
sealed interface NoteFollow {
    /** سطوره لم تتغيّر، وقد تكون تحرّكت. */
    data class Same(val range: LineRange) : NoteFollow

    /**
     * سطوره تغيّرت أو حُذفت: [from] و[to] سطور النسخة الأخرى التي حلّت محلها (من 0، والنهاية خارجة)،
     * ومعها ما أُضيف ملاصقاً لها. [from] == [to] إن حُذفت كلها: موضعها بين سطرين.
     * يبحث العارض عن العبارة هناك.
     */
    data class Changed(val from: Int, val to: Int) : NoteFollow
}

object NoteTracking {
    /** أين صارت سطور [range] من [oldText] في [newText]؛ null إن خرجت عن الملف القديم. */
    fun follow(oldText: String, newText: String, range: LineRange): NoteFollow? {
        CommentLines.map(oldText, newText, range)?.let { return NoteFollow.Same(it) }
        val a = RawText(oldText.toByteArray(Charsets.UTF_8))
        if (range.lineEnd > a.size()) return null
        val b = RawText(newText.toByteArray(Charsets.UTF_8))
        val edits = HistogramDiff().diff(RawTextComparator.DEFAULT, a, b)
        val from = boundary(edits, range.line - 1, start = true)
        val to = boundary(edits, range.lineEnd, start = false)
        return NoteFollow.Changed(from, maxOf(from, to))
    }

    /** حدّ بين سطرين (من 0) في النسخة القديمة، في النسخة الجديدة. ما أُدرج عند الحدّ يُضمّ إلى المدى. */
    private fun boundary(edits: List<Edit>, p: Int, start: Boolean): Int {
        var shift = 0
        for (e in edits) {
            val before = e.endA < p || (e.endA == p && e.lengthA > 0)
            when {
                before -> shift += e.lengthB - e.lengthA
                // الحدّ داخل تغيير، أو إدراج عنده
                (if (start) e.beginA <= p else e.beginA < p) -> return if (start) e.beginB else e.endB
                !start && e.lengthA == 0 && e.beginA == p -> return e.endB
                else -> break
            }
        }
        return p + shift
    }
}

/**
 * ملاحظة وموضع كل عبارة منها في النسخة المعروضة: [follow] للأولى و[more] للباقية بترتيبها.
 * null: لا يُعرف موضعها (نسختها غير موجودة محلياً).
 */
data class NotePlace(val note: Note, val follow: NoteFollow?, val more: List<NoteFollow?> = emptyList()) {
    val follows: List<NoteFollow?> get() = listOf(follow) + more
}

object NotePlacement {
    /**
     * مواضع ملاحظات ملف في نسخة [commit] منه. المكتوبة على النسخة نفسها في سطورها، وغيرها
     * بالمقارنة بين النسختين. [read] يعيد نص الملف في commit، أو null إن لم يوجد.
     */
    fun place(notes: List<Note>, commit: String, read: (commit: String) -> String?): List<NotePlace> {
        val texts = HashMap<String, String?>()
        fun text(c: String): String? = if (c in texts) texts[c] else runCatching { read(c) }.getOrNull().also { texts[c] = it }
        fun follow(p: NotePart): NoteFollow? {
            val c = p.commit!!
            if (c == commit) return NoteFollow.Same(p.range)
            val old = text(c)
            val new = text(commit)
            return if (old == null || new == null) null else NoteTracking.follow(old, new, p.range)
        }
        return notes.map { n ->
            val follows = n.parts.map(::follow)
            NotePlace(n, follows[0], follows.drop(1))
        }
    }

    /**
     * ما يرسمه العارض (`setNotes`): كل عبارة وحدها، بمعرّف ملاحظتها وترتيبها فيها وعدد عباراتها، ونصها
     * وظهورها ونص عنصرها، ثم سطورها إن بقيت (line وlineEnd) أو ما حلّ محلها (from وto) ليبحث فيه.
     * عبارة لا يُعرف موضعها تُرسل بلا سطور: يبلّغ العارض أنها لم تُرسم.
     */
    fun viewerList(placed: List<NotePlace>): JsonArray = buildJsonArray {
        for (p in placed) {
            val parts = p.note.parts
            parts.forEachIndexed { i, part ->
                add(
                    buildJsonObject {
                        put("id", p.note.id)
                        put("part", i)
                        put("parts", parts.size)
                        put("phrase", part.phrase)
                        put("occurrence", part.occurrence)
                        put("context", part.context)
                        when (val f = p.follows.getOrNull(i)) {
                            is NoteFollow.Same -> {
                                put("line", f.range.line)
                                put("lineEnd", f.range.lineEnd)
                            }
                            is NoteFollow.Changed -> {
                                put("from", f.from)
                                put("to", f.to)
                            }
                            null -> Unit
                        }
                    },
                )
            }
        }
    }
}
