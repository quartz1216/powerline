package dev.quxomiya.powerline.search.providers

import android.content.Context
import dev.quxomiya.powerline.search.Bookmark
import dev.quxomiya.powerline.search.IndexedApp
import dev.quxomiya.powerline.search.ResultSection
import dev.quxomiya.powerline.search.SearchAction
import dev.quxomiya.powerline.search.SearchItem
import dev.quxomiya.powerline.search.SearchProvider
import dev.quxomiya.powerline.search.SearchRanker
import dev.quxomiya.powerline.search.SearchRequest
import dev.quxomiya.powerline.search.intentIcon
import dev.quxomiya.powerline.search.linkIcon
import dev.quxomiya.powerline.ui.theme.PowerlineIcons
import dev.quxomiya.powerline.utils.ActionExecutor
import kotlinx.coroutines.flow.StateFlow

// The bookmarks (apps, links, intents) whose alias is exactly the query. Their section comes
// first, and an app bookmark pushes the same app out of the Apps section (SearchDeduplicator keeps
// the first).
// Bookmarks of apps no longer installed are left out.
class BookmarksProvider(
    private val bookmarks: () -> List<Bookmark>,
    private val apps: StateFlow<List<IndexedApp>>
) : SearchProvider {
    override val id = "bookmarks"
    override val priority = 50
    override val section = ResultSection.BOOKMARKS

    override suspend fun search(request: SearchRequest, context: Context): List<SearchItem> {
        if (request.isAlias) return emptyList()
        return bookmarks()
            .filter { SearchRanker.normalize(it.alias) == request.normalizedQuery }
            .mapNotNull { bookmark -> item(bookmark, context) }
    }

    private fun item(bookmark: Bookmark, context: Context): SearchItem? {
        val uri = bookmark.intent
        if (uri != null) {
            val start = SearchAction.StartIntent(uri)
            val intent = runCatching { ActionExecutor.intentOf(start) }.getOrNull()
            return SearchItem(
                id = "bookmark:${bookmark.id}",
                providerId = id,
                title = bookmark.name,
                subtitle = intent?.action ?: intent?.component?.flattenToShortString() ?: uri,
                // Shown even when it does not resolve: package visibility can hide the activity
                icon = intent?.let { context.intentIcon(it) },
                section = section,
                score = 0,
                action = start,
                vectorIcon = PowerlineIcons.Apps
            )
        }
        val url = bookmark.url
        if (url != null) {
            return SearchItem(
                id = "bookmark:${bookmark.id}",
                providerId = id,
                title = bookmark.name,
                subtitle = url,
                icon = context.linkIcon(url),
                section = section,
                score = 0,
                action = SearchAction.OpenUrl(url),
                vectorIcon = PowerlineIcons.Public
            )
        }
        val app = apps.value.find {
            it.app.packageName == bookmark.packageName && it.app.className == bookmark.className
        }?.app ?: return null
        return SearchItem(
            id = "bookmark:${bookmark.id}",
            providerId = id,
            title = app.label,
            subtitle = "Bookmark  ·  ${bookmark.alias}",
            icon = app.icon,
            section = section,
            score = 0,
            action = SearchAction.LaunchApp(app.packageName, app.className)
        )
    }
}
