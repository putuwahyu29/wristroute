package com.awd.wristroute.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun compareSemanticVersions_handlesStandardAndPrefix() {
        assertTrue(AppUpdateChecker.compareSemanticVersions("v1.0.1", "1.0.0") > 0)
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.1.0", "1.0.9") > 0)
        assertTrue(AppUpdateChecker.compareSemanticVersions("2.0.0", "1.9.9") > 0)
        assertEquals(0, AppUpdateChecker.compareSemanticVersions("v1.0.0", "1.0.0"))
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.0.0", "1.0.1") < 0)
    }

    @Test
    fun compareSemanticVersions_handlesPreRelease() {
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.0.0", "1.0.0-beta.1") > 0)
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.0.0-beta.1", "1.0.0") < 0)
        assertTrue(AppUpdateChecker.compareSemanticVersions("1.0.0-beta.2", "1.0.0-beta.1") > 0)
    }

    @Test
    fun normalizeVersion_stripsLeadingV() {
        assertEquals("1.0.0", AppUpdateChecker.normalizeVersion("v1.0.0"))
        assertEquals("1.2.3", AppUpdateChecker.normalizeVersion("V1.2.3"))
        assertEquals("1.2.3", AppUpdateChecker.normalizeVersion(" 1.2.3 "))
    }
}
