package io.github.ehabshweiki.repolens.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.ehabshweiki.repolens.core.FolderImport
import io.github.ehabshweiki.repolens.core.FolderNode
import java.io.InputStream

/**
 * مجلد اختاره المستخدم بـ SAF (`ACTION_OPEN_DOCUMENT_TREE`، P4.58)، يُقرأ بـ DocumentsContract: لا مسار له على
 * نظام الملفات، فمستودع git فيه يُنسخ `.git` منه أولاً ([FolderImport.mirror]). يُقرأ فقط، ولا يُكتب فيه شيء.
 * إذن القراءة يُحفظ عند الاختيار (takePersistableUriPermission)، فيقرؤه التحديث في الخلفية بعد إعادة التشغيل.
 */
class SafFolder private constructor(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val documentId: String,
    override val name: String,
    override val isDir: Boolean,
    override val length: Long,
) : FolderNode {
    companion object {
        private val COLUMNS = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE)

        /** أصل الشجرة [tree] كما اختيرت. */
        fun root(context: Context, tree: Uri): SafFolder {
            val id = DocumentsContract.getTreeDocumentId(tree)
            return SafFolder(context.contentResolver, tree, id, label(tree).substringAfterLast('/'), isDir = true, length = -1)
        }

        /** ما يُعرض من الشجرة: «Documents/notes» من «primary:Documents/notes»، أو الرابط كما هو. */
        fun label(tree: Uri): String =
            runCatching { DocumentsContract.getTreeDocumentId(tree).substringAfter(':') }.getOrNull()?.ifBlank { null } ?: tree.toString()
    }

    private val uri: Uri get() = DocumentsContract.buildDocumentUriUsingTree(tree, documentId)

    override fun children(): List<FolderNode> {
        val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
        val out = mutableListOf<SafFolder>()
        val cursor = try {
            resolver.query(kids, COLUMNS, null, null, null)
        } catch (e: SecurityException) {
            // سُحب الإذن، أو لم يعد المجلد موجوداً
            throw FolderImport.FolderGone()
        } ?: throw FolderImport.FolderGone()
        cursor.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val dir = c.getString(2) == Document.MIME_TYPE_DIR
                val size = if (dir || c.isNull(3)) -1L else c.getLong(3)
                out += SafFolder(resolver, tree, id, name, dir, size)
            }
        }
        return out.sortedBy { it.name }
    }

    override fun open(): InputStream = try {
        resolver.openInputStream(uri)
    } catch (e: SecurityException) {
        null
    } ?: throw FolderImport.FolderGone()

    override fun exists(): Boolean = runCatching {
        resolver.query(uri, arrayOf(Document.COLUMN_MIME_TYPE), null, null, null)?.use { c ->
            c.moveToFirst() && c.getString(0) == Document.MIME_TYPE_DIR
        } ?: false
    }.getOrDefault(false)
}
