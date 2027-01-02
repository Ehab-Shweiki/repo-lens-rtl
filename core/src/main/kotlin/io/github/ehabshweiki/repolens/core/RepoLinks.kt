package io.github.ehabshweiki.repolens.core

/**
 * أين يذهب رابط في ملف إلى ملف أو مجلد في المستودع نفسه (العارض يرسل `{kind:"repo", path, ref?, anchor?, line?,
 * lineEnd?}`). مشترك بين أندرويد وسطح المكتب (P5.12): كان سطح المكتب يقرأ الرابط من رأس فرع المستودع المختار في
 * القائمة، فيضيع المرجع والسطر الأخير والملف المحلي، ورابط في ملف مفتوح من خارج التطبيق.
 */
object RepoLinks {
    data class Link(
        val path: String,
        /** مرجع رابط `github.com/.../blob/<ref>/...`. */
        val ref: String? = null,
        val anchor: String? = null,
        val line: Int? = null,
        val lineEnd: Int? = null,
    )

    /**
     * النسخة التي يُقرأ منها رابط في [current]: نسخة الملف أو المجلد المعروض، وجهة المقارنة الجديدة؛ null لرأس
     * الفرع. نسخة ملف محلي (P4.50) ليست في git، فرابطه من رأس الفرع كالملف المحلي نفسه.
     */
    fun currentRev(current: Location?): String? = when (current) {
        is Location.File -> current.rev?.takeIf { !current.local && !LocalFiles.isLocalRev(it) }
        is Location.Diff -> current.rev?.takeIf { !LocalFiles.isLocalRev(it) }
        is Location.Dir -> current.rev
        else -> null
    }

    /**
     * هدف [link] في مستودع [repoId] على الفرع [branch]: مجلد أو ملف بمرساته وسطريه، في النسخة المعروضة أو في مرجع
     * الرابط إن كان في النسخة المحلية. وما ليس في git على رأس الفرع قد يكون ملفاً محلياً أُضيف باليد ([local]).
     * null إن لم يوجد: يقول التطبيق ذلك.
     */
    fun resolve(repoId: String, branch: String, repo: GitRepo, local: LocalFiles?, current: Location?, link: Link): Location? {
        val base = currentRev(current)
        val rev = when {
            link.ref == null -> base
            link.ref == branch -> null
            repo.resolveCommit(link.ref) != null -> link.ref
            else -> base
        }
        return when (repo.pathType(rev ?: branch, link.path)) {
            PathType.DIR -> Location.Dir(repoId, link.path, rev)
            PathType.FILE -> Location.File(repoId, link.path, rev, anchor = link.anchor, line = link.line, lineEnd = link.lineEnd)
            PathType.NONE -> local?.takeIf { rev == null }?.let { files ->
                when {
                    files.isFile(link.path) -> Location.File(repoId, link.path, anchor = link.anchor, line = link.line, lineEnd = link.lineEnd, local = true)
                    files.isDir(link.path) -> Location.Dir(repoId, link.path)
                    else -> null
                }
            }
        }
    }

    /** رابط في ملف فُتح من خارج التطبيق (P4.51): إلى ملف فُتح معه، ولا مستودع وراءه. */
    fun resolveOpened(opened: LocalFiles?, link: Link): Location? =
        if (opened?.isFile(link.path) == true) OpenedFiles.location(link.path) else null
}
