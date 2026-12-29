package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticUpdatePolicyTest {
    @Test fun networkOptInDoesNotDefaultToMobile() {
        assertFalse(AutoUpdateMode.OFF.permits(true, false))
        assertTrue(AutoUpdateMode.WIFI.permits(true, false))
        assertFalse(AutoUpdateMode.WIFI.permits(false, true))
        assertFalse(AutoUpdateMode.WIFI.permits(true, true))
        assertTrue(AutoUpdateMode.WIFI_AND_MOBILE.permits(false, true))
        assertFalse(AutoUpdateMode.WIFI_AND_MOBILE.permits(false, false))
    }

    @Test fun onlyKnownNewerStableDownloadsAreEligible() {
        assertTrue(eligible())
        assertFalse(eligible(stable = false))
        assertFalse(eligible(source = false))
        assertFalse(eligible(signed = false))
        assertFalse(eligible(size = false))
    }

    @Test fun noNewInstallsDowngradesOrSelfUpdate() {
        assertFalse(eligible(old = 0))
        assertFalse(eligible(old = 7, latest = 7))
        assertFalse(eligible(old = 8, latest = 7))
        assertFalse(eligible(self = true))
    }

    private fun eligible(stable: Boolean = true, source: Boolean = true,
        signed: Boolean = true, size: Boolean = true, old: Long = 6, latest: Long = 7, self: Boolean = false) =
        AutomaticUpdatePolicy.eligible(AutoUpdateMode.WIFI, true, false, stable, source, signed, size, old, latest, self)
}
