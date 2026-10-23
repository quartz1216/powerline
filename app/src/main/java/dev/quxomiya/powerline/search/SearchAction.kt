package dev.quxomiya.powerline.search

sealed interface SearchAction {
    data class LaunchApp(val packageName: String, val className: String) : SearchAction
    data class OpenUrl(val url: String) : SearchAction
    data class CopyText(val text: String) : SearchAction
    // Straight to `target` when set, else through the system share sheet
    data class ShareText(val text: String, val target: ShareTarget? = null) : SearchAction
    // A user-defined intent (bookmarks): `className` only together with `packageName`
    data class StartIntent(
        val action: String,
        val data: String? = null,
        val mimeType: String? = null,
        val packageName: String? = null,
        val className: String? = null
    ) : SearchAction
}
