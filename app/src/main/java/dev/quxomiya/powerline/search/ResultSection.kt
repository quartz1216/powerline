package dev.quxomiya.powerline.search

// Declaration order is the display order of the result list. Each section's provider runs only
// while its built-in is switched on.
enum class ResultSection(val builtIn: BuiltIn) {
    // Exact alias matches, above everything
    BOOKMARKS(BuiltIn.BOOKMARKS),
    APPS(BuiltIn.APPS),
    // Below Apps, so "settings" still finds the Settings app first
    SYSTEM(BuiltIn.SYSTEM),
    CALCULATOR(BuiltIn.CALCULATOR),
    WEB(BuiltIn.WEB),
    SHARE(BuiltIn.SHARE)
}
