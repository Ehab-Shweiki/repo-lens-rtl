package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.Comment
import io.github.ehabshweiki.repolens.core.CommentMarks
import io.github.ehabshweiki.repolens.core.CommentTarget
import io.github.ehabshweiki.repolens.core.CommentText
import io.github.ehabshweiki.repolens.core.CommentType
import io.github.ehabshweiki.repolens.core.LineRange
import io.github.ehabshweiki.repolens.core.Part
import io.github.ehabshweiki.repolens.core.RemoteComment
import io.github.ehabshweiki.repolens.core.RemoteMark
import io.github.ehabshweiki.repolens.core.RemoteThread
import io.github.ehabshweiki.repolens.core.SentIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** لون ما قُرئ من GitHub، كما في شارته في العارض. */
val RemoteColor = Color(0xFF8250DF)

/** ألوان أنواع التعليق، كما في شاراتها في العارض وفي أندرويد. */
fun typeColor(type: CommentType): Color = when (type) {
    CommentType.NOTE -> Color(0xFF9A6700)
    CommentType.QUESTION -> Color(0xFF1B81A8)
    CommentType.SUGGESTION -> Color(0xFF2EA043)
    CommentType.ERROR -> Color(0xFFF85149)
}

/** السطور المختارة ونصها بعد القراءة من المستودع؛ كلاهما null إن لم يكن فيها نص. */
data class Quoted(val range: LineRange?, val text: String?)

private val L = DesktopComments

/** «@login» معزولاً، فلا تنتقل @ إلى آخره وسط نص عربي. */
private fun mention(login: String) = ltr("@$login")

@Composable
private fun Badge(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
        modifier = Modifier.background(color, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * نص مقتبس باتجاهه هو. [mono] لنص مقترح يُستبدل بالسطور كما هو. مقصوص: النقر عليه يعرضه كله، كاقتباس
 * الملاحظة وكما في أندرويد (P4.53، P5.12).
 */
@Composable
private fun CQuote(text: String, maxLines: Int, mono: Boolean = false) {
    FoldText(
        text,
        maxLines = maxLines,
        style = MaterialTheme.typography.bodySmall.copy(textDirection = directionOf(text), fontFamily = if (mono) FontFamily.Monospace else null),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
private fun Small(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

private fun join(vararg parts: String?): String = parts.filterNot { it.isNullOrBlank() }.joinToString(" · ")

/** نوع التعليق بلونه (أو «رد على @...» للردّ)، ثم [extra] وحالته ووقته. */
@Composable
fun CommentMeta(c: Comment, status: String, extra: String? = null) {
    val to = c.replyTo
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (to != null) Badge(tr("رد على ${mention(to.author)}", "Reply to ${mention(to.author)}"), RemoteColor) else Badge(L.typeLabel(c.type), typeColor(c.type))
        Small(join(extra, status, DesktopGitHub.time(c.sent?.at ?: c.updatedAt)), modifier = Modifier.padding(start = 8.dp), maxLines = 2)
    }
}

/** صاحب تعليق من GitHub ووقته، ونوعه إن بدأ نصه ببادئة من بادئات التطبيق. */
@Composable
fun RemoteMeta(c: RemoteComment, type: CommentType?, extra: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Badge(mention(c.author), RemoteColor)
        if (type != null) Text(L.typeLabel(type), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, color = typeColor(type))
        Small(join(extra, if (c.closed) tr("مغلق", "Closed") else null, DesktopGitHub.time(c.createdAt)), modifier = Modifier.padding(start = 8.dp), maxLines = 2)
    }
}

/** ما كُتب في التعليق: جملته وعناصره ونصه واقتراحه وسبب رفضه. */
@Composable
private fun LocalContent(c: Comment) {
    c.sentence?.let { Column(Modifier.padding(top = 6.dp)) { CQuote("«$it»", maxLines = 2) } }
    if (c.more.isNotEmpty()) Small(tr("+${c.more.size} عناصر أخرى", if (c.more.size == 1) "+1 more element" else "+${c.more.size} more elements"), modifier = Modifier.padding(top = 6.dp))
    if (c.body.isNotEmpty()) {
        Text(c.body, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(c.body)))
    }
    c.suggestion?.let {
        Text(tr("النص المقترح بدل هذه السطور", "Suggested text to replace these lines"), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelSmall)
        CQuote(it, maxLines = 8, mono = true)
    }
    c.failure?.let { Small(L.failureText(it, c.replyTo != null), MaterialTheme.colorScheme.error, Modifier.padding(top = 6.dp), maxLines = 4) }
}

/** ما يُفعل بتعليق المستخدم. */
class CommentActions(
    val onEdit: (Comment) -> Unit,
    val onDelete: (Comment) -> Unit,
    val onSend: (Comment, asIssue: Boolean) -> Unit,
    val onOpen: (Comment) -> Unit,
)

@Composable
private fun LocalComment(c: Comment, extra: String?, sending: Set<String>, sendable: Boolean, actions: CommentActions) {
    val busy = c.id in sending
    CommentMeta(c, L.status(c, busy, sendable), extra)
    LocalContent(c)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = { actions.onDelete(c) }, enabled = !busy) { Text(tr("حذف", "Delete")) }
        if (c.isSent) {
            TextButton(onClick = { actions.onOpen(c) }) { Text(tr("فتح على GitHub", "Open on GitHub")) }
        } else {
            TextButton(onClick = { actions.onEdit(c) }, enabled = !busy) { Text(tr("تعديل", "Edit")) }
            if (sendable) {
                // الردّ يذهب إلى نقاشه وحده
                if (c.replyTo == null) TextButton(onClick = { actions.onSend(c, true) }, enabled = !busy) { Text(tr("إرسال كـ Issue", "Send as issue")) }
                Button(onClick = { actions.onSend(c, false) }, enabled = !busy) { Text(tr("إرسال", "Send")) }
            }
        }
    }
}

/**
 * لوحة التعليق بجانب العارض: كتابة تعليق على ما اختير في وضع التعليق، أو تعديل تعليق، أو ردّ على نقاش،
 * أو ما على الكتلة التي نُقرت شارتها. الإرسال يجري في [DesktopComments.scope]، فيبقى ولو أُغلقت اللوحة.
 */
@Composable
fun CommentPane(model: DesktopModel, viewer: ChromiumViewer, cu: CommentUi, onOpenAccount: () -> Unit, modifier: Modifier) {
    val loc = model.location ?: return
    val path = model.shownPath ?: return
    val commit = model.shownCommit
    val cm = model.comments
    val ui = viewer.ui
    val repoId = loc.repoId ?: return
    val fileRemote = cm.remote[repoId].orEmpty().filter { it.path == path }
    val fileComments = CommentMarks.own(cm.all, fileRemote, repoId, path)
    val sentIndex = SentIndex(cm.all.filter { it.repoId == repoId })
    val sendable = cm.canSend(repoId)
    // ردود المستخدم تُعرض داخل نقاشها ما دام مرسوماً
    val threadIds = cu.remoteMarks.map { it.thread.id }.toSet()
    // علامات العناصر الإضافية تحمل معرّف التعليق ثم #رقم
    val tappedIds = ui.tappedComments.map { it.substringBefore('#') }.toSet()
    val tapped = fileComments.filter { it.id in tappedIds && it.replyTo?.id !in threadIds }
    val tappedThreads = cu.remoteMarks.filter { "r${it.thread.id}" in ui.tappedComments }
    val draft = remember(loc, cu.editing?.id, cu.replying?.thread?.id, ui.commentMode) { CommentDraft(cu.editing) }
    val selection = ui.selection
    // نص السطور المختارة كما سيُحفظ (بلا أسطر فارغة في الطرفين): null ما دام يُقرأ
    val quoted by produceState<Quoted?>(null, commit, selection) {
        value = null
        if (commit != null && selection != null) {
            val q = withContext(Dispatchers.IO) { cm.quote(repoId, path, commit, selection) }
            value = Quoted(q?.first, q?.second)
        }
    }
    // كل عنصر آخر مع سطوره كما أبلغ بها العارض: بها يُزال منه
    val extraPairs by produceState(emptyList<Pair<LineRange, Part>>(), commit, ui.extras) {
        value = if (commit == null) emptyList() else withContext(Dispatchers.IO) {
            ui.extras.mapNotNull { r -> cm.quote(repoId, path, commit, r)?.let { (range, text) -> r to Part(range.line, range.lineEnd, text) } }
        }
    }
    val extras = extraPairs.map { it.second }
    val edited = cu.editing
    val answered = cu.replying
    val adding = cu.addingTo
    val actions = CommentActions(
        onEdit = { ui.tappedComments = emptyList(); viewer.setCommentMode(false); cu.editing = it },
        onDelete = { cm.delete(it.id) },
        onSend = { c, issue -> cm.send(listOf(c.id), asIssue = issue) },
        onOpen = { c -> c.sent?.let { model.browse(it.url) } },
    )
    Column(modifier) {
        when {
            edited != null -> CommentComposer(
                draft = draft,
                title = if (edited.replyTo != null) tr("تعديل الرد", "Edit reply") else tr("تعديل التعليق", "Edit comment"),
                range = cu.shownRange(edited),
                // لردّ: يُعرض التعليق المردود عليه إن بقي نقاشه
                quote = if (edited.replyTo == null) edited.quote
                else cu.remoteMarks.firstOrNull { it.thread.id == edited.replyTo?.id }?.thread?.comments?.last()?.let { CommentText.parse(it.body).second }.orEmpty(),
                replyTo = edited.replyTo?.author,
                elements = draft.more,
                onRemoveElement = { draft.more.removeAt(it) },
                // العناصر الجديدة تُختار من النسخة التي كُتب عليها التعليق فقط، فسطورها منها
                onAddElement = if (edited.replyTo == null && edited.commit == commit) {
                    {
                        val saved = cm.saveEdit(edited, draft)
                        cu.editing = null
                        cu.addingTo = saved
                        viewer.setCommentMode(true)
                    }
                } else null,
                onCancel = { cu.editing = null },
                onSave = {
                    cm.saveEdit(edited, draft)
                    cu.editing = null
                },
            )
            answered != null -> CommentComposer(
                draft = draft,
                title = tr("رد", "Reply"),
                range = answered.range,
                quote = CommentText.parse(answered.thread.comments.last().body).second,
                replyTo = answered.thread.comments.last().author,
                onCancel = { cu.replying = null },
                onSave = {
                    cm.reply(answered, draft.body)
                    cu.replying = null
                },
            )
            tapped.isNotEmpty() || tappedThreads.isNotEmpty() -> TappedList(
                threads = tappedThreads,
                repliesOf = { mark -> fileComments.filter { it.replyTo?.id == mark.thread.id } },
                originOf = sentIndex::of,
                comments = tapped,
                rangeOf = cu::shownRange,
                sending = cm.sending,
                sendable = sendable,
                signedIn = model.comments.hasAccount(repoId),
                actions = actions,
                onReply = { viewer.setCommentMode(false); cu.replying = it },
                onOpenUrl = model::browse,
                onOpenAccount = onOpenAccount,
                onClose = { ui.tappedComments = emptyList() },
            )
            // عنصر جديد لتعليق محفوظ: يُعرض نصه ويُضاف بزر
            ui.commentMode && adding != null && selection != null && commit != null -> AddElementPanel(
                quoted = quoted,
                onCancel = { viewer.setCommentMode(false); cu.addingTo = null },
                onAdd = {
                    val q = quoted
                    val range = q?.range
                    val text = q?.text
                    if (range != null && text != null) cm.addElement(adding.id, Part(range.line, range.lineEnd, text))
                    viewer.setCommentMode(false)
                    cu.addingTo = null
                },
            )
            ui.commentMode && adding == null && selection != null && commit != null -> CommentComposer(
                draft = draft,
                title = tr("تعليق جديد", "New comment"),
                range = quoted?.range,
                quote = quoted?.text,
                noText = quoted != null && quoted?.range == null,
                onExtend = viewer::extendSelection,
                elements = extras,
                onRemoveElement = { i -> extraPairs.getOrNull(i)?.let { viewer.removeElement(it.first) } },
                onRemoveSelection = { selection.let(viewer::removeElement) },
                onUndoAdd = viewer::undoAdd,
                onAddElement = if (quoted?.range != null) viewer::addSelection else null,
                waitingElement = ui.adding,
                selectedText = ui.selectedText,
                note = if (sendable) {
                    tr("يُحفظ على هذا الجهاز، ثم يُرسل إلى GitHub بزر «إرسال».", "Saved on this device, then sent to GitHub with the Send button.")
                } else {
                    tr("يُحفظ على هذا الجهاز؛ المستودع ليس على GitHub فلا يُرسل.", "Saved on this device only: the repository is not on GitHub, so it is not sent.")
                },
                onCancel = { viewer.setCommentMode(false) },
                onSave = {
                    val q = quoted
                    val range = q?.range
                    val text = q?.text
                    if (range != null && text != null) {
                        cm.create(range, text, draft, extras)
                        viewer.setCommentMode(false)
                    }
                },
            )
            ui.commentMode -> CommentHint(adding != null) { viewer.setCommentMode(false); cu.addingTo = null }
        }
    }
}

/** في وضع التعليق قبل اختيار شيء: ما المطلوب، وكيف يُلغى. [forExisting] لإضافة عنصر إلى تعليق محفوظ. */
@Composable
private fun CommentHint(forExisting: Boolean, onCancel: () -> Unit) {
    Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (forExisting) tr("إضافة عنصر", "Add element") else tr("تعليق", "Comment"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = onCancel) { Text(tr("إلغاء", "Cancel")) }
        }
        Text(
            if (forExisting) {
                tr("النقر على عنصر في العارض يضيفه إلى التعليق.", "Click an element in the viewer to add it to the comment.")
            } else {
                tr("النقر على فقرة أو سطر في العارض يختاره للتعليق عليه.", "Click a paragraph or line in the viewer to comment on it.")
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Small(tr("وتُحدَّد جملة داخل ما اختير بالفأرة ليكون التعليق عليها وحدها.", "To comment on one sentence only, select it with the mouse inside what you chose."), modifier = Modifier.padding(top = 6.dp), maxLines = 3)
    }
}

/** عنصر اختير ليُضاف إلى تعليق محفوظ: نصه وزر الإضافة. */
@Composable
private fun AddElementPanel(quoted: Quoted?, onCancel: () -> Unit, onAdd: () -> Unit) {
    val range = quoted?.range
    val preview = quoted?.text?.lineSequence()?.filter { it.isNotBlank() }?.joinToString("\n") ?: if (quoted == null) "…" else tr("لا نص في هذه السطور. يُختار سطر آخر.", "No text in these lines. Choose another line.")
    Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (range != null) L.linesLabel(range) else tr("إضافة عنصر", "Add element"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = onCancel) { Text(tr("إلغاء", "Cancel")) }
            Button(onClick = onAdd, enabled = range != null) { Text(tr("إضافة إلى التعليق", "Add to comment")) }
        }
        CQuote(preview, maxLines = 4)
    }
}

/**
 * كتابة تعليق أو ردّ: السطور، وتوسيعها، والعناصر الأخرى، والجملة، والنوع، والنص، والنص المقترح.
 * Ctrl+Enter يحفظ، وEscape يلغي.
 */
@Composable
private fun CommentComposer(
    draft: CommentDraft,
    title: String,
    range: LineRange?,
    quote: String?,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    noText: Boolean = false,
    onExtend: ((Int) -> Unit)? = null,
    /** لردّ على تعليق من GitHub: اسم صاحبه. الردّ نص فقط، و[quote] حينها نص التعليق المردود عليه. */
    replyTo: String? = null,
    elements: List<Part> = emptyList(),
    onRemoveElement: ((Int) -> Unit)? = null,
    onAddElement: (() -> Unit)? = null,
    waitingElement: Boolean = false,
    onRemoveSelection: (() -> Unit)? = null,
    onUndoAdd: (() -> Unit)? = null,
    selectedText: String = "",
    note: String? = null,
) {
    val reply = replyTo != null
    val suggesting = !reply && draft.type == CommentType.SUGGESTION
    val changedText = suggesting && draft.suggestion != null && draft.suggestion != quote
    val canSave = quote != null && range != null && (draft.body.isNotBlank() || changedText)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val preview = quote?.lineSequence()?.filter { it.isNotBlank() }?.joinToString("\n") ?: if (noText) tr("لا نص في هذه السطور. يُختار سطر آخر.", "No text in these lines. Choose another line.") else "…"
    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.size(8.dp))
            Small(
                when {
                    reply -> tr("على ${mention(replyTo.orEmpty())}", "to ${mention(replyTo.orEmpty())}")
                    range != null -> L.linesLabel(range)
                    else -> ""
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) { Text(tr("إلغاء", "Cancel")) }
            Button(onClick = onSave, enabled = canSave) { Text(tr("حفظ", "Save")) }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { CQuote(preview, maxLines = 4) }
                // أكثر من عنصر: لكل منها زر إزالة، ومنها الأول
                if (onRemoveSelection != null && elements.isNotEmpty()) {
                    IconButton(onClick = onRemoveSelection, Modifier.size(32.dp)) { Icon(Icons.Filled.Close, tr("إزالة هذا العنصر", "Remove this element"), Modifier.size(18.dp)) }
                }
            }
            if (onExtend != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onExtend(1) }) { Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(tr("ضمّ الكتلة التالية", "Include next block")) }
                    TextButton(onClick = { onExtend(-1) }) { Icon(Icons.Filled.Remove, null, Modifier.size(16.dp)); Text(tr("استبعاد الأخيرة", "Exclude last block")) }
                }
            }
            if (!reply) {
                elements.forEachIndexed { i, part ->
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("وكذلك: ", "Also: ") + L.linesLabel(part.range), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            CQuote(part.quote.lineSequence().filter { it.isNotBlank() }.joinToString("\n"), maxLines = 2)
                        }
                        if (onRemoveElement != null) {
                            IconButton(onClick = { onRemoveElement(i) }, Modifier.size(32.dp)) { Icon(Icons.Filled.Close, tr("إزالة هذا العنصر", "Remove this element"), Modifier.size(18.dp)) }
                        }
                    }
                }
                if (waitingElement) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Small(tr("النقر على عنصر آخر في العارض يضيفه إلى التعليق نفسه.", "Click another element in the viewer to add it to this comment."), MaterialTheme.colorScheme.primary, Modifier.weight(1f), maxLines = 2)
                        if (onUndoAdd != null) TextButton(onClick = onUndoAdd) { Text(tr("تراجع عن الإضافة", "Undo adding")) }
                    }
                } else if (onAddElement != null) {
                    TextButton(onClick = onAddElement) { Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(tr("إضافة عنصر آخر", "Add another element")) }
                }
                val sentence = draft.sentence
                when {
                    sentence != null -> FilterChip(selected = true, onClick = { draft.sentence = null }, label = { Text("«$sentence»", maxLines = 2, overflow = TextOverflow.Ellipsis) })
                    selectedText.isNotBlank() -> FilterChip(selected = false, onClick = { draft.sentence = selectedText.take(300) }, label = { Text(tr("التعليق على الجملة المحدَّدة وحدها", "Comment on the selected sentence only")) })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (type in CommentType.entries) {
                        FilterChip(selected = draft.type == type, onClick = { draft.type = type }, label = { Text(L.typeLabel(type), color = if (draft.type == type) typeColor(type) else Color.Unspecified) })
                    }
                }
            }
            OutlinedTextField(
                value = draft.body,
                onValueChange = { draft.body = it },
                placeholder = { Text(if (reply) tr("نص الرد", "Reply text") else tr("نص التعليق", "Comment text")) },
                minLines = 3,
                maxLines = 10,
                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(draft.body)),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).focusRequester(focus).onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        e.key == Key.Enter && e.isCtrlPressed -> { if (canSave) onSave(); true }
                        e.key == Key.Escape -> { onCancel(); true }
                        else -> false
                    }
                },
            )
            if (suggesting) {
                OutlinedTextField(
                    value = draft.suggestion ?: quote.orEmpty(),
                    onValueChange = { draft.suggestion = it },
                    label = { Text(tr("النص المقترح بدل هذه السطور", "Suggested text to replace these lines")) },
                    minLines = 2,
                    maxLines = 10,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            Small(listOfNotNull(note, tr("Ctrl+Enter للحفظ.", "Ctrl+Enter to save.")).joinToString(" "), modifier = Modifier.padding(top = 4.dp), maxLines = 3)
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * ما على الكتلة التي نُقرت شارتها: نقاشات GitHub أولاً (كلٌّ بردوده، ومعها ردود المستخدم التي لم تُقرأ من
 * GitHub بعد)، ثم تعليقات المستخدم.
 */
@Composable
private fun TappedList(
    threads: List<RemoteMark>,
    repliesOf: (RemoteMark) -> List<Comment>,
    originOf: (RemoteComment) -> Comment?,
    comments: List<Comment>,
    rangeOf: (Comment) -> LineRange,
    sending: Set<String>,
    sendable: Boolean,
    signedIn: Boolean,
    actions: CommentActions,
    onReply: (RemoteMark) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onClose: () -> Unit,
) {
    Column {
        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("التعليقات", "Comments"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, tr("إغلاق", "Close")) }
        }
        HorizontalDivider()
        if (sendable && !signedIn && comments.any { !it.isSent }) {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Small(tr("الإرسال يحتاج حساب GitHub لهذا المستودع.", "Sending needs a GitHub account for this repository."), modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenAccount) { Text(tr("الحساب…", "Account…")) }
            }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            threads.forEachIndexed { i, mark ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Small(join(L.linesLabel(mark.range), L.remoteWhere(mark.thread.root)), modifier = Modifier.padding(bottom = 6.dp))
                    mark.thread.comments.forEachIndexed { n, c ->
                        Column(Modifier.padding(start = if (n == 0) 0.dp else 12.dp, top = if (n == 0) 0.dp else 10.dp)) {
                            val origin = originOf(c)
                            if (origin != null) {
                                // كُتب في التطبيق: لون نوعه وحالته، بلا @
                                CommentMeta(origin, L.status(origin, origin.id in sending, sendable))
                                LocalContent(origin)
                            } else {
                                val (type, text) = CommentText.parse(c.body)
                                RemoteMeta(c, type)
                                c.title?.takeIf { it.isNotBlank() && !text.contains(it.trimEnd('…')) }?.let {
                                    Text(it, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall.copy(textDirection = directionOf(it)))
                                }
                                Text(text, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(text)))
                            }
                        }
                    }
                    for (mine in repliesOf(mark)) {
                        Column(Modifier.padding(start = 12.dp, top = 10.dp)) { LocalComment(mine, null, sending, sendable, actions) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onOpenUrl(mark.thread.comments.last().url) }) { Text(tr("فتح على GitHub", "Open on GitHub")) }
                        if (sendable) Button(onClick = { onReply(mark) }) { Text(tr("رد", "Reply")) }
                    }
                }
            }
            comments.forEachIndexed { i, c ->
                if (i > 0 || threads.isNotEmpty()) HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) { LocalComment(c, L.linesLabel(rangeOf(c)), sending, sendable, actions) }
            }
        }
    }
}

/**
 * تعليقات المستودع المختار في الشريط الجانبي: ما لم يُرسل أولاً، ثم ما أُرسل، ثم نقاشات GitHub. «إرسال الكل»
 * يرسل كل ما لم يُرسل، ومنه ما رُفض من قبل. النقر على تعليق أو نقاش يفتح ملفه عند سطوره.
 */
@Composable
fun CommentsPane(model: DesktopModel, onOpenAccount: () -> Unit, modifier: Modifier) {
    val entry = model.selected ?: return
    val cm = model.comments
    val scope = rememberCoroutineScope()
    val mine = cm.all.filter { it.repoId == entry.id }
        .sortedWith(compareBy<Comment> { it.isSent }.thenByDescending { it.sent?.at ?: it.updatedAt })
    // تعليق أرسله المستخدم ولم يردّ عليه أحد معروض في قائمته: لا يُكرَّر نقاشاً
    val sentIds = mine.mapNotNull { c -> c.sent?.let { it.target to it.remoteId } }.toSet()
    val threads = RemoteThread.of(cm.remote[entry.id].orEmpty())
        .filterNot { t -> t.comments.size == 1 && (t.root.target to t.root.id as Long?) in sentIds }
        .sortedByDescending { t -> t.comments.maxOf { it.createdAt } }
    val sendable = cm.canSend(entry.id)
    val signedIn = cm.hasAccount(entry.id)
    val toSend = if (sendable) mine.filter { !it.isSent && it.id !in cm.sending } else emptyList()
    val unsent = mine.count { !it.isSent }
    val sentIndex = SentIndex(mine)
    var menuFor by remember { mutableStateOf<String?>(null) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (unsent > 0) tr("لم تُرسل بعد: $unsent", "Not sent yet: $unsent") else tr("التعليقات", "Comments"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (sendable && signedIn) {
                IconButton(onClick = { scope.launch { cm.read(entry.id) } }) { Icon(Icons.Filled.Refresh, tr("قراءة التعليقات من GitHub", "Read comments from GitHub")) }
            }
            if (toSend.isNotEmpty()) {
                TextButton(onClick = { cm.send(toSend.map { it.id }, asIssue = null) }, enabled = cm.sending.isEmpty()) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr("إرسال الكل", "Send all"))
                }
            }
        }
        if (sendable && !signedIn && toSend.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Small(tr("الإرسال يحتاج حساب GitHub لهذا المستودع.", "Sending needs a GitHub account for this repository."), modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenAccount) { Text(tr("الحساب…", "Account…")) }
            }
        }
        if (!sendable && mine.isNotEmpty()) {
            Small(tr("تُرسل تعليقات مستودعات GitHub وحدها؛ تعليقات هذا المستودع تبقى على هذا الجهاز.", "Only comments on GitHub repositories are sent. This repository's comments stay on this device."), modifier = Modifier.padding(horizontal = 12.dp), maxLines = 3)
        }
        cm.summaries[entry.id]?.let { r ->
            // ما تعذّرت قراءته يُكتب «؟»: لا يُظنّ أن لا شيء هناك
            val unknown = tr("؟", "?")
            Small(
                if (r.pull != null) {
                    tr(
                        "قُرئ من GitHub: Pull Request رقم ${r.pull}، فيه ${r.review} تعليق مراجعة و${r.conversation?.toString() ?: unknown} في المحادثة.",
                        "Read from GitHub: pull request #${r.pull} with ${r.review} review comments and ${r.conversation?.toString() ?: unknown} conversation comments.",
                    )
                } else {
                    tr("قُرئ من GitHub: لا Pull Request مفتوح للفرع ${ltr(r.branch)}.", "Read from GitHub: no open pull request for branch ${ltr(r.branch)}.")
                },
                modifier = Modifier.padding(horizontal = 12.dp),
                maxLines = 3,
            )
            Small(
                tr(
                    "تعليقات الـ commits: ${r.commits?.toString() ?: unknown}. الـ Issues المربوطة بسطر: ${r.issues?.toString() ?: unknown}.",
                    "Commit comments: ${r.commits?.toString() ?: unknown}. Issues linked to a line: ${r.issues?.toString() ?: unknown}.",
                ),
                modifier = Modifier.padding(horizontal = 12.dp),
                maxLines = 2,
            )
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
        if (mine.isEmpty() && threads.isEmpty()) {
            Small(
                tr(
                    "لا تعليقات بعد. يُكتب تعليق بزر «تعليق» فوق ملف مفتوح، ثم بالنقر على فقرة أو سطر فيه.",
                    "No comments yet. To write one, press Comment above an open file, then click a paragraph or line in it.",
                ),
                modifier = Modifier.padding(12.dp),
                maxLines = 4,
            )
            return@Column
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(mine, key = { it.id }) { c ->
                val busy = c.id in cm.sending
                Row(
                    Modifier.fillMaxWidth().clickable { scope.launch { cm.open(c) } }.padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        CommentMeta(c, L.status(c, busy, sendable))
                        val text = c.body.ifEmpty { c.suggestion.orEmpty() }
                        Text(text, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(text)))
                        Small(join(ltr(c.path), L.linesLabel(c.range)))
                        c.failure?.let { Small(L.failureText(it, c.replyTo != null), MaterialTheme.colorScheme.error, maxLines = 3) }
                    }
                    Box {
                        IconButton(onClick = { menuFor = c.id }, enabled = !busy) { Icon(Icons.Filled.MoreVert, tr("المزيد", "More")) }
                        AppDropdownMenu(expanded = menuFor == c.id, onDismissRequest = { menuFor = null }) {
                            val sent = c.sent
                            if (sent != null) {
                                DropdownMenuItem(text = { Text(tr("فتح على GitHub", "Open on GitHub")) }, onClick = { menuFor = null; model.browse(sent.url) })
                            } else if (sendable) {
                                DropdownMenuItem(text = { Text(tr("إرسال", "Send")) }, onClick = { menuFor = null; cm.send(listOf(c.id)) })
                                if (c.replyTo == null) DropdownMenuItem(text = { Text(tr("إرسال كـ Issue", "Send as issue")) }, onClick = { menuFor = null; cm.send(listOf(c.id), asIssue = true) })
                            }
                            DropdownMenuItem(text = { Text(tr("حذف", "Delete")) }, onClick = { menuFor = null; cm.delete(c.id) })
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
            }
            if (threads.isNotEmpty()) {
                item(key = "github") { Small(tr("على GitHub: ${threads.size}", "On GitHub: ${threads.size}"), modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)) }
            }
            items(threads, key = { "t:${it.root.target}:${it.id}" }) { t ->
                val last = t.comments.last()
                val (type, text) = CommentText.parse(last.body)
                val replies = t.comments.size - 1
                // الـ Issue عنوانه أولاً ما دام لا ردّ بعده؛ ومع ردود يُعرض آخرها
                val headline = if (last === t.root) t.root.title?.takeIf { it.isNotBlank() } ?: text else text
                Column(Modifier.fillMaxWidth().clickable { scope.launch { cm.open(entry.id, t) } }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    val origin = sentIndex.of(last)
                    val extra = if (replies > 0) tr("الردود: $replies", "Replies: $replies") else null
                    if (origin != null) CommentMeta(origin, L.status(origin, origin.id in cm.sending, sendable), extra) else RemoteMeta(last, type, extra)
                    Text(headline, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(headline)))
                    Small(
                        when {
                            t.root.onFile -> join(ltr(t.root.path), L.linesLabel(t.root.anchor.range), if (t.root.target == CommentTarget.ISSUE) L.remoteWhere(t.root) else null)
                            t.root.target == CommentTarget.COMMIT -> tr("على الـ commit كله ${ltr(t.root.anchor.commit.take(7))}", "On the whole commit ${ltr(t.root.anchor.commit.take(7))}")
                            else -> L.remoteWhere(t.root)
                        },
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
            }
        }
    }
}
