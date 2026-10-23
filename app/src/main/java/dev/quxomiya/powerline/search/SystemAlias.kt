package dev.quxomiya.powerline.search

// Aliases reserved by Powerline for the System function: "set wifi", "info chrome",
// "toggle nfc", "media next". No bookmark, engine or share target can take them.
enum class SystemAlias(val alias: String, val title: String, val placeholder: String) {
    SET("set", "Settings", "Search Android settings"),
    INFO("info", "App info", "App info of…"),
    TOGGLE("toggle", "Toggle", "Toggle…"),
    MEDIA("media", "Media", "Control media…");

    companion object {
        fun isReserved(alias: String): Boolean = entries.any { it.alias.equals(alias.trim(), ignoreCase = true) }
    }
}
