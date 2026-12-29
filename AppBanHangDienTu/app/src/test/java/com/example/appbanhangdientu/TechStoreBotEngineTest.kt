package com.example.appbanhangdientu

import com.example.appbanhangdientu.chatbot.BotConversationState
import com.example.appbanhangdientu.chatbot.BotStoreSnapshot
import com.example.appbanhangdientu.chatbot.ChatbotBubblePrefs
import com.example.appbanhangdientu.chatbot.TechStoreBotEngine
import com.example.appbanhangdientu.model.ChatActionType
import com.example.appbanhangdientu.model.CustomerOrder
import com.example.appbanhangdientu.model.CustomerOrderItem
import com.example.appbanhangdientu.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TechStoreBotEngineTest {

    private val sampleProducts = listOf(
        Product(
            id = 1,
            title = "iPhone 16 Pro Max 256GB",
            description = "Chip A18 Pro, camera chuyên nghiệp",
            price = 32_990_000.0,
            rating = 5.0f,
            reviewCount = 2,
            imageResId = 0,
            category = "Điện thoại",
            specifications = mapOf("RAM" to "8GB", "Bộ nhớ" to "256GB")
        ),
        Product(
            id = 2,
            title = "MacBook Pro 14 M3 Pro",
            description = "Laptop lập trình và đồ họa mạnh mẽ",
            price = 49_990_000.0,
            rating = 4.8f,
            reviewCount = 4,
            imageResId = 0,
            category = "Laptop",
            specifications = mapOf("CPU" to "Apple M3 Pro", "RAM" to "18GB")
        ),
        Product(
            id = 3,
            title = "Laptop Gaming Asus ROG RTX 4060",
            description = "Laptop gaming màn hình 144Hz",
            price = 28_500_000.0,
            rating = 0.0f,
            reviewCount = 0,
            imageResId = 0,
            category = "Laptop",
            specifications = mapOf("GPU" to "RTX 4060", "RAM" to "16GB")
        ),
        Product(
            id = 4,
            title = "Laptop Văn Phòng Acer Aspire",
            description = "Laptop mỏng nhẹ cho sinh viên học tập",
            price = 15_900_000.0,
            rating = 4.5f,
            reviewCount = 3,
            imageResId = 0,
            category = "Laptop",
            specifications = mapOf("CPU" to "Core i5", "RAM" to "16GB")
        ),
        Product(
            id = 5,
            title = "Tai nghe Sony WH-1000XM5",
            description = "Chống ồn chủ động cao cấp",
            price = 7_990_000.0,
            rating = 0.0f,
            reviewCount = 0,
            imageResId = 0,
            category = "Tai nghe"
        )
    )

    @Test
    fun parseBudgetRange_supportsVietnameseFormats() {
        val under = TechStoreBotEngine.parseBudgetRange("Laptop dưới 25 triệu")
        assertNull(under.minPrice)
        assertEquals(25_000_000.0, under.maxPrice!!, 1.0)

        val range = TechStoreBotEngine.parseBudgetRange("Từ 10 đến 20tr")
        assertEquals(10_000_000.0, range.minPrice!!, 1.0)
        assertEquals(20_000_000.0, range.maxPrice!!, 1.0)

        val approx = TechStoreBotEngine.parseBudgetRange("tầm 30 củ")
        assertEquals(22_500_000.0, approx.minPrice!!, 1.0)
        assertEquals(34_500_000.0, approx.maxPrice!!, 1.0)

        val kUnit = TechStoreBotEngine.parseBudgetRange("phụ kiện dưới 500k")
        assertEquals(500_000.0, kUnit.maxPrice!!, 1.0)
    }

    @Test
    fun reply_filtersByCategoryAndBudget() {
        val snapshot = BotStoreSnapshot(products = sampleProducts)
        val reply = TechStoreBotEngine.reply("Laptop dưới 30 triệu", snapshot, BotConversationState())

        assertEquals(2, reply.products.size)
        assertTrue(reply.products.all { it.category == "Laptop" && it.price <= 30_000_000.0 })
        assertEquals(listOf(4, 3), reply.products.map { it.id })
    }

    @Test
    fun reply_ranksTopRatedProductsWithRealReviewsFirst() {
        val snapshot = BotStoreSnapshot(products = sampleProducts)
        val reply = TechStoreBotEngine.reply("Sản phẩm đánh giá cao nhất", snapshot, BotConversationState())

        assertEquals(listOf(1, 2, 4), reply.products.map { it.id })
    }

    @Test
    fun reply_answersOrdersAndProvidesOpenOrdersAction() {
        val completedOrder = CustomerOrder(
            id = "abc12345xyz9",
            status = "Hoàn thành",
            totalPrice = 49_990_000.0,
            orderDate = "15/12/2026",
            createdAtMillis = 1000L,
            items = listOf(CustomerOrderItem(productId = 2, title = "MacBook Pro 14 M3 Pro", price = 49_990_000.0, quantity = 1))
        )
        val shippingOrder = CustomerOrder(
            id = "order_2026_ab12cd34",
            status = "Đang giao hàng",
            totalPrice = 7_990_000.0,
            orderDate = "29/12/2026",
            createdAtMillis = 2000L,
            items = listOf(CustomerOrderItem(productId = 5, title = "Tai nghe Sony WH-1000XM5", price = 7_990_000.0, quantity = 1))
        )
        val snapshot = BotStoreSnapshot(
            products = sampleProducts,
            orders = listOf(completedOrder, shippingOrder)
        )
        val reply = TechStoreBotEngine.reply("Kiểm tra đơn hàng của tôi", snapshot, BotConversationState())

        assertTrue(reply.text.contains("Đang giao hàng: 1"))
        assertTrue(reply.text.contains("Hoàn thành: 1"))
        assertTrue(reply.text.contains("#AB12CD34"))
        assertEquals(listOf(ChatActionType.OPEN_ORDERS), reply.actions.map { it.type })
    }

    @Test
    fun reply_handlesCurrentProductContextAndFollowUpCheaper() {
        val snapshot = BotStoreSnapshot(products = sampleProducts, currentProductId = 2)
        val first = TechStoreBotEngine.reply("Thông số máy này", snapshot, BotConversationState())
        assertTrue(first.text.contains("MacBook Pro 14 M3 Pro"))
        assertTrue(first.text.contains("Apple M3 Pro"))

        val second = TechStoreBotEngine.reply("Tìm máy rẻ hơn máy này", snapshot, first.nextState)
        assertEquals(listOf(3, 4), second.products.map { it.id })
    }

    @Test
    fun reply_comparesTwoProductsFromPreviousTurn() {
        val snapshot = BotStoreSnapshot(products = sampleProducts)
        val turn1 = TechStoreBotEngine.reply("Laptop dưới 35 triệu", snapshot, BotConversationState())
        val turn2 = TechStoreBotEngine.reply("So sánh 2 máy trên", snapshot, turn1.nextState)

        assertEquals(2, turn2.products.size)
        assertTrue(turn2.text.contains("Chênh lệch giá"))
    }

    @Test
    fun reply_strictBudgetFallsBackToClosestCheapest() {
        val snapshot = BotStoreSnapshot(products = sampleProducts)
        val reply = TechStoreBotEngine.reply("Laptop dưới 5 triệu", snapshot, BotConversationState())

        assertTrue(reply.text.contains("chưa có sản phẩm nào"))
        assertTrue(reply.products.isNotEmpty())
        assertEquals(4, reply.products.first().id)
    }

    @Test
    fun bubblePlacement_defaultsRightMiddleAndSnapsNearestEdge() {
        val initial = ChatbotBubblePrefs.resolveSavedPosition(
            snappedRight = true,
            yRatio = 0.5f,
            parentWidth = 1080,
            parentHeight = 2400,
            bubbleWidth = 150,
            bubbleHeight = 150,
            edgeMarginPx = 30f,
            topSafeInsetPx = 100f,
            bottomSafeInsetPx = 100f
        )
        assertTrue(initial.snappedRight)
        assertEquals(900f, initial.x, 0.1f)
        assertEquals(1125f, initial.y, 0.1f)

        val snappedLeft = ChatbotBubblePrefs.computeSnappedPosition(
            rawX = 200f,
            rawY = 10f,
            parentWidth = 1080,
            parentHeight = 2400,
            bubbleWidth = 150,
            bubbleHeight = 150,
            edgeMarginPx = 30f,
            topSafeInsetPx = 100f,
            bottomSafeInsetPx = 100f
        )
        assertFalse(snappedLeft.snappedRight)
        assertEquals(30f, snappedLeft.x, 0.1f)
        assertEquals(130f, snappedLeft.y, 0.1f)
    }
}

