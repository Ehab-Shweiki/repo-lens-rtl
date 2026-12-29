package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** سجلّ الملاحظة (P4.51): نصوصها السابقة بنسخها، ومراحل النص الذي كُتبت عليه. */
class NoteHistoryTest {
    private val a = "a".repeat(40)
    private val b = "b".repeat(40)
    private val c = "c".repeat(40)

    private fun part(commit: String = a) = NotePart(3, 3, "كلمة مهمة", 0, "فقرة فيها كلمة مهمة.", commit)

    private fun note() = Note.create("n1", "r1", "docs/a.md", listOf(part()), "  النص الأول ", 1_000)

    @Test
    fun aNewNoteRecordsWhereAndWhenItWasFirstWritten() {
        val n = note()
        assertEquals(a, n.createdOn)
        assertEquals(NoteRevision("النص الأول", 1_000, a), n.first)
        assertEquals(listOf(n.current), n.bodies)
    }

    @Test
    fun editingTheTextKeepsWhatWasThereWithItsVersion() {
        val n1 = note().edited("النص الثاني", listOf(part()), 2_000, b)
        assertEquals("النص الثاني", n1.body)
        assertEquals(listOf(NoteRevision("النص الأول", 1_000, a)), n1.history)
        assertEquals(NoteRevision("النص الثاني", 2_000, b), n1.current)
        val n2 = n1.edited("النص الثالث", listOf(part()), 3_000, c)
        assertEquals(listOf("النص الأول", "النص الثاني", "النص الثالث"), n2.bodies.map { it.body })
        assertEquals(listOf(a, b, c), n2.bodies.map { it.commit })
        // أول تسجيل يبقى كما كان
        assertEquals(NoteRevision("النص الأول", 1_000, a), n2.first)
    }

    @Test
    fun changingOnlyThePhrasesOrSavingTheSameTextAddsNoRevision() {
        val more = NotePart(5, 5, "عبارة", 0, "فقرة فيها عبارة.", b)
        val n = note().edited("النص الأول", listOf(part(), more), 2_000, b)
        assertTrue(n.history.isEmpty())
        assertEquals(2, n.parts.size)
        assertEquals(2_000, n.updatedAt)
        // تاريخ النص لم يتغيّر: تغيّرت العبارات وحدها
        assertEquals(1_000, n.current.at)
    }

    @Test
    fun aNoteSavedBeforeTheHistoryReadsAsItsOwnFirstRecord() {
        val old = Note("n0", "r1", "p.md", a, 1, 1, "x", 0, "x", "نص", createdAt = 10, updatedAt = 20)
        assertEquals(NoteRevision("نص", 20, a), old.first)
        val e = old.edited("نص آخر", old.parts, 30, b)
        assertEquals(a, e.createdOn)
        assertEquals(listOf(NoteRevision("نص", 20, a)), e.history)
    }

    @Test
    fun thePickedPartOfTheHistoryFollowsTheChosenView() {
        val all = listOf(1, 2, 3, 4, 5)
        assertEquals(listOf(5), NoteHistory.pick(all, NoteHistoryView.LATEST, 3))
        assertEquals(listOf(4, 5), NoteHistory.pick(all, NoteHistoryView.PREVIOUS, 3))
        assertEquals(listOf(3, 4, 5), NoteHistory.pick(all, NoteHistoryView.LAST_N, 2))
        assertEquals(all, NoteHistory.pick(all, NoteHistoryView.LAST_N, 10))
        assertEquals(2, NoteHistory.hidden(all, NoteHistoryView.LAST_N, 2))
        assertEquals(listOf(1), NoteHistory.pick(listOf(1), NoteHistoryView.PREVIOUS, 3))
    }

    private fun info(id: String, t: Long) = CommitInfo(id, "m$t", "m$t", "A", "a@x", t, emptyList())

    @Test
    fun aStageIsAddedOnlyWhenTheElementItselfChanges() {
        val v1 = "# عنوان\n\nفقرة فيها كلمة مهمة.\n\nأخرى.\n"
        // سطر أُضيف فوقها: تحرّكت ولم تتغيّر
        val v2 = "# عنوان\n\nجديد.\n\nفقرة فيها كلمة مهمة.\n\nأخرى.\n"
        // تغيّرت والعبارة باقية
        val v3 = "# عنوان\n\nجديد.\n\nفقرة معدّلة فيها **كلمة مهمة**.\n\nأخرى.\n"
        // تغيّر ما بعدها وحده
        val v4 = "# عنوان\n\nجديد.\n\nفقرة معدّلة فيها **كلمة مهمة**.\n\nأخرى تغيّرت.\n"
        // تغيّرت وزالت العبارة
        val v5 = "# عنوان\n\nجديد.\n\nفقرة بلا العبارة.\n\nأخرى تغيّرت.\n"
        val stages = NoteStages.of(
            part(),
            info(a, 1) to v1,
            listOf(info("2", 2) to v2, info("3", 3) to v3, info("4", 4) to v4, info("5", 5) to v5),
        )
        assertEquals(listOf(a, "3", "5"), stages.map { it.commit })
        assertEquals("فقرة فيها كلمة مهمة.", stages[0].text)
        assertEquals("فقرة معدّلة فيها **كلمة مهمة**.", stages[1].text)
        assertTrue(stages[1].hasPhrase)
        assertFalse(stages[2].hasPhrase)
    }

    @Test
    fun aDeletedElementEndsItsStages() {
        val v1 = "فقرة.\n\nفقرة فيها كلمة مهمة.\n\nأخرى.\n"
        val v2 = "فقرة.\n\nأخرى.\n"
        val stages = NoteStages.of(part(), info(a, 1) to v1, listOf(info("2", 2) to v2, info("3", 3) to "x\n"))
        assertEquals(2, stages.size)
        assertNull(stages[1].text)
        // حُذف الملف كله
        val gone = NoteStages.of(part(), info(a, 1) to v1, listOf(info("2", 2) to null))
        assertNull(gone[1].text)
    }

    @Test
    fun theStagesAreReadFromTheRepositoryAfterTheNotesVersion() {
        AndroidSafeSystemReader.install()
        val tmp = Files.createTempDirectory("note-stages").toFile()
        try {
            val dir = File(tmp, "repo")
            Git.init().setDirectory(dir).setInitialBranch("main").call().use { git ->
                var t = 1_700_000_000L
                fun commit(text: String): String {
                    File(dir, "docs").mkdirs()
                    File(dir, "docs/a.md").writeText(text)
                    git.add().addFilepattern(".").call()
                    val who = PersonIdent("T", "t@x", java.time.Instant.ofEpochSecond(t++), java.time.ZoneOffset.UTC)
                    return git.commit().setMessage("c$t").setAuthor(who).setCommitter(who).call().name
                }
                val c0 = commit("قبل.\n\nفقرة أولى.\n")
                val c1 = commit("قبل.\n\nفقرة فيها كلمة مهمة.\n")
                val c2 = commit("قبل تغيّر.\n\nفقرة فيها كلمة مهمة.\n")
                val c3 = commit("قبل تغيّر.\n\nفقرة فيها كلمة مهمة جداً.\n")
                val n = Note.create("n", "r", "docs/a.md", listOf(part(c1)), "ن", 1)
                GitRepo.open(File(dir, ".git")).use { repo ->
                    val stages = NoteStages.of(n, repo, "main").single()!!
                    assertEquals(listOf(c1, c3), stages.map { it.commit })
                    assertEquals("فقرة فيها كلمة مهمة جداً.", stages[1].text)
                    // ما قبل نسختها لا يدخل
                    assertFalse(stages.any { it.commit == c0 || it.commit == c2 })
                    // كل مرحلة برمزها وترتيبها على الفرع (P4.53): c1 الثاني، وc3 الرابع
                    val numbers = repo.commitNumbers("main")
                    assertEquals(listOf("${c1.take(7)} #2", "${c3.take(7)} #4"), stages.map { NoteHistory.commitTag(it.commit, numbers) })
                }
            }
        } finally {
            tmp.deleteRecursively()
        }
    }

    @Test
    fun aCommitIsNamedByItsShortIdAndItsNumberOnTheBranchWhenKnown() {
        val sha = "0123456789abcdef0123456789abcdef01234567"
        assertEquals("0123456 #12", NoteHistory.commitTag(sha, mapOf(sha to 12)))
        // ليس على الفرع، أو استنساخ سطحي: الرمز وحده
        assertEquals("0123456", NoteHistory.commitTag(sha, mapOf("f".repeat(40) to 3)))
        assertEquals("0123456", NoteHistory.commitTag(sha, emptyMap()))
        // ملاحظة سبقت السجلّ بلا نسخة
        assertEquals("", NoteHistory.commitTag(null, mapOf(sha to 1)))
    }
}
