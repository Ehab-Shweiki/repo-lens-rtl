package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.Note
import io.github.ehabshweiki.repolens.core.NoteFilter
import io.github.ehabshweiki.repolens.core.NoteHistory
import io.github.ehabshweiki.repolens.core.NoteHistoryView
import io.github.ehabshweiki.repolens.core.NoteStage
import io.github.ehabshweiki.repolens.core.NotePart
import io.github.ehabshweiki.repolens.core.NoteSelection
import java.time.Instant

/** لون الملاحظات السريعة، كما في أندرويد وفي شاراتها في العارض. */
val QuickNoteColor = Color(0xFF1A7F37)
private val GoneColor = Color(0xFF6E7781)

/** عبارة في ملاحظة تُكتب. [key] لعبارة جديدة تبقى مظلَّلة في العارض حتى الحفظ، وnull لعبارة محفوظة. */
class DraftPart(val part: NotePart, val key: String?)

/**
 * ملاحظة تُكتب الآن، كما في أندرويد: جديدة على العبارة [selection] من النسخة [commit]، أو تعديل محفوظة
 * ([editing]). تُضاف إليها عبارات أخرى تُظلَّل وهي مفتوحة، فتشترك في نصها وتاريخها.
 */
class NoteDraft(selection: NoteSelection?, val editing: Note?, commit: String?) {
    var body by mutableStateOf(editing?.body.orEmpty())
    val parts = mutableStateListOf<DraftPart>().apply {
        editing?.parts?.forEach { add(DraftPart(it, null)) }
        if (selection != null && commit != null) add(DraftPart(selection.toPart(commit), FIRST))
    }
    private var next = 1

    /** العبارة المحدَّدة في العارض إحدى عبارات الملاحظة. */
    fun has(sel: NoteSelection) = parts.any { sel.sameAs(it.part) }

    /** تُضاف عبارة؛ يعود باسمها لتبقى مظلَّلة في العارض. */
    fun add(sel: NoteSelection, commit: String): String {
        val key = "k${next++}"
        parts.add(DraftPart(sel.toPart(commit), key))
        return key
    }

    companion object {
        /** اسم العبارة الأولى لملاحظة جديدة في العارض. */
        const val FIRST = "k0"
    }
}

private val NOTE_FILTERS: List<Pair<NoteFilter, String>>
    get() = listOf(
        NoteFilter.CURRENT to tr("الحالية: على نص بقي كما كان", "Current: on text as it was"),
        NoteFilter.PREVIOUS to tr("السابقة: على نص تغيّر أو حُذف", "Previous: on text that changed or was deleted"),
        NoteFilter.BOTH to tr("كلاهما", "Both"),
    )

/**
 * زر «الملاحظات» في شريط العارض: أيها يُرسم، وملاحظات الملف كلها في لوحتها، والملاحظات عبر GitHub في
 * الإعدادات ([onSync]، كأندرويد، P5.12).
 */
@Composable
fun NotesMenu(model: DesktopModel, onAll: () -> Unit, onSync: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val count = model.fileNotes.size
    Box {
        TextButton(onClick = { open = true }) { Text(if (count > 0) tr("الملاحظات ($count)", "Notes ($count)") else tr("الملاحظات", "Notes")) }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(tr("الملاحظات المعروضة", "Notes shown"), style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
            val filter = model.state.settings.noteFilter
            for ((value, label) in NOTE_FILTERS) {
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = { RadioButton(selected = filter == value, onClick = null) },
                    onClick = { open = false; model.setNoteFilter(value) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(tr("ملاحظات هذا الملف ($count)", "Notes on this file ($count)")) },
                enabled = count > 0,
                onClick = { open = false; onAll() },
            )
            DropdownMenuItem(text = { Text(tr("الملاحظات عبر GitHub…", "Notes on GitHub…")) }, onClick = { open = false; onSync() })
        }
    }
}

/** ترتيب عبارة من ملاحظة متعددة العبارات، كما في شارتها في العارض (2/3). */
@Composable
private fun PartIndex(i: Int, count: Int) {
    if (count < 2) return
    Text(
        "${i + 1}/$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = QuickNoteColor,
        modifier = Modifier.padding(end = 6.dp, top = 6.dp),
    )
}

/**
 * نص يُقصّ بـ «…» إن لم يتسع في [maxLines] سطراً، والنقر عليه حينئذ يعرضه كاملاً، والنقر ثانيةً يطويه
 * (P4.53). نص لم يُقصّ لا يُنقر، فلا يأخذ النقر مما تحته. [modifier] بعد النقر، فتُنقر الخلفية كلها.
 */
@Composable
internal fun FoldText(
    text: String,
    maxLines: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = Color.Unspecified,
) {
    var open by remember(text) { mutableStateOf(false) }
    var cut by remember(text) { mutableStateOf(false) }
    Text(
        text,
        maxLines = if (open) Int.MAX_VALUE else maxLines,
        overflow = TextOverflow.Ellipsis,
        style = style,
        color = color,
        onTextLayout = { r -> if (!open) cut = r.hasVisualOverflow || (r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)) },
        modifier = (if (cut || open) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClickLabel = if (open) tr("طيّ النص", "Fold the text") else tr("عرض النص كاملاً", "Show all of the text")) { open = !open } else Modifier).then(modifier),
    )
}

/** نص مقتبس (عبارة أو عنصر) باتجاهه هو، لا باتجاه الواجهة. مقصوص: النقر عليه يعرضه كله (P4.53). */
@Composable
private fun Quote(text: String, maxLines: Int) {
    FoldText(
        text,
        maxLines = maxLines,
        style = MaterialTheme.typography.bodySmall.copy(textDirection = directionOf(text)),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/**
 * كتابة ملاحظة: عباراتها (تُزال واحدة إن كانت أكثر من واحدة)، وزر يضيف العبارة المحدَّدة الآن في العارض
 * ([selection])، وحقل النص يأخذ التركيز. Ctrl+Enter يحفظ، وEscape يلغي.
 */
@Composable
fun NoteComposer(
    draft: NoteDraft,
    selection: NoteSelection?,
    onAdd: (NoteSelection) -> Unit,
    onRemove: (Int) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    synced: Boolean = false,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val canSave = draft.body.isNotBlank() && draft.parts.isNotEmpty()
    Column(modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (draft.editing != null) tr("تعديل الملاحظة", "Edit note") else tr("ملاحظة سريعة", "Quick note"),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = QuickNoteColor,
            )
            TextButton(onClick = onCancel) { Text(tr("إلغاء", "Cancel")) }
            Button(onClick = onSave, enabled = canSave) { Text(tr("حفظ", "Save")) }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            draft.parts.forEachIndexed { i, p ->
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                    PartIndex(i, draft.parts.size)
                    Column(Modifier.weight(1f)) { Quote("«${p.part.phrase}»", maxLines = 3) }
                    if (draft.parts.size > 1) {
                        IconButton(onClick = { onRemove(i) }, Modifier.size(32.dp)) { Icon(Icons.Filled.Close, tr("إزالة هذه العبارة", "Remove this phrase"), Modifier.size(18.dp)) }
                    }
                }
            }
            // عبارة أخرى محدَّدة في العارض: تُضاف إلى هذه الملاحظة
            if (selection != null && !draft.has(selection)) {
                TextButton(onClick = { onAdd(selection) }) { Text(tr("+ إضافة العبارة المحدّدة", "+ Add the selected phrase")) }
            } else {
                Text(
                    tr("تُضاف عبارة أخرى إلى هذه الملاحظة بتظليلها في العارض.", "Highlight another phrase in the viewer to add it to this note."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            OutlinedTextField(
                value = draft.body,
                onValueChange = { draft.body = it },
                placeholder = { Text(tr("نص الملاحظة", "Note text")) },
                minLines = 3,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).focusRequester(focus).onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        e.key == Key.Enter && e.isCtrlPressed -> { if (canSave) onSave(); true }
                        e.key == Key.Escape -> { onCancel(); true }
                        else -> false
                    }
                },
            )
            Text(
                // منذ P4.52 قد تُزامَن الملاحظات (مشفّرة) عبر gist: النص يقول ما يحدث لها الآن (P5.12)
                if (synced) {
                    tr("تُزامَن مشفّرةً عبر gist في حساب GitHub. Ctrl+Enter للحفظ.", "Synced, encrypted, through a gist in your GitHub account. Ctrl+Enter to save.")
                } else {
                    tr("على هذا الجهاز وحده ما لم تُشغَّل المزامنة (الإعدادات ← الملاحظات). Ctrl+Enter للحفظ.", "On this device only unless sync is on (Settings → Notes). Ctrl+Enter to save.")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private fun stateLabel(state: String?): String? = when (state) {
    "same" -> tr("على النص كما كان", "On the text as it was")
    "changed" -> tr("تغيّر عنصرها بعدها", "Its element changed since")
    "removed" -> tr("حُذفت عبارتها في هذه المقارنة", "Its phrase was deleted in this comparison")
    "gone" -> tr("حُذف ما كُتبت عليه", "What it was on was deleted")
    else -> null
}

/**
 * ملاحظات عبارة نُقرت في العارض، أو كل ملاحظات الملف: لكل منها حالها، ونسختها وتاريخها، وعباراتها
 * بترتيبها (1/3) كما في شاراتها، وما كُتبت عليه إن تغيّر، ونصها، وأزرارها. [states] حال كل ملاحظة كما
 * وجدها العارض، و[partStates] حال كل عبارة منها. [drawn]: ما رسمه العارض منها؛ لكل منها «الانتقال إليها».
 */
@Composable
fun NoteList(
    title: String,
    notes: List<Note>,
    states: Map<String, String>,
    partStates: Map<String, List<String>>,
    drawn: Set<String>,
    onEdit: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onGoTo: (Note) -> Unit,
    onOpenVersion: (Note) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    history: NoteHistoryView = NoteHistoryView.PREVIOUS,
    historyCount: Int = 3,
    loadStages: (suspend (Note) -> List<List<NoteStage>?>?)? = null,
    onOpenCommit: (Note, String) -> Unit = { _, _ -> },
    /** ترتيب كل commit على الفرع (P4.53): يُذكر مع رمزه حيث تذكر الملاحظة نسخة. فارغ: الرمز وحده. */
    numbers: Map<String, Int> = emptyMap(),
) {
    // سجلّ ملاحظة فُتح كله، ومراحل النص الذي كُتبت عليه لما طُلب منها (P4.51)
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val stages = remember { mutableStateMapOf<String, List<List<NoteStage>?>?>() }
    val loading = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()
    Column(modifier) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, tr("إغلاق", "Close")) }
        }
        HorizontalDivider()
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (notes.isEmpty()) {
                Text(tr("لا ملاحظات.", "No notes."), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            notes.forEachIndexed { i, n ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                val all = expanded[n.id] == true
                NoteItem(
                    n, states[n.id], partStates[n.id].orEmpty(), onEdit, onDelete, onOpenVersion, onGoTo.takeIf { n.id in drawn },
                    view = if (all) NoteHistoryView.LAST_N else history,
                    count = if (all) Int.MAX_VALUE / 2 else historyCount,
                    stages = stages[n.id],
                    hasStages = n.id in stages,
                    loadingStages = loading[n.id] == true,
                    onMore = { expanded[n.id] = true },
                    onLoadStages = loadStages?.let { load ->
                        {
                            loading[n.id] = true
                            scope.launch {
                                stages[n.id] = runCatching { load(n) }.getOrNull()
                                loading[n.id] = false
                            }
                        }
                    },
                    onOpenCommit = { c -> onOpenCommit(n, c) },
                    numbers = numbers,
                )
            }
        }
    }
}

@Composable
private fun NoteItem(
    n: Note,
    state: String?,
    each: List<String>,
    onEdit: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onOpenVersion: (Note) -> Unit,
    onGoTo: ((Note) -> Unit)?,
    view: NoteHistoryView,
    count: Int,
    stages: List<List<NoteStage>?>?,
    hasStages: Boolean,
    loadingStages: Boolean,
    onMore: () -> Unit,
    onLoadStages: (() -> Unit)?,
    onOpenCommit: (String) -> Unit,
    numbers: Map<String, Int>,
) {
    var ask by remember(n.id) { mutableStateOf(false) }
    val moved = state != null && state != "same"
    Column(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            stateLabel(state)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .background(if (state == "gone") GoneColor else QuickNoteColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.size(8.dp))
            }
            // ملاحظة غيره من رابط مشاركة (P4.52): اسم كاتبها، وتُقرأ فقط
            n.author?.let { who ->
                FoldText(
                    tr("من $who", "By $who"),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.size(8.dp))
            }
            // أول تسجيل: رمز نسختها وترتيبها على الفرع، والنقر عليه يعرضه كله إن قُصّ
            val first = NoteHistory.commitTag(n.first.commit, numbers)
            FoldText(
                tr("كُتبت أول مرة على $first · ", "First written on $first · ") + DATE.format(Instant.ofEpochMilli(n.first.at)),
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val parts = n.parts
        // حال العبارات إن اختلفت: لكل عبارة حالها تحتها
        val mixed = parts.size > 1 && each.filter { it.isNotEmpty() }.distinct().size > 1
        parts.forEachIndexed { k, p ->
            val partState = each.getOrNull(k)?.takeIf { it.isNotEmpty() } ?: state
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                PartIndex(k, parts.size)
                Column(Modifier.weight(1f)) {
                    Quote("«${p.phrase}»", maxLines = 2)
                    if (mixed) {
                        stateLabel(partState)?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = if (partState == "gone") GoneColor else QuickNoteColor)
                        }
                    }
                    // ما كُتبت عليه، إن لم يبقَ كما كان
                    if (partState != null && partState != "same" && p.context.isNotBlank()) {
                        Text(
                            tr("كُتبت على:", "Written on:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Quote(p.context, maxLines = if (parts.size > 1) 2 else 4)
                    }
                }
            }
        }
        NoteBodies(n, view, count, numbers, onMore)
        if (hasStages) NoteStagesBlock(n, stages, view, count, numbers, onMore, onOpenCommit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (ask) {
                // حذف بخطوتين في اللوحة نفسها: لا نافذة تُفتح فوق العارض
                Text(tr("تُحذف هذه الملاحظة؟", "Delete this note?"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { ask = false }) { Text(tr("إلغاء", "Cancel")) }
                TextButton(onClick = { ask = false; onDelete(n) }) { Text(tr("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }
            } else {
                if (onLoadStages != null && !hasStages) {
                    TextButton(enabled = !loadingStages, onClick = onLoadStages) { Text(tr("تغيّرات النص الذي كُتبت عليه", "Changes to the text it is on")) }
                }
                if (!n.readOnly) {
                    TextButton(onClick = { ask = true }) { Text(tr("حذف", "Delete")) }
                    TextButton(onClick = { onEdit(n) }) { Text(tr("تعديل", "Edit")) }
                }
                if (onGoTo != null) TextButton(onClick = { onGoTo(n) }) { Text(tr("الانتقال إليها", "Go to")) }
                if (moved) TextButton(onClick = { onOpenVersion(n) }) { Text(tr("فتح نسختها", "Open its version")) }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** نص الملاحظة وما سبقه (P4.51) بخيار العرض: الأقدم أولاً، لكلٍّ نسخته وتاريخه، والحالي آخراً. */
@Composable
private fun NoteBodies(n: Note, view: NoteHistoryView, count: Int, numbers: Map<String, Int>, onMore: () -> Unit) {
    val all = n.bodies
    val shown = NoteHistory.pick(all, view, count)
    val hidden = NoteHistory.hidden(all, view, count)
    if (hidden > 0) TextButton(onClick = onMore) { Text(tr("عرض $hidden من نصوصها السابقة", "Show $hidden earlier texts")) }
    shown.forEachIndexed { i, r ->
        val last = i == shown.lastIndex
        if (all.size > 1) {
            Text(
                (if (last) tr("نصها الآن", "Its text now") else tr("قبل تعديل", "Before an edit")) +
                    " · ${NoteHistory.commitTag(r.commit, numbers)} · ${DATE.format(Instant.ofEpochMilli(r.at))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Text(
            r.body,
            Modifier.padding(top = if (all.size > 1) 0.dp else 6.dp, end = 8.dp),
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(r.body)),
            color = if (last) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * مراحل النص الذي كُتبت عليه كل عبارة (P4.51): حين كُتبت، ثم كل commit غيّره فعلاً، بخيار العرض نفسه.
 * النقر على الـ commit يفتح الملف عليه.
 */
@Composable
private fun NoteStagesBlock(
    n: Note,
    all: List<List<NoteStage>?>?,
    view: NoteHistoryView,
    count: Int,
    numbers: Map<String, Int>,
    onMore: () -> Unit,
    onOpenCommit: (String) -> Unit,
) {
    Text(
        tr("تغيّرات النص الذي كُتبت عليه", "Changes to the text it is on"),
        style = MaterialTheme.typography.labelLarge,
        color = QuickNoteColor,
        modifier = Modifier.padding(top = 8.dp),
    )
    val none = tr("نسختها ليست في نسخة المستودع على هذا الجهاز.", "Its version is not in this copy of the repository.")
    if (all == null) {
        Text(none, style = MaterialTheme.typography.bodySmall)
        return
    }
    val parts = n.parts
    all.forEachIndexed { k, list ->
        if (parts.size > 1) PartIndex(k, parts.size)
        if (list == null) {
            Text(none, style = MaterialTheme.typography.bodySmall)
            return@forEachIndexed
        }
        if (list.size == 1) {
            Text(
                tr("لم يتغيّر النص منذ كُتبت الملاحظة.", "The text has not changed since the note was written."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val shown = NoteHistory.pick(list, view, count)
        val hidden = NoteHistory.hidden(list, view, count)
        if (hidden > 0) TextButton(onClick = onMore) { Text(tr("عرض $hidden من التغيّرات الأقدم", "Show $hidden earlier changes")) }
        shown.forEach { st ->
            val label = when {
                st === list.first() -> tr("حين كُتبت", "When written")
                st.text == null -> tr("حُذف", "Removed")
                st.hasPhrase -> tr("تغيّر", "Changed")
                else -> tr("تغيّر وزالت العبارة", "Changed, the phrase is gone")
            }
            // الـ commit برمزه وترتيبه زرّ يفتح الملف عليه، وما بعده (التاريخ والرسالة) يُعرض كله بالنقر إن قُصّ (P4.53)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onOpenCommit(st.commit) }) {
                    Text("$label · ${NoteHistory.commitTag(st.commit, numbers)}", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
                FoldText(
                    "${DATE.format(Instant.ofEpochSecond(st.time))} · ${st.message}",
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            st.text?.let { Quote(it, maxLines = 4) }
        }
    }
}

/**
 * لوحة الملاحظات بجانب العارض: كتابة ملاحظة إن كانت تُكتب، وإلا ملاحظات ما نُقر في العارض أو ملاحظات
 * الملف كلها ([all]). تكلّم العارض لتظليل العبارات وإبرازها، والنموذج لحفظها.
 */
@Composable
fun NotesPane(model: DesktopModel, viewer: ChromiumViewer, all: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val draft = model.noteDraft
    if (draft != null) {
        NoteComposer(
            draft = draft,
            selection = viewer.ui.noteSelection,
            synced = model.notesSync.state.connected,
            onAdd = { s -> model.addNotePhrase(s)?.let(viewer::holdNoteSelection) },
            onRemove = { i -> model.removeNotePhrase(i)?.let(viewer::dropNoteSelection) },
            onCancel = {
                // العبارات المضافة ولم تُحفظ يزول تظليلها، وإبراز عبارات الملاحظة المعدَّلة
                model.cancelNote()
                viewer.releaseNoteSelection()
                viewer.focusNotes(emptyList())
            },
            onSave = {
                if (model.saveNote() != null) {
                    viewer.releaseNoteSelection()
                    viewer.focusNotes(emptyList())
                }
            },
            modifier = modifier,
        )
        return
    }
    val fileNotes = model.fileNotes
    // ترتيب الـ commits على الفرع لما تذكره الملاحظات (P4.53)
    val repoId = model.location?.repoId
    val entry = repoId?.let { model.state.repo(it) }
    // وتتبع خيار «أرقام الـ commits» في السجل، كأندرويد (P5.12)
    val showNumbers = model.state.settings.showCommitNumbers
    val numbers by produceState(emptyMap<String, Int>(), repoId, entry?.branch, entry?.lastFetchedAt, showNumbers) {
        value = if (!showNumbers) emptyMap() else repoId?.let { model.commitNumbers(it) }.orEmpty()
    }
    val tapped = viewer.ui.tappedNotes
    val shown = if (all) fileNotes else fileNotes.filter { it.id in tapped }
    NoteList(
        title = if (all) tr("ملاحظات هذا الملف (${fileNotes.size})", "Notes on this file (${fileNotes.size})") else tr("الملاحظات", "Notes"),
        notes = shown,
        states = viewer.ui.noteStates,
        partStates = viewer.ui.notePartStates,
        drawn = viewer.ui.drawnNotes,
        onEdit = { n ->
            onClose()
            model.editNote(n)
            viewer.focusNotes(listOf(n.id))
        },
        onDelete = { n -> model.deleteNote(n.id) },
        // اللوحة بجانب العارض لا فوقه: تبقى مفتوحة للانتقال إلى غيرها
        onGoTo = { n -> viewer.revealNote(n.id) },
        onOpenVersion = { n ->
            onClose()
            model.navigate(Location.File(n.repoId, n.path, n.commit, line = n.line, lineEnd = n.lineEnd))
        },
        onClose = onClose,
        modifier = modifier,
        history = model.state.settings.noteHistory,
        historyCount = model.state.settings.noteHistoryCount,
        loadStages = { n -> model.noteStages(n) },
        onOpenCommit = { n, c -> model.navigate(Location.File(n.repoId, n.path, c)) },
        numbers = numbers,
    )
}

/** نص زر الملاحظة في شريط العارض، بأول العبارة المحدَّدة. */
fun noteButtonLabel(sel: NoteSelection?): String = when {
    sel == null -> tr("ملاحظة", "Note")
    sel.phrase.length <= 24 -> tr("ملاحظة على «${sel.phrase}»", "Note on “${sel.phrase}”")
    else -> tr("ملاحظة على «${sel.phrase.take(22)}…»", "Note on “${sel.phrase.take(22)}…”")
}
