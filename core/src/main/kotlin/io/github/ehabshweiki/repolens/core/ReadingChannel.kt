package io.github.ehabshweiki.repolens.core

/**
 * وقت القراءة إلى «مستودع بيانات» TaskLens (P4.54): مستودع GitHub خاص بالمستخدم تلتقي فيه أجهزته، لكل جهاز
 * وأداة ملف لا يكتب فيه غيره (عقد TaskLens: data repository، الإصدار 1). على الحاسوب لا تطبيق TaskLens
 * يُسلَّم إليه السجل، فيُلحَق سطراً في ملف هذا الجهاز هناك، وتقرؤه تطبيقات TaskLens على الأجهزة كلها.
 */
object ReadingChannel {
    /** مجلد ملفات الأدوات في مستودع البيانات. */
    const val FOLDER = "activity"

    /** ملف هذا التطبيق على الجهاز [device]: `activity/<device>-reader.jsonl`. */
    fun fileOf(device: String): String = "$FOLDER/$device-${ReadingTime.TOOL}.jsonl"

    /**
     * مستودع البيانات كما يكتبه المستخدم في الإعدادات: «owner/name»، أو رابطه على GitHub. null لنص فارغ
     * أو لما ليس مستودعاً على github.com (القناة عقدها GitHub وحده).
     */
    fun repoOf(text: String): RemoteIdentity? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val parsed = if ("://" in t || t.startsWith("git@")) RemoteIdentity.parse(t)?.takeIf { it.isGitHub } else {
            val parts = t.removeSuffix(".git").split('/')
            if (parts.size == 2) RemoteIdentity("github.com", parts[0], parts[1]) else null
        }
        // «.» و«..» ليسا اسماً: يخرجان بالمسار عن /repos/owner/name
        return parsed?.takeIf { p -> listOf(p.owner, p.name).all { NAME.matches(it) && it != "." && it != ".." } }
    }

    private val NAME = Regex("[A-Za-z0-9._-]{1,100}")

    /**
     * نص الملف بعد إلحاق [lines] بـ [existing] (null: لا ملف بعد): ما كُتب يبقى كما هو، وسطر مكتوب من قبل
     * لا يُكرَّر، وسطر أخير مقطوع يُغلق قبل الإلحاق. null إن لم يكن ما يُضاف.
     */
    fun appended(existing: String?, lines: List<String>): String? {
        val old = existing.orEmpty()
        val have = old.lineSequence().toHashSet()
        val fresh = lines.filter { it.isNotBlank() && '\n' !in it }.distinct().filter { it !in have }
        if (fresh.isEmpty()) return null
        val head = if (old.isEmpty() || old.endsWith("\n")) old else old + "\n"
        return head + fresh.joinToString("") { it + "\n" }
    }
}

/**
 * يُلحِق السجلات بملف الجهاز [device] في مستودع البيانات [repo] عبر [api]: يقرأ الملف، يضيف السطور الجديدة،
 * ويكتبه مكان ما قرأ. إن تغيّر الملف بين القراءة والكتابة (نسخة أخرى من التطبيق على الجهاز نفسه) أُعيدت
 * المحاولة مرة. أخطاء GitHub تُرمى كما هي ([GitHubException])، والمستدعي يقولها للمستخدم ويحاول لاحقاً.
 */
class DataRepoSink(private val api: GitHubApi, private val repo: RemoteIdentity, private val device: String) : ReadingBatch {
    override fun send(texts: List<String>): SendResult {
        val path = ReadingChannel.fileOf(device)
        repeat(ATTEMPTS) { attempt ->
            val file = api.fileText(repo, path)
            val next = ReadingChannel.appended(file?.text, texts) ?: return SendResult.TAKEN
            try {
                api.putFile(repo, path, next, file?.sha, "activity: $device ${ReadingTime.TOOL}")
                return SendResult.TAKEN
            } catch (e: GitHubException) {
                // 409: تغيّر الملف في الأثناء؛ 422: كُتب الملف بعد أن قُرئ غير موجود
                if ((e.status != 409 && e.status != 422) || attempt == ATTEMPTS - 1) throw e
            }
        }
        return SendResult.LATER
    }

    private companion object {
        const val ATTEMPTS = 2
    }
}
