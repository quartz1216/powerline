package dev.quxomiya.powerline.utils

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import dev.quxomiya.powerline.search.SearchAction
import dev.quxomiya.powerline.search.toIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ActionExecutorTest {

    @Test
    fun intentComesFromItsUri() {
        val intent = ActionExecutor.intentOf(
            SearchAction.StartIntent("intent:#Intent;action=android.intent.action.VIEW;component=com.a/.Main;end")
        )
        assertEquals("android.intent.action.VIEW", intent.action)
        assertEquals(ComponentName("com.a", "com.a.Main"), intent.component)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    // Bookmarks never hand out access to URIs, even when the URI asks for it
    @Test
    fun uriGrantsAreDropped() {
        val intent = ActionExecutor.intentOf(SearchAction.StartIntent("intent:#Intent;action=x.Y;launchFlags=0x3;end"))
        assertEquals(0, intent.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION))
        assertNull(intent.selector)
    }

    @Test
    fun settingsIntentCarriesActionAndData() {
        val intent = SearchAction.OpenSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:com.a").toIntent()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals(Uri.parse("package:com.a"), intent.data)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertNull(SearchAction.OpenSettings(Settings.ACTION_WIFI_SETTINGS).toIntent().data)
    }
}
