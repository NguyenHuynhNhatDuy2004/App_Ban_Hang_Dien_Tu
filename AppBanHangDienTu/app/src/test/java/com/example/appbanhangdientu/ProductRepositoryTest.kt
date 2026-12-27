package com.example.appbanhangdientu

import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.data.parseBooleanSafe
import com.example.appbanhangdientu.data.parseDoubleSafe
import com.example.appbanhangdientu.data.parseLongSafe
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.model.ProductSortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductRepositoryTest {

    private fun product(id: Int, price: Double): Product = Product(
        id = id,
        title = "SP $id",
        description = "",
        price = price,
        imageResId = 0,
        category = "Laptop"
    )

    @Test
    fun sortProducts_defaultSortsByIdAscending() {
        val items = listOf(product(3, 100.0), product(1, 300.0), product(2, 200.0))

        val sorted = ProductRepository.sortProducts(items, ProductSortOption.DEFAULT)

        assertEquals(listOf(1, 2, 3), sorted.map { it.id })
    }

    @Test
    fun sortProducts_priceAscBreaksTiesById() {
        val items = listOf(
            product(5, 200.0),
            product(2, 100.0),
            product(1, 200.0),
            product(4, 50.0)
        )

        val sorted = ProductRepository.sortProducts(items, ProductSortOption.PRICE_ASC)

        assertEquals(listOf(4, 2, 1, 5), sorted.map { it.id })
    }

    @Test
    fun sortProducts_priceDescBreaksTiesById() {
        val items = listOf(
            product(5, 200.0),
            product(2, 100.0),
            product(1, 200.0),
            product(4, 50.0)
        )

        val sorted = ProductRepository.sortProducts(items, ProductSortOption.PRICE_DESC)

        assertEquals(listOf(1, 5, 2, 4), sorted.map { it.id })
    }

    @Test
    fun sortProducts_handlesEmptyList() {
        assertTrue(ProductRepository.sortProducts(emptyList(), ProductSortOption.PRICE_ASC).isEmpty())
    }

    @Test
    fun firestoreSafeParsers_handleNumbersAndStringsWithoutThrowing() {
        assertEquals(12L, parseLongSafe(12L))
        assertEquals(12L, parseLongSafe(" 12 "))
        assertEquals(null, parseLongSafe("abc"))

        assertEquals(25000000.0, parseDoubleSafe(25000000L)!!, 0.1)
        assertEquals(25000000.0, parseDoubleSafe("25000000")!!, 0.1)
        assertEquals(null, parseDoubleSafe("invalid"))

        assertEquals(true, parseBooleanSafe(true))
        assertEquals(false, parseBooleanSafe("false"))
        assertEquals(null, parseBooleanSafe("unknown"))
    }
}

