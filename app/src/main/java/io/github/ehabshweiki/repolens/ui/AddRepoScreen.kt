@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.ehabshweiki.repolens.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.AccountRepos
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.AccountBinding
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.RepoEntry
import io.github.ehabshweiki.repolens.core.RepoInfo
import io.github.ehabshweiki.repolens.core.WebHostKind
import io.github.ehabshweiki.repolens.core.normalizeRepoUrl
import kotlinx.coroutines.launch
import java.util.Locale

/** موضع عنوان قسم الحساب في القائمة: بعد نموذج الرابط. */
private const val ACCOUNT_ITEM = 1

/** من هذا العدد فصاعداً يظهر حقل التصفية فوق مستودعات الحساب. */
private const val FILTER_FROM = 7

/**
 * إضافة مستودع: برابط إلى أي خادم git مع اختيار حسابه، أو باختياره من مستودعات أحد الحسابات (P4.43). المستودع
 * يُربط بالحساب الذي اختير له وحده.
 */
@Composable
fun AddRepoScreen(env: ScreenEnv) {
    val vm = env.vm
    val accounts = env.state.accounts
    val active = accounts.filterNot { it.signedOut }
    val chosenId by vm.addRepoAccount.collectAsStateWithLifecycle()
    // الحساب الذي تُعرض مستودعاته: الذي اختير، وإلا أول حساب لم يخرج
    val account = active.firstOrNull { it.id == chosenId } ?: active.firstOrNull()
    val listedAll by vm.accountRepos.collectAsStateWithLifecycle()
    val listed = account?.let { listedAll[it.id] } ?: AccountRepos.None
    val prefill by vm.addRepoPrefill.collectAsStateWithLifecycle()
    var url by rememberSaveable { mutableStateOf("") }
    var branch by rememberSaveable { mutableStateOf("") }
    var shallow by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable(account?.id) { mutableStateOf("") }
    // حساب الرابط: null لم يُختر (يُقترح الوحيد على خادمه)، "" بلا حساب، أو معرّف حساب
    var linkPick by rememberSaveable { mutableStateOf<String?>(null) }
    val candidates = remember(url, accounts) { AccountBinding.candidates(accounts, normalizeRepoUrl(url.trim())) }
    val linkAccount: String? = when {
        linkPick == "" -> null
        linkPick != null && candidates.any { it.id == linkPick } -> linkPick
        else -> candidates.singleOrNull()?.id
    }
    // بعد العودة من صفحة اختيار المستودعات على GitHub تُقرأ القائمة من جديد
    var choosing by rememberSaveable { mutableStateOf(false) }

    // رابط وصل بالمشاركة من تطبيق آخر
    LaunchedEffect(prefill) {
        prefill?.let {
            url = it
            vm.addRepoPrefill.value = null
        }
    }
    LaunchedEffect(account?.id) { account?.let { vm.loadAccountRepos(it.id) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (choosing) {
            choosing = false
            account?.let { vm.loadAccountRepos(it.id, force = true) }
        }
    }

    // المستودعات المضافة، بعنوانها الموحَّد: تُعلَّم في القائمة ولا تُستنسخ مرتين
    val added: Map<String, RepoEntry> = remember(env.state.repos) { env.state.repos.associateBy { key(it.url) } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val choose = {
        choosing = true
        vm.openUrl(vm.chooseReposUrl)
    }
    // مجلد على الجهاز يُستورد مستودعاً (P4.58)
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            vm.leaveAddRepo()
            vm.importFolder(tree)
        }
    }

    ScreenScaffold(
        title = stringResource(R.string.add_repo),
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        avoidKeyboard = true,
        actions = { SettingsOnlyMenu() },
    ) {
        LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 12.dp)) {
            item(key = "link") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinkForm(
                        url = url, onUrl = { url = it },
                        branch = branch, onBranch = { branch = it },
                        shallow = shallow, onShallow = { shallow = it },
                        onClone = {
                            vm.leaveAddRepo()
                            vm.addRepo(url, branch.ifBlank { null }, shallow, linkAccount)
                        },
                        picker = { AccountPicker(candidates, linkAccount) { linkPick = it ?: "" } },
                    )
                }
            }
            item(key = "folder") {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.import_folder), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.import_folder_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { pickFolder.launch(null) }, modifier = Modifier.testTag("importFolder")) {
                        Icon(Icons.Outlined.DriveFolderUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.choose_folder))
                    }
                }
            }
            item(key = "account") {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(Modifier.padding(start = 16.dp, end = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.add_from_account), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (account != null) {
                        IconButton(onClick = { vm.loadAccountRepos(account.id, force = true) }, enabled = listed != AccountRepos.Loading) {
                            Icon(Icons.Filled.Refresh, stringResource(R.string.reload))
                        }
                    }
                }
                // أكثر من حساب: يُختار الحساب الذي تُعرض مستودعاته
                if (active.size > 1) {
                    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        active.forEach { a ->
                            FilterChip(
                                selected = a.id == account?.id,
                                onClick = { vm.addRepoAccount.value = a.id },
                                label = { Text(accountChoiceText(a)) },
                                modifier = Modifier.testTag("listAccount:${a.login}"),
                            )
                        }
                    }
                }
            }
            if (account == null) {
                item(key = "signIn") {
                    // لا حساب، أو خرجت كلها: يُضاف حساب هنا (أو يُدخل رمز جديد لأول حساب خرج)
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AddAccountPanel(vm, accounts.firstOrNull(), onCancel = null)
                    }
                }
            } else {
                when (val state = listed) {
                    AccountRepos.None, AccountRepos.Loading -> item(key = "loading") {
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
                    }
                    is AccountRepos.Failed -> item(key = "failed") {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text(state.text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { vm.loadAccountRepos(account.id, force = true) }) { Text(stringResource(R.string.retry)) }
                        }
                    }
                    is AccountRepos.Loaded -> {
                        val repos = state.reachable.repos
                        val shown = filter.trim().lowercase(Locale.ROOT).let { f -> if (f.isEmpty()) repos else repos.filter { f in it.fullName.lowercase(Locale.ROOT) } }
                        if (repos.size >= FILTER_FROM) {
                            item(key = "filter") {
                                OutlinedTextField(
                                    value = filter,
                                    onValueChange = { filter = it },
                                    label = { Text(stringResource(R.string.filter_repos)) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                    // عند الكتابة يصعد عنوان القسم إلى أعلى الشاشة: النتائج تبقى فوق لوحة المفاتيح
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("repoFilter")
                                        .onFocusChanged { if (it.isFocused) scope.launch { listState.animateScrollToItem(ACCOUNT_ITEM) } },
                                )
                            }
                        }
                        if (repos.isEmpty()) {
                            item(key = "empty") {
                                Text(
                                    stringResource(if (account.viaApp) R.string.no_account_repos_app else R.string.no_account_repos_token),
                                    Modifier.padding(horizontal = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        } else if (shown.isEmpty()) {
                            item(key = "noMatch") {
                                Text(stringResource(R.string.no_filter_match), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        items(shown, key = { "repo:" + it.fullName }) { repo ->
                            val existing = added[key(repo.cloneUrl)]
                            AccountRepoRow(repo, isAdded = existing != null) {
                                if (existing != null) {
                                    vm.replace(Location.Dir(existing.id))
                                } else {
                                    vm.leaveAddRepo()
                                    vm.addRepo(repo.cloneUrl, null, false, account.id)
                                }
                            }
                        }
                        if (account.kind == WebHostKind.GITHUB && account.viaApp) {
                            item(key = "choose") {
                                OutlinedButton(onClick = choose, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("chooseRepos")) {
                                    Text(stringResource(R.string.choose_on_github))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun key(url: String) = normalizeRepoUrl(url).lowercase(Locale.ROOT)

@Composable
private fun LinkForm(
    url: String,
    onUrl: (String) -> Unit,
    branch: String,
    onBranch: (String) -> Unit,
    shallow: Boolean,
    onShallow: (Boolean) -> Unit,
    onClone: () -> Unit,
    picker: @Composable () -> Unit,
) {
    val ltr = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
    Text(stringResource(R.string.add_from_link), style = MaterialTheme.typography.titleSmall)
    OutlinedTextField(
        value = url,
        onValueChange = onUrl,
        label = { Text(stringResource(R.string.repo_url)) },
        placeholder = { Text(stringResource(R.string.repo_url_hint), style = ltr) },
        singleLine = true,
        textStyle = ltr,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().testTag("repoUrl"),
    )
    // حساب المستودع: يظهر إن كان على خادم الرابط حساب
    picker()
    // الفرع والاستنساخ السطحي قليلا الاستعمال: خلف زر، ويبقيان ظاهرين إن مُلئا
    var options by rememberSaveable { mutableStateOf(false) }
    if (options || branch.isNotEmpty() || shallow) {
        OutlinedTextField(
            value = branch,
            onValueChange = onBranch,
            label = { Text(stringResource(R.string.branch_optional)) },
            singleLine = true,
            textStyle = ltr,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onShallow(!shallow) }) {
            Checkbox(checked = shallow, onCheckedChange = onShallow)
            Text(stringResource(R.string.shallow_clone), style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onClone, enabled = url.isNotBlank(), modifier = Modifier.testTag("cloneLink")) { Text(stringResource(R.string.clone)) }
        if (!options && branch.isEmpty() && !shallow) TextButton(onClick = { options = true }) { Text(stringResource(R.string.clone_options)) }
    }
}

/** مستودع من الحساب: اسمه، وهل هو خاص، ووصفه. اللمس يستنسخه، أو يفتحه إن كان مضافاً. */
@Composable
private fun AccountRepoRow(repo: RepoInfo, isAdded: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                if (repo.private) Icons.Outlined.Lock else Icons.Outlined.Book,
                stringResource(if (repo.private) R.string.repo_private else R.string.repo_public),
            )
        },
        // علامتا اتجاه حول الاسم: نقطة أو شرطة في أوله لا تنتقل إلى آخره في واجهة عربية
        headlineContent = { Text("‎${repo.fullName}‎", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = repo.description?.let { text -> { Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        trailingContent = if (isAdded) ({ Text(stringResource(R.string.repo_added)) }) else null,
    )
}
