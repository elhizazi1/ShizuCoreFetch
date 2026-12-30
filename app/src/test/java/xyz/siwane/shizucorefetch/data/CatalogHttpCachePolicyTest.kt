package xyz.siwane.shizucorefetch.data

import com.sun.net.httpserver.HttpServer
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

class CatalogHttpCachePolicyTest {
    @Test
    fun aNewClientReusesDiskCacheThroughEtag() {
        val dir = Files.createTempDirectory("catalog-http-test").toFile()
        val requests = AtomicInteger()
        val conditional = AtomicInteger()
        val etag = "\"catalog-v1\""
        val payload = """{"apps":[{"id":"example"}]}""".toByteArray()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/catalog") { exchange ->
            try {
                requests.incrementAndGet()
                exchange.responseHeaders.add("Cache-Control", "public,max-age=0,must-revalidate")
                exchange.responseHeaders.add("ETag", etag)
                if (exchange.requestHeaders.getFirst("If-None-Match") == etag) {
                    conditional.incrementAndGet()
                    exchange.sendResponseHeaders(304, -1)
                } else {
                    exchange.sendResponseHeaders(200, payload.size.toLong())
                    exchange.responseBody.write(payload)
                }
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}/catalog"
            repeat(2) { pass ->
                Cache(dir, 1024L * 1024L).use { cache ->
                    val client = OkHttpClient.Builder().cache(cache).build()
                    client.newCall(catalogRevalidationRequest(url)).execute().use { response ->
                        assertEquals(200, response.code)
                        assertEquals(payload.toString(Charsets.UTF_8), response.body!!.string())
                        if (pass == 0) assertNull(response.cacheResponse)
                        else assertEquals(304, response.networkResponse?.code)
                    }
                    client.connectionPool.evictAll()
                    client.dispatcher.executorService.shutdown()
                }
            }
            assertEquals(2, requests.get())
            assertEquals(1, conditional.get())
        } finally {
            server.stop(0)
            dir.deleteRecursively()
        }
    }
}
