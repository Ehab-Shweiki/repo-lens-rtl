package io.github.ehabshweiki.repolens.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.AppViewModel
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.GistUnfit
import io.github.ehabshweiki.repolens.core.UploadMode
import io.github.ehabshweiki.repolens.core.UploadNames
import io.github.ehabshweiki.repolens.core.UploadOptions

/**
 * وجهة ما يُضاف: على الجهاز وحده (كما كان)، أو إلى GitHub بطلب سحب أو commit (P4.55)، أو بطلب سحب من نسخة متفرعة
 * لمن لا يكتب في المستودع، أو إلى gist خارجه (P4.56).
 */
private enum class Dest { LOCAL, PULL, COMMIT, FORK, GIST }

/**
 * نافذة إرسال الملفات المحلية إلى المستودع على GitHub (P4.55): أي الملفات، وإلى أين (طلب سحب يراجَع، أو commit
 * على الفرع مباشرة)، ورسالة الـ commit. ما لا يسمح به GitHub للحساب يظهر معطّلاً وسببه تحته. بعد إضافة ملفات
 * للتو أول الخيارات أن تبقى على الجهاز وحده. لمن لا يكتب فيه: طلب سحب من نسخته المتفرعة؛ ولكلٍّ: gist (P4.56).
 */
@Composable
fun UploadDialog(vm: AppViewModel, ask: AppViewModel.UploadAsk) {
    val entry = vm.state.value.repos.firstOrNull { it.id == ask.repoId } ?: return
    val branch = entry.branch
    // كل الملفات المحلية في المستودع، وما طُلب أولاً مختار
    val all = remember(ask) { (ask.paths + vm.localPaths(ask.repoId)).distinct() }
    val chosen = remember(ask) { mutableStateListOf<String>().apply { addAll(ask.paths.ifEmpty { all }) } }
    val options by produceState<Result<UploadOptions>?>(null, ask) { value = vm.uploadOptions(ask.repoId) }
    val existing by produceState(emptySet<String>(), ask) { value = vm.inBranch(ask.repoId, all) }
    var dest by rememberSaveable(ask) { mutableStateOf(if (ask.added) Dest.LOCAL else Dest.PULL) }
    var text by rememberSaveable(ask) { mutableStateOf("") }
    var edited by rememberSaveable(ask) { mutableStateOf(false) }
    var removeAfter by rememberSaveable(ask) { mutableStateOf(true) }
    // الـ gist: هدفه السابق إن كان، ووصفه، وما لا يحمله من الملفات
    val target = remember(ask) { vm.gistTarget(ask.repoId) }
    var about by rememberSaveable(ask) { mutableStateOf(vm.gistDescription(ask.repoId)) }
    var public by rememberSaveable(ask) { mutableStateOf(false) }
    val unfit by produceState(emptyMap<String, GistUnfit>(), ask) { value = vm.gistUnfit(ask.repoId, all) }
    val allowed = options?.getOrNull()
    // الخيار المقترح حين يُعرف ما يُسمح به، ما لم يكن الملف قد أُضيف للتو
    LaunchedEffect(allowed) {
        if (allowed == null) return@LaunchedEffect
        if (dest == Dest.PULL && !allowed.pullRequest || dest == Dest.COMMIT && !allowed.commit || dest == Dest.FORK && !allowed.forkPullRequest) {
            dest = if (ask.added) Dest.LOCAL else when (allowed.suggested) {
                UploadMode.COMMIT -> Dest.COMMIT
                UploadMode.FORK_PULL_REQUEST -> Dest.FORK
                else -> Dest.PULL
            }
        }
    }
    // ما يُرسل إلى gist: النص وحده
    val toGist = chosen.filter { it !in unfit }
    // الرسالة المقترحة تتبع الاختيار حتى يكتب المستخدم غيرها
    val message = if (edited) text else UploadNames.message(chosen.toList(), existing)
    AlertDialog(
        onDismissRequest = vm::dismissUpload,
        title = { Text(stringResource(R.string.upload_title, entry.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (all.size > 1) {
                    Text(stringResource(R.string.upload_files, chosen.size, all.size), style = MaterialTheme.typography.labelLarge)
                    Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                        all.forEach { p ->
                            val on = p in chosen
                            // ما لا يحمله gist معطّل حين يكون هو الوجهة، وسببه بجانبه
                            val why = unfit[p]?.takeIf { dest == Dest.GIST }
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = why == null) { if (on) chosen.remove(p) else chosen.add(p) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(on && why == null, onCheckedChange = { if (on) chosen.remove(p) else chosen.add(p) }, enabled = why == null)
                                Column {
                                    Text(p, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                    if (why != null) Text(unfitLabel(why), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                } else {
                    Text(all.firstOrNull().orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.padding(top = 6.dp))
                }
                Text(stringResource(R.string.upload_dest), style = MaterialTheme.typography.labelLarge)
                if (ask.added) {
                    DestRow(dest == Dest.LOCAL, true, stringResource(R.string.upload_dest_local), stringResource(R.string.upload_dest_local_note)) { dest = Dest.LOCAL }
                }
                val reader = allowed?.takeIf { !it.canPush }
                if (reader == null) {
                    DestRow(
                        dest == Dest.PULL, allowed?.pullRequest == true,
                        stringResource(R.string.upload_dest_pull), stringResource(R.string.upload_dest_pull_note, branch),
                    ) { dest = Dest.PULL }
                    DestRow(
                        dest == Dest.COMMIT, allowed?.commit == true,
                        stringResource(R.string.upload_dest_commit, branch),
                        if (allowed?.canPush == true && allowed.branchProtected) stringResource(R.string.upload_protected, branch)
                        else stringResource(R.string.upload_dest_commit_note),
                    ) { dest = Dest.COMMIT }
                } else {
                    // لا يكتب في المستودع: الفرع في نسخته المتفرعة، ومنه طلب السحب
                    val fork = reader.fork
                    DestRow(
                        dest == Dest.FORK, reader.forkPullRequest,
                        stringResource(R.string.upload_dest_fork),
                        if (fork != null) stringResource(R.string.upload_dest_fork_note, "${fork.owner}/${fork.name}", branch)
                        else stringResource(R.string.upload_dest_fork_new_note, reader.login.orEmpty()),
                    ) { dest = Dest.FORK }
                }
                DestRow(dest == Dest.GIST, true, stringResource(R.string.upload_dest_gist), stringResource(R.string.upload_dest_gist_note)) { dest = Dest.GIST }
                // ما يقوله GitHub عن الحساب: يُسأل الآن، أو لا يكتب، أو تعذّر السؤال
                val o = options
                when {
                    o == null -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.upload_checking), style = MaterialTheme.typography.bodySmall)
                    }
                    o.isFailure -> Note(stringResource(R.string.upload_options_failed, vm.uploadProblem(o.exceptionOrNull()!!, branch)), error = true)
                    o.getOrNull()?.canPush == false -> Note(stringResource(R.string.upload_cannot_push))
                }
                if (dest == Dest.PULL || dest == Dest.COMMIT || dest == Dest.FORK) {
                    OutlinedTextField(
                        message, { text = it; edited = true },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text(stringResource(if (dest == Dest.COMMIT) R.string.upload_message else R.string.upload_message_pull)) },
                        singleLine = false, maxLines = 3,
                    )
                }
                if (dest == Dest.GIST) {
                    val left = chosen.size - toGist.size
                    if (left > 0) Note(stringResource(R.string.upload_gist_skipped, left))
                    if (all.size == 1 && unfit[all[0]] != null) Note(unfitLabel(unfit.getValue(all[0])), error = true)
                    OutlinedTextField(
                        about, { about = it },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text(stringResource(R.string.upload_gist_description)) },
                        singleLine = true,
                    )
                    if (target == null) {
                        Row(Modifier.fillMaxWidth().clickable { public = !public }.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(public, onCheckedChange = { public = it })
                            Text(stringResource(R.string.upload_gist_public), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!public) Note(stringResource(R.string.upload_gist_secret_note))
                    } else {
                        // الـ gist نفسه يُحدَّث: رابطه، ويُنسخ
                        Note(stringResource(R.string.upload_dest_gist_existing))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(target.url, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { vm.copyToClipboard(target.url) }) { Text(stringResource(R.string.copy_link)) }
                        }
                        Note(stringResource(if (target.public) R.string.upload_gist_is_public else R.string.upload_gist_is_secret))
                    }
                }
                if (dest == Dest.COMMIT) {
                    Row(Modifier.fillMaxWidth().clickable { removeAfter = !removeAfter }.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(removeAfter, onCheckedChange = { removeAfter = it })
                        Text(stringResource(R.string.upload_remove_after), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (removeAfter) Note(stringResource(R.string.upload_remove_note))
                }
            }
        },
        confirmButton = {
            val ready = when (dest) {
                Dest.LOCAL -> true
                Dest.PULL -> chosen.isNotEmpty() && allowed?.pullRequest == true
                Dest.COMMIT -> chosen.isNotEmpty() && allowed?.commit == true
                Dest.FORK -> chosen.isNotEmpty() && allowed?.forkPullRequest == true
                Dest.GIST -> toGist.isNotEmpty()
            }
            TextButton(
                enabled = ready,
                onClick = {
                    when (dest) {
                        Dest.LOCAL -> vm.dismissUpload()
                        Dest.PULL -> vm.sendLocalFiles(ask.repoId, chosen.toList(), UploadMode.PULL_REQUEST, message, removeAfter = false)
                        Dest.COMMIT -> vm.sendLocalFiles(ask.repoId, chosen.toList(), UploadMode.COMMIT, message, removeAfter)
                        Dest.FORK -> vm.sendLocalFiles(ask.repoId, chosen.toList(), UploadMode.FORK_PULL_REQUEST, message, removeAfter = false)
                        Dest.GIST -> vm.sendToGist(ask.repoId, toGist, about, public)
                    }
                },
            ) {
                Text(
                    when (dest) {
                        Dest.LOCAL -> stringResource(R.string.upload_done_local)
                        Dest.PULL, Dest.FORK -> stringResource(R.string.upload_open_pull)
                        Dest.COMMIT -> stringResource(R.string.upload_commit_to, branch)
                        Dest.GIST -> stringResource(R.string.upload_send_gist)
                    },
                )
            }
        },
        dismissButton = {
            if (!ask.added) TextButton(onClick = vm::dismissUpload) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** لماذا لا يحمل gist الملف. */
@Composable
private fun unfitLabel(why: GistUnfit): String = stringResource(
    when (why) {
        GistUnfit.BINARY -> R.string.upload_unfit_binary
        GistUnfit.EMPTY -> R.string.upload_unfit_empty
        GistUnfit.TOO_LARGE -> R.string.upload_unfit_large
        GistUnfit.NOT_UTF8 -> R.string.upload_unfit_utf8
    },
)

@Composable
private fun DestRow(selected: Boolean, enabled: Boolean, label: String, note: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        Column(Modifier.padding(top = 12.dp)) {
            val color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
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
