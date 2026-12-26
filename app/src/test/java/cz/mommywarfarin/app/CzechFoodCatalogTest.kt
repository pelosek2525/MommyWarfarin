package cz.mommywarfarin.app

import cz.mommywarfarin.app.data.catalog.CzechFoodCatalog
import org.junit.Assert.assertTrue
import org.junit.Test

class CzechFoodCatalogTest {

    @Test
    fun catalog_hasRichEntriesAndUniqueIds() {
        val items = CzechFoodCatalog.items
        assertTrue("Expected at least 60 foods, got ${items.size}", items.size >= 60)
        val uniqueIds = items.map { it.id }.toSet()
        assertEquals(items.size, uniqueIds.size)
    }

    @Test
    fun search_findsHighVitaminKAndInteractions() {
        val spinach = CzechFoodCatalog.search("špenát")
        assertTrue(spinach.any { it.riskLevel == "HIGH" })

        val interactions = CzechFoodCatalog.search("", "Pozor - Interakce")
        assertTrue(interactions.any { it.id == "grapefruit" })
        assertTrue(interactions.any { it.id == "trezalka" })
        assertTrue(interactions.any { it.id == "brusinky" })
    }

    private fun assertEquals(expected: Int, actual: Int) {
        org.junit.Assert.assertEquals(expected, actual)
    }
}
