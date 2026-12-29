package io.github.ehabshweiki.repolens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.Comment
import io.github.ehabshweiki.repolens.core.CommentTarget
import io.github.ehabshweiki.repolens.core.CommentText
import io.github.ehabshweiki.repolens.core.RemoteComment
import io.github.ehabshweiki.repolens.core.RemoteMark
import io.github.ehabshweiki.repolens.core.CommentType
import io.github.ehabshweiki.repolens.core.GitHubErrorKind
import io.github.ehabshweiki.repolens.core.SendFailure
import io.github.ehabshweiki.repolens.core.LineRange
import io.github.ehabshweiki.repolens.core.Part

/*
 * لوحات التعليق تُرسم داخل الشاشة تحت العارض، لا في نافذة حوار: يبقى النص المعلَّق عليه ظاهراً
 * فوقها أثناء الكتابة.
 */

val NoteColor = Color(0xFF9A6700)

/** لون ما قُرئ من GitHub، كما في شارته في العارض. */
val RemoteColor = Color(0xFF8250DF)

/** اسم المستخدم على GitHub كما يُكتب. علامتا الاتجاه تُبقيان @ قبل الاسم وسط نص عربي (Android 9 لا يعرف محارف العزل). */
fun mention(login: String): String = "\u200E@$login\u200E"

fun commentTypeLabel(type: CommentType): Int = when (type) {
    CommentType.NOTE -> R.string.comment_type_note
    CommentType.QUESTION -> R.string.comment_type_question
    CommentType.SUGGESTION -> R.string.comment_type_suggestion
    CommentType.ERROR -> R.string.comment_type_error
}

/** الألوان نفسها التي تأخذها شارات التعليق في العارض. */
fun commentTypeColor(type: CommentType): Color = when (type) {
    CommentType.NOTE -> NoteColor
    CommentType.QUESTION -> ModifiedColor
    CommentType.SUGGESTION -> AddedColor
    CommentType.ERROR -> RemovedColor
}

/** «السطر 6» أو «السطور 3-4». علامة الاتجاه تمنع انقلاب المدى إلى «4-3» بعد كلمة عربية. */
@Composable
fun linesLabel(range: LineRange): String =
    stringResource(if (range.count == 1) R.string.comment_line else R.string.comment_lines, "‎$range‎")

/**
 * حالة إرسال التعليق: «لم يُرسل بعد»، «ينتظر الإرسال»، «تعليق مراجعة على Pull Request رقم 7»...
 * [sendable] خطأ لمستودع ليس على GitHub: تعليقه يبقى على الجهاز.
 */
@Composable
fun commentStatus(c: Comment, sending: Boolean, sendable: Boolean): String {
    val sent = c.sent
    // معرّف النص يُختار أولاً ثم يُقرأ بنداء واحد (انظر الملاحظة في CommentComposer)
    val id = when {
        sent != null -> when (sent.target) {
            CommentTarget.REVIEW -> R.string.comment_sent_review
            CommentTarget.COMMIT -> R.string.comment_sent_commit
            CommentTarget.ISSUE -> R.string.comment_sent_issue
        }
        sending -> R.string.comment_status_sending
        c.queued -> R.string.comment_status_queued
        !sendable -> R.string.comment_status_local
        else -> R.string.comment_not_sent
    }
    return stringResource(id, sent?.number ?: 0)
}

/** سبب رفض GitHub لتعليق، وما يستطيع المستخدم فعله. */
@Composable
fun failureText(f: SendFailure, reply: Boolean = false): String {
    val permission = f.permission
    val (id, arg) = when {
        f.status == 410 -> R.string.send_fail_issues_off to ""
        reply && f.kind == GitHubErrorKind.NOT_FOUND -> R.string.send_fail_thread_gone to ""
        f.kind == GitHubErrorKind.FORBIDDEN && permission != null ->
            (if (permission.startsWith("pull_requests=read")) R.string.send_fail_pull_permission else R.string.send_fail_permission) to permission
        f.kind == GitHubErrorKind.NOT_FOUND -> R.string.send_fail_not_found to ""
        else -> R.string.send_fail_forbidden to f.message
    }
    return stringResource(id, arg)
}

/** السطور المختارة ونصها بعد القراءة من المستودع؛ كلاهما null إن لم يكن فيها نص. */
data class Quoted(val range: LineRange?, val text: String?)

/** ما يكتبه المستخدم في لوحة التعليق قبل الحفظ. */
class CommentDraft(editing: Comment?) {
    var type by mutableStateOf(editing?.type ?: CommentType.NOTE)
    var body by mutableStateOf(editing?.body.orEmpty())
    /** null ما دام المستخدم لم يعدّل النص المقترح: يبدأ من نص السطور نفسها. */
    var suggestion by mutableStateOf(editing?.suggestion)
    /** العناصر الأخرى المحفوظة مع التعليق (في التعديل فقط؛ في التعليق الجديد تأتي من العارض). */
    val more = mutableStateListOf<Part>().apply { addAll(editing?.more.orEmpty()) }
    /** الجملة التي يخصّها التعليق، أو null إن كان على العنصر كله. */
    var sentence by mutableStateOf(editing?.sentence)
}

@Composable
internal fun Panel(content: @Composable () -> Unit) {
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column {
            HorizontalDivider()
            content()
        }
    }
}

/** في وضع التعليق قبل اختيار شيء: ما المطلوب، وكيف يُلغى. [forExisting] لإضافة عنصر إلى تعليق محفوظ. */
@Composable
fun CommentHint(forExisting: Boolean = false, onCancel: () -> Unit) {
    Panel {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AddComment, null, Modifier.size(20.dp))
            Text(
                stringResource(if (forExisting) R.string.comment_adding_to_hint else R.string.comment_hint),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

/** عنصر اختير ليُضاف إلى تعليق محفوظ: نصه وزر الإضافة. */
@Composable
fun AddElementPanel(range: LineRange?, quote: String?, maxHeight: Dp, onCancel: () -> Unit, onAdd: () -> Unit) {
    val noTextLabel = stringResource(R.string.comment_no_text)
    val label = if (range != null) linesLabel(range) else ""
    val preview = quote?.lineSequence()?.filter { it.isNotBlank() }?.joinToString("\n") ?: if (range == null && quote == null) "…" else noTextLabel
    Panel {
        Column(Modifier.heightIn(max = maxHeight).padding(horizontal = 12.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = onAdd, enabled = range != null && quote != null) { Text(stringResource(R.string.comment_add_to)) }
                }
            }
            Quote(preview, maxLines = 3)
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * لوحة كتابة تعليق جديد أو تعديل تعليق محفوظ.
 * [quote] نص السطور، أو null ما دام يُقرأ. [onExtend] غير null لتعليق جديد: يوسّع السطور أو يقلّصها.
 */
@Composable
fun CommentComposer(
    draft: CommentDraft,
    range: LineRange?,
    quote: String?,
    onExtend: ((Int) -> Unit)?,
    maxHeight: Dp,
    noText: Boolean = false,
    /** لردّ على تعليق من GitHub: اسم صاحبه. الردّ نص فقط، و[quote] حينها نص التعليق المردود عليه. */
    replyTo: String? = null,
    /** العناصر الأخرى للتعليق نفسه (بعد الأول) ونصوصها. */
    elements: List<Part> = emptyList(),
    /** إزالة عنصر بموضعه في [elements]؛ null حين تُزال باللمس في العارض. */
    onRemoveElement: ((Int) -> Unit)? = null,
    /** «أضف عنصراً»؛ null إن لم يمكن. */
    onAddElement: (() -> Unit)? = null,
    /** العارض ينتظر لمسة على عنصر جديد. */
    waitingElement: Boolean = false,
    /** يزيل العنصر الأول (الذي سطوره في الرأس) من التعليق؛ يُعرض حين يكون معه عناصر أخرى. */
    onRemoveSelection: (() -> Unit)? = null,
    /** يتراجع عن «أضف عنصراً» وهو منتظر: يعود آخر ما أُضيف هو المختار الجاري. */
    onUndoAdd: (() -> Unit)? = null,
    /** ما حدّده المستخدم من نص داخل العناصر المختارة. */
    selectedText: String = "",
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    val reply = replyTo != null
    val suggesting = !reply && draft.type == CommentType.SUGGESTION
    val changedText = suggesting && draft.suggestion != null && draft.suggestion != quote
    val canSave = quote != null && range != null && (draft.body.isNotBlank() || changedText)
    // النصوص تُحسب هنا لا داخل معاملات العناصر: استدعاء مشروط هناك أفسد شجرة الواجهة عند تغيّر السطور
    val lines = when {
        reply -> stringResource(R.string.reply_to, mention(replyTo.orEmpty()))
        range != null -> linesLabel(range)
        else -> ""
    }
    val bodyLabel = stringResource(if (reply) R.string.reply_body else R.string.comment_body)
    val noTextLabel = stringResource(R.string.comment_no_text)
    // المعاينة سطران فقط: الأسطر الفارغة بين الكتل لا تأخذ مكان النص
    val preview = quote?.lineSequence()?.filter { it.isNotBlank() }?.joinToString("\n") ?: if (noText) noTextLabel else "…"
    Panel {
        // الرأس (السطور والحفظ) ثابت، والحقول تحته تُمرَّر إن ضاقت المساحة
        Column(Modifier.heightIn(max = maxHeight).padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    lines,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp),
                )
                if (onExtend != null) {
                    IconButton(onClick = { onExtend(-1) }) { Icon(Icons.Filled.Remove, stringResource(R.string.comment_shrink)) }
                    IconButton(onClick = { onExtend(1) }) { Icon(Icons.Filled.Add, stringResource(R.string.comment_extend)) }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.save)) }
                }
            }
          Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (onRemoveSelection != null && elements.isNotEmpty()) {
                // أكثر من عنصر: لكل منها زر إزالة، ومنها الأول
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Quote(preview, maxLines = 2) }
                    IconButton(onClick = onRemoveSelection) { Icon(Icons.Filled.Close, stringResource(R.string.comment_remove_element)) }
                }
            } else {
                Quote(preview, maxLines = 2)
            }
            if (!reply) {
                Elements(draft, elements, onRemoveElement, onAddElement, waitingElement, onUndoAdd, selectedText)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (type in CommentType.entries) {
                        FilterChip(
                            selected = draft.type == type,
                            onClick = { draft.type = type },
                            label = { Text(stringResource(commentTypeLabel(type))) },
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
            }
            OutlinedTextField(
                value = draft.body,
                onValueChange = { draft.body = it },
                label = { Text(bodyLabel) },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            if (suggesting) {
                OutlinedTextField(
                    value = draft.suggestion ?: quote.orEmpty(),
                    onValueChange = { draft.suggestion = it },
                    label = { Text(stringResource(R.string.comment_suggestion)) },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
          }
        }
    }
}

/** عناصر التعليق الأخرى وزر إضافة عنصر، ثم خيار حصر التعليق في جملة محدَّدة. */
@Composable
private fun Elements(
    draft: CommentDraft,
    elements: List<Part>,
    onRemove: ((Int) -> Unit)?,
    onAdd: (() -> Unit)?,
    waiting: Boolean,
    onUndoAdd: (() -> Unit)?,
    selectedText: String,
) {
    elements.forEachIndexed { i, part ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.comment_also_on, linesLabel(part.range)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Quote(part.quote.lineSequence().filter { it.isNotBlank() }.joinToString("\n"), maxLines = 1)
            }
            if (onRemove != null) {
                IconButton(onClick = { onRemove(i) }) { Icon(Icons.Filled.Close, stringResource(R.string.comment_remove_element)) }
            }
        }
    }
    if (waiting) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(stringResource(R.string.comment_adding_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            // الرجوع عن «أضف عنصراً»: آخر ما أُضيف يعود هو المختار الجاري
            if (onUndoAdd != null) TextButton(onClick = onUndoAdd) { Text(stringResource(R.string.comment_adding_undo)) }
        }
    } else if (onAdd != null) {
        TextButton(onClick = onAdd) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
            Text(stringResource(R.string.comment_add_element), modifier = Modifier.padding(start = 4.dp))
        }
    }
    val sentence = draft.sentence
    when {
        sentence != null -> FilterChip(
            selected = true,
            onClick = { draft.sentence = null },
            label = { Text("«$sentence»", maxLines = 2, overflow = TextOverflow.Ellipsis) },
        )
        selectedText.isNotBlank() -> FilterChip(
            selected = false,
            onClick = { draft.sentence = selectedText.take(300) },
            label = { Text(stringResource(R.string.comment_sentence_use)) },
        )
    }
}

@Composable
internal fun Quote(text: String, maxLines: Int, mono: Boolean = false) {
    // مقصوص: لمسه يعرضه كله (P4.53)
    FoldText(
        text,
        maxLines = maxLines,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = if (mono) FontFamily.Monospace else null,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/** نوع التعليق بلونه، ثم سطوره وحالة إرساله ووقته. */
@Composable
fun CommentMeta(comment: Comment, status: String, extra: String? = null) {
    val to = comment.replyTo
    // الردّ بلا نوع: مكانه اسم من يُردّ عليه
    val chip = if (to != null) stringResource(R.string.reply_to, mention(to.author)) else stringResource(commentTypeLabel(comment.type))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            chip,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.background(if (to != null) RemoteColor else commentTypeColor(comment.type), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Text(
            joinParts(extra, status, relativeTime(comment.sent?.at ?: comment.updatedAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** صاحب تعليق من GitHub ووقته، ونوعه إن بدأ نصه ببادئة من بادئاتنا. */
@Composable
fun RemoteMeta(c: RemoteComment, type: CommentType?, extra: String? = null) {
    val closed = if (c.closed) stringResource(R.string.issue_closed) else null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            mention(c.author),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.background(RemoteColor, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        if (type != null) {
            Text(
                stringResource(commentTypeLabel(type)),
                style = MaterialTheme.typography.labelMedium,
                color = commentTypeColor(type),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            joinParts(extra, closed, relativeTime(c.createdAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** «تعليق مراجعة على Pull Request رقم 7» أو «تعليق على الـ commit» أو «Issue رقم 20» أو «محادثة Pull Request رقم 7». */
@Composable
fun remoteWhere(c: RemoteComment): String = when {
    c.target == CommentTarget.REVIEW -> stringResource(R.string.comment_sent_review, c.pull ?: 0)
    c.target == CommentTarget.ISSUE && c.issue != null -> stringResource(R.string.comment_sent_issue, c.issue ?: 0)
    c.target == CommentTarget.ISSUE -> stringResource(R.string.comment_pull_conversation, c.pull ?: 0)
    else -> stringResource(R.string.comment_sent_commit)
}

/** ما يُفعل بتعليقات المستخدم من لوحة الكتلة. */
class CommentActions(
    val onEdit: (Comment) -> Unit,
    val onDelete: (Comment) -> Unit,
    val onSend: (Comment) -> Unit,
    val onOpen: (Comment) -> Unit,
)

/** ما كتبه المستخدم في تعليقه: جملته وعناصره ونصه واقتراحه وسبب رفضه. */
@Composable
private fun LocalContent(c: Comment) {
    c.sentence?.let { Column(Modifier.padding(top = 6.dp, end = 8.dp)) { Quote("«$it»", maxLines = 2) } }
    if (c.more.isNotEmpty()) {
        Text(
            stringResource(R.string.comment_more_elements, c.more.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    if (c.body.isNotEmpty()) Text(c.body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
    c.suggestion?.let {
        Text(stringResource(R.string.comment_suggestion), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
        Column(Modifier.padding(end = 8.dp)) { Quote(it, maxLines = 6, mono = true) }
    }
    c.failure?.let {
        Text(failureText(it, c.replyTo != null), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
    }
}

@Composable
private fun LocalComment(c: Comment, extra: String?, sending: Set<String>, sendable: Boolean, actions: CommentActions) {
    val busy = c.id in sending
    CommentMeta(c, commentStatus(c, busy, sendable), extra)
    LocalContent(c)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = { actions.onDelete(c) }, enabled = !busy) { Text(stringResource(R.string.delete)) }
        if (c.isSent) {
            TextButton(onClick = { actions.onOpen(c) }) { Text(stringResource(R.string.open_on_github)) }
        } else {
            TextButton(onClick = { actions.onEdit(c) }, enabled = !busy) { Text(stringResource(R.string.edit)) }
            if (sendable) TextButton(onClick = { actions.onSend(c) }, enabled = !busy) { Text(stringResource(R.string.send)) }
        }
    }
}

/**
 * ما على الكتلة التي لمس المستخدم شارتها: نقاشات GitHub أولاً (كل نقاش بردوده، ومعها ردود المستخدم
 * التي لم تُقرأ من GitHub بعد)، ثم تعليقات المستخدم. [sendable]: المستودع على GitHub.
 */
@Composable
fun CommentList(
    threads: List<RemoteMark>,
    repliesOf: (RemoteMark) -> List<Comment>,
    /** تعليق المستخدم الذي صار هذا التعليق على GitHub، إن كُتب في التطبيق: يُعرض بهيئته لا بهيئة GitHub. */
    originOf: (RemoteComment) -> Comment?,
    comments: List<Comment>,
    rangeOf: (Comment) -> LineRange,
    maxHeight: Dp,
    sending: Set<String>,
    sendable: Boolean,
    actions: CommentActions,
    onReply: (RemoteMark) -> Unit,
    onOpenUrl: (String) -> Unit,
    onClose: () -> Unit,
) {
    Panel {
        Column(Modifier.heightIn(max = maxHeight)) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.comments), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
            }
          Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            threads.forEachIndexed { i, mark ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                Column(Modifier.padding(start = 16.dp, end = 8.dp)) {
                    // أين النقاش: سطوره في النسخة المعروضة، وعلى أي Pull Request أو commit
                    Text(
                        joinParts(linesLabel(mark.range), remoteWhere(mark.thread.root)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    mark.thread.comments.forEachIndexed { n, c ->
                        // الردود مزاحة قليلاً عن أول تعليق
                        Column(Modifier.padding(start = if (n == 0) 0.dp else 12.dp, top = if (n == 0) 0.dp else 10.dp)) {
                            val origin = originOf(c)
                            if (origin != null) {
                                // كتبه المستخدم في التطبيق: لون نوعه وحالته، بلا @ (الشارة البنفسجية بـ @ لما كُتب على GitHub)
                                CommentMeta(origin, commentStatus(origin, origin.id in sending, sendable))
                                LocalContent(origin)
                            } else {
                                val (type, text) = CommentText.parse(c.body)
                                RemoteMeta(c, type)
                                // عنوان الـ Issue إن لم يكن نصه يبدأ به (ما أرسله التطبيق عنوانه أول سطر منه)
                                c.title?.takeIf { it.isNotBlank() && !text.contains(it.trimEnd('…')) }?.let {
                                    Text(it, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
                                }
                                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
                            }
                        }
                    }
                    for (mine in repliesOf(mark)) {
                        Column(Modifier.padding(start = 12.dp, top = 10.dp)) { LocalComment(mine, null, sending, sendable, actions) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onOpenUrl(mark.thread.comments.last().url) }) { Text(stringResource(R.string.open_on_github)) }
                        if (sendable) TextButton(onClick = { onReply(mark) }) { Text(stringResource(R.string.reply)) }
                    }
                }
            }
            comments.forEachIndexed { i, c ->
                if (i > 0 || threads.isNotEmpty()) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                Column(Modifier.padding(start = 16.dp, end = 8.dp)) { LocalComment(c, linesLabel(rangeOf(c)), sending, sendable, actions) }
            }
          }
        }
    }
}
