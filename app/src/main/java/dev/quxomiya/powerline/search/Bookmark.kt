package dev.quxomiya.powerline.search

// An app or a URL reached by its alias: typing exactly the alias puts it above every other result.
// Unlike an engine or share alias it needs no space and switches nothing.
data class Bookmark(
    val id: String,
    val alias: String,
    // A URL bookmark's title; for an app, its label when the bookmark was saved
    val name: String,
    // An app bookmark has the launcher activity, a URL bookmark the URL; never both
    val packageName: String? = null,
    val className: String? = null,
    val url: String? = null
)
