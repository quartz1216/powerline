package dev.quxomiya.powerline.data

import dev.quxomiya.powerline.search.Bookmark
import dev.quxomiya.powerline.search.SearchEngine
import dev.quxomiya.powerline.search.ShareTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// org.json is part of the Android platform, so this runs under Robolectric
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class StoredJsonTest {

    @Test
    fun enginesRoundTripWithAndWithoutAlias() {
        val engines = PowerlineDefaults.SEARCH_ENGINES
        assertEquals(null, engines.first().alias)
        assertEquals(engines, StoredJson.engines(StoredJson.ofEngines(engines)))
    }

    @Test
    fun shareTargetsAndHistoryRoundTrip() {
        val targets = listOf(ShareTarget("claude", "Claude", "cl", "com.anthropic.claude", "com.anthropic.claude.Share"))
        assertEquals(targets, StoredJson.shareTargets(StoredJson.ofShareTargets(targets)))
        val history = listOf(HistoryItem("com.a", "com.a.Main", 2), HistoryItem("com.b", "com.b.Main", 1))
        assertEquals(history, StoredJson.history(StoredJson.ofHistory(history)))
    }

    @Test
    fun bookmarksRoundTripAppAndUrl() {
        val bookmarks = listOf(
            Bookmark("1", "ak", "Arknights", "com.YoStarJP.Arknights", "com.u8.sdk.U8UnityContext"),
            Bookmark("2", "gh", "GitHub", url = "https://github.com/")
        )
        assertEquals(bookmarks, StoredJson.bookmarks(StoredJson.ofBookmarks(bookmarks)))
    }

    @Test
    fun intentBookmarksRoundTrip() {
        val bookmarks = listOf(
            Bookmark("1", "wf", "Wi-Fi", action = "android.settings.WIFI_SETTINGS"),
            Bookmark(
                "2", "note", "New note", "com.example.notes", "com.example.notes.Edit",
                action = "android.intent.action.SEND", data = "content://x/1", mimeType = "text/plain"
            )
        )
        assertEquals(bookmarks, StoredJson.bookmarks(StoredJson.ofBookmarks(bookmarks)))
    }

    // A class without its package, or an intent that is also a link
    @Test
    fun malformedIntentBookmarkIsDropped() {
        val json = """[
            {"id":"1","alias":"a","name":"A","action":"x.Y","className":"com.a.Main"},
            {"id":"2","alias":"b","name":"B","action":"x.Y","url":"https://b/"},
            {"id":"3","alias":"c","name":"C","action":"x.Y","packageName":"com.c"}
        ]"""
        assertEquals(listOf(Bookmark("3", "c", "C", "com.c", action = "x.Y")), StoredJson.bookmarks(json))
    }

    // Neither a complete app nor a URL, or both at once
    @Test
    fun bookmarkWithoutAClearTargetIsDropped() {
        val json = """[
            {"id":"1","alias":"a","name":"A","packageName":"com.a"},
            {"id":"2","alias":"b","name":"B","packageName":"com.b","className":"com.b.Main","url":"https://b/"},
            {"id":"3","alias":"c","name":"C","url":"https://c/"}
        ]"""
        assertEquals(listOf(Bookmark("3", "c", "C", url = "https://c/")), StoredJson.bookmarks(json))
    }

    @Test
    fun entryMissingAFieldIsDropped() {
        val json = """[{"id":"a","name":"A","url":"https://a/%s"},{"id":"b","name":"B"}]"""
        assertEquals(listOf(SearchEngine("a", "A", null, "https://a/%s")), StoredJson.engines(json))
    }

    @Test
    fun notAnArrayIsUnreadable() {
        assertNull(StoredJson.engines("not json"))
        assertNull(StoredJson.history("{}"))
    }
}
