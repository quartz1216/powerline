package dev.quxomiya.powerline.data

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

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
    fun intentNeedsAnActionAndAPackageForItsClass() {
        assertNotNull(SearchSettingsValidator.intentAction(" "))
        assertNull(SearchSettingsValidator.intentAction("android.settings.WIFI_SETTINGS"))
        assertNotNull(SearchSettingsValidator.intentTarget("", "com.a.Main"))
        assertNull(SearchSettingsValidator.intentTarget("com.a", ""))
        assertNull(SearchSettingsValidator.intentTarget("com.a", "com.a.Main"))
    }
}
