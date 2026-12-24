package io.github.ehabshweiki.repolens

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.ehabshweiki.repolens.background.UpdateNotifications
import io.github.ehabshweiki.repolens.core.AppLanguage
import io.github.ehabshweiki.repolens.core.GitRepo
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.ThemeMode
import io.github.ehabshweiki.repolens.ui.RepoLensTheme
import io.github.ehabshweiki.repolens.ui.MainScreen
import io.github.ehabshweiki.repolens.web.ViewerWebView
import io.github.ehabshweiki.repolens.web.WebViewPool
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private lateinit var pool: WebViewPool

    private val host = object : ViewerWebView.Host {
        override fun repoForId(id: String): GitRepo? = vm.repoForViewer(id)
        override fun readLocal(repoId: String, path: String, version: Int?): ByteArray? = vm.readLocal(repoId, path, version)
        override fun onLink(tabId: String, target: JSONObject, longPress: Boolean) = vm.openLink(tabId, target, longPress)
        override fun onScroll(tabId: String, y: Int) = vm.setScroll(tabId, y)
        override fun onBrokenAnchor(tabId: String, anchor: String) = vm.brokenAnchor(anchor)
        override fun onTableWidths(tabId: String, path: String, key: String, widths: List<Float?>) =
            vm.setTableWidths(tabId, path, key, widths)
    }

    /** اللغة التي بُني بها هذا النشاط (P4.48): اختيار غيرها يعيد بناءه بها. */
    private var applied: AppLanguage = AppLanguage.SYSTEM

    override fun attachBaseContext(newBase: Context) {
        applied = AppLocale.saved(newBase)
        super.attachBaseContext(AppLocale.wrap(newBase, applied))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        DebugHooks.onIntent(this, intent)
        pool = WebViewPool(this, host)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val state by vm.state.collectAsState()
            val theme = state.settings.theme
            // لغة أخرى اختيرت في الإعدادات: يُعاد بناء النشاط بها، والتبويبات والحالة باقية في النموذج
            val language = state.settings.language
            LaunchedEffect(language) { if (language != applied) recreate() }
            val systemDark = isSystemInDarkTheme()
            val dark = when (theme) { ThemeMode.SYSTEM -> systemDark; ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
            // لون أيقونات شريطَي النظام يتبع السمة المختارة لا سمة النظام
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            RepoLensTheme(theme) { MainScreen(vm, pool) }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.external.collect { openExternal(it) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        DebugHooks.onIntent(this, intent)
        handleIntent(intent)
    }

    /**
     * رابط مستودع وصل بالمشاركة من تطبيق آخر: تُفتح شاشة الإضافة معبّأة به. أو ضغطة على إشعار التحديث.
     * أو ملف فُتح بالتطبيق من مدير الملفات أو من تنزيل في المتصفح، أو شوركَ معه، أو نصّ شوركَ بلا رابط
     * مستودع: يُعرض ملفاً مفتوحاً من خارج التطبيق (P4.51).
     */
    private fun handleIntent(intent: Intent?) {
        // إشعار التحديث في الخلفية: تغييرات المستودع، أو الصفحة الرئيسية لأكثر من مستودع
        if (intent?.action == UpdateNotifications.ACTION_OPEN) {
            vm.openFromNotification(intent.getStringExtra(UpdateNotifications.EXTRA_REPO))
            return
        }
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { vm.openExternal(it, intent.type) }
            return
        }
        if (intent?.action != Intent.ACTION_SEND) return
        sharedStream(intent)?.let {
            vm.openExternal(it, intent.type)
            return
        }
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val url = Regex("""((?:https?|git)://\S+|git@\S+)""").find(text)?.value
        if (url == null) {
            vm.openSharedText(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
            return
        }
        vm.addRepoPrefill.value = url
        val at = vm.activeTab?.location
        if (at != Location.AddRepo) vm.navigate(Location.AddRepo, newTab = at != Location.Home)
    }

    @Suppress("DEPRECATION")
    private fun sharedStream(intent: Intent): Uri? =
        if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri

    /**
     * الرجوع والتقدّم من لوحة المفاتيح والفأرة، كما في المتصفح: Alt+← وAlt+→، وزر التقدّم الجانبي
     * في الفأرة (KEYCODE_FORWARD؛ زر الرجوع يصل رجوعاً عادياً). قبل أن يأخذ العارض المفاتيح.
     * الدالة عامة في Activity؛ ComponentActivity يعلّم نسخته منها للمكتبة وحدها، فينبّه lint
     * على استدعاء super خطأً، والاستدعاء نفسه هو ما يفعله أي نشاط.
     */
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val tab = vm.activeTab
            val alt = event.isAltPressed && !event.isCtrlPressed && !event.isShiftPressed
            val forward = event.keyCode == KeyEvent.KEYCODE_FORWARD || (alt && event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)
            val back = alt && event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
            if (forward && tab?.canGoForward == true) {
                vm.forward()
                return true
            }
            if (back && tab?.canGoBack == true) {
                vm.back()
                return true
            }
        }
        vm.touched()
        return super.dispatchKeyEvent(event)
    }

    /** كل لمسة تقول إن المستخدم يقرأ: وقت القراءة المبلَّغ إلى TaskLens يقف بعد سكون (P4.53). */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        vm.touched()
        return super.dispatchTouchEvent(event)
    }

    override fun onResume() {
        super.onResume()
        vm.setForeground(true)
    }

    override fun onPause() {
        vm.setForeground(false)
        super.onPause()
    }

    private fun openExternal(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: ActivityNotFoundException) {
            // لا يوجد تطبيق يفتح الرابط
        }
    }

    override fun onStop() {
        super.onStop()
        vm.saveNow()
    }

    override fun onDestroy() {
        pool.destroyAll()
        super.onDestroy()
    }
}
