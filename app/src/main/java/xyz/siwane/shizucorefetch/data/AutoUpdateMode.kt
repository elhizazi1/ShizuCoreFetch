package xyz.siwane.shizucorefetch.data

enum class AutoUpdateMode {
    OFF, WIFI, WIFI_AND_MOBILE;

    internal fun permits(wifi: Boolean, mobile: Boolean): Boolean =
        when (this) {
            OFF -> false
            WIFI -> wifi && !mobile
            WIFI_AND_MOBILE -> wifi || mobile
        }
}

internal object AutomaticUpdatePolicy {
    fun eligible(
        mode: AutoUpdateMode, wifi: Boolean, mobile: Boolean,
        stable: Boolean, confirmedSource: Boolean, signerPinned: Boolean, sizeKnown: Boolean,
        installedVersion: Long, releasedVersion: Long, selfUpdate: Boolean
    ): Boolean = mode.permits(wifi, mobile) && stable && confirmedSource && signerPinned &&
        sizeKnown && !selfUpdate && installedVersion > 0 && releasedVersion > installedVersion
}
