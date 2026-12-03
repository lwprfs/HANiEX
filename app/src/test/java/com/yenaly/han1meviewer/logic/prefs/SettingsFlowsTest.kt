package com.yenaly.han1meviewer.logic.prefs

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsFlowsTest {

    private fun core() = SettingsStoreCore(SettingsStoreCoreTest.FakeBackend(), SettingsSnapshot.EMPTY)

    @Test
    fun emitsCurrentValueThenFollowsWrites() = runBlocking {
        val core = core()
        val flow = core.snapshot.booleanFlow("allow_pip_mode", true)
        assertEquals(true, flow.first())
        SettingsAccess { core }.edit().putBoolean("allow_pip_mode", false).apply()
        assertEquals(false, flow.first())
    }

    @Test
    fun typedFlowsReadTheirType() = runBlocking {
        val core = core()
        SettingsAccess { core }.edit()
            .putInt("download_count_limit", 4).putString("site_type", "COSER")
            .putFloat("player_speed", 2f).putLong("last_update_popup_time", 8L)
            .putStringSet("disabled_sites", setOf("A")).apply()
        assertEquals(4, core.snapshot.intFlow("download_count_limit", 0).first())
        assertEquals("COSER", core.snapshot.stringFlow("site_type", null).first())
        assertEquals(2f, core.snapshot.floatFlow("player_speed", 0f).first())
        assertEquals(8L, core.snapshot.longFlow("last_update_popup_time", 0L).first())
        assertEquals(setOf("A"), core.snapshot.stringSetFlow("disabled_sites", null).first())
    }
}
