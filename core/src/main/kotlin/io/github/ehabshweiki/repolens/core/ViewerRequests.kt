package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

/** طلب عرض جاهز للعارض، مع ما يلزم الواجهة (نسخة الملف لتسجيل «آخر قراءة»). */
data class ViewerSpec(
    /** لا يُعاد العرض بالمفتاح نفسه. */
    val key: String,
    val json: JsonObject,
    val kind: FileKind,
    /** الـ commit المعروض فعلياً (SHA)، أو [LocalFiles.REV] لملف محلي. */
    val commit: String,
    /** معرّف محتوى الملف المعروض، أو null للمقارنات والملفات المحلية وغير الموجودة. */
    val blob: String?,
)

/**
 * يبني طلب العارض (`window.viewer.render`) لموضع في مستودع: ملف، أو ملف محلي، أو مقارنة. هو نفسه في
 * أندرويد وسطح المكتب؛ ما يختلف بينهما يُمرَّر: النصوص بلغة الواجهة، وأصل الملفات الذي يخدمه كلٌّ منهما.
 * يُستدعى خارج خيط الواجهة: يقرأ من git ليعرف نوع الملف ونسخته.
 */
object ViewerRequests {

    /** مفاتيح النصوص التي يضعها العارض في الصفحة؛ كل منصة تملؤها من نصوصها. */
    val LABEL_KEYS = listOf(
        "frontMatter", "binary", "fileAdded", "fileDeleted", "unseenOnly", "missing", "folded",
        "colNarrower", "colWider", "colAuto", "colAutoHint", "tableReset", "done", "diagramError",
        "chartError", "chartTouch",
    )

    /** بحث داخل الملف كما يفهمه العارض. */
    fun findJson(query: String, o: SearchOptions): JsonObject = buildJsonObject {
        put("query", query)
        put("regex", o.regex)
        put("wholeWord", o.wholeWord)
        put("matchCase", o.matchCase)
    }

    /**
     * إعدادات العرض كما يقرؤها العارض (`style`)، لكل طلب. [accent] لون الروابط حين تكون الألوان ألوان الجهاز
     * (أندرويد يعرفه وحده)؛ وإلا فهو اللون الأساسي للوحة المختارة (P4.57). وألوان الجهاز بلا لون معروف هي الأزرق.
     */
    fun style(s: ViewSettings, dark: Boolean, accent: String? = null): JsonObject = buildJsonObject {
        val theme = if (s.colorTheme == ColorTheme.DEVICE && accent == null) ColorTheme.BLUE else s.colorTheme
        put("palette", theme.id)
        (accent ?: DesignTokens.hex(DesignTokens.palette(theme).roles(dark).primary)).let { put("accent", it) }
        put("fontSize", s.fontSize)
        put("lineHeight", s.lineHeight.toDouble())
        put("wrap", s.wrapCode)
        put("theme", if (dark) "dark" else "light")
        put("tableFit", s.tableFit.name.lowercase())
        put("tableFactor", s.tableFactor.toDouble())
        put("diffLayout", s.diffLayout.viewerValue)
        put("diffInline", s.diffInline.viewerValue)
        put("strike", s.strikeRemoved)
    }

    /** الإعدادات التي تغيّر العرض: خيارات البحث لا تعيده (يُعاد البحث وحده). */
    private fun viewKey(s: ViewSettings): String = s.copy(searchOptions = SearchOptions()).toString()

    /** عروض أعمدة الجداول التي ثبّتها المستخدم في ملف، كما يقرؤها العارض. */
    fun tableWidths(state: AppState, repoId: String, path: String): JsonObject = JsonObject(
        TableWidths.of(state, repoId, path).mapValues { (_, row) -> JsonArray(row.map { w -> w?.let { JsonPrimitive(it.toDouble()) } ?: JsonNull }) },
    )

    fun direction(state: AppState, repoId: String, path: String): TextDirection =
        state.directions[AppState.fileKey(repoId, path)] ?: state.settings.defaultDirection

    private fun kindName(kind: FileKind, asSource: Boolean): String = when (kind) {
        FileKind.MARKDOWN -> if (asSource) "code" else "markdown"
        FileKind.IMAGE -> "image"
        FileKind.BINARY -> "binary"
        FileKind.CODE -> "code"
    }

    /** موضع ملف داخله: مرساة أو سطر، وبحث فُتح منه. */
    private fun JsonObjectBuilder.place(location: Location.File, s: ViewSettings) {
        location.anchor?.let { put("anchor", it) }
        location.line?.let { put("line", it) }
        location.lineEnd?.let { put("lineEnd", it) }
        location.find?.takeIf { it.isNotBlank() }?.let { put("find", findJson(it, s.searchOptions)) }
    }

    /**
     * صفحة ليست ملفاً في المستودع (Issue أو Pull Request كتبته [ItemDocs]) يعرضها العارض بنصها [text]. روابطها
     * وصورها النسبية تُقرأ من رأس الفرع.
     * @param path اسم الصفحة (لا ملف بهذا الاسم): يميّز موضعها المحفوظ وبحثها عن غيرها.
     * @param version ما يتغيّر حين تتغيّر الصفحة (وقت تحديثها مثلاً): لا يُعاد العرض بالمفتاح نفسه.
     */
    fun document(
        state: AppState,
        repo: GitRepo,
        entry: RepoEntry,
        path: String,
        text: String,
        version: String,
        scrollY: Int,
        labels: JsonObject,
        rawBase: String,
        dark: Boolean = false,
        accent: String? = null,
    ): ViewerSpec? {
        val s = state.settings
        val commit = repo.resolveCommit(entry.branch)?.name ?: return null
        val dir = s.defaultDirection
        val json = buildJsonObject {
            put("rawBase", rawBase)
            put("granularity", "word")
            put("style", style(s, dark, accent))
            put("labels", labels)
            put("scrollY", scrollY)
            put("repo", entry.remote?.let { r -> buildJsonObject { put("host", r.host); put("owner", r.owner); put("name", r.name) } } ?: JsonObject(emptyMap()))
            put("kind", "markdown")
            put("path", path)
            put("rev", commit)
            put("direction", dir.name.lowercase())
            put("text", text)
        }
        return ViewerSpec("${entry.id}|$path|$version|${text.length}|$dir|${viewKey(s)}|$dark|$accent", json, FileKind.MARKDOWN, commit, null)
    }

    /**
     * @param labels نصوص العارض بلغة الواجهة ([LABEL_KEYS]).
     * @param rawBase أصل ملفات المستودع كما تخدمه المنصة (صور الملف وروابطه).
     * @param repo مستودع git، وentry سجلّه: null للملفات المفتوحة من خارج التطبيق ([OpenedFiles])، فلا
     *   يُعرض إلا ملف محلي أو مقارنة بين نسختين محليتين.
     * @param local الملفات المحلية للمستودع، لملف فُتح بـ `local` أو لمقارنة إحدى جهتيها محلية.
     * @return null إن لم تُعرف النسخة أو لم يوجد الملف المحلي، أو لم يكن الموضع ملفاً ولا مقارنة.
     */
    fun build(
        state: AppState,
        repo: GitRepo?,
        entry: RepoEntry?,
        location: Location,
        scrollY: Int,
        labels: JsonObject,
        rawBase: String,
        dark: Boolean = false,
        accent: String? = null,
        local: LocalFiles? = null,
    ): ViewerSpec? {
        val s = state.settings
        fun JsonObjectBuilder.common() {
            put("rawBase", rawBase)
            put("granularity", "word")
            put("style", style(s, dark, accent))
            put("labels", labels)
            put("scrollY", scrollY)
            put("repo", entry?.remote?.let { r -> buildJsonObject { put("host", r.host); put("owner", r.owner); put("name", r.name) } } ?: JsonObject(emptyMap()))
        }

        // ملف محلي: يقرؤه العارض بالمرجع ~local (أو ~local@n لنسخة سابقة منه، P4.50)، ولا commit له
        // («آخر قراءة» والتعليق لا يُعرضان)
        if (location is Location.File && location.local) {
            val version = LocalFiles.versionOf(location.rev)
            val files = local?.takeIf { it.exists(location.path, version) } ?: return null
            val rev = if (version == null) LocalFiles.REV else LocalFiles.versionRev(version)
            val kind = FileKinds.kind(location.path) { files.isBinary(location.path) }
            val dir = direction(state, location.repoId, location.path)
            val json = buildJsonObject {
                common()
                put("kind", kindName(kind, location.asSource))
                put("path", location.path)
                put("rev", rev)
                put("direction", dir.name.lowercase())
                put("tableWidths", tableWidths(state, location.repoId, location.path))
                place(location, s)
            }
            // وقت التعديل في المفتاح: ملف استُبدل بآخر يُعرض من جديد
            val stamp = files.stamp(location.path, version)
            return ViewerSpec("$location|local|$stamp|$dir|${viewKey(s)}", json, kind, rev, null)
        }
        return when (location) {
            is Location.File -> {
                if (repo == null || entry == null) return null
                val commit = repo.resolveCommit(location.rev ?: entry.branch)?.name ?: return null
                val kind = FileKinds.kind(location.path) { repo.isBinary(commit, location.path) }
                val dir = direction(state, entry.id, location.path)
                val json = buildJsonObject {
                    common()
                    put("kind", kindName(kind, location.asSource))
                    put("path", location.path)
                    put("rev", commit)
                    put("direction", dir.name.lowercase())
                    put("tableWidths", tableWidths(state, entry.id, location.path))
                    place(location, s)
                }
                ViewerSpec("$location|$commit|$dir|${viewKey(s)}", json, kind, commit, repo.blobId(commit, location.path))
            }
            is Location.Diff -> {
                // جهة محلية (مقارنة ملفين): يقرؤها العارض بالمرجع ~local كما يقرأ الملف المحلي
                val commit = if (location.localNew) location.rev?.takeIf { local?.exists(location.path, LocalFiles.versionOf(it)) == true } ?: return null
                else repo?.resolveCommit(location.rev ?: entry?.branch ?: return null)?.name ?: return null
                val base = if (location.localBase) location.baseRev?.takeIf { local?.exists(location.basePath ?: location.path, LocalFiles.versionOf(it)) == true }
                else location.baseRev?.let { repo?.resolveCommit(it)?.name }
                val kind = FileKinds.kind(location.path) { false }
                val dir = direction(state, location.repoId, location.path)
                val json = buildJsonObject {
                    common()
                    put("kind", when {
                        kind == FileKind.IMAGE -> "image"
                        kind == FileKind.MARKDOWN && !location.asText -> "mdDiff"
                        else -> "codeDiff"
                    })
                    put("path", location.path)
                    put("rev", commit)
                    put("basePath", location.basePath ?: location.path)
                    put("direction", dir.name.lowercase())
                    put("tableWidths", tableWidths(state, location.repoId, location.path))
                    base?.let { put("baseRev", it) }
                }
                // وقت تعديل الملفات المحلية في المفتاح: ملف استُبدل بآخر يُعرض من جديد
                val stamps = listOfNotNull(
                    local?.takeIf { location.localNew }?.stamp(location.path, LocalFiles.versionOf(location.rev)),
                    local?.takeIf { location.localBase }?.stamp(location.basePath ?: location.path, LocalFiles.versionOf(location.baseRev)),
                ).joinToString(",")
                ViewerSpec("$location|$commit|$base|$stamps|$dir|${viewKey(s)}", json, kind, commit, null)
            }
            else -> null
        }
    }
}
