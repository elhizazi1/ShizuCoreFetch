package xyz.siwane.shizucorefetch.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReproducibleInfoTest {
    @Test fun acceptsVerifiedAndDeclaredWithHttpsProof() {
        val ok = CoreFetchCatalog.reproducible(JSONObject("""{"status":"verified","source":"rbtlog","url":"https://example.org/log"}"""))
        assertEquals(Triple("verified", "rbtlog", "https://example.org/log"), ok)
        val declared = CoreFetchCatalog.reproducible(JSONObject("""{"status":"declared","source":"developer"}"""))
        assertEquals(Triple("declared", "developer", ""), declared)
    }

    @Test fun rejectsUnknownStatusMissingSourceAndNonHttpsProof() {
        assertNull(CoreFetchCatalog.reproducible(null))
        assertNull(CoreFetchCatalog.reproducible(JSONObject("""{"status":"trusted","source":"x"}""")))
        assertNull(CoreFetchCatalog.reproducible(JSONObject("""{"status":"verified","source":""}""")))
        assertEquals("", CoreFetchCatalog.reproducible(JSONObject("""{"status":"verified","source":"rbtlog","url":"http://x.org"}"""))!!.third)
    }
}
