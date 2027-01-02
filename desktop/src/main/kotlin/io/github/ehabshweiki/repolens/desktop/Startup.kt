package io.github.ehabshweiki.repolens.desktop

import java.awt.GraphicsEnvironment
import java.io.File
import java.time.Instant
import javax.swing.JOptionPane
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.SwingUtilities
import kotlin.system.exitProcess

/**
 * ما يحدث حين يتعذّر التشغيل. مشغّل jpackage في JDK 17 يحوّل كل خروج بغير الصفر إلى رسالة واحدة لا تقول
 * شيئاً: «Failed to launch JVM» (JvmLauncher.cpp)، ولو بدأت Java وسقط التطبيق بعدها (0.3.5: وحدة java.net.http
 * غائبة عن بيئة Java المقلَّصة). فالخطأ يُكتب في [FILE] في مجلد البيانات، ويُعرض في نافذة بالعربية والإنجليزية
 * مع مكان الملف، ثم يخرج التطبيق بالصفر كي لا تتبعها رسالة المشغّل. والفحص الآلي (`--smoke`) يخرج بغير الصفر.
 */
object StartupFailure {
    const val FILE = "startup-error.txt"

    fun file(base: File) = File(base, FILE)

    /** الإصدار الذي يضعه jpackage للبرنامج المثبَّت، أو null عند التشغيل من Gradle. */
    fun version(): String? = System.getProperty("jpackage.app-version")?.takeIf { it.isNotBlank() }

    /** نص الملف: متى، وأي إصدار، وعلى أي Java ونظام، والخطأ كله بأسبابه. */
    fun text(e: Throwable, version: String?, now: Instant = Instant.now()): String = buildString {
        append("$APP_TITLE ${version ?: "(not installed)"} stopped because of an error\n")
        append("time: $now\n")
        append("java: ${System.getProperty("java.version")} (${System.getProperty("java.home")})\n")
        append("os: ${System.getProperty("os.name")} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}\n\n")
        append(e.stackTraceToString())
    }

    /** السطر الذي يُعرض: نوع الخطأ ورسالته. */
    fun summary(e: Throwable): String {
        val root = generateSequence(e) { it.cause }.last()
        return listOfNotNull(e.javaClass.name + (e.message?.let { ": $it" } ?: ""), root.takeIf { it !== e }?.let { "${it.javaClass.name}: ${it.message}" })
            .joinToString("\n")
    }

    /** يكتب الخطأ ويعرضه، ثم يخرج بالصفر. لا يعود. يُستدعى لكل خطأ يخرج من main: عند التشغيل أو بعده. */
    fun report(base: File, e: Throwable): Nothing {
        System.err.println("$APP_TITLE stopped because of an error")
        e.printStackTrace()
        val target = file(base)
        val written = runCatching {
            base.mkdirs()
            target.writeText(text(e, version()), Charsets.UTF_8)
        }.isSuccess
        println("STARTUP failed: ${e.javaClass.name}${if (written) " (${target.path})" else ""}")
        if (!GraphicsEnvironment.isHeadless()) runCatching {
            SwingUtilities.invokeAndWait { show(summary(e), target.takeIf { written }) }
        }
        exitProcess(0)
    }

    private fun show(summary: String, saved: File?) {
        val where = saved?.let { "\n\nالتفاصيل في الملف / Details in the file:\n${it.path}" } ?: ""
        val text = "توقّف $APP_TITLE بسبب خطأ. أرسل هذا النص أو الملف إلى صاحب التطبيق.\n" +
            "$APP_TITLE stopped because of an error. Please send this text or the file to the app's owner.\n\n$summary$where"
        val area = JTextArea(text, 12, 64).apply {
            isEditable = false
            lineWrap = true
            wrapStyleWord = true
            caretPosition = 0
        }
        JOptionPane.showMessageDialog(null, JScrollPane(area), APP_TITLE, JOptionPane.ERROR_MESSAGE)
    }
}
