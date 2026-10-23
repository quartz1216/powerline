package dev.quxomiya.powerline.search

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import androidx.core.net.toUri

// An Android settings page of the System function, found by its title and keys (English only)
data class SystemCommand(
    val id: String,
    val title: String,
    val keys: List<String>,
    val action: SearchAction.OpenSettings
)

// A page this device has, with the icon of the activity that shows it
data class AvailableSystemCommand(
    val command: SystemCommand,
    val keys: List<MatchKey>,
    val icon: Drawable? = null
)

object SystemCommands {

    private fun page(id: String, title: String, action: String, vararg keys: String) =
        SystemCommand(id, title, keys.toList(), SearchAction.OpenSettings(action))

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
        page("about", "About phone", Settings.ACTION_DEVICE_INFO_SETTINGS, "device info", "build number")
    )
}

fun SearchAction.OpenSettings.toIntent(): Intent =
    Intent(action, data?.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

// The pages Android finds on this device (OEMs drop or rename some). Icons are loaded once per
// app (most pages are in Settings).
fun Context.availableSystemCommands(commands: List<SystemCommand> = SystemCommands.ALL): List<AvailableSystemCommand> {
    val pm = packageManager
    val icons = HashMap<String, Drawable>()
    return commands.mapNotNull { command ->
        val info = try {
            pm.resolveActivity(command.action.toIntent(), PackageManager.MATCH_DEFAULT_ONLY)
        } catch (e: Exception) {
            null
        } ?: return@mapNotNull null
        val keys = (listOf(command.title) + command.keys).mapNotNull(MatchKey::of)
        AvailableSystemCommand(command, keys, icons.getOrPut(info.activityInfo.packageName) { info.loadIcon(pm) })
    }
}
