package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * موضع داخل التطبيق (كصفحة في متصفح). لكل تبويب سجلّ من المواضع يُرجع إليها بزر الرجوع.
 * rev = null يعني «آخر نسخة من الفرع الحالي»، فيبقى الموضع صالحاً بعد التحديث.
 */
@Serializable
sealed interface Location {
    val repoId: String? get() = null

    @Serializable
    @SerialName("home")
    data object Home : Location

    @Serializable
    @SerialName("settings")
    data object Settings : Location

    /** إضافة مستودع: برابط، أو من مستودعات حساب GitHub. */
    @Serializable
    @SerialName("add")
    data object AddRepo : Location

    /** مجلد من مجلدات المستودعات في الصفحة الرئيسية: مستودعاته وحدها. */
    @Serializable
    @SerialName("folder")
    data class Folder(val folderId: String) : Location

    /** تعليقات المستخدم المحفوظة على الجهاز، من كل المستودعات. */
    @Serializable
    @SerialName("comments")
    data object Comments : Location

    @Serializable
    @SerialName("dir")
    data class Dir(
        override val repoId: String,
        val path: String = "",
        val rev: String? = null,
        /** تُعلَّم فيه الملفات المضافة والمعدّلة والمحذوفة مقارنةً بالنسخة [base] (null: لا أصل، فكلها مضافة). */
        val mark: Boolean = false,
        val base: String? = null,
        /** بحث كان مفتوحاً حين فُتحت منه نتيجة: يعود مفتوحاً بنصه ووضعه عند الرجوع. */
        val search: String? = null,
        val searchInText: Boolean = false,
    ) : Location

    @Serializable
    @SerialName("file")
    data class File(
        override val repoId: String,
        val path: String,
        val rev: String? = null,
        val anchor: String? = null,
        val line: Int? = null,
        val lineEnd: Int? = null,
        /** عرض مصدر ملف Markdown كنص ملوّن بدل عرضه منسّقاً. */
        val asSource: Boolean = false,
        /** نص بحث فُتح الملف منه (نتيجة البحث في الملفات): يُبحث عنه داخل الملف فور عرضه. */
        val find: String? = null,
        /**
         * ملف محلي أضافه المستخدم بيده خارج git ([LocalFiles]): [rev] null للحالي، أو مرجع نسخة سابقة منه
         * ([LocalFiles.versionRev]، P4.50).
         */
        val local: Boolean = false,
    ) : Location

    /** مقارنة ملف بنسخة أخرى. baseRev = null يعني أن الملف مضاف (لا أصل له). */
    @Serializable
    @SerialName("diff")
    data class Diff(
        override val repoId: String,
        val path: String,
        val rev: String? = null,
        val baseRev: String?,
        val basePath: String? = null,
        val baseLabel: String? = null,
        /** مقارنة نصية سطراً بسطر بدل المقارنة المنسّقة (لملفات Markdown). */
        val asText: Boolean = false,
        /** المسار غير موجود في النسخة الجديدة (ملف محذوف). */
        val deleted: Boolean = false,
        /**
         * مقارنة ملفين اختارهما المستخدم ([FileCompare])، لا نسختين من ملف واحد. أيّ الجهتين قد تكون
         * ملفاً محلياً: نسختها حينها [LocalFiles.REV].
         */
        val files: Boolean = false,
    ) : Location {
        /** الجهة الجديدة ملف محلي خارج git. */
        val localNew: Boolean get() = LocalFiles.isLocalRev(rev)

        /** جهة الأصل ملف محلي خارج git. */
        val localBase: Boolean get() = LocalFiles.isLocalRev(baseRev)
    }

    /** سجلّ ملف أو مجلد. */
    @Serializable
    @SerialName("history")
    data class History(override val repoId: String, val path: String, val rev: String? = null) : Location

    /** سجلّ commits المستودع. */
    @Serializable
    @SerialName("log")
    data class Log(override val repoId: String, val rev: String? = null) : Location

    /** الـ Issues أو الـ Pull Requests لمستودع على GitHub: المفتوحة أو المغلقة، وكلمات بحث فيها. */
    @Serializable
    @SerialName("issues")
    data class Issues(
        override val repoId: String,
        val pulls: Boolean = false,
        val closed: Boolean = false,
        val query: String = "",
    ) : Location

    /** Issue أو Pull Request برقمه (GitHub يرقّمهما معاً): نصه ومحادثته في العارض. */
    @Serializable
    @SerialName("issue")
    data class Issue(override val repoId: String, val number: Int) : Location

    /** الملفات التي تغيّرت بين نسختين (تحديث، أو commit واحد). */
    @Serializable
    @SerialName("changes")
    data class Changes(
        override val repoId: String,
        val fromRev: String?,
        val toRev: String,
        val title: String? = null,
    ) : Location
}

/**
 * موضع في سجلّ تبويب، ومعه أين كان المستخدم فيه: تمرير العارض ([scrollY])، أو أول ما يظهر من قائمة
 * الموضع (مجلد، سجلّ، نتائج بحث) وإزاحته ([listIndex]، [listOffset]). يعود إليه الرجوع حيث تُرك (P4.27).
 */
@Serializable
data class HistoryEntry(
    val location: Location,
    val scrollY: Int = 0,
    val listIndex: Int = 0,
    val listOffset: Int = 0,
)

@Serializable
data class Tab(val id: String, val entries: List<HistoryEntry>, val index: Int = entries.lastIndex) {
    val current: HistoryEntry get() = entries[index]
    val location: Location get() = current.location
    val canGoBack: Boolean get() = index > 0
    val canGoForward: Boolean get() = index < entries.lastIndex

    /** فتح موضع جديد: يُحذف ما بعد الموضع الحالي (كالمتصفح). */
    fun push(location: Location): Tab {
        if (location == this.location) return this
        val kept = entries.take(index + 1) + HistoryEntry(location)
        val trimmed = if (kept.size > MAX_ENTRIES) kept.takeLast(MAX_ENTRIES) else kept
        return copy(entries = trimmed, index = trimmed.lastIndex)
    }

    fun replace(location: Location): Tab =
        copy(entries = entries.toMutableList().also { it[index] = HistoryEntry(location, 0) })

    fun back(): Tab? = if (canGoBack) copy(index = index - 1) else null
    fun forward(): Tab? = if (canGoForward) copy(index = index + 1) else null

    fun withScroll(y: Int): Tab =
        if (current.scrollY == y) this else copy(entries = entries.toMutableList().also { it[index] = current.copy(scrollY = y) })

    /** أول عنصر ظاهر من قائمة الموضع الحالي وإزاحته، ليعود إليهما الرجوع. */
    fun withList(first: Int, offset: Int): Tab =
        if (current.listIndex == first && current.listOffset == offset) this
        else copy(entries = entries.toMutableList().also { it[index] = current.copy(listIndex = first, listOffset = offset) })

    companion object {
        const val MAX_ENTRIES = 100
        fun new(id: String, location: Location) = Tab(id, listOf(HistoryEntry(location)), 0)
    }
}

@Serializable
data class Workspace(val tabs: List<Tab> = emptyList(), val active: Int = 0) {
    val activeTab: Tab? get() = tabs.getOrNull(active)

    fun open(tab: Tab, activate: Boolean = true): Workspace {
        val list = tabs.toMutableList()
        val at = if (tabs.isEmpty()) 0 else (active + 1).coerceAtMost(tabs.size)
        list.add(at, tab)
        return Workspace(list, if (activate) at else if (at <= active) active + 1 else active)
    }

    fun close(id: String): Workspace {
        val i = tabs.indexOfFirst { it.id == id }
        if (i < 0) return this
        val list = tabs.toMutableList().also { it.removeAt(i) }
        val newActive = when {
            list.isEmpty() -> 0
            i < active -> active - 1
            i == active -> active.coerceAtMost(list.lastIndex)
            else -> active
        }
        return Workspace(list, newActive)
    }

    fun select(id: String): Workspace {
        val i = tabs.indexOfFirst { it.id == id }
        return if (i < 0) this else copy(active = i)
    }

    fun update(id: String, f: (Tab) -> Tab?): Workspace =
        copy(tabs = tabs.map { if (it.id == id) f(it) ?: it else it })
}

/** هوية المستودع على المنصة (لفهم روابط github.com/owner/name/blob/... داخل الملفات، وللتعليقات). */
@Serializable
data class RemoteIdentity(val host: String, val owner: String, val name: String) {
    val isGitHub: Boolean get() = host.equals("github.com", ignoreCase = true)

    companion object {
        private val HTTPS = Regex("""^https?://(?:[^@/]+@)?([^/:]+)(?::\d+)?/(.+?)/([^/]+?)(?:\.git)?/?$""", RegexOption.IGNORE_CASE)
        private val SSH = Regex("""^(?:ssh://)?(?:[^@]+@)?([^/:]+)[:/](.+?)/([^/]+?)(?:\.git)?/?$""")

        /** يفهم https://host/owner/name(.git) و git@host:owner/name.git، مع المجموعات المتداخلة (GitLab). */
        fun parse(url: String): RemoteIdentity? {
            val m = HTTPS.find(url.trim()) ?: SSH.find(url.trim()) ?: return null
            return RemoteIdentity(m.groupValues[1].lowercase(), m.groupValues[2], m.groupValues[3])
        }
    }
}

/**
 * يطبّع رابط مستودع كتبه المستخدم أو شاركه:
 * - يضيف https:// إن غاب البروتوكول.
 * - روابط GitHub بصيغة SSH تصير https، لأن التطبيق يدخل برمز وصول لا بمفتاح SSH.
 * - يحذف ما بعد owner/name في روابط GitHub (مثل /tree/main/docs).
 */
fun normalizeRepoUrl(raw: String): String {
    var url = raw.trim().removeSuffix("/")
    GITHUB_SSH.find(url)?.let { url = "https://github.com/${it.groupValues[1]}" }
    if (!url.contains("://") && !url.startsWith("git@")) url = "https://$url"
    GITHUB_HTTPS.find(url)?.let { url = it.groupValues[1].removeSuffix(".git") }
    return url
}

private val GITHUB_SSH = Regex("""^(?:ssh://)?git@github\.com[:/]([^/]+/[^/]+?)(?:\.git)?$""", RegexOption.IGNORE_CASE)
private val GITHUB_HTTPS = Regex("""^(https?://github\.com/[^/]+/[^/#?]+).*$""", RegexOption.IGNORE_CASE)

@Serializable
data class UpdateRecord(
    val branch: String,
    val fromRev: String?,
    val toRev: String,
    val at: Long,
    val changedFiles: Int,
    /** مجموع السطور المضافة والمحذوفة في التحديث؛ null في تحديث سُجّل قبل أن تُحسب، أو إن لم يوجد ملف نصي. */
    val added: Int? = null,
    val removed: Int? = null,
    /**
     * جاء في فحص في الخلفية ولم يفتح المستخدم المستودع منذ ذلك: الفحص التالي يضيف إليه بدل أن يبدأ
     * من جديد ([updateStart])، ويذكره الإشعار.
     */
    val unseen: Boolean = false,
)

@Serializable
data class RepoEntry(
    val id: String,
    val name: String,
    val url: String,
    val branch: String,
    val dirName: String,
    val shallow: Boolean = false,
    val addedAt: Long,
    val lastFetchedAt: Long? = null,
    val lastUpdate: UpdateRecord? = null,
    val remote: RemoteIdentity? = null,
    /** آخر مرة فتح المستخدم فيها هذا المستودع (تبويب أو تنقل)؛ null قبل أن يُفتح أول مرة. */
    val lastOpenedAt: Long? = null,
    /** المجلد الذي فيه المستودع في الصفحة الرئيسية ([RepoFolder.id])، أو null في المستوى الأعلى. */
    val folder: String? = null,
    /**
     * الحساب الذي يُستنسخ به ويُحدَّث ([HostAccount.id]، P4.43)؛ null: بلا رمز (مستودع عام). لا يُستعمل له
     * حساب غيره أبداً ([AccountBinding]).
     */
    val accountId: String? = null,
    /** آخر مرة سُئل فيها موقع المستودع عن اسمه ([RepoRenames]، P4.47)؛ null: لم يُسأل بعد. */
    val renameCheckedAt: Long? = null,
    /** المجلد الذي استُورد منه المستودع (P4.58)؛ null: استُنسخ من [url]. يُحدَّث منه، لا من الشبكة. */
    val source: FolderSource? = null,
)

/** آخر نسخة قرأ المستخدم فيها ملفاً: لعرض «ما تغيّر منذ آخر قراءة». */
@Serializable
data class ReadMark(val commit: String, val blob: String, val at: Long)

@Serializable
enum class TextDirection { AUTO, RTL, LTR }

/** سمة الواجهة: تتبع النظام أو فاتحة أو داكنة. */
@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * لغة الواجهة (P4.48): تتبع النظام، أو العربية، أو الإنجليزية. في سطح المكتب «النظام» هي العربية، لغته منذ
 * بدايته.
 */
@Serializable
enum class AppLanguage(val tag: String?) { SYSTEM(null), ARABIC("ar"), ENGLISH("en") }

@Serializable
data class ViewSettings(
    val fontSize: Int = 16,
    val lineHeight: Float = 1.7f,
    val wrapCode: Boolean = false,
    val defaultDirection: TextDirection = TextDirection.AUTO,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** ألوان الواجهة والروابط (P4.57): ألوان الجهاز أو إحدى لوحات [DesignTokens]. */
    val colorTheme: ColorTheme = ColorTheme.DEVICE,
    /** إظهار أعداد السطور المضافة والمحذوفة بجانب الملفات والتحديثات. */
    val showLineCounts: Boolean = true,
    /** عرض الملفات المتغيرة قائمةً أو شجرة. */
    val changesAsTree: Boolean = false,
    val fileFilter: FileFilterMode = FileFilterMode.ALL,
    /** للتصفية المخصصة: امتدادات أو أنماط مفصولة بفواصل أو مسافات، مثل «md, txt, *.json». */
    val customFilter: String = "md",
    /** أعداد السطور في History: لكل commit وحده، أو تراكمية مقارنةً بمرجع، أو كلاهما. */
    val historyCounts: HistoryCounts = HistoryCounts.BOTH,
    /** رقم الـ commit تراكمياً على الفرع بجانب معرّفه في History. */
    val showCommitNumbers: Boolean = true,
    /** قائمة ملفات المقارنة الجانبية في الشاشات الواسعة. */
    val sidePanel: Boolean = true,
    /** شجرة ملفات النسخة بجانب ملف مفتوح (لا مقارنة) في الشاشات الواسعة؛ تُظهَر من ⋮. */
    val treePanel: Boolean = false,
    /** ترتيب المستودعات في الصفحة الرئيسية، واتجاهه (تصاعدي بمفتاح الترتيب نفسه). */
    val repoSort: RepoSort = RepoSort.ADDED,
    val repoSortAscending: Boolean = true,
    /** المستودعات مجموعةً بحسابها، تفصل بين الحسابات خطوط ملوّنة ([RepoGroups]، P4.46). */
    val groupByAccount: Boolean = true,
    /** لغة الواجهة ([AppLanguage]، P4.48). */
    val language: AppLanguage = AppLanguage.SYSTEM,
    /** ملاءمة الجداول العريضة: عرض الشاشة، أو العرض مضروباً في tableFactor، أو بلا ملاءمة (تمرير أفقي). */
    val tableFit: TableFit = TableFit.SCREEN,
    val tableFactor: Float = 1.5f,
    /** شكل المقارنة: تلقائي (جنباً إلى جنب في الصفحة العريضة)، موحّد، أو جنباً إلى جنب دائماً. */
    val diffLayout: DiffLayout = DiffLayout.AUTO,
    /** المقارنة الموحّدة (ومنها التلقائية في الصفحة الضيقة): الكلمات في السطر نفسه، أو القديم ثم الجديد تحته. */
    val diffInline: DiffInline = DiffInline.IN_LINE,
    /** المحذوف في المقارنة بخط شطب فوق لونه، أو بلونه وحده (P4.32). */
    val strikeRemoved: Boolean = true,
    /** خيارات البحث في النص (تعبير نمطي، كلمة كاملة، حالة الأحرف): في الملفات وداخل الملف المفتوح. */
    val searchOptions: SearchOptions = SearchOptions(),
    /** أي الملاحظات السريعة تُرسم على الملف أو المقارنة. */
    val noteFilter: NoteFilter = NoteFilter.BOTH,
    /** ما يُعرض من سجلّ كل ملاحظة ([NoteHistory]، P4.51)، و[noteHistoryCount] عدد السابقة في «آخر عدد». */
    val noteHistory: NoteHistoryView = NoteHistoryView.PREVIOUS,
    val noteHistoryCount: Int = 3,
    /** تحديث المستودعات في الخلفية مع إشعار بما تغيّر. */
    val background: BackgroundUpdates = BackgroundUpdates(),
)

/** شكل المقارنة في العارض. التلقائي يختار جنباً إلى جنب حين تكون الصفحة 840 بكسلاً فأعرض. */
@Serializable
enum class DiffLayout {
    AUTO, INLINE, SIDE_BY_SIDE;

    /** القيمة التي يفهمها العارض. */
    val viewerValue: String get() = when (this) {
        AUTO -> "auto"
        INLINE -> "inline"
        SIDE_BY_SIDE -> "split"
    }
}

/**
 * المقارنة الموحّدة (P4.29): في السطر (الكلمات المحذوفة والمضافة معاً في سطر واحد)، أو تحت السطر (القديم
 * ثم الجديد تحته مباشرة، سطراً بسطر وبنداً ببند وصفاً بصف).
 */
@Serializable
enum class DiffInline {
    IN_LINE, UNDER;

    /** القيمة التي يفهمها العارض. */
    val viewerValue: String get() = if (this == UNDER) "under" else "line"

    /** شكل التصدير الموحّد الذي يطابقها. */
    val exportValue: String get() = if (this == UNDER) "under" else "inline"
}

/** كيف يُلاءَم جدول أعرض من الشاشة: تُقصَّر أعمدته الأطول أولاً حتى يبلغ العرض المستهدف. */
@Serializable
enum class TableFit { OFF, SCREEN, FACTOR }

/**
 * أي الملاحظات السريعة تُرسم: الحالية (على نص بقي كما كُتبت عليه)، أو السابقة (على نص تغيّر أو حُذف
 * بعدها)، أو كلاهما.
 */
@Serializable
enum class NoteFilter { CURRENT, PREVIOUS, BOTH }

/** ما يُعرض من أعداد السطور تحت كل commit في History. */
@Serializable
enum class HistoryCounts { BOTH, COMMIT, CUMULATIVE }

/** أي الملفات تظهر في الأشجار وقوائم التغييرات. */
@Serializable
enum class FileFilterMode { ALL, MARKDOWN, CUSTOM }

object FileFilters {
    /** هل يظهر هذا المسار بالتصفية المختارة؟ التصفية المخصصة الفارغة تُظهر كل شيء. */
    fun matches(mode: FileFilterMode, custom: String, path: String): Boolean = when (mode) {
        FileFilterMode.ALL -> true
        FileFilterMode.MARKDOWN -> FileKinds.isMarkdown(path)
        FileFilterMode.CUSTOM -> {
            val tokens = custom.split(',', ' ', '\n', '\t').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            tokens.isEmpty() || run {
                val name = path.substringAfterLast('/').lowercase()
                tokens.any { t ->
                    if ('*' in t || '?' in t) globToRegex(t).matches(name) else name.endsWith("." + t.removePrefix(".")) || name == t
                }
            }
        }
    }

    /**
     * المجلدات التي فيها (أو تحتها) ملف يطابق التصفية، من مسارات الملفات كلها: مجلد بلا مطابق لا يظهر في قائمة
     * المجلد. null حين لا تصفية. مشترك بين قائمة المجلد في أندرويد وسطح المكتب (P5.12).
     */
    fun foldersWithMatches(mode: FileFilterMode, custom: String, files: List<String>): Set<String>? {
        if (mode == FileFilterMode.ALL) return null
        return files.filter { matches(mode, custom, it) }.flatMapTo(HashSet()) { f ->
            val parts = f.split('/')
            (1 until parts.size).map { parts.take(it).joinToString("/") }
        }
    }

    private fun globToRegex(glob: String): Regex =
        Regex(glob.map { c -> when (c) { '*' -> ".*"; '?' -> "."; else -> Regex.escape(c.toString()) } }.joinToString(""))
}

/**
 * موضع الأزرار العائمة فوق العارض بعد سحبها (P4.35): نسبة من المساحة الحرة حولها، [x] من اليسار و[y]
 * من الأعلى (0 إلى 1)، باليسار واليمين الفعليين لا باتجاه الواجهة؛ فيبقى ظاهراً إن دارت الشاشة أو
 * تغيّر حجمها. الافتراضي أسفل اليسار، بعيداً عن نقاط التغييرات في الجهة الأخرى.
 */
@Serializable
data class ButtonsSpot(val x: Float = 0f, val y: Float = 1f) {
    fun clamped() = ButtonsSpot(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}

@Serializable
data class AppState(
    val repos: List<RepoEntry> = emptyList(),
    val workspace: Workspace = Workspace(),
    val readMarks: Map<String, ReadMark> = emptyMap(),
    /** اتجاه يدوي لكل ملف: المفتاح repoId + "\u0000" + path */
    val directions: Map<String, TextDirection> = emptyMap(),
    val settings: ViewSettings = ViewSettings(),
    /**
     * الحسابات على مواقع git (P4.43): أكثر من حساب على الموقع نفسه وحسابات على عدة مواقع، بترتيب إضافتها.
     * رموزها في مخزن مشفَّر لكل حساب خارج هذه الحالة.
     */
    val accounts: List<HostAccount> = emptyList(),
    /** عروض أعمدة غيّرها المستخدم في جداول ملف: المفتاح repoId + "\u0000" + path. */
    val tableWidths: Map<String, FileTableWidths> = emptyMap(),
    /** مجلدات الصفحة الرئيسية ([RepoFolders]). */
    val folders: List<RepoFolder> = emptyList(),
    /** موضع الأزرار العائمة فوق العارض. خارج [settings]: سحبها لا يعيد عرض الملف. */
    val viewerButtons: ButtonsSpot = ButtonsSpot(),
    /**
     * حساب GitHub الوحيد كما حفظه 0.3.3 وما قبله. يُقرأ لينقله [LegacyAccount] إلى [accounts] عند أول تشغيل،
     * ثم يبقى null (P4.44).
     */
    @SerialName("account") val legacyAccount: Account? = null,
) {
    fun repo(id: String?): RepoEntry? = repos.firstOrNull { it.id == id }

    companion object {
        fun fileKey(repoId: String, path: String) = "$repoId\u0000$path"
    }
}
