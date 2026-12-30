package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.revwalk.RevWalk
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * إضافة ملفات إلى مستودع على GitHub (P4.55): commit واحد لعدة ملفات، في Pull Request أو على الفرع مباشرة، ولا
 * يُكتب فوق ما لم يُرَ. أمام الخادم الوهمي وهو يكتب في مستودع git حقيقي، فيُرى ما أُرسل باستنساخه وتحديثه.
 */
class RepoUploadTest {
    private lateinit var tmp: File
    private lateinit var fake: FakeGitHub
    private lateinit var work: File
    private lateinit var git: Git

    // رمز وهمي يُبنى عند التشغيل: لا رمز في المستودع أبداً
    private val token = "ghp_" + UUID.randomUUID().toString().replace("-", "")
    private val remote = RemoteIdentity("github.com", "team", "handbook")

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
        // تحريك الفرع PATCH، وHttpURLConnection في JVM لا يعرفه
        UrlConnectionTransport.fallback = TestJdkTransport()
        tmp = Files.createTempDirectory("upload-test").toFile()
        work = File(tmp, "team/handbook.git")
        git = Git.init().setDirectory(work).setInitialBranch("main").call()
        commit("README.md", "# Handbook\n")
        commit("docs/guide.md", "Guide\n")
        fake = FakeGitHub(tmp)
        fake.users[token] = FakeGitHub.User("octo")
    }

    @After
    fun tearDown() {
        UrlConnectionTransport.fallback = null
        fake.close()
        git.close()
        tmp.deleteRecursively()
    }

    private fun upload() = RepoUpload(GitHubApi(token, fake.endpoints()), now = { at })

    private fun clone(name: String) = GitRepo.clone(fake.repoUrl("team/handbook"), File(tmp, name))

    private fun parents(repo: GitRepo, sha: String): List<String> = RevWalk(repo.repository).use { rw -> rw.parseCommit(repo.repository.resolve(sha)).parents.map { it.name } }

    @Test
    fun aPullRequestCarriesAllTheFilesInOneCommitOnANewBranch() {
        val before = head()
        val options = upload().options(remote, "main")
        assertEquals(UploadOptions(canPush = true, branchProtected = false), options)
        assertEquals(UploadMode.PULL_REQUEST, options.suggested)

        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0, 1, 2, 0xff.toByte())
        val result = upload().send(
            remote, "main",
            listOf(UploadFile("docs/ملاحظات جديدة.md", "نص جديد\n".toByteArray()), UploadFile("img/logo.png", png)),
            UploadMode.PULL_REQUEST, "Add 2 files",
        )
        // فرع جديد باسم أول ملف والوقت، ومنه Pull Request إلى main
        assertEquals("repolens/files-20261229-102030", result.branch)
        assertNotNull(result.pull)
        assertEquals(1, result.pull!!.number)
        val pull = fake.pulls.single { it.repo == "team/handbook" }
        assertEquals(result.branch to "main", pull.head to pull.base)
        assertEquals("Add 2 files", pull.title)
        assertTrue(pull.body, "- `docs/ملاحظات جديدة.md`" in pull.body && "- `img/logo.png`" in pull.body)
        // main لم يتحرك
        assertEquals(before, head())
        assertTrue(fake.moved.isEmpty())

        clone("clone").use { repo ->
            // commit واحد بعد رأس main، فيه الملفان (والثنائي كما هو) وما كان قبله
            assertEquals(result.commit, repo.resolveCommit(result.branch)!!.name)
            assertEquals(listOf(before), parents(repo, result.commit))
            assertEquals("نص جديد\n", repo.readFile(result.branch, "docs/ملاحظات جديدة.md")!!.toString(Charsets.UTF_8))
            assertArrayEquals(png, repo.readFile(result.branch, "img/logo.png"))
            assertEquals("# Handbook\n", repo.readFile(result.branch, "README.md")!!.toString(Charsets.UTF_8))
            assertNull(repo.readFile("main", "img/logo.png"))
        }
    }

    @Test
    fun aCommitMovesTheBranchAndArrivesWithTheNextFetch() {
        clone("clone").use { repo ->
            val seenHead = repo.resolveCommit("main")!!.name
            val seen = mapOf("README.md" to repo.blobId("main", "README.md"), "docs/new.md" to null)
            val result = upload().send(
                remote, "main",
                listOf(UploadFile("README.md", "# Handbook\n\nMore.\n".toByteArray()), UploadFile("docs/new.md", "New\n".toByteArray())),
                UploadMode.COMMIT, "Add and update 2 files", seenHead = seenHead, seen = seen,
            )
            assertNull(result.pull)
            assertEquals("main", result.branch)
            assertEquals(listOf("team/handbook:main"), fake.moved)
            assertEquals(result.commit, head())

            repo.fetch()
            assertEquals(result.commit, repo.resolveCommit("main")!!.name)
            assertEquals(listOf(seenHead), parents(repo, result.commit))
            assertEquals("# Handbook\n\nMore.\n", repo.readFile("main", "README.md")!!.toString(Charsets.UTF_8))
            assertEquals("New\n", repo.readFile("main", "docs/new.md")!!.toString(Charsets.UTF_8))
            assertEquals("Guide\n", repo.readFile("main", "docs/guide.md")!!.toString(Charsets.UTF_8))
        }
    }

    @Test
    fun aCommitIsRefusedWhenItsFileChangedOnTheSiteButOthersWorkElsewhereIsKept() {
        clone("clone").use { repo ->
            val seenHead = repo.resolveCommit("main")!!.name
            val seen = mapOf("README.md" to repo.blobId("main", "README.md"))
            // غيّره غيرك على الموقع بعد آخر تحديث
            val theirs = commit("README.md", "# Handbook (theirs)\n")
            val refused = runCatching {
                upload().send(remote, "main", listOf(UploadFile("README.md", "# Mine\n".toByteArray())), UploadMode.COMMIT, "Update README.md", seenHead = seenHead, seen = seen)
            }.exceptionOrNull() as? UploadException ?: fail("not refused") as Nothing
            assertEquals(UploadProblem.CHANGED_ON_SITE, refused.problem)
            assertEquals(listOf("README.md"), refused.paths)
            assertEquals(theirs, head())

            // ملف آخر تغيّر على الموقع: يُرسل، ويبقى ما غيّره غيرك تحته
            val other = commit("docs/guide.md", "Guide (theirs)\n")
            val seen2 = mapOf("docs/new.md" to null)
            val result = upload().send(remote, "main", listOf(UploadFile("docs/new.md", "Mine\n".toByteArray())), UploadMode.COMMIT, "Add new.md", seenHead = seenHead, seen = seen2)
            repo.fetch()
            assertEquals(listOf(other), parents(repo, result.commit))
            assertEquals("Guide (theirs)\n", repo.readFile("main", "docs/guide.md")!!.toString(Charsets.UTF_8))
            assertEquals("Mine\n", repo.readFile("main", "docs/new.md")!!.toString(Charsets.UTF_8))
        }
    }

    @Test
    fun theSameFilesOrBadPathsAreRefusedBeforeAnythingChanges() {
        val nothing = runCatching {
            upload().send(remote, "main", listOf(UploadFile("README.md", "# Handbook\n".toByteArray())), UploadMode.COMMIT, "Update README.md")
        }.exceptionOrNull() as? UploadException
        assertEquals(UploadProblem.NOTHING_CHANGED, nothing?.problem)
        for (bad in listOf("../x.md", ".git/config", "docs/.GIT/x", "", "/", "a//b.md")) {
            val e = runCatching { upload().send(remote, "main", listOf(UploadFile(bad, "x".toByteArray())), UploadMode.PULL_REQUEST, "x") }.exceptionOrNull()
            assertEquals(bad, UploadProblem.BAD_FILES, (e as? UploadException)?.problem)
        }
        assertTrue(runCatching { upload().send(remote, "main", emptyList(), UploadMode.COMMIT, "x") }.exceptionOrNull() is UploadException)
        assertTrue(fake.moved.isEmpty())
        assertTrue(fake.pulls.isEmpty())
        assertTrue(fake.created.none { it.kind == "commit" })
    }

    @Test
    fun whatTheAccountMayDoDecidesTheDestinations() {
        // فرع محمي: Pull Request فقط، والـ commit المباشر يرفضه الموقع
        fake.protectedBranches += "team/handbook:main"
        val guarded = upload().options(remote, "main")
        assertTrue(guarded.pullRequest)
        assertFalse(guarded.commit)
        val refused = runCatching {
            upload().send(remote, "main", listOf(UploadFile("a.md", "a".toByteArray())), UploadMode.COMMIT, "Add a.md")
        }.exceptionOrNull() as? UploadException
        assertEquals(UploadProblem.BRANCH_REFUSED, refused?.problem)
        assertTrue(refused!!.message!!, "Protected branch" in refused.message!!)
        fake.protectedBranches.clear()

        // لا كتابة في المستودع: لا فرع فيه ولا commit، والمقترح طلب سحب من نسخة متفرعة (P4.56)
        fake.readOnly[token] = setOf("team/handbook")
        val reader = upload().options(remote, "main")
        assertEquals(UploadOptions(canPush = false, branchProtected = false, login = "octo"), reader)
        assertFalse(reader.pullRequest || reader.commit)
        assertEquals(UploadMode.FORK_PULL_REQUEST, reader.suggested)
        fake.readOnly.clear()

        // الدخول بلا صلاحية Contents للكتابة: GitHub يسمّي الصلاحية
        fake.missing[token] = setOf("contents_write")
        val forbidden = runCatching {
            upload().send(remote, "main", listOf(UploadFile("a.md", "a".toByteArray())), UploadMode.PULL_REQUEST, "Add a.md")
        }.exceptionOrNull() as? GitHubException
        assertEquals(GitHubErrorKind.FORBIDDEN, forbidden?.kind)
        assertEquals("contents=write", forbidden?.requiredPermission)
    }

    @Test
    fun aTakenBranchNameGetsANumber() {
        git.branchCreate().setName("repolens/a-20261229-102030").call()
        val result = upload().send(remote, "main", listOf(UploadFile("docs/a.md", "a".toByteArray())), UploadMode.PULL_REQUEST, "Add a.md")
        assertEquals("repolens/a-20261229-102030-2", result.branch)
        assertEquals(result.commit, git.repository.resolve("refs/heads/repolens/a-20261229-102030-2").name)
    }

    @Test
    fun localFilesAreSentAndTheirCopiesGoOnlyWhenTheBranchHasThemAsTheyAre() {
        clone("clone").use { repo ->
            val local = LocalFiles(File(tmp, "local/r1"))
            local.add("docs/a.md", "A\n".byteInputStream())
            local.add("docs/b.md", "B\n".byteInputStream())
            local.add("README.md", "# Mine\n".byteInputStream())
            val prepared = LocalUpload.prepare(local, repo, "main", listOf("docs/a.md", "docs/b.md", "gone.md", "docs/a.md"))
            assertEquals(listOf("docs/a.md", "docs/b.md"), prepared.files.map { it.path })
            assertEquals(repo.resolveCommit("main")!!.name, prepared.seenHead)
            assertEquals(mapOf("docs/a.md" to null, "docs/b.md" to null), prepared.seen)
            assertTrue(prepared.existing.isEmpty())
            assertEquals(setOf("README.md"), LocalUpload.prepare(local, repo, "main", listOf("README.md")).existing)

            upload().send(remote, "main", prepared.files, UploadMode.COMMIT, "Add 2 files", seenHead = prepared.seenHead, seen = prepared.seen)
            // قبل التحديث لا شيء في النسخة: لا يُحذف شيء
            assertTrue(LocalUpload.removeSent(local, repo, "main", listOf("docs/a.md", "docs/b.md")).isEmpty())
            repo.fetch()
            // تغيّر b بعد الإرسال: يبقى
            local.addVersion("docs/b.md", "B2\n".byteInputStream())
            assertEquals(listOf("docs/a.md"), LocalUpload.removeSent(local, repo, "main", listOf("docs/a.md", "docs/b.md", "README.md")))
            assertEquals(listOf("docs/b.md", "README.md").sorted(), local.all().sorted())
        }
    }

    @Test
    fun theSuggestedNamesFollowTheFiles() {
        assertEquals("Add guide.md", UploadNames.message(listOf("docs/guide.md"), emptySet()))
        assertEquals("Update guide.md", UploadNames.message(listOf("docs/guide.md"), setOf("docs/guide.md")))
        assertEquals("Add 2 files", UploadNames.message(listOf("a.md", "b.md"), emptySet()))
        assertEquals("Update 2 files", UploadNames.message(listOf("a.md", "b.md"), setOf("a.md", "b.md")))
        assertEquals("Add and update 2 files", UploadNames.message(listOf("a.md", "b.md"), setOf("a.md")))
        assertEquals("repolens/my-notes-v2-20261229-102030", UploadNames.branch(listOf("docs/My Notes v2.md"), at))
        assertEquals("repolens/files-20261229-102030", UploadNames.branch(listOf("ملاحظات.md"), at))
        assertEquals("repolens/files-20261229-102030", UploadNames.branch(emptyList(), at))
        assertEquals("docs/a.md", UploadNames.path("/docs/a.md/"))
        assertEquals("docs/a.md", UploadNames.path("docs\\a.md"))
        assertNull(UploadNames.path("docs/../a.md"))
    }
}
