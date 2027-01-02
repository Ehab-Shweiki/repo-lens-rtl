package io.github.ehabshweiki.repolens.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant

class StartupFailureTest {
    /** خطأ 0.3.5 كما سقط به: الملف يقول الإصدار والخطأ وسببه كاملين، والنافذة سطريهما. */
    @Test
    fun theErrorFileAndTheDialogSayWhatStoppedTheApp() {
        val e = NoClassDefFoundError("java/net/http/HttpClient").apply { initCause(ClassNotFoundException("java.net.http.HttpClient")) }
        val text = StartupFailure.text(e, "0.3.5", Instant.parse("2027-01-02T10:00:00Z"))
        assertTrue(text, text.startsWith("$APP_TITLE 0.3.5 stopped because of an error\ntime: 2027-01-02T10:00:00Z\njava: "))
        assertTrue(text, "java.lang.NoClassDefFoundError: java/net/http/HttpClient" in text)
        assertTrue(text, "Caused by: java.lang.ClassNotFoundException: java.net.http.HttpClient" in text)
        assertTrue(text, "StartupFailureTest" in text)
        assertEquals(
            "java.lang.NoClassDefFoundError: java/net/http/HttpClient\njava.lang.ClassNotFoundException: java.net.http.HttpClient",
            StartupFailure.summary(e),
        )
        assertEquals("java.lang.IllegalStateException: x", StartupFailure.summary(IllegalStateException("x")))
        assertTrue(StartupFailure.text(IllegalStateException("x"), null).startsWith("$APP_TITLE (not installed) stopped"))
        assertEquals(File("base", "startup-error.txt"), StartupFailure.file(File("base")))
    }

    /** النقل الذي أسقط 0.3.5 يُنشأ في بيئة الاختبار (وفي المثبّت يفحصه checkRuntimeModules وSMOKE runtime). */
    @Test
    fun thePatchTransportLoads() {
        JdkTransport()
        assertTrue(ModuleLayer.boot().findModule("java.net.http").isPresent)
    }
}
