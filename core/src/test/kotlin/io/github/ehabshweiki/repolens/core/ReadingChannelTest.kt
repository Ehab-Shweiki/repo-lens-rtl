package io.github.ehabshweiki.repolens.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * وقت القراءة إلى مستودع بيانات TaskLens (P4.54) أمام الخادم الوهمي: جلسة قراءة على الحاسوب تُكتب سطوراً في
 * ملف الجهاز هناك بصيغة العقد، وما كُتب لا يتغيّر ولا يتكرر، وما رُفض ينتظر.
 */
class ReadingChannelTest {
    private lateinit var fake: FakeGitHub

    // رمز وهمي يُبنى عند التشغيل: لا رمز في المستودع أبداً
    private val token = "ghp_" + UUID.randomUUID().toString().replace("-", "")
    private val data = RemoteIdentity("github.com", "octo", "task-lens-data")
    private val file = "activity/pc-office-reader.jsonl"
    private val t0 = 1_798_102_800_000L
    private val app = "github.com/owner/app"
    private val docs = "github.com/owner/docs"
    private fun min(n: Int) = t0 + n * 60_000L

    /** السطران اللذان في مثال عقد TaskLens (data-repository/examples/pc-office-reader.jsonl)، حرفاً بحرف. */
    private val example =
        """{"v":1,"repository":"github.com/owner/app","start":1798102800000,"end":1798104600000,"tool":"reader","device":"pc-office"}""" + "\n" +
            """{"v":1,"repository":"github.com/owner/docs","start":1798104600000,"end":1798105320000,"tool":"reader","device":"pc-office"}""" + "\n"

    @Before
    fun setUp() {
        fake = FakeGitHub()
        fake.users[token] = FakeGitHub.User("octo")
        fake.files["octo/task-lens-data"] = ConcurrentHashMap()
    }

    @After
    fun tearDown() = fake.close()

    private fun api(t: String = token) = GitHubApi(t, fake.endpoints())
    private fun sink(device: String = "pc-office") = DataRepoSink(api(), data, device)
    private fun stored(): String? = fake.files["octo/task-lens-data"]!![file]
    private fun writes(): Int = fake.requests.count { it.method == "PUT" }

    /** قراءة من [from] إلى [to] بلمسة كل دقيقتين. */
    private fun read(reporter: ReadingReporter, address: String, from: Int, to: Int) {
        reporter.show(address, min(from))
        for (m in from + 2..to step 2) reporter.touched(min(m))
    }

    private fun failure(block: () -> Unit): GitHubException = try {
        block()
        fail("expected a GitHubException")
        throw AssertionError()
    } catch (e: GitHubException) {
        e
    }

    @Test
    fun aReadingSessionOnTheComputerIsWrittenAsRecordsInTheFileOfItsDevice() {
        val reporter = ReadingReporter("pc-office")
        // نصف ساعة في مستودع، ثم اثنتا عشرة دقيقة في آخر، ثم تُترك النافذة
        read(reporter, app, 0, 30)
        read(reporter, docs, 30, 42)
        reporter.show(null, min(42))
        assertEquals(2, reporter.flushTogether(sink()))
        assertEquals(example, stored())
        assertTrue(reporter.pending.isEmpty())
        // كتابة واحدة للسجلين، برسالة تسمّي الجهاز والأداة، وبرمز الحساب
        assertEquals(1, writes())
        assertEquals(listOf("octo/task-lens-data: activity: pc-office reader"), fake.commits)
        val put = fake.requests.single { it.method == "PUT" }
        assertEquals("/api/repos/octo/task-lens-data/contents/activity/pc-office-reader.jsonl", put.path)
        assertEquals("Bearer $token", put.authorization)
        // لا شيء ينتظر: لا طلب
        fake.requests.clear()
        assertEquals(0, reporter.flushTogether(sink()))
        assertTrue(fake.requests.isEmpty())
    }

    @Test
    fun laterRecordsAreAppendedAndWhatWasWrittenStaysAndNothingIsWrittenTwice() {
        fake.files["octo/task-lens-data"]!![file] = example
        val reporter = ReadingReporter("pc-office")
        read(reporter, app, 60, 70)
        reporter.show(null, min(70))
        val line = reporter.pending.single()
        assertEquals(1, reporter.flushTogether(sink()))
        assertEquals(example + line + "\n", stored())
        // السجل نفسه مرة أخرى (كُتب ولم يصل الجواب): لا يُكتب ثانية ولا يُنشأ commit
        val before = writes()
        assertEquals(SendResult.TAKEN, sink().send(listOf(line)))
        assertEquals(before, writes())
        assertEquals(example + line + "\n", stored())
        // سطر أخير مقطوع يُغلق ثم يُلحَق بعده، ولا يُمسّ
        fake.files["octo/task-lens-data"]!![file] = example + "{\"v\":1,\"repo"
        assertEquals(SendResult.TAKEN, sink().send(listOf(line)))
        assertEquals(example + "{\"v\":1,\"repo\n" + line + "\n", stored())
        // جهاز آخر يكتب في ملفه هو
        assertEquals(SendResult.TAKEN, sink("pc-home").send(listOf(line)))
        assertEquals(line + "\n", fake.files["octo/task-lens-data"]!!["activity/pc-home-reader.jsonl"])
    }

    @Test
    fun aFileThatChangedBetweenReadingAndWritingIsReadAgainAndNothingIsLost() {
        fake.files["octo/task-lens-data"]!![file] = example
        val other = """{"v":1,"repository":"github.com/owner/app","start":1,"end":60001,"tool":"reader","device":"pc-office"}"""
        val mine = """{"v":1,"repository":"github.com/owner/app","start":70000,"end":130000,"tool":"reader","device":"pc-office"}"""
        // نسخة أخرى من التطبيق على الجهاز نفسه كتبت بين قراءتنا وكتابتنا
        fake.beforeWrite = { fake.files["octo/task-lens-data"]!![file] = example + other + "\n" }
        assertEquals(SendResult.TAKEN, sink().send(listOf(mine)))
        assertEquals(example + other + "\n" + mine + "\n", stored())
        assertEquals(2, writes())
    }

    @Test
    fun aRefusalKeepsTheRecordsAndNamesThePermissionAndTheNextTryWritesThem() {
        val reporter = ReadingReporter("pc-office")
        read(reporter, app, 0, 30)
        reporter.show(null, min(30))
        // رمز لم يُمنح الكتابة في المحتوى (دخول تطبيق GitHub يقرأ فقط)
        fake.missing[token] = setOf("contents:write")
        val refused = failure { reporter.flushTogether(sink()) }
        assertEquals(GitHubErrorKind.FORBIDDEN, refused.kind)
        assertEquals("contents=write", refused.requiredPermission)
        assertEquals(1, reporter.pending.size)
        assertNull(stored())
        fake.missing.remove(token)
        // مستودع لا يصل إليه الرمز: 404 عند الكتابة
        val missing = failure { reporter.flushTogether(DataRepoSink(api(), RemoteIdentity("github.com", "octo", "nothing"), "pc-office")) }
        assertEquals(GitHubErrorKind.NOT_FOUND, missing.kind)
        // لا شبكة
        val offline = GitHubApi(token, GitHubEndpoints(apiBase = "http://127.0.0.1:9/api", gitHost = "127.0.0.1", loginBase = "http://127.0.0.1:9"))
        assertEquals(GitHubErrorKind.NETWORK, failure { reporter.flushTogether(DataRepoSink(offline, data, "pc-office")) }.kind)
        assertEquals(1, reporter.pending.size)
        assertEquals(1, reporter.flushTogether(sink()))
        assertEquals(example.lines().first() + "\n", stored())
    }

    @Test
    fun aFileTooLargeToComeWithItsDescriptionIsReadByItsContentName() {
        fake.files["octo/task-lens-data"]!![file] = example
        fake.inlineLimit = 100
        assertEquals(example, api().fileText(data, file)!!.text)
        assertTrue(fake.requests.any { it.path.startsWith("/api/repos/octo/task-lens-data/git/blobs/") })
        val line = """{"v":1,"repository":"github.com/owner/app","start":9,"end":60009,"tool":"reader","device":"pc-office"}"""
        assertEquals(SendResult.TAKEN, sink().send(listOf(line)))
        assertEquals(example + line + "\n", stored())
    }

    @Test
    fun aFileIsReadAndWrittenWithItsContentNameAndAPathOutsideTheRepositoryIsRefused() {
        assertNull(api().fileText(data, "activity/none.jsonl"))
        val sha = api().putFile(data, "activity/ملف one.jsonl", "سطر\n", null, "first")
        assertEquals(fake.blobSha("سطر\n".toByteArray()), sha)
        assertEquals(RepoFile("سطر\n", sha), api().fileText(data, "activity/ملف one.jsonl"))
        // الكتابة مكان محتوى قديم تُرفض
        api().putFile(data, "activity/ملف one.jsonl", "سطران\n", sha, "second")
        assertEquals(409, failure { api().putFile(data, "activity/ملف one.jsonl", "x", sha, "third") }.status)
        assertEquals("سطران\n", fake.files["octo/task-lens-data"]!!["activity/ملف one.jsonl"])
        for (bad in listOf("../x", "a//b", "/a", "a/./b", "")) {
            assertTrue(bad, runCatching { api().fileText(data, bad) }.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun theDataRepositoryIsReadFromWhatTheUserTypedAndOnlyOnGitHub() {
        assertEquals(data, ReadingChannel.repoOf("octo/task-lens-data"))
        assertEquals(data, ReadingChannel.repoOf("  https://github.com/octo/task-lens-data.git "))
        assertEquals(data, ReadingChannel.repoOf("git@github.com:octo/task-lens-data.git"))
        for (bad in listOf("", "  ", "octo", "octo/a/b", "octo/..", "../data", "./data", "oc to/data", "https://gitlab.com/octo/data", "octo/da?ta")) {
            assertNull(bad, ReadingChannel.repoOf(bad))
        }
        assertEquals("activity/pc-office-reader.jsonl", ReadingChannel.fileOf("pc-office"))
        assertEquals("pc-desktop-ab12", ReadingTime.deviceName("DESKTOP-AB12", "pc"))
        assertEquals("pc", ReadingTime.deviceName("", "pc"))
    }

    @Test
    fun whatIsNotTakenStaysForTheNextTimeAndWithoutAReceiverAllIsDropped() {
        val reporter = ReadingReporter("pc-office")
        read(reporter, app, 0, 30)
        read(reporter, docs, 30, 42)
        reporter.show(null, min(42))
        val got = mutableListOf<List<String>>()
        assertEquals(0, reporter.flushTogether { got += it; SendResult.LATER })
        assertEquals(2, reporter.pending.size)
        assertEquals(example, got.single().joinToString("") { it + "\n" })
        assertEquals(0, reporter.flushTogether { SendResult.NO_RECEIVER })
        assertTrue(reporter.pending.isEmpty())
    }
}
