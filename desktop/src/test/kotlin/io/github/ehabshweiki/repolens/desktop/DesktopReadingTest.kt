package io.github.ehabshweiki.repolens.desktop

import io.github.ehabshweiki.repolens.core.GitHubApi
import io.github.ehabshweiki.repolens.core.GitHubEndpoints
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.HttpRequest
import io.github.ehabshweiki.repolens.core.HttpResponse
import io.github.ehabshweiki.repolens.core.HttpTransport
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.WebHostKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/**
 * وقت القراءة على الحاسوب إلى مستودع بيانات TaskLens (P4.54) دون شبكة: GitHub هنا ناقل في الذاكرة يجيب عن
 * قراءة ملف وكتابته. ما تثبته: القراءة في النافذة الظاهرة تُكتب سطوراً في ملف هذا الحاسوب، وما سواها لا يُحسب.
 */
class DesktopReadingTest {
    private val t0 = 1_798_102_800_000L
    private var clock = t0
    private fun at(minute: Int) { clock = t0 + minute * 60_000L }

    /** GitHub في الذاكرة: ملفات مستودع واحد، ورمز واحد يكتب. */
    private class Hub : HttpTransport {
        val files = HashMap<String, String>()
        val calls = ArrayList<String>()
        val tokens = ArrayList<String?>()
        var status = 0
        private val prefix = "https://api.github.com/repos/octo/task-lens-data/contents/"

        override fun execute(request: HttpRequest): HttpResponse {
            calls += "${request.method} ${request.url.removePrefix("https://api.github.com")}"
            tokens += request.headers["Authorization"]
            if (status == -1) throw java.io.IOException("no route to host")
            if (status != 0) return HttpResponse(status, emptyMap(), """{"message":"refused"}""")
            if (!request.url.startsWith(prefix)) return HttpResponse(404, emptyMap(), """{"message":"Not Found"}""")
            val path = request.url.removePrefix(prefix)
            if (request.method == "GET") {
                val text = files[path] ?: return HttpResponse(404, emptyMap(), """{"message":"Not Found"}""")
                val content = Base64.getEncoder().encodeToString(text.toByteArray())
                return HttpResponse(200, emptyMap(), """{"type":"file","sha":"sha-${text.length}","size":${text.length},"content":"$content"}""")
            }
            val sent = Json.parseToJsonElement(request.body!!) as JsonObject
            val had = files[path]
            val sha = (sent["sha"] as? JsonPrimitive)?.contentOrNull
            if (had != null && sha != "sha-${had.length}") return HttpResponse(409, emptyMap(), """{"message":"does not match"}""")
            val text = Base64.getDecoder().decode((sent["content"] as JsonPrimitive).content).toString(Charsets.UTF_8)
            files[path] = text
            return HttpResponse(200, emptyMap(), """{"content":{"sha":"sha-${text.length}"}}""")
        }
    }

    private val hub = Hub()
    private val file = "activity/pc-office-reader.jsonl"
    private val token = HostAccount("tok-1", WebHostKind.GITHUB, "https://github.com", "https://api.github.com", "octo", gitUser = "x-access-token")
    private val viaApp = HostAccount("app-2", WebHostKind.GITHUB, "https://github.com", "https://api.github.com", "octo", gitUser = "x-access-token", viaApp = true)
    private val lab = HostAccount("lab-3", WebHostKind.GITLAB, "https://gitlab.com", "https://gitlab.com/api/v4", "lab", gitUser = "lab")

    private var setting = "octo/task-lens-data"
    private var shown: RepoEntry? = null
    private var accounts = listOf(lab, viaApp, token)
    private var signedIn = true

    private fun entry(name: String) = RepoEntry(id = name, name = name, url = "https://github.com/owner/$name.git", branch = "main", dirName = name, addedAt = 0)

    private val reading = DesktopReading(
        setting = { setting },
        shown = { shown },
        accounts = { accounts },
        // رمز كل حساب معرّفه: يُرى في الطلب أيّ حساب استُعمل
        call = { account, block -> if (!signedIn) null else runCatching { block(GitHubApi("token-of-${account.id}", GitHubEndpoints(), hub)) } },
        now = { clock },
        host = "Office",
    )

    /** قراءة [repo] من الدقيقة [from] إلى [to] بحركة كل دقيقتين. */
    private fun read(repo: String, from: Int, to: Int) {
        at(from)
        shown = entry(repo)
        reading.show()
        for (m in from + 2..to step 2) {
            at(m)
            reading.touched()
        }
    }

    private fun lines(): List<String> = hub.files[file].orEmpty().lines().filter { it.isNotEmpty() }

    private fun record(repo: String, from: Int, to: Int) =
        """{"v":1,"repository":"github.com/owner/$repo","start":${t0 + from * 60_000L},"end":${t0 + to * 60_000L},"tool":"reader","device":"pc-office"}"""

    @Test
    fun readingInTheWindowInFrontIsWrittenToTheFileOfThisComputer() {
        assertEquals("pc-office", reading.device)
        assertEquals(file, reading.file)
        at(0)
        reading.front(true)
        read("app", 0, 30)
        read("docs", 30, 42)
        // النافذة تُترك: المدة تنتهي
        at(42)
        reading.front(false)
        assertEquals(2, reading.waiting)
        assertEquals(2, reading.deliver())
        // السطران هما مثال عقد TaskLens (data-repository/examples/pc-office-reader.jsonl)
        assertEquals(listOf(record("app", 0, 30), record("docs", 30, 42)), lines())
        assertEquals(0, reading.waiting)
        assertNull(reading.problem)
        assertEquals(clock, reading.sentAt)
        // قراءة واحدة للملف وكتابة واحدة
        assertEquals(listOf("GET /repos/octo/task-lens-data/contents/$file", "PUT /repos/octo/task-lens-data/contents/$file"), hub.calls)
    }

    @Test
    fun timeAwayFromTheWindowAndTimeWithNothingOpenIsNotCounted() {
        at(0)
        reading.front(true)
        read("app", 0, 10)
        // نافذة أخرى عشرين دقيقة، ثم عودة إلى المستودع نفسه
        at(10)
        reading.front(false)
        at(30)
        reading.front(true)
        read("app", 30, 40)
        // تبويب بلا مستودع (صفحة البداية): لا يُحسب
        at(40)
        shown = null
        reading.show()
        at(50)
        reading.touched()
        reading.front(false)
        reading.deliver()
        assertEquals(listOf(record("app", 0, 10), record("app", 30, 40)), lines())
        // النافذة ظاهرة بلا حركة: تقف المدة خمس دقائق بعد آخر حركة
        at(60)
        reading.front(true)
        read("app", 60, 62)
        at(120)
        reading.front(false)
        reading.deliver()
        assertEquals(record("app", 60, 67), lines().last())
    }

    @Test
    fun aLongReadingIsWrittenAsItGrowsAndTheSameStartIsKept() {
        at(0)
        reading.front(true)
        read("app", 0, 10)
        reading.beat()
        assertEquals(1, reading.deliver())
        read("app", 10, 20)
        reading.beat()
        assertEquals(1, reading.deliver())
        // سطران ببداية واحدة ونهاية أبعد: القارئ يحسب اتحادهما، والملف لا يُعدَّل فيه سطر
        assertEquals(listOf(record("app", 0, 10), record("app", 0, 20)), lines())
    }

    @Test
    fun withoutADataRepositoryNothingIsCountedAndClearingItDropsWhatWaits() {
        setting = ""
        at(0)
        reading.front(true)
        read("app", 0, 30)
        reading.front(false)
        assertEquals(0, reading.waiting)
        assertEquals(0, reading.deliver())
        // اسم ليس مستودعاً على GitHub كالفارغ
        setting = "not a repository"
        reading.front(true)
        read("app", 40, 50)
        reading.front(false)
        assertEquals(0, reading.waiting)
        // إعداد أُفرغ وفي الانتظار سجل: يُترك ولا يُرسل شيء
        setting = "octo/task-lens-data"
        at(60)
        reading.front(true)
        read("app", 60, 70)
        at(70)
        reading.front(false)
        assertEquals(1, reading.waiting)
        setting = ""
        assertEquals(0, reading.deliver())
        assertEquals(0, reading.waiting)
        assertTrue(hub.calls.isEmpty())
    }

    @Test
    fun theAccountWithATokenWritesAndARefusalIsSaidAndTheRecordsWait() {
        at(0)
        reading.front(true)
        read("app", 0, 30)
        at(30)
        reading.front(false)
        // الداخل برمز قبل الداخل بتطبيق GitHub، وحساب موقع آخر لا يُستعمل
        assertEquals("tok-1", reading.account?.id)
        hub.status = 403
        assertEquals(0, reading.deliver())
        assertTrue(reading.problem!!, "Contents: Read and write" in reading.problem!! && "octo/task-lens-data" in reading.problem!!)
        assertEquals(1, reading.waiting)
        assertTrue(hub.tokens.all { it == "Bearer token-of-tok-1" })
        // لا حساب برمز: دخول التطبيق يُجرَّب، ورفضه يقول ما يلزم
        accounts = listOf(lab, viaApp)
        assertEquals("app-2", reading.account?.id)
        reading.deliver()
        assertTrue(reading.problem!!, "GitHub App" in reading.problem!! || "تطبيق GitHub" in reading.problem!!)
        hub.status = 404
        reading.deliver()
        assertTrue(reading.problem!!, "octo/task-lens-data" in reading.problem!!)
        hub.status = -1
        reading.deliver()
        assertTrue(reading.problem!!, "GitHub" in reading.problem!!)
        // لا حساب على GitHub، ثم حساب انتهى دخوله
        accounts = listOf(lab)
        hub.calls.clear()
        reading.deliver()
        assertTrue(hub.calls.isEmpty() && reading.problem != null)
        accounts = listOf(token.copy(signedOut = true))
        assertNull(reading.account)
        accounts = listOf(token)
        signedIn = false
        reading.deliver()
        assertTrue(reading.problem != null && reading.waiting == 1)
        // يعود كل شيء: يُكتب ما انتظر، ويزول ما قيل
        signedIn = true
        hub.status = 0
        assertEquals(1, reading.deliver())
        assertNull(reading.problem)
        assertEquals(listOf(record("app", 0, 30)), lines())
    }

    @Test
    fun movesCloseTogetherCountAsOneAndWhatIsWrittenIsAppendedToWhatIsThere() {
        hub.files[file] = record("old", 0, 5) + "\n"
        at(0)
        reading.front(true)
        shown = entry("app")
        reading.show()
        // مئة حركة في الثانية نفسها ثم حركة بعد دقيقتين
        repeat(100) { reading.touched() }
        at(2)
        reading.touched()
        at(2)
        reading.front(false)
        reading.deliver()
        assertEquals(listOf(record("old", 0, 5), record("app", 0, 2)), lines())
    }
}
