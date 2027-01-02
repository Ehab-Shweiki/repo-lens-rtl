package io.github.ehabshweiki.repolens.desktop

import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.ViewerRequests
import io.github.ehabshweiki.repolens.core.ViewerSpec
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * ما يخص سطح المكتب في طلب العارض: نصوصه بالعربية وأصل ملفاته. البناء نفسه في core ([ViewerRequests])،
 * وهو ما يبني به أندرويد طلباته: ملف، أو نسخة منه، أو مقارنة.
 */
object DesktopRequests {
    /** نصوص يضعها العارض في الصفحة، بالعربية كما في أندرويد (values-ar). */
    val labels: JsonObject
        get() = buildJsonObject {
            put("frontMatter", tr("ترويسة الملف", "Front matter"))
            put("binary", tr("ملف ثنائي لا يمكن عرضه.", "Binary file — cannot be displayed."))
            put("fileAdded", tr("ملف جديد", "New file"))
            put("fileDeleted", tr("حُذف هذا الملف", "This file was deleted"))
            put("unseenOnly", tr("لم يتغيّر شيء مما يظهر: تغيّرت عناوين روابط أو مواضع انكسار الأسطر فقط", "Nothing shown changed: only link addresses or line breaks did"))
            put("missing", tr("الملف غير موجود في هذه النسخة.", "The file does not exist in this version."))
            put("folded", tr("{n} سطراً دون تغيير", "{n} unchanged lines"))
            put("colNarrower", tr("أضيق", "Narrower"))
            put("colWider", tr("أعرض", "Wider"))
            put("colAuto", tr("تلقائي", "Auto"))
            put("colAutoHint", tr("يعود العمود ليتبع الجدول", "This column follows the table again"))
            put("tableReset", tr("إعادة الجدول", "Reset table"))
            put("done", tr("تم", "Done"))
            put("diagramError", tr("تعذّر رسم المخطط", "The diagram could not be drawn"))
            put("chartError", tr("تعذّر رسم الرسم البياني", "The chart could not be drawn"))
            put("chartTouch", tr("المس لتدوير الرسم", "Tap to rotate the chart"))
        }

    /** يُستدعى خارج خيط الواجهة: يقرأ من git. */
    fun build(state: AppState, entry: RepoEntry, repo: GitRepo, location: Location, scrollY: Int = 0, dark: Boolean = false, local: LocalFiles? = null): ViewerSpec? =
        ViewerRequests.build(state, repo, entry, location, scrollY, labels, ChromiumViewer.rawBase(entry.id), dark, local = local)

    /** ملف فُتح من خارج التطبيق أو مقارنة بين نسختين منه (P4.51): لا مستودع وراءه. */
    fun opened(state: AppState, location: Location, scrollY: Int = 0, dark: Boolean = false, files: LocalFiles?): ViewerSpec? =
        ViewerRequests.build(state, null, null, location, scrollY, labels, ChromiumViewer.rawBase(location.repoId.orEmpty()), dark, local = files)

    /** صفحة Issue أو Pull Request يكتبها التطبيق ([io.github.ehabshweiki.repolens.core.ItemDocs])، بنصها. */
    fun document(state: AppState, entry: RepoEntry, repo: GitRepo, path: String, text: String, version: String, scrollY: Int = 0, dark: Boolean = false): ViewerSpec? =
        ViewerRequests.document(state, repo, entry, path, text, version, scrollY, labels, ChromiumViewer.rawBase(entry.id), dark)
}
