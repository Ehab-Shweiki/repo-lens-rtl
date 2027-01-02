package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** طلب العارض الذي يبنيه core لأندرويد وسطح المكتب معاً، من مستودع حقيقي على القرص. */
class ViewerRequestsTest {
    private lateinit var tmp: File
    private lateinit var git: Git
    private lateinit var repo: GitRepo
    private var time = 1_700_000_000L
    private val entry = RepoEntry(id = "r1", name = "docs", url = "https://github.com/o/docs", branch = "main", dirName = "r1", addedAt = 0, remote = RemoteIdentity("github.com", "o", "docs"))
    private val labels = buildJsonObject { put("missing", "غير موجود") }
    private val raw = "https://app.invalid/raw/r1/"
    private lateinit var c1: String
    private lateinit var c2: String

    @Before
    fun setUp() {
        AndroidSafeSystemReader.install()
        tmp = Files.createTempDirectory("viewer-requests").toFile()
        git = Git.init().setDirectory(File(tmp, "w")).setInitialBranch("main").call()
        write("README.md", "# أهلاً\n")
        write("src/App.kt", "fun main() {}\n")
        write("img/a.png", "\u0000\u0001png")
        c1 = commit("one")
        write("README.md", "# أهلاً بك\n")
        c2 = commit("two")
        repo = GitRepo.open(File(tmp, "w/.git"))
    }

    @After
    fun tearDown() {
        repo.close()
        git.close()
        tmp.deleteRecursively()
    }

    private fun write(path: String, text: String) {
        File(tmp, "w/$path").apply { parentFile.mkdirs() }.writeText(text)
    }

    private fun commit(message: String): String {
        git.add().addFilepattern(".").call()
        val who = PersonIdent("T", "t@example.com", java.time.Instant.ofEpochSecond(time++), java.time.ZoneOffset.UTC)
        return git.commit().setMessage(message).setAuthor(who).setCommitter(who).call().name
    }

    private fun build(loc: Location, state: AppState = AppState(repos = listOf(entry)), local: LocalFiles? = null) =
        ViewerRequests.build(state, repo, entry, loc, 40, labels, raw, dark = true, local = local)

    private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.content

    @Test
    fun aFileAtTheBranchTipIsReadFromItsCommitWithThePlatformsLabelsAndOrigin() {
        val spec = build(Location.File("r1", "README.md"))!!
        assertEquals("markdown", spec.json.str("kind"))
        assertEquals(c2, spec.json.str("rev"))
        assertEquals(c2, spec.commit)
        assertEquals(repo.blobId(c2, "README.md"), spec.blob)
        assertEquals(raw, spec.json.str("rawBase"))
        assertEquals(labels, spec.json["labels"])
        assertEquals("dark", spec.json["style"]!!.jsonObject.str("theme"))
        assertEquals("40", spec.json.str("scrollY"))
        assertEquals("o", spec.json["repo"]!!.jsonObject.str("owner"))
        assertEquals("auto", spec.json.str("direction"))
        assertEquals(FileKind.MARKDOWN, spec.kind)
    }

    @Test
    fun theChosenColoursReachTheViewerAsAPaletteAndALinkColour() {
        // ألوان الجهاز بلا لون معروف (سطح المكتب، أندرويد قبل 12): الأزرق
        val device = ViewerRequests.style(ViewSettings(), dark = false)
        assertEquals("blue", device.str("palette"))
        assertEquals("#0B6BCB", device.str("accent"))
        // ألوان الجهاز بلونها (أندرويد 12 وما بعده)
        val dynamic = ViewerRequests.style(ViewSettings(), dark = false, accent = "#123456")
        assertEquals("device", dynamic.str("palette"))
        assertEquals("#123456", dynamic.str("accent"))
        // لوحة مختارة: لونها الأساسي في السمة المعمول بها
        val green = ViewerRequests.style(ViewSettings(colorTheme = ColorTheme.GREEN), dark = true)
        assertEquals("green", green.str("palette"))
        assertEquals("#3FB950", green.str("accent"))
        assertEquals("paper", ViewerRequests.style(ViewSettings(colorTheme = ColorTheme.PAPER), dark = false).str("palette"))
        // كل لوحة لها دورها في Material 3، وخلفيتها خلفية العارض
        assertEquals(ColorTheme.entries.size - 1, DesignTokens.palettes.size)
        assertEquals(0xFFFFFFFF, DesignTokens.palette(ColorTheme.BLUE).light.background)
        assertEquals(0xFF0D1117, DesignTokens.palette(ColorTheme.PURPLE).dark.surface)
        assertEquals(0xFFF4ECD8, DesignTokens.palette(ColorTheme.PAPER).light.background)
        // ما حفظه إصدار قديم بلا هذا الحقل يُقرأ بألوان الجهاز
        val old = java.io.File.createTempFile("state", ".json").apply { writeText("{\"settings\":{\"fontSize\":17}}"); deleteOnExit() }
        assertEquals(ColorTheme.DEVICE, StateStore(old).load().settings.colorTheme)
        assertEquals(17, StateStore(old).load().settings.fontSize)
    }

    @Test
    fun theDisplaySettingsAreSentAsTheViewerReadsThemTheSameForAFileAComparisonAndAPage() {
        val s = ViewSettings(fontSize = 18, wrapCode = true, diffInline = DiffInline.UNDER, strikeRemoved = false)
        val state = AppState(repos = listOf(entry), settings = s)
        val style = ViewerRequests.style(s, dark = true)
        assertEquals("18", style.str("fontSize"))
        assertEquals("under", style.str("diffInline"))
        assertEquals("dark", style.str("theme"))
        assertFalse(style["strike"]!!.jsonPrimitive.boolean)
        // الأصل: بخط الشطب
        assertTrue(ViewerRequests.style(ViewSettings(), dark = false)["strike"]!!.jsonPrimitive.boolean)
        assertEquals(style, build(Location.File("r1", "README.md"), state)!!.json["style"])
        assertEquals(style, build(Location.Diff("r1", "README.md", c2, baseRev = c1), state)!!.json["style"])
        val page = ViewerRequests.document(state, repo, entry, "#1", "نص", "v1", 0, labels, raw, dark = true)!!
        assertEquals(style, page.json["style"])
    }

    @Test
    fun aComparisonAlwaysMarksTheChangedWordsThereIsNoLongerAChoice() {
        // P4.37: أُزيل خيار «أشرطة الهامش فقط»، فالمقارنة تُبرز الكلمات دائماً، والإعداد المحفوظ القديم يُتجاهل
        assertEquals("word", build(Location.Diff("r1", "README.md", c2, baseRev = c1))!!.json.str("granularity"))
        assertEquals("word", build(Location.File("r1", "README.md"))!!.json.str("granularity"))
        val saved = File(tmp, "state.json").apply { writeText("""{"settings":{"granularity":"block","fontSize":19}}""") }
        assertEquals(19, StateStore(saved).load().settings.fontSize)
    }

    @Test
    fun theKindFollowsTheFileAndTheSourceOfMarkdownIsCode() {
        assertEquals("code", build(Location.File("r1", "src/App.kt"))!!.json.str("kind"))
        assertEquals("image", build(Location.File("r1", "img/a.png"))!!.json.str("kind"))
        assertEquals("code", build(Location.File("r1", "README.md", asSource = true))!!.json.str("kind"))
    }

    @Test
    fun aPlaceInTheFileAndASearchCarriedFromAResultAreSent() {
        val json = build(Location.File("r1", "README.md", c1, anchor = "x", line = 3, lineEnd = 5, find = "أهلاً"))!!.json
        assertEquals(c1, json.str("rev"))
        assertEquals("x", json.str("anchor"))
        assertEquals("3", json.str("line"))
        assertEquals("5", json.str("lineEnd"))
        val find = json["find"]!!.jsonObject
        assertEquals("أهلاً", find.str("query"))
        assertFalse(find["regex"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun theDirectionAndTableWidthsChosenForTheFileAreSent() {
        var state = AppState(repos = listOf(entry), directions = mapOf(AppState.fileKey("r1", "README.md") to TextDirection.RTL))
        state = TableWidths.set(state, "r1", "README.md", "v0", listOf(12f, null), 1)
        val json = build(Location.File("r1", "README.md"), state)!!.json
        assertEquals("rtl", json.str("direction"))
        val row = json["tableWidths"]!!.jsonObject["v0"]!!.jsonArray
        assertEquals(JsonPrimitive(12.0), row[0])
        assertEquals("null", row[1].toString())
    }

    @Test
    fun aComparisonCarriesBothVersionsResolvedAndItsKind() {
        val json = build(Location.Diff("r1", "README.md", null, baseRev = "main~1", baseLabel = "x"))!!.json
        assertEquals("mdDiff", json.str("kind"))
        assertEquals(c2, json.str("rev"))
        assertEquals(c1, json.str("baseRev"))
        assertEquals("README.md", json.str("basePath"))
        assertEquals("codeDiff", build(Location.Diff("r1", "README.md", null, baseRev = c1, asText = true))!!.json.str("kind"))
        val added = build(Location.Diff("r1", "README.md", c1, baseRev = null))!!
        assertNull(added.json["baseRev"])
        assertNull(added.blob)
    }

    @Test
    fun aLocalFileIsReadByTheLocalRefAndIsNullWhenItIsGone() {
        val local = LocalFiles(File(tmp, "local").apply { mkdirs() })
        File(local.root, "notes.md").writeText("# ملاحظة\n")
        val spec = build(Location.File("r1", "notes.md", local = true), local = local)!!
        assertEquals(LocalFiles.REV, spec.json.str("rev"))
        assertEquals(LocalFiles.REV, spec.commit)
        assertNull(spec.blob)
        assertNull(build(Location.File("r1", "gone.md", local = true), local = local))
        assertNull(build(Location.File("r1", "notes.md", local = true)))
    }

    @Test
    fun aVersionOfALocalFileIsReadByItsOwnRefAndComparedWithTheCurrent() {
        val local = LocalFiles(File(tmp, "local").apply { mkdirs() })
        local.add("notes.md", "# أولى\n".byteInputStream())
        local.addVersion("notes.md", "# ثانية\n".byteInputStream())
        val v1 = build(Location.File("r1", "notes.md", LocalFiles.versionRev(1), local = true), local = local)!!
        assertEquals("~local@1", v1.json.str("rev"))
        assertEquals("~local@1", v1.commit)
        assertNull(build(Location.File("r1", "notes.md", LocalFiles.versionRev(5), local = true), local = local))
        val d = build(Location.Diff("r1", "notes.md", LocalFiles.REV, baseRev = LocalFiles.versionRev(1), files = true), local = local)!!
        assertEquals(LocalFiles.REV, d.json.str("rev"))
        assertEquals("~local@1", d.json.str("baseRev"))
        assertEquals("mdDiff", d.json.str("kind"))
        // نسخة لم تعد موجودة: لا أصل
        val gone = build(Location.Diff("r1", "notes.md", LocalFiles.REV, baseRev = LocalFiles.versionRev(9), files = true), local = local)!!
        assertNull(gone.json["baseRev"])
    }

    @Test
    fun anUnknownVersionOrAPlaceThatIsNotAFileGivesNoRequest() {
        assertNull(build(Location.File("r1", "README.md", "nope")))
        assertNull(build(Location.Home))
        assertNull(build(Location.History("r1", "README.md")))
    }

    @Test
    fun theKeyChangesWithTheViewSettingsButNotWithSearchOptions() {
        val base = AppState(repos = listOf(entry))
        val k = build(Location.File("r1", "README.md"), base)!!.key
        val searched = base.copy(settings = base.settings.copy(searchOptions = SearchOptions(regex = true)))
        assertEquals(k, build(Location.File("r1", "README.md"), searched)!!.key)
        val bigger = base.copy(settings = base.settings.copy(fontSize = 20))
        assertNotEquals(k, build(Location.File("r1", "README.md"), bigger)!!.key)
        // المحذوف بلونه وحده (P4.32): يُعاد العرض به
        val plain = base.copy(settings = base.settings.copy(strikeRemoved = false))
        assertNotEquals(k, build(Location.File("r1", "README.md"), plain)!!.key)
        assertTrue(k.contains(c2))
        assertNotNull(ViewerRequests.LABEL_KEYS.firstOrNull { it == "missing" })
    }

    private val exportLabels = ExportLabels(
        local = "محلي",
        newSide = { "الجديد: $it" },
        baseSide = { "الأصل: $it" },
        noBase = "لا شيء",
        footer = "صُدّرت من التطبيق",
        added = "مضاف",
        removed = "محذوف",
        modified = "معدَّل",
        commitDate = { "يوم $it" },
    )

    private fun JsonObject.lines() = this["head"]!!.jsonObject["lines"]!!.jsonArray.map { it.jsonPrimitive.content }

    @Test
    fun anExportWithTheDetailsNamesTheRepositoryAndEachSideOfAComparison() {
        val loc = Location.Diff("r1", "README.md", null, baseRev = c1)
        val req = PageExport.request(repo, entry, loc, PageExport.title(loc), rtl = true, details = true, layout = "split", lang = "ar", labels = exportLabels)
        // رأس الفرع باسمه ثم commit رأسه؛ والأصل commit بعينه فلا اسم فرع له
        assertEquals(
            listOf(
                "github.com/o/docs",
                "الجديد: README.md · main · ${c2.take(7)} · two · يوم 1700000001",
                "الأصل: README.md · ${c1.take(7)} · one · يوم 1700000000",
            ),
            req.lines(),
        )
        val head = req["head"]!!.jsonObject
        assertEquals("README.md", head.str("title"))
        assertEquals("rtl", head.str("dir"))
        assertEquals("ar", head.str("lang"))
        assertEquals("صُدّرت من التطبيق", head.str("footer"))
        assertEquals("معدَّل", req["statLabels"]!!.jsonObject.str("modified"))
        assertEquals("split", req.str("layout"))
        assertTrue(req["details"]!!.jsonPrimitive.boolean)

        // ملف مضاف: لا أصل له؛ وملف محلي بشارته بلا commit
        val added = PageExport.request(repo, entry, Location.Diff("r1", "README.md", null, baseRev = null), "x", true, true, null, "ar", exportLabels)
        assertEquals("الأصل: لا شيء", added.lines().last())
        val local = PageExport.request(repo, entry, Location.File("r1", "n.md", local = true), "n.md", true, true, null, "ar", exportLabels)
        assertEquals(listOf("github.com/o/docs", "n.md · محلي"), local.lines())
    }

    @Test
    fun anExportWithoutTheDetailsNamesNoRepositoryBranchOrCommit() {
        val loc = Location.Diff("r1", "docs/a.md", c2, baseRev = "main", basePath = "b.md", files = true)
        val req = PageExport.request(repo, entry, loc, PageExport.title(loc), rtl = false, details = false, layout = null, lang = "en", labels = exportLabels)
        assertEquals(emptyList<String>(), req.lines())
        assertEquals("a.md ⇄ b.md", req["head"]!!.jsonObject.str("title"))
        assertEquals("ltr", req["head"]!!.jsonObject.str("dir"))
        assertNull(req["layout"])
        assertFalse(req.toString().contains("docs") && req.toString().contains("github.com"))
        assertEquals("README.md", PageExport.title(Location.File("r1", "x/README.md")))
    }
}
