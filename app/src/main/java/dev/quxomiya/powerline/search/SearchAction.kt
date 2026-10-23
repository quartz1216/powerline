package dev.quxomiya.powerline.search

sealed interface SearchAction {
    data class LaunchApp(val packageName: String, val className: String) : SearchAction
    data class OpenUrl(val url: String) : SearchAction
    data class CopyText(val text: String) : SearchAction
    // Straight to `target` when set, else through the system share sheet
    data class ShareText(val text: String, val target: ShareTarget? = null) : SearchAction
    // A user-defined intent (bookmarks), as an intent URI
    data class StartIntent(val uri: String) : SearchAction
    // A settings page or panel (System), with "package:<name>" data for App info
    data class OpenSettings(val action: String, val data: String? = null) : SearchAction
    data object ToggleTorch : SearchAction
    // A media key sent to the app playing media (KeyEvent.KEYCODE_MEDIA_*)
    data class MediaKey(val keyCode: Int) : SearchAction
}
