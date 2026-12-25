package io.github.ehabshweiki.repolens.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ehabshweiki.repolens.core.DataRepoSink
import io.github.ehabshweiki.repolens.core.GitHubApi
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.GitHubException
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.ReadingChannel
import io.github.ehabshweiki.repolens.core.ReadingReporter
import io.github.ehabshweiki.repolens.core.ReadingTime
import io.github.ehabshweiki.repolens.core.RemoteIdentity
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.SendResult
import io.github.ehabshweiki.repolens.core.WebHostKind
import java.net.InetAddress

/**
 * وقت القراءة على الحاسوب إلى مستودع بيانات TaskLens (P4.54): ما دامت النافذة أمام المستخدم وفيها مستودع
 * والمستخدم يتحرك فيها، تُحسب مدة قراءة ([ReadingReporter])، وتُلحَق سطراً في ملف هذا الجهاز هناك
 * ([DataRepoSink])، فتقرؤه تطبيقات TaskLens على أجهزة المستخدم. لا يُحسب شيء ما دام الإعداد فارغاً.
 *
 * لا يعرف النموذج: [setting] نص الإعداد ([io.github.ehabshweiki.repolens.core.ViewSettings.readingRepo])،
 * و[shown] المستودع الذي في التبويب الظاهر، و[accounts] الحسابات، و[call] ينفّذ طلباً إلى GitHub بحساب (null:
 * لا رمز له). [show] و[touched] و[beat] من خيط الواجهة ولا تنتظر شيئاً؛ [deliver] من خيط آخر.
 */
class DesktopReading(
    private val setting: () -> String,
    private val shown: () -> RepoEntry?,
    private val accounts: () -> List<HostAccount>,
    private val call: (HostAccount, (GitHubApi) -> Int) -> Result<Int>?,
    private val now: () -> Long = System::currentTimeMillis,
    host: String = hostName(),
) {
    /** اسم هذا الحاسوب في السجلات وفي اسم ملفه: «pc-office». */
    val device: String = ReadingTime.deviceName(host, "pc")

    private val reporter = ReadingReporter(device)
    private var front = false
    private var touchedAt = 0L

    /** لماذا لم يُكتب ما ينتظر، بلغة الواجهة؛ null إن لم يكن ما يُقال. */
    var problem by mutableStateOf<String?>(null)
        private set

    /** متى كُتب آخر مرة في مستودع البيانات، في هذا التشغيل. */
    var sentAt by mutableStateOf<Long?>(null)
        private set

    /** مستودع البيانات من الإعداد، أو null: فارغ أو ليس اسم مستودع على GitHub. */
    val repo: RemoteIdentity? get() = ReadingChannel.repoOf(setting())

    /** ملف هذا الجهاز في مستودع البيانات. */
    val file: String get() = ReadingChannel.fileOf(device)

    /**
     * الحساب الذي يُكتب به: حساب على github.com لم يخرج، والداخل برمز قبل الداخل بتطبيق GitHub (التطبيق
     * يقرأ المحتوى ولا يكتبه، docs/github-app.md).
     */
    val account: HostAccount?
        get() = accounts().filter { it.kind == WebHostKind.GITHUB && !it.signedOut && it.host.equals("github.com", ignoreCase = true) }
            .sortedBy { it.viaApp }.firstOrNull()

    /** عدد السجلات التي تنتظر الكتابة. */
    val waiting: Int get() = reporter.pending.size

    /** النافذة أمام المستخدم ([on])، أو لا: خارجها لا يُحسب وقت قراءة. */
    fun front(on: Boolean) {
        front = on
        show()
    }

    /** تغيّر ما يُعرض (تبويب آخر، إعداد آخر): المدة الجارية تنتهي وتبدأ أخرى للمستودع الظاهر. */
    fun show() {
        val address = if (front && repo != null) ReadingTime.addressOf(shown()) else null
        reporter.show(address, now())
    }

    /** حركة من المستخدم: فأرة أو مفتاح أو تمرير في العارض. المتقاربة تُهمَل. */
    fun touched() {
        val t = now()
        if (t - touchedAt in 0 until TOUCH_GAP) return
        touchedAt = t
        if (front && repo != null) reporter.touched(t)
    }

    /** نبضة دورية: المدة الجارية تُكتب بما بلغته، فلا يضيع إلا القليل إن أُغلق التطبيق فجأة. */
    fun beat() {
        if (front && repo != null) reporter.beat(now())
    }

    /**
     * يكتب ما ينتظر في مستودع البيانات ويعيد عدد ما كُتب. لا يُستدعى من خيط الواجهة. ما لم يُكتب يبقى،
     * وسببه في [problem]. إعداد أُفرغ: يُترك ما ينتظر (لم يعد له مكان يُكتب فيه).
     */
    fun deliver(): Int {
        if (waiting == 0) return 0
        val to = repo
        if (to == null) {
            reporter.flushTogether { SendResult.NO_RECEIVER }
            problem = null
            return 0
        }
        val by = account
        if (by == null) {
            problem = tr("لا حساب GitHub يُكتب به وقت القراءة: يُضاف حساب برمز دخول من زر الحسابات.", "No GitHub account to write reading time with: add an account with a token from the Accounts button.")
            return 0
        }
        val result = call(by) { api -> reporter.flushTogether(DataRepoSink(api, to, device)) }
        if (result == null) {
            problem = tr("انتهى دخول ${by.label}؛ يلزم الدخول من جديد ليُكتب وقت القراءة.", "The sign-in for ${by.label} has ended; sign in again so reading time can be written.")
            return 0
        }
        val failure = result.exceptionOrNull()
        if (failure != null) {
            problem = problemText(failure, by, to)
            return 0
        }
        problem = null
        sentAt = now()
        return result.getOrDefault(0)
    }

    private fun problemText(e: Throwable, by: HostAccount, to: RemoteIdentity): String {
        val name = "${to.owner}/${to.name}"
        return when ((e as? GitHubException)?.kind) {
            GitHubErrorKind.FORBIDDEN ->
                if (by.viaApp) {
                    tr(
                        "دخول تطبيق GitHub يقرأ المحتوى ولا يكتبه: يُضاف حساب برمز دخول له صلاحية «Contents: Read and write» على $name.",
                        "The GitHub App sign-in reads contents but cannot write them: add an account with a token that has “Contents: Read and write” on $name.",
                    )
                } else {
                    tr(
                        "رمز ${by.label} لا يكتب في $name: تلزمه صلاحية «Contents: Read and write» على هذا المستودع.",
                        "The token of ${by.label} cannot write to $name: it needs “Contents: Read and write” on that repository.",
                    )
                }
            GitHubErrorKind.NOT_FOUND -> tr("لا يوجد مستودع باسم $name للحساب ${by.label}.", "There is no repository named $name for the account ${by.label}.")
            GitHubErrorKind.NETWORK -> tr("لا اتصال بـ GitHub؛ يُكتب وقت القراءة حين يعود.", "No connection to GitHub; reading time is written when it returns.")
            GitHubErrorKind.RATE_LIMITED -> tr("بلغ GitHub حدّ الطلبات؛ يُكتب وقت القراءة لاحقاً.", "GitHub's request limit was reached; reading time is written later.")
            else -> tr("لم يُكتب وقت القراءة: ${e.message ?: e.javaClass.simpleName}", "Reading time was not written: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    companion object {
        /** أقل ما بين لمستين تُحسبان: حركة الفأرة ترسل العشرات في الثانية. */
        const val TOUCH_GAP = 1_000L

        /** ما بين نبضتين: كل نبضة قد تكتب سطراً، فلا تتقارب. */
        const val BEAT = 10 * 60_000L

        /** أطول ما يُنتظر لكتابة ما بقي عند إغلاق التطبيق. */
        const val CLOSING_WAIT = 4_000L

        /** اسم الحاسوب على الشبكة، أو فارغ إن لم يُعرف. */
        fun hostName(): String =
            System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() }
                ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull().orEmpty()
    }
}
