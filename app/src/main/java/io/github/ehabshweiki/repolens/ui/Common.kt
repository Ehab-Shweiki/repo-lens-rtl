@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.ehabshweiki.repolens.ui

import android.text.format.DateUtils
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.ehabshweiki.repolens.AppViewModel
import io.github.ehabshweiki.repolens.core.CommitInfo
import io.github.ehabshweiki.repolens.core.CompareInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import io.github.ehabshweiki.repolens.core.BarFit
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.EntryKind
import io.github.ehabshweiki.repolens.core.FileKinds
import io.github.ehabshweiki.repolens.core.FilesCompareInfo
import io.github.ehabshweiki.repolens.core.Location

/** التقدّم في سجلّ التبويب بعد الرجوع: تضعه الشاشة الرئيسية، فيظهر زره في شريط كل شاشة. */
class Forward(val enabled: Boolean, val go: () -> Unit)

val LocalForward = staticCompositionLocalOf { Forward(false) {} }

/** فتح الإعدادات من أي شاشة: تضعه الشاشة الرئيسية (P4.32). */
val LocalOpenSettings = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * عنصر «الإعدادات» في آخر قائمة ⋮ لكل شاشة (P4.32): يفتحها على تبويب العرض (أو آخر تبويب فُتح)، والرجوع
 * منها يعود إلى الشاشة نفسها.
 */
@Composable
fun SettingsMenuItem(divider: Boolean = true, close: () -> Unit) {
    val open = LocalOpenSettings.current
    if (divider) HorizontalDivider()
    DropdownMenuItem(
        text = { Text(stringResource(R.string.settings)) },
        leadingIcon = { Icon(Icons.Outlined.Settings, null) },
        onClick = { close(); open() },
    )
}

/** قائمة ⋮ لشاشة لا قائمة لها غير الإعدادات (التغييرات، التعليقات، إضافة مستودع). */
@Composable
fun SettingsOnlyMenu() {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) { SettingsMenuItem(divider = false) { open = false } }
    }
}

/** عدد التبويبات في مربع، كما في المتصفحات. */
@Composable
fun TabsButton(count: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Box(
            Modifier
                .size(22.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (count > 99) ":D" else count.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * كم زرّاً يتسع له شريط الشاشة لأزرارها هي (P4.54)، بعد الرجوع والتقدّم والتبويبات وأقلّ ما يُترك
 * للعنوان. يضعه [ScreenScaffold]؛ وتقرؤه [BarActions] والشاشات التي تنقل أزرارها إلى ⋮ بنفسها.
 */
val LocalBarSlots = compositionLocalOf { Int.MAX_VALUE }

/** زرّ في الشريط العلوي، يُنقل إلى ⋮ باسمه ورمزه حين لا يتسع له الشريط (P4.54). */
class BarAction(
    val icon: ImageVector,
    val label: String,
    /** عدد على الزرّ (كالتعليقات التي لم تُرسل)، ويُجمع على ⋮ إن نُقل إليها. */
    val badge: Int = 0,
    /** مكانه ⋮ دائماً (كتغيير اسم المجلد). */
    val inMenu: Boolean = false,
    /** خط فاصل فوقه في ⋮. */
    val divider: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * أزرار الشاشة في شريطها، الأهم أولاً: ما يتسع منها في [LocalBarSlots] يظهر، والباقي في ⋮ بأسمائه ورموزه،
 * فلا يدخل الشريط في زرّ الرجوع في هاتف ضيّق (P4.54). [reserved]: أزرار للشاشة قبلها لا تنتقل (كالفرز).
 */
@Composable
fun BarActions(items: List<BarAction>, reserved: Int = 0) {
    val free = (LocalBarSlots.current - reserved).coerceAtLeast(0)
    val onBar = items.filter { !it.inMenu }
    val n = BarFit.shown(onBar.size, free, menu = items.any { it.inMenu })
    val menu = onBar.drop(n) + items.filter { it.inMenu }
    for (a in onBar.take(n)) BarButton(a)
    if (menu.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { BadgedIcon(Icons.Filled.MoreVert, stringResource(R.string.more), menu.sumOf { it.badge }) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            menu.forEachIndexed { i, a ->
                if (a.divider && i > 0) HorizontalDivider()
                MenuIconItem(a.label, a.icon, a.badge, a.enabled) { open = false; a.onClick() }
            }
        }
    }
}

/** الزرّ في الشريط، بعدده إن كان. */
@Composable
fun BarButton(a: BarAction) {
    IconButton(onClick = a.onClick, enabled = a.enabled) { BadgedIcon(a.icon, a.label, a.badge) }
}

@Composable
private fun BadgedIcon(icon: ImageVector, label: String, badge: Int) {
    if (badge > 0) BadgedBox(badge = { Badge { Text(badge.toString()) } }) { Icon(icon, label) } else Icon(icon, label)
}

/** عنصر قائمة برمزه في أوله كبقية قوائم الشاشات، وعدده بعد اسمه إن كان. */
@Composable
fun MenuIconItem(text: String, icon: ImageVector, badge: Int = 0, enabled: Boolean = true, onClick: () -> Unit) {
    val label: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text)
            if (badge > 0) {
                Spacer(Modifier.width(8.dp))
                Badge { Text(badge.toString()) }
            }
        }
    }
    DropdownMenuItem(text = label, leadingIcon = { Icon(icon, null) }, enabled = enabled, onClick = onClick)
}

/** هيكل كل شاشة: شريط علوي فيه الرجوع وعدد التبويبات وأدوات الشاشة. */
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    canGoBack: Boolean,
    onBack: () -> Unit,
    tabCount: Int,
    onShowTabs: () -> Unit,
    busy: Boolean = false,
    progress: Float? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    /** المحتوى يتقلّص فوق لوحة المفاتيح (لشاشة فيها حقول كتابة أسفلها). */
    avoidKeyboard: Boolean = false,
    /** ما يُعرض كاملاً عند لمس العنوان (عنوانه مقصوص في هاتف ضيّق): اسم → قيمة، كالمسار والـ commit ورسالته. */
    details: List<Pair<String, String>> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) {
    var showDetails by remember { mutableStateOf(false) }
    if (showDetails) TitleDetails(title, subtitle, details) { showDetails = false }
    val forward = LocalForward.current
    val backShown = canGoBack || forward.enabled
    // أماكن أزرار الشاشة بعد الرجوع والتقدّم والتبويبات (P4.54): ما لا يتسع منها ينتقل إلى ⋮
    val slots = BarFit.slots(LocalConfiguration.current.screenWidthDp, fixedButtons = (if (backShown) 1 else 0) + (if (forward.enabled) 1 else 0) + 1)
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(Modifier.clickable { showDetails = true }) {
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                            if (!subtitle.isNullOrEmpty()) {
                                Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    navigationIcon = {
                        // التقدّم يظهر بعد الرجوع وحده، كما في المتصفح؛ والرجوع معه ولو لم يبقَ خلفه شيء
                        Row {
                            if (backShown) {
                                IconButton(onClick = onBack, enabled = canGoBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                            }
                            if (forward.enabled) {
                                IconButton(onClick = forward.go) { Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.forward)) }
                            }
                        }
                    },
                    actions = {
                        CompositionLocalProvider(LocalBarSlots provides slots) { actions() }
                        TabsButton(tabCount, onShowTabs)
                    },
                )
                when {
                    progress != null -> LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        floatingActionButton = floatingActionButton,
    ) { padding ->
        // الحواف التي أخذها الهيكل تُحسب مستهلَكة، فلا يضيف imePadding ارتفاع شريط التنقل مرة ثانية
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().then(if (avoidKeyboard) Modifier.imePadding() else Modifier), content = content)
    }
}

/** العنوان والعنوان الفرعي كاملين، ثم التفاصيل؛ النص قابل للتحديد والنسخ. */
@Composable
internal fun TitleDetails(title: String, subtitle: String?, details: List<Pair<String, String>>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // لمس رأس التوصيف يطويه، كما يفتحه لمس العنوان في الشاشة
        title = {
            Row(Modifier.fillMaxWidth().clickable(onClick = onDismiss), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.close))
            }
        },
        text = {
            SelectionContainer {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // التفاصيل تبدأ بما يخصّ المعروض (P4.40): العنوان الفرعي العام («مقارنة مع…») لا يتكرر فوقها
                    if (!subtitle.isNullOrEmpty() && details.isEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                    for ((name, value) in details) {
                        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp))
                        Text(value, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/**
 * تفاصيل commit للعرض الكامل، بالترتيب الذي طلبه المالك (P4.40):
 * - مقارنة مع [compareRev]: النسختان المقارَنتان أولاً، المدى «‎#12 abc1234 → #15 def5678» وما بينهما إن
 *   زاد عن صفر؛ ثم المستودع [repoName]، ثم [rest] (المسار)، ثم النسخة القديمة والجديدة كلٌّ بمعرّفها
 *   وعنوانها ([CompareInfo])، ثم مؤلف الأحدث ووقته ورسالته.
 * - نسخة واحدة: المستودع، ثم [rest]، ثم الـ commit بمعرّفه الطويل والقصير، ورقمه التراكمي على الفرع
 *   [branch]، ثم مؤلفه ووقته ورسالته.
 * - مقارنة ملفين مختلفين [files] (P4.42)، بترتيب يقارب مقارنة نسختين: الملفان «قديم → جديد» ومعهما المدى
 *   إن اختلفت نسختاهما، ثم المستودع، ثم الملف القديم بمساره ونسخته والجديد كذلك ([FilesCompareInfo])، ثم
 *   مؤلف الأحدث ووقته ورسالته (أو الجهة غير المحلية وحدها).
 * تُقرأ من المستودع مرة لكل نسخة؛ قبل ذلك، أو بلا commit، يظهر المستودع و[rest] وحدهما.
 */
@Composable
fun commitDetails(
    vm: AppViewModel,
    repoId: String,
    rev: String?,
    repoName: String,
    rest: List<Pair<String, String>> = emptyList(),
    compareRev: String? = null,
    branch: String? = null,
    files: Location.Diff? = null,
): List<Pair<String, String>> {
    val repoLabel = stringResource(R.string.detail_repo)
    val commitLabel = stringResource(R.string.detail_commit)
    val messageLabel = stringResource(R.string.detail_message)
    val authorLabel = stringResource(R.string.detail_author)
    val dateLabel = stringResource(R.string.detail_date)
    val numberLabel = stringResource(R.string.detail_number)
    val versionsLabel = stringResource(R.string.detail_versions)
    val oldLabel = stringResource(R.string.detail_old)
    val newLabel = stringResource(R.string.detail_new)
    val newerMessageLabel = stringResource(R.string.detail_newer_message)
    val date = { t: Long -> java.text.DateFormat.getDateTimeInstance().format(java.util.Date(t * 1000)) }
    if (files != null) {
        val localLabel = stringResource(R.string.local_short)
        val read by produceState<FilesCompareInfo?>(null, repoId, files, branch) {
            value = withContext(Dispatchers.IO) {
                val git = vm.repos.get(repoId) ?: return@withContext null
                runCatching { FilesCompareInfo.read(git, files, branch ?: "HEAD") }.getOrNull()
            }
        }
        val fi = read ?: FilesCompareInfo.unread(files)
        val cmp = fi.compare
        val between = cmp?.between?.takeIf { it > 0 }?.let { stringResource(R.string.commits_between_short, it) }
        val out = ArrayList<Pair<String, String>>()
        out += stringResource(R.string.detail_files) to listOfNotNull(fi.names, cmp?.range, between).joinToString("  ·  ")
        out += repoLabel to repoName
        out += rest
        out += stringResource(R.string.detail_old_file) to fi.baseLine(localLabel)
        out += stringResource(R.string.detail_new_file) to fi.headLine(localLabel)
        fi.newer?.let { n ->
            out += authorLabel to n.authorName
            out += dateLabel to date(n.time)
            out += (if (fi.twoVersions) newerMessageLabel else messageLabel) to n.fullMessage.trim()
        }
        return out
    }
    class Loaded(val info: CommitInfo?, val compare: CompareInfo?, val number: Pair<Int, Int>?)
    val loaded by produceState<Loaded?>(null, repoId, rev, compareRev, branch) {
        value = if (rev == null) null else withContext(Dispatchers.IO) {
            val git = vm.repos.get(repoId) ?: return@withContext null
            Loaded(
                git.commit(rev),
                compareRev?.let { CompareInfo.read(git, it, rev, branch) },
                // في استنساخ سطحي يبدأ العدّ من حدّه فيكون الرقم مضلِّلاً، فلا يُذكر
                if (branch == null || git.isShallow) null else git.commitNumber(branch, rev),
            )
        }
    }
    val head = listOf(repoLabel to repoName)
    val l = loaded ?: return head + rest
    val c = l.info ?: return head + rest
    val out = ArrayList<Pair<String, String>>()
    val cmp = l.compare
    if (cmp != null) {
        val between = cmp.between?.takeIf { it > 0 }?.let { stringResource(R.string.commits_between_short, it) }
        out += versionsLabel to listOfNotNull(cmp.range, between).joinToString("  ·  ")
        out += head
        out += rest
        out += oldLabel to cmp.line(cmp.base)
        out += newLabel to cmp.line(cmp.head)
        out += authorLabel to cmp.newer.authorName
        out += dateLabel to date(cmp.newer.time)
        out += newerMessageLabel to cmp.newer.fullMessage.trim()
        return out
    }
    out += head
    out += rest
    out += commitLabel to c.id + "  (" + c.shortId + ")"
    l.number?.let { (n, total) -> out += numberLabel to stringResource(R.string.detail_number_value, n, total) }
    out += authorLabel to c.authorName
    out += dateLabel to date(c.time)
    out += messageLabel to c.fullMessage.trim()
    return out
}

@Composable
fun relativeTime(millis: Long): String {
    val now = System.currentTimeMillis()
    if (now - millis in 0 until DateUtils.MINUTE_IN_MILLIS) return stringResource(R.string.just_now)
    return DateUtils.getRelativeTimeSpanString(millis, now, DateUtils.MINUTE_IN_MILLIS).toString()
}

/**
 * يجمع أجزاءً مختلطة الاتجاه (اسم، وقت عربي، معرّف commit) بفاصل «·». يحيط كل جزء بعلامة اتجاه
 * توافق أول حرف قوي فيه (LRM/RLM)، حتى لا تلتصق أرقام المعرّف بالنص العربي المجاور فتنقسم.
 * علامات العزل FSI/PDI أنسب نظرياً لكن محرك النصوص في Android 9 وما قبله لا يدعمها.
 * اتجاه السطر يتبع أول جزء فيه (لا علامة على مستوى السطر: Android 9 يقصّ أول حرف عند اختصار
 * سطر RTL أغلبه لاتيني).
 */
fun joinParts(vararg parts: String?): String =
    parts.filter { !it.isNullOrEmpty() }.joinToString(" · ") { p -> dirMark(p!!).let { it + p + it } }

private const val LRM = "\u200E"
private const val RLM = "\u200F"

private fun dirMark(text: String): String {
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return LRM
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return RLM
        }
    }
    return LRM // أرقام ومعرّفات بلا حروف قوية تبقى من اليسار إلى اليمين
}

fun shortSha(sha: String?): String = sha?.take(7).orEmpty()

/**
 * نص يُقصّ بـ «…» إن لم يتسع في [maxLines] سطراً، ولمسه حينئذ يعرضه كاملاً، ولمسه ثانيةً يطويه (P4.53).
 * نص لم يُقصّ لا يُلمس، فلا يأخذ اللمس مما تحته. [modifier] بعد اللمس، فتلمس الخلفية والحواشي كلها.
 */
@Composable
fun FoldText(
    text: String,
    maxLines: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    fontFamily: FontFamily? = null,
) {
    var open by remember(text) { mutableStateOf(false) }
    var cut by remember(text) { mutableStateOf(false) }
    val label = stringResource(if (open) R.string.text_fold else R.string.text_unfold)
    Text(
        text,
        maxLines = if (open) Int.MAX_VALUE else maxLines,
        overflow = TextOverflow.Ellipsis,
        style = style,
        color = color,
        fontFamily = fontFamily,
        onTextLayout = { r -> if (!open) cut = r.hasVisualOverflow || (r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)) },
        modifier = (if (cut || open) Modifier.clickable(onClickLabel = label) { open = !open } else Modifier).then(modifier),
    )
}

fun entryIcon(name: String, kind: EntryKind): ImageVector = when (kind) {
    EntryKind.DIR -> Icons.Filled.Folder
    EntryKind.SUBMODULE -> Icons.Outlined.Inventory2
    EntryKind.SYMLINK -> Icons.Outlined.Link
    EntryKind.FILE -> fileIcon(name)
}

fun fileIcon(name: String): ImageVector = when {
    FileKinds.isMarkdown(name) -> Icons.AutoMirrored.Outlined.Article
    FileKinds.mimeType(name).startsWith("image/") -> Icons.Outlined.Image
    FileKinds.extension(name) in setOf("txt", "") -> Icons.Outlined.Description
    else -> Icons.Outlined.Code
}

fun baseName(path: String): String = path.substringAfterLast('/')

/**
 * حالة قائمة الموضع المفتوح في التبويب (مجلد، سجلّ، نتائج بحث، مستودعات): تبدأ حيث تُركت قبل فتح ما
 * بعده، فيعود الرجوع إليها حيث كانت (P4.27). [key] يفرّق قائمتين في موضع واحد (المجلد ونتائج البحث فيه)،
 * و[restore] = false يبدأ القائمة من أولها (نتائج بحث جديدة).
 */
@Composable
fun rememberEntryList(env: ScreenEnv, key: String = "", restore: Boolean = true): LazyListState {
    val tab = env.tab
    val entry = tab.current
    val state = remember(tab.id, tab.index, entry.location, key) {
        if (restore) LazyListState(entry.listIndex, entry.listOffset) else LazyListState()
    }
    LaunchedEffect(state) {
        // قائمة تأتي عناصرها بعد ظهورها (تُقرأ من القرص أو من GitHub) لا تبلغ موضعها من أول رسم:
        // يُنتظر وصول عناصرها، ثم يُعاد إليه. ولا يُكتب موضعها قبل ذلك كي لا يضيع المحفوظ
        if (restore && entry.listIndex > 0) {
            withTimeoutOrNull(RESTORE_WAIT_MS) { snapshotFlow { state.layoutInfo.totalItemsCount }.first { it > entry.listIndex } }
            if (state.firstVisibleItemIndex != entry.listIndex && state.layoutInfo.totalItemsCount > entry.listIndex) {
                state.scrollToItem(entry.listIndex, entry.listOffset)
            }
        }
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (first, offset) -> env.vm.setList(tab.id, tab.index, first, offset) }
    }
    return state
}

/** أقصى ما يُنتظر لعناصر قائمة كي يُعاد إلى موضعها المحفوظ. */
private const val RESTORE_WAIT_MS = 3_000L
