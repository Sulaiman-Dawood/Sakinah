package com.sakinah.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun isNewer_handlesSemanticVersions() {
        assertTrue(AppUpdateManager.isNewer("1.0.1", "1.0.0"))
        assertTrue(AppUpdateManager.isNewer("1.1.0", "1.0.9"))
        assertTrue(AppUpdateManager.isNewer("1.10.0", "1.9.3"))
        assertTrue(AppUpdateManager.isNewer("2.0.0", "1.9.9"))
        assertTrue(AppUpdateManager.isNewer("1.0.0.1", "1.0.0"))

        assertFalse(AppUpdateManager.isNewer("1.0.0", "1.0.0"))
        assertFalse(AppUpdateManager.isNewer("1.0.0", "1.0.1"))
        assertFalse(AppUpdateManager.isNewer("0.9.9", "1.0.0"))
        assertFalse(AppUpdateManager.isNewer("1.0.0-beta1", "1.0.0"))
    }
}
