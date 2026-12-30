@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.ehabshweiki.repolens.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.AppViewModel
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.AppState
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.Tab
import io.github.ehabshweiki.repolens.web.WebViewPool

/** ما تحتاجه كل شاشة من الحالة والإجراءات المشتركة. */
class ScreenEnv(
    val vm: AppViewModel,
    val state: AppState,
    val tab: Tab,
    val pool: WebViewPool,
    val showTabs: () -> Unit,
) {
    val tabCount get() = state.workspace.tabs.size
}

@Composable
fun MainScreen(vm: AppViewModel, pool: WebViewPool) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showTabs by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            val r = snackbar.showSnackbar(
                MessageVisuals(m.text, m.actionLabel, withDismissAction = m.action == null, duration = if (m.action != null) SnackbarDuration.Long else SnackbarDuration.Short, tap = m.tap && m.action != null),
            )
            if (r == SnackbarResult.ActionPerformed) m.action?.invoke()
        }
    }
    val tabIds = state.workspace.tabs.map { it.id }
    LaunchedEffect(tabIds) { pool.retainOnly(tabIds.toSet()) }

    val tab = state.workspace.activeTab ?: return
    BackHandler(enabled = tab.canGoBack) { vm.back() }

    val env = ScreenEnv(vm, state, tab, pool) { showTabs = true }
    val openSettings = remember(vm) { { vm.openSettings() } }
    CompositionLocalProvider(LocalForward provides Forward(tab.canGoForward) { vm.forward() }, LocalOpenSettings provides openSettings) {
    Box(Modifier.fillMaxSize()) {
        when (val loc = tab.location) {
            Location.Home -> HomeScreen(env)
            Location.Settings -> SettingsScreen(env)
            Location.AddRepo -> AddRepoScreen(env)
            Location.Comments -> CommentsScreen(env)
            is Location.Folder -> HomeScreen(env, loc.folderId)
            is Location.Dir -> DirScreen(env, loc)
            // ملف فُتح من خارج التطبيق، أو مقارنة بين نسختين منه (P4.51)
            is Location.File -> if (OpenedFiles.isOpened(loc.repoId)) OpenedScreen(env, loc) else ViewerScreen(env, loc)
            is Location.Diff -> if (OpenedFiles.isOpened(loc.repoId)) OpenedScreen(env, loc) else ViewerScreen(env, loc)
            is Location.History -> HistoryScreen(env, loc)
            is Location.Log -> LogScreen(env, loc)
            is Location.Changes -> ChangesScreen(env, loc)
            is Location.Issues -> IssuesScreen(env, loc)
            is Location.Issue -> IssueScreen(env, loc)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) { data ->
            // يُزاح الشريط جانباً (يميناً أو يساراً) ليختفي
            key(data) {
                val swipe = rememberSwipeToDismissBoxState()
                LaunchedEffect(swipe.currentValue) { if (swipe.currentValue != SwipeToDismissBoxValue.Settled) data.dismiss() }
                // رسالة يُلمس عليها: كأن زرها ضُغط (فتح صفحة حُفظت)
                val tap = (data.visuals as? MessageVisuals)?.tap == true
                SwipeToDismissBox(swipe, backgroundContent = {}) {
                    Snackbar(data, if (tap) Modifier.clickable { data.performAction() } else Modifier)
                }
            }
        }
    }
    }

    // مستودع يحتاج حساباً (خاص، أو تعليقات بلا حساب GitHub): يُختار له من الحسابات التي على خادمه
    val chooseFor by vm.chooseAccountFor.collectAsStateWithLifecycle()
    RepoAccountRequest(vm, chooseFor, state.repos, state.accounts)

    // إرسال ملفات محلية إلى المستودع على GitHub، من أي شاشة طُلب (P4.55)
    val uploadAsk by vm.uploadAsk.collectAsStateWithLifecycle()
    uploadAsk?.let { UploadDialog(vm, it) }

    if (showTabs) {
        TabSwitcher(
            state = state,
            onSelect = { vm.selectTab(it); showTabs = false },
            onClose = { vm.closeTab(it) },
            onNew = { vm.newTab(); showTabs = false },
            onDismiss = { showTabs = false },
        )
    }
}

/** عنوان مختصر يصف موضعاً (للتبويبات). */
@Composable
fun locationTitle(state: AppState, loc: Location): Pair<String, String?> {
    val repo = state.repo(loc.repoId)
    return when (loc) {
        Location.Home -> stringResource(R.string.repositories) to null
        Location.Settings -> stringResource(R.string.settings) to null
        Location.AddRepo -> stringResource(R.string.add_repo) to null
        Location.Comments -> stringResource(R.string.comments) to null
        is Location.Folder -> (state.folders.firstOrNull { it.id == loc.folderId }?.name ?: stringResource(R.string.repositories)) to null
        is Location.Dir -> (if (loc.path.isEmpty()) repo?.name.orEmpty() else baseName(loc.path)) to repo?.name
        is Location.File -> baseName(loc.path) to (repo?.name ?: if (OpenedFiles.isOpened(loc.repoId)) stringResource(R.string.opened_subtitle) else null)
        is Location.Diff -> (if (loc.files) "${baseName(loc.path)} ⇄ ${baseName(loc.basePath ?: loc.path)}" else "± ${baseName(loc.path)}") to repo?.name
        is Location.History -> "${stringResource(R.string.history)}: ${baseName(loc.path).ifEmpty { repo?.name.orEmpty() }}" to repo?.name
        is Location.Log -> stringResource(R.string.commits) to repo?.name
        is Location.Changes -> (loc.title ?: stringResource(R.string.view_changes)) to repo?.name
        is Location.Issues -> stringResource(if (loc.pulls) R.string.gh_pulls else R.string.gh_issues) to repo?.name
        is Location.Issue -> "#${loc.number}" to repo?.name
    }
}

@Composable
private fun TabSwitcher(
    state: AppState,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tabs), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onNew) {
                Icon(Icons.Filled.Add, null)
                Text(stringResource(R.string.new_tab))
            }
        }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(state.workspace.tabs, key = { it.id }) { t ->
                val (title, subtitle) = locationTitle(state, t.location)
                val active = t.id == state.workspace.activeTab?.id
                ListItem(
                    headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = subtitle?.let { { Text(it, maxLines = 1) } },
                    trailingContent = {
                        IconButton(onClick = { onClose(t.id) }) { Icon(Icons.Filled.Close, stringResource(R.string.close_tab)) }
                    },
                    colors = if (active) ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else ListItemDefaults.colors(),
                    modifier = Modifier.clickable { onSelect(t.id) },
                )
            }
        }
    }
}

/** هيئة رسالة أسفل الشاشة، ومعها هل يفعل اللمس عليها ما يفعله زرها. */
private class MessageVisuals(
    override val message: String,
    override val actionLabel: String?,
    override val withDismissAction: Boolean,
    override val duration: SnackbarDuration,
    val tap: Boolean,
) : SnackbarVisuals
