package com.solarcleaner.app

import com.solarcleaner.app.data.repo.freshnessOf
import com.solarcleaner.app.domain.Freshness
import com.solarcleaner.app.domain.HostValidator
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.domain.MachineSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {
    @Test
    fun hostValidator_acceptsDefaultAndPort() {
        assertTrue(HostValidator.isValid("192.168.4.1"))
        assertTrue(HostValidator.isValid("192.168.4.1:80"))
    }

    @Test
    fun hostValidator_rejectsBadInput() {
        assertFalse(HostValidator.isValid(""))
        assertFalse(HostValidator.isValid("256.1.1.1"))
        assertFalse(HostValidator.isValid("192.168.4"))
        assertFalse(HostValidator.isValid("example.com"))
        assertFalse(HostValidator.isValid("192.168.4.1:99999"))
    }

    @Test
    fun hostValidator_normalizesPrefixAndSlash() {
        assertEquals("192.168.4.1", HostValidator.normalize(" http://192.168.4.1/ "))
    }

    @Test
    fun freshness_noDataBeforeFirstSuccess() {
        assertEquals(Freshness.NO_DATA, freshnessOf(MachineSnapshot(), now = 1000, intervalMs = 2000))
    }

    @Test
    fun freshness_liveThenStaleThenUnknown() {
        val base = MachineSnapshot(lastSuccessAt = 10_000, link = LinkState.ONLINE)
        assertEquals(Freshness.LIVE, freshnessOf(base, now = 12_000, intervalMs = 2000))
        assertEquals(Freshness.STALE, freshnessOf(base, now = 30_000, intervalMs = 2000))
        assertEquals(Freshness.UNKNOWN, freshnessOf(base.copy(link = LinkState.OFFLINE), now = 12_000, intervalMs = 2000))
    }
}
