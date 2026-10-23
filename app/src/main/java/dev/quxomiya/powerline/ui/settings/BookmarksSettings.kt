package dev.quxomiya.powerline.ui.settings

import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.quxomiya.powerline.data.SearchSettingsRepository
import dev.quxomiya.powerline.data.SearchSettingsValidator
import dev.quxomiya.powerline.search.Bookmark
import dev.quxomiya.powerline.search.SearchAction
import dev.quxomiya.powerline.search.intentIcon
import dev.quxomiya.powerline.search.linkIcon
import dev.quxomiya.powerline.ui.components.AppIcon
import dev.quxomiya.powerline.ui.theme.PowerlineIcons
import dev.quxomiya.powerline.utils.ActionExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

// Bookmarks section: apps, links and intents reached by typing exactly their alias
@Composable
fun BookmarksSettings() {
    val context = LocalContext.current
    val repository = remember { SearchSettingsRepository.get(context) }
    val bookmarks by repository.bookmarks.collectAsState()

    var editing by remember { mutableStateOf<Editing>(Editing.None) }

    bookmarks.forEachIndexed { index, bookmark ->
        BookmarkRow(bookmark = bookmark, onClick = { editing = Editing.Existing(index) })
    }
    ButtonRow {
        AddButton("Add bookmark") { editing = Editing.New }
    }

    if (editing != Editing.None) {
        val index = (editing as? Editing.Existing)?.index
        val initial = index?.let { bookmarks.getOrNull(it) }
        BookmarkEditDialog(
            initial = initial,
            otherAliases = repository.aliasesInUse() - initial?.alias,
            onSave = { bookmark ->
                repository.setBookmarks(if (index == null) bookmarks + bookmark else bookmarks.replaced(index, bookmark))
                editing = Editing.None
            },
            onDelete = index?.let {
                {
                    repository.setBookmarks(bookmarks.filterIndexed { i, _ -> i != index })
                    editing = Editing.None
                }
            },
            onDismiss = { editing = Editing.None }
        )
    }
}

private fun Bookmark.toStartIntent(): SearchAction.StartIntent? =
    action?.let { SearchAction.StartIntent(it, data, mimeType, packageName, className) }

@Composable
private fun BookmarkRow(bookmark: Bookmark, onClick: () -> Unit) {
    val context = LocalContext.current
    // For an app: its current label, or null once it is uninstalled
    val appLabel = remember(bookmark) {
        val packageName = bookmark.packageName?.takeIf { bookmark.isApp } ?: return@remember null
        try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            null
        }
    }
    val icon by produceState<Drawable?>(null, bookmark) {
        value = withContext(Dispatchers.IO) {
            val url = bookmark.url
            val start = bookmark.toStartIntent()
            when {
                url != null -> context.linkIcon(url)
                start != null -> context.intentIcon(ActionExecutor.intentOf(start))
                else -> try {
                    context.packageManager.getActivityIcon(ComponentName(bookmark.packageName!!, bookmark.className!!))
                } catch (e: Exception) {
                    null
                }
            }
        }
    }
    EntryRow(
        icon = icon,
        fallbackIcon = if (bookmark.isUrl) PowerlineIcons.Public else PowerlineIcons.Apps,
        title = "${appLabel ?: bookmark.name}  ·  ${bookmark.alias}",
        subtitle = bookmark.url ?: bookmark.action ?: if (appLabel != null) "App" else "Not installed",
        subtitleIsError = bookmark.isApp && appLabel == null,
        onClickLabel = "Edit ${bookmark.name}",
        onClick = onClick
    )
}


private enum class BookmarkKind(val label: String) { APP("App"), LINK("Link"), INTENT("Intent") }

// A launchable app to pick in the dialog
private data class LaunchableApp(
    val packageName: String,
    val className: String,
    val label: String,
    val icon: Drawable
)

@Composable
private fun BookmarkEditDialog(
    initial: Bookmark?,
    otherAliases: List<String?>,
    onSave: (Bookmark) -> Unit,
    // null for a new bookmark
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var kind by remember {
        mutableStateOf(
            when {
                initial == null || initial.isApp -> BookmarkKind.APP
                initial.isUrl -> BookmarkKind.LINK
                else -> BookmarkKind.INTENT
            }
        )
    }
    var alias by remember { mutableStateOf(initial?.alias.orEmpty()) }
    var name by remember { mutableStateOf(initial?.takeIf { !it.isApp }?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url ?: "https://") }
    var selected by remember {
        mutableStateOf(initial?.takeIf { it.isApp }?.let { it.packageName!! to it.className!! })
    }
    // Intent fields; the target ones are shared with nothing else, so an app bookmark's component
    // does not leak into them
    var action by remember { mutableStateOf(initial?.action.orEmpty()) }
    var data by remember { mutableStateOf(initial?.data.orEmpty()) }
    var intentPackage by remember { mutableStateOf(initial?.takeIf { it.isIntent }?.packageName.orEmpty()) }
    var intentClass by remember { mutableStateOf(initial?.takeIf { it.isIntent }?.className.orEmpty()) }
    var mimeType by remember { mutableStateOf(initial?.mimeType.orEmpty()) }
    var apps by remember { mutableStateOf<List<LaunchableApp>?>(null) }
    var showErrors by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { info ->
                    LaunchableApp(
                        packageName = info.activityInfo.packageName,
                        className = info.activityInfo.name,
                        label = info.loadLabel(pm).toString(),
                        icon = info.loadIcon(pm)
                    )
                }
                .sortedBy { it.label.lowercase() }
        }
    }

    fun startIntent() = SearchAction.StartIntent(
        action = action.trim(),
        data = data.trim().ifEmpty { null },
        mimeType = mimeType.trim().ifEmpty { null },
        packageName = intentPackage.trim().ifEmpty { null },
        className = intentClass.trim().ifEmpty { null }
    )

    val aliasError = SearchSettingsValidator.alias(alias, otherAliases, required = true)
    val nameError = if (kind != BookmarkKind.APP) SearchSettingsValidator.name(name) else null
    val urlError = if (kind == BookmarkKind.LINK) SearchSettingsValidator.link(url) else null
    val actionError = if (kind == BookmarkKind.INTENT) SearchSettingsValidator.intentAction(action) else null
    val dataError = if (kind == BookmarkKind.INTENT && data.isNotBlank()) SearchSettingsValidator.link(data) else null
    val targetError = if (kind == BookmarkKind.INTENT) SearchSettingsValidator.intentTarget(intentPackage, intentClass) else null
    val appError = if (kind == BookmarkKind.APP && selected == null) "Choose an app" else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add bookmark" else "Edit bookmark") },
        text = {
            Column(
                // The intent fields can outgrow a small window
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row {
                    BookmarkKind.entries.forEach { option ->
                        KindOption(option.label, selected = kind == option, onSelect = { kind = option })
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                }
                DialogField("Alias", alias, { alias = it }, aliasError.takeIf { showErrors }, verbatim = true)
                when (kind) {
                    BookmarkKind.APP -> {
                        Text(
                            "App",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showErrors && appError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val list = apps
                        if (list == null) {
                            Hint("Loading…")
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                                items(list, key = { "${it.packageName}/${it.className}" }) { app ->
                                    AppOption(app, isSelected = selected == (app.packageName to app.className)) {
                                        selected = app.packageName to app.className
                                    }
                                }
                            }
                        }
                    }
                    BookmarkKind.LINK -> {
                        DialogField("Name", name, { name = it }, nameError.takeIf { showErrors })
                        DialogField("Link", url, { url = it }, urlError.takeIf { showErrors }, verbatim = true)
                        Hint("Any scheme: https://…, spotify:…, mailto:…")
                    }
                    BookmarkKind.INTENT -> {
                        DialogField("Name", name, { name = it }, nameError.takeIf { showErrors })
                        DialogField("Action", action, { action = it }, actionError.takeIf { showErrors }, verbatim = true)
                        DialogField("Data (optional)", data, { data = it }, dataError.takeIf { showErrors }, verbatim = true)
                        DialogField("Package (optional)", intentPackage, { intentPackage = it }, targetError.takeIf { showErrors }, verbatim = true)
                        DialogField("Class (optional)", intentClass, { intentClass = it }, null, verbatim = true)
                        DialogField("Type (optional)", mimeType, { mimeType = it }, null, verbatim = true)
                        TextButton(
                            onClick = { ActionExecutor.startIntent(context, startIntent()) },
                            enabled = actionError == null && dataError == null && targetError == null
                        ) { Text("Test") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                showErrors = true
                val errors = listOf(aliasError, nameError, urlError, actionError, dataError, targetError, appError)
                if (errors.any { it != null }) return@TextButton
                val id = initial?.id ?: UUID.randomUUID().toString()
                val bookmark = when (kind) {
                    BookmarkKind.LINK -> Bookmark(id = id, alias = alias.trim(), name = name.trim(), url = url.trim())
                    BookmarkKind.INTENT -> {
                        val start = startIntent()
                        Bookmark(
                            id = id,
                            alias = alias.trim(),
                            name = name.trim(),
                            packageName = start.packageName,
                            className = start.className,
                            action = start.action,
                            data = start.data,
                            mimeType = start.mimeType
                        )
                    }
                    BookmarkKind.APP -> {
                        val (packageName, className) = selected ?: return@TextButton
                        val label = apps?.find { it.packageName == packageName && it.className == className }?.label
                        Bookmark(
                            id = id,
                            alias = alias.trim(),
                            name = label ?: initial?.name.orEmpty(),
                            packageName = packageName,
                            className = className
                        )
                    }
                }
                onSave(bookmark)
            }) { Text("Save") }
        },
        dismissButton = { DismissButtons(onDelete, onDismiss) }
    )
}

@Composable
private fun KindOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AppOption(app: LaunchableApp, isSelected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        AppIcon(drawable = app.icon, size = 32.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(app.label, style = MaterialTheme.typography.bodyMedium)
    }
}
