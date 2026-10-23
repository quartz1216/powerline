package dev.quxomiya.powerline.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dev.quxomiya.powerline.search.Bookmark
import dev.quxomiya.powerline.search.BuiltIn
import dev.quxomiya.powerline.search.SearchEngine
import dev.quxomiya.powerline.search.ShareTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// The search settings: the built-in feature switches, the search engines and share targets
// that become the overlay's alias chips, the bookmarks, and the advanced switches.
// Settings (MainActivity) and the overlay (accessibility service) share one process and one
// instance, so an edit reaches the open overlay right away.
class SearchSettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _engines = MutableStateFlow(readEngines())
    val engines: StateFlow<List<SearchEngine>> = _engines.asStateFlow()

    private val _shareTargets = MutableStateFlow(readShareTargets())
    val shareTargets: StateFlow<List<ShareTarget>> = _shareTargets.asStateFlow()

    private val _bookmarks = MutableStateFlow(readBookmarks())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _disabledBuiltIns = MutableStateFlow(readDisabledBuiltIns())
    val disabledBuiltIns: StateFlow<Set<BuiltIn>> = _disabledBuiltIns.asStateFlow()

    // Package name under each app result (on by default)
    private val _showPackageName = MutableStateFlow(readShowPackageName())
    val showPackageName: StateFlow<Boolean> = _showPackageName.asStateFlow()

    // Search field asks the IME for ASCII input (on by default)
    private val _forceAsciiInput = MutableStateFlow(readForceAsciiInput())
    val forceAsciiInput: StateFlow<Boolean> = _forceAsciiInput.asStateFlow()

    // The engines and share targets in effect: none while Web search / Share is switched off, so
    // their aliases read as plain text and their chips go. The overlay reads only these.
    private val _activeEngines = MutableStateFlow(emptyList<SearchEngine>())
    val activeEngines: StateFlow<List<SearchEngine>> = _activeEngines.asStateFlow()

    private val _activeShareTargets = MutableStateFlow(emptyList<ShareTarget>())
    val activeShareTargets: StateFlow<List<ShareTarget>> = _activeShareTargets.asStateFlow()

    // Held here: SharedPreferences keeps its listeners only weakly
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KEY_ENGINES -> _engines.value = readEngines()
            KEY_SHARE_TARGETS -> _shareTargets.value = readShareTargets()
            KEY_BOOKMARKS -> _bookmarks.value = readBookmarks()
            in BUILT_IN_KEYS -> _disabledBuiltIns.value = readDisabledBuiltIns()
            KEY_SHOW_PACKAGE_NAME -> _showPackageName.value = readShowPackageName()
            KEY_FORCE_ASCII_INPUT -> _forceAsciiInput.value = readForceAsciiInput()
        }
        refreshActive()
    }

    init {
        refreshActive()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun refreshActive() {
        _activeEngines.value = if (isEnabled(BuiltIn.WEB)) _engines.value else emptyList()
        _activeShareTargets.value = if (isEnabled(BuiltIn.SHARE)) _shareTargets.value else emptyList()
    }

    fun setEngines(engines: List<SearchEngine>) {
        _engines.value = engines
        refreshActive()
        prefs.edit { putString(KEY_ENGINES, StoredJson.ofEngines(engines)) }
    }

    // Back to PowerlineDefaults.SEARCH_ENGINES, including any built-in the user deleted
    fun resetEngines() {
        _engines.value = PowerlineDefaults.SEARCH_ENGINES
        refreshActive()
        prefs.edit { remove(KEY_ENGINES) }
    }

    fun isEnabled(builtIn: BuiltIn): Boolean = builtIn !in _disabledBuiltIns.value

    fun setEnabled(builtIn: BuiltIn, enabled: Boolean) {
        _disabledBuiltIns.value = if (enabled) _disabledBuiltIns.value - builtIn else _disabledBuiltIns.value + builtIn
        refreshActive()
        prefs.edit { putBoolean(builtIn.key, enabled) }
    }

    private fun readDisabledBuiltIns(): Set<BuiltIn> =
        BuiltIn.entries.filterTo(mutableSetOf()) { !prefs.getBoolean(it.key, true) }

    fun setShowPackageName(show: Boolean) {
        _showPackageName.value = show
        prefs.edit { putBoolean(KEY_SHOW_PACKAGE_NAME, show) }
    }

    private fun readShowPackageName(): Boolean = prefs.getBoolean(KEY_SHOW_PACKAGE_NAME, true)

    fun setForceAsciiInput(force: Boolean) {
        _forceAsciiInput.value = force
        prefs.edit { putBoolean(KEY_FORCE_ASCII_INPUT, force) }
    }

    private fun readForceAsciiInput(): Boolean = prefs.getBoolean(KEY_FORCE_ASCII_INPUT, true)

    fun setShareTargets(targets: List<ShareTarget>) {
        _shareTargets.value = targets
        refreshActive()
        prefs.edit { putString(KEY_SHARE_TARGETS, StoredJson.ofShareTargets(targets)) }
    }

    fun setBookmarks(bookmarks: List<Bookmark>) {
        _bookmarks.value = bookmarks
        prefs.edit { putString(KEY_BOOKMARKS, StoredJson.ofBookmarks(bookmarks)) }
    }

    // Every alias in use by an engine, a share target or a bookmark. An alias is unique across
    // all three, so "yt" and "yt lofi" never mean two different things.
    fun aliasesInUse(): List<String> =
        _engines.value.mapNotNull { it.alias } + _shareTargets.value.map { it.alias } + _bookmarks.value.map { it.alias }

    // Unset means the built-in engines; unreadable data falls back to them too
    private fun readEngines(): List<SearchEngine> {
        val json = prefs.getString(KEY_ENGINES, null) ?: return PowerlineDefaults.SEARCH_ENGINES
        return StoredJson.engines(json) ?: PowerlineDefaults.SEARCH_ENGINES
    }

    private fun readBookmarks(): List<Bookmark> {
        val json = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return StoredJson.bookmarks(json) ?: emptyList()
    }

    private fun readShareTargets(): List<ShareTarget> {
        val json = prefs.getString(KEY_SHARE_TARGETS, null) ?: return emptyList()
        return StoredJson.shareTargets(json) ?: emptyList()
    }

    companion object {
        // The only file Auto Backup includes (res/xml/backup_rules.xml)
        const val PREFS_NAME = "powerline_settings"
        const val KEY_ENGINES = "search_engines"
        const val KEY_SHARE_TARGETS = "share_targets"
        const val KEY_BOOKMARKS = "bookmarks"
        const val KEY_SHOW_PACKAGE_NAME = "show_package_name"
        const val KEY_FORCE_ASCII_INPUT = "force_ascii_input"
        private val BUILT_IN_KEYS = BuiltIn.entries.map { it.key }.toSet()
        val KEYS = setOf(KEY_ENGINES, KEY_SHARE_TARGETS, KEY_BOOKMARKS, KEY_SHOW_PACKAGE_NAME, KEY_FORCE_ASCII_INPUT) +
            BUILT_IN_KEYS

        @Volatile
        private var instance: SearchSettingsRepository? = null

        fun get(context: Context): SearchSettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SearchSettingsRepository(context.applicationContext).also { instance = it }
            }
    }
}

// Rules shared by the Web search and Share dialogs. Each check returns an error message, or null when valid.
object SearchSettingsValidator {

    fun name(name: String): String? = if (name.isBlank()) "Enter a name" else null

    // `others` are the aliases already used by every other engine and share target
    fun alias(alias: String, others: Collection<String?>, required: Boolean): String? {
        val trimmed = alias.trim()
        return when {
            trimmed.isEmpty() -> if (required) "Enter an alias" else null
            trimmed.any { it.isWhitespace() } -> "No spaces in an alias"
            others.any { it != null && it.equals(trimmed, ignoreCase = true) } -> "Alias \"$trimmed\" is already used"
            else -> null
        }
    }

    // A bookmark's link: a URL with any scheme ("https:", "spotify:", "mailto:"), opened as it is
    fun link(url: String): String? {
        val trimmed = url.trim()
        val scheme = Regex("^([A-Za-z][A-Za-z0-9+.-]*):.+").find(trimmed)?.groupValues?.get(1)?.lowercase()
        return when {
            trimmed.any { it.isWhitespace() } -> "No spaces in a link"
            scheme == null -> "Start with a scheme, such as https://"
            scheme == "intent" -> "Use the Intent kind for intents"
            // Android 7+ refuses file: links from apps
            scheme == "file" -> "File links cannot be opened"
            else -> null
        }
    }

    fun intentAction(action: String): String? {
        val trimmed = action.trim()
        return when {
            trimmed.isEmpty() -> "Enter an action, such as android.settings.WIFI_SETTINGS"
            trimmed.any { it.isWhitespace() } -> "No spaces in an action"
            else -> null
        }
    }

    // A class is a component of the package, so it needs one
    fun intentTarget(packageName: String, className: String): String? = when {
        packageName.any { it.isWhitespace() } || className.any { it.isWhitespace() } -> "No spaces in a package or class"
        className.isNotBlank() && packageName.isBlank() -> "Enter the package of the class"
        else -> null
    }

    fun url(url: String): String? {
        val trimmed = url.trim()
        return when {
            !trimmed.startsWith("https://", ignoreCase = true) && !trimmed.startsWith("http://", ignoreCase = true) ->
                "Start with https://"
            !trimmed.contains("%s") -> "Put %s where the search terms go"
            else -> null
        }
    }
}
