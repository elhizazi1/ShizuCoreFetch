package xyz.siwane.shizucorefetch.apkmanager

internal enum class SavedApkAction { INSTALL, UPDATE, OPEN }

internal fun savedApkAction(installed: Boolean, apkVersion: Long?, installedVersion: Long?): SavedApkAction =
    when {
        !installed -> SavedApkAction.INSTALL
        apkVersion == null || installedVersion == null -> SavedApkAction.INSTALL
        apkVersion > installedVersion -> SavedApkAction.UPDATE
        else -> SavedApkAction.OPEN
    }
