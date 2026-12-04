package com.yenaly.han1meviewer.logic.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsGroupTest {

    @Test
    fun keysAreAssignedToTheirGroup() {
        assertEquals(SettingsGroup.APPEARANCE, SettingsGroup.of("use_dark_mode"))
        assertEquals(SettingsGroup.APPEARANCE, SettingsGroup.of("ui_density"))
        assertEquals(SettingsGroup.WEBSITES, SettingsGroup.of("disabled_sites"))
        assertEquals(SettingsGroup.WEBSITES, SettingsGroup.of("site_type"))
        assertEquals(SettingsGroup.SECURITY, SettingsGroup.of("use_lock_screen"))
        assertEquals(SettingsGroup.SECURITY, SettingsGroup.of("hide_app_preview"))
        assertEquals(SettingsGroup.OTHER, SettingsGroup.of("download_count_limit"))
    }

    @Test
    fun presentInOnlyReportsGroupsThatHaveKeys() {
        val groups = SettingsGroup.presentIn(setOf("theme_color", "use_lock_screen"))
        assertEquals(setOf(SettingsGroup.APPEARANCE, SettingsGroup.SECURITY), groups)
        assertTrue(SettingsGroup.presentIn(emptySet()).isEmpty())
    }

    @Test
    fun lockTimeoutOffersStartOnlyFirst() {
        assertEquals(AppLockTimeout.ON_START_ONLY, AppLockTimeout.options.first())
    }
}
