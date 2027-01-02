package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.notesKey
import kotlinx.coroutines.launch
import java.time.Instant

/** أقصر عبارة مرور تُقبل، كأندرويد. */
private const val MIN_PASSPHRASE = 10

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * تبويب «الملاحظات» في الإعدادات (P4.52)، كأندرويد: المزامنة بين أجهزة المستخدم عبر gist سرّي مشفَّر، ومشاركة
 * ملاحظات مستودع برابط، وروابط الآخرين.
 */
@Composable
fun NotesSyncSettings(model: DesktopModel, onAccounts: (() -> Unit)? = null) {
    val ns = model.notesSync
    val sync = ns.state
    val busy = ns.busy
    val scope = rememberCoroutineScope()
    val gitHub = ns.gitHubAccounts
    val account = ns.account
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle(tr("المزامنة بين أجهزتك", "Sync between your devices"))
        Hint(
            tr(
                "تُحفظ الملاحظات في gist سرّي واحد في حساب GitHub، بلا commits. وتُشفَّر على الجهاز بمفتاح من عبارة مرور تُختار هنا، فلا يرى GitHub ولا من يفتح الـ gist إلا نصاً مشفّراً. يطلب كل جهاز عبارة المرور نفسها مرة واحدة.",
                "Your notes go to one secret gist in your GitHub account, with no commits. They are encrypted on the device with a key made from a passphrase you choose: GitHub and anyone who opens the gist see only ciphertext. Each device asks for the same passphrase once.",
            ),
        )
        if (account == null) {
            Hint(tr("يلزم حساب GitHub أولاً: فيه يُحفظ الـ gist.", "Add a GitHub account first: the gist lives in it."))
            // كأندرويد (P5.12): الحسابات من هنا، لا من الشريط وحده
            onAccounts?.let { TextButton(onClick = it) { Text(tr("الحسابات…", "Accounts…")) } }
        } else {
            if (gitHub.size > 1) {
                Text(tr("الحساب", "Account"), style = MaterialTheme.typography.titleSmall)
                gitHub.forEach { a ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = a.id == account.id, onClick = { ns.chooseAccount(a.id) })
                        Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val scopes = account.scopes
            if (!account.viaApp && scopes != null && "gist" !in scopes) {
                Text(
                    tr("هذا الرمز الكلاسيكي بلا صلاحية gist، فسيرفضه GitHub. يلزم رمز بصلاحية gist، أو الدخول بـ GitHub مع السماح بـ Gists.", "This classic token has no gist scope: GitHub will refuse. Make a token with the gist scope, or sign in with GitHub and allow Gists."),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (sync.connected && sync.accountId == account.id) {
                Text(tr("المزامنة عبر ${account.label}", "Synced through ${account.label}"))
                Hint(sync.lastSync?.let { tr("آخر مزامنة: ", "Last sync: ") + DATE.format(Instant.ofEpochMilli(it)) } ?: tr("لم تتم مزامنة بعد", "Not synced yet"))
                sync.lastError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Switched(tr("مزامنة تلقائية", "Sync by itself"), sync.auto, tr("عند فتح التطبيق، وبعد نصف دقيقة من كل تغيير في الملاحظات.", "When the app opens, and half a minute after a note changes.")) { ns.setAuto(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(enabled = !busy, onClick = { scope.launch { ns.sync(manual = true) } }) { Text(tr("مزامنة الآن", "Sync now")) }
                    TextButton(enabled = !busy, onClick = { ns.disconnect() }) { Text(tr("إيقافها على هذا الجهاز", "Stop on this device")) }
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            } else {
                var passphrase by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(tr("عبارة مرور المزامنة", "Sync passphrase")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Hint(
                    tr(
                        "عشرة أحرف على الأقل، وهي نفسها في كل جهاز. لا تُستعاد: من دونها لا تُقرأ الملاحظات المزامَنة. لا تُحفظ هي، بل المفتاح المشتق منها، مشفّراً على هذا الجهاز.",
                        "At least 10 characters, the same on each device. It cannot be recovered: without it the synced notes cannot be read. It is not stored; the key made from it is kept encrypted on this device.",
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(enabled = !busy && passphrase.length >= MIN_PASSPHRASE, onClick = {
                        val p = passphrase
                        passphrase = ""
                        scope.launch { ns.connect(p) }
                    }) { Text(tr("تفعيل المزامنة", "Turn on sync")) }
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
            Text(tr("السماح بـ gist", "Allowing gists"), style = MaterialTheme.typography.titleSmall)
            Hint(
                tr(
                    "الدخول بـ GitHub (تطبيق GitHub): يمنح صاحب التطبيق التطبيقَ صلاحية الحساب Gists: Read and write، ثم يُقبل الإذن الجديد على GitHub حين يُطلب. الرمز الكلاسيكي: صلاحية gist. الرمز الدقيق: Account permissions ← Gists: Read and write.",
                    "Signed in with GitHub (the app): the app’s owner gives it the account permission Gists: Read and write, then you accept the new permission on GitHub when asked. Classic token: tick the gist scope. Fine-grained token: Account permissions → Gists: Read and write.",
                ),
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(tr("مشاركة ملاحظات مستودع", "Share a repository’s notes"))
        Hint(
            tr(
                "عند الرغبة فقط: تُرفع ملاحظات المستودع إلى gist سرّي خاص بها، مشفّرة بمفتاح عشوائي في الرابط نفسه. من معه الرابط يراها للقراءة فقط وباسم كاتبها، وتُحدَّث مع كل مزامنة. إيقاف المشاركة يحذف الـ gist فيبطل الرابط.",
                "Only if you want: the repository’s notes go to their own secret gist, encrypted with a random key carried in the link. Whoever has the link sees them read-only, with your name; they are updated when you sync. Stopping the share deletes the gist and the link stops working.",
            ),
        )
        val repos = model.state.repos
        val counts = model.notes.groupingBy { it.repoId }.eachCount()
        val sharable = repos.filter { it.remote != null }.distinctBy { it.remote!!.notesKey }
        if (sharable.isEmpty()) Hint(tr("لا مستودع له رابط بعد.", "No repository with a link yet."))
        sharable.forEach { e ->
            val key = e.remote!!.notesKey
            val share = sync.shareOf(key)
            val count = repos.filter { it.remote?.notesKey == key }.sumOf { counts[it.id] ?: 0 }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Hint(tr("$count ملاحظة", "$count notes") + if (share != null) tr(" · مُشارَكة", " · shared") else "")
                }
                if (share != null) {
                    OutlinedButton(onClick = { scope.launch { ns.share(e.id) } }) { Text(tr("نسخ الرابط", "Copy link")) }
                    TextButton(enabled = !busy, onClick = { scope.launch { ns.stopSharing(share.gistId) } }) { Text(tr("إيقاف المشاركة", "Stop sharing")) }
                } else {
                    OutlinedButton(enabled = !busy && account != null && count > 0, onClick = { scope.launch { ns.share(e.id) } }) { Text(tr("مشاركة…", "Share…")) }
                }
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(tr("ملاحظات الآخرين", "Others’ notes"))
        Hint(
            tr(
                "يُلصق هنا رابط ملاحظات أرسله شخص آخر، فتظهر ملاحظاته في المستودع نفسه للقراءة فقط وباسمه. ويمكن إخفاؤها أو إزالتها متى شئت.",
                "Paste a notes link someone sent you. Their notes show in the same repository, read-only and with their name. They can be hidden or removed at any time.",
            ),
        )
        var link by remember { mutableStateOf("") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text(tr("رابط الملاحظات", "Notes link")) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer8()
            Button(enabled = link.isNotBlank() && !busy, onClick = { scope.launch { if (ns.addLink(link)) link = "" } }) { Text(tr("إضافة", "Add")) }
        }
        if (sync.activeLinks().isNotEmpty()) {
            TextButton(enabled = !busy, onClick = { scope.launch { ns.sync(manual = true) } }) { Text(tr("تحديث", "Refresh")) }
        }
        val names = repos.mapNotNull { e -> e.remote?.let { it.notesKey to e.name } }.toMap()
        sync.activeLinks().forEach { l ->
            val got = ns.shared.firstOrNull { it.gistId == l.gistId }
            val b = got?.bundle
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(b?.let { tr("من ${it.authorName ?: it.author ?: "?"}", "By ${it.authorName ?: it.author ?: "?"}") } ?: l.gistId, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Hint(
                        listOfNotNull(
                            b?.let { names[it.repo] ?: it.repo },
                            b?.let { tr("${it.notes.size} ملاحظة", "${it.notes.size} notes") },
                            got?.fetchedAt?.let { DATE.format(Instant.ofEpochMilli(it)) },
                        ).joinToString(" · "),
                    )
                    if (b != null && b.repo !in names) Hint(tr("المستودع ليس على هذا الجهاز: تظهر ملاحظاته حين يُضاف.", "This repository is not on this device: its notes show once it is added."))
                    got?.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                Switch(checked = !l.hidden, onCheckedChange = { ns.setLinkHidden(l.gistId, !it) })
                TextButton(onClick = { ns.removeLink(l.gistId) }) { Text(tr("إزالة", "Remove")) }
            }
        }
    }
}

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
