@file:OptIn(ExperimentalLayoutApi::class)

package io.github.ehabshweiki.repolens.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.AppViewModel
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.SignInState
import io.github.ehabshweiki.repolens.core.HostAccount
import io.github.ehabshweiki.repolens.core.HostSite
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.WebHostKind
import java.text.DateFormat
import java.util.Date

/** صفحة إنشاء رمز GitHub دقيق الصلاحيات، معبّأة بما يحتاجه التطبيق (docs/github-token.md). */
private const val NEW_TOKEN_URL =
    "https://github.com/settings/personal-access-tokens/new?name=RepoLens+RTL" +
        "&description=Read+private+repositories%2C+add+files%2C+comment+and+sync+notes+from+RepoLens+RTL" +
        // Contents للكتابة: إضافة الملفات إلى المستودع بطلب سحب أو commit (P4.55)
        "&contents=write&pull_requests=write&issues=write&gists=write"

/** المواقع التي يُضاف عليها حساب، بترتيب اختيارها. */
enum class SiteChoice { GITHUB, GITLAB, BITBUCKET, CODEBERG, SELF_GITLAB, SELF_GITEA }

/** الموقع الذي أُضيف عليه [account]: به يُفتح النموذج لإدخال رمز جديد له. */
private fun choiceOf(account: HostAccount): SiteChoice = when {
    account.kind == WebHostKind.GITHUB -> SiteChoice.GITHUB
    account.kind == WebHostKind.BITBUCKET -> SiteChoice.BITBUCKET
    account.kind == WebHostKind.GITLAB -> if (account.webBase == HostSite.GITLAB.webBase) SiteChoice.GITLAB else SiteChoice.SELF_GITLAB
    account.webBase == HostSite.CODEBERG.webBase -> SiteChoice.CODEBERG
    else -> SiteChoice.SELF_GITEA
}

@Composable
private fun choiceName(choice: SiteChoice): String = when (choice) {
    SiteChoice.GITHUB -> "GitHub"
    SiteChoice.GITLAB -> "GitLab"
    SiteChoice.BITBUCKET -> "Bitbucket"
    SiteChoice.CODEBERG -> "Codeberg"
    SiteChoice.SELF_GITLAB -> stringResource(R.string.site_self_gitlab)
    SiteChoice.SELF_GITEA -> stringResource(R.string.site_self_gitea)
}

/**
 * قسم الحسابات في الإعدادات (P4.43): حسابات على GitHub وGitLab وBitbucket وCodeberg وGitea، وأكثر من حساب
 * على الموقع نفسه. كل حساب برمزه المشفَّر وحده، وكل مستودع يستعمل الحساب الذي رُبط به وحده.
 */
@Composable
fun AccountSection(vm: AppViewModel, accounts: List<HostAccount>, repos: List<RepoEntry>) {
    Text(stringResource(R.string.settings_account), style = MaterialTheme.typography.titleSmall)
    if (!vm.endpoints.isReal) {
        // نسخة debug موجَّهة إلى خادم وهمي: تنبيه كي لا يُلصق رمز حقيقي
        Text("DEBUG: fake GitHub at ${vm.endpoints.apiBase}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Text(stringResource(R.string.accounts_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    // نموذج الإضافة مفتوح؛ ومعرّف حساب خرج يُدخل له رمز جديد، أو null لحساب جديد
    var adding by rememberSaveable { mutableStateOf(accounts.isEmpty()) }
    var again by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        vm.accountAdded.collect {
            adding = false
            again = null
        }
    }
    if (accounts.isEmpty() && !adding) Text(stringResource(R.string.accounts_none), style = MaterialTheme.typography.bodyMedium)
    accounts.forEach { account ->
        AccountCard(vm, account, used = repos.count { it.accountId == account.id }) {
            vm.cancelSignIn()
            vm.clearSignInError()
            again = account.id
            adding = true
        }
    }
    if (adding) {
        val preset = accounts.firstOrNull { it.id == again }
        // حساب آخر يُطلب له رمز يبدأ نموذجه من موقعه
        key(preset?.id) {
            AddAccountPanel(vm, preset, onCancel = {
                vm.cancelSignIn()
                adding = false
                again = null
            })
        }
    } else {
        OutlinedButton(onClick = { adding = true }, modifier = Modifier.testTag("addAccount")) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
            Text(stringResource(R.string.add_account), Modifier.padding(start = 8.dp))
        }
    }
}

/** بطاقة حساب: موقعه واسمه، وموعد انتهاء رمزه، وعدد مستودعاته، وإدخال رمز جديد إن خرج، والإزالة. */
@Composable
private fun AccountCard(vm: AppViewModel, account: HostAccount, used: Int, onSignInAgain: () -> Unit) {
    var confirm by rememberSaveable(account.id) { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth().testTag("account:${account.login}@${account.host}")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(HostSite.of(account).name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("@${account.login}", style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr))
                    account.name?.takeIf { it != account.login }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    Text(
                        account.webBase.removePrefix("https://"),
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { confirm = true }) { Text(stringResource(R.string.remove_account)) }
            }
            if (account.viaApp) {
                Text(stringResource(R.string.signed_in_app), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            account.tokenExpiresAt?.takeIf { !account.signedOut }?.let { at ->
                val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(at))
                val expired = at < System.currentTimeMillis()
                Text(
                    stringResource(if (expired) R.string.token_expired_on else R.string.token_expires_on, date),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (account.lacksRepoScope && !account.signedOut) {
                Text(stringResource(R.string.token_lacks_repo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (used > 0) {
                Text(stringResource(R.string.account_repos_using, used), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (account.signedOut) {
                Text(stringResource(R.string.account_signed_out), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                Button(onClick = onSignInAgain) { Text(stringResource(R.string.sign_in)) }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.remove_account)) },
            text = { Text(stringResource(R.string.remove_account_confirm, account.label)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    vm.removeAccount(account.id)
                }) { Text(stringResource(R.string.remove_account)) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * إضافة حساب: اختيار الموقع، ثم الدخول بتطبيق GitHub أو برمز يُنشأ على الموقع. [preset]: حساب خرج يُدخل له
 * رمز جديد، فيبدأ النموذج من موقعه وعنوان خادمه وبريده.
 */
@Composable
fun AddAccountPanel(vm: AppViewModel, preset: HostAccount?, onCancel: (() -> Unit)?) {
    var choice by rememberSaveable { mutableStateOf(preset?.let(::choiceOf) ?: SiteChoice.GITHUB) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.add_account), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SiteChoice.entries.forEach { c ->
                FilterChip(
                    selected = c == choice,
                    onClick = {
                        if (c != choice) {
                            vm.cancelSignIn()
                            vm.clearSignInError()
                            choice = c
                        }
                    },
                    label = { Text(choiceName(c)) },
                    modifier = Modifier.testTag("site:${c.name}"),
                )
            }
        }
        key(choice) {
            if (choice == SiteChoice.GITHUB) SignInPanel(vm) else SiteTokenForm(vm, choice, preset)
        }
        onCancel?.let { TextButton(onClick = it) { Text(stringResource(R.string.cancel)) } }
    }
}

/** الدخول إلى GitHub: بحساب GitHub (رمز قصير يُكتب في المتصفح) أو برمز وصول ملصوق. يوضع داخل عمود. */
@Composable
fun SignInPanel(vm: AppViewModel) {
    val state by vm.signIn.collectAsStateWithLifecycle()
    val withGitHub = vm.canSignInWithGitHub
    // بناء بلا تطبيق GitHub مسجَّل: الرمز الملصوق هو الطريق الوحيد
    var pasting by rememberSaveable { mutableStateOf(!withGitHub) }
    // رسالة الرفض تخص المحاولة الأخيرة: لا تبقى بعد مغادرة الشاشة. طلب دخول جارٍ يبقى
    DisposableEffect(Unit) { onDispose { vm.clearSignInError() } }

    val device = state as? SignInState.Device
    when {
        device != null -> DeviceCode(vm, device)
        pasting -> GitHubTokenForm(vm, state, onUseGitHub = if (withGitHub) ({ pasting = false; vm.clearSignInError() }) else null)
        else -> {
            Text(stringResource(R.string.sign_in_app_intro), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { vm.signInWithGitHub() }, enabled = state != SignInState.Checking, modifier = Modifier.testTag("signInWithGitHub")) {
                if (state == SignInState.Checking) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.sign_in_with_github))
                }
            }
            (state as? SignInState.Failed)?.let { Text(it.text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            TextButton(onClick = { pasting = true; vm.clearSignInError() }) { Text(stringResource(R.string.use_token_instead)) }
        }
    }
}

/** الرمز القصير الذي يكتبه المستخدم على GitHub، وزر ينسخه ويفتح الصفحة. */
@Composable
private fun DeviceCode(vm: AppViewModel, device: SignInState.Device) {
    val context = LocalContext.current
    Text(stringResource(R.string.device_code_title), style = MaterialTheme.typography.bodyMedium)
    SelectionContainer {
        Text(
            device.userCode,
            modifier = Modifier.fillMaxWidth().testTag("userCode"),
            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Ltr, fontFamily = FontFamily.Monospace, letterSpacing = 4.sp),
            textAlign = TextAlign.Center,
        )
    }
    Button(
        onClick = {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("GitHub code", device.userCode))
            vm.openUrl(device.uri)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.device_open)) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        Text(stringResource(R.string.device_waiting), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { vm.cancelSignIn() }) { Text(stringResource(R.string.cancel)) }
    }
}

@Composable
private fun GitHubTokenForm(vm: AppViewModel, state: SignInState, onUseGitHub: (() -> Unit)?) {
    // الرمز لا يُحفظ مع حالة الشاشة: يبقى في الذاكرة حتى الدخول فقط
    var token by remember { mutableStateOf("") }
    val checking = state == SignInState.Checking
    val site = HostSite.gitHub(vm.endpoints)
    val submit = { if (token.isNotBlank()) vm.addAccount(site, token) }

    Text(stringResource(R.string.sign_in_intro), style = MaterialTheme.typography.bodyMedium)
    TokenField(token, { token = it; vm.clearSignInError() }, state, onDone = submit)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = submit, enabled = token.isNotBlank() && !checking, modifier = Modifier.testTag("addToken")) {
            if (checking) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.sign_in))
        }
        TextButton(onClick = { vm.openUrl(if (vm.endpoints.isReal) NEW_TOKEN_URL else site.tokenPage) }) { Text(stringResource(R.string.create_token)) }
    }
    Text(stringResource(R.string.token_permissions_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (onUseGitHub != null) TextButton(onClick = onUseGitHub) { Text(stringResource(R.string.sign_in_with_github)) }
}

/**
 * حساب برمز على GitLab أو Bitbucket أو Codeberg أو خادم GitLab/Gitea خاص: عنوان الخادم للخادم الخاص (https وحده)،
 * وبريد حساب Atlassian لـ Bitbucket، ثم الرمز. يُتحقق منه عند الموقع قبل حفظه.
 */
@Composable
private fun SiteTokenForm(vm: AppViewModel, choice: SiteChoice, preset: HostAccount?) {
    val state by vm.signIn.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { vm.clearSignInError() } }
    val selfKind = when (choice) {
        SiteChoice.SELF_GITLAB -> WebHostKind.GITLAB
        SiteChoice.SELF_GITEA -> WebHostKind.GITEA
        else -> null
    }
    var server by rememberSaveable { mutableStateOf(preset?.takeIf { selfKind != null && it.kind == selfKind }?.webBase.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(preset?.email.orEmpty()) }
    // الرمز لا يُحفظ مع حالة الشاشة: يبقى في الذاكرة حتى الإضافة فقط
    var token by remember { mutableStateOf("") }
    val site: HostSite? = when (choice) {
        SiteChoice.GITLAB -> HostSite.GITLAB
        SiteChoice.BITBUCKET -> HostSite.BITBUCKET
        SiteChoice.CODEBERG -> HostSite.CODEBERG
        else -> selfKind?.let { HostSite.selfHosted(it, server) }
    }
    val checking = state == SignInState.Checking
    val ready = site != null && token.isNotBlank() && (!site.needsEmail || email.isNotBlank()) && !checking
    val submit = { if (ready && site != null) vm.addAccount(site, token, email.takeIf { site.needsEmail }) }
    val ltr = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr)

    if (selfKind != null) {
        val bad = server.isNotBlank() && site == null
        OutlinedTextField(
            value = server,
            onValueChange = { server = it; vm.clearSignInError() },
            modifier = Modifier.fillMaxWidth().testTag("server"),
            label = { Text(stringResource(R.string.server_address)) },
            placeholder = { Text("git.example.com", style = ltr) },
            singleLine = true,
            enabled = !checking,
            textStyle = ltr,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false, imeAction = ImeAction.Next),
            isError = bad,
            supportingText = if (bad) ({ Text(stringResource(R.string.server_address_bad)) }) else null,
        )
    }
    if (choice == SiteChoice.BITBUCKET) {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; vm.clearSignInError() },
            modifier = Modifier.fillMaxWidth().testTag("email"),
            label = { Text(stringResource(R.string.account_email)) },
            singleLine = true,
            enabled = !checking,
            textStyle = ltr,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Next),
        )
    }
    val siteName = site?.let { if (selfKind != null) it.host else it.name } ?: choiceName(choice)
    Text(stringResource(R.string.site_token_intro, siteName), style = MaterialTheme.typography.bodyMedium)
    TokenField(token, { token = it; vm.clearSignInError() }, state, onDone = submit)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = submit, enabled = ready, modifier = Modifier.testTag("addToken")) {
            if (checking) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.add_account))
        }
        TextButton(onClick = { site?.let { vm.openUrl(it.tokenPage) } }, enabled = site != null) { Text(stringResource(R.string.create_token)) }
    }
    site?.let {
        Text(
            stringResource(R.string.site_token_hint, it.scopes, it.host),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** حقل الرمز: مخفيّ إلا بطلب، بلا تصحيح ولا اقتراحات، ورسالة الرفض تحته. */
@Composable
private fun TokenField(token: String, onChange: (String) -> Unit, state: SignInState, onDone: () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = token,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().testTag("token"),
        label = { Text(stringResource(R.string.access_token)) },
        singleLine = true,
        enabled = state != SignInState.Checking,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        isError = state is SignInState.Failed,
        supportingText = (state as? SignInState.Failed)?.let { failed -> { Text(failed.text) } },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    stringResource(if (visible) R.string.hide_token else R.string.show_token),
                )
            }
        },
    )
}
