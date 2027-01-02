package io.github.ehabshweiki.repolens.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ehabshweiki.repolens.core.FileKinds
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.LineRange
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.NoteSelection
import io.github.ehabshweiki.repolens.core.PageChunks
import io.github.ehabshweiki.repolens.core.ViewerMark
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.friwi.jcefmaven.CefAppBuilder
import org.cef.CefApp
import org.cef.CefClient
import org.cef.CefSettings
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.browser.CefMessageRouter
import org.cef.callback.CefCallback
import org.cef.callback.CefQueryCallback
import org.cef.callback.CefContextMenuParams
import org.cef.callback.CefMenuModel
import org.cef.handler.CefContextMenuHandlerAdapter
import org.cef.handler.CefDragHandler
import org.cef.handler.CefKeyboardHandler
import org.cef.handler.CefKeyboardHandlerAdapter
import org.cef.handler.CefMessageRouterHandlerAdapter
import org.cef.handler.CefRequestHandler
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.handler.CefResourceHandler
import org.cef.handler.CefResourceHandlerAdapter
import org.cef.handler.CefResourceRequestHandler
import org.cef.handler.CefResourceRequestHandlerAdapter
import org.cef.misc.BoolRef
import org.cef.misc.EventFlags
import org.cef.misc.IntRef
import org.cef.misc.StringRef
import org.cef.network.CefRequest
import org.cef.network.CefResponse
import java.awt.Component
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.util.Timer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.swing.SwingUtilities
import kotlin.concurrent.schedule
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Chromium واحد للتطبيق كله (JCEF): يُجهَّز مرة، وتُفكّ ملفاته من البناء عند أول تشغيل. */
object Chromium {
    @Volatile
    private var app: CefApp? = null

    /** يغلب الاختيار الافتراضي لطريقة الرسم: `true` خارج الشاشة، `false` نافذة أصلية. */
    const val OFFSCREEN_OVERRIDE = "REPO_LENS_OFFSCREEN"

    /** سجلّ Chromium في ملف، للتشخيص فقط. */
    const val LOG_FILE = "REPO_LENS_CEF_LOG"

    /** خيارات Chromium إضافية مفصولة بمسافات، للتشخيص فقط. */
    const val EXTRA_ARGS = "REPO_LENS_CEF_ARGS"

    /**
     * خيارات ثابتة: العارض صفحات محلية لا تحتاج شيئاً من خدمات Google.
     * بلا `--no-first-run` يعامل Chromium (من 152) كل ملف تخزين جديد كأول تشغيل: يخرج برمز 28
     * (EULA_REFUSED) حين يُرسم خارج الشاشة، ويعلق في التهيئة حين يُرسم في نافذة.
     * والبقية تمنع ما يطلبه Chromium من Google عند بدئه، كما ظهر في سجلّ شبكته (NetLog): التحديثات،
     * وطلب الساعة (NetworkTimeServiceQuerying)، وتنزيل قاموس التدقيق الإملائي. وفحص أهلية «وضع الذكاء
     * الاصطناعي» تمنعه سياسات Chrome ([ChromiumPolicies]) حيث تُطبَّق، ويوجّهه `--google-base-url` إلى اسم تحت
     * `.invalid` المحجوز حيث لا تُطبَّق. وقائمة حسابات Google (ListAccounts) يطلبها Chromium عند بدئه ولو مُنع
     * الدخول بالسياسة، فيوجّه `--gaia-url` عنوانها إلى اسم محجوز مثله. ويجعل `--host-resolver-rules` البحث عن
     * أسماء التطبيق هذه يفشل داخل Chromium نفسه، فلا يُسأل عنها خادم أسماء حين لا وسيط (P5.6).
     */
    val SWITCHES = listOf(
        "--no-first-run",
        "--disable-background-networking",
        "--disable-component-update",
        "--disable-sync",
        "--disable-domain-reliability",
        "--disable-client-side-phishing-detection",
        "--no-service-autorun",
        "--disable-default-apps",
        "--disable-field-trial-config",
        "--metrics-recording-only",
        "--disable-features=NetworkTimeServiceQuerying",
        "--gaia-url=$GAIA",
        "--google-base-url=$GOOGLE",
        "--host-resolver-rules=MAP *.repolens.invalid ~NOTFOUND",
    )

    /** عنوان حسابات Google الذي يراه Chromium: اسم محجوز (RFC 6761) لا يجيب عنه خادم. */
    const val GAIA = "https://gaia.repolens.invalid/"

    /**
     * عنوان Google الأساسي الذي يراه Chromium، ومنه يبني سؤال أهلية «وضع الذكاء الاصطناعي»: اسم محجوز كذلك.
     * سياسة «لا محرّك بحث» توقف السؤال في لينكس، وفي ويندوز سأل Chromium مع ذلك www.google.com (P5.6).
     */
    const val GOOGLE = "https://google.repolens.invalid/"

    /**
     * هل يُرسم العارض خارج الشاشة (OSR) بدل نافذة أصلية؟ في لينكس نعم: النافذة الأصلية داخل
     * SwingPanel لا تأخذ حجمها هناك. في ويندوز وماك نافذة أصلية، أسرع وأدقّ في الإدخال.
     */
    fun offscreen(osName: String, override: String?): Boolean =
        override?.trim()?.lowercase()?.toBooleanStrictOrNull() ?: osName.lowercase().startsWith("linux")

    /** طريقة الرسم المختارة عند التهيئة. */
    var isOffscreen = false
        private set

    /** مكان سياسات Chrome الذي دُلّ عليه Chromium ([ChromiumPolicies])، أو null إن لم تُكتب. */
    var policyId: String? = null
        private set

    /**
     * يجهّز Chromium (قد يستغرق ثواني في أول تشغيل: فكّ الملفات). يُستدعى قبل أول نافذة وخارج خيط الواجهة.
     * [onProgress]: وصف المرحلة ونسبتها (أو -1).
     */
    fun init(base: File, onProgress: (String, Float) -> Unit = { _, _ -> }): CefApp = synchronized(this) {
        app?.let { return it }
        val os = System.getProperty("os.name")
        isOffscreen = offscreen(os, System.getenv(OFFSCREEN_OVERRIDE))
        val builder = CefAppBuilder()
        builder.setInstallDir(DesktopDirs.chromium(base))
        builder.setProgressHandler { state, percent -> onProgress(state.name, percent) }
        val settings = builder.cefSettings
        settings.windowless_rendering_enabled = isOffscreen
        settings.root_cache_path = DesktopDirs.chromiumCache(base).absolutePath
        val log = System.getenv(LOG_FILE)?.takeIf { it.isNotBlank() }
        if (log != null) {
            settings.log_file = log
            settings.log_severity = CefSettings.LogSeverity.LOGSEVERITY_INFO
        } else {
            settings.log_severity = CefSettings.LogSeverity.LOGSEVERITY_DISABLE
        }
        // ما لا يمنعه خيار: سياسات Chrome في مكان خاص بالتطبيق (P5.6)
        policyId = ChromiumPolicies.install(os, base)
        policyId?.let { settings.chrome_policy_id = it }
        builder.addJcefArgs(*SWITCHES.toTypedArray())
        // لينكس بحساب root (حاويات الفحص): Chromium يرفض العمل بصندوق العزل
        if (os.lowercase().startsWith("linux") && System.getProperty("user.name") == "root") {
            builder.addJcefArgs("--no-sandbox")
        }
        System.getenv(EXTRA_ARGS)?.split(' ')?.filter { it.isNotBlank() }?.let { builder.addJcefArgs(*it.toTypedArray()) }
        builder.build().also { app = it }
    }

    fun dispose() {
        app?.dispose()
        app = null
    }
}

data class DiffStats(val added: Int, val removed: Int, val modified: Int) {
    val total get() = added + removed + modified
}

/** ما يعرضه العارض حالياً، تقرؤه واجهة Compose. */
class ViewerUi {
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var stats by mutableStateOf<DiffStats?>(null)
    var dir by mutableStateOf<String?>(null)
    /** «frontmatter» إن حدّد الملف اتجاهه بنفسه (dir:)، فلا يُغيَّر من القائمة. */
    var dirSource by mutableStateOf<String?>(null)

    /** شكل المقارنة كما رُسمت («inline» أو «split»)، وnull لغير المقارنة: يبدأ به خيار التصدير. */
    var layout by mutableStateOf<String?>(null)
    var renderCount by mutableIntStateOf(0)
    /** شريط البحث داخل الملف: يفتحه Ctrl+F في التطبيق أو في العارض، ويغلقه Escape في العارض. */
    var findOpen by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    /** نتيجة آخر بحث داخل الملف كما يبلّغها العارض: عدد التطابقات وترتيب الحالي منها، أو خطأ التعبير. */
    var found by mutableIntStateOf(0)
    var foundIndex by mutableIntStateOf(-1)
    var findError by mutableStateOf<String?>(null)

    /** التغيير الحالي في المقارنة وعدد مواضع التغيير، كما يبلّغهما العارض (رسالة change). */
    var changeIndex by mutableIntStateOf(-1)
    var changeTotal by mutableIntStateOf(0)

    /** العبارة المحدَّدة الآن في المعروض (رسالة noteSelect)؛ عليها تُكتب ملاحظة سريعة. */
    var noteSelection by mutableStateOf<NoteSelection?>(null)
    /** عبارة حُدّدت وCtrl مضغوط (P5.10): تُضاف إلى الملاحظة التي تُكتب. يزيد مع كل طلب. */
    var noteAdd by mutableStateOf(0)
    /** ملاحظات العبارة أو الشارة التي نُقرت في العارض: تفتح لوحة الملاحظات بها. */
    var tappedNotes by mutableStateOf<List<String>>(emptyList())
    /** حال كل ملاحظة كما وجدها العارض (same وchanged وremoved وgone)، وحال كل عبارة منها بترتيبها. */
    var noteStates by mutableStateOf<Map<String, String>>(emptyMap())
    var notePartStates by mutableStateOf<Map<String, List<String>>>(emptyMap())
    /** ما رسمه العارض من الملاحظات بالاختيار الحالي: إليه وحده «الانتقال إليها». */
    var drawnNotes by mutableStateOf<Set<String>>(emptySet())

    /** صفحة جديدة: لا عبارة محدَّدة ولا ملاحظات منقورة ولا حال. */
    fun resetNotes() {
        noteSelection = null
        tappedNotes = emptyList()
        noteStates = emptyMap()
        notePartStates = emptyMap()
        drawnNotes = emptySet()
    }

    /** وضع التعليق: نقرة على فقرة أو سطر في العارض تختاره للتعليق، بدل فتح الروابط. */
    var commentMode by mutableStateOf(false)
    /** العنصر الأول المختار للتعليق (سطوره في المصدر)، والعناصر الأخرى للتعليق نفسه بعده. */
    var selection by mutableStateOf<LineRange?>(null)
    var extras by mutableStateOf<List<LineRange>>(emptyList())
    /** العارض ينتظر النقر على عنصر آخر للتعليق نفسه. */
    var adding by mutableStateOf(false)
    /** ما حُدِّد بالفأرة من نص داخل العناصر المختارة: يُعلَّق عليه وحده إن اختير. */
    var selectedText by mutableStateOf("")
    /** التعليقات والنقاشات التي نُقرت شارتها في العارض (`r` ومعرّف النقاش، أو معرّف تعليق و`#n` لعنصر منه). */
    var tappedComments by mutableStateOf<List<String>>(emptyList())

    fun clearSelection() {
        selection = null
        extras = emptyList()
        adding = false
        selectedText = ""
    }

    /** صفحة جديدة: يخرج العارض من وضع التعليق، ولا شارة منقورة. */
    fun resetComments() {
        commentMode = false
        clearSelection()
        tappedComments = emptyList()
    }
}

/**
 * العارض نفسه (web/) في متصفح JCEF، بالعقد نفسه الذي في أندرويد ([ADR-0007](../../../../../../../../../docs/adr/0007-windows-desktop-is-a-target.md)):
 * `window.viewer.open(طلب)` إلى الصفحة، ورسائل JSON منها. ملفات العارض وملفات المستودع تُقدَّم من
 * عناوين [ORIGIN] يعترضها التطبيق، فلا خادم ولا منفذ مفتوح.
 */
class ChromiumViewer(cef: CefApp, private val host: Host) {

    interface Host {
        fun repoForId(id: String): GitRepo?

        /**
         * رابط في الصفحة: هدف داخل المستودع أو خارجه، كما يفهمه العارض (paths.ts). [newTab]: بـ Ctrl+نقرة
         * أو بالزر الأوسط، في تبويب جديد.
         */
        fun onLink(target: JsonObject, newTab: Boolean = false)

        /** نقرة يمنى على رابط في الصفحة عند الموضع [x] و[y] منها (بوحدة CSS، من أعلاها وأيسرها): قائمة أفعاله. */
        fun onLinkMenu(target: JsonObject, x: Float, y: Float) = onLink(target, newTab = true)

        /** كل رسالة من العارض، بعد أن يعالجها هذا الصنف (للفحص الآلي). */
        fun onMessage(message: JsonObject) = Unit

        /**
         * ملف بمرجع [LocalFiles.REV]: الملف المحلي، وإلا ملف git على رأس الفرع (صورة يذكرها ملف محلي).
         * [version]: نسخة سابقة منه (P4.50).
         */
        fun readLocal(repoId: String, path: String, version: Int? = null): ByteArray? = null

        /** ملفات من الجهاز أُفلتت على العارض (P4.51): تُفتح فيه. */
        fun onFilesDropped(files: List<File>) = Unit
    }

    companion object {
        /** نطاق محجوز (RFC 2606) لا يصل إلى الشبكة: كل طلب إليه يجيب عنه التطبيق. */
        const val ORIGIN = "https://app.repolens.invalid"
        fun rawBase(repoId: String) = "$ORIGIN/repo/$repoId"
        private val SHA = Regex("^[0-9a-f]{40}$")
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * النص إلى الصفحة يعبر JNI بترميز UTF-8 المعدَّل، فيفسد فيه ما خارج المستوى الأساسي (رمز تعبيري في
         * عنوان أو بحث). ما نرسله JSON داخل JavaScript، والمحرف لا يكون إلا داخل نص، فكل نصف من زوجه يُكتب
         * \uXXXX كما في bridge.js للاتجاه الآخر.
         */
        fun bmpOnly(js: String): String {
            if (js.none { it.isSurrogate() }) return js
            val out = StringBuilder(js.length + 16)
            for (c in js) if (c.isSurrogate()) out.append("\\u").append(c.code.toString(16)) else out.append(c)
            return out.toString()
        }

        /**
         * اختصار التطبيق لمفتاح من Chromium (رمز ويندوز و[modifiers] بأعلام EventFlags)، أو null: ما ليس
         * اختصاراً، أو ما يعالجه العارض نفسه ([Shortcuts.viewerOwn]).
         */
        fun shortcutOf(windowsKey: Int, modifiers: Int): Shortcut? = Shortcuts.of(
            Shortcuts.fromWindows(windowsKey),
            ctrl = modifiers and EventFlags.EVENTFLAG_CONTROL_DOWN != 0,
            shift = modifiers and EventFlags.EVENTFLAG_SHIFT_DOWN != 0,
            alt = modifiers and EventFlags.EVENTFLAG_ALT_DOWN != 0,
        )?.takeIf { it !in Shortcuts.viewerOwn }

        /** مهلة صفحة التصدير: صورٌ كثيرة تُضمَّن فيها، فلا تُقطع قبل ذلك. */
        const val EXPORT_TIMEOUT_MS = 60_000L
        private val timer by lazy { Timer("viewer-export", true) }
    }

    /** تصدير جارٍ: أجزاء الصفحة كما تصل، وما يُستدعى بها أو بسبب فشلها. */
    private class Export(val done: (html: String?, error: String?) -> Unit) {
        var chunks: PageChunks? = null
    }
    private val exports = ConcurrentHashMap<Int, Export>()
    private val exportIds = AtomicInteger()

    val ui = ViewerUi()

    /** ملفات يسحبها المستخدم الآن فوق العارض (P4.51)، من Chromium عند دخولها. */
    @Volatile
    private var dragged: List<File> = emptyList()

    /**
     * اختصار ضُغط والتركيز في العارض ([Shortcuts])، على خيط الواجهة. تضعه الواجهة، فيعمل الاختصار في العارض
     * كما يعمل في غيره.
     */
    var onShortcut: ((Shortcut) -> Unit)? = null

    /** آخر اختصار وصل من العارض (للفحص الآلي). */
    @Volatile
    var lastShortcut: Shortcut? = null
        private set

    private val client: CefClient = cef.createClient()
    private val browser: CefBrowser
    private var ready = false
    private var pending: String? = null
    /** آخر عرض أُرسل إلى الصفحة (ملف أو مقارنة أو نصّ «لا ملف»)، ليُعاد إن حُمّلت الصفحة من جديد. */
    private var lastShown: String? = null
    /** السمة داكنة: الصفحة تُحمَّل بخلفيتها، فلا تومض بيضاء قبل أول رسم (P5.10). */
    @Volatile
    var dark = false

    /** لوحة الألوان (P4.57): الورقية تغيّر خلفية الصفحة قبل أن يعمل نصّها البرمجي. */
    var palette = "blue"
    /** رقم آخر طلب عُرض: رسالة «rendered» تحمله، وما يحمل رقماً أقدم جواب لطلب سابق. */
    var token = 0
        private set
    var shownKey: String? = null
        private set

    init {
        val router = CefMessageRouter.create()
        router.addHandler(object : CefMessageRouterHandlerAdapter() {
            override fun onQuery(browser: CefBrowser, frame: CefFrame, queryId: Long, request: String, persistent: Boolean, callback: CefQueryCallback): Boolean {
                callback.success("")
                if (frame.isMain) SwingUtilities.invokeLater { handle(request) }
                return true
            }
        }, true)
        client.addMessageRouter(router)
        client.addRequestHandler(object : CefRequestHandlerAdapter() {
            override fun getResourceRequestHandler(
                browser: CefBrowser?, frame: CefFrame?, request: CefRequest, isNavigation: Boolean, isDownload: Boolean,
                requestInitiator: String?, disableDefaultHandling: BoolRef?,
            ): CefResourceRequestHandler? {
                if (!request.url.startsWith("$ORIGIN/")) return null
                return object : CefResourceRequestHandlerAdapter() {
                    override fun getResourceHandler(browser: CefBrowser?, frame: CefFrame?, request: CefRequest): CefResourceHandler = serve(request.url)
                }
            }

            // توقفت عملية رسم الصفحة (ذاكرة، أو خطأ في Chromium): تُحمَّل من جديد، و«ready» يعيد ما كان معروضاً
            override fun onRenderProcessTerminated(browser: CefBrowser, status: CefRequestHandler.TerminationStatus, errorCode: Int, errorString: String?) {
                SwingUtilities.invokeLater {
                    ready = false
                    browser.reload()
                }
            }

            // الصفحة لا تنتقل إلى غير العارض: رابط خارجي يُفتح في المتصفح، وغيره يُمنع
            override fun onBeforeBrowse(browser: CefBrowser?, frame: CefFrame?, request: CefRequest, userGesture: Boolean, isRedirect: Boolean): Boolean {
                val url = request.url
                if (url.startsWith("$ORIGIN/")) return false
                val scheme = url.substringBefore(':').lowercase()
                if (scheme == "http" || scheme == "https" || scheme == "mailto") {
                    SwingUtilities.invokeLater { host.onLink(buildJsonObject { put("kind", JsonPrimitive("external")); put("url", JsonPrimitive(url)) }) }
                }
                return true
            }
        })
        // اختصارات التطبيق والتركيز في العارض: تُعترض قبل الصفحة، إلا ما يعالجه العارض نفسه
        client.addKeyboardHandler(object : CefKeyboardHandlerAdapter() {
            override fun onPreKeyEvent(browser: CefBrowser?, event: CefKeyboardHandler.CefKeyEvent, isKeyboardShortcut: BoolRef?): Boolean {
                val down = event.type == CefKeyboardHandler.CefKeyEvent.EventType.KEYEVENT_RAWKEYDOWN ||
                    event.type == CefKeyboardHandler.CefKeyEvent.EventType.KEYEVENT_KEYDOWN
                if (!down) return false
                val s = shortcutOf(event.windows_key_code, event.modifiers) ?: return false
                lastShortcut = s
                SwingUtilities.invokeLater { onShortcut?.invoke(s) }
                return true
            }
        })
        // قائمة Chromium عند النقر الأيمن (رجوع، وإعادة تحميل، وعرض المصدر…) تُفسد العارض: يبقى منها النسخ وحده
        // لما حُدِّد. والنقر الأيمن على رابط تعالجه الصفحة (قائمة الرابط في التطبيق)، فلا تظهر هذه
        // ملفات تُسحب إلى العارض (P4.51): مساراتها تُعرف هنا عند دخولها، والصفحة تمنع Chromium من فتحها
        // بنفسه وتبلّغ بالإفلات («filesDropped»)
        client.addDragHandler(CefDragHandler { _, data, _ ->
            dragged = if (data.isFile) {
                val paths = java.util.Vector<String>()
                if (!data.getFilePaths(paths) || paths.isEmpty()) data.getFileNames(paths)
                paths.map(::File).filter { it.isFile }
            } else {
                emptyList()
            }
            false
        })
        client.addContextMenuHandler(object : CefContextMenuHandlerAdapter() {
            override fun onBeforeContextMenu(browser: CefBrowser?, frame: CefFrame?, params: CefContextMenuParams, model: CefMenuModel) {
                model.clear()
                if (!params.selectionText.isNullOrBlank()) model.addItem(CefMenuModel.MenuId.MENU_ID_COPY, tr("نسخ", "Copy"))
            }
        })
        browser = client.createBrowser("$ORIGIN/assets/web/viewer.html", Chromium.isOffscreen, false)
        browser.createImmediately()
    }

    /** المكوّن الذي يُرسم فيه العارض (يُضمَّن في Compose بـ SwingPanel). */
    val component: Component get() = browser.uiComponent

    private fun serve(url: String): CefResourceHandler {
        val path = URI(url).rawPath.orEmpty()
        return when {
            path.startsWith("/repo/") -> serveRepo(path.removePrefix("/repo/").split('/').map { URLDecoder.decode(it, Charsets.UTF_8) })
            path == "/assets/web/bridge.js" -> resource("desktop/bridge.js", "bridge.js")
            path == "/assets/web/viewer.html" -> {
                // جسر سطح المكتب قبل العارض: يعرّف window.Bridge قبل أول رسالة («ready»)
                val html = javaClass.classLoader.getResource("web/viewer.html")?.readText()
                    ?.replace("<script src=\"viewer.js\"></script>", "<script src=\"bridge.js\"></script>\n<script src=\"viewer.js\"></script>")
                    ?.replace("<html>", "<html data-palette=\"$palette\"" + (if (dark) " data-theme=\"dark\">" else ">"))
                if (html == null) notFound() else Bytes(200, "text/html", html.toByteArray(), emptyMap())
            }
            path.startsWith("/assets/web/") && ".." !in path -> resource("web/" + path.removePrefix("/assets/web/"), path)
            else -> notFound()
        }
    }

    private fun resource(name: String, path: String): CefResourceHandler {
        val bytes = javaClass.classLoader.getResourceAsStream(name)?.use { it.readBytes() } ?: return notFound()
        val mime = when (path.substringAfterLast('.')) {
            "html" -> "text/html"
            "js" -> "text/javascript"
            "css" -> "text/css"
            "woff2" -> "font/woff2"
            else -> "text/plain"
        }
        return Bytes(200, mime, bytes, emptyMap())
    }

    private fun serveRepo(segments: List<String>): CefResourceHandler {
        // [id, rev, ...path]
        if (segments.size < 3) return notFound()
        val rev = segments[1]
        val path = segments.drop(2).joinToString("/")
        val bytes = try {
            if (LocalFiles.isLocalRev(rev)) host.readLocal(segments[0], path, LocalFiles.versionOf(rev)) else host.repoForId(segments[0])?.readFile(rev, path)
        } catch (_: Exception) {
            null
        } ?: return notFound()
        val headers = mutableMapOf("Access-Control-Allow-Origin" to ORIGIN)
        if (SHA.matches(rev)) headers["Cache-Control"] = "max-age=31536000, immutable"
        return Bytes(200, FileKinds.mimeType(path), bytes, headers)
    }

    private fun notFound(): CefResourceHandler = Bytes(404, "text/plain", ByteArray(0), emptyMap())

    /** جواب من الذاكرة لطلب يعترضه التطبيق. */
    private class Bytes(private val status: Int, private val mime: String, private val bytes: ByteArray, private val headers: Map<String, String>) :
        CefResourceHandlerAdapter() {
        private var offset = 0

        override fun processRequest(request: CefRequest, callback: CefCallback): Boolean {
            callback.Continue()
            return true
        }

        override fun getResponseHeaders(response: CefResponse, responseLength: IntRef, redirectUrl: StringRef) {
            response.status = status
            response.mimeType = mime
            if (mime.startsWith("text/")) response.setHeaderByName("Content-Type", "$mime; charset=utf-8", true)
            headers.forEach { (k, v) -> response.setHeaderByName(k, v, true) }
            responseLength.set(bytes.size)
        }

        override fun readResponse(dataOut: ByteArray, bytesToRead: Int, bytesRead: IntRef, callback: CefCallback): Boolean {
            if (offset >= bytes.size) {
                bytesRead.set(0)
                return false
            }
            val n = minOf(bytesToRead, bytes.size - offset)
            System.arraycopy(bytes, offset, dataOut, 0, n)
            offset += n
            bytesRead.set(n)
            return true
        }
    }

    private fun handle(text: String) {
        val msg = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return
        val type = msg["type"]?.jsonPrimitive?.contentOrNull
        val sameToken = msg["token"]?.jsonPrimitive?.intOrNull == token
        when (type) {
            // «ready» يصل مع كل تحميل للصفحة، وقد تُحمَّل من جديد (توقف عملية الرسم أو إعادة إنشاء النافذة الأصلية):
            // يُعاد آخر ما عُرض فيها، وإلا بقيت فارغة إذ لا يُعرض المفتاح نفسه مرتين (P5.10)
            "ready" -> {
                ready = true
                (pending ?: lastShown)?.let { run(it) }
                pending = null
            }
            "rendered" -> if (sameToken) {
                ui.loading = false
                ui.error = null
                ui.dir = msg["dir"]?.jsonPrimitive?.contentOrNull
                ui.dirSource = msg["dirSource"]?.jsonPrimitive?.contentOrNull
                ui.stats = (msg["stats"] as? JsonObject)?.let { s ->
                    fun n(k: String) = s[k]?.jsonPrimitive?.intOrNull ?: 0
                    DiffStats(n("added"), n("removed"), n("modified"))
                }
                ui.layout = msg["layout"]?.jsonPrimitive?.contentOrNull?.ifEmpty { null }
                ui.renderCount++
            }
            "filesDropped" -> dragged.takeIf { it.isNotEmpty() }?.let { files ->
                dragged = emptyList()
                host.onFilesDropped(files)
            }
            "error" -> if (sameToken) {
                ui.loading = false
                ui.error = msg["message"]?.jsonPrimitive?.contentOrNull
            }
            "link" -> (msg["target"] as? JsonObject)?.let { t ->
                if (msg["longPress"]?.jsonPrimitive?.booleanOrNull == true) {
                    host.onLinkMenu(t, msg["x"]?.jsonPrimitive?.floatOrNull ?: 0f, msg["y"]?.jsonPrimitive?.floatOrNull ?: 0f)
                } else {
                    host.onLink(t, newTab = msg["newTab"]?.jsonPrimitive?.booleanOrNull == true)
                }
            }
            "change" -> {
                ui.changeIndex = msg["index"]?.jsonPrimitive?.intOrNull ?: -1
                ui.changeTotal = msg["total"]?.jsonPrimitive?.intOrNull ?: 0
            }
            // زرّا الفأرة الجانبيان في العارض (P5.10): رجوع وتقدّم كما في الواجهة
            "history" -> onShortcut?.invoke(if ((msg["delta"]?.jsonPrimitive?.intOrNull ?: 0) < 0) Shortcut.BACK else Shortcut.FORWARD)
            "findOpen" -> ui.findOpen = true
            "findClose" -> ui.findOpen = false
            "found" -> {
                ui.found = msg["count"]?.jsonPrimitive?.intOrNull ?: 0
                ui.foundIndex = msg["index"]?.jsonPrimitive?.intOrNull ?: -1
                ui.findError = msg["error"]?.jsonPrimitive?.contentOrNull
            }
            "export" -> {
                val id = msg["id"]?.jsonPrimitive?.intOrNull ?: return
                val e = exports[id] ?: return
                val count = msg["count"]?.jsonPrimitive?.intOrNull ?: return
                if (count <= 0) return
                val chunks = e.chunks ?: PageChunks(count).also { e.chunks = it }
                val index = msg["index"]?.jsonPrimitive?.intOrNull ?: return
                val html = chunks.add(index, count, msg["data"]?.jsonPrimitive?.contentOrNull.orEmpty()) ?: return
                exports.remove(id)?.done?.invoke(html, null)
            }
            "exportError" -> msg["id"]?.jsonPrimitive?.intOrNull?.let { id ->
                exports.remove(id)?.done?.invoke(null, msg["message"]?.jsonPrimitive?.contentOrNull)
            }
            "noteSelect" -> {
                ui.noteSelection = NoteSelection.of(msg)
                if (ui.noteSelection != null && msg["add"]?.jsonPrimitive?.booleanOrNull == true) ui.noteAdd++
            }
            "notes" -> {
                ui.tappedNotes = (msg["ids"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.ifEmpty { null } }
                // لوحة واحدة بجانب العارض: الملاحظات تغلق تعليقات ما نُقر قبلها
                if (ui.tappedNotes.isNotEmpty()) ui.tappedComments = emptyList()
            }
            // اختيار للتعليق، في وضع التعليق وحده؛ سطر 0: لا شيء مختار
            "select" -> if (ui.commentMode) {
                val line = msg["line"]?.jsonPrimitive?.intOrNull ?: 0
                val lineEnd = msg["lineEnd"]?.jsonPrimitive?.intOrNull ?: 0
                if (line >= 1 && lineEnd >= line) {
                    ui.selection = LineRange(line, lineEnd)
                    ui.extras = (msg["extras"] as? JsonArray).orEmpty().mapNotNull { e ->
                        val o = e as? JsonObject ?: return@mapNotNull null
                        val l = o["line"]?.jsonPrimitive?.intOrNull ?: 0
                        val end = o["lineEnd"]?.jsonPrimitive?.intOrNull ?: 0
                        if (l >= 1 && end >= l) LineRange(l, end) else null
                    }
                    ui.adding = msg["adding"]?.jsonPrimitive?.booleanOrNull == true
                } else if (line == 0) {
                    ui.clearSelection()
                }
            }
            "text" -> if (ui.commentMode) ui.selectedText = msg["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
            "comments" -> {
                ui.tappedComments = (msg["ids"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.ifEmpty { null } }
                if (ui.tappedComments.isNotEmpty()) ui.tappedNotes = emptyList()
            }
            "noteStates" -> (msg["states"] as? JsonObject)?.let { o ->
                ui.noteStates = o.mapValues { (_, v) -> (v as? JsonPrimitive)?.contentOrNull.orEmpty() }
                ui.notePartStates = (msg["parts"] as? JsonObject).orEmpty().mapValues { (_, v) ->
                    (v as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.contentOrNull.orEmpty() }
                }
                ui.drawnNotes = (msg["drawn"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
            }
        }
        host.onMessage(msg)
    }

    /**
     * لا ملف معروض (P5.10): الصفحة بخلفية السمة ونصّ [text] في وسطها. العارض نافذة أصلية فوق الواجهة على ويندوز،
     * فنصّ يُرسم تحته لا يظهر، وصفحته الفارغة بيضاء في الوضع الداكن. والعرض التالي يُرسم ولو كان بالمفتاح نفسه.
     */
    fun placeholder(text: String, dark: Boolean, palette: String = this.palette) {
        this.dark = dark
        this.palette = palette
        shownKey = null
        token++
        ui.loading = false
        ui.stats = null
        ui.changeIndex = -1
        ui.changeTotal = 0
        ui.resetNotes()
        ui.resetComments()
        val js = "window.viewer && window.viewer.placeholder(${JsonPrimitive(text)}, ${JsonPrimitive(if (dark) "dark" else "light")}, ${JsonPrimitive(palette)})"
        lastShown = js
        if (ready) run(js) else pending = js
    }

    /** يعرض طلباً إن اختلف مفتاحه عمّا هو معروض. */
    fun show(key: String, request: JsonObject, force: Boolean = false) {
        if (!force && key == shownKey) return
        shownKey = key
        token++
        val req = JsonObject(request + ("token" to JsonPrimitive(token)))
        ui.loading = true
        ui.error = null
        ui.stats = null
        ui.changeIndex = -1
        ui.changeTotal = 0
        ui.resetNotes()
        ui.resetComments()
        val js = "window.viewer && window.viewer.open($req)"
        lastShown = js
        if (ready) run(js) else pending = js
    }

    /**
     * يصدّر المعروض صفحةً واحدة (HTML تُفتح في أي متصفح) بالطلب [request] (`PageExport.request`). [done]
     * يُستدعى مرة: بالصفحة، أو null وسبب الفشل (ومنه أن الصفحة لم تجب في [EXPORT_TIMEOUT_MS]).
     */
    fun exportPage(request: JsonObject, done: (html: String?, error: String?) -> Unit) {
        if (!ready) return done(null, "viewer not ready")
        val id = exportIds.incrementAndGet()
        exports[id] = Export(done)
        run("window.viewer && window.viewer.exportPage($id, $request)")
        timer.schedule(EXPORT_TIMEOUT_MS) { exports.remove(id)?.done?.invoke(null, "timeout") }
    }

    /** [exportPage] لمن ينتظر: الصفحة، أو استثناء بسبب الفشل. */
    suspend fun export(request: JsonObject): String = suspendCancellableCoroutine { c ->
        exportPage(request) { html, error ->
            if (!c.isActive) return@exportPage
            if (html != null) c.resume(html) else c.resumeWithException(IllegalStateException(error ?: "export failed"))
        }
    }

    /** يبحث داخل المستند المعروض ويعلّم التطابقات ([query] من `ViewerRequests.findJson`)؛ [scroll]: إلى الحالي منها. */
    fun find(query: JsonObject, scroll: Boolean = true) = call("find($query, undefined, $scroll)")

    /** التطابق التالي (1) أو السابق (-1). */
    fun findStep(delta: Int) = call("findStep($delta)")

    /** التغيير التالي (1) أو السابق (-1) في المقارنة: الكلمات التي تغيّرت نفسها، لا كتلتها. */
    fun gotoChange(delta: Int) = call("gotoChange($delta)")

    fun findClear() {
        ui.found = 0
        ui.foundIndex = -1
        ui.findError = null
        call("findClear()")
    }

    /**
     * يرسم الملاحظات السريعة على عباراتها ([list] من `NotePlacement.viewerList`)، و[filter] أيها يُرسم:
     * current أو previous أو both. يبلّغ العارض حال كل ملاحظة وكل عبارة منها (noteStates).
     */
    fun setNotes(list: JsonArray, filter: String) = call("setNotes($list, ${JsonPrimitive(filter)})")

    /**
     * تُكتب ملاحظة على العبارة المحدَّدة: تبقى مظلَّلة حتى [releaseNoteSelection]، ولو انتقل التركيز إلى
     * لوحة الكتابة. [key] يسمّيها لتُزال وحدها بـ [dropNoteSelection].
     */
    fun holdNoteSelection(key: String) = call("holdNoteSelection(${JsonPrimitive(key)})")

    fun dropNoteSelection(key: String) = call("dropNoteSelection(${JsonPrimitive(key)})")

    fun releaseNoteSelection() = call("releaseNoteSelection()")

    /** يدخل وضع التعليق أو يخرج منه؛ الخروج يُسقط ما اختير. */
    fun setCommentMode(on: Boolean) {
        ui.commentMode = on
        if (!on) ui.clearSelection()
        call("setCommentMode($on)")
    }

    /** يوسّع السطور المختارة إلى الكتلة التالية (1) أو يتراجع عن آخر توسيع (-1). */
    fun extendSelection(delta: Int) = call("extendSelection($delta)")

    /** يُبقي ما اختير وينتظر النقر على عنصر آخر للتعليق نفسه. */
    fun addSelection() = call("addSelection()")

    /** يتراجع عن «إضافة عنصر» وهو منتظر: آخر ما أُضيف يعود هو المختار الجاري. */
    fun undoAdd() = call("undoAdd()")

    /** يزيل عنصراً مختاراً بسطوره كما أبلغ بها العارض. */
    fun removeElement(range: LineRange) = call("removeElement(${range.line}, ${range.lineEnd})")

    /** يرسم شارات التعليقات والنقاشات (`CommentMarks.viewerList` في النواة). */
    fun setComments(marks: List<ViewerMark>) = call(
        "setComments(" + JsonArray(
            marks.map { m -> JsonObject(mapOf("id" to JsonPrimitive(m.id), "line" to JsonPrimitive(m.line), "lineEnd" to JsonPrimitive(m.lineEnd), "type" to JsonPrimitive(m.type))) },
        ) + ")",
    )

    /** تُبرز عبارات الملاحظات [ids] كلها في المعروض (لا شيء: يُطفأ الإبراز). */
    fun focusNotes(ids: List<String>) = call("focusNotes(${JsonArray(ids.map(::JsonPrimitive))})")

    /** «الانتقال إليها»: يمرّر العارض إلى عبارة الملاحظة [id] المرسومة ويبرزها. */
    fun revealNote(id: String) = call("revealNote(${JsonPrimitive(id)})")

    private fun call(js: String) {
        if (ready) run("window.viewer && window.viewer.$js")
    }

    /** ينفّذ نصاً في الصفحة (للفحص الآلي أيضاً). */
    fun run(js: String) = browser.executeJavaScript(bmpOnly(js), "$ORIGIN/app", 0)

    fun close() {
        browser.close(true)
        client.dispose()
    }
}
