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
import io.github.ehabshweiki.repolens.core.GistUnfit
import io.github.ehabshweiki.repolens.core.UploadMode
import io.github.ehabshweiki.repolens.core.UploadNames
import io.github.ehabshweiki.repolens.core.UploadOptions
import kotlinx.coroutines.launch

/**
 * وجهة ما يُضاف (P4.55): على الجهاز وحده، أو طلب سحب، أو commit على الفرع؛ ولمن لا يكتب في المستودع طلب سحب من
 * نسخته المتفرعة، ولكلٍّ gist خارجه (P4.56).
 */
private enum class Dest { LOCAL, PULL, COMMIT, FORK, GIST }

/**
 * نافذة إرسال الملفات المحلية إلى المستودع على GitHub (P4.55)، كما في أندرويد: أي الملفات، وإلى أين، ورسالة
 * الـ commit. ما لا يسمح به GitHub للحساب معطّل وسببه تحته. ومعها النسخة المتفرعة والـ gist (P4.56).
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
    // الـ gist: هدفه السابق إن كان، ووصفه، وما لا يحمله من الملفات
    val target = remember(ask) { model.gistTarget(ask.repoId) }
    var about by remember(ask) { mutableStateOf(model.gistDescription(ask.repoId)) }
    var public by remember(ask) { mutableStateOf(false) }
    val unfit by produceState(emptyMap<String, GistUnfit>(), ask) { value = model.gistUnfit(ask.repoId, all) }
    val allowed = options?.getOrNull()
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
                            // ما لا يحمله gist معطّل حين يكون هو الوجهة، وسببه بجانبه
                            val why = unfit[p]?.takeIf { dest == Dest.GIST }
                            Row(Modifier.fillMaxWidth().clickable(enabled = why == null) { if (on) chosen.remove(p) else chosen.add(p) }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(on && why == null, onCheckedChange = { if (on) chosen.remove(p) else chosen.add(p) }, enabled = why == null)
                                Text(p, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(p)))
                                if (why != null) Text("  " + unfitLabel(why), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                val reader = allowed?.takeIf { !it.canPush }
                if (reader == null) {
                    DestRow(
                        dest == Dest.PULL, allowed?.pullRequest == true, tr("طلب سحب (Pull Request)", "A pull request"),
                        tr("فرع جديد فيه الملفات، يراجَع قبل أن تدخل ${ltr(branch)}.", "A new branch with the files, reviewed before they join $branch."),
                    ) { dest = Dest.PULL }
                    DestRow(
                        dest == Dest.COMMIT, allowed?.commit == true, tr("commit على ${ltr(branch)}", "A commit on $branch"),
                        if (allowed?.canPush == true && allowed.branchProtected) tr("${ltr(branch)} محمي: التغييرات تمر عبر طلب سحب.", "$branch is protected: changes go through a pull request.")
                        else tr("في الفرع مباشرة: يراه الجميع فوراً.", "Straight into the branch: everyone sees it at once."),
                    ) { dest = Dest.COMMIT }
                } else {
                    // لا يكتب في المستودع: الفرع في نسخته المتفرعة، ومنه طلب السحب
                    val fork = reader.fork?.let { "${it.owner}/${it.name}" }
                    val login = reader.login.orEmpty()
                    DestRow(
                        dest == Dest.FORK, reader.forkPullRequest, tr("طلب سحب من نسخة متفرعة (fork)", "A pull request from a fork"),
                        if (fork != null) tr("فرع جديد في ${ltr(fork)}، ومنه طلب سحب إلى ${ltr(branch)}.", "A new branch in $fork, and from it a pull request to $branch.")
                        else tr("لا نسخة متفرعة منه في حساب ${ltr(login)} بعد: تُنشأ عند الإرسال إن سمح GitHub، وإلا فمن صفحته.", "No fork of it in the $login account yet: one is made when sending if GitHub allows it, otherwise from its page."),
                    ) { dest = Dest.FORK }
                }
                DestRow(
                    dest == Dest.GIST, true, tr("gist على GitHub (خارج المستودع)", "A gist on GitHub (outside the repository)"),
                    tr("gist في الحساب يحمل الملفات بلا commit؛ كل إرسال بعده يحدّثه، ويحفظ GitHub نسخه السابقة.", "A gist of the account holds the files without a commit; each later send updates it, and GitHub keeps its earlier revisions."),
                ) { dest = Dest.GIST }
                val o = options
                when {
                    o == null -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("يُسأل GitHub عمّا يسمح به للحساب…", "Asking GitHub what the account may do…"), style = MaterialTheme.typography.bodySmall)
                    }
                    o.isFailure -> Note(tr("تعذّر سؤال GitHub: ", "Could not ask GitHub: ") + model.uploadProblem(o.exceptionOrNull()!!, branch), error = true)
                    o.getOrNull()?.canPush == false -> Note(
                        tr("لا يكتب الحساب في هذا المستودع: يُفتح طلب السحب من نسخته المتفرعة (fork).", "The account may not write in this repository: the pull request comes from its fork."),
                    )
                }
                if (dest == Dest.PULL || dest == Dest.COMMIT || dest == Dest.FORK) {
                    OutlinedTextField(
                        message, { text = it; edited = true },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text(if (dest == Dest.COMMIT) tr("رسالة الـ commit", "Commit message") else tr("العنوان ورسالة الـ commit", "Title and commit message")) },
                        maxLines = 3,
                    )
                }
                if (dest == Dest.GIST) {
                    val left = chosen.size - toGist.size
                    if (left > 0) Note(tr("لا يحمل gist إلا النص: ما لا يُرسل من الملفات المختارة: $left", "A gist holds text only: chosen files left out: $left"))
                    if (all.size == 1) unfit[all[0]]?.let { Note(unfitLabel(it), error = true) }
                    OutlinedTextField(
                        about, { about = it },
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text(tr("وصف الـ gist", "Gist description")) },
                        singleLine = true,
                    )
                    if (target == null) {
                        Row(Modifier.fillMaxWidth().clickable { public = !public }.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(public, onCheckedChange = { public = it })
                            Text(tr("gist عام: يظهر في صفحة الحساب وفي البحث", "Public gist: listed on the account page and in search"))
                        }
                        if (!public) Note(tr("السرّي لا يظهر في القوائم ولا في البحث، ويقرؤه من معه رابطه.", "A secret gist is not listed or searchable; anyone with its link can read it."))
                    } else {
                        // الـ gist نفسه يُحدَّث: رابطه، ويُنسخ
                        Note(tr("يحدّث gist هذا المستودع:", "Updates the gist of this repository:"))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(target.url, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(textDirection = directionOf(target.url)))
                            TextButton(onClick = { copy(target.url) }) { Text(tr("نسخ الرابط", "Copy link")) }
                        }
                        Note(if (target.public) tr("هذا الـ gist عام.", "This gist is public.") else tr("هذا الـ gist سرّي: يقرؤه من معه رابطه.", "This gist is secret: anyone with its link can read it."))
                    }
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
                    val paths = chosen.toList()
                    when (dest) {
                        Dest.LOCAL -> close()
                        Dest.PULL -> scope.launch { model.sendLocalFiles(ask.repoId, paths, UploadMode.PULL_REQUEST, message, removeAfter = false) }
                        Dest.COMMIT -> scope.launch { model.sendLocalFiles(ask.repoId, paths, UploadMode.COMMIT, message, removeAfter) }
                        Dest.FORK -> scope.launch { model.sendLocalFiles(ask.repoId, paths, UploadMode.FORK_PULL_REQUEST, message, removeAfter = false) }
                        Dest.GIST -> scope.launch { model.sendToGist(ask.repoId, toGist, about, public) }
                    }
                },
            ) {
                Text(
                    when (dest) {
                        Dest.LOCAL -> tr("إبقاؤها على الجهاز", "Keep on this device")
                        Dest.PULL, Dest.FORK -> tr("فتح طلب سحب", "Open a pull request")
                        Dest.COMMIT -> tr("commit إلى ${ltr(branch)}", "Commit to $branch")
                        Dest.GIST -> tr("إرسال إلى الـ gist", "Send to the gist")
                    },
                )
            }
        },
        dismissButton = { if (!ask.added) TextButton(onClick = close) { Text(tr("إلغاء", "Cancel")) } },
    )
}

/** لماذا لا يحمل gist الملف. */
private fun unfitLabel(why: GistUnfit): String = when (why) {
    GistUnfit.BINARY -> tr("ليس نصاً", "not text")
    GistUnfit.EMPTY -> tr("فارغ", "empty")
    GistUnfit.TOO_LARGE -> tr("أكبر من 1 MB", "over 1 MB")
    GistUnfit.NOT_UTF8 -> tr("ليس نصاً بـ UTF-8", "not UTF-8 text")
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
