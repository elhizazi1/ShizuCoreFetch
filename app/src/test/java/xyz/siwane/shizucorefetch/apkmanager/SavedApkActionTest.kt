package xyz.siwane.shizucorefetch.apkmanager

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedApkActionTest {
    @Test fun notInstalledUsesAndroidInstaller() =
        assertEquals(SavedApkAction.INSTALL, savedApkAction(false, 19, null))
    @Test fun newerSavedApkOffersUpdate() =
        assertEquals(SavedApkAction.UPDATE, savedApkAction(true, 19, 17))
    @Test fun sameVersionOpensInstalledApp() =
        assertEquals(SavedApkAction.OPEN, savedApkAction(true, 17, 17))
    @Test fun olderArchiveDoesNotSuggestDowngrade() =
        assertEquals(SavedApkAction.OPEN, savedApkAction(true, 17, 19))
    @Test fun missingVersionMetadataKeepsInstallerAvailable() =
        assertEquals(SavedApkAction.INSTALL, savedApkAction(true, null, 17))
}
