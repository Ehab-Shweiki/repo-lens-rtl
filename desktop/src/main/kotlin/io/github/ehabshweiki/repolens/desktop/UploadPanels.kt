package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.UploadMode
import io.github.ehabshweiki.repolens.core.UploadNames
import io.github.ehabshweiki.repolens.core.UploadOptions
import kotlinx.coroutines.launch

/** وجهة ما يُضاف (P4.55): على الجهاز وحده، أو طلب سحب، أو commit على الفرع. */
private enum class Dest { LOCAL, PULL, COMMIT }

/**
 * نافذة إرسال الملفات المحلية إلى المستودع على GitHub (P4.55)، كما في أندرويد: أي الملفات، وإلى أين، ورسالة
 * الـ commit. ما لا يسمح به GitHub للحساب معطّل وسببه تحته.
 */
@Composable
fun UploadDialog(model: DesktopModel, ask: DesktopModel.UploadAsk) {
    val entry = model.state.repo(ask.repoId) ?: return
    val branch = entry.branch
    val scope = rememberCoroutineScope()
    val all = remember(ask) { (ask.paths + model.localPaths(ask.repoId)).distinct() }
    val chosen = remember(ask) { mutableStateListOf<String>().apply { addAll(ask.paths.ifEmpty { all }) } }
    val options by produceState<Result<UploadOptions>?>(null, ask) { value = model.uploadOptions(ask.repoId) }
    val existing by produceState(emptySet<String>(), ask) { value = model.inBranch(ask.repoId, all) }
    var dest by remember(ask) { mutableStateOf(if (ask.added) Dest.LOCAL else Dest.PULL) }
    var text by remember(ask) { mutableStateOf("") }
    var edited by remember(ask) { mutableStateOf(false) }
    var removeAfter by remember(ask) { mutableStateOf(true) }
    val allowed = options?.getOrNull()
    LaunchedEffect(allowed) {
        if (allowed == null) return@LaunchedEffect
        if (dest == Dest.PULL && !allowed.pullRequest || dest == Dest.COMMIT && !allowed.commit) {
            dest = if (ask.added) Dest.LOCAL else if (allowed.suggested == UploadMode.COMMIT) Dest.COMMIT else Dest.PULL
        }
    }
    val message = if (edited) text else UploadNames.message(chosen.toList(), existing)
    val close = { model.uploadAsk = null }
    AppAlertDialog(
        onDismissRequest = close,
        modifier = Modifier.widthIn(min = 460.dp, max = 620.dp),
        title = { Text(tr("إضافة إلى ${entry.name}", "Add to ${entry.name}")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (all.size > 1) {
                    Text(tr("الملفات: ${chosen.size} من ${all.size}", "Files: ${chosen.size} of ${all.size}"), style = MaterialTheme.typography.labelLarge)
                    Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                        all.forEach { p ->
                            val on = p in chosen
                            Row(Modifier.fillMaxWidth().clickable { if (on) chosen.remove(p) else chosen.add(p) }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(on, onCheckedChange = { if (on) chosen.remove(p) else chosen.add(p) })
                                Text(p, maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(p)))
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                } else {
                    Text(all.firstOrNull().orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
                Text(tr("إلى أين", "Where to"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
                if (ask.added) {
                    DestRow(dest == Dest.LOCAL, true, tr("على هذا الجهاز وحده", "On this device only"), tr("ملف محلي بجانب النسخة، خارج git، كما كان.", "A local file beside the copy, outside git, as before.")) { dest = Dest.LOCAL }
                }
                DestRow(
                    dest == Dest.PULL, allowed?.pullRequest == true, tr("طلب سحب (Pull Request)", "A pull request"),
                    tr("فرع جديد فيه الملفات، يراجَع قبل أن تدخل ${ltr(branch)}.", "A new branch with the files, reviewed before they join $branch."),
                ) { dest = Dest.PULL }
                DestRow(
                    dest == Dest.COMMIT, allowed?.commit == true, tr("commit على ${ltr(branch)}", "A commit on $branch"),
                    if (allowed?.canPush == true && allowed.branchProtected) tr("${ltr(branch)} محمي: التغييرات تمر عبر طلب سحب.", "$branch is protected: changes go through a pull request.")
                    else tr("في الفرع مباشرة: يراه الجميع فوراً.", "Straight into the branch: everyone sees it at once."),
                ) { dest = Dest.COMMIT }
                val o = options
                when {
                    o == null -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("يُسأل GitHub عمّا يسمح به للحساب…", "Asking GitHub what the account may do…"), style = MaterialTheme.typography.bodySmall)
                    }
                    o.isFailure -> Note(tr("تعذّر سؤال GitHub: ", "Could not ask GitHub: ") + model.uploadProblem(o.exceptionOrNull()!!, branch), error = true)
                    o.getOrNull()?.canPush == false -> Note(
                        tr("لا يكتب الحساب في هذا المستودع. طلب السحب من نسخة متفرعة (fork) لم يُدعم بعد.", "The account may not write in this repository. A pull request from a fork is not supported yet."),
                        error = true,
                    )
                }
                if (dest != Dest.LOCAL) {
                    OutlinedTextField(
                        message, { text = it; edited = true },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text(if (dest == Dest.PULL) tr("العنوان ورسالة الـ commit", "Title and commit message") else tr("رسالة الـ commit", "Commit message")) },
                        maxLines = 3,
                    )
                }
                if (dest == Dest.COMMIT) {
                    Row(Modifier.fillMaxWidth().clickable { removeAfter = !removeAfter }.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(removeAfter, onCheckedChange = { removeAfter = it })
                        Text(tr("حذف النسخ المحلية بعد أن تصل إلى الفرع", "Remove the local copies once they are in the branch"))
                    }
                    if (removeAfter) Note(tr("تذهب معها نسخها السابقة على هذا الجهاز. والنسخة التي تغيّرت في الأثناء تبقى.", "Their earlier versions on this device go with them. A copy changed in the meantime stays."))
                }
            }
        },
        confirmButton = {
            val ready = dest == Dest.LOCAL || (chosen.isNotEmpty() && (if (dest == Dest.PULL) allowed?.pullRequest else allowed?.commit) == true)
            TextButton(
                enabled = ready,
                onClick = {
                    val paths = chosen.toList()
                    when (dest) {
                        Dest.LOCAL -> close()
                        Dest.PULL -> scope.launch { model.sendLocalFiles(ask.repoId, paths, UploadMode.PULL_REQUEST, message, removeAfter = false) }
                        Dest.COMMIT -> scope.launch { model.sendLocalFiles(ask.repoId, paths, UploadMode.COMMIT, message, removeAfter) }
                    }
                },
            ) {
                Text(
                    when (dest) {
                        Dest.LOCAL -> tr("إبقاؤها على الجهاز", "Keep on this device")
                        Dest.PULL -> tr("فتح طلب سحب", "Open a pull request")
                        Dest.COMMIT -> tr("commit إلى ${ltr(branch)}", "Commit to $branch")
                    },
                )
            }
        },
        dismissButton = { if (!ask.added) TextButton(onClick = close) { Text(tr("إلغاء", "Cancel")) } },
    )
}

@Composable
private fun DestRow(selected: Boolean, enabled: Boolean, label: String, note: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        Column(Modifier.padding(top = 12.dp)) {
            val alpha = if (enabled) 1f else 0.38f
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.6f))
        }
    }
}

@Composable
private fun Note(text: String, error: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}
