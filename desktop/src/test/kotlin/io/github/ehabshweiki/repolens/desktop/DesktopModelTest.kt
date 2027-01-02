package io.github.ehabshweiki.repolens.desktop

import org.junit.Assert.assertFalse
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.GitHubException
import io.github.ehabshweiki.repolens.core.UploadProblem
import io.github.ehabshweiki.repolens.core.UploadException
import io.github.ehabshweiki.repolens.core.RepoStorage
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.TreeFile
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.EntryKind
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.NoteRevision
import io.github.ehabshweiki.repolens.core.NoteHistory
import io.github.ehabshweiki.repolens.core.NoteSelection
import io.github.ehabshweiki.repolens.core.ReadMark
import io.github.ehabshweiki.repolens.core.SearchOptions
import io.github.ehabshweiki.repolens.core.StateStore
import io.github.ehabshweiki.repolens.core.TreeEntry
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.JsonFile
import io.github.ehabshweiki.repolens.core.GistTarget
import io.github.ehabshweiki.repolens.core.GistUnfit
import io.github.ehabshweiki.repolens.core.NotesBundle
import io.github.ehabshweiki.repolens.core.NotesCrypto
import io.github.ehabshweiki.repolens.core.NotesLink
import io.github.ehabshweiki.repolens.core.NotesSyncState
import io.github.ehabshweiki.repolens.core.SharedNotes
import io.github.ehabshweiki.repolens.core.notesKey
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneOffset

/**
 * نموذج سطح المكتب دون نافذة ولا Chromium: يستنسخ مستودعاً حقيقياً من القرص، ثم السجلّ والرجوع والتقدّم
 * ومقارنة ملفين و«تغيّر منذ قرأته» كما يطلبها شريط العارض ولوحة السجلّ.
 */
class DesktopModelTest {
    private lateinit var tmp: File
    private lateinit var source: Git
    private lateinit var base: File
    private var time = 1_700_000_000L
    private val commits = mutableListOf<String>()

    @Before
    fun setUp() {
        // تحميل GitRepo يركّب قارئ النظام الآمن، فلا يقرأ JGit إعداد git العام للجهاز (gpg.format مثلاً)
        GitRepo.Companion
        tmp = Files.createTempDirectory("desktop-model").toFile()
        source = Git.init().setDirectory(File(tmp, "src")).setInitialBranch("main").call()
        write("README.md", "# أهلاً\n\nسطر أول.\n")
        write("docs/guide.md", "# دليل\n")
        commit("one")
        write("README.md", "# أهلاً\n\nسطر أول معدّل.\n")
        commit("two")
        write("docs/guide.md", "# دليل\n\nفقرة.\n")
        commit("three")
        base = File(tmp, "data")
    }

    @After
    fun tearDown() {
        source.close()
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) {
        File(tmp, "src/$path").apply { parentFile.mkdirs() }.writeText(text)
    }

    private fun commit(message: String) {
        source.add().addFilepattern(".").call()
        val who = PersonIdent("T", "t@example.com", Instant.ofEpochSecond(time++), ZoneOffset.UTC)
        commits += source.commit().setMessage(message).setAuthor(who).setCommitter(who).call().name
    }

    private fun added(): DesktopModel = DesktopModel(base).also { m ->
        // كما في Smoke: file:///C:/… في ويندوز، وfile:///tmp/… في لينكس
        val path = File(tmp, "src").absoluteFile.invariantSeparatorsPath
        runBlocking { m.add("file://" + if (path.startsWith("/")) path else "/$path") }
        assertNull(m.message, m.message)
    }

    @Test
    fun linksOpenInANewTabAndTheirMenuOpensComparesAndClosesTheOtherTabs() {
        val m = added()
        val id = m.selectedId!!
        fun repo(path: String) = buildJsonObject {
            put("kind", "repo")
            put("path", path)
        }
        // Ctrl+نقرة على رابط ملف: في تبويب جديد بعد المعروض، وهو المعروض الآن
        m.onLink(repo("docs/guide.md"), newTab = true)
        assertEquals(2, m.workspace.tabs.size)
        assertEquals(Location.File(id, "docs/guide.md"), m.location)
        // نقرة يمنى على رابط مجلد: فتحه ونسخ مساره
        m.onLinkMenu(repo("docs"), 12f, 34f)
        val dir = m.linkMenu!!
        assertEquals(Location.Dir(id, "docs"), dir.location)
        assertEquals(listOf(LinkAction.OPEN, LinkAction.COPY_PATH), dir.actions)
        assertEquals(12f to 34f, dir.x to dir.y)
        // وعلى رابط ملف والمعروض ملف: مقارنة المعروض به
        m.onLinkMenu(repo("README.md"), 0f, 0f)
        val file = m.linkMenu!!
        assertEquals("README.md", file.title)
        assertTrue(LinkAction.COMPARE in file.actions)
        m.linkAction(file, LinkAction.COMPARE)
        assertNull(m.linkMenu)
        val diff = m.location as Location.Diff
        assertEquals("docs/guide.md", diff.path)
        assertEquals("README.md", diff.basePath)
        // رابط خارجي: المتصفح ونسخه، وعنوان القائمة الرابط نفسه
        m.onLinkMenu(buildJsonObject { put("kind", "external"); put("url", "https://example.com/a") }, 0f, 0f)
        assertEquals("https://example.com/a", m.linkMenu!!.title)
        assertEquals(listOf(LinkAction.BROWSER, LinkAction.COPY_LINK), m.linkMenu!!.actions)
        // من قائمة التبويب: إغلاق الأخرى يُبقي هذا وحده معروضاً
        m.openInNewTab(Location.File(id, "README.md"))
        val keep = m.workspace.tabs.first().id
        m.closeOtherTabs(keep)
        assertEquals(listOf(keep), m.workspace.tabs.map { it.id })
        assertEquals(keep, m.tab!!.id)
    }

    @Test
    fun aDraggedPanelWidthIsThereNextTime() {
        val m = added()
        m.resize(Panel.SIDEBAR, dx = -80f, rtl = true)
        m.resize(Panel.COMMENT, dx = 40f, rtl = true)
        m.saveLayout()
        m.keepWindow(1500f, 950f, maximized = false)
        val again = DesktopModel(base)
        assertEquals(400f, again.layout.width(Panel.SIDEBAR))
        assertEquals(420f, again.layout.width(Panel.COMMENT))
        assertEquals(1500f to 950f, again.layout.windowWidth to again.layout.windowHeight)
        // ملف المقاسات بجانب ملف الحالة، لا فيه
        assertFalse(File(base, "state.json").readText().contains("sidebar"))
    }

    @Test
    fun aClonedRepositoryOpensItsReadme() {
        val m = added()
        assertEquals("main", m.selected!!.branch)
        assertEquals(Location.File(m.selectedId!!, "README.md"), m.location)
        assertEquals("README.md", m.shownPath)
        assertEquals(listOf("docs", "README.md"), m.entries.map { it.name })
    }

    @Test
    fun historyChangesComparesWithTheCommitBelowAndBackAndForwardWalkTheTab() {
        val m = added()
        m.toggleHistory()
        // الملف تغيّر في commit واحد بعد إنشائه: السجلّ two ثم one
        assertEquals(listOf(commits[1], commits[0]), m.history.map { it.commit.id })
        m.historyChanges(m.history[0])
        val diff = m.location as Location.Diff
        assertEquals(commits[1], diff.rev)
        assertEquals(commits[0], diff.baseRev)
        assertEquals("README.md", diff.basePath)
        assertEquals(commits[0].take(7), diff.baseLabel)
        // السجلّ يتبع المعروض: سجلّ README من النسخة two
        assertEquals(commits[1], m.history.first().commit.id)

        m.back()
        assertEquals("README.md", (m.location as Location.File).path)
        m.forward()
        assertEquals(diff, m.location)
        m.forward()
        assertEquals(diff, m.location)
    }

    @Test
    fun eachSideOfAVersionsComparisonOpensAloneAndItsDescriptionStartsWithTheRange() {
        val m = added()
        val id = m.selectedId!!
        m.toggleHistory()
        m.historyChanges(m.history[0])
        val diff = m.location as Location.Diff
        // زرّا النسخة القديمة والجديدة (P4.38): كلٌّ بنسخته
        assertEquals(Location.File(id, "README.md", commits[0]) to Location.File(id, "README.md", commits[1]), m.compareSides(diff))
        // ملف لا وجود له في الأصل (أُضيف): لا نسخة قديمة
        assertNull(m.compareSides(diff.copy(basePath = "docs/missing.md")).first)

        // الوصف (P4.40): النسختان المقارَنتان بالمدى وما بينهما، ثم المستودع، ثم المسار، ثم القديمة والجديدة،
        // ثم مؤلف الأحدث وتاريخه ورسالته
        val rows = m.detailRows(m.selected!!, commits[2], listOf("المسار" to "README.md"), compareRev = commits[0])
        assertEquals(
            listOf("النسختان المقارَنتان", "المستودع", "المسار", "النسخة القديمة", "النسخة الجديدة", "المؤلف", "التاريخ", "رسالة الأحدث"),
            rows.map { it.first },
        )
        val map = rows.toMap()
        assertEquals("#1 ${commits[0].take(7)} → #3 ${commits[2].take(7)}  ·  بينهما 1 commits", map["النسختان المقارَنتان"])
        assertEquals("${commits[0].take(7)}  one", map["النسخة القديمة"])
        assertEquals("${commits[2].take(7)}  three", map["النسخة الجديدة"])
        assertEquals("three", map["رسالة الأحدث"])
        // والملف وحده: المستودع، ثم المسار، ثم الـ commit بمعرّفيه الطويل والقصير ورقمه، ثم المؤلف والتاريخ والرسالة
        val file = m.detailRows(m.selected!!, commits[2], listOf("المسار" to "README.md"))
        assertEquals(listOf("المستودع", "المسار", "الـ commit", "رقمه على الفرع", "المؤلف", "التاريخ", "الرسالة"), file.map { it.first })
        assertEquals("${commits[2]}  (${commits[2].take(7)})", file.toMap()["الـ commit"])

        // «وصف المقارنة» من قائمة السجلّ: الـ commit مع أبيه، وأول commit مع الجذر بلا مدى
        runBlocking { m.describeHistory(m.history[0]) }
        val d = m.details!!
        // بلا سطر عام فوق الوصف: أول سطر النسختان المقارَنتان
        assertEquals("two" to "", d.title to d.subtitle)
        assertEquals("النسختان المقارَنتان" to "#1 ${commits[0].take(7)} → #2 ${commits[1].take(7)}", d.rows.first())
        runBlocking { m.describeHistory(m.history.last()) }
        val root = m.details!!.rows.toMap()
        assertNull(root["النسختان المقارَنتان"])
        assertEquals("${commits[0]}  (${commits[0].take(7)})", root["الـ commit"])
        assertEquals("#1 من 3", root["رقمه على الفرع"])
        m.closeDetails()
        assertNull(m.details)
    }

    @Test
    fun aTapInTheHistoryComparesWithTheCurrentVersionAndAnotherCommitComparesThisFileOnly() {
        // guide.md: أُنشئ في one وتغيّر في three؛ ونسخة رابعة تغيّره ثانية
        write("docs/guide.md", "# دليل\n\nفقرة معدّلة.\n")
        commit("four")
        val m = added()
        val id = m.selectedId!!
        m.navigate(Location.File(id, "docs/guide.md"))
        m.toggleHistory()
        assertEquals(listOf(commits[3], commits[2], commits[0]), m.history.map { it.commit.id })
        // نقرة على سطر أقدم: الملف برأس الفرع (الحالية) مقارنةً بنسخته فيه
        m.historyTap(m.history[2])
        assertEquals(Location.Diff(id, "docs/guide.md", null, baseRev = commits[0], basePath = "docs/guide.md", baseLabel = commits[0].take(7) + " one"), m.location)
        // والسجلّ باقٍ كما هو، والحالية أوله
        assertEquals(commits[3], m.history.first().commit.id)
        // نقرة على الحالية: ما غيّره commitها
        m.historyTap(m.history[0])
        assertEquals(commits[2], (m.location as Location.Diff).baseRev)
        // «مع commit آخر»: الملف وحده بين النسختين، الأقدم أصلاً أياً اختير أولاً
        m.navigate(Location.File(id, "docs/guide.md"))
        m.startHistoryPick(m.history[0])
        m.historyTap(m.history[2])
        assertNull(m.historyPick)
        val between = m.location as Location.Diff
        assertEquals(commits[3] to commits[0], between.rev to between.baseRev)
        assertEquals("docs/guide.md", between.path)
        // ويُلغى الاختيار إن عُرض ملف آخر
        m.startHistoryPick(m.history[1])
        m.navigate(Location.File(id, "README.md"))
        m.loadHistory()
        assertNull(m.historyPick)
    }

    @Test
    fun theOpenFileIsComparedWithAVersionHasItsOwnDirectionAndTableWidthsAndItsPathOpensFolders() {
        source.checkout().setCreateBranch(true).setName("draft").call()
        write("README.md", "# أهلاً\n\nمسودة.\n")
        commit("draft")
        source.checkout().setName("main").call()
        val m = added()
        val id = m.selectedId!!
        m.open("README.md")
        // «مقارنة مع…»: آخر قراءة، والفرع الآخر، وسجلّ الملف
        m.updateState { io.github.ehabshweiki.repolens.core.FileHistory.markRead(it, id, "README.md", commits[0], "blob", 5_000) }
        val choices = runBlocking { m.compareChoices() }!!
        assertEquals(commits[0], choices.lastRead!!.commit)
        assertEquals(listOf("draft"), choices.branches)
        assertEquals(listOf(commits[1], commits[0]), choices.history.map { it.commit.id })
        // commit من السجلّ: مقارنة في خطوة جديدة، والأصل باسمه
        m.compareAgainst(commits[0], "README.md", m.commitLabel(choices.history[1]))
        val diff = m.location as Location.Diff
        assertEquals(Triple("README.md", commits[0], "README.md"), Triple(diff.path, diff.baseRev, diff.basePath))
        assertEquals(commits[0].take(7) + " one", diff.baseLabel)
        assertTrue(m.tab!!.canGoBack)
        // من المقارنة إلى فرع: تُستبدل بلا خطوة، وبشكلها
        m.replace(diff.copy(asText = true))
        m.compareAgainst("draft", "README.md", "draft")
        val onBranch = m.location as Location.Diff
        assertEquals("draft" to true, onBranch.baseRev to onBranch.asText)
        m.back()
        assertEquals(Location.File(id, "README.md"), m.location)

        // الاتجاه لهذا الملف وحده، والافتراضي ينساه
        val key = io.github.ehabshweiki.repolens.core.AppState.fileKey(id, "README.md")
        val before = m.revision
        m.setFileDirection(io.github.ehabshweiki.repolens.core.TextDirection.LTR)
        assertEquals(io.github.ehabshweiki.repolens.core.TextDirection.LTR, m.fileDirection())
        assertTrue(m.revision > before)
        m.setFileDirection(m.state.settings.defaultDirection)
        assertNull(m.state.directions[key])

        // عروض أعمدة جدول من العارض تُحفظ للملف وتبقى بعد إعادة الفتح؛ ورابط إلى عنوان مفقود يُقال
        m.onMessage(buildJsonObject {
            put("type", "tableWidths")
            put("path", "README.md")
            put("key", "v0")
            put("widths", kotlinx.serialization.json.JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(12.5), kotlinx.serialization.json.JsonNull)))
        })
        assertEquals(mapOf("v0" to listOf(12.5f, null)), io.github.ehabshweiki.repolens.core.TableWidths.of(DesktopModel(base).state, id, "README.md"))
        m.onMessage(buildJsonObject { put("type", "brokenAnchor"); put("anchor", "ليس-هنا") })
        assertEquals("العنوان غير موجود: #ليس-هنا", m.message)
        assertEquals(2.25f to 1.25f, stepFactor(2f, 1) to stepFactor(1.25f, -1))
        assertEquals(2f, stepFactor(2.1f, -1))

        // شريط المسار: جزء يفتح مجلده في القائمة
        m.open("docs/guide.md")
        m.showFolder("docs")
        assertEquals("docs", m.dir)
        assertEquals(DesktopGitHub.Pane.FILES, m.github.paneFor(m.selected!!))
        assertEquals(listOf("guide.md"), m.entries.map { it.name })

        // مقارنة ملفين تبدأ من القائمة: الأول جهة جديدة، والمنقور بعده أصل
        m.startCompareFrom("docs/guide.md")
        m.showFolder("")
        m.enter(m.entries.single { it.name == "README.md" })
        val two = m.location as Location.Diff
        assertEquals("docs/guide.md" to "README.md", two.path to two.basePath)
        assertNull(m.comparing)
    }

    @Test
    fun aBranchOrAShallowCloneIsChosenWhenAddingAndRepositoriesAreSortedFoldedUpdatedAndMeasured() {
        // فرع ثانٍ في المصدر، فيه ملف ليس في main
        source.checkout().setCreateBranch(true).setName("draft").call()
        write("draft.md", "# مسودة\n")
        commit("draft")
        source.checkout().setName("main").call()
        val path = File(tmp, "src").absoluteFile.invariantSeparatorsPath
        val url = "file://" + if (path.startsWith("/")) path else "/$path"

        // استنساخ كامل: الفروع كلها، والتبديل بينها يغيّر ما يُعرض
        val m = added()
        val id = m.selectedId!!
        assertNotNull(m.selected!!.lastOpenedAt)
        assertEquals(listOf("draft", "main"), m.branchesOf(id))
        m.switchBranch(id, "draft")
        assertEquals("draft", m.selected!!.branch)
        assertTrue(m.entries.any { it.name == "draft.md" })
        assertEquals("src: الفرع الآن draft.", m.message)
        m.switchBranch(id, "main")
        assertFalse(m.entries.any { it.name == "draft.md" })

        // فرع واحد وسطحي: في النسخة هو وحده، وآخر commit وحده
        val other = DesktopModel(File(tmp, "data2"))
        runBlocking { other.add(url, branch = " draft ", shallow = true) }
        assertNull(other.message, other.message)
        val one = other.selected!!
        assertEquals("draft" to true, one.branch to one.shallow)
        assertEquals(listOf("draft"), other.branchesOf(one.id))
        assertTrue(other.repoForId(one.id)!!.isShallow)
        runBlocking { other.commits.openLog() }
        assertEquals(1, other.commits.log!!.commits.size)
        assertTrue(other.commits.log!!.shallow)
        // تفاصيل التخزين: المكان والحجم ونوع الاستنساخ
        runBlocking { other.storageDetails(one) }
        val rows = other.details!!.rows.toMap()
        assertEquals("مكان الحفظ", other.details!!.subtitle)
        assertEquals(RepoStorage.gitDir(File(tmp, "data2"), one).absolutePath, rows["المكان"])
        assertEquals("سطحي (آخر commit وحده)", rows["الاستنساخ"])
        assertTrue(rows["نسخة git"]!!, rows["نسخة git"]!!.contains(" في "))
        assertEquals("500 بايت" to "1.5 ك.ب", humanSize(500) to humanSize(1536))

        // مستودع ثانٍ لا نسخة له: يُرتَّب، ويُنقل بين المجلدات، ويتعذّر تحديثه
        val ghost = io.github.ehabshweiki.repolens.core.RepoEntry(
            id = "ghost", name = "Alpha", url = "file:///nowhere/alpha", branch = "main", dirName = "ghost", addedAt = 1,
        )
        m.updateState { it.copy(repos = it.repos + ghost) }
        m.sortRepos(io.github.ehabshweiki.repolens.core.RepoSort.NAME)
        assertEquals(listOf("Alpha", "src"), m.repoList().repos.map { it.name })
        m.sortRepos(io.github.ehabshweiki.repolens.core.RepoSort.NAME)
        assertEquals(listOf("src", "Alpha"), m.repoList().repos.map { it.name })
        // آخر فتح: من الأحدث، والمفتوح للتو أولاً
        m.sortRepos(io.github.ehabshweiki.repolens.core.RepoSort.OPENED)
        assertFalse(m.state.settings.repoSortAscending)
        assertEquals("src", m.repoList().repos.first().name)

        val folder = m.createFolder(" مراجعة  قديمة ", moveRepo = "ghost")!!
        assertEquals(folder, m.createFolder("مراجعة قديمة"))
        assertEquals(listOf("مراجعة قديمة"), m.repoList().folders.map { it.folder.name })
        assertEquals(listOf("src"), m.repoList().repos.map { it.name })
        assertEquals(listOf("Alpha"), m.reposIn(folder).map { it.name })
        assertTrue(folder in m.openFolders)
        val second = m.createFolder("أخرى")!!
        m.renameFolder(second, "مراجعة قديمة")
        assertEquals("يوجد مجلد باسم «مراجعة قديمة».", m.message)
        m.renameFolder(folder, "مراجعة")
        m.moveToFolder(id, folder)
        assertEquals(listOf("Alpha", "src"), m.reposIn(folder).map { it.name }.sorted())
        m.deleteFolder(folder)
        assertEquals(listOf("أخرى"), m.repoList().folders.map { it.folder.name })
        assertEquals(2, m.repoList().repos.size)

        // «تحديث الكل»: جديد للحقيقي، وتعذّر الآخر، ثم رسالة واحدة؛ ولا إلغاء معلّق بعده
        write("README.md", "# أهلاً\n\nسطر أخير.\n")
        commit("four")
        runBlocking { m.updateAll() }
        assertEquals("حُدِّث 2. جاء جديد لـ 1. تعذّر 1.", m.message)
        assertEquals(commits.last(), m.state.repo(id)!!.lastUpdate!!.toRev)
        assertNull(m.progress)
        assertFalse(m.cancellable)
        m.cancelOperation()
        runBlocking { m.updateAll() }
        assertEquals("حُدِّث 2. لا جديد. تعذّر 1.", m.message)
    }

    @Test
    fun theRepositorysLogOpensACommitsFilesAndComparesAnyTwoCommits() {
        val m = added()
        val id = m.selectedId!!
        val c = m.commits
        runBlocking { c.openLog() }
        assertEquals(DesktopGitHub.Pane.LOG, m.github.paneFor(m.selected!!))
        val log = c.log!!
        assertEquals(commits.reversed(), log.commits.map { it.id })
        assertEquals(mapOf(commits[0] to 1, commits[1] to 2, commits[2] to 3), log.numbers)
        // أعداد كل commit، والتراكمية حتى المرجع (الأحدث، ثم ما اختير)
        assertEquals(1 to 1, c.ownCounts(log.commits[1]))
        assertNull(c.cumulativeCounts(0))
        assertEquals(3 to 1, c.cumulativeCounts(2))
        c.useReference(log.commits[1])
        assertEquals(1, c.referenceIndex())
        assertEquals(2 to 0, c.cumulativeCounts(0))
        c.useReference(log.commits[0])
        assertNull(c.reference)

        // نقرة على commit: ما غيّره، في الشريط الجانبي، وزرّ الرجوع إلى السجلّ
        runBlocking { c.tap(log.commits[0]) }
        val three = c.changes!!
        assertEquals(DesktopGitHub.Pane.COMMIT, m.github.paneFor(m.selected!!))
        assertEquals(commits[1] to commits[2], three.from to three.to)
        assertEquals(listOf("docs/guide.md"), three.files.map { it.path })
        assertEquals(2 to 0, c.totals(c.shown()))
        c.openChange(three.files[0])
        assertEquals(commits[1], (m.location as Location.Diff).baseRev)
        c.back()
        assertEquals(DesktopGitHub.Pane.LOG, m.github.paneFor(m.selected!!))

        // مقارنة commitين: الأقدم أصل أياً اختير أولاً، وبينهما commit واحد
        c.startPick(log.commits[0])
        runBlocking { c.tap(log.commits[2]) }
        assertNull(c.pick)
        val range = c.changes!!
        assertEquals(commits[0] to commits[2], range.from to range.to)
        assertEquals(1, range.between)
        assertEquals(listOf("README.md", "docs/guide.md"), range.files.map { it.path }.sorted())

        // الـ commit كاملاً: كل ملفاته، وما تغيّر يُفتح مقارنةً والباقي بنسخته
        runBlocking { c.tap(log.commits[0]); c.loadAllFiles() }
        assertEquals(2, c.allFiles!!.second.size)
        assertEquals(mapOf("docs/guide.md" to io.github.ehabshweiki.repolens.core.ChangeKind.MODIFIED), c.marks())
        c.openTreeFile("README.md")
        assertEquals(Location.File(id, "README.md", commits[2]), m.location)

        // الوصف: المدى والجهتان؛ وأول commit مقارنةً بالجذر
        runBlocking { c.describe() }
        assertEquals("#2 ${commits[1].take(7)} → #3 ${commits[2].take(7)}", m.details!!.rows.toMap()["النسختان المقارَنتان"])
        runBlocking { c.describe(log.commits[2]) }
        assertEquals("الجذر (أول commit)", m.details!!.rows.toMap()["المقارنة مع"])

        // سجلّ مجلد: ما مسّه وحده
        runBlocking { c.openLog("docs") }
        assertEquals(listOf(commits[2], commits[0]), c.log!!.commits.map { it.id })
        assertEquals("سجلّ المجلد: docs", c.log!!.title)
        // وحذف المستودع ينساه
        m.remove(id)
        assertNull(c.log)
        assertNull(c.changes)
    }

    @Test
    fun aScrollMessageIsKeptInTheTabSoBackReturnsToIt() {
        val m = added()
        m.onMessage(buildJsonObject { put("type", "scroll"); put("y", 420) })
        m.open("docs/guide.md")
        assertEquals(0, m.tab!!.current.scrollY)
        m.back()
        assertEquals(420, m.tab!!.current.scrollY)
    }

    @Test
    fun comparingTwoFilesWaitsForTheSecondThenSwaps() {
        val m = added()
        m.startCompare()
        assertNotNull(m.comparing)
        m.enter(TreeEntry("docs", "docs", EntryKind.DIR))
        assertEquals("docs", m.dir)
        // في انتظار الملف الآخر: النقر على ملف يُكمل المقارنة ولا يفتحه
        m.enter(m.entries.single { it.name == "guide.md" })
        assertNull(m.comparing)
        val diff = m.location as Location.Diff
        assertEquals("README.md", diff.path)
        assertEquals("docs/guide.md", diff.basePath)

        m.swap()
        val swapped = m.location as Location.Diff
        assertEquals("docs/guide.md", swapped.path)
        assertEquals("README.md", swapped.basePath)
    }

    @Test
    fun comparingAFileWithItselfIsRefused() {
        val m = added()
        val before = m.location
        m.startCompare()
        m.finishCompare("README.md")
        assertEquals(before, m.location)
        assertTrue(m.message!!.contains("الملف نفسه"))
    }

    @Test
    fun anUpdateRedrawsTheFileAndOffersWhatChangedSinceItWasRead() {
        val m = added()
        val id = m.selectedId!!
        fun spec() = DesktopRequests.build(m.state, m.selected!!, m.repoForId(id)!!, m.location!!)!!
        m.shown(spec())
        assertNull(m.sinceRead)

        runBlocking { m.update() }
        assertEquals("src: المستودع محدَّث.", m.message)
        assertEquals(0, m.revision)

        write("README.md", "# أهلاً\n\nسطر ثالث.\n")
        commit("four")
        runBlocking { m.update() }
        assertEquals("src: تغيّر ملف واحد.", m.message)
        assertEquals(1, m.revision)
        assertEquals(commits[3], m.selected!!.lastUpdate!!.toRev)
        // إعادة الرسم بعد التحديث: الملف من رأس الفرع الجديد، وقد قُرئ في two
        val after = spec()
        assertEquals(commits[3], after.commit)
        m.shown(after)
        assertEquals(commits[2], m.sinceRead!!.commit)
    }

    @Test
    fun tabsOpenCloseAndComeBackAfterARestart() {
        val m = added()
        m.openFileInNewTab("docs/guide.md")
        assertEquals(2, m.workspace.tabs.size)
        assertEquals("docs/guide.md", m.shownPath)
        m.stepTab(1)
        assertEquals("README.md", m.shownPath)
        m.stepTab(-1)
        assertEquals("docs/guide.md", m.shownPath)

        // بعد إعادة التشغيل: التبويبات كما كانت، والمعروض آخر تبويب عُرض، والقائمة على مجلده
        val again = DesktopModel(base)
        assertEquals(listOf("README.md", "docs/guide.md"), again.workspace.tabs.map { (it.location as Location.File).path })
        assertEquals("docs/guide.md", again.shownPath)
        assertEquals("docs", again.dir)
        again.closeTab(again.tab!!.id)
        assertEquals("README.md", again.shownPath)

        // حذف المستودع يغلق تبويباته
        again.remove(again.selectedId!!)
        assertTrue(again.workspace.tabs.isEmpty())
        assertNull(again.location)
    }

    @Test
    fun searchFindsNamesAndTextAndATextHitOpensWithTheSearchRunning() {
        val m = added()
        m.query = "guide"
        runBlocking { m.search() }
        assertEquals(listOf("docs/guide.md"), m.pathFound!!.hits.map { it.path })

        m.searchMode = DesktopModel.SearchMode.TEXT
        m.query = "فقرة"
        runBlocking { m.search() }
        val hit = m.textFound!!.hits.single()
        assertEquals("docs/guide.md", hit.path)
        m.openTextHit(hit)
        val loc = m.location as Location.File
        assertEquals("docs/guide.md", loc.path)
        assertEquals(hit.line, loc.line)
        assertEquals("فقرة", loc.find)

        // تعبير نمطي غير صالح: سببه بدل النتائج
        m.updateSettings { it.copy(searchOptions = SearchOptions(regex = true)) }
        m.query = "("
        runBlocking { m.search() }
        assertNotNull(m.searchError)
        assertNull(m.textFound)
    }

    @Test
    fun aFileChangedSinceItWasReadOffersTheChangesOnce() {
        val id = added().selectedId!!
        // قُرئ README في one، ثم تغيّر في two
        val store = StateStore(File(base, "state.json"))
        val oldBlob = source.repository.resolve("${commits[0]}:README.md").name
        store.save(store.load().let { it.copy(readMarks = it.readMarks + (AppState.fileKey(id, "README.md") to ReadMark(commits[0], oldBlob, 1))) })

        val m = DesktopModel(base)
        val spec = DesktopRequests.build(m.state, m.selected!!, m.repoForId(id)!!, m.location!!)!!
        m.shown(spec)
        assertEquals(commits[0], m.sinceRead!!.commit)
        // يُسجَّل مقروءاً بمحتواه الآن، وإعادة الرسم لا تخفي الشريط
        assertEquals(spec.blob, m.state.readMarks[AppState.fileKey(id, "README.md")]!!.blob)
        m.shown(spec)
        assertNotNull(m.sinceRead)

        m.showSinceRead()
        assertNull(m.sinceRead)
        val diff = m.location as Location.Diff
        assertEquals(commits[0], diff.baseRev)
        assertEquals(DesktopModel.LAST_READ, diff.baseLabel)
    }

    @Test
    fun theTreeShowsTheWholeBranchWithTheShownFilesFoldersOpenAndIsKept() {
        val m = added()
        m.setTreeMode(true)
        m.open("docs/guide.md")
        // مجلد الملف المعروض مفتوح، وما سواه مطويّ
        assertEquals(setOf("docs"), m.treeOpen)
        assertEquals(listOf("docs", "docs/guide.md", "README.md"), m.tree!!.rows(m.treeOpen).map { it.path })
        m.collapseAll()
        assertEquals(listOf("docs", "README.md"), m.tree!!.rows(m.treeOpen).map { it.path })
        m.expandAll()
        assertEquals(setOf("docs"), m.treeOpen)
        // ملف من الشجرة يُفتح، والخيار يبقى بعد إعادة التشغيل
        m.openTreeFile(m.tree!!.rows(m.treeOpen).filterIsInstance<TreeFile>().first { it.path == "README.md" })
        assertEquals("README.md", m.shownPath)
        assertTrue(DesktopModel(base).treeMode)
    }

    @Test
    fun aFileOpenedFromOutsideIsShownVersionedSavedToARepositoryAndRemoved() {
        val m = added()
        val entry = m.selected!!
        val outside = File(tmp, "downloads").apply { mkdirs() }
        val first = File(outside, "plan.md").apply { writeText("# خطة\n\nأولى.\n") }
        runBlocking { m.openExternal(listOf(first)) }
        val loc = m.location as Location.File
        assertEquals(OpenedFiles.REPO, loc.repoId)
        assertEquals("plan.md", loc.path)
        // المختار في القائمة يبقى المستودع، ولا موقع ولا تصدير للملف المفتوح
        assertEquals(entry.id, m.selected!!.id)
        assertFalse(m.canExport)
        assertNull(m.github.siteHere())
        // العارض يبنيه بلا مستودع، ويقرؤه من الملفات المفتوحة
        val spec = DesktopRequests.opened(m.state, loc, files = m.localFiles(OpenedFiles.REPO))!!
        assertEquals(LocalFiles.REV, spec.commit)
        assertEquals("# خطة\n\nأولى.\n", String(m.readLocal(OpenedFiles.REPO, "plan.md")!!))
        // فُتح ثانيةً بعد تعديله (تنزيل أحدث): نسخة جديدة في تبويب جديد، والأولى نسخة سابقة تُقارن بها
        first.writeText("# خطة\n\nثانية.\n")
        val tabs = m.workspace.tabs.size
        runBlocking { m.openExternal(listOf(first, File(outside, "missing.md"))) }
        assertEquals(tabs + 1, m.workspace.tabs.size)
        assertEquals("تعذّر فتح: missing.md", m.message)
        assertEquals(listOf(1), m.localVersions(OpenedFiles.REPO, "plan.md").first.map { it.n })
        assertEquals(listOf("plan.md"), m.openedFiles().map { it.name })
        m.compareLocalVersions(OpenedFiles.REPO, "plan.md", null, 1)
        val d = m.location as Location.Diff
        assertEquals("mdDiff", DesktopRequests.opened(m.state, d, files = m.localFiles(OpenedFiles.REPO))!!.json["kind"]?.jsonPrimitive?.content)
        m.swap()
        assertEquals(LocalFiles.versionRev(1), (m.location as Location.Diff).rev)
        // حفظ في مستودع: ملف محلي في المجلد المختار، ويُفتح هناك
        assertTrue("docs" in m.repoFolders(entry.id))
        runBlocking { m.saveOpenedTo("plan.md", entry.id, "docs") }
        assertEquals("حُفظ في ${entry.name} ملفاً محلياً.", m.message)
        val saved = m.location as Location.File
        assertEquals(Location.File(entry.id, "docs/plan.md", local = true), saved)
        assertEquals("# خطة\n\nثانية.\n", String(m.readLocal(entry.id, "docs/plan.md")!!))
        // الإزالة تحذف الملف المفتوح ونسخه، لا الأصل
        m.openInNewTab(OpenedFiles.location("plan.md"))
        m.removeOpened("plan.md")
        assertTrue(m.openedFiles().isEmpty())
        assertTrue(first.isFile)
    }

    @Test
    fun aSecondLaunchHandsItsFilesToTheRunningOne() {
        val base = File(tmp, "instance").apply { mkdirs() }
        assertFalse(SingleInstance.forward(base, listOf("/x.md")))
        val got = java.util.concurrent.LinkedBlockingQueue<List<String>>()
        val listening = SingleInstance.listen(base) { got.add(it) }!!
        try {
            assertTrue(SingleInstance.forward(base, listOf("/a/plan.md", "/b/notes.md")))
            assertEquals(listOf("/a/plan.md", "/b/notes.md"), got.poll(5, java.util.concurrent.TimeUnit.SECONDS))
            // رمز خطأ: لا تُقبل الرسالة
            val (port, _) = File(base, "instance").readText().split(' ').let { it[0].toInt() to it[1] }
            File(base, "instance").writeText("$port wrong")
            assertFalse(SingleInstance.forward(base, listOf("/c.md")))
            assertNull(got.poll(300, java.util.concurrent.TimeUnit.MILLISECONDS))
        } finally {
            listening.close()
        }
    }

    @Test
    fun localFilesOfARepositoryOutsideGitHubStayOnTheDeviceAndRefusalsAreExplained() {
        val m = added()
        m.goTo("docs")
        val outside = File(tmp, "out-up").apply { mkdirs() }
        runBlocking { m.addLocal(listOf(File(outside, "a.md").apply { writeText("A\n") }, File(outside, "b.md").apply { writeText("B\n") })) }
        val entry = m.selected!!
        // مستودع ليس على GitHub (نسخة من مجلد): لا نافذة إرسال بعد الإضافة، ولا إرسال
        assertNull(m.uploadAsk)
        assertFalse(m.canUpload(entry.id))
        assertEquals(listOf("docs/a.md", "docs/b.md"), m.localPaths(entry.id))
        m.askUpload(entry.id, listOf("docs/a.md"))
        assertNull(m.uploadAsk)
        assertEquals("إرسال الملفات إلى المستودع يحتاج حسابه على GitHub.", m.message)
        // ما كان منها في الفرع: لا شيء، فرسالتها «Add»
        assertTrue(runBlocking { m.inBranch(entry.id, listOf("docs/a.md", "docs/guide.md")) } == setOf("docs/guide.md"))
        // أسباب الرفض تُشرح باسم الفرع والملفات
        assertEquals("الملفات على main كما هي: لا شيء يُرسل.", m.uploadProblem(UploadException(UploadProblem.NOTHING_CHANGED, "x"), "main"))
        assertTrue(m.uploadProblem(UploadException(UploadProblem.CHANGED_ON_SITE, "x", listOf("docs/a.md")), "main").contains("a.md"))
        assertTrue(m.uploadProblem(GitHubException(GitHubErrorKind.FORBIDDEN, "no", 403, "contents=write"), "main").contains("Contents: Read and write"))
        assertEquals("لا يُسمح للحساب بهذا هنا. يطلب GitHub الصلاحية: pull_requests=write.", m.uploadProblem(GitHubException(GitHubErrorKind.FORBIDDEN, "no", 403, "pull_requests=write"), "main"))
    }

    @Test
    fun aGistTakesTextOnlyAndItsRecordGoesWithTheRepository() {
        val m = added()
        m.goTo("docs")
        val outside = File(tmp, "out-gist").apply { mkdirs() }
        runBlocking {
            m.addLocal(listOf(File(outside, "a.md").apply { writeText("A\n") }, File(outside, "logo.png").apply { writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0, 1)) }))
        }
        val entry = m.selected!!
        // لا gist بعد: الوصف المقترح باسم المستودع، والثنائي لا يُرسل
        assertNull(m.gistTarget(entry.id))
        assertEquals("Local files of ${entry.name} (RepoLens RTL)", m.gistDescription(entry.id))
        assertEquals(mapOf("docs/logo.png" to GistUnfit.BINARY), runBlocking { m.gistUnfit(entry.id, m.localPaths(entry.id)) })

        // الـ gist المحفوظ يبقى بعد إعادة الفتح، ويُنسى مع المستودع
        val target = GistTarget(entry.id, "a".repeat(32), "octo", "https://gist.github.com/octo/" + "a".repeat(32), description = "Handbook files", paths = listOf("docs/a.md"))
        JsonFile.gistTargets(File(base, "gist-targets.json")).save(listOf(target))
        val again = DesktopModel(base)
        assertEquals(target, again.gistTarget(entry.id))
        assertEquals("Handbook files", again.gistDescription(entry.id))
        again.remove(entry.id)
        assertTrue(again.gistTargets.isEmpty())
        assertTrue(JsonFile.gistTargets(File(base, "gist-targets.json")).load().isEmpty())

        // أسباب الرفض الجديدة تُشرح بما سمّاه GitHub واسم النسخة
        val refused = UploadException(UploadProblem.FORK_REFUSED, "x", url = "https://github.com/team/handbook/fork", cause = GitHubException(GitHubErrorKind.FORBIDDEN, "no", 403, "administration=write"))
        assertTrue(m.uploadProblem(refused, "main").contains("administration=write"))
        assertTrue(m.uploadProblem(UploadException(UploadProblem.FORK_NOT_WRITABLE, "x", url = "https://github.com/octo/handbook"), "main").contains("octo/handbook"))
        assertTrue(m.uploadProblem(UploadException(UploadProblem.NOT_TEXT, "x", listOf("img/logo.png")), "main").contains("logo.png"))
    }

    @Test
    fun theSameLocalFileAddedAgainBecomesANewVersionAndVersionsAreCompared() {
        val m = added()
        m.goTo("docs")
        val outside = File(tmp, "out2").apply { mkdirs() }
        val first = File(outside, "plan.md").apply { writeText("# خطة\n\nأولى.\n") }
        runBlocking { m.addLocal(listOf(first)) }
        val entry = m.selected!!
        assertEquals("docs/plan.md", (m.location as Location.File).path)
        // الاسم نفسه مرة ثانية: نسخة جديدة لا ملف مرقّم، وتُحفظ الأولى نسخةً سابقة
        val second = File(File(tmp, "out3").apply { mkdirs() }, "plan.md").apply { writeText("# خطة\n\nثانية.\n") }
        runBlocking { m.addLocal(listOf(second)) }
        assertEquals(listOf("plan.md"), m.localEntries.map { it.name })
        assertEquals(listOf(1), m.localVersions(entry.id, "docs/plan.md").first.map { it.n })
        assertEquals("# خطة\n\nثانية.\n", String(m.readLocal(entry.id, "docs/plan.md")!!))
        assertEquals("# خطة\n\nأولى.\n", String(m.readLocal(entry.id, "docs/plan.md", 1)!!))
        // من نافذة النسخ: نسخة مطابقة لا تُضاف، ونسخة ثالثة تُضاف
        runBlocking { m.addLocalVersion(entry.id, "docs/plan.md", second) }
        assertEquals("مطابقة للنسخة الحالية: لم يُضف شيء.", m.message)
        val third = File(outside, "plan3.md").apply { writeText("# خطة\n\nثالثة.\n") }
        runBlocking { m.addLocalVersion(entry.id, "docs/plan.md", third) }
        assertEquals("أُضيفت النسخة 3، وحُفظت التي قبلها.", m.message)
        assertEquals(listOf(1, 2), m.localVersions(entry.id, "docs/plan.md").first.map { it.n })
        // مقارنة الأولى بالحالية: الجهتان محليتان، والأصل يُقرأ بمرجع نسخته
        m.compareLocalVersions(entry.id, "docs/plan.md", null, 1)
        val d = m.location as Location.Diff
        assertTrue(d.files && d.localNew && d.localBase)
        assertEquals(LocalFiles.versionRev(1), d.baseRev)
        val spec = DesktopRequests.build(m.state, entry, m.repoForId(entry.id)!!, d, local = m.localFiles(entry.id))!!
        assertEquals("mdDiff", spec.json["kind"]?.jsonPrimitive?.content)
        assertEquals(LocalFiles.versionRev(1), spec.json["baseRev"]?.jsonPrimitive?.content)
        // ونسخة تُفتح وحدها بمرجعها، ويقرؤها العارض من نسخها لا من الحالية
        val v1 = DesktopRequests.build(m.state, entry, m.repoForId(entry.id)!!, Location.File(entry.id, "docs/plan.md", LocalFiles.versionRev(1), local = true), local = m.localFiles(entry.id))!!
        assertEquals(LocalFiles.versionRev(1), v1.commit)
        assertEquals("# خطة\n\nأولى.\n", String(m.readLocal(entry.id, "docs/plan.md", LocalFiles.versionOf(v1.commit))!!))
        // حذف الملف يحذف نسخه
        m.deleteLocal("docs/plan.md")
        assertTrue(m.localVersions(entry.id, "docs/plan.md").first.isEmpty())
    }

    @Test
    fun aLocalFileIsAddedBesideGitShownAndDeleted() {
        val m = added()
        m.goTo("docs")
        val outside = File(tmp, "out").apply { mkdirs() }
        val note = File(outside, "guide.md").apply { writeText("# ملاحظاتي\n") }
        // اسم لاتيني: في لينكس بلا لغة (POSIX) يكتب JVM الاسم العربي على القرص «????»
        val img = File(outside, "pic.png").apply { writeBytes(byteArrayOf(0, 1, 2)) }
        // ملف باسم ملف في git يُعطى رقماً، فلا يخفيه
        runBlocking { m.addLocal(listOf(note)) }
        val loc = m.location as Location.File
        assertEquals("docs/guide (2).md", loc.path)
        assertTrue(loc.local)
        assertEquals(listOf("guide (2).md"), m.localEntries.map { it.name })
        // طلب العارض يقرأه من الملفات المحلية، والعارض يقرأ منها صوره، وإلا من git
        val entry = m.selected!!
        val spec = DesktopRequests.build(m.state, entry, m.repoForId(entry.id)!!, loc, local = m.localFiles(entry.id))!!
        assertEquals(LocalFiles.REV, spec.commit)
        assertEquals("# ملاحظاتي\n", String(m.readLocal(entry.id, "docs/guide (2).md")!!))
        assertEquals("# دليل\n\nفقرة.\n", String(m.readLocal(entry.id, "docs/guide.md")!!))

        runBlocking { m.addLocal(listOf(img, File(outside, "missing.md"))) }
        assertEquals("تعذّرت إضافة: missing.md", m.message)
        m.setTreeMode(true)
        assertTrue(m.tree!!.rows(m.treeOpen).any { it.path == "docs/pic.png" && it.local })

        // حذف الملف المعروض يرجع بالتبويب خطوة، والشجرة تُبنى من جديد
        m.deleteLocal("docs/guide (2).md")
        assertEquals("README.md", m.shownPath)
        assertNull(m.readLocal(entry.id, "docs/guide (2).md"))
        assertFalse(m.tree!!.rows(m.tree!!.folders).any { it.path == "docs/guide (2).md" })
        // حذف المستودع يحذف ملفاته المحلية
        val dir = RepoStorage.localDir(base, entry)
        assertTrue(dir.isDirectory)
        m.remove(entry.id)
        assertFalse(dir.exists())
    }

    @Test
    fun anExportIsAskedWithoutTheRepositorysDetailsUnlessChosenAndWritten() {
        val m = added()
        m.historyChanges(run { m.toggleHistory(); m.history.first() })
        val diff = m.location as Location.Diff
        assertEquals("README.md (changes).html", m.exportName(details = false))
        // نسختان بعينهما من السجلّ: كلٌّ بمعرّفه
        assertEquals("README.md (${diff.baseRev!!.take(7)}..${diff.rev!!.take(7)}).html", m.exportName(details = true))

        val bare = m.exportRequest(details = false, layout = "split")!!
        assertEquals(0, bare["head"]!!.jsonObject["lines"]!!.jsonArray.size)
        assertEquals("split", bare["layout"]!!.jsonPrimitive.content)
        assertEquals("rtl", bare["head"]!!.jsonObject["dir"]!!.jsonPrimitive.content)
        val full = m.exportRequest(details = true, layout = null)!!
        val lines = full["head"]!!.jsonObject["lines"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(3, lines.size)
        assertTrue(lines[1], lines[1].startsWith("الجديد: README.md · "))
        assertTrue(lines[2], lines[2].startsWith("الأصل: README.md · ${diff.baseRev!!.take(7)} · one · "))

        // الصفحة من العارض تُكتب في الملف المختار
        val out = File(tmp, "page.html")
        assertTrue(runBlocking { m.export(false, null, out) { req -> "<html>${req["head"]!!.jsonObject["title"]!!.jsonPrimitive.content}</html>" } })
        assertEquals("<html>README.md</html>", out.readText())
        assertTrue(m.message!!.startsWith("حُفظت الصفحة"))
        // النقر على الرسالة، أو على زرها، يفتح الصفحة (P4.36)
        assertEquals("فتح", m.messageAction?.label)
        assertTrue(m.messageAction!!.tap)
        assertFalse(runBlocking { m.export(false, null, File(tmp, "x.html")) { error("timeout") } })
        assertEquals("تعذّر تصدير الصفحة. حاول مرة أخرى.", m.message)
        // رسالة الفشل بلا زر
        assertNull(m.messageAction)
    }

    @Test
    fun theTextDiffAndTheRenderedViewSwapInPlaceWithoutAStepBack() {
        val m = added()
        val id = m.selectedId!!
        val diff = Location.Diff(id, "README.md", commits[1], baseRev = commits[0])
        m.navigate(diff)
        val steps = m.tab!!.entries.size
        fun kind() = DesktopRequests.build(m.state, m.selected!!, m.repoForId(id)!!, m.location!!)!!.json["kind"]!!.jsonPrimitive.content
        assertEquals("mdDiff", kind())
        // «عرض فروق النص» ثم «عرض المنسّق» (P4.34): المعروض نفسه، ولا خطوة جديدة في الرجوع
        m.replace(diff.copy(asText = true))
        assertEquals(steps, m.tab!!.entries.size)
        assertEquals("codeDiff", kind())
        m.replace(diff)
        assertEquals("mdDiff", kind())
        // والملف: «عرض المصدر» في مكانه
        m.navigate(Location.File(id, "README.md"))
        m.replace(Location.File(id, "README.md", asSource = true))
        assertEquals(steps + 1, m.tab!!.entries.size)
        assertEquals("code", kind())
    }

    @Test
    fun aQuickNoteIsWrittenOnSeveralPhrasesFollowedToANewerVersionEditedAndDeleted() {
        val m = added()
        val id = m.selectedId!!
        fun shown() = m.shown(DesktopRequests.build(m.state, m.selected!!, m.repoForId(id)!!, m.location!!)!!)
        // README كما كان في one: «سطر أول.» قبل أن يُعدَّل في two
        m.navigate(Location.File(id, "README.md", commits[0]))
        shown()
        assertTrue(m.notable)
        val title = NoteSelection(1, 1, "أهلاً", 0, "أهلاً")
        val line = NoteSelection(3, 3, "سطر أول", 0, "سطر أول.")
        assertEquals(NoteDraft.FIRST, m.startNote(title))
        assertEquals("k1", m.addNotePhrase(line))
        // العبارة نفسها لا تُضاف مرتين، والمزالة قبل الحفظ يزول تظليلها باسمها
        assertNull(m.addNotePhrase(line))
        assertEquals("k1", m.removeNotePhrase(1))
        assertEquals("k2", m.addNotePhrase(line))
        // بلا نص لا تُحفظ
        assertNull(m.saveNote(now = 5))
        m.noteDraft!!.body = "  نصها  "
        val note = m.saveNote(now = 5)!!
        assertNull(m.noteDraft)
        assertEquals("حُفظت الملاحظة على هذا الجهاز.", m.message)
        assertEquals(listOf("أهلاً", "سطر أول"), note.parts.map { it.phrase })
        assertEquals(commits[0], note.commit)
        assertEquals("نصها", note.body)
        assertEquals(5L, note.createdAt)
        // نسختها برمزها وترتيبها على الفرع (P4.53): one الأول من ثلاثة
        val numbers = runBlocking { m.commitNumbers(id) }
        assertEquals(mapOf(commits[0] to 1, commits[1] to 2, commits[2] to 3), numbers)
        assertEquals("${commits[0].take(7)} #1", NoteHistory.commitTag(note.first.commit, numbers))
        // في notes.json كما في أندرويد: يقرؤها التطبيق حين يُفتح ثانيةً
        assertEquals(listOf(note), DesktopModel(base).notes)
        assertEquals(listOf(note), m.fileNotes)

        // في رأس الفرع: العنوان في سطره، والسطر الذي تغيّر يُبحث عن عبارته فيما حلّ محله
        m.open("README.md")
        shown()
        val list = m.placeNotes(m.fileNotes)!!.map { it.jsonObject }
        assertEquals(listOf("أهلاً", "سطر أول"), list.map { it["phrase"]!!.jsonPrimitive.content })
        assertEquals("1", list[0]["line"]!!.jsonPrimitive.content)
        assertNull(list[1]["line"])
        assertEquals(listOf("2", "3"), listOf(list[1]["from"]!!.jsonPrimitive.content, list[1]["to"]!!.jsonPrimitive.content))

        // تعديلها: عبارة محفوظة تُزال بلا اسم في العارض، ويبقى تاريخ كتابتها
        m.editNote(note)
        assertNull(m.removeNotePhrase(0))
        m.noteDraft!!.body = "نص آخر"
        val edited = m.saveNote(now = 9)!!
        assertEquals(note.id, edited.id)
        assertEquals(listOf("سطر أول"), edited.parts.map { it.phrase })
        assertEquals(5L, edited.createdAt)
        assertEquals(9L, edited.updatedAt)
        assertEquals("عُدّلت الملاحظة.", m.message)
        assertEquals(listOf(edited), m.notes)
        // سجلّها (P4.51): نصها الأول بنسخته، والحالي بالنسخة المعروضة حين عُدّل، وأول تسجيل كما كان
        assertEquals(listOf(NoteRevision("نصها", 5, commits[0])), edited.history)
        assertEquals(NoteRevision("نص آخر", 9, m.shownCommit), edited.current)
        assertEquals(NoteRevision("نصها", 5, commits[0]), edited.first)
        // «سطر أول» تغيّر في two: مرحلتان، حين كُتبت ثم حين تغيّر
        val stages = runBlocking { m.noteStages(edited) }!!.single()!!
        assertEquals(2, stages.size)
        assertEquals(commits[0], stages[0].commit)
        assertEquals("سطر أول.", stages[0].text)

        // ملاحظة لم تُحفظ تُترك مع صفحتها
        m.startNote(title)
        m.open("docs/guide.md")
        assertNull(m.noteDraft)

        m.deleteNote(note.id)
        assertEquals(emptyList<Any>(), m.notes)
        assertEquals(emptyList<Any>(), DesktopModel(base).notes)
    }

    @Test
    fun othersNotesFromALinkAreShownReadOnlyAndADeletedNoteIsRemembered() {
        val m = added()
        val id = m.selectedId!!
        fun shown(x: DesktopModel) = x.shown(DesktopRequests.build(x.state, x.selected!!, x.repoForId(id)!!, x.location!!)!!)
        shown(m)
        m.startNote(NoteSelection(1, 1, "أهلاً", 0, "أهلاً"))
        m.noteDraft!!.body = "ملاحظتي"
        val mine = m.saveNote(now = 5)!!
        // هوية المستودع في المزامنة: الخادم/المالك/الاسم، لا معرّفه على هذا الجهاز
        val key = m.notesSync.keyOf(id)!!
        assertEquals(m.selected!!.remote!!.notesKey, key)

        // ما قُرئ من رابط غيره: ملاحظة على README، وملاحظتي نفسها (وصلته منّي) فلا تتكرر، وأخرى على ملف آخر
        val theirs = mine.copy(id = "n9", body = "ملاحظة دانة", createdAt = 7, updatedAt = 7)
        val bundle = NotesBundle(key, listOf(theirs, mine, theirs.copy(id = "n10", path = "docs/guide.md")), author = "dana", authorName = "Dana", at = 8)
        val link = NotesLink("g1", "https://gist.github.com/dana/g1", NotesCrypto.keyText(NotesCrypto.newKey()), at = 8)
        JsonFile.shared(File(base, "shared-notes.json")).save(listOf(SharedNotes("g1", bundle, fetchedAt = 8)))
        JsonFile.syncState(File(base, "notes-sync.json")).save(NotesSyncState(links = listOf(link), auto = false))

        val m2 = DesktopModel(base)
        m2.navigate(Location.File(id, "README.md"))
        shown(m2)
        val notes = m2.fileNotes
        assertEquals(listOf(mine.id, "g1_n9"), notes.map { it.id })
        assertFalse(notes[0].readOnly)
        assertTrue(notes[1].readOnly)
        assertEquals("Dana", notes[1].author)
        assertEquals(id, notes[1].repoId)
        // تُخفى ثم تُعاد، ويُحذف الرابط فيزول ما قُرئ منه
        m2.notesSync.setLinkHidden("g1", true)
        assertEquals(listOf(mine.id), m2.fileNotes.map { it.id })
        m2.notesSync.setLinkHidden("g1", false)
        assertEquals(2, m2.fileNotes.size)
        m2.notesSync.removeLink("g1")
        assertEquals(listOf(mine.id), m2.fileNotes.map { it.id })
        assertEquals(emptyList<Any>(), JsonFile.shared(File(base, "shared-notes.json")).load())
        assertTrue(JsonFile.syncState(File(base, "notes-sync.json")).load().links.single().removed)

        // نص ليس رابط ملاحظات لا يُضاف
        assertFalse(runBlocking { m2.notesSync.addLink("https://gist.github.com/dana/g1") })
        assertEquals(1, m2.notesSync.state.links.size)

        // الحذف يُسجَّل ليُحذف من الأجهزة الأخرى في المزامنة التالية
        m2.deleteNote(mine.id)
        assertTrue(mine.id in m2.notesSync.state.deleted)
        assertTrue(mine.id in JsonFile.syncState(File(base, "notes-sync.json")).load().deleted)
        assertEquals(emptyList<Any>(), m2.notes)
    }

    @Test
    fun notesAreNotWrittenOnALocalFileAndGoWithTheirRepository() {
        val m = added()
        val id = m.selectedId!!
        val entry = m.selected!!
        fun shown() = m.shown(DesktopRequests.build(m.state, m.selected!!, m.repoForId(id)!!, m.location!!, local = m.localFiles(id))!!)
        shown()
        m.startNote(NoteSelection(1, 1, "أهلاً", 0, "أهلاً"))
        m.noteDraft!!.body = "على README"
        assertNotNull(m.saveNote())
        // ملف محلي بلا نسخة تُتبَّع فيها
        File(RepoStorage.localDir(base, entry), "local.md").apply { parentFile.mkdirs() }.writeText("# محلي\n")
        m.navigate(Location.File(id, "local.md", local = true))
        shown()
        assertFalse(m.notable)
        assertNull(m.startNote(NoteSelection(1, 1, "محلي", 0, "محلي")))
        m.remove(id)
        assertEquals(emptyList<Any>(), m.notes)
        assertEquals(emptyList<Any>(), DesktopModel(base).notes)
    }

    @Test
    fun theDescriptionOfTwoFilesFollowsTheOrderOfTwoVersions() {
        val m = added()
        val id = m.selectedId!!
        val entry = m.selected!!
        // P4.42: الدليل في رأس الفرع مقارنةً بأول نسخة من README
        m.navigate(FileCompare.diff(CompareSide(id, "docs/guide.md"), CompareSide(id, "README.md", commits[0]), entry.branch)!!)
        runBlocking { m.describeHere() }
        val rows = m.details!!.rows
        assertEquals(listOf("الملفان المقارَنان", "المستودع", "الملف القديم", "الملف الجديد", "المؤلف", "التاريخ", "رسالة الأحدث"), rows.map { it.first })
        val map = rows.toMap()
        assertEquals("README.md → guide.md  ·  #1 ${commits[0].take(7)} → #3 ${commits[2].take(7)}  ·  بينهما 1 commits", map["الملفان المقارَنان"])
        assertEquals("README.md\n${commits[0].take(7)}  one", map["الملف القديم"])
        assertEquals("docs/guide.md\n${commits[2].take(7)}  three", map["الملف الجديد"])
        assertEquals("three", map["رسالة الأحدث"])
        // جهة محلية: «محلي» في صفّها، والمؤلف والتاريخ والرسالة من الجهة الأخرى
        File(RepoStorage.localDir(base, entry), "local.md").apply { parentFile.mkdirs() }.writeText("# محلي\n")
        m.navigate(FileCompare.diff(CompareSide(id, "local.md", local = true), CompareSide(id, "README.md", commits[1]), entry.branch)!!)
        runBlocking { m.describeHere() }
        val local = m.details!!.rows
        assertEquals(listOf("الملفان المقارَنان", "المستودع", "الملف القديم", "الملف الجديد", "المؤلف", "التاريخ", "الرسالة"), local.map { it.first })
        assertEquals("README.md → local.md", local.toMap()["الملفان المقارَنان"])
        assertEquals("local.md\nمحلي", local.toMap()["الملف الجديد"])
        assertEquals("two", local.toMap()["الرسالة"])
    }

    @Test
    fun everyTextTheViewerWritesHasADesktopText() {
        // P4.31: نصوص الرسوم البيانية مع نصوص العارض الأخرى؛ مفتاح بلا نص يظهر بالإنجليزية
        val missing = io.github.ehabshweiki.repolens.core.ViewerRequests.LABEL_KEYS.filter { it !in DesktopRequests.labels }
        assertEquals(emptyList<String>(), missing)
        assertTrue("chartTouch" in DesktopRequests.labels)
    }

    // ───── ما كان في أندرويد وحده (P5.12) ─────

    private fun link(path: String, line: Int? = null, lineEnd: Int? = null) = buildJsonObject {
        put("kind", "repo")
        put("path", path)
        line?.let { put("line", it) }
        lineEnd?.let { put("lineEnd", it) }
    }

    @Test
    fun aLinkFollowsTheShownVersionItsLinesLocalAndOpenedFilesAndSaysWhenMissing() {
        write("docs/new.md", "# جديد\n")
        commit("four")
        val m = added()
        val id = m.selectedId!!
        // في نسخة قديمة: الرابط في تلك النسخة، وما أُضيف بعدها ليس فيها فيقال ذلك
        m.navigate(Location.File(id, "README.md", commits[0]))
        m.onLink(link("docs/guide.md"), newTab = false)
        assertEquals(Location.File(id, "docs/guide.md", commits[0]), m.location)
        m.onLink(link("docs/new.md"), newTab = false)
        assertEquals("غير موجود في هذه النسخة: docs/new.md", m.message)
        assertEquals(Location.File(id, "docs/guide.md", commits[0]), m.location)
        // على رأس الفرع: السطر الأول والأخير معاً
        m.navigate(Location.File(id, "README.md"))
        m.onLink(link("docs/new.md", line = 2, lineEnd = 3), newTab = false)
        assertEquals(Location.File(id, "docs/new.md", line = 2, lineEnd = 3), m.location)
        // ملف محلي أُضيف باليد، ومجلده في القائمة
        m.localFiles(id)!!.add("notes/mine.md", "# محلي\n".byteInputStream())
        m.onLink(link("notes/mine.md"), newTab = false)
        assertEquals(Location.File(id, "notes/mine.md", local = true), m.location)
        assertEquals("notes", m.dir)
        // ملف فُتح من خارج التطبيق: رابطه إلى ملف فُتح معه، ولا مستودع وراءه
        val outside = File(tmp, "downloads").apply { mkdirs() }
        val plan = File(outside, "plan.md").apply { writeText("# خطة\n") }
        val other = File(outside, "other.md").apply { writeText("[الخطة](plan.md)\n") }
        runBlocking { m.openExternal(listOf(plan, other)) }
        assertEquals(OpenedFiles.location("other.md"), m.location)
        m.onLink(link("plan.md"), newTab = false)
        assertEquals(OpenedFiles.location("plan.md"), m.location)
        assertEquals(id, m.selectedId)
        m.onLink(link("docs/guide.md"), newTab = false)
        assertEquals("غير موجود في هذه النسخة: docs/guide.md", m.message)
    }

    @Test
    fun theFileHistoryHasAReferenceCountsAndNumbersThatFollowTheSetting() {
        write("docs/guide.md", "# دليل\n\nفقرة معدّلة.\n")
        commit("four")
        val m = added()
        val id = m.selectedId!!
        m.navigate(Location.File(id, "docs/guide.md"))
        m.toggleHistory()
        assertEquals(listOf(commits[3], commits[2], commits[0]), m.history.map { it.commit.id })
        // أعداد سطور الملف: في commit وحده، وتراكمياً حتى المرجع (الحالية ما لم يُختر غيرها)
        assertEquals(1 to 1, m.historyOwnCounts(m.history[0]))
        assertNull(m.historyCumulativeCounts(0))
        assertEquals(2 to 0, m.historyCumulativeCounts(2))
        // مرجع آخر: الأعداد والنقرة إليه
        m.useHistoryReference(m.history[1])
        assertEquals(1, m.historyRefIndex())
        assertEquals(1 to 1, m.historyCumulativeCounts(0))
        assertEquals(2 to 0, m.historyCumulativeCounts(2))
        m.historyTap(m.history[0])
        val d = m.location as Location.Diff
        assertEquals(commits[3] to commits[2], d.rev to d.baseRev)
        // الحالية نفسها لا تكون مرجعاً غير الأصل، وملف آخر يُسقط المرجع
        m.useHistoryReference(m.history[0])
        assertNull(m.historyReference)
        m.useHistoryReference(m.history[1])
        m.navigate(Location.File(id, "README.md"))
        m.loadHistory()
        assertNull(m.historyReference)
        // أرقام الـ commits على الفرع، وهي التي تُخفى بالخيار في السجلّ والملاحظات
        assertEquals(mapOf(commits[0] to 1, commits[1] to 2, commits[2] to 3, commits[3] to 4), runBlocking { m.commitNumbers(id) })
    }

    @Test
    fun theFileFilterAppliesToTheFolderListTheTreeAndSearch() {
        write("src/App.kt", "fun main() {}\n")
        write("docs/img/a.png", "png")
        commit("four")
        val m = added()
        assertEquals(listOf("docs", "src", "README.md"), m.entries.map { it.name })
        m.updateSettings { it.copy(fileFilter = io.github.ehabshweiki.repolens.core.FileFilterMode.MARKDOWN) }
        // مجلد بلا ملف مطابق لا يظهر، ولا ملف غير مطابق
        assertEquals(listOf("docs", "README.md"), m.entries.map { it.name })
        m.goTo("docs")
        assertEquals(listOf("guide.md"), m.entries.map { it.name })
        m.setTreeMode(true)
        m.expandAll()
        assertEquals(listOf("docs", "docs/guide.md", "README.md"), m.tree!!.rows(m.treeOpen).map { it.path })
        m.goTo("")
        m.query = "App"
        runBlocking { m.search() }
        assertTrue(m.pathFound!!.hits.isEmpty())
        m.searchMode = DesktopModel.SearchMode.TEXT
        m.query = "fun main"
        runBlocking { m.search() }
        assertTrue(m.textFound!!.hits.isEmpty())
        // أنواع مختارة: kt وحده
        m.updateSettings { it.copy(fileFilter = io.github.ehabshweiki.repolens.core.FileFilterMode.CUSTOM, customFilter = "kt") }
        assertEquals(listOf("src"), m.entries.map { it.name })
        runBlocking { m.search() }
        assertEquals(listOf("src/App.kt"), m.textFound!!.hits.map { it.path })
        m.setTreeMode(false)
    }

    @Test
    fun aRepositoryIsDeletedOnlyAfterAskingAndAFolderUpdatesItsOwnRepositories() {
        val m = added()
        val id = m.selectedId!!
        val folder = m.createFolder("عمل", moveRepo = id)!!
        val empty = m.createFolder("فارغ")!!
        m.message = null
        runBlocking { m.updateAll(empty) }
        assertNull(m.message)
        runBlocking { m.updateAll(folder) }
        assertEquals("حُدِّث 1. لا جديد.", m.message)
        // السؤال وحده لا يحذف شيئاً
        m.removeFor = id
        assertNotNull(m.state.repo(id))
        m.remove(id)
        assertNull(m.state.repo(id))
    }
}
