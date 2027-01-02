package io.github.ehabshweiki.repolens.core


/**
 * مستودع أُعيدت تسميته أو نُقل على موقعه يُتبع (P4.47): بعد تحديثه يُسأل موقعه عن اسمه الآن، مرة في اليوم على
 * الأكثر. إن تغيّر صار رابطه وهويته (والاسم الظاهر إن كان اسمه من الرابط) الجديدين، وبقي كل ما فيه: معرّفه
 * ومجلد نسخته وتعليقاته وملاحظاته وحسابه.
 */
object RepoRenames {
    /** أقل مدة بين سؤالين عن مستودع واحد. */
    const val INTERVAL_MS: Long = 24L * 60 * 60 * 1000

    /** حان سؤال موقع [entry] عن اسمه: له هوية على موقع معروف، ولم يُسأل منذ [INTERVAL_MS]. */
    fun due(entry: RepoEntry, site: RepoSite?, now: Long): Boolean =
        entry.source == null && entry.remote != null && site != null && site.kind != WebHostKind.OTHER &&
            (entry.renameCheckedAt == null || now - entry.renameCheckedAt >= INTERVAL_MS || now < entry.renameCheckedAt)

    /**
     * يسأل [api] (عميل حساب المستودع، أو [HostApis.anonymous] بلا حساب) عن اسم [entry] الآن. null إن تعذّر السؤال
     * (لا شبكة، أو لم يُعثر عليه): لا يتغيّر شيء.
     */
    fun ask(entry: RepoEntry, api: HostApi): String? {
        val remote = entry.remote ?: return null
        return runCatching { api.fullName(remote.owner, remote.name) }.getOrNull()
    }

    /**
     * [entry] باسمه الجديد على موقعه [fullName] («owner/name»، والمالك قد يكون مجموعات متداخلة في GitLab)، أو null إن
     * لم يتغيّر (اختلاف حالة الأحرف وحده ليس تغييراً) أو لم يُفهم الاسم أو الرابط.
     */
    fun follow(entry: RepoEntry, fullName: String): RepoEntry? {
        val remote = entry.remote ?: return null
        val clean = fullName.trim().trim('/')
        val owner = clean.substringBeforeLast('/', "").takeIf { it.isNotEmpty() } ?: return null
        val name = clean.substringAfterLast('/').takeIf { it.isNotEmpty() } ?: return null
        if (owner.equals(remote.owner, ignoreCase = true) && name.equals(remote.name, ignoreCase = true)) return null
        val url = renamedUrl(entry.url, owner, name) ?: return null
        return entry.copy(
            url = url,
            remote = remote.copy(owner = owner, name = name),
            // اسم اختاره المستخدم يبقى؛ والاسم المأخوذ من الرابط يتبعه
            name = if (entry.name == remote.name) name else entry.name,
        )
    }

    private val HTTPS = Regex("""^(https?://(?:[^@/]+@)?[^/]+/)(.+?)/([^/]+?)(\.git)?/?$""", RegexOption.IGNORE_CASE)
    private val SSH = Regex("""^((?:ssh://)?(?:[^@]+@)?[^/:]+[:/])(.+?)/([^/]+?)(\.git)?/?$""")

    /** رابط الاستنساخ [url] بالمالك والاسم الجديدين، بالخادم والصيغة نفسيهما (ومعها .git إن كانت). */
    internal fun renamedUrl(url: String, owner: String, name: String): String? {
        val m = HTTPS.find(url.trim()) ?: SSH.find(url.trim()) ?: return null
        return m.groupValues[1] + owner + "/" + name + m.groupValues[4]
    }

    /** نص الرسالة: «القديم ← الجديد». */
    fun describe(before: RepoEntry, after: RepoEntry): Pair<String, String> =
        (before.remote?.let { "${it.owner}/${it.name}" } ?: before.url) to (after.remote?.let { "${it.owner}/${it.name}" } ?: after.url)
}
