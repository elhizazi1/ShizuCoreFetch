package xyz.siwane.shizucorefetch.data

/** A moderation decision, independent of the database transport. */
data class BanInfo(
    val bannedAtMillis: Long? = null,
    val bannedBy: String = "",
    val reason: String = "",
    val expiresAtMillis: Long? = null
) {
    val isActive: Boolean
        get() = expiresAtMillis?.let { it > System.currentTimeMillis() } ?: true
}
