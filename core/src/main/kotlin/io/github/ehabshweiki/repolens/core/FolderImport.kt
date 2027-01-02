package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.Serializable
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.CommitBuilder
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectInserter
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.ProgressMonitor
import org.eclipse.jgit.lib.RefUpdate as JGitRefUpdate
import org.eclipse.jgit.lib.TreeFormatter
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import java.io.File
import java.io.InputStream
import java.util.TimeZone

/**
 * مستودع استُورد من مجلد على الجهاز (P4.58)، لا من رابط.
 * @param location في سطح المكتب: مسار المجلد؛ في أندرويد: رابط `content://` لشجرة اختيرت بـ SAF.
 * @param git true: في المجلد مستودع git (`.git`، أو هو مستودع bare) فتُجلب منه commits فروعه؛ false: ملفات
 * فقط، فتُحفظ لقطة منها commit عند الاستيراد وعند كل تحديث تغيّر فيه شيء.
 */
@Serializable
data class FolderSource(val location: String, val git: Boolean)

/** عقدة في مجلد يُقرأ: ملف أو مجلد. في سطح المكتب [FileNode]، وفي أندرويد عقدة SAF. */
interface FolderNode {
    val name: String
    val isDir: Boolean
    /** الحجم بالبايت لملف؛ -1 إن لم يُعرف. */
    val length: Long
    fun children(): List<FolderNode>
    fun open(): InputStream
    /** الملف نفسه إن كان على نظام الملفات (سطح المكتب)؛ null في SAF، فيُنسخ ما يلزم. */
    val file: File? get() = null
    /** هل المجلد موجود ويُقرأ: مجلد حُذف أو قرص نُزع أو إذن سُحب لا يُحفظ لقطةً فارغة تمحو ما فيه. */
    fun exists(): Boolean = true
}

/** [FolderNode] على نظام الملفات. الروابط الرمزية لا تُتبع، فلا تدور القراءة ولا تخرج من المجلد. */
class FileNode(override val file: File) : FolderNode {
    override val name: String get() = file.name
    override val isDir: Boolean get() = file.isDirectory
    override val length: Long get() = if (file.isFile) file.length() else -1
    override fun children(): List<FolderNode> =
        (file.listFiles() ?: emptyArray()).filter { !isLink(it) }.sortedBy { it.name }.map(::FileNode)
    override fun open(): InputStream = file.inputStream()
    override fun exists(): Boolean = file.isDirectory

    private fun isLink(f: File): Boolean = runCatching { java.nio.file.Files.isSymbolicLink(f.toPath()) }.getOrDefault(false)
}

/** ما حدث في استيراد أو تحديث. */
data class FolderResult(
    val repo: GitRepo,
    /** الفرع الذي يُعرض: الافتراضي في مستودع المجلد، أو [FolderImport.SNAPSHOT_BRANCH] للقطات. */
    val branch: String,
    /** رابط origin في مستودع المجلد، إن كان له: منه هوية الموقع لفتحه عليه. */
    val origin: String?,
    val updates: List<RefUpdate>,
    /** في المجلد مستودع git (لا لقطات). */
    val git: Boolean,
    /** ملفات تُركت لأنها أكبر من [FolderImport.MAX_FILE_BYTES] (في اللقطات). */
    val skipped: List<String> = emptyList(),
)

/**
 * استيراد مجلد على الجهاز مستودعاً يُقرأ كغيره (P4.58)، وتحديثه منه:
 * - مجلد فيه git: يُستنسخ منه نسخة bare كما يُستنسخ من رابط، وتحديثه جلب منه. في أندرويد يُنسخ `.git` أولاً إلى
 *   مجلد مؤقت لأن SAF لا يعطي مساراً ([mirror])، ولا يُعاد نسخ كائن موجود.
 * - مجلد بلا git: تُحفظ ملفاته لقطةً (commit) في فرع [SNAPSHOT_BRANCH]، وكل تحديث تغيّر فيه شيء لقطة جديدة
 *   فوقها، فتعمل المقارنة و«ما تغيّر منذ قرأته» كما في أي مستودع.
 * الملفات تُقرأ فقط: لا يُكتب في المجلد شيء أبداً.
 */
object FolderImport {
    const val SNAPSHOT_BRANCH = "main"
    const val MAX_FILE_BYTES = 50L * 1024 * 1024
    private const val GIT = ".git"

    /** هل في [root] مستودع git: مجلد `.git`، أو هو نفسه مستودع bare. */
    fun isGit(root: FolderNode): Boolean = gitDirOf(root) != null

    private fun gitDirOf(root: FolderNode): FolderNode? {
        val kids = root.children()
        kids.firstOrNull { it.name == GIT && it.isDir }?.let { return it }
        val names = kids.map { it.name }.toSet()
        return root.takeIf { "HEAD" in names && "objects" in names && "refs" in names }
    }

    /** اسم يظهر للمستودع المستورد: اسم المجلد، أو اسم المستودع في origin إن كان له. */
    fun displayName(folderName: String, origin: String?): String =
        origin?.let { RemoteIdentity.parse(it)?.name } ?: folderName.removeSuffix(".git").ifBlank { "folder" }

    /**
     * يستورد [root] إلى [dir] (نسخة التطبيق، تُمحى أولاً).
     * @param cache مجلد مؤقت لنسخ `.git` حين لا يكون للمجلد مسار ([FolderNode.file] null).
     */
    fun import(root: FolderNode, dir: File, cache: File, now: Long, monitor: ProgressMonitor? = null): FolderResult {
        if (!root.exists()) throw FolderGone()
        dir.deleteRecursively()
        return if (isGit(root)) {
            val source = localGitDir(root, cache)
            val repo = GitRepo.clone(source.path, dir, monitor = monitor)
            val branch = repo.defaultBranch() ?: repo.branches().firstOrNull().orEmpty()
            FolderResult(repo, branch, originOf(source), updates = emptyList(), git = true)
        } else {
            init(dir)
            val repo = GitRepo.open(dir)
            try {
                val (updates, skipped) = snapshot(repo, root, now, monitor)
                FolderResult(repo, SNAPSHOT_BRANCH, origin = null, updates = updates, git = false, skipped = skipped)
            } catch (e: Exception) {
                repo.close()
                dir.deleteRecursively()
                throw e
            }
        }
    }

    /** يحدّث [repo] من مجلده [root]: جلب من مستودع المجلد، أو لقطة جديدة إن تغيّرت ملفاته. */
    fun refresh(repo: GitRepo, source: FolderSource, root: FolderNode, cache: File, now: Long, monitor: ProgressMonitor? = null): FolderResult {
        if (!root.exists()) throw FolderGone()
        if (source.git) {
            if (!isGit(root)) throw FolderGone(notGit = true)
            val local = localGitDir(root, cache)
            repo.setOriginUrl(local.path)
            val updates = repo.fetch(monitor = monitor)
            return FolderResult(repo, repo.defaultBranch().orEmpty(), originOf(local), updates, git = true)
        }
        val (updates, skipped) = snapshot(repo, root, now, monitor)
        return FolderResult(repo, SNAPSHOT_BRANCH, origin = null, updates = updates, git = false, skipped = skipped)
    }

    /** المجلد لم يعد موجوداً أو لا يُقرأ، أو لم يعد فيه git وقد استُورد منه. */
    class FolderGone(val notGit: Boolean = false) : Exception(if (notGit) "the folder has no git repository any more" else "the folder can't be read")

    private fun init(dir: File) {
        dir.mkdirs()
        Git.init().setBare(true).setDirectory(dir).setInitialBranch(SNAPSHOT_BRANCH).call().close()
        // كإعدادات نسخة مستنسخة: بلا صيانة تلقائية تستدعي ما ليس في أندرويد
        FileRepositoryBuilder().setGitDir(dir).setBare().build().use { r ->
            r.config.setInt("gc", null, "auto", 0)
            r.config.setInt("gc", null, "autoPackLimit", 0)
            r.config.setBoolean("core", null, "logAllRefUpdates", false)
            r.config.save()
        }
    }

    /**
     * يحفظ ملفات [root] (ما عدا `.git`) لقطةً فوق آخر لقطة. إن لم يتغيّر شيء لا commit جديد ولا تحديث.
     * [monitor] يرى عدد الملفات المقروءة، وإلغاؤه يوقف القراءة بـ CancellationException ولا يُكتب شيء.
     * @return الفرع إن تغيّر، وما تُرك لكبره.
     */
    internal fun snapshot(repo: GitRepo, root: FolderNode, now: Long, monitor: ProgressMonitor? = null): Pair<List<RefUpdate>, List<String>> {
        val r = repo.repository
        val skipped = mutableListOf<String>()
        val refName = Constants.R_HEADS + SNAPSHOT_BRANCH
        val old = r.exactRef(refName)?.objectId
        r.newObjectInserter().use { ins ->
            monitor?.beginTask("Reading files", ProgressMonitor.UNKNOWN)
            val tree = writeTree(ins, root, "", skipped, monitor) ?: emptyTree(ins)
            monitor?.endTask()
            val oldTree = old?.let { id -> RevWalk(r).use { it.parseCommit(id).tree.id } }
            if (oldTree == tree) return emptyList<RefUpdate>() to skipped
            val who = PersonIdent("RepoLens RTL", "repolens@localhost", now, TimeZone.getDefault().getOffset(now) / 60000)
            val commit = CommitBuilder().apply {
                setTreeId(tree)
                if (old != null) setParentId(old)
                author = who
                committer = who
                message = if (old == null) "Imported from the folder ${root.name}\n" else "Files of the folder ${root.name} changed\n"
            }
            val id = ins.insert(commit)
            ins.flush()
            val u = r.updateRef(refName)
            u.setNewObjectId(id)
            u.setExpectedOldObjectId(old ?: ObjectId.zeroId())
            u.setForceUpdate(true)
            val res = u.update()
            check(res in setOf(JGitRefUpdate.Result.NEW, JGitRefUpdate.Result.FAST_FORWARD, JGitRefUpdate.Result.FORCED)) { "couldn't record the snapshot: $res" }
            return listOf(RefUpdate(SNAPSHOT_BRANCH, old?.name, id.name)) to skipped
        }
    }

    private fun emptyTree(ins: ObjectInserter): ObjectId = ins.insert(TreeFormatter())

    /** شجرة المجلد [node]؛ null إن كان فارغاً (git لا يحفظ مجلداً فارغاً). */
    private fun writeTree(ins: ObjectInserter, node: FolderNode, prefix: String, skipped: MutableList<String>, monitor: ProgressMonitor?): ObjectId? {
        data class Item(val name: String, val mode: FileMode, val id: ObjectId)
        val items = mutableListOf<Item>()
        for (child in node.children()) {
            if (monitor?.isCancelled == true) throw java.util.concurrent.CancellationException("cancelled")
            if (child.name == GIT || child.name.isEmpty() || '/' in child.name) continue
            val path = prefix + child.name
            if (child.isDir) {
                writeTree(ins, child, "$path/", skipped, monitor)?.let { items += Item(child.name, FileMode.TREE, it) }
            } else {
                if (child.length > MAX_FILE_BYTES) {
                    skipped += path
                    continue
                }
                val bytes = child.open().use { it.readBytes() }
                if (bytes.size > MAX_FILE_BYTES) {
                    skipped += path
                    continue
                }
                items += Item(child.name, FileMode.REGULAR_FILE, ins.insert(Constants.OBJ_BLOB, bytes))
                monitor?.update(1)
            }
        }
        if (items.isEmpty()) return null
        // ترتيب git: المجلد يُقارن كأن بعد اسمه «/»
        val f = TreeFormatter()
        items.sortedWith { a, b -> compareNames(a.name, a.mode == FileMode.TREE, b.name, b.mode == FileMode.TREE) }
            .forEach { f.append(it.name, it.mode, it.id) }
        return ins.insert(f)
    }

    private fun compareNames(a: String, aTree: Boolean, b: String, bTree: Boolean): Int {
        val x = (a + if (aTree) "/" else "").toByteArray(Charsets.UTF_8)
        val y = (b + if (bTree) "/" else "").toByteArray(Charsets.UTF_8)
        for (i in 0 until minOf(x.size, y.size)) {
            val c = (x[i].toInt() and 0xff) - (y[i].toInt() and 0xff)
            if (c != 0) return c
        }
        return x.size - y.size
    }

    /** مجلد git على نظام الملفات يُستنسخ منه: مجلد المستودع نفسه، أو نسخة منه في [cache] إن لم يكن له مسار. */
    private fun localGitDir(root: FolderNode, cache: File): File {
        val git = gitDirOf(root) ?: throw FolderGone(notGit = true)
        git.file?.let { return it }
        return File(cache, GIT).also { mirror(git, it) }
    }

    /**
     * ينسخ مجلد git [from] إلى [to] ويمحو من [to] ما ليس في [from]. كائنات git لا تتغيّر بعد كتابتها (الملفات في
     * `objects/xx/` و`objects/pack/pack-*`)، فما كان منها في [to] بالحجم نفسه لا يُنسخ ثانية؛ وغيرها (المراجع، HEAD،
     * الإعدادات) يُنسخ دائماً. وما لا يلزم للجلب (الفهرس، السجلّات، الخطافات، LFS، الوحدات الفرعية) لا يُنسخ.
     */
    fun mirror(from: FolderNode, to: File) = copyDir(from, to, Level.TOP)

    private enum class Level { TOP, INNER, OBJECTS, LOOSE, PACK }

    private val SKIPPED_AT_TOP = setOf("index", "logs", "hooks", "lfs", "modules", "worktrees")
    private val HEX2 = Regex("[0-9a-f]{2}")

    private fun copyDir(from: FolderNode, to: File, level: Level) {
        to.mkdirs()
        val seen = mutableSetOf<String>()
        for (child in from.children()) {
            val name = child.name
            if (name.isEmpty() || '/' in name || '\\' in name || name == "." || name == "..") continue
            if (level == Level.TOP && name in SKIPPED_AT_TOP) continue
            seen += name
            val target = File(to, name)
            if (child.isDir) {
                if (target.isFile) target.delete()
                val next = when {
                    level == Level.TOP && name == "objects" -> Level.OBJECTS
                    level == Level.OBJECTS && name == "pack" -> Level.PACK
                    level == Level.OBJECTS && HEX2.matches(name) -> Level.LOOSE
                    else -> Level.INNER
                }
                copyDir(child, target, next)
            } else {
                val fixed = level == Level.LOOSE || (level == Level.PACK && name.startsWith("pack-"))
                if (fixed && target.isFile && child.length >= 0 && target.length() == child.length) continue
                if (target.isDirectory) target.deleteRecursively()
                child.open().use { input -> target.outputStream().use { input.copyTo(it) } }
            }
        }
        to.listFiles()?.filter { it.name !in seen }?.forEach { it.deleteRecursively() }
    }

    private fun originOf(gitDir: File): String? = runCatching {
        FileRepositoryBuilder().setGitDir(gitDir).setMustExist(true).build().use { it.config.getString("remote", "origin", "url") }
    }.getOrNull()?.takeIf { it.isNotBlank() }
}
