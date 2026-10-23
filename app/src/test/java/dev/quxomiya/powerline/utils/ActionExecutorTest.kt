package dev.quxomiya.powerline.utils

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import dev.quxomiya.powerline.search.SearchAction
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
    fun intentHasExactlyTheFields() {
        val intent = ActionExecutor.intentOf(
            SearchAction.StartIntent("android.intent.action.SEND", "content://x/1", "text/plain", "com.a", "com.a.Main")
        )
        assertEquals("android.intent.action.SEND", intent.action)
        assertEquals(Uri.parse("content://x/1"), intent.data)
        assertEquals("text/plain", intent.type)
        assertEquals(ComponentName("com.a", "com.a.Main"), intent.component)
        assertNull(intent.extras)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        // Bookmarks never hand out access to URIs
        assertEquals(0, intent.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION))
    }

    @Test
    fun packageAloneLimitsWithoutAComponent() {
        val intent = ActionExecutor.intentOf(SearchAction.StartIntent("android.intent.action.VIEW", packageName = "com.a"))
        assertEquals("com.a", intent.`package`)
        assertNull(intent.component)
        assertNull(intent.data)
        assertNull(intent.type)
    }
}
