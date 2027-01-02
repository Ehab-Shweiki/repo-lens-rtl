package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RepoLinksTest {
    private lateinit var tmp: File
    private lateinit var upstreamDir: File
    private lateinit var upstream: Git
    private var time = 1_700_000_000L

    @Before
    fun setUp() {
        AndroidSafeSystemReader.install()
        tmp = Files.createTempDirectory("repolinks").toFile()
        upstreamDir = File(tmp, "upstream")
        upstream = Git.init().setDirectory(upstreamDir).setInitialBranch("main").call()
    }

    @After
    fun tearDown() {
        upstream.close()
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(upstreamDir, path).apply { parentFile.mkdirs(); writeText(text) }

    private fun commit(message: String): String {
        upstream.add().addFilepattern(".").call()
        upstream.add().addFilepattern(".").setUpdate(true).call()
        val who = PersonIdent("T", "t@example.com", java.time.Instant.ofEpochSecond(time++), java.time.ZoneOffset.UTC)
        return upstream.commit().setMessage(message).setAuthor(who).setCommitter(who).call().name
    }

    /** ما كان سطح المكتب يضيّعه: النسخة المعروضة، ومرجع الرابط، والسطر الأخير، والملف المحلي، وما لا يوجد. */
    @Test
    fun aLinkFollowsTheShownVersionItsRefAndLocalFiles() {
        write("README.md", "# r\n")
        write("docs/old.md", "قديم\n")
        val c1 = commit("one")
        File(upstreamDir, "docs/old.md").delete()
        write("docs/new.md", "جديد\n")
        commit("two")
        val repo = GitRepo.clone(upstreamDir.toURI().toString(), File(tmp, "clone"))
        val local = LocalFiles(File(tmp, "local")).also { it.add("notes/mine.md", "# محلي\n".byteInputStream()) }
        val r = "r1"

        // على رأس الفرع: ملف بسطريه، ومجلد، والجذر
        val head = Location.File(r, "README.md")
        assertEquals(Location.File(r, "docs/new.md", null, anchor = "a", line = 3, lineEnd = 5),
            RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("docs/new.md", anchor = "a", line = 3, lineEnd = 5)))
        assertEquals(Location.Dir(r, "docs", null), RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("docs")))
        assertEquals(Location.Dir(r, "", null), RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("")))
        // ملف في نسخة قديمة: الرابط في تلك النسخة
        val old = Location.File(r, "README.md", c1)
        assertEquals(Location.File(r, "docs/old.md", c1), RepoLinks.resolve(r, "main", repo, local, old, RepoLinks.Link("docs/old.md")))
        assertNull(RepoLinks.resolve(r, "main", repo, local, old, RepoLinks.Link("docs/new.md")))
        // مرجع الرابط: commit موجود يُتّبع، والفرع نفسه رأسه، ومرجع غير معروف يبقى على المعروض
        assertEquals(Location.File(r, "docs/old.md", c1), RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("docs/old.md", ref = c1)))
        assertEquals(Location.File(r, "docs/new.md"), RepoLinks.resolve(r, "main", repo, local, old, RepoLinks.Link("docs/new.md", ref = "main")))
        assertEquals(Location.File(r, "docs/new.md"), RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("docs/new.md", ref = "feature-x")))
        // ملف محلي أُضيف باليد: على رأس الفرع وحده
        assertEquals(Location.File(r, "notes/mine.md", line = 2, local = true),
            RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("notes/mine.md", line = 2)))
        assertEquals(Location.Dir(r, "notes"), RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("notes")))
        assertNull(RepoLinks.resolve(r, "main", repo, local, old, RepoLinks.Link("notes/mine.md")))
        // رابط في ملف محلي، أو في نسخة سابقة منه: من رأس الفرع
        val localShown = Location.File(r, "notes/mine.md", LocalFiles.versionRev(1), local = true)
        assertEquals(Location.File(r, "docs/new.md"), RepoLinks.resolve(r, "main", repo, local, localShown, RepoLinks.Link("docs/new.md")))
        assertNull(RepoLinks.resolve(r, "main", repo, local, head, RepoLinks.Link("missing.md")))
        repo.close()
    }

    @Test
    fun aLinkInAnOpenedFileGoesToAFileOpenedWithIt() {
        val opened = LocalFiles(RepoStorage.openedRoot(tmp))
        OpenedFiles.open(opened, "plan.md", "# خطة\n".byteInputStream())
        assertEquals(OpenedFiles.location("plan.md"), RepoLinks.resolveOpened(opened, RepoLinks.Link("plan.md", anchor = "x")))
        assertNull(RepoLinks.resolveOpened(opened, RepoLinks.Link("other.md")))
        assertNull(RepoLinks.resolveOpened(null, RepoLinks.Link("plan.md")))
    }
}
