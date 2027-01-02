package io.github.ehabshweiki.repolens.desktop

import io.github.ehabshweiki.repolens.core.FolderSource
import io.github.ehabshweiki.repolens.core.GitRepo
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneOffset
import javax.swing.SwingUtilities

/** استيراد مجلد من الجهاز في تطبيق سطح المكتب وتحديثه منه (P4.58). */
class DesktopImportTest {
    private lateinit var tmp: File

    @Before
    fun setUp() {
        GitRepo.Companion
        tmp = Files.createTempDirectory("desktop-import").toFile()
    }

    @After
    fun tearDown() {
        tmp.deleteRecursively()
    }

    private fun model() = DesktopModel(File(tmp, "data"))

    private fun drainUi() = SwingUtilities.invokeAndWait {}

    private fun write(f: File, text: String) = f.apply { parentFile.mkdirs(); writeText(text) }

    @Test
    fun aFolderOfFilesIsImportedAndItsChangesComeWithUpdate() {
        val docs = File(tmp, "docs")
        write(File(docs, "README.md"), "# one")
        write(File(docs, "guide/a.md"), "a")
        val m = model()
        runBlocking { withTimeout(30_000) { m.startImport(docs).join() } }
        drainUi()
        val entry = m.state.repos.single()
        assertEquals("docs", entry.name)
        assertEquals(FolderSource(docs.absoluteFile.normalize().path, git = false), entry.source)
        assertEquals("main", entry.branch)
        assertNull(m.progress)
        assertEquals(entry.id, m.selected?.id)
        assertEquals(listOf("guide", "README.md"), m.entries.map { it.name })

        // نفس المجلد مرة ثانية: لا يُضاف ثانية
        runBlocking { withTimeout(30_000) { m.startImport(docs).join() } }
        assertEquals(1, m.state.repos.size)
        assertTrue(m.message.orEmpty().contains("docs"))

        // ملف تغيّر في المجلد: يأتي به «تحديث» كجلب من الشبكة، بسجلّه
        write(File(docs, "README.md"), "# two")
        val record = runBlocking { withTimeout(30_000) { m.fetchRecord(entry.id, unseen = false).getOrThrow() } }!!
        assertEquals(1, record.changedFiles)
        assertEquals("# two", m.repoForId(entry.id)!!.readFile("main", "README.md")!!.toString(Charsets.UTF_8))
        // لا جديد: لا سجلّ
        assertNull(runBlocking { m.fetchRecord(entry.id, unseen = false).getOrThrow() })
    }

    @Test
    fun aGitFolderPastedInTheLinkFieldIsImportedWithItsSite() {
        val src = File(tmp, "notes")
        val git = Git.init().setDirectory(src).setInitialBranch("main").call()
        git.repository.config.apply { setString("remote", "origin", "url", "https://github.com/owner/notes.git"); save() }
        write(File(src, "README.md"), "# أهلاً")
        git.add().addFilepattern(".").call()
        val who = PersonIdent("T", "t@example.com", Instant.ofEpochSecond(1_700_000_000), ZoneOffset.UTC)
        git.commit().setMessage("one").setAuthor(who).setCommitter(who).call()
        git.close()
        val m = model()
        // مسار المجلد في خانة الرابط، بين علامتي تنصيص كما ينسخه مستكشف ويندوز
        runBlocking { withTimeout(30_000) { m.startAdd("\"${src.absolutePath}\"").join() } }
        drainUi()
        val entry = m.state.repos.single()
        assertEquals("notes", entry.name)
        assertEquals(true, entry.source?.git)
        assertEquals("owner", entry.remote?.owner)
        assertEquals("main", entry.branch)
        assertEquals("https://github.com/owner/notes", m.github.repoUrl(entry))

        // مجلد حُذف: رسالة تقول ذلك، والنسخة باقية
        src.deleteRecursively()
        runBlocking { withTimeout(30_000) { m.startUpdate().join() } }
        drainUi()
        assertTrue(m.message.orEmpty(), m.message.orEmpty().contains("المجلد غير موجود"))
        assertEquals(1, m.state.repos.size)
    }
}
