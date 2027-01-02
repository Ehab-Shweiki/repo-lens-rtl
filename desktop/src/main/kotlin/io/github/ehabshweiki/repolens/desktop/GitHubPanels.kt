package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.ChangeKind
import io.github.ehabshweiki.repolens.core.FileChange
import io.github.ehabshweiki.repolens.core.GitHubItem
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.HostSite
import io.github.ehabshweiki.repolens.core.ItemState
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.RemoteIdentity
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.WebHostKind
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/** زر الحسابات في الشريط العلوي: «إضافة حساب»، أو عدد الحسابات وما خرج منها (P4.43). */
@Composable
fun AccountButton(model: DesktopModel, onOpen: () -> Unit) {
    val all = model.state.accounts
    val out = all.count { it.signedOut }
    TextButton(onClick = onOpen) {
        Icon(Icons.Filled.AccountCircle, null, Modifier.size(20.dp), tint = if (out > 0) MaterialTheme.colorScheme.error else LocalContentColor.current)
        Spacer(Modifier.width(6.dp))
        Text(
            when {
                all.isEmpty() -> tr("إضافة حساب", "Add account")
                all.size == 1 -> "@" + all.first().login
                else -> tr("الحسابات (${all.size})", "Accounts (${all.size})")
            } + if (out > 0) tr(" · خرج $out", " · $out signed out") else "",
            maxLines = 1,
        )
    }
}

/**
 * نافذة الحسابات (P4.43): الحسابات على GitHub وGitLab وBitbucket وCodeberg وGitea، وأكثر من حساب على الموقع
 * نفسه؛ إضافة حساب (تطبيق GitHub برمز قصير، أو رمز يُنشأ على الموقع)؛ ومستودعات حساب تُستنسخ به.
 */
@Composable
fun AccountDialog(model: DesktopModel, onClose: () -> Unit) {
    val gh = model.github
    var job by remember { mutableStateOf<Job?>(null) }
    val close = {
        job?.cancel()
        gh.cancelSignIn()
        onClose()
    }
    AppAlertDialog(
        onDismissRequest = close,
        confirmButton = { TextButton(onClick = close) { Text(tr("إغلاق", "Close")) } },
        title = { Text(tr("الحسابات", "Accounts")) },
        text = { AccountContent(model, job, onJob = { job = it }, onClose = onClose) },
    )
}

/** المواقع التي يُضاف عليها حساب، بترتيب اختيارها. */
enum class SiteChoice(private val arLabel: String, private val enLabel: String = arLabel) {
    GITHUB("GitHub"), GITLAB("GitLab"), BITBUCKET("Bitbucket"), CODEBERG("Codeberg"),
    SELF_GITLAB("GitLab (خادم خاص)", "GitLab (self-hosted)"), SELF_GITEA("Gitea أو Forgejo (خادم خاص)", "Gitea or Forgejo (self-hosted)");

    val label: String get() = tr(arLabel, enLabel)

    companion object {
        /** الموقع الذي أُضيف عليه [a]: به يُفتح النموذج لإدخال رمز جديد له. */
        fun of(a: HostAccount): SiteChoice = when {
            a.kind == WebHostKind.GITHUB -> GITHUB
            a.kind == WebHostKind.BITBUCKET -> BITBUCKET
            a.kind == WebHostKind.GITLAB -> if (a.webBase == HostSite.GITLAB.webBase) GITLAB else SELF_GITLAB
            a.webBase == HostSite.CODEBERG.webBase -> CODEBERG
            else -> SELF_GITEA
        }
    }
}

/** اسم الحساب في قوائم الاختيار: الموقع والاسم، و«خارج» إن رفض الموقع رمزه. */
fun accountText(a: HostAccount): String = "${HostSite.of(a).name}: " + ltr("@" + a.login) + if (a.signedOut) tr(" (خارج)", " (signed out)") else ""

/** ما في نافذة الحسابات. [job] الدخول الجاري، يُلغى بـ «إلغاء» أو بإغلاق النافذة. */
@Composable
fun AccountContent(model: DesktopModel, job: Job?, onJob: (Job) -> Unit, onClose: () -> Unit) {
    val gh = model.github
    val scope = rememberCoroutineScope()
    val accounts = model.state.accounts
    // نموذج الإضافة مفتوح، وحساب خرج يُدخل له رمز جديد (يبدأ النموذج من موقعه)
    var adding by remember { mutableStateOf(accounts.isEmpty()) }
    var again by remember { mutableStateOf<HostAccount?>(null) }
    var removing by remember { mutableStateOf<HostAccount?>(null) }
    var filter by remember { mutableStateOf("") }
    val active = accounts.filterNot { it.signedOut }
    val shown = active.firstOrNull { it.id == gh.listAccount } ?: active.firstOrNull()
    LaunchedEffect(shown?.id) { shown?.let { gh.loadReachable(it.id) } }
    // حساب أُضيف أو عاد بعد فتح النافذة: يُغلق النموذج وتُعرض مستودعاته
    val addedBefore = remember { gh.added }
    LaunchedEffect(gh.added) {
        if (gh.added != addedBefore) {
            adding = false
            again = null
        }
    }
    LazyColumn(Modifier.width(620.dp).heightIn(max = 640.dp)) {
        item(key = "intro") {
            Text(
                tr("كل مستودع يستعمل الحساب المختار له وحده، وكل رمز محفوظ مشفَّراً بحساب ويندوز ولا يُرسل إلا إلى موقعه.", "Each repository uses only the account chosen for it. Every token is stored encrypted with your Windows account and is sent only to its own site."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(accounts, key = { "account:" + it.id }) { a ->
            AccountRow(
                model, a,
                selected = a.id == shown?.id,
                onShow = { gh.listAccount = a.id; filter = "" },
                onSignInAgain = { job?.cancel(); gh.cancelSignIn(); gh.clearSignInError(); again = a; adding = true },
                onRemove = { removing = a },
            )
        }
        item(key = "add") {
            if (adding) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                key(again?.id) {
                    AddAccountForm(model, again, job, onJob, onCancel = if (accounts.isEmpty()) null else ({ job?.cancel(); gh.cancelSignIn(); adding = false; again = null }))
                }
            } else {
                OutlinedButton(onClick = { adding = true }, modifier = Modifier.padding(vertical = 8.dp)) { Text(tr("إضافة حساب", "Add account")) }
            }
        }
        if (shown != null) {
            item(key = "reposHead") {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("مستودعات ${accountText(shown)}", "Repositories for ${accountText(shown)}"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = { scope.launch { gh.loadReachable(shown.id, force = true) } }, enabled = shown.id !in gh.reachableLoading) {
                        Icon(Icons.Filled.Refresh, tr("تحديث القائمة", "Refresh list"))
                    }
                    if (shown.kind == WebHostKind.GITHUB && shown.viaApp) gh.chooseReposUrl?.let { url -> TextButton(onClick = { model.browse(url) }) { Text(tr("اختيارها على GitHub ↗", "Choose them on GitHub ↗")) } }
                }
                if (shown.id in gh.reachableLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                gh.reachableError[shown.id]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            val all = gh.reachable[shown.id]?.repos.orEmpty()
            if (gh.reachable[shown.id] != null && all.isEmpty()) {
                item(key = "none") {
                    Text(if (shown.viaApp) tr("لا مستودعات بعد: تُختار على GitHub.", "No repositories yet: choose them on GitHub.") else tr("لا يذكر الموقع مستودعاً لهذا الحساب.", "The site lists no repositories for this account."), style = MaterialTheme.typography.bodySmall)
                }
            }
            // تصفية القائمة بالاسم أو الوصف حين تطول (P5.8)، كما في أندرويد
            if (all.size > 5) {
                item(key = "filter") {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        singleLine = true,
                        placeholder = { Text(tr("تصفية بالاسم أو الوصف", "Filter by name or description")) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
            }
            val q = filter.trim()
            val repos = if (q.isEmpty()) all else all.filter { it.fullName.contains(q, ignoreCase = true) || it.description?.contains(q, ignoreCase = true) == true }
            if (q.isNotEmpty() && repos.isEmpty()) item(key = "noMatch") { Text(tr("لا مستودع يطابق «$q».", "No repository matches “$q”."), style = MaterialTheme.typography.bodySmall) }
            val added = model.state.repos.map { normalizeRepoUrl(it.url).lowercase() }.toSet()
            items(repos, key = { "repo:" + it.fullName }) { r ->
                val isAdded = normalizeRepoUrl(r.cloneUrl).lowercase() in added
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.fullName + if (r.private) "  🔒" else "", style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(r.fullName)))
                        r.description?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall.copy(textDirection = directionOf(it)), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    // يُستنسخ بهذا الحساب ويُربط به
                    TextButton(onClick = { model.startAdd(r.cloneUrl, accountId = shown.id); onClose() }, enabled = !isAdded && model.progress == null) {
                        Text(if (isAdded) tr("مضاف", "Added") else tr("استنساخ", "Clone"))
                    }
                }
            }
        }
    }
    removing?.let { a ->
        val used = model.state.repos.count { it.accountId == a.id }
        AppAlertDialog(
            onDismissRequest = { removing = null },
            confirmButton = { TextButton(onClick = { scope.launch { gh.removeAccount(a.id) }; removing = null }) { Text(tr("إزالة", "Remove"), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("إلغاء", "Cancel")) } },
            title = { Text(tr("إزالة ${a.label}؟", "Remove ${a.label}?")) },
            text = {
                Text(
                    tr("يُحذف الحساب ورمزه من هذا الجهاز.", "The account and its token are removed from this device.") + if (used > 0) tr(" مستودعاته ($used) تبقى للقراءة بلا حساب، وتحديث الخاص منها يحتاج حساباً.", " Its repositories ($used) stay readable without an account; updating private ones needs an account.") else "",
                )
            },
        )
    }
}

/** سطر حساب: موقعه واسمه وخادمه، وما يخصه (تطبيق GitHub، موعد انتهاء الرمز، خرج)، وأزراره. */
@Composable
private fun AccountRow(model: DesktopModel, a: HostAccount, selected: Boolean, onShow: () -> Unit, onSignInAgain: () -> Unit, onRemove: () -> Unit) {
    val used = model.state.repos.count { it.accountId == a.id }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Row(Modifier.clickable(enabled = !a.signedOut, onClick = onShow).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(HostSite.of(a).name + ": " + ltr("@" + a.login), a.name?.takeIf { it != a.login }?.let(::ltr)).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall,
                )
                val notes = buildList {
                    add(ltr(a.webBase.removePrefix("https://")))
                    if (a.viaApp) add(tr("بتطبيق GitHub: الرمز يتجدد وحده", "Via the GitHub app: the token renews itself"))
                    a.tokenExpiresAt?.takeIf { !a.signedOut }?.let { add((if (it < System.currentTimeMillis()) tr("انتهى الرمز في ", "Token expired on ") else tr("ينتهي الرمز في ", "Token expires on ")) + DesktopGitHub.time(it)) }
                    if (a.lacksRepoScope) add(tr("الرمز بلا صلاحية repo: المستودعات الخاصة لا تُفتح", "Token lacks the repo scope: private repositories won't open"))
                    if (used > 0) add(tr("مستودعات تستعمله: $used", "Repositories using it: $used"))
                }
                Text(notes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.signedOut) Text(tr("لم يعد الموقع يقبل رمزه: يُدخل له رمز جديد، وتبقى مستودعاته عليه.", "The site no longer accepts its token: enter a new one; its repositories stay with it."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (a.signedOut) Button(onClick = onSignInAgain) { Text(tr("رمز جديد…", "New token…")) }
            TextButton(onClick = onRemove) { Text(tr("إزالة", "Remove")) }
        }
    }
}

/**
 * إضافة حساب: الموقع، ثم الدخول بتطبيق GitHub أو برمز يُنشأ على الموقع (وعنوان الخادم الخاص بـ https وحده،
 * وبريد Atlassian لـ Bitbucket). [preset]: حساب خرج يُدخل له رمز جديد.
 */
@Composable
private fun AddAccountForm(model: DesktopModel, preset: HostAccount?, job: Job?, onJob: (Job) -> Unit, onCancel: (() -> Unit)?) {
    val gh = model.github
    val scope = rememberCoroutineScope()
    var choice by remember { mutableStateOf(preset?.let(SiteChoice::of) ?: SiteChoice.GITHUB) }
    // الرمز في الذاكرة حتى الإضافة فقط
    var token by remember(choice) { mutableStateOf("") }
    var server by remember(choice) { mutableStateOf(preset?.takeIf { SiteChoice.of(it) == choice && (choice == SiteChoice.SELF_GITLAB || choice == SiteChoice.SELF_GITEA) }?.webBase.orEmpty()) }
    var email by remember(choice) { mutableStateOf(preset?.email.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (preset != null) tr("رمز جديد لـ ${preset.label}", "New token for ${preset.label}") else tr("إضافة حساب", "Add account"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SiteChoice.entries.forEach { c ->
                FilterChip(selected = c == choice, onClick = {
                    if (c != choice) {
                        job?.cancel()
                        gh.cancelSignIn()
                        gh.clearSignInError()
                        choice = c
                    }
                }, label = { Text(c.label) })
            }
        }
        val selfKind = when (choice) {
            SiteChoice.SELF_GITLAB -> WebHostKind.GITLAB
            SiteChoice.SELF_GITEA -> WebHostKind.GITEA
            else -> null
        }
        val site: HostSite? = when (choice) {
            SiteChoice.GITHUB -> HostSite.gitHub(model.endpoints)
            SiteChoice.GITLAB -> HostSite.GITLAB
            SiteChoice.BITBUCKET -> HostSite.BITBUCKET
            SiteChoice.CODEBERG -> HostSite.CODEBERG
            else -> selfKind?.let { HostSite.selfHosted(it, server) }
        }
        when (val s = gh.signIn) {
            is DesktopGitHub.SignIn.Device -> DeviceCodeBox(s, model, onCancel = { job?.cancel(); gh.cancelSignIn() })
            DesktopGitHub.SignIn.Checking -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(tr("يُسأل الموقع…", "Checking with the site…"))
            }
            else -> {
                (s as? DesktopGitHub.SignIn.Failed)?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
                if (choice == SiteChoice.GITHUB && gh.canUseApp) {
                    Text(tr("يعرض التطبيق رمزاً قصيراً يُكتب على GitHub في المتصفح، ثم الموافقة. لا كلمة مرور ولا رمز يُنسخ باليد.", "The app shows a short code to enter on GitHub in your browser, then you approve. No password, and no token to copy by hand."), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { onJob(scope.launch { gh.signInWithGitHub() }) }) { Text(tr("الدخول بحساب GitHub", "Sign in with GitHub")) }
                    Text(tr("أو برمز وصول شخصي (Personal access token):", "Or with a personal access token:"), style = MaterialTheme.typography.titleSmall)
                }
                if (selfKind != null) {
                    val bad = server.isNotBlank() && site == null
                    OutlinedTextField(
                        value = server,
                        onValueChange = { server = it; gh.clearSignInError() },
                        singleLine = true,
                        label = { Text(tr("عنوان الخادم", "Server address")) },
                        placeholder = { Text("git.example.com") },
                        isError = bad,
                        supportingText = if (bad) ({ Text(tr("يُكتب عنوان الخادم بـ https، مثل git.example.com", "Enter an https server address, e.g. git.example.com")) }) else null,
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (choice == SiteChoice.BITBUCKET) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; gh.clearSignInError() },
                        singleLine = true,
                        label = { Text(tr("بريد حساب Atlassian", "Atlassian account email")) },
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val ready = site != null && token.isNotBlank() && (!site.needsEmail || email.isNotBlank())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it; gh.clearSignInError() },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(tr("رمز الوصول", "Access token")) },
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        val s2 = site ?: return@OutlinedButton
                        val t2 = token
                        token = ""
                        onJob(scope.launch { gh.addAccount(s2, t2, email.takeIf { s2.needsEmail }) })
                    }, enabled = ready) { Text(tr("إضافة", "Add")) }
                }
                site?.let { s2 ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("الصلاحيات: ${s2.scopes}. لا يُرسل الرمز إلا إلى ${ltr(s2.host)}.", "Scopes: ${s2.scopes}. The token is sent only to ${ltr(s2.host)}."),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { model.browse(s2.tokenPage) }) { Text(tr("إنشاء رمز ↗", "Create token ↗")) }
                    }
                }
            }
        }
        onCancel?.let { TextButton(onClick = it) { Text(tr("إلغاء", "Cancel")) } }
    }
}

/**
 * نافذة حساب المستودع [entry]: يُختار له حساب من الحسابات التي على خادم رابطه، أو لا حساب. لا يُرسل لمستودع
 * إلا رمز حسابه، ولا يُرسل إلا إلى خادم حسابه.
 */
@Composable
fun RepoAccountDialog(model: DesktopModel, entry: RepoEntry, onAddAccount: () -> Unit, onClose: () -> Unit) {
    val candidates = AccountBinding.candidates(model.state.accounts, entry.url)
    var chosen by remember(entry.id) { mutableStateOf(AccountBinding.of(model.state.accounts, entry)?.id) }
    AppAlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("حساب ${entry.name}", "Account for ${entry.name}")) },
        text = {
            Column(Modifier.width(480.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (candidates.isEmpty()) {
                    val host = RemoteIdentity.parse(entry.url)?.host ?: entry.url
                    Text(tr("لا حساب على ${ltr(host)}. يُضاف من نافذة الحسابات.", "No account on ${ltr(host)}. Add one in the Accounts window."))
                } else {
                    (candidates.map { it.id } + listOf<String?>(null)).forEach { id ->
                        val a = candidates.firstOrNull { it.id == id }
                        Row(Modifier.fillMaxWidth().clickable { chosen = id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = chosen == id, onClick = { chosen = id })
                            Text(a?.let(::accountText) ?: tr("بلا حساب (عام)", "No account (public)"))
                        }
                    }
                    Text(
                        tr("لا يُرسل لهذا المستودع إلا رمز الحساب المختار، ولا يُرسل إلا إلى موقعه.", "Only the chosen account's token is sent for this repository, and only to its site."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            if (candidates.isEmpty()) {
                TextButton(onClick = { onClose(); onAddAccount() }) { Text(tr("إضافة حساب…", "Add account…")) }
            } else {
                TextButton(onClick = { model.setRepoAccount(entry.id, chosen) }) { Text(tr("استعماله", "Use")) }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("إلغاء", "Cancel")) } },
    )
}

@Composable
private fun DeviceCodeBox(s: DesktopGitHub.SignIn.Device, model: DesktopModel, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(tr("اكتب هذا الرمز على GitHub ثم وافق:", "Enter this code on GitHub, then approve:"), style = MaterialTheme.typography.bodyMedium)
        SelectionContainer {
            Text(s.userCode, fontFamily = FontFamily.Monospace, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                copy(s.userCode)
                model.browse(s.uri)
            }) { Text(tr("نسخ الرمز وفتح GitHub", "Copy code and open GitHub")) }
            TextButton(onClick = onCancel) { Text(tr("إلغاء", "Cancel")) }
        }
        Text(s.uri, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
        Text(tr("بانتظار الموافقة على GitHub…", "Waiting for approval on GitHub…"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}

/** نص لاتيني (اسم، فرع) معزول باتجاهه في سطر عربي: «@ana» لا تصير «ana@». */
fun ltr(text: String): String = "\u2066$text\u2069"

/** «ملف واحد»، «ملفان»، «3 ملفات»، «11 ملفاً». */
fun fileCount(n: Int): String = when {
    n == 1 -> tr("ملف واحد", "1 file")
    n == 2 -> tr("ملفان", "2 files")
    n % 100 in 3..10 -> tr("$n ملفات", "$n files")
    else -> tr("$n ملفاً", "$n files")
}

/** «512 بايت»، «3.4 ك.ب»، «12.0 م.ب»، «1.2 غ.ب». */
fun humanSize(bytes: Long): String {
    if (bytes < 1024) return tr("$bytes بايت", "$bytes bytes")
    val units = listOf(tr("ك.ب", "KB"), tr("م.ب", "MB"), tr("غ.ب", "GB"), tr("ت.ب", "TB"))
    var v = bytes / 1024.0
    var i = 0
    while (v >= 1024 && i < units.size - 1) { v /= 1024; i++ }
    return String.format(java.util.Locale.ROOT, "%.1f %s", v, units[i])
}

fun copy(text: String) {
    runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
}

/** فوق الشريط الجانبي: ملفات المستودع أو تعليقاته، ولمستودع على GitHub الـ Issues والـ Pull Requests وصفحته في المتصفح. */
@Composable
fun PaneChips(model: DesktopModel) {
    val entry = model.selected ?: return
    val gh = model.github
    val onGitHub = gh.onGitHub(entry)
    val scope = rememberCoroutineScope()
    val pane = gh.paneFor(entry)
    // ما لم يُرسل من تعليقات المستودع يُعدّ على شارته
    val unsent = model.comments.all.count { it.repoId == entry.id && !it.isSent }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(selected = pane == DesktopGitHub.Pane.FILES || pane == DesktopGitHub.Pane.UPDATE, onClick = { gh.pane = DesktopGitHub.Pane.FILES }, label = { Text(tr("الملفات", "Files")) })
        if (onGitHub) {
            FilterChip(selected = pane == DesktopGitHub.Pane.ISSUES, onClick = { gh.pane = DesktopGitHub.Pane.ISSUES; scope.launch { gh.loadList() } }, label = { Text("Issues") })
            FilterChip(selected = pane == DesktopGitHub.Pane.PULLS || pane == DesktopGitHub.Pane.CHANGES, onClick = { gh.pane = DesktopGitHub.Pane.PULLS; scope.launch { gh.loadList() } }, label = { Text("PRs") })
        }
        // سجلّ المستودع، وملفات commit منه (P5.7)
        FilterChip(
            selected = pane == DesktopGitHub.Pane.LOG || pane == DesktopGitHub.Pane.COMMIT,
            onClick = { scope.launch { model.commits.openLog() } },
            label = { Text(tr("السجلّ", "History")) },
        )
        FilterChip(
            selected = pane == DesktopGitHub.Pane.COMMENTS,
            onClick = { gh.pane = DesktopGitHub.Pane.COMMENTS },
            label = { Text(if (unsent > 0) tr("التعليقات ($unsent)", "Comments ($unsent)") else tr("التعليقات", "Comments")) },
        )
        if (onGitHub) IconButton(onClick = { gh.repoUrl(entry)?.let(model::browse) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, tr("المستودع على GitHub", "Repository on GitHub")) }
    }
}

/** قائمة الـ Issues أو الـ Pull Requests للمستودع المختار: المفتوح أو المغلق، والبحث فيها. */
@Composable
fun ItemsPane(model: DesktopModel, modifier: Modifier) {
    val gh = model.github
    val scope = rememberCoroutineScope()
    val key = gh.currentKey() ?: return
    LaunchedEffect(key) { gh.loadList() }
    val view = gh.lists[key]
    var typed by remember(key.repoId, key.pulls) { mutableStateOf(gh.words) }
    val ctrl = ctrlPressed()
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !gh.closed, onClick = { gh.closed = false }, label = { Text(tr("المفتوح", "Open")) })
            FilterChip(selected = gh.closed, onClick = { gh.closed = true }, label = { Text(tr("المغلق", "Closed")) })
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { scope.launch { gh.loadList(force = true) } }, enabled = view?.loading != true) { Icon(Icons.Filled.Refresh, tr("تحديث", "Refresh")) }
            IconButton(onClick = { gh.listUrl()?.let(model::browse) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, tr("فتح على GitHub", "Open on GitHub")) }
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            singleLine = true,
            placeholder = { Text(if (key.pulls) tr("بحث في الـ Pull Requests", "Search pull requests") else tr("بحث في الـ Issues", "Search issues")) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (typed.isNotEmpty()) IconButton(onClick = { typed = ""; gh.words = "" }) { Icon(Icons.Filled.Close, tr("مسح", "Clear")) } },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) { gh.words = typed.trim(); true } else false
            },
        )
        if (view?.loading == true) LinearProgressIndicator(Modifier.fillMaxWidth())
        val list = view?.items.orEmpty()
        val shown = (model.location as? Location.Issue)?.takeIf { it.repoId == key.repoId }?.number
        when {
            view?.error != null && list.isEmpty() -> Message(view.error) { scope.launch { gh.loadList(force = true) } }
            view != null && !view.loading && list.isEmpty() -> Message(
                when {
                    key.words.isNotEmpty() -> tr("لا شيء يطابق هذا البحث.", "Nothing matches this search.")
                    key.pulls -> if (key.closed) tr("لا Pull Requests مغلقة.", "No closed pull requests.") else tr("لا Pull Requests مفتوحة.", "No open pull requests.")
                    else -> if (key.closed) tr("لا Issues مغلقة.", "No closed issues.") else tr("لا Issues مفتوحة.", "No open issues.")
                },
            )
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.number }) { item ->
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem(tr("فتح", "Open")) { gh.openItem(item.number) },
                            ContextMenuItem(tr("فتح في تبويب جديد", "Open in new tab")) { gh.openItem(item.number, newTab = true) },
                            ContextMenuItem(tr("فتح على GitHub", "Open on GitHub")) { model.browse(item.url) },
                            ContextMenuItem(tr("نسخ الرابط", "Copy link")) { copy(item.url) },
                        )
                    }) {
                        ItemRow(item, selected = item.number == shown) { gh.openItem(item.number, newTab = ctrl()) }
                    }
                    HorizontalDivider()
                }
                if (view?.error != null) item { Message(view.error) { scope.launch { gh.loadList(more = true) } } }
                else if (view?.more == true) item {
                    TextButton(onClick = { scope.launch { gh.loadList(more = true) } }, enabled = !view.loading, modifier = Modifier.fillMaxWidth()) { Text(tr("عرض المزيد", "Show more")) }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String, onRetry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onRetry != null) TextButton(onClick = onRetry) { Text(tr("إعادة المحاولة", "Retry")) }
    }
}

/** لون حالة الـ Issue أو الـ Pull Request، كما يلوّنها GitHub. */
fun stateColor(item: GitHubItem): Color = when {
    item.state == ItemState.MERGED -> Color(0xFF8250DF)
    item.state == ItemState.CLOSED -> if (item.pull) Color(0xFFCF222E) else Color(0xFF8250DF)
    item.draft -> Color(0xFF6E7781)
    else -> Color(0xFF1A7F37)
}

@Composable
fun StateBadge(item: GitHubItem) {
    Surface(color = stateColor(item), contentColor = Color.White, shape = RoundedCornerShape(10.dp)) {
        Text(DesktopGitHub.stateWord(item), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
    }
}

@Composable
private fun ItemRow(item: GitHubItem, selected: Boolean, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StateBadge(item)
            Text("#${item.number} · " + ltr("@" + item.author), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(item.title)))
        val parts = listOfNotNull(
            tr("حُدّث ", "Updated ") + DesktopGitHub.time(item.updatedAt),
            item.comments.takeIf { it > 0 }?.let { "💬 $it" },
            if (item.pull && item.head != null && item.base != null) ltr("${item.head} → ${item.base}") else null,
        )
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (item.labels.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                item.labels.forEach { l ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(l, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                    }
                }
            }
        }
    }
}

/** ملفات Pull Request المتغيرة في الشريط الجانبي: نقرة تفتح الملف مقارنةً بما كان عند نقطة التفرّع. */
@Composable
fun PullFilesPane(model: DesktopModel, modifier: Modifier) {
    val gh = model.github
    val p = gh.pullFiles ?: return
    val ctrl = ctrlPressed()
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { gh.pane = DesktopGitHub.Pane.PULLS }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, tr("قائمة الـ Pull Requests", "Pull request list")) }
            Column(Modifier.weight(1f)) {
                val title = "#${p.item.number} ${p.item.title}"
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall.copy(textDirection = directionOf(title)))
                val branches = if (p.item.head != null && p.item.base != null) " · " + ltr("${p.item.head} → ${p.item.base}") else ""
                Text(fileCount(p.files.size) + branches, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val shown = (model.location as? Location.Diff)?.takeIf { it.rev == p.to }?.path
        ChangedFilesList(p.files, shown, onCopy = { model.copyPath(p.repoId, it) }, onNewTab = { f -> gh.openPullFile(f, newTab = true) }) { f -> gh.openPullFile(f, newTab = ctrl()) }
    }
}

/**
 * ملفات تغيّرت بين نسختين: علامة نوع التغيير، والمسار، وأعداد السطور؛ نقرة تفتح الملف مقارنةً، والنقر الأيمن
 * قائمة فيها فتحه في تبويب جديد ([onNewTab]) ونسخ مساره.
 */
@Composable
fun ChangedFilesList(files: List<FileChange>, shown: String?, onCopy: (String) -> Unit, onNewTab: ((FileChange) -> Unit)? = null, onOpen: (FileChange) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(files, key = { it.path }) { f ->
            ContextMenuArea(items = {
                buildList {
                    add(ContextMenuItem(tr("فتح", "Open")) { onOpen(f) })
                    onNewTab?.let { add(ContextMenuItem(tr("فتح في تبويب جديد", "Open in new tab")) { it(f) }) }
                    add(ContextMenuItem(tr("نسخ المسار", "Copy path")) { onCopy(f.path) })
                }
            }) {
            Row(
                Modifier.fillMaxWidth()
                    .background(if (f.path == shown) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                    .clickable { onOpen(f) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val (mark, color) = when (f.kind) {
                    ChangeKind.ADDED, ChangeKind.COPIED -> "+" to Color(0xFF1A7F37)
                    ChangeKind.DELETED -> "−" to Color(0xFFCF222E)
                    ChangeKind.RENAMED -> "→" to Color(0xFF0969DA)
                    ChangeKind.MODIFIED -> "~" to Color(0xFF0969DA)
                }
                Text(mark, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                // المسار بجانب علامته (يمين اللوحة) ولو كان لاتينياً، والأعداد في طرفها الآخر
                Text(f.path, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Right, style = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(f.path)))
                if (f.added != null || f.removed != null) {
                    Text("+${f.added ?: 0} −${f.removed ?: 0}", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            }
        }
    }
}

/** ما تغيّر في آخر تحديث للمستودع، في الشريط الجانبي: نقرة تفتح الملف مقارنةً بما كان قبل التحديث. */
@Composable
fun UpdateFilesPane(model: DesktopModel, modifier: Modifier) {
    val u = model.updateFiles ?: return
    val ctrl = ctrlPressed()
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { model.github.pane = DesktopGitHub.Pane.FILES }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, tr("الملفات", "Files")) }
            Column(Modifier.weight(1f)) {
                Text(tr("ما تغيّر في آخر تحديث", "Changed in the last update"), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                val range = ltr("${u.from?.take(7) ?: "…"} → ${u.to.take(7)}")
                Text(
                    fileCount(u.files.size) + " · " + ltr(formatTime(u.record.at / 1000)) + " · " + range,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val shown = (model.location as? Location.Diff)?.takeIf { it.rev == u.to && it.repoId == u.repoId }?.path
        ChangedFilesList(u.files, shown, onCopy = { model.copyPath(u.repoId, it) }, onNewTab = { f -> model.openUpdateFile(f, newTab = true) }) { f -> model.openUpdateFile(f, newTab = ctrl()) }
    }
}

/**
 * ما فوق العارض لصفحة Issue أو Pull Request: الرجوع والتقدّم، والعنوان وحاله، وقراءتها من جديد، والرد،
 * وفتحها على GitHub، وللـ Pull Request ملفاته المتغيرة.
 */
@Composable
fun IssueBar(model: DesktopModel, loc: Location.Issue, replying: Boolean, onReply: () -> Unit) {
    val gh = model.github
    val scope = rememberCoroutineScope()
    val view = gh.view(loc)
    val item = view?.item
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = model::back, enabled = model.tab?.canGoBack == true) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("رجوع (Alt+←)", "Back (Alt+←)")) }
        IconButton(onClick = model::forward, enabled = model.tab?.canGoForward == true) { Icon(Icons.AutoMirrored.Filled.ArrowForward, tr("تقدّم (Alt+→)", "Forward (Alt+→)")) }
        if (item != null) StateBadge(item)
        val title = item?.let { "#${it.number} ${it.title}" } ?: "#${loc.number}"
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // بجانب حاله ولو كان العنوان لاتينياً
            textAlign = TextAlign.Right,
            style = MaterialTheme.typography.titleSmall.copy(textDirection = directionOf(title)),
        )
        if (item?.pull == true) {
            TextButton(onClick = { scope.launch { gh.openPullFiles(item) } }, enabled = model.progress == null) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(item.changedFiles?.let { tr("الملفات المتغيرة ($it)", "Changed files ($it)") } ?: tr("الملفات المتغيرة", "Changed files"), maxLines = 1, softWrap = false)
            }
        }
        TextButton(onClick = onReply, enabled = item != null && !replying) {
            Icon(Icons.Outlined.AddComment, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("رد", "Reply"), maxLines = 1)
        }
        IconButton(onClick = { scope.launch { gh.loadItem(loc.repoId, loc.number, force = true) } }, enabled = view?.loading != true) { Icon(Icons.Filled.Refresh, tr("قراءتها من جديد", "Reload")) }
        IconButton(onClick = { gh.webUrl(loc)?.let(model::browse) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, tr("فتح على GitHub", "Open on GitHub")) }
    }
    if (view == null || view.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    view?.error?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    HorizontalDivider()
}

/** الرد في محادثة Issue أو Pull Request: يُكتب بجانب الصفحة ويُرسل بالحساب. */
@Composable
fun ReplyPane(model: DesktopModel, loc: Location.Issue, onOpenAccount: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val gh = model.github
    val scope = rememberCoroutineScope()
    var body by remember(loc) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    Column(modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("رد على #${loc.number}", "Reply to #${loc.number}"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onClose, enabled = !sending) { Icon(Icons.Filled.Close, tr("إغلاق", "Close")) }
        }
        if (model.gitHubAccountOf(model.state.repo(loc.repoId)) == null) {
            Text(tr("كتابة الرد تحتاج حساب GitHub يُختار لهذا المستودع.", "Replying needs a GitHub account chosen for this repository."), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenAccount, modifier = Modifier.padding(top = 8.dp)) { Text(tr("اختيار الحساب…", "Choose account…")) }
            return@Column
        }
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            minLines = 6,
            placeholder = { Text(tr("نص الرد (Markdown)", "Reply text (Markdown)")) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = directionOf(body)),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onClose, enabled = !sending) { Text(tr("إلغاء", "Cancel")) }
            Button(
                onClick = {
                    sending = true
                    scope.launch {
                        val ok = gh.reply(loc.repoId, loc.number, body)
                        sending = false
                        if (ok) {
                            body = ""
                            onClose()
                        }
                    }
                },
                enabled = body.isNotBlank() && !sending,
            ) { Text(if (sending) tr("يُرسل…", "Sending…") else tr("إرسال", "Send")) }
        }
    }
}
