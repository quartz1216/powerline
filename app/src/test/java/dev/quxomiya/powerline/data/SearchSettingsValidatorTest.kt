package dev.quxomiya.powerline.data

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric for Intent.parseUri
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class SearchSettingsValidatorTest {

    @Test
    fun linkTakesAnyScheme() {
        listOf("https://example.com", "spotify:collection:tracks", "mailto:a@b.c", "tel:123").forEach {
            assertNull(it, SearchSettingsValidator.link(it))
        }
    }

    @Test
    fun linkRejectsIntentsFilesAndBareText() {
        listOf("intent:#Intent;action=x;end", "file:///sdcard/a", "example.com", "https://a b").forEach {
            assertNotNull(it, SearchSettingsValidator.link(it))
        }
    }

    @Test
    fun intentMustBeAnIntentUri() {
        assertNull(SearchSettingsValidator.intentUri("intent:#Intent;action=android.settings.WIFI_SETTINGS;end"))
        assertNotNull(SearchSettingsValidator.intentUri("android.settings.WIFI_SETTINGS"))
    }
}
