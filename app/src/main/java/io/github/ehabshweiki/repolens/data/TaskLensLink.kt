package io.github.ehabshweiki.repolens.data

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import io.github.ehabshweiki.repolens.core.ReadingSink
import io.github.ehabshweiki.repolens.core.ReadingTime
import io.github.ehabshweiki.repolens.core.SendResult

/**
 * الصلة بتطبيق المهام TaskLens على الجهاز نفسه (P4.53): سجل وقت القراءة يُسلَّم إلى مزوّد المحتوى فيه
 * (`call("report", نص السجل)`)، فيجيب بكلمة. لا إذن يلزم؛ ويلزم في أندرويد 11 فأحدث إعلان `<queries>` في
 * البيان ليُرى المزوّد. لا يُسلَّم شيء إلا لمزوّد في حزمة TaskLens نفسها: تطبيق آخر ادّعى العنوان لا يُكلَّم.
 */
object TaskLensLink {
    const val PACKAGE = "io.github.ehabshweiki.tasklens"
    const val AUTHORITY = "$PACKAGE.activity"
    private const val METHOD = "report"
    private const val RESULT = "result"
    private val uri: Uri = "content://$AUTHORITY".toUri()

    /** TaskLens على الجهاز، ومدخله يُرى من هذا التطبيق. */
    fun installed(context: Context): Boolean = runCatching {
        context.packageManager.resolveContentProvider(AUTHORITY, 0)?.packageName == PACKAGE
    }.getOrDefault(false)

    /** يُستدعى من خيط غير خيط الواجهة: الاستدعاء يقرأ ملفاً هناك. */
    fun sink(context: Context): ReadingSink = ReadingSink { text ->
        if (!installed(context)) return@ReadingSink SendResult.NO_RECEIVER
        try {
            ReadingTime.resultOf(context.contentResolver.call(uri, METHOD, text, null)?.getString(RESULT))
        } catch (_: IllegalArgumentException) {
            // العنوان لم يعد معروفاً: أُزيل TaskLens بين الفحص والاستدعاء
            SendResult.NO_RECEIVER
        } catch (_: Exception) {
            // عملية TaskLens توقفت أثناء الاستدعاء، أو رفض النظام: يُحاوَل لاحقاً
            SendResult.LATER
        }
    }
}
