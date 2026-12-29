package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StorefrontMotionPolicyTest {
    private data class Featured(val name: String, val pkg: String, val repo: String, val banner: String)

    @Test fun showsRealBannersLastFirstWithoutStoreSelfOrDuplicateVariants() {
        val first = Featured("Other", "org.example.other", "person/other", "first")
        val alternate = Featured("Tool", "org.example.tool.tv", "person/tool", "")
        val original = Featured("Tool", "org.example.tool", "person/tool", "original")
        val last = Featured("Tool", "org.other.tool", "another/tool", "last")
        val own = Featured("ShizuCoreFetch", "xyz.siwane.shizucorefetch", "elhizazi1/shizucorefetch", "own")
        val featured = StorefrontMotionPolicy.featured(listOf(first, original, alternate, last, own),
            Featured::name, Featured::pkg, Featured::repo, Featured::banner)
        assertEquals(listOf(last, original, first), featured)
    }

    @Test fun shelfWalksFromFirstToLastThenBackThroughNeighbors() {
        var cursor = 0 to 1
        val indices = List(17) {
            cursor.first.also { cursor = StorefrontMotionPolicy.nextProvider(cursor.first, cursor.second, 9) }
        }
        assertEquals((0..8).toList() + (7 downTo 0), indices)
        assertEquals(0 to 1, StorefrontMotionPolicy.nextProvider(0, -1, 1))
    }
    @Test fun providerResumesBorderWithoutRestartingTheTimer() {
        assertEquals(5_500, StorefrontMotionPolicy.providerRemainingMillis(0f))
        assertEquals(2_750, StorefrontMotionPolicy.providerRemainingMillis(.5f))
        assertEquals(1_375, StorefrontMotionPolicy.providerRemainingMillis(.75f))
        assertEquals(1, StorefrontMotionPolicy.providerRemainingMillis(1f))
        assertEquals(5_500, StorefrontMotionPolicy.providerRemainingMillis(Float.NaN))
    }
}
