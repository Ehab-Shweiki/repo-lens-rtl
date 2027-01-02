package io.github.ehabshweiki.repolens.desktop

import io.github.ehabshweiki.repolens.core.GitRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

/**
 * الاستنساخ لا يعلق (P5.13): ما بدأ من نافذة أُغلقت يكتمل، وانتظار أُلغي لا يترك شريط التقدّم ولا ما نزل،
 * و«إلغاء» يعيد الواجهة ولو لم يتقدّم الاستنساخ.
 */
class DesktopCloneTest {
    private lateinit var tmp: File
    private lateinit var url: String

    @Before
    fun setUp() {
        GitRepo.Companion
        tmp = Files.createTempDirectory("desktop-clone").toFile()
        val src = Git.init().setDirectory(File(tmp, "src")).setInitialBranch("main").call()
        File(tmp, "src/README.md").writeText("# أهلاً\n")
        src.add().addFilepattern(".").call()
        val who = PersonIdent("T", "t@example.com", Instant.ofEpochSecond(1_700_000_000), ZoneOffset.UTC)
        src.commit().setMessage("one").setAuthor(who).setCommitter(who).call()
        src.close()
        val path = File(tmp, "src").absoluteFile.invariantSeparatorsPath
        url = "file://" + if (path.startsWith("/")) path else "/$path"
    }

    @After
    fun tearDown() {
        tmp.deleteRecursively()
    }

    private fun model() = DesktopModel(File(tmp, "data"))

    /** ما في طابور خيط الواجهة يجري قبل أن يُقرأ التقدّم. */
    private fun drainUi() = SwingUtilities.invokeAndWait {}

    private fun repoDirs(m: DesktopModel) = File(m.base, "repos").listFiles().orEmpty().filter { it.isDirectory }

    @Test
    fun aCloneStartedFromAWindowThatClosesStillFinishes() {
        val m = model()
        // كما في نافذة الحسابات: يبدأ الاستنساخ ثم تُغلق النافذة فيُلغى نطاقها
        val window = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val started = kotlinx.coroutines.CompletableDeferred<kotlinx.coroutines.Job>()
        window.launch { started.complete(m.startAdd(url)) }
        val job = runBlocking { started.await() }
        window.cancel()
        runBlocking { withTimeout(30_000) { job.join() } }
        drainUi()
        assertEquals(listOf("src"), m.state.repos.map { it.name })
        assertNull(m.progress)
        assertFalse(m.cancellable)
    }

    @Test
    fun aWaitCancelledMidCloneLeavesNoProgressAndNoFiles() {
        val m = model()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        m.beforeClone = { started.countDown(); release.await(30, TimeUnit.SECONDS) }
        // الطريقة القديمة: الانتظار في نطاق نافذة تُغلق والاستنساخ جارٍ
        val window = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val waiting = window.launch { m.add(url) }
        assertTrue(started.await(30, TimeUnit.SECONDS))
        drainUi()
        assertTrue(m.progress != null && m.cancellable)
        window.cancel()
        runBlocking { waiting.join() }
        drainUi()
        // لا يبقى «يُستنسخ… 100%» بلا نهاية
        assertNull(m.progress)
        assertFalse(m.cancellable)
        release.countDown()
        // ما نزل يُحذف حين يتوقف الاستنساخ، ولا يُضاف مستودع
        runBlocking { withTimeout(30_000) { m.settleAbandoned() } }
        assertTrue(repoDirs(m).isEmpty())
        drainUi()
        assertTrue(m.state.repos.isEmpty())
    }

    @Test
    fun cancelReturnsAtOnceWhileTheCloneMakesNoProgress() {
        val m = model()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        m.beforeClone = { started.countDown(); release.await(30, TimeUnit.SECONDS) }
        val job = m.startAdd(url)
        assertTrue(started.await(30, TimeUnit.SECONDS))
        drainUi()
        SwingUtilities.invokeAndWait { m.cancelOperation() }
        runBlocking { withTimeout(5_000) { job.join() } }
        drainUi()
        assertNull(m.progress)
        assertTrue(m.message.orEmpty().contains("أُلغي"))
        release.countDown()
        runBlocking { withTimeout(30_000) { m.settleAbandoned() } }
        assertTrue(repoDirs(m).isEmpty())
        assertTrue(m.state.repos.isEmpty())
    }
}
