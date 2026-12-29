package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreFetchReviewIdentityTest {
    @Test fun drawixKeepsBothReviewKeys() {
        val keys = CoreFetchReviewIdentity.keys("XYZ.SIWANE.DRAWIX.PRO")
        assertEquals(listOf("xyz.siwane.drawix.pro", "xyz.siwane.drawixpro"), keys)
        assertTrue(CoreFetchReviewIdentity.matches("Drawix Pro [xyz.siwane.drawix.pro]", keys))
        assertTrue(CoreFetchReviewIdentity.matches("DrawixPRO [XYZ.SIWANE.DRAWIXPRO] ", keys))
        assertFalse(CoreFetchReviewIdentity.matches("DrawixPRO [xyz.siwane.drawixpro.beta]", keys))
    }

    @Test fun aShellProjectsStaySeparateAndDoNotMatchByName() {
        val keys = CoreFetchReviewIdentity.keys("in.hridayan.ashell")
        assertEquals(listOf("in.hridayan.ashell"), keys)
        assertTrue(CoreFetchReviewIdentity.matches("aShell You [in.hridayan.ashell]", keys))
        assertFalse(CoreFetchReviewIdentity.matches("aShell You [in.sunilpaulmathew.ashell]", keys))
        assertFalse(CoreFetchReviewIdentity.matches("aShell You", keys))
        assertFalse(CoreFetchReviewIdentity.matches("aShell You [in.hridayan.ashell] extra", keys))
    }
}
