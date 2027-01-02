package io.github.ehabshweiki.repolens.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ehabshweiki.repolens.R
import io.github.ehabshweiki.repolens.core.FileCompare
import io.github.ehabshweiki.repolens.core.FileKinds
import io.github.ehabshweiki.repolens.core.LocalFiles
import io.github.ehabshweiki.repolens.core.LocalVersion
import io.github.ehabshweiki.repolens.core.Location
import io.github.ehabshweiki.repolens.core.OpenedFiles
import io.github.ehabshweiki.repolens.core.CompareSide
import io.github.ehabshweiki.repolens.web.ViewerRequests
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ملف فُتح من خارج التطبيق (P4.51)، أو مقارنة بين نسختين منه: العارض نفسه بلا مستودع وراءه، فلا سجلّ git
 * ولا تعليق ولا ملاحظات. نسخه تُقارن كنسخ الملف المحلي (P4.50)، و«حفظ في مستودع…» ينسخه إلى الملفات المحلية
 * لمجلد في مستودع.
 */
@Composable
fun OpenedScreen(env: ScreenEnv, loc: Location) {
    val vm = env.vm
    val context = LocalContext.current
    val path = when (loc) {
        is Location.File -> loc.path
        is Location.Diff -> loc.path
        else -> return
    }
    val webView = remember(env.tab.id) { env.pool.get(env.tab.id) }
    val ui = webView.ui
    val labels = remember { ViewerRequests.labels(context) }
    val dark = LocalDarkTheme.current
    val accent = LocalViewerAccent.current
    val localChanges by vm.localChanges.collectAsStateWithLifecycle()
    val direction = ViewerRequests.direction(env.state, OpenedFiles.REPO, path)
    LaunchedEffect(loc, env.state.settings, direction, dark, accent, localChanges) {
        val spec = withContext(Dispatchers.IO) {
            ViewerRequests.opened(env.state, loc, env.tab.current.scrollY, labels, dark, vm.repos.local(OpenedFiles.REPO), accent)
        }
        if (spec == null) {
            ui.loading = false
            ui.error = context.getString(R.string.label_missing)
            return@LaunchedEffect
        }
        webView.show(spec.key, spec.json)
    }

    val file = loc as? Location.File
    val shownVersion = LocalFiles.versionOf(file?.rev)
    var versionsOpen by remember(loc) { mutableStateOf(false) }
    var saveOpen by remember(loc) { mutableStateOf(false) }
    var deleteOpen by remember(loc) { mutableStateOf(false) }
    val versions by produceState(emptyList<LocalVersion>() to 0L, loc, localChanges) {
        value = withContext(Dispatchers.IO) {
            vm.localVersions(OpenedFiles.REPO, path) to (vm.repos.local(OpenedFiles.REPO)?.stamp(path, null) ?: 0L)
        }
    }
    val pickVersion = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.addLocalVersion(OpenedFiles.REPO, path, it) }
    }
    fun label(rev: String?): String =
        LocalFiles.versionOf(rev)?.let { context.getString(R.string.local_version_n, it) } ?: context.getString(R.string.opened_current)
    val subtitle = when (loc) {
        is Location.Diff -> context.getString(R.string.opened_compare, label(loc.rev), label(loc.baseRev))
        else -> joinParts(context.getString(R.string.opened_subtitle), shownVersion?.let { context.getString(R.string.local_version_n, it) })
    }

    ScreenScaffold(
        title = baseName(path),
        subtitle = subtitle,
        canGoBack = env.tab.canGoBack,
        onBack = { vm.back() },
        tabCount = env.tabCount,
        onShowTabs = env.showTabs,
        busy = ui.loading,
        actions = {
            // ما لا يتسع في هاتف ضيّق ينتقل إلى ⋮ (P4.54)
            val items = buildList {
                if (loc is Location.Diff) {
                    add(BarAction(Icons.Filled.KeyboardArrowUp, stringResource(R.string.prev_change)) { webView.gotoChange(-1) })
                    add(BarAction(Icons.Filled.KeyboardArrowDown, stringResource(R.string.next_change)) { webView.gotoChange(1) })
                    add(BarAction(Icons.Filled.SwapHoriz, stringResource(R.string.swap_sides)) { FileCompare.swap(loc, "")?.let(vm::replace) })
                } else if (file != null) {
                    if (FileKinds.isMarkdown(path)) {
                        add(
                            BarAction(
                                if (file.asSource) Icons.AutoMirrored.Outlined.Article else Icons.Outlined.Code,
                                stringResource(if (file.asSource) R.string.view_rendered else R.string.view_source),
                            ) { vm.replace(file.copy(asSource = !file.asSource)) },
                        )
                    }
                    add(BarAction(Icons.Filled.History, stringResource(R.string.local_versions)) { versionsOpen = true })
                }
                add(BarAction(Icons.Outlined.Save, stringResource(R.string.opened_save)) { saveOpen = true })
                if (file != null && shownVersion == null) {
                    add(BarAction(Icons.Outlined.Delete, stringResource(R.string.opened_delete), divider = true) { deleteOpen = true })
                }
            }
            BarActions(items)
        },
    ) {
        if (loc is Location.Diff) DiffInfoBar(ui.stats, ui.loading)
        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        key(env.tab.id) {
            AndroidView(factory = { webView.apply { detach() } }, modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }

    if (versionsOpen) {
        LocalVersionsDialog(
            name = baseName(path),
            versions = versions.first,
            currentAt = versions.second,
            shown = shownVersion,
            onDismiss = { versionsOpen = false },
            onOpen = { n -> versionsOpen = false; vm.navigate(Location.File(OpenedFiles.REPO, path, n?.let(LocalFiles::versionRev), local = true)) },
            onCompare = { newer, older ->
                versionsOpen = false
                FileCompare.diff(
                    CompareSide(OpenedFiles.REPO, path, newer?.let(LocalFiles::versionRev), local = true),
                    CompareSide(OpenedFiles.REPO, path, LocalFiles.versionRev(older), local = true),
                    "",
                )?.let(vm::navigate)
            },
            onAdd = { versionsOpen = false; pickVersion.launch(arrayOf("*/*")) },
        )
    }
    if (saveOpen) {
        SaveToRepoDialog(env, baseName(path), onDismiss = { saveOpen = false }) { repoId, dir ->
            saveOpen = false
            vm.saveOpenedTo(path, repoId, dir)
        }
    }
    if (deleteOpen) {
        AlertDialog(
            onDismissRequest = { deleteOpen = false },
            title = { Text(stringResource(R.string.opened_delete)) },
            text = { Text(stringResource(R.string.opened_delete_confirm, baseName(path))) },
            confirmButton = {
                TextButton(onClick = { deleteOpen = false; vm.deleteLocalFile(OpenedFiles.REPO, path) }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteOpen = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * «حفظ في مستودع…»: يُختار المستودع (آخرها فتحاً أولاً) ثم مجلد فيه من مجلدات git ومجلدات ملفاته المحلية،
 * وتصفيتها باسم.
 */
@Composable
private fun SaveToRepoDialog(env: ScreenEnv, name: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val repos = remember(env.state.repos) { env.state.repos.sortedByDescending { it.lastOpenedAt ?: it.addedAt } }
    var repoId by remember { mutableStateOf(repos.firstOrNull()?.id) }
    var dir by remember(repoId) { mutableStateOf("") }
    var filter by remember(repoId) { mutableStateOf("") }
    val folders by produceState(emptyList<String>(), repoId) {
        value = repoId?.let { id -> withContext(Dispatchers.IO) { env.vm.repoFolders(id) } }.orEmpty()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.opened_save_title, name)) },
        text = {
            Column {
                Text(stringResource(R.string.opened_save_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (repos.isEmpty()) {
                    Text(stringResource(R.string.opened_no_repos), modifier = Modifier.padding(top = 12.dp))
                    return@Column
                }
                Text(stringResource(R.string.opened_repo), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                Column(Modifier.heightIn(max = 150.dp).verticalScroll(rememberScrollState())) {
                    repos.forEach { r ->
                        Row(Modifier.fillMaxWidth().clickable { repoId = r.id }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = repoId == r.id, onClick = { repoId = r.id })
                            Text(r.name, maxLines = 1)
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text(stringResource(R.string.opened_folder), style = MaterialTheme.typography.labelLarge)
                if (folders.size > 8) {
                    OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.opened_filter)) }, singleLine = true)
                }
                val shown = folders.filter { filter.isBlank() || it.contains(filter.trim(), ignoreCase = true) }
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(shown) { f ->
                        Row(Modifier.fillMaxWidth().clickable { dir = f }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = dir == f, onClick = { dir = f })
                            Text(if (f.isEmpty()) stringResource(R.string.opened_root) else f, maxLines = 2)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { repoId?.let { onSave(it, dir) } }, enabled = repoId != null) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** الملفات المفتوحة من خارج التطبيق (P4.51)، الأحدث أولاً: لمسة تفتح الملف. */
@Composable
internal fun OpenedFilesDialog(files: List<io.github.ehabshweiki.repolens.core.OpenedFile>, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.opened_files)) },
        text = {
            Column {
                Text(stringResource(R.string.opened_files_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                    items(files, key = { it.name }) { f ->
                        Column(Modifier.fillMaxWidth().clickable { onOpen(f.name) }.padding(vertical = 8.dp)) {
                            Text(f.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                            Text(
                                joinParts(
                                    relativeTime(f.at),
                                    android.text.format.Formatter.formatShortFileSize(context, f.size),
                                    f.versions.takeIf { it > 0 }?.let { context.getString(R.string.local_version_n, it + 1) },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
