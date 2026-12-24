package io.github.ehabshweiki.repolens.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingTimeTest {
    private val t0 = 1_798_102_800_000L
    private val app = "github.com/owner/app"
    private val site = "gitlab.com/group/sub/site"
    private fun min(n: Int) = t0 + n * 60_000L

    /** جهة استلام تسجّل ما وصلها وتجيب بما في [answers] بالترتيب، ثم بـ TAKEN. */
    private class Sink(vararg answers: SendResult) : ReadingSink {
        val got = mutableListOf<String>()
        private val left = answers.toMutableList()
        override fun send(text: String): SendResult {
            got += text
            return if (left.isEmpty()) SendResult.TAKEN else left.removeAt(0)
        }
    }

    private fun entry(url: String, id: String = "r1", remote: RemoteIdentity? = null) =
        RepoEntry(id = id, name = "app", url = url, branch = "main", dirName = "app", addedAt = 0, remote = remote)

    /** قراءة من [from] إلى [to] بلمسة كل دقيقة. */
    private fun read(reporter: ReadingReporter, address: String, from: Int, to: Int) {
        reporter.show(address, min(from))
        for (m in from + 1..to) reporter.touched(min(m))
    }

    @Test
    fun aReadingSessionIsSentAsOneRecordOfTheContract() {
        val reporter = ReadingReporter(ReadingTime.deviceName("Pixel 8"))
        val address = ReadingTime.addressOf(entry("https://github.com/owner/app.git"))
        read(reporter, address!!, 0, 30)
        // لا شيء يُسلَّم والمستودع ما زال مفتوحاً
        assertEquals(emptyList<String>(), reporter.pending)
        // الشاشة أُطفئت أو خرج المستخدم من التطبيق
        reporter.show(null, min(30))
        val sink = Sink()
        assertEquals(1, reporter.flush(sink))
        // الحقول وترتيبها كما في عقد TaskLens، ومثاله reading-in-repolens-rtl.json هناك
        assertEquals(
            listOf("""{"v":1,"repository":"github.com/owner/app","start":1798102800000,"end":1798104600000,"tool":"reader","device":"phone-pixel-8"}"""),
            sink.got,
        )
        // ما سُلِّم لا يُسلَّم ثانية
        assertEquals(0, reporter.flush(sink))
        assertEquals(1, sink.got.size)
    }

    @Test
    fun aLongSessionIsSentAsARecordThatGrowsWithTheSameStart() {
        val reporter = ReadingReporter("phone-a")
        val sink = Sink()
        read(reporter, app, 0, 5)
        reporter.beat(min(5))
        reporter.flush(sink)
        for (m in 6..10) reporter.touched(min(m))
        reporter.beat(min(10))
        reporter.flush(sink)
        reporter.show(null, min(12))
        reporter.flush(sink)
        assertEquals(
            listOf(min(0) to min(5), min(0) to min(10), min(0) to min(12)),
            sink.got.map { spanOf(it) },
        )
        // نبضة والمستودع مغلق لا تُبلِّغ شيئاً
        reporter.beat(min(20))
        assertEquals(emptyList<String>(), reporter.pending)
    }

    @Test
    fun anotherRepositoryEndsOneStretchAndStartsTheNextAndTheHomeScreenCountsForNone() {
        val reporter = ReadingReporter("phone-a")
        read(reporter, app, 0, 4)
        // من مستودع إلى آخر مباشرة
        read(reporter, site, 4, 9)
        // الصفحة الرئيسية ثلاث دقائق، ثم العودة إلى الأول
        reporter.show(null, min(9))
        read(reporter, app, 12, 15)
        reporter.show(null, min(15))
        val sink = Sink()
        reporter.flush(sink)
        assertEquals(
            listOf(
                Triple(app, min(0), min(4)),
                Triple(site, min(4), min(9)),
                Triple(app, min(12), min(15)),
            ),
            sink.got.map { Triple(repositoryOf(it), spanOf(it).first, spanOf(it).second) },
        )
    }

    @Test
    fun aScreenLeftOnIsCountedOnlyUntilTheIdleLimitAndTheNextTouchStartsAgain() {
        val reporter = ReadingReporter("phone-a")
        read(reporter, app, 0, 3)
        // لا لمسة أربعين دقيقة والشاشة مضاءة، ثم لمسة ودقيقتان
        reporter.touched(min(43))
        reporter.touched(min(44))
        reporter.touched(min(45))
        reporter.show(null, min(45))
        val sink = Sink()
        reporter.flush(sink)
        assertEquals(listOf(min(0) to min(3) + ReadingTracker.IDLE, min(43) to min(45)), sink.got.map { spanOf(it) })

        // نبضة أثناء السكون لا تمدّ المدة بعد حدّه
        val idle = ReadingReporter("phone-a")
        idle.show(app, min(0))
        idle.beat(min(30))
        assertEquals(listOf(min(0) to min(0) + ReadingTracker.IDLE), idle.pending.map { spanOf(it) })
    }

    @Test
    fun aGlanceIsNotReportedAndAVeryLongStretchIsSplitAndAClockSetBackStartsAgain() {
        val glance = ReadingReporter("phone-a")
        glance.show(app, t0)
        glance.show(null, t0 + ReadingTracker.SHORTEST - 1)
        assertEquals(emptyList<String>(), glance.pending)
        glance.show(app, t0)
        glance.show(null, t0 + ReadingTracker.SHORTEST)
        assertEquals(1, glance.pending.size)

        // سبع ساعات بلمسة كل دقيقة: سجل بست ساعات ثم آخر بساعة، ولا مدة فوق الحدّ
        val long = ReadingReporter("phone-a")
        read(long, app, 0, 7 * 60)
        long.show(null, min(7 * 60))
        assertEquals(
            listOf(min(0) to min(6 * 60), min(6 * 60) to min(7 * 60)),
            long.pending.map { spanOf(it) },
        )
        // اللمسة التي تتجاوز الحدّ بدقائق لا تمدّ السجل فوقه: القسمة عند الحدّ نفسه
        val late = ReadingReporter("phone-a")
        late.show(app, t0)
        for (m in 4..360 step 4) late.touched(min(m))
        late.touched(min(363))
        late.show(null, min(364))
        assertEquals(
            listOf(min(0) to min(360), min(360) to min(364)),
            late.pending.map { spanOf(it) },
        )

        // الساعة أُرجعت يوماً أثناء القراءة: ما قبلها يُترك (نهايته قبل بدايته)، وتبدأ مدة من الوقت الجديد
        val clock = ReadingReporter("phone-a")
        read(clock, app, 0, 5)
        val back = t0 - 86_400_000L
        clock.touched(back)
        clock.touched(back + 60_000)
        clock.show(null, back + 120_000)
        assertEquals(listOf(back to back + 120_000), clock.pending.map { spanOf(it) })
    }

    @Test
    fun aRecordNotTakenWaitsAndAGrownOneReplacesItAndWithoutAReceiverAllIsDropped() {
        val reporter = ReadingReporter("phone-a")
        read(reporter, app, 0, 5)
        reporter.beat(min(5))
        // TaskLens لم يستطع الحفظ: السجل يبقى
        val busy = Sink(SendResult.LATER)
        assertEquals(0, reporter.flush(busy))
        assertEquals(1, reporter.pending.size)
        // السجل نما قبل المحاولة التالية: نسخة واحدة تنتظر، الأحدث
        for (m in 6..8) reporter.touched(min(m))
        reporter.beat(min(8))
        assertEquals(listOf(min(0) to min(8)), reporter.pending.map { spanOf(it) })
        // مستودع آخر بعده، والأول يتعثر ثانية: يقف التسليم عنده ولا يُتجاوز
        reporter.show(site, min(8))
        reporter.touched(min(9))
        reporter.show(null, min(9))
        val again = Sink(SendResult.LATER)
        assertEquals(0, reporter.flush(again))
        assertEquals(1, again.got.size)
        assertEquals(2, reporter.pending.size)
        val fine = Sink()
        assertEquals(2, reporter.flush(fine))
        assertEquals(emptyList<String>(), reporter.pending)

        // TaskLens أُزيل: كل ما ينتظر يُترك بعد أول محاولة
        read(reporter, app, 20, 25)
        reporter.show(site, min(25))
        reporter.touched(min(27))
        reporter.show(null, min(27))
        val gone = Sink(SendResult.NO_RECEIVER)
        assertEquals(0, reporter.flush(gone))
        assertEquals(1, gone.got.size)
        assertEquals(emptyList<String>(), reporter.pending)
    }

    @Test
    fun noMoreRecordsWaitThanTheLimitAndTheOldestGoFirst() {
        val reporter = ReadingReporter("phone-a")
        val count = ReadingReporter.MOST_WAITING + 5
        for (i in 0 until count) {
            reporter.show(app, min(2 * i))
            reporter.show(null, min(2 * i + 1))
        }
        val spans = reporter.pending.map { spanOf(it) }
        assertEquals(ReadingReporter.MOST_WAITING, spans.size)
        assertEquals(min(10) to min(11), spans.first())
        assertEquals(min(2 * (count - 1)) to min(2 * (count - 1) + 1), spans.last())
    }

    @Test
    fun theAddressSentHasNoCredentialsAndWhatIsNoRepositoryOnASiteHasNone() {
        assertEquals("github.com/owner/app", ReadingTime.addressOf(entry("https://github.com/owner/app.git")))
        assertEquals("github.com/Owner/App", ReadingTime.addressOf(entry("git@github.com:Owner/App.git")))
        assertEquals("gitlab.com/group/sub/site", ReadingTime.addressOf(entry("https://gitlab.com/group/sub/site")))
        // رمز دخول في رابط الاستنساخ لا يخرج من التطبيق
        val secret = "x" + "y".repeat(12)
        val address = ReadingTime.addressOf(entry("https://user:$secret@github.com/owner/app.git"))
        assertEquals("github.com/owner/app", address)
        // منفذ موقع الويب يبقى (هكذا يكتب TaskLens رابط المستودع في المهمة)، ومنفذ SSH لا
        assertEquals("gitea.example.com:3000/team/handbook", ReadingTime.addressOf(entry("https://user:$secret@gitea.example.com:3000/team/handbook.git")))
        assertEquals("gitea.example.com/team/handbook", ReadingTime.addressOf(entry("ssh://git@gitea.example.com:2222/team/handbook.git")))
        // الهوية المحفوظة (بعد إعادة تسمية المستودع مثلاً) تُقدَّم على الرابط
        assertEquals("github.com/owner/renamed", ReadingTime.addressOf(entry("https://github.com/owner/app", remote = RemoteIdentity("github.com", "owner", "renamed"))))
        // ما ليس مستودعاً على موقع
        assertNull(ReadingTime.addressOf(null))
        assertNull(ReadingTime.addressOf(entry("https://github.com/owner/app", id = OpenedFiles.REPO)))
        assertNull(ReadingTime.addressOf(entry("")))
        assertNull(ReadingTime.addressOf(entry("git://10.0.2.2/sample.git")))
        assertNull(ReadingTime.addressOf(entry("file:///sdcard/repos/app")))
        assertNull(ReadingTime.addressOf(entry("https://localhost/owner/app")))
    }

    @Test
    fun theDeviceNameIsOneLowercaseWordFromTheModel() {
        assertEquals("phone-pixel-8", ReadingTime.deviceName("Pixel 8"))
        assertEquals("phone-sm-a546b", ReadingTime.deviceName("SM-A546B"))
        assertEquals("phone", ReadingTime.deviceName(""))
        assertEquals("phone", ReadingTime.deviceName("هاتف"))
        val long = ReadingTime.deviceName("Model " + "x".repeat(100))
        assertTrue(long.length <= 46 && long.none { it.isWhitespace() })
    }

    @Test
    fun onlyAFailedAnswerOrNoneAsksForTheRecordAgain() {
        for (word in listOf("counted", "kept", "dropped", "later", "refused", "a-word-of-a-later-version", "")) {
            assertEquals(word, SendResult.TAKEN, ReadingTime.resultOf(word))
        }
        assertEquals(SendResult.LATER, ReadingTime.resultOf("failed"))
        assertEquals(SendResult.LATER, ReadingTime.resultOf(null))
    }

    private val number = Regex(""""(start|end)":(-?\d+)""")
    private fun spanOf(text: String): Pair<Long, Long> {
        val found = number.findAll(text).associate { it.groupValues[1] to it.groupValues[2].toLong() }
        return found.getValue("start") to found.getValue("end")
    }
    private fun repositoryOf(text: String): String = Regex(""""repository":"([^"]+)"""").find(text)!!.groupValues[1]
}
