package dev.quxomiya.powerline.search.providers

import android.content.Context
import android.provider.Settings
import dev.quxomiya.powerline.search.AvailableSystemCommand
import dev.quxomiya.powerline.search.IndexedApp
import dev.quxomiya.powerline.search.ResultSection
import dev.quxomiya.powerline.search.SearchAction
import dev.quxomiya.powerline.search.SearchItem
import dev.quxomiya.powerline.search.SearchProvider
import dev.quxomiya.powerline.search.SearchRanker
import dev.quxomiya.powerline.search.SearchRequest
import dev.quxomiya.powerline.search.SystemAlias
import dev.quxomiya.powerline.ui.theme.PowerlineIcons
import kotlinx.coroutines.flow.StateFlow

// Android settings pages, toggles and media keys, matched by their English names. A reserved
// alias lists one kind only, all of it before anything is typed ("set ", "toggle wi");
// "info <app>" lists App info pages. Off with the System switch.
class SystemProvider(
    private val commands: StateFlow<List<AvailableSystemCommand>>,
    private val apps: StateFlow<List<IndexedApp>>
) : SearchProvider {
    override val id = "system"
    override val priority = 35
    override val section = ResultSection.SYSTEM

    override suspend fun search(request: SearchRequest, context: Context): List<SearchItem> {
        val kind = request.system
        if (kind == SystemAlias.INFO) return appInfo(request.aliasRequest())
        if (request.isAlias && kind == null) return emptyList()
        val query = if (kind != null) request.aliasRequest() else request
        return commands.value.mapNotNull { available ->
            val command = available.command
            if (kind != null && command.kind != kind) return@mapNotNull null
            val match = if (kind != null && query.normalizedQuery.isEmpty()) {
                0
            } else {
                available.keys.maxOfOrNull { SearchRanker.match(query, it) }?.takeIf { it > 0 } ?: return@mapNotNull null
            }
            SearchItem(
                id = "system:${command.id}",
                providerId = id,
                title = command.title,
                subtitle = command.kind.title,
                icon = available.icon,
                section = section,
                score = match,
                action = command.action,
                vectorIcon = when (command.action) {
                    SearchAction.ToggleTorch -> PowerlineIcons.Flashlight
                    is SearchAction.MediaKey -> PowerlineIcons.PlayArrow
                    else -> PowerlineIcons.Settings
                }
            )
        }
    }

    // An app with two launcher icons gives the same item twice; SearchDeduplicator keeps the best
    private fun appInfo(query: SearchRequest): List<SearchItem> {
        if (query.normalizedQuery.isEmpty()) return emptyList()
        return apps.value.mapNotNull { indexed ->
            val match = indexed.searchKeys.maxOfOrNull { SearchRanker.match(query, it) } ?: 0
            if (match == 0) return@mapNotNull null
            val app = indexed.app
            SearchItem(
                id = "info:${app.packageName}",
                providerId = id,
                title = app.label,
                subtitle = SystemAlias.INFO.title,
                icon = app.icon,
                section = section,
                score = match,
                action = SearchAction.OpenSettings(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${app.packageName}"
                ),
                vectorIcon = PowerlineIcons.Info
            )
        }
    }
}
