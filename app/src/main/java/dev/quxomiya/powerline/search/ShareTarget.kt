package dev.quxomiya.powerline.search

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.quxomiya.powerline.ui.theme.PowerlineIcons

// An app's share (ACTION_SEND) activity reached by an alias: "cl hello" sends "hello" to it
data class ShareTarget(
    val id: String,
    val name: String,
    val alias: String,
    val packageName: String,
    val className: String
)

data class AvailableShareTarget(
    val target: ShareTarget,
    val icon: Drawable? = null
)

// A standby chip: an aliased search engine, a share target or a reserved alias. Tapping it types
// "<alias> ". Also the chip in the search field once an alias is typed with its space.
data class AliasChip(
    val id: String,
    val name: String,
    val alias: String,
    val icon: Drawable?,
    // Shown without an app icon
    val vectorIcon: ImageVector,
    // The empty search field's hint after the chip
    val placeholder: String
) {
    companion object {
        fun of(engine: SearchEngine, icon: Drawable?) = AliasChip(
            "web:${engine.id}", engine.name, engine.alias.orEmpty(), icon, PowerlineIcons.Search, "Search ${engine.name}"
        )

        fun of(target: ShareTarget, icon: Drawable?) = AliasChip(
            "share:${target.id}", target.name, target.alias, icon, PowerlineIcons.Share, "Share to ${target.name}"
        )

        fun of(system: SystemAlias) = AliasChip(
            "system:${system.alias}", system.title, system.alias, null,
            when (system) {
                SystemAlias.SET -> PowerlineIcons.Settings
                SystemAlias.INFO -> PowerlineIcons.Info
                SystemAlias.TOGGLE -> PowerlineIcons.ToggleOn
                SystemAlias.MEDIA -> PowerlineIcons.PlayArrow
            },
            system.placeholder
        )
    }
}
