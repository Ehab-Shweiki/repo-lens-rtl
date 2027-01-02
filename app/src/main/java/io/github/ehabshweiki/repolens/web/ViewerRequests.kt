package io.github.ehabshweiki.repolens.web

import android.content.Context
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.FileKind
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.SearchOptions
import io.github.ehabshweiki.repolens.core.TextDirection
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject
import io.github.ehabshweiki.repolens.core.ViewerRequests as CoreRequests

/** طلب عرض جاهز لـ [ViewerWebView]، مع ما يلزم الواجهة (نسخة الملف لتسجيل «آخر قراءة»). */
data class ViewerSpec(
    val key: String,
    val json: JSONObject,
    val kind: FileKind,
    /** الـ commit المعروض فعلياً (SHA). */
    val commit: String,
    /** معرّف محتوى الملف المعروض، أو null للمقارنات والملفات غير الموجودة. */
    val blob: String?,
)

/** طلب العارض يبنيه core ([CoreRequests]) كما يبنيه سطح المكتب؛ هنا نصوص أندرويد وأصل ملفاته وحدها. */
object ViewerRequests {

    fun findJson(query: String, o: SearchOptions): JSONObject = JSONObject(CoreRequests.findJson(query, o).toString())

    fun labels(context: Context): JsonObject = buildJsonObject {
        put("frontMatter", context.getString(R.string.label_front_matter))
        put("binary", context.getString(R.string.label_binary))
        put("fileAdded", context.getString(R.string.label_file_added))
        put("fileDeleted", context.getString(R.string.label_file_deleted))
        put("unseenOnly", context.getString(R.string.label_unseen_only))
        put("missing", context.getString(R.string.label_missing))
        put("folded", context.getString(R.string.label_folded, "{n}"))
        put("colNarrower", context.getString(R.string.label_col_narrower))
        put("colWider", context.getString(R.string.label_col_wider))
        put("colAuto", context.getString(R.string.label_col_auto))
        put("colAutoHint", context.getString(R.string.label_col_auto_hint))
        put("tableReset", context.getString(R.string.label_table_reset))
        put("done", context.getString(R.string.done))
        put("diagramError", context.getString(R.string.label_diagram_error))
        put("chartError", context.getString(R.string.label_chart_error))
        put("chartTouch", context.getString(R.string.label_chart_touch))
    }

    fun direction(state: AppState, repoId: String, path: String): TextDirection = CoreRequests.direction(state, repoId, path)

    /** يُستدعى خارج الخيط الرئيسي: يقرأ من Git لتحديد نوع الملف والنسخ. */
    fun build(
        state: AppState,
        repo: GitRepo,
        entry: RepoEntry,
        location: Location,
        scrollY: Int,
        labels: JsonObject,
        dark: Boolean = false,
        accent: String? = null,
        local: LocalFiles? = null,
    ): ViewerSpec? = CoreRequests.build(state, repo, entry, location, scrollY, labels, ViewerWebView.rawBase(entry.id), dark, accent, local)
        ?.let { ViewerSpec(it.key, JSONObject(it.json.toString()), it.kind, it.commit, it.blob) }

    /** ملف فُتح من خارج التطبيق أو مقارنة بين نسختين منه (P4.51): لا مستودع وراءه. */
    fun opened(state: AppState, location: Location, scrollY: Int, labels: JsonObject, dark: Boolean, files: LocalFiles?, accent: String? = null): ViewerSpec? =
        CoreRequests.build(state, null, null, location, scrollY, labels, ViewerWebView.rawBase(location.repoId.orEmpty()), dark, accent, files)
            ?.let { ViewerSpec(it.key, JSONObject(it.json.toString()), it.kind, it.commit, it.blob) }

    /** صفحة يكتبها التطبيق (Issue أو Pull Request) يعرضها العارض بنصها؛ يُستدعى خارج الخيط الرئيسي. */
    fun document(
        state: AppState,
        repo: GitRepo,
        entry: RepoEntry,
        path: String,
        text: String,
        version: String,
        scrollY: Int,
        labels: JsonObject,
        dark: Boolean = false,
        accent: String? = null,
    ): ViewerSpec? = CoreRequests.document(state, repo, entry, path, text, version, scrollY, labels, ViewerWebView.rawBase(entry.id), dark, accent)
        ?.let { ViewerSpec(it.key, JSONObject(it.json.toString()), it.kind, it.commit, it.blob) }
}
