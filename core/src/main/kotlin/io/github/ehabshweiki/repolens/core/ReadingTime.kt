package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * وقت القراءة يُبلَّغ إلى تطبيق المهام TaskLens (P4.53): ما دام مستودع مفتوحاً والشاشة مضاءة والمستخدم
 * يلمسها، تُحسب «مدة قراءة»، وتُسلَّم سجلاً بصيغة عقد TaskLens (activity record، الإصدار 1). المنطق كله هنا
 * بلا أندرويد ([ADR-0007])؛ والتسليم نفسه خلف [ReadingSink].
 */
data class ReadingStretch(val repository: String, val start: Long, val end: Long)

/** أدوات السجل: عنوان المستودع كما يُرسَل، واسم الجهاز، ونص السجل. */
object ReadingTime {
    /** اسم هذا التطبيق في حقل `tool` من العقد. */
    const val TOOL = "reader"
    const val VERSION = 1
    private const val DEVICE_LENGTH = 40

    /**
     * عنوان [entry] كما يُرسَل: `host/owner/name` بلا اسم مستخدم ولا رمز دخول (قد يكونان في رابط الاستنساخ).
     * null لما ليس مستودعاً على موقع: الملفات المفتوحة من خارج التطبيق ([OpenedFiles])، ورابط بلا موقع ومالك.
     */
    fun addressOf(entry: RepoEntry?): String? {
        if (entry == null || entry.id.startsWith("~")) return null
        val remote = entry.remote ?: RemoteIdentity.parse(entry.url) ?: return null
        // «ssh://git@host:2222/owner/name»: المنفذ يُقرأ هناك أول المالك، وليس منه
        val sshPort = entry.remote == null && entry.url.trim().startsWith("ssh://", ignoreCase = true) &&
            remote.owner.substringBefore('/').all { it.isDigit() } && '/' in remote.owner
        val owner = if (sshPort) remote.owner.substringAfter('/') else remote.owner
        val parts = listOf(remote.host, owner, remote.name)
        val clean = parts.all { p -> p.isNotBlank() && p.none { it.isWhitespace() || it == '@' } }
        if (!clean || '.' !in remote.host || owner.startsWith("/") || "//" in owner) return null
        // منفذ رابط الويب جزء من عنوان المستودع عند TaskLens (موقع Gitea على :3000)، ومنفذ SSH ليس منه
        val port = WEB_PORT.find(entry.url.trim())?.groupValues?.get(1).orEmpty()
        return "${remote.host}$port/$owner/${remote.name}"
    }

    private val WEB_PORT = Regex("""^https?://(?:[^@/]+@)?[^/:]+(:\d+)/""", RegexOption.IGNORE_CASE)

    /**
     * اسم الجهاز من طرازه أو اسمه على الشبكة: أحرف صغيرة وأرقام وشرطات، ثابت في كل سجلات الجهاز
     * («phone-pixel-8»، وعلى الحاسوب [kind] «pc»: «pc-office»).
     */
    fun deviceName(model: String, kind: String = "phone"): String {
        val word = model.lowercase().map { if (it in 'a'..'z' || it in '0'..'9') it else '-' }.joinToString("")
            .replace(Regex("-+"), "-").trim('-').take(DEVICE_LENGTH).trim('-')
        return if (word.isEmpty()) kind else "$kind-$word"
    }

    /**
     * كلمة الجواب من TaskLens (`result`): «failed» تعني أنه لم يستطع الحفظ الآن، وكل كلمة غيرها (حُسب، ينتظر
     * الجواب، أُسقط، رُفض، وما يُضاف لاحقاً) تعني ألا يُرسَل السجل ثانية. بلا جواب: يُحاوَل لاحقاً.
     */
    fun resultOf(word: String?): SendResult = if (word == null || word == "failed") SendResult.LATER else SendResult.TAKEN

    /** نص السجل في سطر واحد، بحقول العقد وترتيبها. */
    fun recordText(stretch: ReadingStretch, device: String): String = buildJsonObject {
        put("v", VERSION)
        put("repository", stretch.repository)
        put("start", stretch.start)
        put("end", stretch.end)
        put("tool", TOOL)
        put("device", device)
    }.toString()
}

/**
 * يتتبّع ما يُقرأ: مستودع واحد في كل لحظة، من [show] إلى [show] التالية. المدة تقف بعد آخر لمسة بـ [idle]
 * (شاشة تُركت مضاءة لا تُحسب قراءة)، وما قصر عن [shortest] لا يُبلَّغ (مرور عابر)، وما طال عن [longest]
 * يُقسم (العقد لا يقبل مدة فوق يوم). ليس آمناً بين الخيوط: يُستعمل من [ReadingReporter].
 */
class ReadingTracker(
    private val idle: Long = IDLE,
    private val shortest: Long = SHORTEST,
    private val longest: Long = LONGEST,
) {
    private var repository: String? = null
    private var start = 0L
    private var last = 0L

    /** المستودع الذي أمام المستخدم الآن ([address] من [ReadingTime.addressOf])، أو null: لا مستودع، أو التطبيق ليس في الواجهة. يعيد المدة التي انتهت إن وُجدت. */
    fun show(address: String?, now: Long): ReadingStretch? {
        if (address == repository) return touched(now)
        val ended = stretch(now)
        repository = address
        start = now
        last = now
        return ended
    }

    /** لمسة أو ضغطة مفتاح. بعد سكون طويل (أو ساعة أُرجعت) تنتهي المدة عند حدّ السكون وتبدأ أخرى؛ والمدة الطويلة جداً تُقسم. */
    fun touched(now: Long): ReadingStretch? {
        val repo = repository ?: return null
        if (now < last || now > last + idle) {
            val ended = stretch(now)
            start = now
            last = now
            return ended
        }
        last = now
        if (now - start < longest) return null
        // القسمة عند الحدّ تماماً: ما بعده يبدأ المدة التالية
        val ended = ReadingStretch(repo, start, start + longest)
        start += longest
        return ended
    }

    /** المدة الجارية حتى الآن، لسجل «ينمو»: البداية نفسها بنهاية أبعد في كل مرة. */
    fun soFar(now: Long): ReadingStretch? = stretch(now)

    private fun stretch(now: Long): ReadingStretch? {
        val repo = repository ?: return null
        val end = minOf(now, last + idle, start + longest)
        return if (end - start < shortest) null else ReadingStretch(repo, start, end)
    }

    companion object {
        const val IDLE = 5 * 60_000L
        const val SHORTEST = 10_000L
        const val LONGEST = 6 * 3_600_000L
    }
}

/** ماذا جرى لسجل سُلِّم. */
enum class SendResult {
    /** وصل: حُسب، أو ينتظر جواب المستخدم هناك، أو رُفض نهائياً. لا يُرسَل ثانية. */
    TAKEN,

    /** لم يُحفظ هناك الآن: يُرسَل لاحقاً. */
    LATER,

    /** لا مستقبِل (TaskLens ليس على الجهاز): يُترك كل ما ينتظر. */
    NO_RECEIVER,
}

/** الجهة التي تستلم السجلات: على أندرويد مزوّد المحتوى في TaskLens. */
fun interface ReadingSink {
    fun send(text: String): SendResult
}

/** جهة تستلم السجلات دفعة واحدة: على الحاسوب ملف هذا الجهاز في مستودع بيانات TaskLens ([DataRepoSink]). */
fun interface ReadingBatch {
    fun send(texts: List<String>): SendResult
}

/**
 * يجمع بين [ReadingTracker] والتسليم: الأحداث ([show]، [touched]، [beat]) تأتي من خيط الواجهة ولا تنتظر
 * شيئاً، و[flush] يُسلِّم ما تجمّع من خيط آخر. السجل الذي ينمو يحلّ محل نسخته الأقدم إن لم تُرسَل بعد.
 */
class ReadingReporter(private val device: String, private val tracker: ReadingTracker = ReadingTracker()) {
    private val waiting = LinkedHashMap<String, ReadingStretch>()
    private val sending = Any()

    @Synchronized fun show(address: String?, now: Long) = keep(tracker.show(address, now))

    @Synchronized fun touched(now: Long) = keep(tracker.touched(now))

    /** نبضة دورية أثناء القراءة: المدة الجارية تُسلَّم بما بلغته، فلا يضيع إلا القليل إن أُغلق التطبيق فجأة. */
    @Synchronized fun beat(now: Long) = keep(tracker.soFar(now))

    /** نصوص السجلات التي تنتظر التسليم، الأقدم أولاً. */
    val pending: List<String> @Synchronized get() = waiting.values.map { ReadingTime.recordText(it, device) }

    /** يُسلِّم ما ينتظر إلى [sink] ويعيد عدد ما وصل. يقف عند أول سجل لم يُحفظ هناك، ويترك الكل إن لم يكن مستقبِل. */
    fun flush(sink: ReadingSink): Int = synchronized(sending) {
        var taken = 0
        for ((key, stretch) in snapshot()) {
            when (sink.send(ReadingTime.recordText(stretch, device))) {
                SendResult.TAKEN -> {
                    taken++
                    // نسخة أحدث من السجل نفسه وصلت أثناء الإرسال تبقى للمرة التالية
                    synchronized(this) { if (waiting[key] == stretch) waiting.remove(key) }
                }
                SendResult.LATER -> return@synchronized taken
                SendResult.NO_RECEIVER -> {
                    synchronized(this) { waiting.clear() }
                    return@synchronized taken
                }
            }
        }
        taken
    }

    /**
     * يُسلِّم كل ما ينتظر دفعة واحدة إلى [batch] (ملف في مستودع: كتابة واحدة لا كتابة لكل سجل) ويعيد عدد ما
     * وصل. ما لم يصل يبقى كله للمرة التالية، وكذلك إن رمى [batch] خطأ.
     */
    fun flushTogether(batch: ReadingBatch): Int = synchronized(sending) {
        val all = snapshot()
        if (all.isEmpty()) return@synchronized 0
        when (batch.send(all.map { ReadingTime.recordText(it.second, device) })) {
            SendResult.TAKEN -> {
                synchronized(this) { all.forEach { (key, stretch) -> if (waiting[key] == stretch) waiting.remove(key) } }
                all.size
            }
            SendResult.LATER -> 0
            SendResult.NO_RECEIVER -> {
                synchronized(this) { waiting.clear() }
                0
            }
        }
    }

    @Synchronized private fun snapshot(): List<Pair<String, ReadingStretch>> = waiting.entries.map { it.key to it.value }

    private fun keep(stretch: ReadingStretch?) {
        if (stretch == null) return
        waiting["${stretch.repository}\u0000${stretch.start}"] = stretch
        while (waiting.size > MOST_WAITING) waiting.remove(waiting.keys.first())
    }

    companion object {
        /** أكثر ما ينتظر من السجلات؛ الأقدم يُترك. */
        const val MOST_WAITING = 50
    }
}
