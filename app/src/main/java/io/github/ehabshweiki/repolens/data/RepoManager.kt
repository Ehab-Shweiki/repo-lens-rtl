package io.github.ehabshweiki.repolens.data

import io.github.ehabshweiki.repolens.core.FolderImport
import io.github.ehabshweiki.repolens.core.FolderNode
import io.github.ehabshweiki.repolens.core.FolderResult
import io.github.ehabshweiki.repolens.core.GitCredentials
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.RepoStorage
import io.github.ehabshweiki.repolens.core.RepoEntry
import org.eclipse.jgit.lib.ProgressMonitor
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** تقدّم عملية استنساخ أو تحديث، لعرضه في الواجهة. */
data class Progress(val task: String = "", val percent: Int? = null)

/** مراقب تقدّم JGit يبلّغ الواجهة ويدعم الإلغاء. */
class ProgressReporter(private val onProgress: (Progress) -> Unit) : ProgressMonitor {
    @Volatile
    var cancelled = false
    private var task = ""
    private var total = 0
    private var done = 0
    private var lastPercent = -1

    override fun start(totalTasks: Int) = Unit

    override fun beginTask(title: String?, totalWork: Int) {
        task = title.orEmpty()
        total = totalWork
        done = 0
        lastPercent = -1
        onProgress(Progress(task, if (total > 0) 0 else null))
    }

    override fun update(completed: Int) {
        done += completed
        if (total > 0) {
            val p = (done * 100L / total).toInt().coerceIn(0, 100)
            if (p != lastPercent) {
                lastPercent = p
                onProgress(Progress(task, p))
            }
        }
    }

    override fun endTask() = Unit
    override fun isCancelled(): Boolean = cancelled
    override fun showDuration(enabled: Boolean) = Unit
}

/**
 * يدير المستودعات على القرص: مسار كل مستودع، وفتحه مرة واحدة ومشاركته بين الواجهة والعارض، وملفاته
 * المحلية خارج git تحت [localRoot].
 */
class RepoManager(
    private val root: File,
    private val localRoot: File,
    /** الملفات المفتوحة من خارج التطبيق (P4.51)، ملفاتٍ محليةً للمستودع الوهمي [OpenedFiles.REPO]. */
    private val openedRoot: File = File(localRoot.parentFile, RepoStorage.OPENED),
) {
    private val dirs = ConcurrentHashMap<String, File>()
    private val localDirs = ConcurrentHashMap<String, File>()
    private val open = ConcurrentHashMap<String, GitRepo>()

    private val locks = ConcurrentHashMap<String, Any>()

    fun dirFor(entry: RepoEntry): File = File(root, entry.dirName)

    fun localDirFor(entry: RepoEntry): File = File(localRoot, entry.dirName)

    /** الملفات المحلية لمستودع مسجّل (موجودة أو لا). */
    fun local(id: String): LocalFiles? = if (OpenedFiles.isOpened(id)) LocalFiles(openedRoot) else localDirs[id]?.let(::LocalFiles)

    /**
     * يجلب في المستودع وحده: تحديث من الواجهة وآخر في الخلفية لا يكتبان مراجع المستودع نفسه معاً.
     * يُستدعى خارج الخيط الرئيسي.
     */
    fun <T> exclusive(id: String, block: () -> T): T = synchronized(locks.getOrPut(id) { Any() }) { block() }

    /** يسجّل المستودعات المعروفة حتى يجدها العارض بالمعرّف. */
    fun register(entries: List<RepoEntry>) {
        val ids = entries.map { it.id }.toSet()
        entries.forEach {
            dirs[it.id] = dirFor(it)
            localDirs[it.id] = localDirFor(it)
        }
        (dirs.keys - ids).forEach { id ->
            dirs.remove(id)
            localDirs.remove(id)
            open.remove(id)?.close()
        }
    }

    /** المستودع المفتوح، أو null إن لم يكن مستنسخاً بعد. */
    fun get(id: String): GitRepo? {
        open[id]?.let { return it }
        val dir = dirs[id] ?: return null
        if (!File(dir, "HEAD").exists()) return null
        return synchronized(this) {
            open[id] ?: runCatching { GitRepo.open(dir) }.getOrNull()?.also { open[id] = it }
        }
    }

    fun clone(entry: RepoEntry, branch: String?, reporter: ProgressReporter, credentials: GitCredentials? = null): GitRepo {
        root.mkdirs()
        val dir = dirFor(entry)
        if (dir.exists()) dir.deleteRecursively()
        val repo = GitRepo.clone(entry.url, dir, branch = branch, depth = if (entry.shallow) 1 else null, credentials = credentials, monitor = reporter)
        dirs[entry.id] = dir
        open.put(entry.id, repo)?.close()
        return repo
    }

    /** يستورد المجلد [folder] نسخةً للمستودع [entry] (P4.58) ويفتحها. */
    fun importFolder(entry: RepoEntry, folder: FolderNode, cache: File, reporter: ProgressReporter): FolderResult {
        root.mkdirs()
        val dir = dirFor(entry)
        val r = FolderImport.import(folder, dir, cache, System.currentTimeMillis(), reporter)
        dirs[entry.id] = dir
        open.put(entry.id, r.repo)?.close()
        return r
    }

    /** يحذف مجلدات لا تخص أي مستودع مسجّل (بقايا استنساخ متوقف أو حذف لم يكتمل). */
    fun removeOrphans(olderThan: Long) {
        val known = dirs.values.map { it.canonicalFile }.toSet()
        // olderThan: لا نلمس مجلداً أُنشئ بعد بدء التطبيق (استنساخ جارٍ)
        root.listFiles()
            ?.filter { it.isDirectory && it.lastModified() < olderThan && it.canonicalFile !in known }
            ?.forEach { it.deleteRecursively() }
        // ملفات محلية لمستودع لم يعد موجوداً (حذف لم يكتمل)
        val knownLocal = localDirs.values.map { it.canonicalFile }.toSet()
        localRoot.listFiles()
            ?.filter { it.isDirectory && it.lastModified() < olderThan && it.canonicalFile !in knownLocal }
            ?.forEach { it.deleteRecursively() }
    }

    fun delete(entry: RepoEntry) {
        open.remove(entry.id)?.close()
        dirs.remove(entry.id)
        localDirs.remove(entry.id)
        dirFor(entry).deleteRecursively()
        localDirFor(entry).deleteRecursively()
    }
}
