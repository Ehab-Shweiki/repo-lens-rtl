@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.ehabshweiki.repolens.ui

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.GitHubItem
import io.github.ehabshweiki.repolens.core.GitHubLinks
import io.github.ehabshweiki.repolens.core.ItemDocs
import io.github.ehabshweiki.repolens.core.ItemState
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.web.ViewerRequests
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Issues المستودع أو Pull Requests على GitHub: المفتوحة أو المغلقة، والبحث فيها، وصفحة كل منها في التطبيق.
 * المستودع العام يُقرأ بلا تسجيل دخول (بحدّ GitHub الأدنى من الطلبات)؛ والخاص بحساب المستخدم.
 */
@Composable
fun IssuesScreen(env: ScreenEnv, loc: Location.Issues) {
    val vm = env.vm
    val repo = env.state.repo(loc.repoId) ?: return
    val remote = repo.remote ?: return
    val lists by vm.itemLists.collectAsStateWithLifecycle()
    val view = lists[loc]
    LaunchedEffect(loc) { vm.loadItems(loc) }
    var query by rememberSaveable(loc) { mutableStateOf(loc.query) }
    var menu by remember { mutableStateOf(false) }
    val web = GitHubLinks.list(vm.gitHubWeb, remote, loc.pulls, loc.closed, loc.query)
    // تبديل النوع أو الحالة أو البحث يحلّ محل القائمة نفسها، فلا يمتلئ الرجوع بخطوات التصفية
    fun show(next: Location.Issues) { if (next != loc) vm.replace(next) }

    ScreenScaffold(
        title = stringResource(if (loc.pulls) R.string.gh_pulls else R.string.gh_issues),
        subtitle = joinParts(repo.name, loc.query.takeIf { it.isNotBlank() }),
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = view == null || view.loading,
        details = listOf(stringResource(R.string.detail_repo) to "${remote.owner}/${remote.name}", stringResource(R.string.gh_web_link) to web),
        actions = {
            IconButton(onClick = { vm.loadItems(loc, force = true) }) { Icon(Icons.Filled.Refresh, stringResource(R.string.gh_refresh)) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.open_on_github)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                        onClick = { menu = false; vm.openUrl(web) },
                    )
                    DropdownMenuItem(text = { Text(stringResource(R.string.copy_link)) }, onClick = { menu = false; vm.copyToClipboard(web) })
                    SettingsMenuItem { menu = false }
                }
            }
        },
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(selected = !loc.pulls, onClick = { show(loc.copy(pulls = false)) }, label = { Text(stringResource(R.string.gh_issues)) })
            FilterChip(selected = loc.pulls, onClick = { show(loc.copy(pulls = true)) }, label = { Text(stringResource(R.string.gh_pulls)) })
            VerticalDivider(Modifier.heightIn(max = 24.dp))
            FilterChip(selected = !loc.closed, onClick = { show(loc.copy(closed = false)) }, label = { Text(stringResource(R.string.gh_state_open)) })
            FilterChip(selected = loc.closed, onClick = { show(loc.copy(closed = true)) }, label = { Text(stringResource(R.string.gh_state_closed)) })
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(if (loc.pulls) R.string.gh_search_pulls else R.string.gh_search_issues)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = ""; show(loc.copy(query = "")) }) { Icon(Icons.Filled.Close, stringResource(R.string.close)) }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { show(loc.copy(query = query.trim())) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        )
        val items = view?.items.orEmpty()
        when {
            view?.error != null && items.isEmpty() -> ItemsMessage(view.error, onRetry = { vm.loadItems(loc, force = true) })
            view != null && !view.loading && items.isEmpty() -> ItemsMessage(
                stringResource(
                    when {
                        loc.query.isNotBlank() -> R.string.gh_none_found
                        loc.pulls -> if (loc.closed) R.string.gh_no_closed_pulls else R.string.gh_no_open_pulls
                        else -> if (loc.closed) R.string.gh_no_closed_issues else R.string.gh_no_open_issues
                    },
                ),
            )
            else -> LazyColumn(Modifier.fillMaxSize(), state = rememberEntryList(env)) {
                items(items, key = { it.number }) { item ->
                    ItemRow(item) { vm.navigate(Location.Issue(repo.id, item.number)) }
                    HorizontalDivider()
                }
                if (view?.error != null) item { ItemsMessage(view.error, onRetry = { vm.loadItems(loc, more = true) }) }
                else if (view?.more == true) item {
                    TextButton(onClick = { vm.loadItems(loc, more = true) }, enabled = !view.loading, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        Text(stringResource(R.string.gh_load_more))
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemsMessage(text: String, onRetry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onRetry != null) TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

/** لون حالة الـ Issue أو الـ Pull Request، كما يلوّنها GitHub. */
@Composable
private fun stateColor(item: GitHubItem): Color = when {
    item.state == ItemState.MERGED -> Color(0xFF8250DF)
    item.state == ItemState.CLOSED -> if (item.pull) Color(0xFFCF222E) else Color(0xFF8250DF)
    item.draft -> MaterialTheme.colorScheme.outline
    else -> Color(0xFF1A7F37)
}

@Composable
private fun stateWord(item: GitHubItem): String = stringResource(
    when {
        item.state == ItemState.MERGED -> R.string.gh_state_merged
        item.state == ItemState.CLOSED -> R.string.gh_state_closed
        item.draft -> R.string.gh_state_draft
        else -> R.string.gh_state_open
    },
)

@Composable
private fun StateBadge(item: GitHubItem) {
    Surface(color = stateColor(item), contentColor = Color.White, shape = RoundedCornerShape(12.dp)) {
        Text(stateWord(item), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun ItemRow(item: GitHubItem, onOpen: () -> Unit) {
    ListItem(
        overlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StateBadge(item)
                Text(joinParts("#${item.number}", "@${item.author}"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        headlineContent = { Text(item.title, maxLines = 3, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text(
                    joinParts(
                        stringResource(R.string.gh_updated, relativeTime(item.updatedAt)),
                        item.comments.takeIf { it > 0 }?.let { "💬 $it" },
                        if (item.pull) "${item.head} → ${item.base}" else null,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.labels.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.labels.forEach { l ->
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(l, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                            }
                        }
                    }
                }
            }
        },
        modifier = Modifier.clickable(onClick = onOpen),
    )
}

/**
 * صفحة Issue أو Pull Request: يكتبها التطبيق Markdown ([ItemDocs]) ويعرضها العارض نفسه، فتأخذ اتجاه النص
 * وألوانه وروابطه (رابط ملف في المستودع يفتحه في التطبيق، ورابط Issue آخر يفتح صفحته). للـ Pull Request
 * زر يفتح ملفاته المتغيرة مقارنةً في التطبيق، ولكلٍّ منهما ردّ يُكتب في محادثته.
 */
@Composable
fun IssueScreen(env: ScreenEnv, loc: Location.Issue) {
    val vm = env.vm
    val repo = env.state.repo(loc.repoId) ?: return
    val remote = repo.remote ?: return
    val context = LocalContext.current
    val all by vm.items.collectAsStateWithLifecycle()
    val view = all[vm.itemKey(repo.id, loc.number)]
    val item = view?.item
    LaunchedEffect(loc) { vm.loadItem(repo.id, loc.number) }
    val webView = remember(env.tab.id) { env.pool.get(env.tab.id) }
    val ui = webView.ui
    val labels = remember { ViewerRequests.labels(context) }
    val dark = LocalDarkTheme.current
    val accent = LocalViewerAccent.current
    val fetching = vm.operations.collectAsStateWithLifecycle().value.containsKey(repo.id)
    val web = GitHubLinks.item(vm.gitHubWeb, remote, loc.number, item?.pull == true)
    var menu by remember { mutableStateOf(false) }
    var replying by rememberSaveable(loc) { mutableStateOf(false) }
    val words = ItemDocs.Words(
        open = stringResource(R.string.gh_state_open),
        closed = stringResource(R.string.gh_state_closed),
        merged = stringResource(R.string.gh_state_merged),
        draft = stringResource(R.string.gh_state_draft),
        noDescription = stringResource(R.string.gh_no_description),
        approved = stringResource(R.string.gh_review_approved),
        changesRequested = stringResource(R.string.gh_review_changes),
        reviewed = stringResource(R.string.gh_review_commented),
        dismissed = stringResource(R.string.gh_review_dismissed),
        files = stringResource(R.string.gh_files_word),
        noComments = stringResource(R.string.gh_no_comments),
    )

    // الصفحة تُكتب من جديد كلما قُرئت (readAt) أو تغيّر ما يغيّر العرض
    LaunchedEffect(view?.readAt, env.state.settings, dark, accent) {
        val v = view ?: return@LaunchedEffect
        val it = v.item ?: return@LaunchedEffect
        val text = ItemDocs.markdown(it, v.entries, remote, words) { ms ->
            DateUtils.formatDateTime(context, ms, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
        }
        val spec = withContext(Dispatchers.IO) {
            val git = vm.repos.get(repo.id) ?: return@withContext null
            ViewerRequests.document(env.state, git, repo, "#${it.number}", text, v.readAt.toString(), env.tab.current.scrollY, labels, dark, accent)
        }
        if (spec == null) {
            ui.loading = false
            ui.error = context.getString(R.string.label_missing)
            return@LaunchedEffect
        }
        webView.show(spec.key, spec.json)
    }

    ScreenScaffold(
        title = item?.let { "#${it.number} ${it.title}" } ?: "#${loc.number}",
        subtitle = joinParts(repo.name, item?.let { stateWord(it) }),
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = view == null || view.loading || fetching || (item != null && ui.loading),
        details = listOfNotNull(
            stringResource(R.string.detail_repo) to "${remote.owner}/${remote.name}",
            item?.let { stringResource(R.string.gh_title) to it.title },
            stringResource(R.string.gh_web_link) to web,
        ),
        actions = {
            IconButton(onClick = { vm.loadItem(repo.id, loc.number, force = true) }) { Icon(Icons.Filled.Refresh, stringResource(R.string.gh_refresh)) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (item?.pull == true) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gh_files_changed_open)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, null) },
                            enabled = !fetching,
                            onClick = { menu = false; vm.openPullFiles(repo.id, item) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.gh_write_reply)) },
                        leadingIcon = { Icon(Icons.Outlined.AddComment, null) },
                        enabled = item != null,
                        onClick = { menu = false; replying = true },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.open_on_github)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
                        onClick = { menu = false; vm.openUrl(web) },
                    )
                    DropdownMenuItem(text = { Text(stringResource(R.string.copy_link)) }, onClick = { menu = false; vm.copyToClipboard(web) })
                    SettingsMenuItem { menu = false }
                }
            }
        },
        floatingActionButton = {
            if (item != null && !replying) {
                ExtendedFloatingActionButton(
                    onClick = { replying = true },
                    icon = { Icon(Icons.Outlined.AddComment, null) },
                    text = { Text(stringResource(R.string.reply)) },
                )
            }
        },
    ) {
        if (item?.pull == true) {
            // ملفات الـ Pull Request: تُجلب من GitHub ثم تُفتح مقارنةً بين نقطة تفرّعه وآخر commit فيه
            Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        joinParts("${item.head} → ${item.base}", item.fromFork.takeIf { it }?.let { stringResource(R.string.gh_from_fork) }),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    TextButton(onClick = { vm.openPullFiles(repo.id, item) }, enabled = !fetching) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, null)
                        Text("  " + (item.changedFiles?.let { stringResource(R.string.gh_files_changed_count, it) } ?: stringResource(R.string.gh_files_changed_open)))
                    }
                }
            }
        }
        when {
            item == null && view?.error != null -> ItemsMessage(view.error, onRetry = { vm.loadItem(repo.id, loc.number, force = true) })
            item == null -> Box(Modifier.fillMaxSize())
            else -> {
                (view.error ?: ui.error)?.let { e -> Text(e, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                key(env.tab.id) {
                    AndroidView(factory = { webView.apply { detach() } }, modifier = Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }

    if (replying && item != null) {
        ReplySheet(
            title = "#${item.number} ${item.title}",
            onDismiss = { replying = false },
            onSend = { body, done -> vm.replyToItem(repo.id, item.number, body) { ok -> done(ok); if (ok) replying = false } },
        )
    }
}

/** ردّ في محادثة Issue أو Pull Request: يُكتب نصاً (Markdown) ويُرسل بحساب المستخدم. */
@Composable
private fun ReplySheet(title: String, onDismiss: () -> Unit, onSend: (String, (Boolean) -> Unit) -> Unit) {
    var body by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = { if (!sending) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.gh_reply_to, title), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                minLines = 4,
                maxLines = 10,
                placeholder = { Text(stringResource(R.string.gh_reply_hint)) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, enabled = !sending) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = {
                        sending = true
                        onSend(body) { ok -> sending = false; if (ok) body = "" }
                    },
                    enabled = body.isNotBlank() && !sending,
                ) { Text(stringResource(R.string.send)) }
            }
        }
    }
}
