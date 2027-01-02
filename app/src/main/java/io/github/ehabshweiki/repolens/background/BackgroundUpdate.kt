package io.github.ehabshweiki.repolens.background

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import io.github.ehabshweiki.repolens.RepoLensApp
import io.github.ehabshweiki.repolens.MainActivity
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.BackgroundUpdates
import io.github.ehabshweiki.repolens.core.FolderImport
import io.github.ehabshweiki.repolens.data.SafFolder
import io.github.ehabshweiki.repolens.core.UpdateNotice
import io.github.ehabshweiki.repolens.core.UpdateRecord
import io.github.ehabshweiki.repolens.core.updateNotice
import io.github.ehabshweiki.repolens.core.withGit
import io.github.ehabshweiki.repolens.data.ProgressReporter
import kotlinx.coroutines.flow.update
import kotlin.concurrent.thread

/**
 * فحص واحد في الخلفية: يجلب كل مستودع حان وقته ([BackgroundUpdates.due])، ويسجّل ما تغيّر منذ آخر
 * مرة فتحه المستخدم، ثم يقرر الإشعار ([updateNotice]). ما يُقرَّر في `core`؛ هنا الجلب والحفظ فقط.
 */
class BackgroundUpdater(private val docs: RepoLensApp) {
    @Volatile
    var cancelled = false
        private set

    @Volatile
    private var reporter: ProgressReporter? = null

    fun cancel() {
        cancelled = true
        reporter?.cancelled = true
    }

    /** يُستدعى خارج الخيط الرئيسي. يعيد ما يُخبَر به المستخدم، أو null. */
    fun run(): UpdateNotice? {
        val settings = docs.state.value.settings.background
        if (!settings.enabled) return null
        val before = docs.state.value.repos
        docs.repos.register(before)
        val now = System.currentTimeMillis()
        for (entry in before.filter { settings.due(it, now) }) {
            if (cancelled) break
            val repo = docs.repos.get(entry.id) ?: continue
            val r = ProgressReporter {}.also { reporter = it }
            val record = runCatching {
                docs.repos.exclusive(entry.id) {
                    // بحساب المستودع وحده (P4.43)، أو بلا رمز إن لم يكن له حساب
                    val account = io.github.ehabshweiki.repolens.core.AccountBinding.of(docs.state.value.accounts, entry)?.takeIf { !it.signedOut }
                    val source = entry.source
                    // مستودع من مجلد على الجهاز (P4.58): من المجلد بإذنه المحفوظ، لا من الشبكة
                    val updates = if (source != null) {
                        val cache = java.io.File(docs.cacheDir, "imports/${entry.id}")
                        FolderImport.refresh(repo, source, SafFolder.root(docs, android.net.Uri.parse(source.location)), cache, System.currentTimeMillis(), r).updates
                    } else docs.sessions.withGit(entry.url, account) { repo.fetch(it, r) }
                    // الحالة الآن، لا كما كانت في أول الفحص: ربما فتح المستخدم المستودع أو حدّثه في الأثناء
                    val latest = docs.state.value.repo(entry.id) ?: return@exclusive Fetched(null)
                    Fetched(repo.updateRecord(updates, latest.branch, latest.lastUpdate, System.currentTimeMillis(), unseen = true))
                }
            }.getOrNull() ?: continue // بلا اتصال، أو الدخول مطلوب: يُترك للفحص التالي
            docs.state.update { s ->
                s.copy(repos = s.repos.map { e ->
                    if (e.id != entry.id) e else e.copy(lastFetchedAt = System.currentTimeMillis(), lastUpdate = record.record ?: e.lastUpdate)
                })
            }
        }
        reporter = null
        docs.store.save(docs.state.value)
        return updateNotice(before, docs.state.value.repos)
    }

    private class Fetched(val record: UpdateRecord?)
}

/** خدمة JobScheduler: يشغّلها النظام كل مدة يختارها المستخدم، حين تتوفر الشبكة المطلوبة. */
class UpdateJobService : JobService() {
    @Volatile
    private var updater: BackgroundUpdater? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val u = BackgroundUpdater(application as RepoLensApp).also { updater = it }
        thread(name = "background-update") {
            val notice = runCatching { u.run() }.getOrNull()
            // ولو أُوقف في الأثناء: ما سُجّل صار في الحالة، وإن لم يُذكر الآن لن يذكره الفحص التالي
            if (notice != null) UpdateNotifications.show(this, notice)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        updater?.cancel()
        return true
    }
}

/** جدولة الفحص أو إلغاؤها بحسب الإعداد. تبقى بعد إعادة تشغيل الجهاز. */
object UpdateSchedule {
    private const val JOB = 1001

    fun apply(context: Context, settings: BackgroundUpdates) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!settings.enabled) {
            scheduler.cancel(JOB)
            return
        }
        val extras = PersistableBundle().apply {
            putInt("every", settings.everyHours)
            putInt("unmetered", if (settings.unmeteredOnly) 1 else 0)
        }
        // المجدول نفسه لا يُعاد (وإلا بدأ عدّ المدة من جديد عند كل فتح للتطبيق)
        val pending = scheduler.getPendingJob(JOB)
        if (pending != null && pending.extras.getInt("every") == settings.everyHours && pending.extras.getInt("unmetered") == extras.getInt("unmetered")) return
        val info = JobInfo.Builder(JOB, ComponentName(context, UpdateJobService::class.java))
            .setPeriodic(settings.intervalMs)
            .setRequiredNetworkType(if (settings.unmeteredOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(true)
            .setPersisted(true)
            .setExtras(extras)
            .build()
        runCatching { scheduler.schedule(info) }
    }
}

/** إشعار واحد بما تغيّر: لمستودع واحد يفتح تغييراته، ولأكثر يفتح الصفحة الرئيسية. */
object UpdateNotifications {
    private const val CHANNEL = "updates"
    private const val ID = 1
    const val ACTION_OPEN = "io.github.ehabshweiki.repolens.OPEN_UPDATES"
    const val EXTRA_REPO = "io.github.ehabshweiki.repolens.REPO"

    fun enabled(context: Context): Boolean = context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true

    fun show(base: Context, notice: UpdateNotice) {
        // نص الإشعار بلغة الواجهة المختارة في التطبيق (P4.48)
        val context = io.github.ehabshweiki.repolens.AppLocale.wrap(base, io.github.ehabshweiki.repolens.AppLocale.saved(base))
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        // أندرويد 13 فأحدث: بلا إذن الإشعارات يبقى التحديث، بلا إشعار
        if (!nm.areNotificationsEnabled()) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notif_channel_updates), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.notif_channel_updates_desc)
            },
        )
        val single = notice.single
        val open = Intent(context, MainActivity::class.java)
            .setAction(ACTION_OPEN)
            .putExtra(EXTRA_REPO, single?.repoId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val lines = notice.changes.map { line(context, it.name, it.record) }
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_update)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        if (single != null) {
            builder.setContentTitle(context.getString(R.string.updated_files, single.name, single.record.changedFiles))
                .setContentText(listOfNotNull(context.getString(R.string.notif_since_opened), counts(single.record)).joinToString(" · "))
        } else {
            builder.setContentTitle(context.getString(R.string.notif_repos_changed, notice.changes.size))
                .setContentText(lines.joinToString("، "))
                .setStyle(Notification.InboxStyle().also { s -> lines.forEach(s::addLine) })
        }
        nm.notify(ID, builder.build())
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(ID)
    }

    private fun line(context: Context, name: String, r: UpdateRecord): String =
        listOfNotNull(context.getString(R.string.updated_files, name, r.changedFiles), counts(r)).joinToString(" ")

    private fun counts(r: UpdateRecord): String? =
        if (r.added == null || r.removed == null) null else "+${r.added} −${r.removed}"
}
