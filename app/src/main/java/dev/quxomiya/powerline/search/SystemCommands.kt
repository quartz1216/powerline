package dev.quxomiya.powerline.search

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.net.toUri
import dev.quxomiya.powerline.utils.Torch

// A settings page, toggle or media key of the System function, found by its title and keys
// (English only). `kind` is the reserved alias that lists it: SET, TOGGLE or MEDIA.
data class SystemCommand(
    val id: String,
    val title: String,
    val kind: SystemAlias,
    val keys: List<String>,
    val action: SearchAction,
    // A settings panel (Android 10+) opened instead of `action` where it resolves
    val panel: String? = null
)

// A command this device can run, with the icon of the activity it opens
data class AvailableSystemCommand(
    val command: SystemCommand,
    val keys: List<MatchKey>,
    val icon: Drawable? = null
)

object SystemCommands {

    private fun page(id: String, title: String, action: String, vararg keys: String) =
        SystemCommand(id, title, SystemAlias.SET, keys.toList(), SearchAction.OpenSettings(action))

    private fun toggle(id: String, title: String, action: SearchAction, panel: String?, vararg keys: String) =
        SystemCommand(id, title, SystemAlias.TOGGLE, keys.toList(), action, panel)

    private fun media(id: String, title: String, keyCode: Int, vararg keys: String) =
        SystemCommand(id, title, SystemAlias.MEDIA, keys.toList(), SearchAction.MediaKey(keyCode))

    // Panel actions are spelled out: Settings.Panel needs API 29
    val ALL: List<SystemCommand> = listOf(
        page("wifi", "Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi", "wlan"),
        page("bluetooth", "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "bt"),
        page("network", "Network & internet", Settings.ACTION_WIRELESS_SETTINGS, "internet", "wireless"),
        page("airplane", "Airplane mode", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "flight mode"),
        page("mobile_data", "Mobile network", Settings.ACTION_DATA_ROAMING_SETTINGS, "mobile data", "cellular", "sim", "roaming"),
        page("nfc", "NFC", Settings.ACTION_NFC_SETTINGS),
        page("vpn", "VPN", Settings.ACTION_VPN_SETTINGS),
        page("cast", "Cast", Settings.ACTION_CAST_SETTINGS, "screen mirroring"),
        page("display", "Display", Settings.ACTION_DISPLAY_SETTINGS, "screen", "brightness", "dark mode"),
        page("sound", "Sound", Settings.ACTION_SOUND_SETTINGS, "volume", "ringtone", "vibration"),
        page("battery", "Battery", Intent.ACTION_POWER_USAGE_SUMMARY, "power"),
        page("storage", "Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "space"),
        page("location", "Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps"),
        page("notifications", "Notifications", "android.settings.NOTIFICATION_SETTINGS"),
        page("apps", "Apps", Settings.ACTION_APPLICATION_SETTINGS, "applications"),
        page("default_apps", "Default apps", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "browser"),
        page("home", "Home app", Settings.ACTION_HOME_SETTINGS, "launcher"),
        page("accessibility", "Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, "a11y"),
        page("security", "Security", Settings.ACTION_SECURITY_SETTINGS, "lock screen", "password"),
        page("privacy", "Privacy", Settings.ACTION_PRIVACY_SETTINGS, "permissions"),
        page("accounts", "Accounts", Settings.ACTION_SYNC_SETTINGS, "sync"),
        page("keyboard", "Keyboard", Settings.ACTION_INPUT_METHOD_SETTINGS, "input", "ime"),
        page("language", "Language", Settings.ACTION_LOCALE_SETTINGS, "locale"),
        page("date", "Date & time", Settings.ACTION_DATE_SETTINGS, "time", "time zone", "clock"),
        page("developer", "Developer options", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "dev", "usb debugging"),
        page("about", "About phone", Settings.ACTION_DEVICE_INFO_SETTINGS, "device info", "build number"),
        toggle(
            "toggle_internet", "Internet", SearchAction.OpenSettings(Settings.ACTION_WIRELESS_SETTINGS),
            "android.settings.panel.action.INTERNET_CONNECTIVITY", "network", "mobile data"
        ),
        toggle(
            "toggle_wifi", "Wi-Fi", SearchAction.OpenSettings(Settings.ACTION_WIFI_SETTINGS),
            "android.settings.panel.action.WIFI", "wifi", "wlan"
        ),
        toggle(
            "toggle_bluetooth", "Bluetooth", SearchAction.OpenSettings(Settings.ACTION_BLUETOOTH_SETTINGS),
            null, "bt"
        ),
        toggle(
            "toggle_nfc", "NFC", SearchAction.OpenSettings(Settings.ACTION_NFC_SETTINGS),
            "android.settings.panel.action.NFC"
        ),
        toggle("torch", "Flashlight", SearchAction.ToggleTorch, null, "torch", "light"),
        media("play_pause", "Play / pause", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "play", "pause", "resume", "stop"),
        media("next", "Next track", KeyEvent.KEYCODE_MEDIA_NEXT, "next", "skip"),
        media("previous", "Previous track", KeyEvent.KEYCODE_MEDIA_PREVIOUS, "previous", "prev", "back")
    )
}

fun SearchAction.OpenSettings.toIntent(): Intent =
    Intent(action, data?.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

// The commands that work on this device: pages Android finds (OEMs drop or rename some), panels
// where they exist (else their full page), the flashlight only with a flash. Icons are loaded
// once per app (most pages are in Settings).
fun Context.availableSystemCommands(commands: List<SystemCommand> = SystemCommands.ALL): List<AvailableSystemCommand> {
    val pm = packageManager
    val icons = HashMap<String, Drawable>()
    fun resolve(action: SearchAction.OpenSettings): ResolveInfo? = try {
        pm.resolveActivity(action.toIntent(), PackageManager.MATCH_DEFAULT_ONLY)
    } catch (e: Exception) {
        null
    }
    return commands.mapNotNull { command ->
        val keys = (listOf(command.title) + command.keys).mapNotNull(MatchKey::of)
        when (val action = command.action) {
            is SearchAction.OpenSettings -> {
                val panel = command.panel
                    ?.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q }
                    ?.let { SearchAction.OpenSettings(it) }
                    ?.let { panel -> resolve(panel)?.let { panel to it } }
                val (opened, info) = panel ?: (action to (resolve(action) ?: return@mapNotNull null))
                val icon = icons.getOrPut(info.activityInfo.packageName) { info.loadIcon(pm) }
                AvailableSystemCommand(command.copy(action = opened), keys, icon)
            }
            is SearchAction.ToggleTorch -> if (Torch.isAvailable(this)) AvailableSystemCommand(command, keys) else null
            else -> AvailableSystemCommand(command, keys)
        }
    }
}
