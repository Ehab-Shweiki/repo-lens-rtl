package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.nio.file.Files

/** استيراد مجلد على الجهاز مستودعاً وتحديثه منه (P4.58): مجلد ملفات، ومجلد فيه git، وSAF بلا مسار. */
class FolderImportTest {
    private lateinit var tmp: File
    private var now = 1_800_000_000_000L

    @Before
    fun setUp() {
        AndroidSafeSystemReader.install()
        tmp = Files.createTempDirectory("folder-import").toFile()
    }

    @After
    fun tearDown() {
        tmp.deleteRecursively()
    }

    private fun file(root: File, path: String, text: String) = File(root, path).apply { parentFile.mkdirs(); writeText(text) }

    private fun text(repo: GitRepo, rev: String, path: String) = repo.readFile(rev, path)?.toString(Charsets.UTF_8)

    /** عقدة كما في SAF: بلا مسار على نظام الملفات، فيُنسخ `.git` ولا يُستنسخ منه مباشرة. */
    private class NoPath(private val f: File) : FolderNode {
        override val name: String get() = f.name
        override val isDir: Boolean get() = f.isDirectory
        override val length: Long get() = if (f.isFile) f.length() else -1
        override fun children(): List<FolderNode> = (f.listFiles() ?: emptyArray()).sortedBy { it.name }.map(::NoPath)
        override fun open(): InputStream = f.inputStream()
        override fun exists(): Boolean = f.isDirectory
    }

    @Test
    fun aFolderOfFilesBecomesOneCommitAndEachChangeAnother() {
        val docs = File(tmp, "docs")
        file(docs, "README.md", "# مرحبا")
        file(docs, "guide/intro.md", "intro")
        File(docs, "empty").mkdirs()
        file(docs, ".git-not/keep.md", "kept: only .git itself is left out")
        val dir = File(tmp, "repo")

        val first = FolderImport.import(FileNode(docs), dir, File(tmp, "cache"), now)
        first.repo.use { repo ->
            assertFalse(FolderImport.isGit(FileNode(docs)))
            assertEquals(FolderImport.SNAPSHOT_BRANCH, first.branch)
            assertNull(first.origin)
            assertEquals("# مرحبا", text(repo, "main", "README.md"))
            assertEquals("intro", text(repo, "main", "guide/intro.md"))
            // مجلد فارغ لا يُحفظ، كما في git
            assertEquals(listOf(".git-not", "guide", "README.md").sorted(), repo.listDir("main", "")!!.map { it.name }.sorted())
            assertEquals("Imported from the folder docs", repo.log("main").single().fullMessage.trim())

            // لم يتغيّر شيء: لا commit ولا تحديث
            assertTrue(FolderImport.refresh(repo, FolderSource(docs.path, git = false), FileNode(docs), File(tmp, "cache"), now + 1).updates.isEmpty())
            assertEquals(1, repo.log("main").size)

            // تعديل وحذف وإضافة: لقطة جديدة فوق الأولى، ويقرأها سجلّ التحديث كأي جلب
            file(docs, "README.md", "# أهلاً")
            File(docs, "guide/intro.md").delete()
            file(docs, "guide/new.md", "new")
            val second = FolderImport.refresh(repo, FolderSource(docs.path, git = false), FileNode(docs), File(tmp, "cache"), now + 2)
            val u = second.updates.single()
            assertEquals("main", u.name)
            assertEquals(first.repo.log("main").last().id, u.oldId)
            val record = repo.updateRecord(second.updates, "main", null, now + 2, unseen = false)!!
            assertEquals(3, record.changedFiles)
            assertEquals("# أهلاً", text(repo, "main", "README.md"))
            assertNull(text(repo, "main", "guide/intro.md"))
            assertEquals(2, repo.log("main").size)
        }
    }

    @Test
    fun aFileTooLargeIsLeftOutAndSaid() {
        val big = object : FolderNode {
            override val name = "big.bin"
            override val isDir = false
            override val length = FolderImport.MAX_FILE_BYTES + 1
            override fun children() = emptyList<FolderNode>()
            override fun open(): InputStream = error("a file this large is not read")
        }
        val small = object : FolderNode {
            override val name = "a.md"
            override val isDir = false
            override val length = 1L
            override fun children() = emptyList<FolderNode>()
            override fun open(): InputStream = ByteArrayInputStream("a".toByteArray())
        }
        val root = object : FolderNode {
            override val name = "root"
            override val isDir = true
            override val length = -1L
            override fun children() = listOf(big, small)
            override fun open(): InputStream = error("a folder")
        }
        val r = FolderImport.import(root, File(tmp, "repo"), File(tmp, "cache"), now)
        r.repo.use { repo ->
            assertEquals(listOf("big.bin"), r.skipped)
            assertEquals(listOf("a.md"), repo.listDir("main", "")!!.map { it.name })
        }
    }

    @Test
    fun aCancelledSnapshotWritesNothing() {
        val docs = File(tmp, "docs")
        file(docs, "a.md", "a")
        val r = FolderImport.import(FileNode(docs), File(tmp, "repo"), File(tmp, "cache"), now)
        r.repo.use { repo ->
            file(docs, "a.md", "changed")
            val cancelled = object : org.eclipse.jgit.lib.EmptyProgressMonitor() {
                override fun isCancelled() = true
            }
            try {
                FolderImport.refresh(repo, FolderSource(docs.path, git = false), FileNode(docs), File(tmp, "cache"), now + 1, cancelled)
                fail("a cancelled read must stop")
            } catch (_: java.util.concurrent.CancellationException) {
            }
            assertEquals("a", text(repo, "main", "a.md"))
            assertEquals(1, repo.log("main").size)
        }
    }

    @Test
    fun aFolderThatIsGoneChangesNothing() {
        val docs = File(tmp, "docs")
        file(docs, "a.md", "a")
        val r = FolderImport.import(FileNode(docs), File(tmp, "repo"), File(tmp, "cache"), now)
        r.repo.use { repo ->
            docs.deleteRecursively()
            try {
                FolderImport.refresh(repo, FolderSource(docs.path, git = false), FileNode(docs), File(tmp, "cache"), now + 1)
                fail("a missing folder must not be saved as an empty snapshot")
            } catch (_: FolderImport.FolderGone) {
            }
            assertEquals("a", text(repo, "main", "a.md"))
            assertEquals(1, repo.log("main").size)
        }
        try {
            FolderImport.import(FileNode(docs), File(tmp, "repo2"), File(tmp, "cache"), now)
            fail("nothing to import")
        } catch (_: FolderImport.FolderGone) {
        }
    }

    private fun workingCopy(): Pair<File, Git> {
        val src = File(tmp, "work")
        val git = Git.init().setDirectory(src).setInitialBranch("main").call()
        git.repository.config.apply { setString("remote", "origin", "url", "https://github.com/owner/notes.git"); save() }
        return src to git
    }

    private fun commit(git: Git, src: File, path: String, text: String, msg: String) {
        file(src, path, text)
        git.add().addFilepattern(".").call()
        val who = PersonIdent("T", "t@example.com", now, 0)
        git.commit().setMessage(msg).setAuthor(who).setCommitter(who).call()
        now += 1000
    }

    @Test
    fun aGitFolderIsClonedAndUpdatedFromItsCommitsNotItsUncommittedFiles() {
        val (src, git) = workingCopy()
        git.use {
            commit(git, src, "README.md", "one", "first")
            assertTrue(FolderImport.isGit(FileNode(src)))
            val r = FolderImport.import(FileNode(src), File(tmp, "repo"), File(tmp, "cache"), now)
            r.repo.use { repo ->
                assertEquals("main", r.branch)
                assertEquals("https://github.com/owner/notes.git", r.origin)
                assertEquals("notes", FolderImport.displayName(src.name, r.origin))
                assertEquals("one", text(repo, "main", "README.md"))

                // ما لم يُحفظ في commit لا يظهر؛ ما حُفظ يأتي بالتحديث
                file(src, "draft.md", "not committed")
                commit(git, src, "README.md", "two", "second")
                File(src, "draft.md").writeText("still not committed")
                git.rm().addFilepattern("draft.md").setCached(true).call()
                val u = FolderImport.refresh(repo, FolderSource(src.path, git = true), FileNode(src), File(tmp, "cache"), now)
                assertEquals(listOf("main"), u.updates.map { it.name })
                assertEquals("two", text(repo, "main", "README.md"))
                assertEquals(2, repo.log("main").size)
            }
        }
    }

    @Test
    fun withoutAPathTheGitFolderIsCopiedOnceAndOnlyNewObjectsAfter() {
        val (src, git) = workingCopy()
        git.use {
            commit(git, src, "README.md", "one", "first")
            val cache = File(tmp, "cache")
            val r = FolderImport.import(NoPath(src), File(tmp, "repo"), cache, now)
            r.repo.use { repo ->
                assertEquals("one", text(repo, "main", "README.md"))
                assertEquals("https://github.com/owner/notes.git", r.origin)
                val mirror = File(cache, ".git")
                // الفهرس والخطافات لا تلزم للجلب
                assertFalse(File(mirror, "index").exists())
                assertFalse(File(mirror, "hooks").exists())
                // كائن نُسخ مرة لا يُنسخ ثانية: يبقى وقته القديم
                val loose = File(mirror, "objects").walkTopDown().first { it.isFile && it.parentFile.name.matches(Regex("[0-9a-f]{2}")) }
                loose.setLastModified(1_000_000_000_000L)

                commit(git, src, "README.md", "two", "second")
                val u = FolderImport.refresh(repo, FolderSource("content://tree/work", git = true), NoPath(src), cache, now)
                assertEquals(listOf("main"), u.updates.map { it.name })
                assertEquals("two", text(repo, "main", "README.md"))
                assertEquals(1_000_000_000_000L, loose.lastModified())
            }
        }
    }

    @Test
    fun aGitFolderWhoseRepositoryWasRemovedSaysSo() {
        val (src, git) = workingCopy()
        commit(git, src, "a.md", "a", "first")
        git.close()
        val r = FolderImport.import(FileNode(src), File(tmp, "repo"), File(tmp, "cache"), now)
        r.repo.use { repo ->
            File(src, ".git").deleteRecursively()
            try {
                FolderImport.refresh(repo, FolderSource(src.path, git = true), FileNode(src), File(tmp, "cache"), now)
                fail("no git repository to fetch from")
            } catch (e: FolderImport.FolderGone) {
                assertTrue(e.notGit)
            }
            assertEquals("a", text(repo, "main", "a.md"))
        }
    }

    @Test
    fun anImportedFolderIsKeptInTheStateAndNeverAskedForARename() {
        val entry = RepoEntry(
            id = "r1", name = "notes", url = "/home/me/notes", branch = "main", dirName = "r1", addedAt = 1,
            remote = RemoteIdentity.parse("https://github.com/owner/notes"), source = FolderSource("/home/me/notes", git = true),
        )
        val site = WebLinks.site(entry.copy(url = "https://github.com/owner/notes"), GitHubEndpoints())
        assertFalse(RepoRenames.due(entry, site, now))
        assertTrue(RepoRenames.due(entry.copy(source = null), site, now))
        val store = StateStore(File(tmp, "state.json"))
        store.save(AppState(repos = listOf(entry)))
        assertEquals(FolderSource("/home/me/notes", git = true), store.load().repos.single().source)
    }
}
