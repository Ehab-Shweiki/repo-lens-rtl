package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ModelTest {
    private val a = Location.File("r", "a.md")
    private val b = Location.File("r", "b.md")
    private val c = Location.Dir("r", "docs")

    @Test
    fun tabHistoryBehavesLikeBrowser() {
        var t = Tab.new("t1", Location.Home).push(a).push(b)
        assertEquals(b, t.location)
        assertTrue(t.canGoBack)
        t = t.withScroll(420)
        t = t.back()!!
        assertEquals(a, t.location)
        assertTrue(t.canGoForward)
        t = t.forward()!!
        assertEquals(420, t.current.scrollY)
        t = t.back()!!.push(c)
        assertEquals(listOf(Location.Home, a, c), t.entries.map { it.location })
        assertFalse(t.canGoForward)
        assertEquals(t, t.push(c)) // نفس الموضع لا يُكرَّر
        assertNull(Tab.new("x", a).back())
    }

    @Test
    fun workspaceTabs() {
        var w = Workspace().open(Tab.new("1", a))
        w = w.open(Tab.new("2", b))
        assertEquals("2", w.activeTab!!.id)
        w = w.open(Tab.new("3", c), activate = false)
        assertEquals(listOf("1", "2", "3"), w.tabs.map { it.id })
        assertEquals("2", w.activeTab!!.id)
        w = w.close("2")
        assertEquals("3", w.activeTab!!.id)
        w = w.select("1").close("3")
        assertEquals("1", w.activeTab!!.id)
        w = w.close("1")
        assertNull(w.activeTab)
    }

    @Test
    fun remoteIdentity() {
        assertEquals(RemoteIdentity("github.com", "owner", "repo"), RemoteIdentity.parse("https://github.com/owner/repo.git"))
        assertEquals(RemoteIdentity("github.com", "owner", "repo"), RemoteIdentity.parse("git@github.com:owner/repo.git"))
        assertEquals(RemoteIdentity("gitlab.com", "group/sub", "proj"), RemoteIdentity.parse("https://gitlab.com/group/sub/proj"))
        assertTrue(RemoteIdentity.parse("https://github.com/o/r")!!.isGitHub)
    }

    @Test
    fun stateRoundTrip() {
        val dir = Files.createTempDirectory("state").toFile()
        try {
            val store = StateStore(File(dir, "state.json"))
            val state = AppState(
                repos = listOf(RepoEntry("r", "repo", "https://github.com/o/r", "main", "r", addedAt = 1, remote = RemoteIdentity.parse("https://github.com/o/r"))),
                workspace = Workspace().open(Tab.new("t", Location.Home).push(a).push(Location.Diff("r", "a.md", baseRev = "abc"))),
                readMarks = mapOf(AppState.fileKey("r", "a.md") to ReadMark("c", "b", 5)),
                directions = mapOf(AppState.fileKey("r", "a.md") to TextDirection.RTL),
            )
            store.save(state)
            assertEquals(state, store.load())
            File(dir, "state.json").writeText("{broken")
            assertEquals(AppState(), store.load())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun fileKinds() {
        assertEquals(FileKind.MARKDOWN, FileKinds.kind("docs/A.MD") { true })
        assertEquals(FileKind.IMAGE, FileKinds.kind("x.svg") { false })
        assertEquals(FileKind.BINARY, FileKinds.kind("x.bin") { true })
        assertEquals(FileKind.CODE, FileKinds.kind("Makefile") { false })
        assertEquals("image/svg+xml", FileKinds.mimeType("a/b.svg"))
    }

    @Test
    fun repositoryUrlsAreNormalized() {
        assertEquals("https://github.com/owner/name", normalizeRepoUrl(" github.com/owner/name/ "))
        assertEquals("https://github.com/owner/name", normalizeRepoUrl("https://github.com/owner/name.git"))
        assertEquals("https://github.com/owner/name", normalizeRepoUrl("https://github.com/owner/name/tree/main/docs"))
        assertEquals("https://github.com/owner/name", normalizeRepoUrl("https://github.com/owner/name/blob/main/README.md#L3"))
        // صيغة SSH من GitHub تصير https ليعمل رمز الوصول
        assertEquals("https://github.com/owner/name", normalizeRepoUrl("git@github.com:owner/name.git"))
        assertEquals("https://github.com/owner/name", normalizeRepoUrl("ssh://git@github.com/owner/name"))
        // خوادم أخرى تبقى كما هي
        assertEquals("git@gitlab.com:group/sub/name.git", normalizeRepoUrl("git@gitlab.com:group/sub/name.git"))
        assertEquals("https://gitlab.com/group/sub/name", normalizeRepoUrl("gitlab.com/group/sub/name"))
        assertEquals("git://10.0.2.2/sample.git", normalizeRepoUrl("git://10.0.2.2/sample.git"))
        assertEquals("http://10.0.2.2:8099/team/handbook.git", normalizeRepoUrl("http://10.0.2.2:8099/team/handbook.git"))
    }

    @Test
    fun fileFiltersByKindExtensionAndPattern() {
        fun m(mode: FileFilterMode, custom: String, path: String) = FileFilters.matches(mode, custom, path)
        assertTrue(m(FileFilterMode.ALL, "", "src/App.kt"))
        assertTrue(m(FileFilterMode.MARKDOWN, "", "docs/دليل.MD"))
        assertTrue(m(FileFilterMode.MARKDOWN, "", "a.markdown"))
        assertFalse(m(FileFilterMode.MARKDOWN, "", "src/App.kt"))
        assertTrue(m(FileFilterMode.CUSTOM, "md, txt", "notes/a.txt"))
        assertTrue(m(FileFilterMode.CUSTOM, ".json", "package.json"))
        assertFalse(m(FileFilterMode.CUSTOM, "md", "a.mdx.bak"))
        assertTrue(m(FileFilterMode.CUSTOM, "README*", "docs/readme.rst"))
        assertTrue(m(FileFilterMode.CUSTOM, "Makefile", "build/Makefile"))
        assertTrue("an empty custom filter shows everything", m(FileFilterMode.CUSTOM, "  ", "a.bin"))
    }

    /** المجلد يظهر في القائمة المصفّاة إن كان فيه أو تحته ملف مطابق (P5.12). */
    @Test
    fun aFolderShowsUnderAFilterOnlyWithAMatchInside() {
        val files = listOf("README.md", "docs/ar/guide.md", "docs/img/a.png", "src/App.kt")
        assertNull(FileFilters.foldersWithMatches(FileFilterMode.ALL, "", files))
        assertEquals(setOf("docs", "docs/ar"), FileFilters.foldersWithMatches(FileFilterMode.MARKDOWN, "", files))
        assertEquals(setOf("docs", "docs/img", "src"), FileFilters.foldersWithMatches(FileFilterMode.CUSTOM, "png, kt", files))
    }

    @Test
    fun changedFilesAsATreeWithTotalsAndCollapsing() {
        fun f(p: String, a: Int?, r: Int?) = FileChange(ChangeKind.MODIFIED, p, p, a, r)
        val changes = listOf(f("docs/ar/a.md", 3, 1), f("docs/b.md", 2, 0), f("README.md", 1, 1), f("docs/ar/img.png", null, null))
        val rows = changeRows(changes, emptySet())
        assertEquals(
            listOf("docs", "docs/ar", "docs/ar/a.md", "docs/ar/img.png", "docs/b.md", "README.md"),
            rows.map { if (it is ChangeRow.Folder) it.path else (it as ChangeRow.Leaf).change.path },
        )
        val docs = rows[0] as ChangeRow.Folder
        assertEquals(Triple(3, 5, 1), Triple(docs.files, docs.added, docs.removed))
        assertEquals(listOf(0, 1, 2, 2, 1, 0), rows.map { it.depth })
        // طيّ مجلد يخفي ما تحته ويُبقيه هو
        val collapsed = changeRows(changes, setOf("docs/ar"))
        assertEquals(listOf("docs", "docs/ar", "docs/b.md", "README.md"), collapsed.map { if (it is ChangeRow.Folder) it.path else (it as ChangeRow.Leaf).change.path })
        assertTrue((collapsed[1] as ChangeRow.Folder).collapsed)
        // ملفات ثنائية وحدها: لا أعداد على المجلد
        assertNull((changeRows(listOf(f("x/y.png", null, null)), emptySet())[0] as ChangeRow.Folder).added)
    }

    @Test
    fun theComparisonLayoutIsNamedAsTheViewerKnowsIt() {
        assertEquals(listOf("auto", "inline", "split"), DiffLayout.entries.map { it.viewerValue })
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        val s = AppState(settings = ViewSettings(diffLayout = DiffLayout.SIDE_BY_SIDE))
        assertEquals(DiffLayout.SIDE_BY_SIDE, json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), s)).settings.diffLayout)
        // الموحّدة: في السطر أو تحته (P4.29)؛ ما حُفظ قبلها في السطر
        assertEquals(listOf("line", "under"), DiffInline.entries.map { it.viewerValue })
        assertEquals(listOf("inline", "under"), DiffInline.entries.map { it.exportValue })
        val under = AppState(settings = ViewSettings(diffInline = DiffInline.UNDER))
        assertEquals(DiffInline.UNDER, json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), under)).settings.diffInline)
        assertEquals(DiffInline.IN_LINE, json.decodeFromString(AppState.serializer(), "{}").settings.diffInline)
        // خط الشطب على المحذوف (P4.32): ما حُفظ قبله بالخط
        assertTrue(json.decodeFromString(AppState.serializer(), "{}").settings.strikeRemoved)
        val plain = AppState(settings = ViewSettings(strikeRemoved = false))
        assertFalse(json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), plain)).settings.strikeRemoved)
    }

    @Test
    fun theViewerButtonsStartAtTheBottomLeftAndKeepWhereTheyWereMoved() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        // ما حُفظ قبل P4.35: أسفل اليسار
        assertEquals(ButtonsSpot(0f, 1f), json.decodeFromString(AppState.serializer(), "{}").viewerButtons)
        val moved = AppState(viewerButtons = ButtonsSpot(0.75f, 0.4f))
        assertEquals(ButtonsSpot(0.75f, 0.4f), json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), moved)).viewerButtons)
        // سحب يتجاوز الحافة يقف عندها
        assertEquals(ButtonsSpot(1f, 0f), ButtonsSpot(1.3f, -0.2f).clamped())
    }

    @Test
    fun aSearchIsKeptInTheTabsHistoryAndAnOldTabLoadsWithout() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        // المجلد يحفظ البحث الذي فُتحت منه النتيجة، والملف يحمل نصه ليُبحث عنه داخله
        val dir = Location.Dir("r", "docs", search = "الكتاب", searchInText = true)
        val file = Location.File("r", "docs/a.md", line = 12, lineEnd = 12, find = "الكتاب")
        val tab = Tab.new("t", dir).push(file)
        val back = json.decodeFromString(Tab.serializer(), json.encodeToString(Tab.serializer(), tab))
        assertEquals(tab, back)
        assertEquals(dir, back.back()?.location)
        val old = json.decodeFromString(Location.serializer(), """{"type":"file","repoId":"r","path":"a.md"}""") as Location.File
        assertEquals(null, old.find)
    }

    @Test
    fun goingBackReturnsToWhereTheListAndThePageWere() {
        val dir = Location.Dir("r", "docs")
        val file = Location.File("r", "docs/a.md")
        // في المجلد: القائمة عند عنصرها الأربعين، ثم يُفتح ملف ويُمرَّر فيه
        var tab = Tab.new("t", dir).withList(40, 12).push(file).withScroll(900)
        assertEquals(0, tab.current.listIndex)
        tab = tab.back()!!
        assertEquals(40, tab.current.listIndex)
        assertEquals(12, tab.current.listOffset)
        assertEquals(900, tab.forward()!!.current.scrollY)
        // لا يتغيّر التبويب إن لم يتغيّر الموضع
        assertTrue(tab.withList(40, 12) === tab)
        // سجلّ محفوظ قبل P4.27 يُقرأ، وقوائمه من أولها
        val json = Json { ignoreUnknownKeys = true; classDiscriminator = "type" }
        val old = json.decodeFromString(HistoryEntry.serializer(), """{"location":{"type":"dir","repoId":"r","path":"docs"},"scrollY":5}""")
        assertEquals(0 to 0, old.listIndex to old.listOffset)
        assertEquals(5, old.scrollY)
    }
}
