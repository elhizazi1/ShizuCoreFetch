package xyz.siwane.shizucorefetch.data

import org.json.JSONObject

/** One engine that flagged the file, with the name it gave to the detection. */
data class VtDetection(val engine: String, val name: String)

/** One finished VirusTotal report published by the CoreFetch Scanner for a specific APK release. */
data class VtResult(
    val level: String,
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val total: Int,
    val scannedAt: String,
    val vtUrl: String,
    val detections: List<VtDetection> = emptyList()
) {
    /** Engines that flagged the file; the number shown on the badge. */
    val flagged: Int get() = malicious + suspicious
}

/**
 * Parser for the scanner's results.json (schema version 1, see CoreFetch-Scanner/docs/results-schema.md).
 * Results are keyed by the APK download URL. The URL contains the release tag, so a result can never be
 * shown for a different release than the one it was computed for.
 */
object VirusTotalScan {
    const val ENDPOINT = "https://elhizazi1.github.io/CoreFetch-Scanner/results.json"
    const val PAGE = "https://elhizazi1.github.io/CoreFetch-Scanner/"
    private const val REPORT_PREFIX = "https://www.virustotal.com/gui/file/"
    private val levels = setOf("clean", "low", "medium", "high")

    fun parse(json: String): Map<String, VtResult> {
        val root = JSONObject(json)
        if (root.optInt("schemaVersion") != 1) return emptyMap()
        val apps = root.optJSONArray("apps") ?: return emptyMap()
        val out = HashMap<String, VtResult>()
        for (i in 0 until minOf(apps.length(), 20_000)) {
            val entry = apps.optJSONObject(i) ?: continue
            if (entry.optString("status") != "scanned") continue
            val level = entry.optString("level")
            val url = entry.optString("apkUrl")
            val report = entry.optString("vtUrl")
            val engines = entry.optJSONObject("engines") ?: continue
            if (level !in levels || url.isBlank() || !report.startsWith(REPORT_PREFIX)) continue
            out[url] = VtResult(
                level = level,
                malicious = engines.optInt("malicious").coerceAtLeast(0),
                suspicious = engines.optInt("suspicious").coerceAtLeast(0),
                harmless = engines.optInt("harmless").coerceAtLeast(0),
                undetected = engines.optInt("undetected").coerceAtLeast(0),
                total = engines.optInt("total").coerceAtLeast(0),
                scannedAt = entry.optString("scannedAt"),
                vtUrl = report,
                detections = detectionsOf(entry)
            )
        }
        return out
    }

    /**
     * Finds the engine list by its shape, not by its field name: an array of objects that have an
     * "engine" key, or a "detections" object that maps engine to detection name.
     */
    private fun detectionsOf(entry: JSONObject): List<VtDetection> {
        for (node in listOfNotNull(entry, entry.optJSONObject("engines"))) {
            node.optJSONObject("detections")?.let { map ->
                val list = map.keys().asSequence()
                    .mapNotNull { engine -> (map.opt(engine) as? String)?.let { VtDetection(engine, it) } }
                    .sortedBy { it.engine.lowercase() }.toList()
                if (list.isNotEmpty()) return list
            }
            for (key in node.keys()) {
                val array = node.optJSONArray(key) ?: continue
                val list = (0 until minOf(array.length(), 200)).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val engine = item.text("engine", "engine_name") ?: return@mapNotNull null
                    VtDetection(engine, item.text("result", "name", "detection", "label", "category") ?: "Detected")
                }
                if (list.isNotEmpty()) return list
            }
        }
        return emptyList()
    }

    private fun JSONObject.text(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> (opt(key) as? String)?.takeIf { it.isNotBlank() } }

    /** Result for the first of the given APK URLs that was scanned, in the order given. */
    fun lookup(results: Map<String, VtResult>, vararg apkUrls: String): VtResult? =
        apkUrls.firstNotNullOfOrNull { url -> url.takeIf { it.isNotBlank() }?.let(results::get) }
}
