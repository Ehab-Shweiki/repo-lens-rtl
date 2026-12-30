package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.revwalk.RevWalk
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.UUID

/**
 * لمن لا يكتب في المستودع (P4.56): طلب سحب من فرع في نسخته المتفرعة (fork)، موجودةً أو تُنشأ الآن، ولا يُطلب له
 * غير ما يلزم؛ وما لم يسمح به GitHub يبقى طريقه إلى صفحته. وإرسال الملفات المحلية إلى gist خارج المستودع، واحد
 * لكل مستودع يحدّثه كل إرسال. أمام الخادم الوهمي وهو يكتب في مستودعات git حقيقية.
 */
class ForkAndGistUploadTest {
    private lateinit var tmp: File
    private lateinit var fake: FakeGitHub
    private lateinit var work: File
    private lateinit var git: Git

    // رمز وهمي يُبنى عند التشغيل: لا رمز في المستودع أبداً
    private val token = "ghp_" + UUID.randomUUID().toString().replace("-", "")
    private val remote = RemoteIdentity("github.com", "team", "handbook")
    private val pauses = mutableListOf<Long>()

    // 2026-12-29 10:20:30 UTC
    private val at = 1_798_539_630_000L

    private fun commit(name: String, text: String): String {
        File(work, name).apply { parentFile.mkdirs() }.writeText(text)
        git.add().addFilepattern(".").call()
        return git.commit().setMessage("change $name").call().name
    }

    private fun head(): String = git.repository.resolve("refs/heads/main").name

    @Before
    fun setUp() {
        AndroidSafeSystemReader.install()
        UrlConnectionTransport.fallback = TestJdkTransport()
        tmp = Files.createTempDirectory("fork-test").toFile()
        work = File(tmp, "team/handbook.git")
        git = Git.init().setDirectory(work).setInitialBranch("main").call()
        commit("README.md", "# Handbook\n")
        commit("docs/guide.md", "Guide\n")
        fake = FakeGitHub(tmp)
        fake.users[token] = FakeGitHub.User("octo")
        // يقرأ المستودع ولا يكتب فيه
        fake.readOnly[token] = setOf("team/handbook")
    }

    @After
    fun tearDown() {
        UrlConnectionTransport.fallback = null
        fake.close()
        git.close()
        tmp.deleteRecursively()
    }

    private fun api() = GitHubApi(token, fake.endpoints())

    private fun upload() = RepoUpload(api(), now = { at }, pause = { pauses += it })

    private fun clone(repo: String, name: String) = GitRepo.clone(fake.repoUrl(repo), File(tmp, name))

    private fun parents(repo: GitRepo, sha: String): List<String> = RevWalk(repo.repository).use { rw -> rw.parseCommit(repo.repository.resolve(sha)).parents.map { it.name } }

    private fun refused(block: () -> Unit): UploadException =
        runCatching(block).exceptionOrNull() as? UploadException ?: fail("not refused") as Nothing

    private val file = UploadFile("docs/a.md", "A\n".toByteArray())

    @Test
    fun aReaderOpensAPullRequestFromAForkCreatedForTheAccount() {
        val before = head()
        val options = upload().options(remote, "main")
        assertEquals(UploadOptions(canPush = false, branchProtected = false, login = "octo", fork = null), options)
        assertFalse(options.pullRequest)
        assertFalse(options.commit)
        assertTrue(options.forkPullRequest)
        assertEquals(UploadMode.FORK_PULL_REQUEST, options.suggested)

        val result = upload().send(remote, "main", listOf(file, UploadFile("ملاحظة.md", "نص\n".toByteArray())), UploadMode.FORK_PULL_REQUEST, "Add 2 files")
        val fork = RemoteIdentity("github.com", "octo", "handbook")
        assertEquals(fork, result.fork)
        assertTrue(result.forkCreated)
        assertEquals("repolens/a-20261229-102030", result.branch)
        assertEquals(1, result.pull?.number)
        assertNull(result.compareUrl)
        // طلب السحب في المستودع نفسه، من فرع النسخة، ولأصحابه أن يعدّلوه
        val pull = fake.pulls.single()
        assertEquals("team/handbook", pull.repo)
        assertEquals(Triple("octo/handbook", result.branch, "main"), Triple(pull.headRepo, pull.head, pull.base))
        val sent = fake.created.last { it.kind == "pull" }
        assertEquals("octo:${result.branch}", sent.string("head"))
        assertEquals("true", sent.string("maintainer_can_modify"))
        // لا شيء كُتب في المستودع نفسه
        assertEquals(before, head())
        assertNull(git.repository.resolve("refs/heads/${result.branch}"))
        assertTrue(fake.created.filter { it.kind == "blob" || it.kind == "commit" }.all { it.repo == "octo/handbook" })

        clone("octo/handbook", "fork").use { repo ->
            assertEquals(result.commit, repo.resolveCommit(result.branch)!!.name)
            assertEquals(listOf(before), parents(repo, result.commit))
            assertEquals("A\n", repo.readFile(result.branch, "docs/a.md")!!.toString(Charsets.UTF_8))
            assertEquals("نص\n", repo.readFile(result.branch, "ملاحظة.md")!!.toString(Charsets.UTF_8))
            assertEquals("Guide\n", repo.readFile(result.branch, "docs/guide.md")!!.toString(Charsets.UTF_8))
        }
        // بعدها تُعرف النسخة من أول سؤال
        assertEquals(fork, upload().options(remote, "main").fork)
        assertTrue(pauses.isEmpty())
    }

    @Test
    fun anExistingForkUnderAnotherNameIsUsedAndTheCommitSitsOnTheLatestBranch() {
        // في الحساب مستودع آخر بالاسم نفسه، فسمّى GitHub النسخة handbook-1
        Git.init().setDirectory(File(tmp, "octo/handbook.git")).setInitialBranch("main").call().use { own ->
            File(own.repository.workTree, "x.md").writeText("x")
            own.add().addFilepattern(".").call()
            own.commit().setMessage("own").call()
        }
        val made = api().createFork(remote)
        assertEquals(RemoteIdentity("github.com", "octo", "handbook-1"), made.repo)
        assertEquals(made.repo, api().forkOf(remote, "octo")?.repo)
        assertNull(api().forkOf(remote, "someone"))

        // تقدّم المستودع بعد النسخ: النسخة قديمة، والـ commit فوق رأسه الجديد
        val latest = commit("docs/guide.md", "Guide 2\n")
        fake.requests.clear()
        val result = upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md")
        assertEquals(made.repo, result.fork)
        assertFalse(result.forkCreated)
        assertTrue(fake.requests.none { it.method == "POST" && it.path.endsWith("/forks") })
        assertEquals("octo/handbook-1", fake.pulls.single().headRepo)
        clone("octo/handbook-1", "fork").use { repo ->
            assertEquals(listOf(latest), parents(repo, result.commit))
            assertEquals("Guide 2\n", repo.readFile(result.branch, "docs/guide.md")!!.toString(Charsets.UTF_8))
        }
    }

    @Test
    fun aNewForkIsWaitedForAboutAMinuteAndThenExplained() {
        fake.forkReadyAfter = 3
        val result = upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md")
        assertNotNull(result.pull)
        assertEquals(listOf(1_000L, 2_000L, 3_000L), pauses)

        // نسخة لا تجهز: يُشرح بعد نحو دقيقة، ولا شيء يُرسل
        val other = File(tmp, "team/other.git")
        Git.init().setDirectory(other).setInitialBranch("main").call().use { g ->
            File(other, "README.md").writeText("Other\n")
            g.add().addFilepattern(".").call()
            g.commit().setMessage("first").call()
        }
        fake.readOnly[token] = setOf("team/handbook", "team/other")
        fake.forkReadyAfter = 100
        pauses.clear()
        val late = refused { upload().send(RemoteIdentity("github.com", "team", "other"), "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md") }
        assertEquals(UploadProblem.FORK_NOT_READY, late.problem)
        assertEquals(59_000L, pauses.sum())
        assertEquals(1, fake.pulls.size)
    }

    @Test
    fun whenGitHubWillNotForkItsForkPageIsOffered() {
        fake.forkRefused += token
        val e = refused { upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md") }
        assertEquals(UploadProblem.FORK_REFUSED, e.problem)
        assertEquals("https://github.com/team/handbook/fork", e.url)
        assertEquals("administration=write; contents=read", (e.cause as? GitHubException)?.requiredPermission)
        assertTrue(fake.forks.isEmpty())
        assertTrue(fake.created.none { it.kind == "blob" })

        // بعد أن تُنشأ النسخة من صفحة GitHub يكفي إعادة الإرسال
        fake.forkRefused.clear()
        api().createFork(remote)
        fake.forkRefused += token
        assertNotNull(upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md").pull)
    }

    @Test
    fun aForkTheSignInMayNotWriteIsExplainedBeforeAnythingIsSent() {
        api().createFork(remote)
        // تطبيق GitHub لم يُثبَّت على النسخة: يقرؤها ولا يكتب فيها
        fake.readOnly[token] = setOf("team/handbook", "octo/handbook")
        val e = refused { upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md") }
        assertEquals(UploadProblem.FORK_NOT_WRITABLE, e.problem)
        assertTrue(e.url, e.url!!.endsWith("/octo/handbook"))
        assertTrue(fake.created.none { it.kind == "blob" })

        // يكتب فيها ولا يملك صلاحية Contents للكتابة: GitHub يسمّيها
        fake.readOnly[token] = setOf("team/handbook")
        fake.missing[token] = setOf("contents_write")
        val forbidden = refused { upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md") }
        assertEquals(UploadProblem.FORK_NOT_WRITABLE, forbidden.problem)
        assertEquals("contents=write", (forbidden.cause as? GitHubException)?.requiredPermission)
        assertTrue(fake.pulls.isEmpty())
    }

    @Test
    fun whenThePullRequestIsRefusedTheBranchStaysInTheForkWithAComparisonPage() {
        // تطبيق GitHub غير مثبّت على المستودع: لا يفتح فيه طلب سحب
        fake.missing[token] = setOf("pull_requests")
        val result = upload().send(remote, "main", listOf(file), UploadMode.FORK_PULL_REQUEST, "Add a.md")
        assertNull(result.pull)
        assertEquals("pull_requests=write", result.pullRefused?.requiredPermission)
        assertEquals("https://github.com/team/handbook/compare/main...octo:repolens/a-20261229-102030?expand=1", result.compareUrl)
        assertTrue(fake.pulls.isEmpty())
        clone("octo/handbook", "fork").use { repo -> assertEquals(result.commit, repo.resolveCommit(result.branch)!!.name) }

        // نسخة باسم آخر: يُذكر اسمها في المقارنة
        val renamed = RemoteIdentity("github.com", "octo", "handbook-docs")
        assertEquals(
            "https://github.com/team/handbook/compare/release/1.0...octo:handbook-docs:repolens/a%20b?expand=1",
            UploadNames.compare(remote, "release/1.0", renamed, "repolens/a b"),
        )
    }

    @Test
    fun theSameFilesInTheForkChangeNothing() {
        val e = refused { upload().send(remote, "main", listOf(UploadFile("README.md", "# Handbook\n".toByteArray())), UploadMode.FORK_PULL_REQUEST, "Update README.md") }
        assertEquals(UploadProblem.NOTHING_CHANGED, e.problem)
        assertTrue(fake.pulls.isEmpty())
    }

    // ───────── gist ─────────

    private fun gists() = GistUpload(api(), now = { at })

    @Test
    fun localFilesGoToOneSecretGistThatLaterSendsUpdate() {
        val first = gists().send("r1", null, "Local files of team/handbook (RepoLens RTL)", listOf(file, UploadFile("README.md", "# Mine\n".toByteArray())))
        assertTrue(first.created)
        assertFalse(first.replaced)
        val g = fake.gists[first.target.gistId]!!
        assertEquals("octo", g.owner)
        assertFalse(g.public)
        assertEquals(mapOf("docs∕a.md" to "A\n", "README.md" to "# Mine\n"), g.files.toMap())
        assertEquals(GistTarget("r1", g.id, "octo", first.target.url, false, "Local files of team/handbook (RepoLens RTL)", listOf("README.md", "docs/a.md"), at), first.target)
        assertTrue(first.target.url.endsWith("/gist/${g.id}"))

        // الإرسال التالي يحدّث الـ gist نفسه: ما أُرسل يتغيّر أو يُضاف، والباقي كما هو
        val second = gists().send("r1", first.target, "Handbook files", listOf(UploadFile("docs/a.md", "A2\n".toByteArray()), UploadFile("docs/b.md", "B\n".toByteArray())))
        assertFalse(second.created)
        assertEquals(g.id, second.target.gistId)
        assertEquals(mapOf("docs∕a.md" to "A2\n", "docs∕b.md" to "B\n", "README.md" to "# Mine\n"), g.files.toMap())
        assertEquals("Handbook files", g.description)
        assertEquals(listOf("README.md", "docs/a.md", "docs/b.md"), second.target.paths)
        assertEquals(listOf("docs/a.md", "docs/b.md"), second.sent)
        assertEquals(1, fake.gists.size)

        // العام يُختار عند الإنشاء وحده
        val open = gists().send("r2", null, "x", listOf(file), public = true)
        assertTrue(open.target.public)
        assertTrue(fake.gists[open.target.gistId]!!.public)
    }

    @Test
    fun aGistGoneOrOfAnotherAccountIsReplacedByANewOne() {
        val first = gists().send("r1", null, "d", listOf(file)).target
        fake.gists.remove(first.gistId)
        val again = gists().send("r1", first, "d", listOf(file))
        assertTrue(again.created)
        assertTrue(again.replaced)
        assertNotEquals(first.gistId, again.target.gistId)
        // ما أُرسل إلى القديم ذهب معه
        assertEquals(listOf("docs/a.md"), again.target.paths)

        // gist حساب آخر لا يعدّله هذا الحساب
        val ana = "ghp_" + UUID.randomUUID().toString().replace("-", "")
        fake.users[ana] = FakeGitHub.User("ana")
        val hers = GistUpload(GitHubApi(ana, fake.endpoints())).send("r1", null, "d", listOf(file)).target
        val mine = gists().send("r1", hers, "d", listOf(UploadFile("docs/a.md", "Mine\n".toByteArray())))
        assertTrue(mine.replaced)
        assertEquals("octo", mine.target.owner)
        assertEquals("A\n", fake.gists[hers.gistId]!!.files["docs∕a.md"])
    }

    @Test
    fun onlyTextGoesToAGistAndNothingIsSentOtherwise() {
        val bad = listOf(
            UploadFile("img/logo.png", byteArrayOf(0x89.toByte(), 0x50, 0, 1)),
            UploadFile("empty.md", ByteArray(0)),
            UploadFile("blank.md", " \n\t\n".toByteArray()),
            UploadFile("latin1.txt", byteArrayOf(0x63, 0x61, 0x66, 0xe9.toByte())),
            UploadFile("big.md", ByteArray(GistNames.MAX_BYTES + 1) { 'a'.code.toByte() }),
        )
        assertEquals(
            listOf(GistUnfit.BINARY, GistUnfit.EMPTY, GistUnfit.EMPTY, GistUnfit.NOT_UTF8, GistUnfit.TOO_LARGE),
            bad.map { GistNames.unfit(it.bytes) },
        )
        val e = refused { gists().send("r1", null, "d", listOf(file) + bad) }
        assertEquals(UploadProblem.NOT_TEXT, e.problem)
        assertEquals(bad.map { it.path }, e.paths)
        assertTrue(fake.gists.isEmpty())
        assertEquals(UploadProblem.BAD_FILES, refused { gists().send("r1", null, "d", emptyList()) }.problem)
        assertEquals(UploadProblem.BAD_FILES, refused { gists().send("r1", null, "d", listOf(UploadFile("../x.md", "x".toByteArray()))) }.problem)

        // في الملفات المحلية: يُعرف قبل الإرسال
        val local = LocalFiles(File(tmp, "local/r1"))
        local.add("docs/a.md", "A\n".byteInputStream())
        local.add("img/logo.png", byteArrayOf(0x89.toByte(), 0x50, 0, 1).inputStream())
        local.add("big.md", ByteArray(GistNames.MAX_BYTES + 1) { 'a'.code.toByte() }.inputStream())
        local.add("blank.md", "\n".byteInputStream())
        assertEquals(
            mapOf("img/logo.png" to GistUnfit.BINARY, "big.md" to GistUnfit.TOO_LARGE, "blank.md" to GistUnfit.EMPTY),
            GistNames.unfitLocal(local, listOf("docs/a.md", "img/logo.png", "big.md", "blank.md", "gone.md")),
        )
    }

    @Test
    fun withoutTheGistsPermissionGitHubNamesIt() {
        fake.missing[token] = setOf("gists")
        val e = runCatching { gists().send("r1", null, "d", listOf(file)) }.exceptionOrNull() as? GitHubException
        assertEquals(GitHubErrorKind.FORBIDDEN, e?.kind)
        assertEquals("gists=write", e?.requiredPermission)
    }

    @Test
    fun gistNamesAndTargetsStayStable() {
        assertEquals("docs∕a b∕c.md", GistNames.name("docs/a b/c.md"))
        assertEquals("docs/a b/c.md", GistNames.path(GistNames.name("docs/a b/c.md")))
        assertEquals("Local files of team/handbook (RepoLens RTL)", GistNames.description("team/handbook"))

        val a = GistTarget("r1", "a".repeat(32), "octo", "u1")
        val b = GistTarget("r2", "b".repeat(32), "octo", "u2")
        val list = GistTargets.put(GistTargets.put(emptyList(), a), b)
        assertEquals(b, GistTargets.of(list, "r2"))
        val moved = a.copy(gistId = "c".repeat(32))
        assertEquals(listOf(b, moved), GistTargets.put(list, moved))
        assertEquals(listOf(b), GistTargets.remove(list, "r1"))

        val store = JsonFile.gistTargets(File(tmp, "gist-targets.json"))
        assertEquals(emptyList<GistTarget>(), store.load())
        store.save(list)
        assertEquals(list, store.load())
    }
}
