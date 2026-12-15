package com.example.appbanhangdientu

import com.example.appbanhangdientu.data.FavoriteEntry
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteRepositoryTest {

    private fun product(id: Int, title: String = "Product $id") = Product(
        id = id,
        title = title,
        description = "Mô tả $id",
        price = id * 1_000_000.0,
        imageResId = 1,
        category = "Điện thoại"
    )

    @Test
    fun mergeFavoritesWithProducts_sortsNewestFirstAndSkipsInactiveProducts() {
        val entries = listOf(
            FavoriteEntry(productId = 1, createdAtMillis = 100L),
            FavoriteEntry(productId = 99, createdAtMillis = 500L),
            FavoriteEntry(productId = 3, createdAtMillis = 300L),
            FavoriteEntry(productId = 2, createdAtMillis = 200L)
        )
        val products = listOf(product(1), product(2), product(3))

        val result = FavoriteRepository.mergeFavoritesWithProducts(entries, products)

        assertEquals(listOf(3, 2, 1), result.map { it.id })
    }

    @Test
    fun mergeFavoritesWithProducts_deduplicatesAndUsesIdTieBreaker() {
        val entries = listOf(
            FavoriteEntry(productId = 4, createdAtMillis = 200L),
            FavoriteEntry(productId = 2, createdAtMillis = 200L),
            FavoriteEntry(productId = 2, createdAtMillis = 100L)
        )
        val products = listOf(product(2), product(4))

        val result = FavoriteRepository.mergeFavoritesWithProducts(entries, products)

        assertEquals(listOf(2, 4), result.map { it.id })
    }

    @Test
    fun mergeFavoritesWithProducts_returnsEmptyWhenNoEntriesOrProducts() {
        assertTrue(FavoriteRepository.mergeFavoritesWithProducts(emptyList(), listOf(product(1))).isEmpty())
        assertTrue(
            FavoriteRepository.mergeFavoritesWithProducts(
                listOf(FavoriteEntry(1, 100L)),
                emptyList()
            ).isEmpty()
        )
    }

    @Test
    fun serializeAndParseEntries_roundTripsAndSkipsInvalidTokens() {
        val serialized = FavoriteRepository.serializeEntries(
            listOf(
                FavoriteEntry(12, 1700000000100L),
                FavoriteEntry(5, 1700000000000L),
                FavoriteEntry(-1, 50L),
                FavoriteEntry(12, 999L)
            )
        )

        assertEquals("12:1700000000100,5:1700000000000", serialized)

        val parsed = FavoriteRepository.parseEntries("$serialized,bad,0:10,7:abc")
        assertEquals(
            listOf(
                FavoriteEntry(12, 1700000000100L),
                FavoriteEntry(5, 1700000000000L)
            ),
            parsed
        )
    }

    @Test
    fun toggleEntry_addsAndRemovesExpectedProduct() {
        val initial = listOf(FavoriteEntry(1, 100L))

        val (afterAdd, wasAdded) = FavoriteRepository.toggleEntry(initial, 3, nowMillis = 250L)
        assertTrue(wasAdded)
        assertEquals(listOf(FavoriteEntry(3, 250L), FavoriteEntry(1, 100L)), afterAdd)

        val (afterRemove, stillPresent) = FavoriteRepository.toggleEntry(afterAdd, 1, nowMillis = 300L)
        assertFalse(stillPresent)
        assertEquals(listOf(FavoriteEntry(3, 250L)), afterRemove)
    }
}
