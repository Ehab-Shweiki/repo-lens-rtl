package io.github.ehabshweiki.repolens.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.ehabshweiki.repolens.core.BackgroundUpdates
import io.github.ehabshweiki.repolens.core.RepoChange
import io.github.ehabshweiki.repolens.core.UpdateNotice
import io.github.ehabshweiki.repolens.core.UpdateRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.PersonIdent
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import java.awt.Robot
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.PrintStream
import java.nio.file.Files
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * فحص آلي للتطبيق كما هو: يستنسخ مستودعاً (رابطاً أو مجلداً محلياً) في مجلد مؤقت بالنافذة نفسها، ويفتح
 * ملفاً فيه، وينتظر أن يرسمه العارض، ثم يطبع سطراً `SMOKE {...}` بما في الصفحة (وصورة النافذة إن طُلبت).
 * ثم يفتح سجلّ الملف ويعرض ما غيّره آخر commit له أب، كما يفعل المستخدم من لوحة السجلّ، ويطبع سطراً
 * `SMOKE diff {...}` (وصورة ثانية باسم ‎-diff). ثم يبحث في النص عن كلمة من الملف ويفتح سطرها (`SMOKE find`)،
 * ويصدّر المعروض صفحةً (`SMOKE export`)، وينسخ الملف ملفاً محلياً بجانبه ويعرضه ويُظهر الشجرة (`SMOKE local`
 * و`SMOKE tree`)، ثم يعود إلى الملف ويظلّل فيه كلمة ويكتب عليها ملاحظة سريعة ويحفظها، وينتظر أن يرسمها العارض
 * على عبارتها (`SMOKE notes`)، ثم يكتب تعليقاً على فقرة منه بوضع التعليق ويحفظه وينقر شارته (`SMOKE comments`)،
 * ثم يعرض صفحة Issue (`SMOKE issue`)، ثم يفحص في الخلفية مستودعاً صغيراً تغيّر بعد استنساخه ويفتح ما تغيّر فيه
 * (`SMOKE background`)، ويضع أيقونة في منطقة الإشعارات ويُخبر منها حيث يدعمها النظام (`SMOKE tray`)، ثم ينقر
 * رابطاً بالزر الأيمن في العارض وينسخه من قائمته، ويضغط اختصارين والتركيز في العارض، ويحفظ عرض الشريط الجانبي
 * (`SMOKE keys`). وفي أوله يُبلغ بسياسات Chrome (`SMOKE policies`) وببيئة Java التي يعمل عليها (`SMOKE runtime`)،
 * ليُشغَّل من التطبيق المثبَّت نفسه أيضاً. يخرج: 0 إن رُسم كل ذلك، و1 إن فشل أو تأخّر.
 * لا يمسّ بيانات المستخدم إلا ملفات Chromium المفكوكة.
 */
object Smoke {
    private const val TIMEOUT_MS = 180_000L

    /**
     * ما يُقرأ من الصفحة بعد الرسم: الاتجاه، والعناوين، والجداول، والمعادلات، والمخططات، والصور التي لم
     * تُحمَّل، وأول النص. المخططات والصور تأتي بعد الرسم، فينتظر حتى تستقر (8 ثوان على الأكثر).
     */
    private const val PROBE = """(function(){var c=document.getElementById('content');var t0=Date.now();
function pending(){var b=c.querySelectorAll('.mermaid-block');var n=0;for(var i=0;i<b.length;i++){if(!b[i].querySelector('.mermaid-svg,.mermaid-error')&&!b[i].classList.contains('mermaid-failed'))n++;}
var im=c.querySelectorAll('img');for(var j=0;j<im.length;j++){if(!im[j].complete)n++;}return n;}
function report(){var imgs=c.querySelectorAll('img');var broken=0;for(var i=0;i<imgs.length;i++){if(imgs[i].complete&&imgs[i].naturalWidth===0)broken++;}
window.Bridge.postMessage(JSON.stringify({type:'probe',direction:getComputedStyle(c).direction,headings:c.querySelectorAll('h1,h2,h3').length,
tables:c.querySelectorAll('table').length,katex:c.querySelectorAll('.katex').length,mermaid:c.querySelectorAll('.mermaid-svg svg').length,
mermaidErrors:c.querySelectorAll('.mermaid-error').length,images:imgs.length,brokenImages:broken,width:window.innerWidth,
changes:c.querySelectorAll('.diff-block,.sbs-chg').length,
firstHeading:(c.querySelector('h1,h2')||{}).textContent||'',text:c.innerText.slice(0,120)}));}
(function wait(){if(pending()===0||Date.now()-t0>8000)report();else setTimeout(wait,200);})();})()"""

    /**
     * يظلّل كلمة (أربعة أحرف فأكثر) من أول عنصر نصّي فيه، كما يظلّلها المستخدم بالفأرة، فيبلّغ العارض
     * العبارة المحدَّدة (noteSelect)، ويردّ بها في رسالة `probe-select`.
     */
    private const val SELECT = """(function(){var c=document.getElementById('content');var els=c.querySelectorAll('[data-line]');
var skip='script,style,svg,a,code,pre,.katex,.mermaid-block,.cm-badge,.nt-badge,del,.diff-removed,.sbs-old,.diff-block';
for(var i=0;i<els.length;i++){if(els[i].closest(skip))continue;var w=document.createTreeWalker(els[i],NodeFilter.SHOW_TEXT);var n;
while((n=w.nextNode())){if(n.parentElement.closest(skip))continue;var m=/[\p{L}\p{N}]{4,}/u.exec(n.nodeValue);if(!m)continue;
var r=document.createRange();r.setStart(n,m.index);r.setEnd(n,m.index+m[0].length);var s=window.getSelection();s.removeAllRanges();s.addRange(r);
window.Bridge.postMessage(JSON.stringify({type:'probe-select',length:m[0].length}));return;}}
window.Bridge.postMessage(JSON.stringify({type:'probe-select',length:0}));})()"""

    /** الملاحظات المرسومة في الصفحة: علامات عباراتها وشاراتها. */
    private const val MARKS = """(function(){var c=document.getElementById('content');window.Bridge.postMessage(JSON.stringify({type:'probe-notes',
marks:c.querySelectorAll('mark.nt-mark').length,badges:c.querySelectorAll('.nt-badge').length,pending:c.querySelectorAll('mark.nt-pending').length}));})()"""

    /** نقرة على أول فقرة في المعروض، كما ينقرها المستخدم في وضع التعليق. */
    private const val TAP = """(function(){var c=document.getElementById('content');var el=c.querySelector('p[data-line]')||c.querySelector('[data-line]');
if(el){el.scrollIntoView({block:'center'});el.click();}window.Bridge.postMessage(JSON.stringify({type:'probe-tap',found:!!el}));})()"""

    /** شارات التعليقات المرسومة في الصفحة. */
    private const val BADGES = """(function(){var c=document.getElementById('content');window.Bridge.postMessage(JSON.stringify({type:'probe-comments',
badges:c.querySelectorAll('.cm-badge').length,marked:c.querySelectorAll('.cm-has').length}));})()"""

    /** نقرة على أول شارة تعليق: يفتح التطبيق تعليقاتها. */
    private const val TAP_BADGE = """(function(){var b=document.querySelector('#content .cm-badge');if(b)b.click();})()"""

    /** نقاط التغييرات على جانب شريط التمرير، والتي عليها الموضع الحالي. */
    private const val DOTS = """(function(){var s=document.getElementById('change-strip');window.Bridge.postMessage(JSON.stringify({type:'probe-dots',
dots:s?s.querySelectorAll('.cs-dot').length:0,current:s?s.querySelectorAll('.cs-current').length:0}));})()"""

    /** ملف تُنسخ إليه أسطر الفحص أيضاً: التطبيق المثبَّت في ويندوز نافذة بلا طرفية (tools/desktop-smoke.ps1). */
    const val LOG = "REPO_LENS_SMOKE_LOG"

    /**
     * يكتب ما يُكتب إلى الملف ثم إلى الطرفية. البرنامج المثبَّت في ويندوز بلا طرفية، فتفشل الكتابة إليها:
     * لا يمنع ذلك الملف، ولا تُجرَّب الطرفية بعده (فحص 81fb15d: خرج الفحص ناجحاً وملفه فارغ).
     */
    internal class Tee(private val console: OutputStream, private val file: OutputStream) : OutputStream() {
        private var consoleOk = true
        override fun write(b0: Int) { file.write(b0); toConsole { console.write(b0) } }
        override fun write(buf: ByteArray, off: Int, len: Int) { file.write(buf, off, len); toConsole { console.write(buf, off, len) } }
        override fun flush() { file.flush(); toConsole { console.flush() } }
        private inline fun toConsole(f: () -> Unit) {
            if (consoleOk) try { f() } catch (_: IOException) { consoleOk = false }
        }
    }

    /** أسطر الطرفية إلى [log] أيضاً (إن لم يكن فارغاً)، في الفحص وفي التشغيل العادي. */
    fun teeTo(log: String?) {
        if (log.isNullOrBlank()) return
        val file = FileOutputStream(File(log), true)
        System.setOut(PrintStream(Tee(FileOutputStream(FileDescriptor.out), file), true, Charsets.UTF_8))
    }

    fun run(args: List<String>, userBase: File): Int {
        if (args.size < 2) {
            System.err.println("usage: --smoke <git-url-or-dir> <path> [out.png]")
            return 2
        }
        val source = args[0].let { if (File(it).isDirectory) "file://" + File(it).absoluteFile.invariantSeparatorsPath.let { p -> if (p.startsWith("/")) p else "/$p" } else it }
        val path = args[1]
        val shot = args.getOrNull(2)?.let(::File)
        val temp = Files.createTempDirectory("repo-lens-smoke").toFile()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            println("SMOKE uncaught on ${t.name}: $e")
            e.stackTrace.take(8).forEach { println("SMOKE   at $it") }
        }
        thread(isDaemon = true) {
            Thread.sleep(TIMEOUT_MS)
            println("SMOKE timeout after ${TIMEOUT_MS / 1000}s")
            exitProcess(1)
        }
        val started = System.currentTimeMillis()
        val cef = Chromium.init(userBase) { state, percent -> println("Chromium: $state ${if (percent >= 0) "${percent.toInt()}%" else ""}") }
        println("SMOKE chromium ready in ${System.currentTimeMillis() - started} ms")
        // سياسات Chrome مكتوبة حيث دُلّ عليها Chromium، وبيئة Java التي يعمل عليها التطبيق تكفيه (P5.6)
        println("SMOKE policies ${policiesCheck(userBase)}")
        println("SMOKE runtime ${runtimeCheck()}")
        var code = 1
        // 0: الملف، 1: مقارنته بما قبل آخر commit غيّره، 2: كلمة منه بحثاً في النص، ثم سطرها مفتوحاً والبحث فيه جارٍ،
        // 4: تصديره ونسخه ملفاً محلياً، 5: الملف المحلي مرسوماً، 7: الملف ثانيةً تُكتب عليه ملاحظة
        var phase = 0
        var noteId: String? = null
        // آخر ما أبلغت به الصفحة عن شارات التعليقات
        var commentProbe: JsonObject? = null
        var word: String? = null
        application(exitProcessOnExit = false) {
            val model = remember { DesktopModel(temp) }
            val window = remember { arrayOfNulls<java.awt.Window>(1) }
            val viewer = remember {
                lateinit var v: ChromiumViewer
                v = ChromiumViewer(cef, object : ChromiumViewer.Host by model {
                    override fun onMessage(message: JsonObject) {
                        val type = message["type"]?.jsonPrimitive?.contentOrNull
                        if (type != "scroll") println("SMOKE message $type")
                        when (type) {
                            // الملف المطلوب وحده: README يُفتح أولاً حين يُختار المستودع
                            "rendered" -> if ((model.shownPath == path || phase == 5 || phase == 9) && message["token"]?.jsonPrimitive?.intOrNull == v.token) v.run(PROBE)
                            "probe-select" -> println("SMOKE select $message")
                            "probe-comments" -> commentProbe = message
                            "probe-dots" -> println("SMOKE change {\"index\":${v.ui.changeIndex},\"total\":${v.ui.changeTotal},\"dots\":${message["dots"]},\"current\":${message["current"]}}")
                            "probe-notes" -> {
                                val stored = io.github.ehabshweiki.repolens.core.NoteStore(File(temp, "notes.json")).load()
                                val state = noteId?.let { v.ui.noteStates[it] }
                                println("SMOKE notes {\"saved\":${noteId != null},\"stored\":${stored.size},\"state\":\"${state.orEmpty()}\",\"marks\":${message["marks"]},\"badges\":${message["badges"]},\"pending\":${message["pending"]},\"pane\":${v.ui.tappedNotes.isNotEmpty()}}")
                                thread {
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-notes." + out.extension)) } }
                                    // رمز GitHub يُحفظ ويُقرأ: في ويندوز مشفَّراً بـ DPAPI، فلا يُرى نصه في الملف
                                    println("SMOKE vault ${vaultCheck(File(temp, "vault-check.bin"))}")
                                    // تعليق كما يكتبه المستخدم: «تعليق»، ثم النقر على فقرة، ثم نصه و«حفظ»، ثم النقر على شارته
                                    runBlocking(Dispatchers.Main) {
                                        v.ui.tappedNotes = emptyList()
                                        v.setCommentMode(true)
                                    }
                                    Thread.sleep(300)
                                    v.run(TAP)
                                    var waitedC = 0
                                    while (v.ui.selection == null && waitedC < 6000) {
                                        Thread.sleep(100)
                                        waitedC += 100
                                    }
                                    val sel = v.ui.selection
                                    // لوحة الكتابة بجانب العارض والفقرة المختارة، للصورة
                                    Thread.sleep(500)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-composer." + out.extension)) } }
                                    val made = sel?.let {
                                        runBlocking(Dispatchers.Main) {
                                            val repoId = model.location?.repoId
                                            val shownPath = model.shownPath
                                            val c = model.shownCommit
                                            val q = if (repoId != null && shownPath != null && c != null) model.comments.quote(repoId, shownPath, c, it) else null
                                            q?.let { (range, text) ->
                                                model.comments.create(range, text, CommentDraft(null).apply { body = "تعليق من الفحص الآلي" }, emptyList())
                                                    .also { v.setCommentMode(false) }
                                            }
                                        }
                                    }
                                    // تُرسم شارته بعد حفظه (DesktopApp)
                                    waitedC = 0
                                    while (made != null && (commentProbe?.get("badges")?.jsonPrimitive?.intOrNull ?: 0) < 1 && waitedC < 8000) {
                                        v.run(BADGES)
                                        Thread.sleep(300)
                                        waitedC += 300
                                    }
                                    v.run(TAP_BADGE)
                                    waitedC = 0
                                    while (made != null && v.ui.tappedComments.isEmpty() && waitedC < 4000) {
                                        Thread.sleep(100)
                                        waitedC += 100
                                    }
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-comments." + out.extension)) } }
                                    val storedComments = io.github.ehabshweiki.repolens.core.CommentStore(File(temp, "comments.json")).load()
                                    println(
                                        "SMOKE comments {\"selected\":${sel != null},\"line\":${sel?.line ?: 0},\"saved\":${made != null},\"stored\":${storedComments.size}," +
                                            "\"branch\":\"${made?.branch.orEmpty()}\",\"badges\":${commentProbe?.get("badges") ?: 0},\"tapped\":${v.ui.tappedComments.size}}",
                                    )
                                    // صفحة Issue في العارض كما تُقرأ من GitHub (بلا شبكة: محفوظة مسبقاً)
                                    runBlocking(Dispatchers.Main) {
                                        v.ui.tappedNotes = emptyList()
                                        v.ui.tappedComments = emptyList()
                                        val loc = io.github.ehabshweiki.repolens.core.Location.Issue(model.selectedId!!, 7)
                                        model.github.keep(loc, DesktopGitHub.ItemView(item = SMOKE_ISSUE, readAt = System.currentTimeMillis()))
                                        phase = 9
                                        model.navigate(loc)
                                    }
                                }
                            }
                            "error" -> {
                                println("SMOKE error $message")
                                exitApplication()
                            }
                            "probe" -> if (phase == 9) {
                                phase = 10
                                println("SMOKE issue $message")
                                thread {
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-issue." + out.extension)) } }
                                    // التحديث في الخلفية: مستودع صغير يتغيّر بعد استنساخه، فيُفحص ويُخبَر بما تغيّر وتُفتح قائمته
                                    println("SMOKE background ${backgroundCheck(model, temp)}")
                                    Thread.sleep(600)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-update." + out.extension)) } }
                                    // أيقونة منطقة الإشعارات وإشعارها، حيث يدعمها النظام
                                    println("SMOKE tray ${trayCheck()}")
                                    // النقر الأيمن على رابط في العارض، واختصار يُضغط والتركيز فيه، وعرض لوحة يُحفظ (P5.5)
                                    println("SMOKE keys ${keysCheck(model, v, window[0]) { suffix -> shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-$suffix." + out.extension)) } } }}")
                                    SwingUtilities.invokeLater { exitApplication() }
                                }
                            } else if (phase == 0) {
                                println("SMOKE $message")
                                println("SMOKE chromium-prefs ${chromePrefs()}")
                                // كلمة من أول الملف (أربعة أحرف فأكثر) يُبحث عنها في المرحلة 2
                                word = message["text"]?.jsonPrimitive?.contentOrNull?.split(Regex("[^\\p{L}\\p{N}]+"))?.firstOrNull { it.length >= 4 }
                                phase = 1
                                thread {
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, out) } }
                                    SwingUtilities.invokeLater {
                                        model.toggleHistory()
                                        val fc = model.history.firstOrNull { it.commit.parents.isNotEmpty() }
                                        println("SMOKE history ${model.history.size}")
                                        if (fc == null) {
                                            // ملف في commit واحد: لا مقارنة، ويكفي رسمه
                                            code = 0
                                            exitApplication()
                                        } else {
                                            model.historyChanges(fc)
                                        }
                                    }
                                }
                            } else if (phase == 1) {
                                println("SMOKE diff $message")
                                code = 0
                                phase = 2
                                thread {
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-diff." + out.extension)) } }
                                    // التنقّل إلى أول تغيير: العارض يبلّغ موضعه وعدد التغييرات ('change')، ونقاطها على جانب التمرير
                                    SwingUtilities.invokeLater { v.gotoChange(1) }
                                    var w0 = 0
                                    while (v.ui.changeIndex < 0 && w0 < 4000) {
                                        Thread.sleep(100)
                                        w0 += 100
                                    }
                                    v.run(DOTS)
                                    Thread.sleep(300)
                                    val q = word
                                    if (q == null) {
                                        SwingUtilities.invokeLater { exitApplication() }
                                        return@thread
                                    }
                                    SwingUtilities.invokeLater {
                                        model.toggleHistory()
                                        model.searchMode = DesktopModel.SearchMode.TEXT
                                        model.query = q
                                    }
                                    // SearchBox يبحث بعد توقّف قصير عن الكتابة
                                    var waited = 0
                                    while ((model.textFound == null || model.searching) && waited < 20_000) {
                                        Thread.sleep(200)
                                        waited += 200
                                    }
                                    val hits = model.textFound?.hits.orEmpty()
                                    println("SMOKE search ${hits.size} lines in ${model.textFound?.files ?: 0} files")
                                    val hit = hits.firstOrNull { it.path == path }
                                    if (hit == null) {
                                        println("SMOKE search found nothing in $path")
                                        code = 1
                                        SwingUtilities.invokeLater { exitApplication() }
                                    } else {
                                        SwingUtilities.invokeLater {
                                            phase = 3
                                            model.openTextHit(hit)
                                        }
                                    }
                                }
                            } else if (phase == 2) {
                                // المقارنة رُسمت ثانيةً (تغيّر عرضها مع لوحة السجلّ) والبحث جارٍ
                                println("SMOKE diff $message")
                            } else if (phase == 3) {
                                phase = 4
                                // الملف مفتوح من سطر البحث: العارض بلّغ تطابقاته ('found') قبل رسالة الفحص أو معها
                                thread {
                                    Thread.sleep(600)
                                    println("SMOKE find {\"found\":${v.ui.found},\"index\":${v.ui.foundIndex},\"bar\":${v.ui.findOpen},\"line\":${(model.location as? io.github.ehabshweiki.repolens.core.Location.File)?.line}}")
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-find." + out.extension)) } }
                                    // التصدير: الصفحة كاملة من العارض، بطلب سطح المكتب بلا تفاصيل المستودع
                                    val html = runCatching { runBlocking { v.export(model.exportRequest(details = false, layout = null)!!) } }
                                        .onFailure { println("SMOKE export failed: $it") }.getOrNull().orEmpty()
                                    val name = path.substringAfterLast('/')
                                    println("SMOKE export {\"bytes\":${html.toByteArray().size},\"html\":${html.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true)},\"title\":${html.contains("<title>$name")}}")
                                    // ملف محلي بجانبه بنصه نفسه: يُضاف إلى المجلد المفتوح ويُفتح من الملفات المحلية
                                    val text = runCatching { model.readLocal(model.selectedId!!, path) }.getOrNull()
                                    if (text == null) {
                                        println("SMOKE local: cannot read $path")
                                        code = 1
                                        SwingUtilities.invokeLater { exitApplication() }
                                        return@thread
                                    }
                                    val copy = File(temp, "outside/smoke-local." + name.substringAfterLast('.', "md")).apply { parentFile.mkdirs(); writeBytes(text) }
                                    runBlocking(Dispatchers.Main) {
                                        phase = 5
                                        model.goTo(path.substringBeforeLast('/', ""))
                                        model.addLocal(listOf(copy))
                                    }
                                }
                            } else if (phase == 5) {
                                phase = 6
                                println("SMOKE local $message")
                                val loc = model.location as? io.github.ehabshweiki.repolens.core.Location.File
                                thread {
                                    Thread.sleep(300)
                                    runBlocking(Dispatchers.Main) { model.setTreeMode(true) }
                                    val rows = model.tree?.rows(model.treeOpen).orEmpty()
                                    println("SMOKE tree {\"files\":${model.tree?.size ?: 0},\"rows\":${rows.size},\"local\":${rows.any { it.local && it.path == loc?.path }},\"shownLocal\":${loc?.local == true}}")
                                    Thread.sleep(400)
                                    shot?.let { out -> window[0]?.let { w -> capture(w, File(out.parentFile, out.nameWithoutExtension + "-local." + out.extension)) } }
                                    // الملف نفسه ثانيةً: تُكتب عليه ملاحظة
                                    runBlocking(Dispatchers.Main) {
                                        model.setTreeMode(false)
                                        phase = 7
                                        model.open(path)
                                    }
                                }
                            } else if (phase == 7) {
                                phase = 8
                                thread {
                                    Thread.sleep(300)
                                    v.run(SELECT)
                                    // العارض يبلّغ التحديد بعد توقّفه ربع ثانية
                                    var waited = 0
                                    while (v.ui.noteSelection == null && waited < 6000) {
                                        Thread.sleep(100)
                                        waited += 100
                                    }
                                    val sel = v.ui.noteSelection
                                    if (sel == null) {
                                        println("SMOKE notes: the viewer reported no selected phrase")
                                        code = 1
                                        SwingUtilities.invokeLater { exitApplication() }
                                        return@thread
                                    }
                                    // كما يفعل المستخدم: «ملاحظة»، ثم نصها، ثم «حفظ»
                                    val note = runBlocking(Dispatchers.Main) {
                                        model.startNote(sel)?.let(v::holdNoteSelection)
                                        model.noteDraft?.body = "ملاحظة من الفحص الآلي"
                                        model.saveNote()?.also { v.releaseNoteSelection() }
                                    }
                                    noteId = note?.id
                                    // تُرسم بعد حفظها (DesktopApp)، ويبلّغ العارض حالها
                                    waited = 0
                                    while (note != null && v.ui.noteStates[note.id] == null && waited < 8000) {
                                        Thread.sleep(100)
                                        waited += 100
                                    }
                                    // لوحتها مفتوحة كما بعد النقر على العبارة، للصورة
                                    if (note != null) runBlocking(Dispatchers.Main) { v.ui.tappedNotes = listOf(note.id) }
                                    Thread.sleep(300)
                                    v.run(MARKS)
                                }
                            }
                        }
                    }
                })
                v
            }
            Window(onCloseRequest = ::exitApplication, title = APP_TITLE, state = rememberWindowState(size = DpSize(1280.dp, 840.dp))) {
                window[0] = this.window
                DesktopApp(model, viewer)
                LaunchedEffect(Unit) {
                    model.add(source)
                    model.message?.let { println("SMOKE message-bar $it") }
                    println("SMOKE repos ${model.state.repos.map { it.name + "@" + it.branch }}")
                    delay(200)
                    model.goTo(path.substringBeforeLast('/', ""))
                    model.open(path)
                }
            }
        }
        Chromium.dispose()
        temp.deleteRecursively()
        return code
    }

    /** Issue يُرسم في الفحص: عنوانه بحروف لاتينية ليُطابَق في سجلّ ويندوز مهما كان ترميزه. */
    private val SMOKE_ISSUE = io.github.ehabshweiki.repolens.core.GitHubItem(
        number = 7,
        pull = false,
        title = "Smoke issue page",
        body = "نص الـ Issue: **عريض** و`code`.",
        author = "octocat",
        createdAt = 1_700_000_000_000,
        updatedAt = 1_700_000_000_000,
        url = "https://github.com/example/example/issues/7",
        state = io.github.ehabshweiki.repolens.core.ItemState.OPEN,
        comments = 0,
        labels = listOf("docs"),
    )

    /**
     * مستودع صغير يُنشأ ويُستنسخ ثم يتغيّر فيه ملفان، والفحص في الخلفية مفعَّل وقد حان وقته: يبلّغ هل أُخبر
     * بالتغيير، وكم ملفاً، وهل بقي «جديداً»، وهل فتح الإشعار قائمته، وهل سكت الفحص التالي إذ لا جديد.
     */
    fun backgroundCheck(model: DesktopModel, temp: File): String = runCatching {
        val dir = File(temp, "background-origin")
        Git.init().setDirectory(dir).setInitialBranch("main").call().use { g ->
            fun commit(message: String) {
                g.add().addFilepattern(".").call()
                val who = PersonIdent("smoke", "smoke@example.invalid")
                g.commit().setMessage(message).setAuthor(who).setCommitter(who).call()
            }
            File(dir, "README.md").writeText("# تحديث\n\nسطر أول.\n")
            commit("one")
            val url = "file://" + dir.absoluteFile.invariantSeparatorsPath.let { if (it.startsWith("/")) it else "/$it" }
            val id = runBlocking(Dispatchers.Main) {
                model.add(url)
                model.selectedId
            } ?: return "{\"error\":\"not added\"}"
            File(dir, "README.md").writeText("# تحديث\n\nسطر أول معدّل.\n")
            File(dir, "docs").mkdirs()
            File(dir, "docs/new.md").writeText("جديد\n")
            commit("two")
            runBlocking(Dispatchers.Main) {
                fun due() = model.updateState { s ->
                    s.copy(
                        settings = s.settings.copy(background = BackgroundUpdates(enabled = true, everyHours = 1)),
                        repos = s.repos.map { if (it.id == id) it.copy(lastFetchedAt = System.currentTimeMillis() - 2 * BackgroundUpdates.HOUR) else it },
                    )
                }
                due()
                val notice = model.background.check()
                val unseen = model.state.repo(id)?.lastUpdate?.unseen == true
                model.background.openNotice()
                val listed = model.updateFiles?.files?.size ?: 0
                val pane = model.selected?.let { model.github.paneFor(it) } == DesktopGitHub.Pane.UPDATE
                due()
                val again = model.background.check()
                "{\"notice\":${notice?.single?.repoId == id},\"files\":${notice?.files ?: 0},\"unseen\":$unseen,\"listed\":$listed,\"pane\":$pane," +
                    "\"seen\":${model.state.repo(id)?.lastUpdate?.unseen == false},\"again\":${again != null}}"
            }
        }
    }.getOrElse { "{\"error\":\"${it.javaClass.simpleName}\"}" }

    /** أيقونة في منطقة الإشعارات وإشعار منها، كما يفعل التطبيق؛ حيث لا يدعمها النظام يُبلَّغ بذلك وحده. */
    fun trayCheck(): String {
        if (!SystemTray.isSupported()) return "{\"supported\":false}"
        val shown = runCatching {
            val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB).apply {
                createGraphics().run {
                    color = java.awt.Color(0x0B57D0)
                    fillRoundRect(0, 0, 32, 32, 8, 8)
                    dispose()
                }
            }
            val icon = TrayIcon(image, APP_TITLE).apply { isImageAutoSize = true }
            val tray = SystemTray.getSystemTray()
            tray.add(icon)
            val n = UpdateNotice(listOf(RepoChange("smoke", "smoke", UpdateRecord("main", null, "0", 0L, 2, 3, 1, unseen = true))))
            icon.displayMessage(DesktopBackground.title(n), DesktopBackground.text(n), TrayIcon.MessageType.INFO)
            Thread.sleep(800)
            tray.remove(icon)
        }
        return "{\"supported\":true,\"shown\":${shown.isSuccess}}"
    }

    /** رابط يُضاف إلى الصفحة في وسطها، ثم يُنقر بالزر الأيمن عند موضعه ([RIGHT_CLICK])، كما تفعل الفأرة. */
    private const val ADD_LINK = """(function(){var a=document.createElement('a');a.href='https://example.com/smoke';a.textContent='smoke link';
document.getElementById('content').appendChild(a);a.scrollIntoView({block:'center'});window.__smokeLink=a;})()"""

    /** النقر الأيمن على الرابط الذي أضافه [ADD_LINK] (PointerEvent من نوع mouse). */
    private const val RIGHT_CLICK = """(function(){var a=window.__smokeLink;var r=a.getBoundingClientRect();
a.dispatchEvent(new PointerEvent('contextmenu',{bubbles:true,cancelable:true,clientX:Math.round(r.left+4),clientY:Math.round(r.top+4),button:2,pointerType:'mouse'}));})()"""

    /** ينتظر [ok] على خيط الواجهة حتى [ms]. */
    private fun waitFor(ms: Long, ok: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            var done = false
            SwingUtilities.invokeAndWait { done = ok() }
            if (done) return true
            Thread.sleep(100)
        }
        return false
    }

    /**
     * أين دُلّ Chromium على السياسات، وكم منها يُقرأ هناك: من سجلّ ويندوز أو من ملف لينكس.
     */
    fun policiesCheck(base: File): String = runCatching {
        val id = Chromium.policyId
        val windows = System.getProperty("os.name").lowercase().startsWith("windows")
        val read = when {
            id == null -> 0
            windows -> com.sun.jna.platform.win32.Advapi32Util.registryGetValues(com.sun.jna.platform.win32.WinReg.HKEY_CURRENT_USER, id)
                .count { (k, v) -> ChromiumPolicies.VALUES[k]?.let { ChromiumPolicies.registryValue(it) } == v }
            else -> File(id, "managed/${ChromiumPolicies.FILE_NAME}").takeIf { it.isFile }?.readText()
                ?.let { t -> ChromiumPolicies.VALUES.keys.count { "\"$it\"" in t } } ?: 0
        }
        """{"set":${id != null},"windows":$windows,"values":$read,"expected":${ChromiumPolicies.VALUES.size}}"""
    }.getOrElse { """{"error":"${it.javaClass.simpleName}"}""" }

    /**
     * ما طبّقه Chromium من السياسات: قيمة كل تفضيل تضبطه سياسة، و`managed` إن كانت السياسة هي التي ضبطته
     * (لا يقبل التغيير). ويندوز يتجاهل بعض السياسات في جهاز لا تديره مؤسسة.
     */
    fun chromePrefs(): String = runCatching {
        val ctx = org.cef.browser.CefRequestContext.getGlobalContext()
        ChromiumPolicies.PREFS.entries.joinToString(",", "{", "}") { (policy, pref) ->
            val v = if (ctx.hasPreference(pref)) ctx.getPreference(pref) else null
            "\"$policy\":{\"value\":${v?.let { "\"$it\"" } ?: "null"},\"managed\":${!ctx.canSetPreference(pref)}}"
        }
    }.getOrElse { """{"error":"${it.javaClass.simpleName}"}""" }

    /**
     * بيئة Java المقلَّصة في المثبّت (P5.6) فيها ما يُحمَّل بالاسم فلا يراه jdeps: التواريخ بالعربية
     * (jdk.localedata)، وترميز ويندوز العربي (jdk.charsets)، وTLS إلى GitHub (jdk.crypto.ec). [tls] يتصل
     * بـ api.github.com: أي ردّ منه يعني أن المصافحة تمّت.
     */
    fun runtimeCheck(): String {
        val modules = ModuleLayer.boot().modules().size
        val date = java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.LONG)
            .withLocale(java.util.Locale.forLanguageTag("ar")).format(java.time.LocalDate.of(2026, 1, 15))
        val arabic = date.any { it in '\u0621'..'\u064A' }
        val cp1256 = java.nio.charset.Charset.isSupported("windows-1256")
        val tls = runCatching {
            val c = java.net.URI("https://api.github.com/zen").toURL().openConnection() as javax.net.ssl.HttpsURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "repo-lens-rtl-smoke")
            try { c.responseCode } finally { c.disconnect() }
        }
        // نقل PATCH (JdkTransport) فوق java.net.http: غيابه أسقط 0.3.5 عند التشغيل
        val http = ModuleLayer.boot().findModule("java.net.http").isPresent
        val runtime = System.getProperty("java.home").replace('\\', '/').substringAfterLast("/")
        return """{"java":"${System.getProperty("java.version")}","home":"$runtime","modules":$modules,"arabicDates":$arabic,""" +
            """"cp1256":$cp1256,"http":$http,"tls":${tls.isSuccess},"status":${tls.getOrNull() ?: 0}""" +
            (tls.exceptionOrNull()?.let { ""","error":"${it.javaClass.simpleName}"""" } ?: "") + "}"
    }

    /**
     * النقر الأيمن على رابط في العارض يفتح قائمته عند موضعه، و«نسخ الرابط» منها ينسخه؛ وCtrl+= ثم Ctrl+0
     * يُضغطان بعد نقرة في العارض فيكبر الخط ثم يعود (عبر معالج مفاتيح Chromium)؛ وعرض الشريط الجانبي يُسحب فيُحفظ في
     * layout.json. [shot] يصوّر النافذة والقائمة مفتوحة. لا يُستدعى من خيط الواجهة.
     */
    fun keysCheck(model: DesktopModel, viewer: ChromiumViewer, window: java.awt.Window?, shot: (String) -> Unit): String = runCatching {
        // النافذة قبل فتح قائمة وبعده (P5.10): القائمة تظهر فوق العارض (inside) ولا تخفي باقي الواجهة (outside)
        SwingUtilities.invokeAndWait { viewer.run(ADD_LINK) }
        Thread.sleep(600)
        val plain = window?.let(::grab)
        // مكان العارض يُقاس قبل فتح القائمة: يُخفى ما دامت مفتوحة
        var inViewer: Rectangle? = null
        SwingUtilities.invokeAndWait {
            val c = viewer.component
            if (window != null && c.isShowing) inViewer = Rectangle(SwingUtilities.convertPoint(c, 0, 0, window), c.size)
        }
        SwingUtilities.invokeAndWait { viewer.run(RIGHT_CLICK) }
        val menu = waitFor(5000) { model.linkMenu != null }
        var m: LinkMenu? = null
        SwingUtilities.invokeAndWait { m = model.linkMenu }
        var outside = -1.0
        var inside = -1.0
        if (menu) {
            Thread.sleep(500)
            shot("menu")
            val after = window?.let(::grab)
            if (plain != null && after != null) {
                outside = changedOutside(plain, after, inViewer)
                inViewer?.let { r -> inside = changedOutside(plain.getSubimage(r.x, r.y, r.width, r.height), after.getSubimage(r.x, r.y, r.width, r.height), null) }
            }
        }
        val copied = m?.let { lm ->
            SwingUtilities.invokeAndWait { model.linkAction(lm, LinkAction.COPY_LINK) }
            Thread.sleep(200)
            runCatching { Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as String }.getOrNull() == "https://example.com/smoke"
        } == true
        // أُغلقت القائمة: يعود العارض نفسه إلى مكانه
        val restored = inViewer != null && waitFor(3000) {
            val c = viewer.component
            OpenPopups.count == 0 && c.isShowing && SwingUtilities.convertPoint(c, 0, 0, window) == inViewer?.location
        }
        // الاختصار والتركيز في العارض: نقرة حقيقية في الصفحة ثم Ctrl+= وCtrl+0 من لوحة مفاتيح النظام (Robot)،
        // فتمرّ بمعالج مفاتيح Chromium إلى الواجهة. via: من أين وصل الاختصار (chromium، أو compose إن بقي التركيز فيها)
        var before = 0
        var at: java.awt.Point? = null
        SwingUtilities.invokeAndWait {
            before = model.state.settings.fontSize
            val c = viewer.component
            // أسفل العارض قرب يساره: لا رابط هناك عادةً
            at = c.locationOnScreen.let { java.awt.Point(it.x + c.width / 4, it.y + c.height - 40) }
        }
        val robot = Robot().apply { autoDelay = 40 }
        fun press(vararg keys: Int) {
            keys.forEach(robot::keyPress)
            keys.reversed().forEach(robot::keyRelease)
        }
        at?.let { p ->
            robot.mouseMove(p.x, p.y)
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK)
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
        }
        Thread.sleep(400)
        press(KeyEvent.VK_CONTROL, KeyEvent.VK_EQUALS)
        val zoomIn = waitFor(3000) { model.state.settings.fontSize == before + 1 }
        val via = if (viewer.lastShortcut == Shortcut.ZOOM_IN) "chromium" else if (zoomIn) "compose" else ""
        press(KeyEvent.VK_CONTROL, KeyEvent.VK_0)
        val reset = zoomIn && waitFor(3000) { model.state.settings.fontSize == Shortcuts.FONT_DEFAULT }
        // عرض الشريط الجانبي: سحب 60 نحو العارض في الواجهة العربية، ثم يُقرأ من الملف
        SwingUtilities.invokeAndWait {
            model.resize(Panel.SIDEBAR, -60f, rtl = true)
            model.saveLayout()
        }
        val kept = DesktopLayoutStore(File(model.base, "layout.json")).load().width(Panel.SIDEBAR)
        "{\"menu\":$menu,\"outside\":${"%.3f".format(java.util.Locale.ROOT, outside)},\"inside\":${"%.3f".format(java.util.Locale.ROOT, inside)},\"restored\":$restored,\"x\":${m?.x ?: 0},\"y\":${m?.y ?: 0},\"actions\":\"${m?.actions?.joinToString(",").orEmpty()}\",\"copied\":$copied," +
            "\"zoomIn\":$zoomIn,\"reset\":$reset,\"via\":\"$via\",\"sidebar\":${kept.toInt()}}"
    }.getOrElse { "{\"error\":\"${it.javaClass.simpleName}: ${it.message}\"}" }

    /** يحفظ رمزاً تجريبياً ثم يقرؤه، ويبلّغ هل ظهر نصه في الملف وهل التشفير تشفير ويندوز. */
    fun vaultCheck(file: File): String {
        val secret = "smoke-token-" + System.nanoTime()
        val vault = DesktopVault(file)
        val back = runCatching {
            vault.save(secret)
            vault.load()
        }.getOrElse { e -> return "{\"error\":\"${e.javaClass.simpleName}\"}" }
        val plain = String(file.readBytes(), Charsets.ISO_8859_1).contains(secret)
        vault.clear()
        return "{\"roundTrip\":${back == secret},\"plain\":$plain,\"windows\":${DesktopVault.isWindows()},\"cleared\":${!file.exists()}}"
    }

    /** صورة النافذة كما تُرى على الشاشة (مع العارض، وهو نافذة أصلية). */
    private fun grab(window: java.awt.Window): BufferedImage = Robot().createScreenCapture(Rectangle(window.locationOnScreen, window.size))

    /**
     * نسبة ما تغيّر لونه بوضوح بين صورتين للنافذة خارج [skip] (العارض، حيث القائمة): قرب الصفر إن بقيت الواجهة
     * كما هي، وقرب الواحد إن اختفت. عيّنة كل 4 نقاط.
     */
    fun changedOutside(a: BufferedImage, b: BufferedImage, skip: Rectangle?): Double {
        var seen = 0
        var changed = 0
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        for (y in 0 until h step 4) for (x in 0 until w step 4) {
            if (skip != null && skip.contains(x, y)) continue
            val p = a.getRGB(x, y)
            val q = b.getRGB(x, y)
            val d = Math.abs((p shr 16 and 255) - (q shr 16 and 255)) + Math.abs((p shr 8 and 255) - (q shr 8 and 255)) + Math.abs((p and 255) - (q and 255))
            seen++
            if (d > 60) changed++
        }
        return if (seen == 0) 0.0 else changed.toDouble() / seen
    }

    private fun capture(window: java.awt.Window, out: File) {
        val r = Rectangle(window.locationOnScreen, window.size)
        out.absoluteFile.parentFile?.mkdirs()
        ImageIO.write(Robot().createScreenCapture(r), "png", out)
        println("SMOKE screenshot ${out.absolutePath}")
    }
}
