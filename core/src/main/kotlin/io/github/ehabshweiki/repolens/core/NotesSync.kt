package io.github.ehabshweiki.repolens.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/*
 * الملاحظات عبر GitHub (P4.52، ADR-0014): بلا commits ولا خادم للتطبيق.
 *
 * - المزامنة بين أجهزة المستخدم: gist سرّي واحد في حسابه، فيه ملف لكل مستودع مشفَّر بمفتاح يُشتق من عبارة
 *   مرور لا تغادر أجهزته (PBKDF2 ثم AES-GCM). GitHub يحفظ نصاً لا يقرؤه، ومن يصل إلى الـ gist لا يقرؤه.
 * - مشاركة ملاحظات مستودع مع غيره، عند الرغبة: gist سرّي آخر لهذا المستودع، مشفَّر بمفتاح عشوائي يُكتب بعد #
 *   في الرابط (لا يصل إلى أي خادم). من معه الرابط يقرؤها في التطبيق، للقراءة فقط وباسم كاتبها؛ وإيقاف
 *   المشاركة يحذف الـ gist فيبطل الرابط.
 *
 * المستودع يُعرف في الأجهزة كلها بهويته (الخادم/المالك/الاسم)، لا بمعرّفه المحلي الذي يختلف من جهاز لآخر.
 */

/** فشل فتح ملاحظات مشفّرة: المفتاح (أو عبارة المرور) خطأ، أو النص ليس مما يكتبه التطبيق. */
class NotesCryptoException(val wrongKey: Boolean, message: String) : IOException(message)

/** التشفير: AES-256-GCM بعد ضغط gzip، والنص المكتوب `rl1:` ثم base64 لـ (iv ثم النص المشفّر). */
object NotesCrypto {
    /** دورات PBKDF2-HMAC-SHA256: بطيئة عمداً (ثانية أو نحوها على هاتف) لمرة واحدة في كل جهاز. */
    const val ITERATIONS = 310_000
    private const val PREFIX = "rl1:"
    private const val IV = 12
    private const val TAG_BITS = 128

    /** أكبر نص يُفك ضغطه: ملف أكبر لا يكتبه التطبيق، فلا يُستهلك الجهاز بملف خبيث. */
    private const val MAX_PLAIN = 32 * 1024 * 1024
    private val random = SecureRandom()

    fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    /** مفتاح مشاركة جديد (256 بت). */
    fun newKey(): ByteArray = randomBytes(32)

    /** المفتاح من عبارة المرور والملح وعدد الدورات المكتوبة في gist المزامنة. */
    fun derive(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /** يشفّر [plain] باسم [label] (اسم الملف): النص لا يُنقل إلى ملف آخر دون أن يُكتشف. */
    fun seal(key: ByteArray, label: String, plain: ByteArray): String {
        val iv = randomBytes(IV)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(label.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.getEncoder().encodeToString(iv + cipher.doFinal(gzip(plain)))
    }

    fun open(key: ByteArray, label: String, sealed: String): ByteArray {
        val text = sealed.trim()
        if (!text.startsWith(PREFIX)) throw NotesCryptoException(false, "Not notes written by the app")
        val bytes = runCatching { Base64.getDecoder().decode(text.substring(PREFIX.length)) }.getOrNull()
        if (bytes == null || bytes.size < IV + TAG_BITS / 8) throw NotesCryptoException(false, "Broken notes file")
        val plain = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, bytes, 0, IV))
            cipher.updateAAD(label.toByteArray(Charsets.UTF_8))
            cipher.doFinal(bytes, IV, bytes.size - IV)
        } catch (e: GeneralSecurityException) {
            throw NotesCryptoException(true, "Wrong key")
        }
        return gunzip(plain)
    }

    /** المفتاح نصاً يصلح في رابط (base64url بلا =). */
    fun keyText(key: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(key)

    fun keyOf(text: String): ByteArray? = runCatching { Base64.getUrlDecoder().decode(text.trim()) }.getOrNull()?.takeIf { it.size == 32 }

    fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()

    private fun gunzip(bytes: ByteArray): ByteArray = try {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > MAX_PLAIN) throw NotesCryptoException(false, "Notes file too large")
            }
            out.toByteArray()
        }
    } catch (e: NotesCryptoException) {
        throw e
    } catch (e: IOException) {
        throw NotesCryptoException(false, "Broken notes file")
    }
}

/** هوية مستودع في المزامنة والمشاركة: الخادم/المالك/الاسم بأحرف صغيرة. */
val RemoteIdentity.notesKey: String get() = "$host/$owner/$name".lowercase(Locale.ROOT)

/**
 * ملاحظات مستودع واحد كما تُكتب في gist (قبل التشفير): هويته، وملاحظاته (بلا معرّفه المحلي)، وما حُذف منها
 * ومتى، فلا تعود ملاحظة حُذفت في جهاز من جهاز آخر لم يعلم بحذفها. [author] كاتبها في رابط المشاركة.
 */
@Serializable
data class NotesBundle(
    val repo: String,
    val notes: List<Note> = emptyList(),
    val deleted: Map<String, Long> = emptyMap(),
    val author: String? = null,
    val authorName: String? = null,
    val at: Long = 0,
)

/** ملاحظات مستودع يشاركها المستخدم: الـ gist ومفتاحه. [removed]: أُوقفت (تبقى لتعلم بها الأجهزة الأخرى). */
@Serializable
data class NotesShare(
    val gistId: String,
    val repo: String,
    val url: String,
    val key: String,
    val at: Long,
    val removed: Boolean = false,
    /** صاحب الـ gist (login) وواجهة موقعه: لا يُحدَّث إلا بحسابه. */
    val owner: String = "",
    val api: String = "",
) {
    /** يُحدَّث بالحساب [account] وحده. */
    fun ownedBy(account: HostAccount): Boolean = owner.equals(account.login, ignoreCase = true) && api == account.apiBase

    val link: String get() = NotesLinks.link(url, key)
}

/** رابط ملاحظات غيره أضافه المستخدم. [hidden]: لا تُعرض الآن. [removed]: حُذف. */
@Serializable
data class NotesLink(
    val gistId: String,
    val url: String,
    val key: String,
    val at: Long,
    val hidden: Boolean = false,
    val removed: Boolean = false,
) {
    val link: String get() = NotesLinks.link(url, key)
}

/** ما يُقرأ من رابط: ملاحظاته (null قبل أول قراءة ناجحة)، ومتى قُرئت، وآخر خطأ. */
@Serializable
data class SharedNotes(val gistId: String, val bundle: NotesBundle? = null, val fetchedAt: Long? = null, val error: String? = null)

/** حال الملاحظات عبر GitHub على هذا الجهاز (notes-sync.json). المفتاح نفسه ليس هنا: في مخزن الرموز. */
@Serializable
data class NotesSyncState(
    /** الحساب الذي تُزامَن به (حساب GitHub)، وgist المزامنة فيه. */
    val accountId: String? = null,
    val gistId: String? = null,
    val lastSync: Long? = null,
    val lastError: String? = null,
    /** ملاحظات حُذفت ومتى، لتُحذف من الأجهزة الأخرى. */
    val deleted: Map<String, Long> = emptyMap(),
    val shares: List<NotesShare> = emptyList(),
    val links: List<NotesLink> = emptyList(),
    /** بصمة آخر ما رُفع إلى كل gist مشاركة، فلا يُرفع ما لم يتغيّر. على هذا الجهاز وحده. */
    val sent: Map<String, String> = emptyMap(),
    /** مزامنة عند فتح التطبيق وبعد كل تغيير في الملاحظات. */
    val auto: Boolean = true,
) {
    val connected: Boolean get() = accountId != null && gistId != null

    /** يسجّل حذف ملاحظة، أو يلغيه إن أُعيدت ([restored]). */
    fun deleted(id: String, at: Long): NotesSyncState = copy(deleted = deleted + (id to at))
    fun restored(id: String): NotesSyncState = copy(deleted = deleted - id)

    /**
     * هذه الحال (وقد تغيّرت أثناء مزامنة) بعد نتيجة مزامنة [result] حُسبت على حال سابقة: ما أُضيف أو تغيّر هنا
     * أثناءها لا يضيع، والأحدث من كل رابط ومشاركة يبقى.
     */
    fun after(result: NotesSyncState): NotesSyncState = copy(
        gistId = result.gistId ?: gistId,
        lastSync = result.lastSync,
        lastError = null,
        deleted = NotesMerge.tombstones(result.deleted, deleted),
        links = NotesSync.newest(links, result.links, { it.gistId }, { it.at }),
        shares = NotesSync.newest(shares, result.shares, { it.gistId }, { it.at }),
    )

    fun activeShares(): List<NotesShare> = shares.filter { !it.removed }
    fun activeLinks(): List<NotesLink> = links.filter { !it.removed }
    fun shareOf(repo: String): NotesShare? = shares.firstOrNull { !it.removed && it.repo == repo }
}

object NotesMerge {
    /**
     * أحدث الملاحظتين ([Note.updatedAt]، ثم نصها، فتختار الأجهزة كلها الواحدة نفسها). ونص الأخرى إن عُدِّل
     * في الوقت نفسه في جهاز آخر لا يضيع: يُضاف إلى سجلّها بتاريخه.
     */
    fun pick(a: Note, b: Note): Note {
        if (a == b) return a
        val first = compareValuesBy(a, b, { it.updatedAt }, { it.bodyAt ?: it.updatedAt }, { it.body }, { it.toString() }) >= 0
        val (w, l) = if (first) a to b else b to a
        val seen = w.bodies.mapTo(HashSet()) { it.at to it.body }
        val extra = l.bodies.filter { (it.at to it.body) !in seen }.distinctBy { it.at to it.body }
        if (extra.isEmpty()) return w
        return w.copy(history = (w.history + extra).sortedBy { it.at })
    }

    /** ملاحظات [local] و[remote] معاً بالمعرّف، بلا ما حُذف بعد آخر تعديل له ([deleted]). */
    fun merge(local: List<Note>, remote: List<Note>, deleted: Map<String, Long>): List<Note> {
        val byId = LinkedHashMap<String, Note>()
        for (n in local) byId[n.id] = n
        for (n in remote) byId[n.id] = byId[n.id]?.let { pick(it, n) } ?: n
        return byId.values.filter { n -> deleted[n.id]?.let { it < n.updatedAt } ?: true }
    }

    /** أحدث موعد حذف لكل معرّف. */
    fun tombstones(vararg maps: Map<String, Long>): Map<String, Long> {
        val out = HashMap<String, Long>()
        for (m in maps) for ((k, v) in m) out[k] = maxOf(out[k] ?: v, v)
        return out
    }

    /**
     * نتيجة مزامنة [merged] حُسبت على [snapshot]، وقد تغيّرت الملاحظات أثناءها إلى [current]: ما أُضيف أو
     * عُدِّل أو حُذف محلياً أثناءها يُقدَّم عليها.
     */
    fun rebase(snapshot: List<Note>, current: List<Note>, merged: List<Note>): List<Note> {
        val before = snapshot.associateBy { it.id }
        val now = current.associateBy { it.id }
        val out = LinkedHashMap<String, Note>()
        for (n in merged) {
            val b = before[n.id]
            val c = now[n.id]
            when {
                b != null && c == null -> Unit
                b != null && c != b -> out[n.id] = c!!
                else -> out[n.id] = n
            }
        }
        for (c in current) {
            val b = before[c.id]
            if (c.id !in out && (b == null || b != c)) out[c.id] = c
        }
        return out.values.toList()
    }

    /** يحذف من [deleted] ما مضى عليه أكثر من [days] يوماً قبل [now]. */
    fun prune(deleted: Map<String, Long>, now: Long, days: Long = 365): Map<String, Long> =
        deleted.filterValues { it >= now - days * 24 * 3600 * 1000 }
}

/** مستودع على هذا الجهاز بهويته في المزامنة. */
data class NotesRepo(val id: String, val key: String)

/** نتيجة المزامنة: الملاحظات كلها بعدها، والحال الجديدة، وكم ملاحظة وصلت أو تغيّرت، وكم مستودعاً رُفع. */
class NotesSyncResult(val notes: List<Note>, val state: NotesSyncState, val received: Int, val sent: Int)

/** gist مزامنة وجده المستخدم أو أنشأه، ومفتاحه. */
class NotesConnection(val gistId: String, val key: ByteArray, val created: Boolean)

/** المزامنة بين أجهزة المستخدم عبر gist سرّي في حسابه (انظر رأس الملف). */
class NotesSync(private val api: GitHubApi, private val now: () -> Long = System::currentTimeMillis) {

    @Serializable
    private data class Marker(val format: String = FORMAT, val version: Int = 1, val iterations: Int, val salt: String, val check: String)

    @Serializable
    private data class Meta(val links: List<NotesLink> = emptyList(), val shares: List<NotesShare> = emptyList())

    /** gist المزامنة في الحساب، إن أنشأه جهاز آخر (بملف [MARKER]). */
    fun find(): String? = api.gists().firstOrNull { MARKER in it.files }?.id

    /**
     * يفتح gist المزامنة بعبارة المرور، أو ينشئه إن لم يوجد. عبارة خطأ لـ gist موجود: [NotesCryptoException]
     * بـ wrongKey. [iterations] للاختبارات.
     */
    fun connect(passphrase: String, iterations: Int = NotesCrypto.ITERATIONS): NotesConnection {
        val id = find()
        if (id != null) return NotesConnection(id, unlock(api.gist(id), passphrase), created = false)
        val salt = NotesCrypto.randomBytes(16)
        val key = NotesCrypto.derive(passphrase, salt, iterations)
        val marker = Marker(iterations = iterations, salt = b64(salt), check = NotesCrypto.seal(key, MARKER, CHECK.toByteArray()))
        val g = api.createGist(DESCRIPTION, mapOf(MARKER to json.encodeToString(Marker.serializer(), marker), README to README_TEXT))
        return NotesConnection(g.id, key, created = true)
    }

    private fun unlock(g: Gist, passphrase: String): ByteArray {
        val m = marker(g)
        val salt = runCatching { Base64.getDecoder().decode(m.salt) }.getOrNull() ?: throw NotesCryptoException(false, "Broken notes gist")
        val key = NotesCrypto.derive(passphrase, salt, m.iterations)
        check(key, m)
        return key
    }

    private fun marker(g: Gist): Marker {
        val m = g.files[MARKER]?.let { runCatching { json.decodeFromString(Marker.serializer(), it) }.getOrNull() }
        if (m == null || m.format != FORMAT || m.iterations !in 1_000..10_000_000) throw NotesCryptoException(false, "Not a notes gist")
        return m
    }

    private fun check(key: ByteArray, m: Marker) {
        if (!NotesCrypto.open(key, MARKER, m.check).contentEquals(CHECK.toByteArray())) throw NotesCryptoException(true, "Wrong key")
    }

    /**
     * مزامنة واحدة: يقرأ الـ gist، ويدمج ملاحظات كل مستودع على هذا الجهاز ([repos]) بما فيه، ويرفع ما تغيّر.
     * ملاحظات مستودع ليس على هذا الجهاز تبقى في الـ gist كما هي، وملاحظات ما لا هوية له (ملفات من خارج
     * التطبيق، مستودع بلا رابط) لا تُرفع. الروابط والمشاركات تُزامَن معها.
     */
    fun sync(gistId: String, key: ByteArray, repos: List<NotesRepo>, notes: List<Note>, state: NotesSyncState): NotesSyncResult {
        val g = api.gist(gistId)
        check(key, marker(g))
        val t = now()
        val keyOf = repos.associate { it.id to it.key }
        val primary = repos.groupBy { it.key }.mapValues { it.value.first().id }
        val remote = HashMap<String, NotesBundle>()
        for ((name, text) in g.files) {
            if (!name.startsWith("notes-") || !name.endsWith(".enc")) continue
            val b = bundleJson.decodeFromString(NotesBundle.serializer(), NotesCrypto.open(key, name, text).toString(Charsets.UTF_8))
            if (fileFor(b.repo) == name) remote[b.repo] = b
        }
        val deleted = NotesMerge.prune(NotesMerge.tombstones(state.deleted, *remote.values.map { it.deleted }.toTypedArray()), t)
        val localByKey = notes.filter { keyOf[it.repoId] != null }.groupBy { keyOf.getValue(it.repoId) }
        val merged = HashMap<String, Note>()
        val changes = LinkedHashMap<String, String?>()
        var received = 0
        for (k in localByKey.keys + remote.keys.filter { it in primary }) {
            val local = localByKey[k].orEmpty()
            val r = remote[k]
            val localIds = local.associateBy { it.id }
            val result = NotesMerge.merge(local, r?.notes.orEmpty(), deleted).map { n ->
                n.copy(repoId = localIds[n.id]?.repoId ?: primary.getValue(k), author = null)
            }
            for (n in result) {
                merged[n.id] = n
                if (localIds[n.id] != n) received++
            }
            val ids = local.map { it.id } + r?.notes.orEmpty().map { it.id } + r?.deleted.orEmpty().keys
            val bundle = NotesBundle(
                repo = k,
                notes = result.map { it.copy(repoId = "") }.sortedBy { it.id },
                deleted = deleted.filterKeys { it in ids },
                at = t,
            )
            val same = r != null && r.copy(at = 0, notes = r.notes.sortedBy { it.id }) == bundle.copy(at = 0)
            val empty = r == null && bundle.notes.isEmpty() && bundle.deleted.isEmpty()
            if (!same && !empty) changes[fileFor(k)] = NotesCrypto.seal(key, fileFor(k), bundleJson.encodeToString(NotesBundle.serializer(), bundle).toByteArray())
        }
        // الترتيب المحلي كما هو، وما وصل جديداً بعده بتاريخ كتابته
        val out = ArrayList<Note>()
        val emitted = HashSet<String>()
        for (n in notes) {
            if (keyOf[n.repoId] == null) out += n
            else merged[n.id]?.let { out += it; emitted += it.id }
        }
        out += merged.values.filter { it.id !in emitted }.sortedBy { it.createdAt }

        val remoteMeta = g.files[LINKS]?.let { json.decodeFromString(Meta.serializer(), NotesCrypto.open(key, LINKS, it).toString(Charsets.UTF_8)) }
        val links = newest(state.links, remoteMeta?.links.orEmpty(), { it.gistId }, { it.at })
        val shares = newest(state.shares, remoteMeta?.shares.orEmpty(), { it.gistId }, { it.at })
        val meta = Meta(links, shares)
        if (remoteMeta?.let { Meta(it.links.sortedBy { l -> l.gistId }, it.shares.sortedBy { s -> s.gistId }) } != meta && (remoteMeta != null || links.isNotEmpty() || shares.isNotEmpty())) {
            changes[LINKS] = NotesCrypto.seal(key, LINKS, json.encodeToString(Meta.serializer(), meta).toByteArray())
        }
        if (changes.isNotEmpty()) api.updateGist(gistId, changes)
        val sentRepos = changes.keys.count { it != LINKS }
        return NotesSyncResult(out, state.copy(gistId = gistId, lastSync = t, lastError = null, deleted = deleted, links = links, shares = shares), received, sentRepos)
    }

    companion object {
        /** يدمج قائمتين بالمفتاح: الأحدث ([at]) يغلب، وعند التساوي اختيار ثابت في الأجهزة كلها. */
        fun <T> newest(a: List<T>, b: List<T>, id: (T) -> String, at: (T) -> Long): List<T> {
            val out = LinkedHashMap<String, T>()
            for (x in a + b) {
                val old = out[id(x)]
                if (old == null || at(x) > at(old) || (at(x) == at(old) && x.toString() > old.toString())) out[id(x)] = x
            }
            return out.values.sortedBy(id)
        }

        const val FORMAT = "repolens-notes"
        const val MARKER = "repolens-notes.json"
        const val README = "README.md"
        const val LINKS = "links.enc"
        const val DESCRIPTION = "RepoLens RTL: encrypted notes (do not edit)"
        private const val CHECK = "repolens-notes"
        private const val README_TEXT = "# RepoLens RTL notes\n\n" +
            "Notes synced between your devices by RepoLens RTL. Every file except this one and `repolens-notes.json` " +
            "is encrypted on your devices with a key made from your sync passphrase: GitHub and anyone who opens this " +
            "gist see only ciphertext. Do not edit the files by hand.\n\n" +
            "ملاحظات تزامنها RepoLens RTL بين أجهزتك، مشفّرة على أجهزتك بمفتاح من عبارة مرور المزامنة. لا تعدّل الملفات يدوياً.\n"

        internal val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        internal val bundleJson = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        /** اسم ملف المستودع في gist المزامنة: بصمة هويته، فلا تظهر أسماء المستودعات فيه. */
        fun fileFor(repoKey: String): String = "notes-" + NotesCrypto.sha256(repoKey).take(16) + ".enc"

        private fun b64(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    }
}

/** مشاركة ملاحظات مستودع بـ gist سرّي ومفتاح في الرابط، وقراءة روابط الآخرين. */
class NotesSharing(private val api: GitHubApi, private val now: () -> Long = System::currentTimeMillis) {

    /** gist جديد لملاحظات [bundle]: لا يقرؤها إلا من معه الرابط كاملاً. */
    fun share(bundle: NotesBundle, apiBase: String = ""): NotesShare {
        val key = NotesCrypto.newKey()
        val g = api.createGist(DESCRIPTION, mapOf(NotesSync.README to README_TEXT, FILE to seal(key, bundle)))
        return NotesShare(g.id, bundle.repo, g.url, NotesCrypto.keyText(key), now(), owner = g.owner ?: bundle.author.orEmpty(), api = apiBase)
    }

    /**
     * يرفع [bundle] إلى مشاركة [share] إن تغيّر عن آخر ما رُفع ([last]: بصمته). يعيد البصمة الجديدة، أو null
     * إن حُذف الـ gist (أُوقفت المشاركة من مكان آخر).
     */
    fun push(share: NotesShare, bundle: NotesBundle, last: String?): String? {
        val print = fingerprint(bundle)
        if (print == last) return print
        val key = NotesCrypto.keyOf(share.key) ?: throw NotesCryptoException(false, "Broken share key")
        return try {
            api.updateGist(share.gistId, mapOf(FILE to seal(key, bundle)))
            print
        } catch (e: GitHubException) {
            if (e.kind == GitHubErrorKind.NOT_FOUND) null else throw e
        }
    }

    /** إيقاف المشاركة: يُحذف الـ gist فيبطل الرابط عند كل من أخذه. */
    fun stop(share: NotesShare) {
        try {
            api.deleteGist(share.gistId)
        } catch (e: GitHubException) {
            if (e.kind != GitHubErrorKind.NOT_FOUND) throw e
        }
    }

    /** ملاحظات رابط: يقرأ الـ gist (بلا رمز إن لم يكن حساب) ويفكّها بمفتاح الرابط. */
    fun read(link: NotesLink): NotesBundle {
        val key = NotesCrypto.keyOf(link.key) ?: throw NotesCryptoException(false, "Broken link key")
        val text = api.gist(link.gistId).files[FILE] ?: throw NotesCryptoException(false, "Not shared notes")
        return NotesSync.bundleJson.decodeFromString(NotesBundle.serializer(), NotesCrypto.open(key, FILE, text).toString(Charsets.UTF_8))
    }

    private fun seal(key: ByteArray, bundle: NotesBundle) =
        NotesCrypto.seal(key, FILE, NotesSync.bundleJson.encodeToString(NotesBundle.serializer(), bundle).toByteArray())

    companion object {
        const val FILE = "notes.enc"
        const val DESCRIPTION = "RepoLens RTL: shared notes (encrypted)"
        private const val README_TEXT = "# Shared notes\n\n" +
            "Notes on a repository, shared from RepoLens RTL. They are encrypted: only the full link (with the part " +
            "after #) opens them, in RepoLens RTL (Notes on GitHub → Add a link). Stopping the share deletes this gist.\n\n" +
            "ملاحظات على مستودع شاركها صاحبها من RepoLens RTL، مشفّرة: لا يفتحها إلا الرابط كاملاً (بما بعد #) في التطبيق.\n"

        /** بصمة ما يُرفع، بلا وقت الرفع. */
        fun fingerprint(bundle: NotesBundle): String =
            NotesCrypto.sha256(NotesSync.bundleJson.encodeToString(NotesBundle.serializer(), bundle.copy(at = 0, notes = bundle.notes.sortedBy { it.id })))

        /** ملاحظات مستودع [repo] (هويته) كما تُشارك: بلا معرّفه المحلي، وباسم كاتبها. */
        fun bundleOf(repo: String, notes: List<Note>, author: String?, authorName: String?, at: Long): NotesBundle =
            NotesBundle(repo, notes.map { it.copy(repoId = "", author = null) }.sortedBy { it.id }, author = author, authorName = authorName, at = at)
    }
}

/** روابط المشاركة: `<رابط الـ gist>#notes-key=<المفتاح>`. */
object NotesLinks {
    const val PARAM = "notes-key"
    private val LINK = Regex("""^(https?://[^\s#?]+/([0-9A-Za-z]{8,64}))/?(?:\?[^#\s]*)?#(?:[^\s]*&)?$PARAM=([A-Za-z0-9_-]{43})(?:&[^\s]*)?$""")

    fun link(url: String, key: String): String = "$url#$PARAM=$key"

    /** الرابط من نص لصقه المستخدم (قد يحيط به كلام)؛ null إن لم يكن رابط ملاحظات. */
    fun parse(text: String, now: Long): NotesLink? {
        val candidate = text.split(Regex("\\s+")).firstOrNull { "#" in it && PARAM in it } ?: return null
        val m = LINK.matchEntire(candidate.trim().trimEnd('.', ',', ')', '>')) ?: return null
        if (NotesCrypto.keyOf(m.groupValues[3]) == null) return null
        return NotesLink(gistId = m.groupValues[2], url = m.groupValues[1], key = m.groupValues[3], at = now)
    }

    /**
     * أساس واجهة REST لرابط gist: gist.github.com → api.github.com، وخادم حساب GitHub معروف ([accounts]) →
     * واجهته، وخادم GitHub Enterprise آخر عبر https → /api/v3. null لرابط http لا حساب له.
     */
    fun apiBase(url: String, accounts: List<HostAccount>): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host == "gist.github.com") return GitHubEndpoints().apiBase
        accounts.firstOrNull { it.kind == WebHostKind.GITHUB && it.host == host && (uri.port <= 0 || it.port <= 0 || it.port == uri.port) }?.let { return it.apiBase }
        if (uri.scheme != "https") return null
        return "https://$host/api/v3"
    }

    /** حساب GitHub الذي يُقرأ به الرابط إن وُجد (حدّ طلبات أعلى)، وإلا يُقرأ بلا رمز. */
    fun accountFor(url: String, accounts: List<HostAccount>): HostAccount? {
        val base = apiBase(url, accounts) ?: return null
        return accounts.firstOrNull { it.kind == WebHostKind.GITHUB && it.apiBase == base && !it.signedOut }
    }
}

/** ملاحظات الروابط كما تُعرض في مستودع على هذا الجهاز. */
object SharedNotesView {
    /**
     * ملاحظات الروابط الظاهرة لمستودع [repoId] (هويته [key]): للقراءة فقط، بمعرّف لا يلتبس بملاحظات المستخدم،
     * وباسم كاتبها. ما كان من ملاحظات المستخدم نفسه ([own]: معرّفاتها) لا يتكرر.
     */
    fun forRepo(shared: List<SharedNotes>, links: List<NotesLink>, repoId: String, key: String, own: Set<String>): List<Note> {
        val shown = links.filter { !it.removed && !it.hidden }.mapTo(HashSet()) { it.gistId }
        return shared.filter { it.gistId in shown }.flatMap { s ->
            val b = s.bundle ?: return@flatMap emptyList()
            if (b.repo != key) return@flatMap emptyList()
            val who = b.authorName?.takeIf { it.isNotBlank() } ?: b.author ?: "?"
            b.notes.filter { it.id !in own }.map { it.copy(id = "${s.gistId}_${it.id}", repoId = repoId, author = who) }
        }
    }
}

/** ملف JSON واحد بكتابة ذرّية: حال المزامنة، وما قُرئ من الروابط. */
class JsonFile<T>(private val file: File, private val serializer: KSerializer<T>, private val empty: () -> T) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    fun load(): T = try {
        if (file.exists()) json.decodeFromString(serializer, file.readText()) else empty()
    } catch (_: Exception) {
        empty()
    }

    @Synchronized
    fun save(value: T) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(serializer, value))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    companion object {
        fun syncState(file: File) = JsonFile(file, NotesSyncState.serializer()) { NotesSyncState() }
        fun shared(file: File) = JsonFile(file, ListSerializer(SharedNotes.serializer())) { emptyList() }

        /** أين أُرسلت ملفات كل مستودع المحلية إلى gist (P4.56). */
        fun gistTargets(file: File) = JsonFile(file, ListSerializer(GistTarget.serializer())) { emptyList() }
    }
}
