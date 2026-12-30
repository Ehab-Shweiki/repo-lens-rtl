package io.github.ehabshweiki.repolens.core

import java.io.File
import java.io.IOException
import java.io.InputStream

/** ملف أو مجلد محلي مباشرة تحت مجلد. [path] من جذر المستودع. */
data class LocalEntry(val name: String, val path: String, val isDir: Boolean)

/** نسخة سابقة من ملف محلي (P4.50): رقمها (الأقدم 1)، ومتى أُضيفت، وحجمها. */
data class LocalVersion(val n: Int, val at: Long, val size: Long)

/**
 * ملفات أضافها المستخدم بيده إلى نسخة المستودع على جهازه، **خارج git وتاريخه**. تُحفظ بمساراتها داخل
 * المستودع تحت [root] (مجلد المستودع تحت `local/`)، فلا تمسّ نسخة git ولا يمسّها تحديث أو تبديل فرع،
 * وتُحذف بحذف المستودع. لا تعليق عليها.
 *
 * **نسخها (P4.50):** ملف يُضاف باسم ملف محلي موجود يصير نسخته الجديدة، وتُحفظ التي قبله في
 * [VERSIONS] بجانب الملفات، فتُقارن نسخه ببعضها كنسخ ملف في git. مرجع النسخة في العارض [versionRev].
 */
class LocalFiles(val root: File) {
    companion object {
        /** مرجع الملف المحلي في عنوان العارض: «~» لا يكون في اسم مرجع git، فلا يلتبس بفرع أو commit. */
        const val REV = "~local"

        /** مجلد النسخ السابقة تحت الجذر: لا يُعرض ولا يُضاف إليه ملف. */
        const val VERSIONS = ".repolens-versions"

        /** مرجع النسخة [n] من ملف محلي في العارض. */
        fun versionRev(n: Int): String = "$REV@$n"

        /** المرجع ملف محلي: الحالي ([REV]) أو نسخة سابقة منه. */
        fun isLocalRev(rev: String?): Boolean = rev == REV || rev?.startsWith("$REV@") == true

        /** رقم النسخة السابقة في المرجع، أو null للحالي ولغير المحلي. */
        fun versionOf(rev: String?): Int? = rev?.takeIf { it.startsWith("$REV@") }?.substring(REV.length + 1)?.toIntOrNull()?.takeIf { it > 0 }

        /** الاسم الأخير من اسم ملف جاء من خارج التطبيق، بلا فواصل مسار ولا محارف تحكم؛ null إن لم يبقَ اسم صالح. */
        fun cleanName(name: String): String? {
            val last = name.replace('\\', '/').substringAfterLast('/')
            val clean = last.filterNot { it.isISOControl() }.trim()
            return clean.takeIf { it.isNotEmpty() && it != "." && it != ".." }
        }

        /** مسار داخل المستودع بلا «/» في طرفيه؛ null إن كان فيه «.» أو «..» أو جزء فارغ. "" هو الجذر. */
        fun normalize(path: String): String? {
            val p = path.replace('\\', '/').trim('/')
            if (p.isEmpty()) return ""
            val parts = p.split('/')
            if (parts.any { it.isEmpty() || it == "." || it == ".." }) return null
            if (parts[0] == VERSIONS) return null
            return p
        }

        fun join(dir: String, name: String): String = if (dir.isEmpty()) name else "$dir/$name"

        /** ملف مؤقت أثناء الكتابة ([add]): لا يُعرض. */
        private fun partial(f: File) = f.name.startsWith(".") && f.name.endsWith(".part")

        /**
         * مسار لـ [name] في [dir] لا يأخذه شيء ([taken]: ملف محلي أو مجلد أو ملف في git): الاسم نفسه، وإلا
         * «الاسم (2).md» فـ (3)... فلا يُكتب فوق ملف ولا يُخفى ملف من git بملف محلي باسمه.
         */
        fun freePath(dir: String, name: String, taken: (String) -> Boolean): String {
            val first = join(dir, name)
            if (!taken(first)) return first
            val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
            val stem = name.substring(0, dot)
            val ext = name.substring(dot)
            var n = 2
            while (true) {
                val p = join(dir, "$stem ($n)$ext")
                if (!taken(p)) return p
                n++
            }
        }
    }

    /**
     * يضع [input] باسم [name] في المجلد [dir] كما تُضاف الملفات المحلية: ملف محلي بالاسم نفسه يصير نسخته
     * الجديدة (P4.50)، واسم يأخذه مجلد أو ملف في git ([inGit]) يُعطى رقماً. يعيد مسار الملف.
     */
    fun place(dir: String, name: String, inGit: (String) -> Boolean, input: InputStream): String {
        val same = join(dir, name)
        if (isFile(same)) {
            addVersion(same, input)
            return same
        }
        val path = freePath(dir, name) { isFile(it) || isDir(it) || inGit(it) }
        add(path, input)
        return path
    }

    /** الملف على القرص لمسار صالح داخل [root]، أو null. */
    private fun fileOf(path: String): File? {
        val p = normalize(path) ?: return null
        return if (p.isEmpty()) root else File(root, p)
    }

    fun isFile(path: String): Boolean = normalize(path)?.isNotEmpty() == true && fileOf(path)?.isFile == true

    fun isDir(path: String): Boolean = fileOf(path)?.isDirectory == true

    /** حجم الملف [path] بالبايت، أو -1 إن لم يكن ملفاً. */
    fun length(path: String): Long = if (isFile(path)) fileOf(path)?.length() ?: -1 else -1

    /** ما في المجلد [dir] مباشرة، بالاسم. */
    fun list(dir: String): List<LocalEntry> {
        val d = normalize(dir) ?: return emptyList()
        val files = fileOf(d)?.listFiles() ?: return emptyList()
        return files.filter { (it.isFile || it.isDirectory) && !partial(it) && !(d.isEmpty() && it.name == VERSIONS) }
            .map { LocalEntry(it.name, join(d, it.name), it.isDirectory) }
            .sortedBy { it.name.lowercase() }
    }

    /** كل الملفات المحلية بمساراتها من جذر المستودع. */
    fun all(): List<String> {
        if (!root.isDirectory) return emptyList()
        val versions = File(root, VERSIONS)
        return root.walkTopDown().onEnter { it != versions }.filter { it.isFile && !partial(it) }
            .map { it.relativeTo(root).invariantSeparatorsPath }.sorted().toList()
    }

    fun read(path: String): ByteArray? = if (isFile(path)) fileOf(path)?.readBytes() else null

    /** الملف الحالي ([version] null) أو نسخته السابقة [version]. */
    fun read(path: String, version: Int?): ByteArray? =
        if (version == null) read(path) else versionFile(path, version)?.takeIf { it.isFile }?.readBytes()

    /** الملف الحالي موجود، ونسخته [version] إن طُلبت. */
    fun exists(path: String, version: Int?): Boolean =
        isFile(path) && (version == null || versionFile(path, version)?.isFile == true)

    /** وقت تعديل الحالي أو النسخة: يدخل مفتاح العرض فيُعاد إن تغيّر الملف. */
    fun stamp(path: String, version: Int?): Long =
        (if (version == null) fileOf(path) else versionFile(path, version))?.lastModified() ?: 0

    private fun versionsDir(path: String): File? {
        val p = normalize(path)?.takeIf { it.isNotEmpty() } ?: return null
        return File(File(root, VERSIONS), p)
    }

    private fun versionFile(path: String, n: Int): File? = versionsDir(path)?.let { File(it, n.toString()) }

    /** النسخ السابقة من ملف، الأقدم أولاً. الحالي بعدها برقم [current]. */
    fun versions(path: String): List<LocalVersion> {
        val dir = versionsDir(path)?.takeIf { it.isDirectory } ?: return emptyList()
        return dir.listFiles().orEmpty().mapNotNull { f ->
            val n = f.name.toIntOrNull()?.takeIf { f.isFile && it > 0 } ?: return@mapNotNull null
            LocalVersion(n, f.lastModified(), f.length())
        }.sortedBy { it.n }
    }

    /** رقم النسخة الحالية: بعد آخر نسخة سابقة. */
    fun current(path: String): Int = (versions(path).lastOrNull()?.n ?: 0) + 1

    /**
     * يكتب [input] نسخةً جديدة من الملف المحلي [path]، وتُحفظ التي قبله نسخةً سابقة بوقتها. نسخة مطابقة
     * للحالية لا تُحفظ مرتين. يعيد رقم النسخة الجديدة، أو رقم الحالية إن طابقتها. ملف غير موجود يُضاف كما في [add].
     */
    fun addVersion(path: String, input: InputStream): Int {
        if (!isFile(path)) {
            add(path, input)
            return 1
        }
        val n = current(path)
        val old = versionFile(path, n) ?: throw IOException("bad path: $path")
        val target = fileOf(path) ?: throw IOException("bad path: $path")
        val parent = old.parentFile ?: throw IOException("bad path: $path")
        if (!parent.isDirectory && !parent.mkdirs()) throw IOException("cannot create ${parent.path}")
        if (!target.renameTo(old)) throw IOException("cannot keep $path")
        try {
            add(path, input)
        } catch (e: Exception) {
            old.renameTo(target)
            throw e
        }
        // النص نفسه: لا نسخة جديدة، ويبقى الحالي بوقته
        if (sameBytes(old, target)) {
            target.delete()
            old.renameTo(target)
            return n
        }
        return n + 1
    }

    private fun sameBytes(a: File, b: File): Boolean {
        if (a.length() != b.length()) return false
        a.inputStream().buffered().use { x ->
            b.inputStream().buffered().use { y ->
                while (true) {
                    val c = x.read()
                    if (c != y.read()) return false
                    if (c < 0) return true
                }
            }
        }
    }

    /** ثنائي إن كان في أول 8000 بايت صفر، كما يحكم git. */
    fun isBinary(path: String): Boolean {
        val f = fileOf(path)?.takeIf { it.isFile } ?: return false
        f.inputStream().use { input ->
            val buf = ByteArray(8000)
            val n = input.read(buf).coerceAtLeast(0)
            return (0 until n).any { buf[it] == 0.toByte() }
        }
    }

    /**
     * يكتب [input] في [path] (تُنشأ مجلداته). يُكتب في ملف مؤقت ثم يُسمّى، فلا يبقى ملف ناقص إن انقطع.
     * يعيد عدد البايتات.
     */
    fun add(path: String, input: InputStream): Long {
        val p = normalize(path)?.takeIf { it.isNotEmpty() } ?: throw IOException("bad path: $path")
        val target = File(root, p)
        val parent = target.parentFile ?: throw IOException("bad path: $path")
        if (!parent.isDirectory && !parent.mkdirs()) throw IOException("cannot create ${parent.path}")
        val tmp = File(parent, ".${target.name}.part")
        try {
            val n = tmp.outputStream().use { input.copyTo(it) }
            if (target.exists() && !target.delete()) throw IOException("cannot replace $p")
            if (!tmp.renameTo(target)) throw IOException("cannot write $p")
            return n
        } finally {
            tmp.delete()
        }
    }

    /** يحذف ملفاً محلياً ونسخه السابقة، ثم المجلدات التي صارت فارغة فوقه (لا الجذر). */
    fun delete(path: String): Boolean {
        if (!isFile(path)) return false
        if (fileOf(path)?.delete() != true) return false
        prune(fileOf(path)?.parentFile)
        versionsDir(path)?.let { v ->
            v.deleteRecursively()
            prune(v.parentFile)
        }
        return true
    }

    private fun prune(start: File?) {
        var f = start
        while (f != null && f != root && f.isDirectory && f.list()?.isEmpty() == true) {
            f.delete()
            f = f.parentFile
        }
    }

    fun usage(): DiskUsage = RepoStorage.measure(root)
}
