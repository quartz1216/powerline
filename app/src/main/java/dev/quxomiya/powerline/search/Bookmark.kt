package dev.quxomiya.powerline.search

// An app, a link or an intent reached by its alias: typing exactly the alias puts it above every
// other result. Unlike an engine or share alias it needs no space and switches nothing.
// The kind follows from the fields:
//  - app: packageName + className (the launcher activity)
//  - link: url, any scheme ("https:", "spotify:", "mailto:")
//  - intent: an intent URI ("intent:#Intent;action=android.settings.WIFI_SETTINGS;end")
data class Bookmark(
    val id: String,
    val alias: String,
    // A link or intent bookmark's title; for an app, its label when the bookmark was saved
    val name: String,
    val packageName: String? = null,
    val className: String? = null,
    val url: String? = null,
    val intent: String? = null
) {
    val isUrl: Boolean get() = url != null
    val isIntent: Boolean get() = intent != null
    val isApp: Boolean get() = !isUrl && !isIntent
}
