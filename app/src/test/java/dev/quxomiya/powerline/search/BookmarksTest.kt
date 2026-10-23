package dev.quxomiya.powerline.search

import android.content.Context
import android.graphics.drawable.ColorDrawable
import androidx.test.core.app.ApplicationProvider
import dev.quxomiya.powerline.data.PowerlineDefaults
import dev.quxomiya.powerline.domain.models.AppInfo
import dev.quxomiya.powerline.search.providers.AppsProvider
import dev.quxomiya.powerline.search.providers.BookmarksProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BookmarksTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val pipelines = mutableListOf<SearchPipeline>()

    private val arknights = IndexedApp.of(AppInfo("アークナイツ", "com.YoStarJP.Arknights", ColorDrawable(), "com.u8.sdk.U8UnityContext"))
    private val akashi = IndexedApp.of(AppInfo("Akashi", "com.example.akashi", ColorDrawable(), "com.example.akashi.Main"))
    private val apps = MutableStateFlow(listOf(akashi, arknights))

    private val appBookmark = Bookmark("1", "ak", "アークナイツ", "com.YoStarJP.Arknights", "com.u8.sdk.U8UnityContext")
    private val urlBookmark = Bookmark("2", "gh", "GitHub", url = "https://github.com/quartz1216/powerline")
    private val gone = Bookmark("3", "old", "Removed app", "com.example.gone", "com.example.gone.Main")
    private val wifi = Bookmark("4", "wf", "Wi-Fi", intent = "intent:#Intent;action=android.settings.WIFI_SETTINGS;end")
    private val spotify = Bookmark("5", "sp", "Liked songs", url = "spotify:collection:tracks")
    private val bookmarks = listOf(appBookmark, urlBookmark, gone, wifi, spotify)

    private val parser = QueryParser(PowerlineDefaults.SEARCH_ENGINES)
    private val provider = BookmarksProvider({ bookmarks }, apps)

    @After
    fun tearDown() {
        pipelines.forEach { it.close() }
    }

    private fun search(query: String) = runBlocking { provider.search(parser.parse(query), context) }

    @Test
    fun exactAliasFindsTheApp() {
        val item = search("ak").single()
        assertEquals("アークナイツ", item.title)
        assertEquals(SearchAction.LaunchApp("com.YoStarJP.Arknights", "com.u8.sdk.U8UnityContext"), item.action)
    }

    @Test
    fun aliasMatchIgnoresCaseWidthAndSpaces() {
        assertEquals(1, search("AK").size)
        assertEquals(1, search("ａｋ").size)
        assertEquals(1, search(" ak ").size)
    }

    @Test
    fun partialOrLongerInputDoesNotMatch() {
        assertEquals(0, search("a").size)
        assertEquals(0, search("aka").size)
        assertEquals(0, search("ak lofi").size)
    }

    @Test
    fun urlBookmarkOpensItsUrl() {
        val item = search("gh").single()
        assertEquals("GitHub", item.title)
        assertEquals(SearchAction.OpenUrl("https://github.com/quartz1216/powerline"), item.action)
    }

    @Test
    fun intentBookmarkStartsItsIntent() {
        val item = search("wf").single()
        assertEquals("Wi-Fi", item.title)
        assertEquals(SearchAction.StartIntent("intent:#Intent;action=android.settings.WIFI_SETTINGS;end"), item.action)
    }

    @Test
    fun linkWithAnySchemeOpensAsALink() {
        assertEquals(SearchAction.OpenUrl("spotify:collection:tracks"), search("sp").single().action)
    }

    @Test
    fun uninstalledAppIsLeftOut() {
        assertEquals(0, search("old").size)
    }

    // An engine alias query ("yt lofi") runs only Web search
    @Test
    fun aliasModeRunsNoBookmarks() {
        val ytBookmark = BookmarksProvider({ listOf(urlBookmark.copy(alias = "yt")) }, apps)
        assertEquals(0, runBlocking { ytBookmark.search(parser.parse("yt lofi"), context) }.size)
    }

    // "ak" also starts "Akashi" (a prefix match), but the bookmark comes first, and its app is not
    // listed again under Apps
    @Test
    fun bookmarkComesFirstAndItsAppIsNotRepeated() = runBlocking {
        val pipeline = SearchPipeline(
            context = context,
            registry = ProviderRegistry(listOf(provider, AppsProvider(apps))) { true },
            parser = parser,
            signals = { RankingSignals() }
        ).also { pipelines += it }
        val sections = pipeline.search("ak")
        assertEquals(listOf(ResultSection.BOOKMARKS, ResultSection.APPS), sections.map { it.section })
        assertEquals(listOf("アークナイツ"), sections[0].items.map { it.title })
        assertEquals(listOf("Akashi"), sections[1].items.map { it.title })
    }
}
