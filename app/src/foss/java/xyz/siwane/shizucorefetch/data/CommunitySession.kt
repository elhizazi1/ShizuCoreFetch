package xyz.siwane.shizucorefetch.data

internal object CommunitySession {
    suspend fun signIn(githubToken: String): Unit =
        throw UnsupportedOperationException("Community services are unavailable in this edition")
}
