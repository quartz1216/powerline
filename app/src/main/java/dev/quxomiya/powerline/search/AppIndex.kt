package dev.quxomiya.powerline.search

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.UserHandle
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import dev.quxomiya.powerline.data.PowerlineDefaults
import dev.quxomiya.powerline.domain.models.AppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// A launchable app with its search keys prepared once at load time
data class IndexedApp(
    val app: AppInfo,
    // Label, package name minus its first segment, built-in aliases
    val searchKeys: List<MatchKey>
) {
    companion object {
        fun of(app: AppInfo, aliases: List<String> = emptyList()) = IndexedApp(
            app,
            (listOf(app.label, app.packageName.substringAfter('.')) + aliases).mapNotNull(MatchKey::of)
        )
    }
}

// Launchable apps (standby grid, AppsProvider), the search engines and share targets with
// their icons (chips, WebProvider, ShareProvider), and the system commands (SystemProvider).
// Loaded once, then reloaded once package events settle (an app store updating many apps reloads
// once); engines and share targets also whenever settings edit them.
class AppIndex(
    private val context: Context,
    private val scope: CoroutineScope,
    private val engines: StateFlow<List<SearchEngine>>,
    private val shareTargets: StateFlow<List<ShareTarget>>
) {

    private val _apps = MutableStateFlow<List<IndexedApp>>(emptyList())
    val apps: StateFlow<List<IndexedApp>> = _apps.asStateFlow()

    // Icons arrive with the first load
    private val _engines = MutableStateFlow(engines.value.map { AvailableEngine(it) })
    val availableEngines: StateFlow<List<AvailableEngine>> = _engines.asStateFlow()

    // Targets whose app is installed
    private val _shareTargets = MutableStateFlow<List<AvailableShareTarget>>(emptyList())
    val availableShareTargets: StateFlow<List<AvailableShareTarget>> = _shareTargets.asStateFlow()

    // System commands this device can run (SystemProvider)
    private val _systemCommands = MutableStateFlow<List<AvailableSystemCommand>>(emptyList())
    val systemCommands: StateFlow<List<AvailableSystemCommand>> = _systemCommands.asStateFlow()

    // Absent only in test environments; the index then never auto-reloads
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private var loadJob: Job? = null

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reloadAfterPackageEvents()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reloadAfterPackageEvents()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reloadAfterPackageEvents()
        override fun onPackagesAvailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) =
            reloadAfterPackageEvents()
        override fun onPackagesUnavailable(packageNames: Array<String>, user: UserHandle, replacing: Boolean) =
            reloadAfterPackageEvents()
    }

    init {
        launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
        // The first values are loaded by reload() below
        scope.launch {
            combine(engines, shareTargets) { e, t -> e to t }.drop(1).collectLatest { (e, t) -> loadChips(e, t) }
        }
        reload()
    }

    // Each event restarts the wait, so a burst of events ends in one reload
    private fun reloadAfterPackageEvents() = reload(delayMs = PACKAGE_EVENT_SETTLE_MS)

    private fun reload(delayMs: Long = 0) {
        loadJob?.cancel()
        loadJob = scope.launch {
            delay(delayMs)
            val start = SystemClock.uptimeMillis()
            // Apps first: the grid waits for them, while chips show without icons until theirs load
            _apps.value = loadApps()
            // Load time and reload count (ROADMAP §6); read by scripts/measure.sh
            Log.i(TAG, "Indexed ${_apps.value.size} apps in ${SystemClock.uptimeMillis() - start} ms")
            loadChips(engines.value, shareTargets.value)
            // Settings pages can come and go with a system update, which is a package event too
            _systemCommands.value = withContext(Dispatchers.IO) { context.availableSystemCommands() }
        }
    }

    private suspend fun loadChips(engines: List<SearchEngine>, shareTargets: List<ShareTarget>) {
        _engines.value = loadEngines(engines)
        _shareTargets.value = loadShareTargets(shareTargets)
    }

    fun close() {
        launcherApps?.unregisterCallback(packageCallback)
    }

    // Icons are drawn once at the largest size shown (the standby tile) and only that bitmap is
    // kept: a launcher icon as loaded holds its full-size layers, hundreds of KB per app
    private suspend fun loadApps(): List<IndexedApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val iconPx = (PowerlineDefaults.APP_ICON_SIZE_DP * context.resources.displayMetrics.density).roundToInt()
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(mainIntent, 0)
            .map { resolveInfo ->
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(pm).toBitmap(iconPx, iconPx).toDrawable(context.resources),
                    className = resolveInfo.activityInfo.name
                )
            }
            .sortedBy { it.label.lowercase() }
            .map { app -> IndexedApp.of(app, PowerlineDefaults.APP_ALIASES[app.packageName].orEmpty()) }
    }

    // Most engines open in the same app (the browser), so each app's icon is loaded once
    private suspend fun loadEngines(engines: List<SearchEngine>): List<AvailableEngine> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val icons = HashMap<String, Drawable>()
        fun iconOf(url: String): Drawable? =
            context.urlHandler(url)?.let { handler -> icons.getOrPut(handler.activityInfo.name) { handler.loadIcon(pm) } }
        val browserIcon = iconOf(BROWSER_PROBE_URL)
        engines.map { engine -> AvailableEngine(engine, iconOf(engine.probeUrl()) ?: browserIcon) }
    }

    private suspend fun loadShareTargets(targets: List<ShareTarget>): List<AvailableShareTarget> =
        withContext(Dispatchers.IO) {
            targets.mapNotNull { target ->
                // Uninstalled since it was set up: kept in settings in case it comes back
                context.shareTargetIcon(target)?.let { AvailableShareTarget(target, it) }
            }
        }
}

private const val TAG = "AppIndex"
private const val PACKAGE_EVENT_SETTLE_MS = 500L
private const val BROWSER_PROBE_URL = "https://www.example.com/"

// Icon of the app that opens this engine's URLs, else of the default browser. The icon in the
// Web search settings; AppIndex does the same for all engines at once.
fun Context.engineIcon(engine: SearchEngine): Drawable? = linkIcon(engine.probeUrl())

// Icon of the app that opens this URL: the app claiming the link, else for web links the default
// browser. Bookmarks use it in the results and the settings.
fun Context.linkIcon(url: String): Drawable? {
    val isWeb = url.startsWith("https:", ignoreCase = true) || url.startsWith("http:", ignoreCase = true)
    return (urlHandler(url) ?: if (isWeb) urlHandler(BROWSER_PROBE_URL) else null)?.loadIcon(packageManager)
}

// Icon of the activity a bookmark's intent opens, when this app can see it
fun Context.intentIcon(intent: Intent): Drawable? = try {
    packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.loadIcon(packageManager)
} catch (e: Exception) {
    null
}

private fun SearchEngine.probeUrl() = url.replace("%s", "test")

// Icon of the target's share activity; null once its app is uninstalled
fun Context.shareTargetIcon(target: ShareTarget): Drawable? = try {
    packageManager.getActivityIcon(ComponentName(target.packageName, target.className))
} catch (e: PackageManager.NameNotFoundException) {
    null
}

// The activity Android opens this URL with by default: an app that claims the link
// (YouTube for youtube.com) or the default browser. null when the user would be asked
// to choose (no default set).
private fun Context.urlHandler(url: String): ResolveInfo? {
    val pm = packageManager
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
    return try {
        val handler = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: return null
        // When there is no default, resolveActivity returns the chooser, which is not
        // among the actual handlers
        val handlers = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        if (handlers.none { it.activityInfo.packageName == handler.activityInfo.packageName }) return null
        handler
    } catch (e: Exception) {
        null
    }
}
