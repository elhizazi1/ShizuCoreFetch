package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogBrowseCategoriesTest {
    @Test fun usesWebCategoryOrderAndAllowsMultipleMatches() {
        val labels = CatalogBrowseCategories.classify("ADB Captain", "Run ADB commands over Bluetooth; back up files")
        assertTrue(labels.containsAll(listOf("adb", "net", "files")))
        assertEquals(listOf("adb", "net", "files"), CatalogBrowseCategories.order.filter { it in labels })
    }

    @Test fun unrelatedLabelsAreNotFalseVerifiedCategories() {
        assertEquals(setOf("misc"), CatalogBrowseCategories.classify("Unicorn", "a small widget"))
    }
    @Test fun shelvesUseTheirOwnMembersOnceAndRespectCategoryAndAppOrdering() {
        data class Item(val key: String, val tags: Set<String>)
        val editor = Item("editor", setOf("files", "adb"))
        val client = Item("client", setOf("net"))
        val other = Item("other", setOf("misc", "unsupported"))
        val console = Item("console", setOf("adb"))
        val groups = CatalogBrowseCategories.sections(
            listOf(editor, client, editor, other, console), Item::key, Item::tags
        )
        assertEquals(listOf("adb", "net", "files", "misc"), groups.map { it.first })
        assertEquals(listOf(editor, console), groups.first().second)
        assertEquals(listOf(editor), groups.first { it.first == "files" }.second)
        assertEquals(listOf(other), groups.last().second)
    }

}
