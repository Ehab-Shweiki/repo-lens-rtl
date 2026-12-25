package io.github.ehabshweiki.repolens.desktop

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ehabshweiki.repolens.core.ReadingChannel

/**
 * وقت القراءة إلى TaskLens في تبويب «عام» من الإعدادات (P4.54): حقل واحد لمستودع البيانات، فارغه يطفئ
 * التبليغ. يُحفظ بزر، فلا يُكتب في مستودع باسم لم يكتمل.
 */
@Composable
fun ReadingSettings(model: DesktopModel) {
    val reading = model.reading
    val saved = model.state.settings.readingRepo
    var text by remember(saved) { mutableStateOf(saved) }
    val valid = text.isBlank() || ReadingChannel.repoOf(text) != null
    // النصوص تُحسب قبل العناصر، لا داخل وسائطها
    val about = tr(
        "يُكتب وقت قراءة كل مستودع في ملف هذا الحاسوب (${reading.file}) في مستودع بيانات TaskLens الخاص، فيُحسب في مهمة المستودع هناك. يلزم حساب GitHub برمز دخول يكتب في ذلك المستودع. فارغ: لا يُكتب شيء.",
        "The time spent reading each repository is written to this computer's file (${reading.file}) in the private TaskLens data repository, and counted there on the repository's task. It needs a GitHub account with a token that can write to that repository. Empty: nothing is written.",
    )
    val problem = reading.problem
    val sent = reading.sentAt?.let { tr("آخر كتابة: ${DesktopGitHub.time(it)}", "Last written: ${DesktopGitHub.time(it)}") }
    val wrong = tr("يُكتب الاسم هكذا: owner/name (مستودع على GitHub).", "Write the name as owner/name (a repository on GitHub).")
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    SectionTitle(tr("وقت القراءة إلى TaskLens", "Reading time to TaskLens"))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(tr("مستودع البيانات (owner/name)", "Data repository (owner/name)")) },
            singleLine = true,
            isError = !valid,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = { model.updateSettings { it.copy(readingRepo = text.trim()) } },
            enabled = valid && text.trim() != saved,
        ) { Text(tr("حفظ", "Save")) }
    }
    if (!valid) Text(wrong, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    if (problem != null && saved.isNotBlank()) Text(problem, Modifier.fillMaxWidth().padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    if (sent != null && problem == null && saved.isNotBlank()) Text(sent, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall)
    Text(about, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
