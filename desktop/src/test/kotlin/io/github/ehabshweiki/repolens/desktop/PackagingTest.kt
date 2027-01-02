package io.github.ehabshweiki.repolens.desktop

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.PrintStream
import java.net.URI
import java.nio.file.Files

/** الحزمة (P5.6): سياسات Chrome لـ Chromium المضمَّن، وعنوان حسابات Google المحجوز. */
class PackagingTest {
    /**
     * «RepoLens RTL Classic» (P6.1): اسم جديد ومجلد برنامج جديد، ومعرّف الترقية ومجلد البيانات كما كانا، فيحلّ
     * مثبّته محلّ 0.3.6 ويقرأ مستودعاته. و«RepoLens RTL» لتطبيق Tauri الذي يُثبَّت بجانبه.
     */
    @Test
    fun theClassicNameKeepsTheUpgradeCodeAndTheData() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("packageName = \"RepoLensRTLClassic\""))
        assertTrue(gradle.contains("installationPath = \"RepoLens RTL Classic\""))
        assertTrue(gradle.contains("menuGroup = \"RepoLens RTL Classic\""))
        assertTrue(gradle.contains("upgradeUuid = \"6f3f0b0e-4e7a-4d61-9a0f-6c7f3c1d2a51\""))
        assertEquals("RepoLens RTL Classic", APP_TITLE)
        assertEquals("RepoLensRTL", DesktopDirs.APP)
        assertEquals("Software\\RepoLensRTL\\ChromiumPolicies", ChromiumPolicies.WINDOWS_KEY)
        // وتطبيق Tauri باسم آخر ومعرّف آخر: لا يأخذ مجلد Classic ولا بياناته
        val tauri = File("../desktop-native/src-tauri/tauri.conf.json").readText()
        assertTrue(tauri.contains("\"productName\": \"RepoLens RTL\""))
        assertTrue(tauri.contains("\"identifier\": \"io.github.ehabshweiki.repolens\""))
    }

    @Test
    fun policiesTurnOffSignInTheSearchEngineAndTheAiMode() {
        val json = Json.parseToJsonElement(ChromiumPolicies.json()).jsonObject
        assertEquals(0, json["BrowserSignin"]!!.jsonPrimitive.int)
        // وحده أوقف سؤال www.google.com عن «وضع الذكاء الاصطناعي» في سجلّ الشبكة
        assertEquals(false, json["DefaultSearchProviderEnabled"]!!.jsonPrimitive.boolean)
        assertEquals(1, json["AIModeSettings"]!!.jsonPrimitive.int)
        // لا اتصال مسبق: كان يتصل بـ www.google.com عند البدء
        assertEquals(2, json["NetworkPredictionOptions"]!!.jsonPrimitive.int)
        // ولكل سياسة التفضيل الذي يُقرأ به ما طبّقه Chromium
        assertEquals(ChromiumPolicies.VALUES.keys, ChromiumPolicies.PREFS.keys)
        assertEquals(ChromiumPolicies.VALUES.keys, json.keys)
        // في سجلّ ويندوز تُكتب القيمة المنطقية رقماً
        assertEquals(0, ChromiumPolicies.registryValue(false))
        assertEquals(1, ChromiumPolicies.registryValue(true))
        assertEquals(1, ChromiumPolicies.registryValue(1))
    }

    @Test
    fun onLinuxTheyAreAFileInTheAppsDataWrittenOnlyWhenItChanges() {
        val base = Files.createTempDirectory("policies").toFile()
        try {
            val id = ChromiumPolicies.install("Linux", base) { _, _ -> error("no registry on Linux") }
            assertEquals(ChromiumPolicies.linuxDir(base).absolutePath, id)
            val file = File(id!!, "managed/${ChromiumPolicies.FILE_NAME}")
            assertEquals(ChromiumPolicies.json(), file.readText())
            // لا يُعاد كتابته في كل تشغيل
            file.setLastModified(1_000_000L)
            ChromiumPolicies.install("Linux", base)
            assertEquals(1_000_000L, file.lastModified())
            // ويُصلَح إن تغيّر
            file.writeText("{}")
            ChromiumPolicies.install("Linux", base)
            assertEquals(ChromiumPolicies.json(), file.readText())
            assertEquals(listOf(ChromiumPolicies.FILE_NAME), file.parentFile.list()!!.toList())
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun onWindowsTheyGoToTheUsersOwnKeyAndAFailureLeavesChromiumAsItWas() {
        val base = Files.createTempDirectory("policies").toFile()
        try {
            var key: String? = null
            var values: Map<String, Any>? = null
            val id = ChromiumPolicies.install("Windows 11", base) { k, v -> key = k; values = v }
            assertEquals(ChromiumPolicies.WINDOWS_KEY, id)
            assertEquals("Software\\RepoLensRTL\\ChromiumPolicies", key)
            // كلها أرقام (DWORD) كما يقرؤها Chrome من السجلّ
            assertEquals(mapOf("BrowserSignin" to 0, "DefaultSearchProviderEnabled" to 0, "AIModeSettings" to 1, "NetworkPredictionOptions" to 2), values)
            // لا ملف في لينكس ولا في مجلد البيانات
            assertTrue(!ChromiumPolicies.linuxDir(base).exists())
            // سجلّ لا يُكتب: لا يُدلّ Chromium على مكان فارغ
            assertNull(ChromiumPolicies.install("Windows 11", base) { _, _ -> throw IllegalStateException("denied") })
            // ماك ليس هدفاً
            assertNull(ChromiumPolicies.install("Mac OS X", base) { _, _ -> error("no") })
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun googleAccountsAndTheAiModeAreAskedOfReservedNamesThatNoServerAnswers() {
        val gaia = Chromium.SWITCHES.single { it.startsWith("--gaia-url=") }.substringAfter('=')
        assertEquals(Chromium.GAIA, gaia)
        val host = URI(gaia).host
        assertTrue(host, host.endsWith(".invalid"))
        // عنوان Google الأساسي، ومنه سؤال أهلية «وضع الذكاء الاصطناعي» حيث لا تُطبَّق سياسة البحث
        val google = Chromium.SWITCHES.single { it.startsWith("--google-base-url=") }.substringAfter('=')
        assertEquals(Chromium.GOOGLE, google)
        assertTrue(URI(google).host.endsWith(".repolens.invalid"))
        // واسم العارض نفسه تحت الاسم نفسه، والبحث عن هذه الأسماء يفشل داخل Chromium
        assertTrue(URI(ChromiumViewer.ORIGIN).host.endsWith(".repolens.invalid"))
        assertTrue(host.endsWith(".repolens.invalid"))
        assertTrue("--host-resolver-rules=MAP *.repolens.invalid ~NOTFOUND" in Chromium.SWITCHES)
    }

    @Test
    fun theSmokeLinesReachTheirFileWhenTheProgramHasNoConsole() {
        // البرنامج المثبَّت في ويندوز بلا طرفية: كل كتابة إليها تفشل
        var tried = 0
        val noConsole = object : OutputStream() {
            override fun write(b: Int) { tried++; throw IOException("no console") }
            override fun write(b: ByteArray, off: Int, len: Int) { tried++; throw IOException("no console") }
        }
        val file = ByteArrayOutputStream()
        val out = PrintStream(Smoke.Tee(noConsole, file), true, Charsets.UTF_8)
        out.println("SMOKE policies {}")
        out.println("SMOKE runtime {}")
        assertEquals("SMOKE policies {}\nSMOKE runtime {}\n", file.toString(Charsets.UTF_8).replace("\r\n", "\n"))
        assertFalse(out.checkError())
        assertEquals("the console is not tried again after it failed", 1, tried)

        // والطرفية حين توجد تأخذ ما يأخذه الملف
        val console = ByteArrayOutputStream()
        val file2 = ByteArrayOutputStream()
        PrintStream(Smoke.Tee(console, file2), true, Charsets.UTF_8).println("SMOKE {}")
        assertEquals(file2.toString(Charsets.UTF_8), console.toString(Charsets.UTF_8))
    }
}
