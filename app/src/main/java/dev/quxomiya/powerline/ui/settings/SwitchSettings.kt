package dev.quxomiya.powerline.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.quxomiya.powerline.data.SearchSettingsRepository
import dev.quxomiya.powerline.search.BuiltIn
import dev.quxomiya.powerline.ui.theme.PowerlineIcons

// Functions section: one row per built-in, with its state; a row opens the function's details
@Composable
fun FunctionList(selected: BuiltIn?, onOpen: (BuiltIn) -> Unit) {
    val context = LocalContext.current
    val repository = remember { SearchSettingsRepository.get(context) }
    val disabled by repository.disabledBuiltIns.collectAsState()

    BuiltIn.entries.forEach { builtIn ->
        val isSelected = builtIn == selected
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .clickable(role = Role.Button) { onOpen(builtIn) }
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(builtIn.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                if (builtIn in disabled) "Off" else "On",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                PowerlineIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// A function's details: its on/off switch, what it does, and its own settings while it is on
@Composable
fun FunctionDetails(builtIn: BuiltIn) {
    val context = LocalContext.current
    val repository = remember { SearchSettingsRepository.get(context) }
    val disabled by repository.disabledBuiltIns.collectAsState()
    val enabled = builtIn !in disabled

    Column {
        SwitchRow(title = "Use ${builtIn.title}", checked = enabled, onCheckedChange = { repository.setEnabled(builtIn, it) })
        Hint(builtIn.description())
    }
    if (!enabled) return
    when (builtIn) {
        BuiltIn.APPS -> {
            val showPackageName by repository.showPackageName.collectAsState()
            SwitchRow(
                title = "Show package name",
                checked = showPackageName,
                onCheckedChange = repository::setShowPackageName
            )
        }
        BuiltIn.BOOKMARKS -> BookmarksSettings()
        BuiltIn.WEB -> WebSearchSettings()
        BuiltIn.SHARE -> ShareSettings()
        BuiltIn.CALCULATOR, BuiltIn.SYSTEM, BuiltIn.HOME, BuiltIn.CHIPS -> Unit
    }
}

private fun BuiltIn.description(): String = when (this) {
    BuiltIn.APPS -> "Finds apps by name, package name and common English names (\"phone\" finds 電話)."
    BuiltIn.BOOKMARKS -> "Puts an app, a link or an intent first when you type exactly its alias (\"ak\" for " +
        "Arknights). Unlike engine and share aliases, no space is needed."
    BuiltIn.CALCULATOR -> "Works out arithmetic such as 12*3 or 200*10%. Enter copies the result."
    BuiltIn.SYSTEM -> "Finds Android settings pages, toggles and media keys by name (\"wifi\", \"battery\"). " +
        "\"set\", \"toggle\" and \"media\" followed by a space list only those; \"info\" and an app name opens its " +
        "App info. These four aliases are reserved."
    BuiltIn.WEB -> "Searches the web with the default engine, or with another one when you type its alias " +
        "first (\"yt lofi\"). URLs open directly."
    BuiltIn.SHARE -> "Sends what you typed to the share sheet, or straight to an app when you type its alias first."
    BuiltIn.HOME -> "With an empty search field, shows your recent apps and all apps."
    BuiltIn.CHIPS -> "With an empty search field, shows a chip for each engine, share and system alias."
}

// Advanced section: display switches for power users
@Composable
fun AdvancedSettings() {
    val context = LocalContext.current
    val repository = remember { SearchSettingsRepository.get(context) }
    val forceAsciiInput by repository.forceAsciiInput.collectAsState()

    SwitchRow(
        title = "Open keyboard in ASCII input",
        checked = forceAsciiInput,
        onCheckedChange = repository::setForceAsciiInput
    )
}
