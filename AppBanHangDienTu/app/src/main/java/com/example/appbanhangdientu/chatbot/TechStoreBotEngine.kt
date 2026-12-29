package com.example.appbanhangdientu.chatbot

import com.example.appbanhangdientu.model.CartItem
import com.example.appbanhangdientu.model.ChatAction
import com.example.appbanhangdientu.model.ChatActionType
import com.example.appbanhangdientu.model.CustomerOrder
import com.example.appbanhangdientu.model.Product
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

data class BotStoreSnapshot(
    val products: List<Product> = emptyList(),
    val orders: List<CustomerOrder> = emptyList(),
    val cartItems: List<CartItem> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val currentProductId: Int? = null
)

data class BotConversationState(
    val lastSuggestedProductIds: List<Int> = emptyList(),
    val lastCategoryQuery: String? = null,
    val lastMaxPrice: Double? = null
)

data class BudgetRange(
    val minPrice: Double? = null,
    val maxPrice: Double? = null
) {
    val isEmpty: Boolean get() = minPrice == null && maxPrice == null
}

data class BotReply(
    val text: String,
    val products: List<Product> = emptyList(),
    val actions: List<ChatAction> = emptyList(),
    val nextState: BotConversationState = BotConversationState()
)

object TechStoreBotEngine {

    private val priceFormatter: DecimalFormat
        get() = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US)).apply {
            decimalFormatSymbols = DecimalFormatSymbols(Locale.US).apply {
                groupingSeparator = '.'
            }
        }

    fun formatVnd(amount: Double): String = "${priceFormatter.format(amount.toLong())}₫"

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("đ", "d")
            .replace("Đ", "d")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Tách khoảng ngân sách tiếng Việt tự nhiên:
     * "dưới 25 triệu", "< 20tr", "từ 10 đến 25 triệu", "tầm 30 củ", "500k", "trên 15tr".
     */
    fun parseBudgetRange(rawText: String): BudgetRange {
        val q = normalize(rawText)

        // 1) "tu A den/toi/- B"
        val rangeRegex = Regex(
            "(?:tu\\s+)?(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|cu|m|nghin|ngan|k)?\\s*(?:den|toi|-)\\s*(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|cu|m|nghin|ngan|k)?"
        )
        rangeRegex.find(q)?.let { match ->
            val firstRaw = match.groupValues[1]
            val firstUnit = match.groupValues[2]
            val secondRaw = match.groupValues[3]
            val secondUnit = match.groupValues[4]
            val unitA = firstUnit.ifBlank { secondUnit }
            val unitB = secondUnit.ifBlank { firstUnit }
            val a = parseMoneyValue(firstRaw, unitA)
            val b = parseMoneyValue(secondRaw, unitB)
            if (a != null && b != null && (unitA.isNotBlank() || unitB.isNotBlank() || a >= 100_000.0 || b >= 100_000.0)) {
                return BudgetRange(minPrice = minOf(a, b), maxPrice = maxOf(a, b))
            }
        }

        // 2) "duoi / <= / < / nho hon / toi da / khong qua X"
        val maxRegex = Regex(
            "(?:duoi|nho hon|it hon|toi da|khong qua|<=|<)\\s*(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|cu|m|nghin|ngan|k)?"
        )
        maxRegex.find(q)?.let { match ->
            val value = parseMoneyValue(match.groupValues[1], match.groupValues[2])
            if (value != null) return BudgetRange(maxPrice = value)
        }

        // 3) "tren / >= / > / lon hon / tu X"
        val minRegex = Regex(
            "(?:tren|lon hon|hon|>=|>|tu)\\s*(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|cu|m|nghin|ngan|k)?"
        )
        minRegex.find(q)?.let { match ->
            val unit = match.groupValues[2]
            val value = parseMoneyValue(match.groupValues[1], unit)
            if (value != null && (unit.isNotBlank() || value >= 100_000.0)) {
                return BudgetRange(minPrice = value)
            }
        }

        // 4) "tam / khoang / quanh / gan X" hoặc số tiền kèm đơn vị rõ ràng ("laptop 25tr")
        val approxRegex = Regex(
            "(?:tam|khoang|quanh|gan)?\\s*(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|cu|nghin|ngan|k)\\b"
        )
        approxRegex.find(q)?.let { match ->
            val value = parseMoneyValue(match.groupValues[1], match.groupValues[2])
            if (value != null) {
                return BudgetRange(minPrice = value * 0.75, maxPrice = value * 1.15)
            }
        }

        return BudgetRange()
    }

    private fun parseMoneyValue(numText: String, unit: String): Double? {
        val cleaned = if (unit.isBlank() && numText.count { it == '.' || it == ',' } >= 2) {
            numText.replace(".", "").replace(",", "")
        } else {
            numText.replace(',', '.')
        }
        val base = cleaned.toDoubleOrNull() ?: return null
        val multiplier = when (unit) {
            "trieu", "tr", "cu", "m" -> 1_000_000.0
            "nghin", "ngan", "k" -> 1_000.0
            else -> if (base < 1000.0) 1_000_000.0 else 1.0
        }
        return base * multiplier
    }

    fun buildWelcomeMessage(snapshot: BotStoreSnapshot): BotReply {
        val current = snapshot.currentProductId?.let { id ->
            snapshot.products.firstOrNull { it.id == id }
        }
        val text = if (current != null) {
            "Xin chào! Mình là Trợ lý TechStore. Bạn đang xem ${current.title} (${formatVnd(current.price)}). " +
                "Bạn có thể hỏi thông số, đánh giá, máy rẻ hơn/tương tự, hoặc tìm sản phẩm theo ngân sách bất kỳ nhé!"
        } else {
            val countNote = if (snapshot.products.isNotEmpty()) {
                " Cửa hàng hiện có ${snapshot.products.size} sản phẩm đang bán."
            } else {
                ""
            }
            "Xin chào! Mình là Trợ lý TechStore.$countNote " +
                "Mình có thể tư vấn sản phẩm theo ngân sách & nhu cầu, so sánh 2 máy, hoặc kiểm tra đơn hàng, giỏ hàng và danh sách yêu thích cho bạn."
        }
        return BotReply(text = text)
    }

    fun reply(
        userMessage: String,
        snapshot: BotStoreSnapshot,
        state: BotConversationState
    ): BotReply {
        val q = normalize(userMessage)
        if (q.isBlank()) {
            return BotReply(
                text = "Bạn hãy nhập câu hỏi nhé, ví dụ: \"Laptop dưới 35 triệu\" hoặc \"Kiểm tra đơn hàng của tôi\".",
                nextState = state
            )
        }

        val currentProduct = snapshot.currentProductId?.let { id ->
            snapshot.products.firstOrNull { it.id == id }
        }

        // 1) Chào hỏi / giới thiệu
        if (isGreetingOnly(q)) {
            return buildWelcomeMessage(snapshot).copy(nextState = state)
        }

        // 2) Tra cứu đơn hàng cá nhân
        if (containsAny(q, listOf("don hang", "don cua toi", "don cua minh", "giao chua", "trang thai don", "lich su mua"))) {
            return handleOrdersQuery(snapshot, state)
        }

        // 3) Tra cứu giỏ hàng
        if (containsAny(q, listOf("gio hang", "trong gio"))) {
            return handleCartQuery(snapshot, state)
        }

        // 4) Tra cứu sản phẩm yêu thích
        if (containsAny(q, listOf("yeu thich", "tha tim", "da luu"))) {
            return handleFavoritesQuery(snapshot, state)
        }

        // 5) Build PC / Build Quest
        if (containsAny(q, listOf("build pc", "build quest", "lap pc", "tu van pc", "cau hinh pc", "tuong thich linh kien"))) {
            return handleBuildPcQuery(q, snapshot, state)
        }

        // 6) So sánh 2 sản phẩm
        if (containsAny(q, listOf("so sanh", "khac nhau", "chon cai nao", "nen mua cai nao"))) {
            return handleCompareQuery(q, snapshot, state, currentProduct)
        }

        // 7) Hỏi về sản phẩm đang xem (ngữ cảnh DetailActivity)
        if (currentProduct != null && isAskingAboutCurrentProduct(q)) {
            return handleCurrentProductQuery(q, currentProduct, snapshot, state)
        }

        // 8) Hướng dẫn tính năng / chính sách cửa hàng
        if (containsAny(q, listOf("doi mat khau", "mat khau", "thanh toan", "cod", "giao hang", "phi ship", "bao hanh", "cach danh gia", "viet danh gia"))) {
            return handlePolicyOrGuideQuery(q, state)
        }

        // 9) Câu hỏi tiếp nối theo ngữ cảnh ("rẻ hơn", "đắt hơn", "tương tự")
        if (containsAny(q, listOf("re hon", "thap hon", "dat hon", "cao hon", "tuong tu", "giong vay"))) {
            handleFollowUpQuery(q, snapshot, state, currentProduct)?.let { return it }
        }

        // 10) Tìm kiếm / Tư vấn sản phẩm theo danh mục, nhu cầu, ngân sách, đánh giá
        return handleProductSearch(q, snapshot, state)
    }

    private fun isGreetingOnly(q: String): Boolean {
        val greetings = listOf("xin chao", "chao", "hello", "hi", "hey", "alo", "ban la ai", "giup duoc gi", "tro giup", "help")
        return greetings.any { q == it || (q.length <= 24 && q.startsWith("$it ")) }
    }

    private fun isAskingAboutCurrentProduct(q: String): Boolean {
        val refs = listOf("may nay", "san pham nay", "con nay", "chiec nay", "sp nay", "cai nay")
        return containsAny(q, refs)
    }

    private fun handleOrdersQuery(snapshot: BotStoreSnapshot, state: BotConversationState): BotReply {
        val orders = snapshot.orders
        if (orders.isEmpty()) {
            return BotReply(
                text = "Hiện tài khoản của bạn chưa có đơn hàng nào. Bạn muốn mình gợi ý sản phẩm nổi bật để chọn mua không?",
                actions = listOf(ChatAction("Xem Đơn hàng của tôi", ChatActionType.OPEN_ORDERS)),
                nextState = state
            )
        }

        val latest = orders.maxByOrNull { it.createdAtMillis } ?: orders.first()
        val pendingCount = orders.count { it.status.equals("Chờ xử lý", ignoreCase = true) }
        val confirmedCount = orders.count { it.status.equals("Đã xác nhận", ignoreCase = true) }
        val shippingCount = orders.count {
            it.status.equals("Đang giao hàng", ignoreCase = true) ||
                it.status.equals("Đang giao", ignoreCase = true)
        }
        val completedCount = orders.count { it.status.equals("Hoàn thành", ignoreCase = true) }

        val firstItems = latest.items.take(2).joinToString(", ") { "${it.title} (x${it.quantity})" }
        val moreSuffix = if (latest.items.size > 2) " và ${latest.items.size - 2} sản phẩm khác" else ""
        val shortOrderId = latest.id.takeLast(8).uppercase(Locale.ROOT)

        val text = buildString {
            append("Bạn hiện có ${orders.size} đơn hàng ")
            append("(Chờ xử lý: $pendingCount, Đã xác nhận: $confirmedCount, Đang giao hàng: $shippingCount, Hoàn thành: $completedCount).\n")
            append("• Đơn gần nhất: #$shortOrderId — Trạng thái: ${latest.status}\n")
            append("• Tổng tiền: ${formatVnd(latest.totalPrice)}")
            if (latest.orderDate.isNotBlank()) append(" (${latest.orderDate})")
            if (firstItems.isNotBlank()) append("\n• Sản phẩm: $firstItems$moreSuffix")
        }

        return BotReply(
            text = text,
            actions = listOf(ChatAction("Mở Đơn hàng của tôi", ChatActionType.OPEN_ORDERS)),
            nextState = state
        )
    }

    private fun handleCartQuery(snapshot: BotStoreSnapshot, state: BotConversationState): BotReply {
        val items = snapshot.cartItems
        if (items.isEmpty()) {
            return BotReply(
                text = "Giỏ hàng của bạn hiện đang trống. Bạn hãy cho mình biết nhu cầu hoặc ngân sách để mình tìm sản phẩm giúp nhé!",
                actions = listOf(ChatAction("Mở Giỏ hàng", ChatActionType.OPEN_CART)),
                nextState = state
            )
        }

        val totalQty = items.sumOf { it.quantity }
        val totalPrice = items.sumOf { it.product.price * it.quantity }
        val lines = items.take(3).joinToString("\n") {
            "• ${it.product.title} ×${it.quantity} (${formatVnd(it.product.price * it.quantity)})"
        }
        val extra = if (items.size > 3) "\n... và ${items.size - 3} sản phẩm khác." else ""

        return BotReply(
            text = "Giỏ hàng hiện có $totalQty sản phẩm, tạm tính ${formatVnd(totalPrice)}:\n$lines$extra",
            products = items.take(3).map { it.product },
            actions = listOf(ChatAction("Đi tới Giỏ hàng", ChatActionType.OPEN_CART)),
            nextState = state.copy(lastSuggestedProductIds = items.take(3).map { it.product.id })
        )
    }

    private fun handleFavoritesQuery(snapshot: BotStoreSnapshot, state: BotConversationState): BotReply {
        val favorites = snapshot.products.filter { it.id in snapshot.favoriteIds }
        if (favorites.isEmpty()) {
            return BotReply(
                text = "Bạn chưa lưu sản phẩm yêu thích nào. Bạn có thể bấm biểu tượng trái tim trên sản phẩm để lưu lại nhé!",
                actions = listOf(ChatAction("Mở Yêu thích", ChatActionType.OPEN_FAVORITES)),
                nextState = state
            )
        }

        return BotReply(
            text = "Bạn đang lưu ${favorites.size} sản phẩm yêu thích. Dưới đây là những máy nổi bật trong danh sách của bạn:",
            products = favorites.take(3),
            actions = listOf(ChatAction("Mở Danh sách yêu thích", ChatActionType.OPEN_FAVORITES)),
            nextState = state.copy(lastSuggestedProductIds = favorites.take(3).map { it.id })
        )
    }

    private fun handleBuildPcQuery(
        q: String,
        snapshot: BotStoreSnapshot,
        state: BotConversationState
    ): BotReply {
        val budget = parseBudgetRange(q)
        val pcComponents = snapshot.products.filter { product ->
            val cat = normalize(product.category)
            cat in setOf("cpu", "gpu", "ram", "ssd", "mainboard", "psu", "case", "man hinh", "linh kien", "pc") ||
                containsAny(normalize(product.title), listOf("rtx", "ryzen", "intel core", "ssd", "ram", "mainboard"))
        }.filter { p ->
            (budget.minPrice == null || p.price >= budget.minPrice) &&
                (budget.maxPrice == null || p.price <= budget.maxPrice)
        }.take(3)

        val text = buildString {
            append("TechStore có công cụ Build Quest giúp bạn chọn nhu cầu (Gaming, Đồ họa, Văn phòng...), nhập ngân sách và tự động kiểm tra tương thích linh kiện trước khi thêm cả bộ vào giỏ hàng.")
            if (pcComponents.isNotEmpty()) {
                append("\nMột số linh kiện nổi bật hiện có tại cửa hàng:")
            }
        }

        return BotReply(
            text = text,
            products = pcComponents,
            actions = listOf(ChatAction("Mở Build Quest PC", ChatActionType.OPEN_BUILD_QUEST)),
            nextState = state.copy(lastSuggestedProductIds = pcComponents.map { it.id })
        )
    }

    private fun handleCurrentProductQuery(
        q: String,
        product: Product,
        snapshot: BotStoreSnapshot,
        state: BotConversationState
    ): BotReply {
        // Nếu người dùng hỏi máy rẻ hơn / tương tự máy này
        if (containsAny(q, listOf("re hon", "tuong tu", "thay the", "khac"))) {
            return handleFollowUpQuery(q, snapshot, state, product) ?: describeProduct(product, q, state)
        }
        return describeProduct(product, q, state)
    }

    private fun describeProduct(
        product: Product,
        q: String,
        state: BotConversationState
    ): BotReply {
        val ratingLine = if (product.reviewCount > 0) {
            "Đánh giá thật: ${String.format(Locale.US, "%.1f", product.rating)}★ (${product.reviewCount} lượt đánh giá)"
        } else {
            "Chưa có đánh giá thật từ người mua"
        }
        val specsText = product.specifications.entries.take(4).joinToString("\n") { (k, v) ->
            "• $k: $v"
        }
        val usageNote = when {
            containsAny(q, listOf("game", "gaming")) ->
                "\nGợi ý: Bạn nên xem kỹ mục CPU/GPU/RAM bên dưới; với game nặng ưu tiên máy có card rời (RTX/RX) hoặc chip cao cấp."
            containsAny(q, listOf("lap trinh", "code", "hoc tap", "sinh vien")) ->
                "\nGợi ý: Cho lập trình và học tập, máy RAM từ 16GB và ổ SSD sẽ cho trải nghiệm mượt và bền hơn."
            else -> ""
        }

        val text = buildString {
            append("${product.title} — Giá: ${formatVnd(product.price)}\n")
            append("• Danh mục: ${product.category}\n")
            append("• $ratingLine")
            if (specsText.isNotBlank()) {
                append("\nThông số nổi bật:\n$specsText")
            } else if (product.description.isNotBlank()) {
                append("\nMô tả: ${product.description.take(180)}")
            }
            append(usageNote)
        }

        return BotReply(
            text = text,
            products = listOf(product),
            nextState = state.copy(
                lastSuggestedProductIds = listOf(product.id),
                lastCategoryQuery = product.category
            )
        )
    }

    private fun handleCompareQuery(
        q: String,
        snapshot: BotStoreSnapshot,
        state: BotConversationState,
        currentProduct: Product?
    ): BotReply {
        val matched = findMentionedProducts(q, snapshot.products).toMutableList()
        if (matched.size < 2 && currentProduct != null && matched.none { it.id == currentProduct.id }) {
            matched.add(0, currentProduct)
        }
        if (matched.size < 2) {
            val fromHistory = state.lastSuggestedProductIds.mapNotNull { id ->
                snapshot.products.firstOrNull { it.id == id }
            }
            for (p in fromHistory) {
                if (matched.none { it.id == p.id }) matched.add(p)
                if (matched.size >= 2) break
            }
        }
        if (matched.size < 2) {
            return BotReply(
                text = "Để so sánh, bạn hãy nêu tên 2 sản phẩm (ví dụ: \"So sánh iPhone 16 Pro Max và MacBook Pro\") hoặc tìm 1 danh sách trước rồi nhắn \"So sánh 2 máy trên\" nhé.",
                nextState = state
            )
        }

        val p1 = matched[0]
        val p2 = matched[1]
        val priceDiff = abs(p1.price - p2.price)
        val cheaper = if (p1.price <= p2.price) p1 else p2
        val r1 = if (p1.reviewCount > 0) "${String.format(Locale.US, "%.1f", p1.rating)}★ (${p1.reviewCount})" else "Chưa có"
        val r2 = if (p2.reviewCount > 0) "${String.format(Locale.US, "%.1f", p2.rating)}★ (${p2.reviewCount})" else "Chưa có"

        val commonKeys = (p1.specifications.keys + p2.specifications.keys).distinct().take(3)
        val specLines = commonKeys.joinToString("\n") { key ->
            val v1 = p1.specifications[key] ?: "—"
            val v2 = p2.specifications[key] ?: "—"
            "• $key: $v1  vs  $v2"
        }

        val text = buildString {
            append("So sánh nhanh 2 sản phẩm:\n")
            append("1) ${p1.title}: ${formatVnd(p1.price)} • Đánh giá: $r1\n")
            append("2) ${p2.title}: ${formatVnd(p2.price)} • Đánh giá: $r2\n")
            append("• Chênh lệch giá: ${formatVnd(priceDiff)} (${cheaper.title} tiết kiệm hơn)")
            if (specLines.isNotBlank()) {
                append("\nThông số chính:\n$specLines")
            }
        }

        return BotReply(
            text = text,
            products = listOf(p1, p2),
            nextState = state.copy(lastSuggestedProductIds = listOf(p1.id, p2.id))
        )
    }

    private fun handlePolicyOrGuideQuery(q: String, state: BotConversationState): BotReply {
        return when {
            containsAny(q, listOf("doi mat khau", "mat khau")) -> BotReply(
                text = "Để đổi mật khẩu: bạn vào mục Cá nhân → bấm nút \"Đổi mật khẩu\" ngay cạnh \"Chỉnh sửa thông tin\". Nhập mật khẩu hiện tại và mật khẩu mới (tối thiểu 8 ký tự), sau khi đổi xong hệ thống sẽ tự đăng xuất để bạn đăng nhập lại an toàn.",
                actions = listOf(ChatAction("Mở Hồ sơ cá nhân", ChatActionType.OPEN_PROFILE)),
                nextState = state
            )
            containsAny(q, listOf("danh gia", "binh luan")) -> BotReply(
                text = "Khách hàng đã mua sản phẩm và có đơn hàng ở trạng thái \"Hoàn thành\" có thể viết, sửa hoặc xóa đánh giá trực tiếp trong Chi tiết đơn hàng hoặc trang Chi tiết sản phẩm.",
                actions = listOf(ChatAction("Xem Đơn hàng của tôi", ChatActionType.OPEN_ORDERS)),
                nextState = state
            )
            else -> BotReply(
                text = "TechStore hỗ trợ thanh toán khi nhận hàng (COD), theo dõi trạng thái đơn hàng theo thời gian thực (Chờ xử lý → Đã xác nhận → Đang giao hàng → Hoàn thành) và tự động gửi thông báo khi đơn cập nhật.",
                actions = listOf(ChatAction("Xem Đơn hàng của tôi", ChatActionType.OPEN_ORDERS)),
                nextState = state
            )
        }
    }

    private fun handleFollowUpQuery(
        q: String,
        snapshot: BotStoreSnapshot,
        state: BotConversationState,
        currentProduct: Product?
    ): BotReply? {
        val anchor = currentProduct
            ?: state.lastSuggestedProductIds.firstOrNull()?.let { id ->
                snapshot.products.firstOrNull { it.id == id }
            }
            ?: return null

        val sameCategory = snapshot.products.filter {
            it.id != anchor.id && it.category.equals(anchor.category, ignoreCase = true)
        }
        val pool = sameCategory.ifEmpty { snapshot.products.filter { it.id != anchor.id } }

        val candidates = when {
            containsAny(q, listOf("re hon", "thap hon")) ->
                pool.filter { it.price < anchor.price }.sortedByDescending { it.price }
            containsAny(q, listOf("dat hon", "cao hon")) ->
                pool.filter { it.price > anchor.price }.sortedBy { it.price }
            else ->
                pool.sortedBy { abs(it.price - anchor.price) }
        }.take(3)

        if (candidates.isEmpty()) {
            val dir = if (containsAny(q, listOf("re hon", "thap hon"))) "rẻ hơn" else "phù hợp hơn"
            return BotReply(
                text = "Hiện trong danh mục ${anchor.category} chưa có sản phẩm nào $dir ${anchor.title} (${formatVnd(anchor.price)}).",
                nextState = state
            )
        }

        val label = when {
            containsAny(q, listOf("re hon", "thap hon")) -> "rẻ hơn"
            containsAny(q, listOf("dat hon", "cao hon")) -> "cao cấp hơn"
            else -> "tương tự"
        }

        return BotReply(
            text = "Các lựa chọn $label ${anchor.title} (${formatVnd(anchor.price)}) mà bạn có thể cân nhắc:",
            products = candidates,
            nextState = state.copy(
                lastSuggestedProductIds = candidates.map { it.id },
                lastCategoryQuery = anchor.category
            )
        )
    }

    private fun handleProductSearch(
        q: String,
        snapshot: BotStoreSnapshot,
        state: BotConversationState
    ): BotReply {
        val allProducts = snapshot.products
        if (allProducts.isEmpty()) {
            return BotReply(
                text = "Dữ liệu sản phẩm đang được tải từ cửa hàng, bạn vui lòng thử gửi lại sau vài giây nhé.",
                nextState = state
            )
        }

        val budget = parseBudgetRange(q)
        val wantsTopRated = containsAny(q, listOf("danh gia cao", "nhieu sao", "tot nhat", "uy tin", "review tot", "noi bat"))
        val wantsCheapest = containsAny(q, listOf("re nhat", "gia re", "tiet kiem", "thap nhat"))
        val wantsMostExpensive = containsAny(q, listOf("dat nhat", "cao cap nhat", "xin nhat", "flagship"))

        val detectedCategory = detectCategory(q, allProducts)
        val useCaseKeywords = detectUseCaseKeywords(q)
        val mentionedProducts = findMentionedProducts(q, allProducts)

        // Nếu người dùng gõ đúng tên 1 sản phẩm cụ thể và không có điều kiện lọc ngân sách/so sánh
        if (mentionedProducts.size == 1 && budget.isEmpty && !wantsCheapest && !wantsMostExpensive && !wantsTopRated && useCaseKeywords.isEmpty()) {
            return describeProduct(mentionedProducts.first(), q, state)
        }

        var filtered = allProducts
        if (detectedCategory != null) {
            val catMatches = filtered.filter { normalize(it.category) == normalize(detectedCategory) }
            if (catMatches.isNotEmpty()) filtered = catMatches
        }

        val afterCategory = filtered

        if (!budget.isEmpty) {
            filtered = filtered.filter { p ->
                (budget.minPrice == null || p.price >= budget.minPrice) &&
                    (budget.maxPrice == null || p.price <= budget.maxPrice)
            }
        }

        val searchTerms = extractContentTokens(q, detectedCategory)
        val scored = filtered.map { product ->
            val blob = normalize(
                product.title + " " + product.category + " " + product.description + " " +
                    product.specifications.entries.joinToString(" ") { "${it.key} ${it.value}" }
            )
            var score = 0
            for (term in searchTerms) {
                if (normalize(product.title).contains(term)) score += 6
                else if (blob.contains(term)) score += 3
            }
            for (kw in useCaseKeywords) {
                if (blob.contains(kw)) score += 4
            }
            if (product.reviewCount > 0) score += product.rating.toInt()
            product to score
        }

        val ranked = when {
            wantsTopRated -> scored.sortedWith(
                compareByDescending<Pair<Product, Int>> { it.first.reviewCount > 0 }
                    .thenByDescending { it.first.rating }
                    .thenByDescending { it.first.reviewCount }
                    .thenByDescending { it.second }
            )
            wantsCheapest -> scored.sortedWith(
                compareBy<Pair<Product, Int>> { it.first.price }
                    .thenByDescending { it.second }
            )
            wantsMostExpensive -> scored.sortedWith(
                compareByDescending<Pair<Product, Int>> { it.first.price }
                    .thenByDescending { it.second }
            )
            searchTerms.isNotEmpty() || useCaseKeywords.isNotEmpty() -> {
                val positive = scored.filter { it.second > 0 }
                (if (positive.isNotEmpty()) positive else scored).sortedWith(
                    compareByDescending<Pair<Product, Int>> { it.second }
                        .thenByDescending { it.first.reviewCount > 0 }
                        .thenByDescending { it.first.rating }
                        .thenBy { it.first.price }
                )
            }
            !budget.isEmpty || detectedCategory != null -> scored.sortedWith(
                compareByDescending<Pair<Product, Int>> { it.first.reviewCount > 0 }
                    .thenByDescending { it.first.rating }
                    .thenBy { it.first.price }
            )
            else -> emptyList()
        }

        // Trường hợp không có sản phẩm nào khớp ngân sách quá chặt
        if (ranked.isEmpty() && !budget.isEmpty) {
            val fallback = afterCategory.sortedBy { it.price }.take(3)
            val budgetLabel = formatBudgetLabel(budget)
            val catLabel = detectedCategory?.let { " trong danh mục $it" } ?: ""
            return BotReply(
                text = "Hiện chưa có sản phẩm nào$catLabel khớp mức $budgetLabel. Dưới đây là những lựa chọn giá tốt gần nhất để bạn tham khảo:",
                products = fallback,
                nextState = state.copy(
                    lastSuggestedProductIds = fallback.map { it.id },
                    lastCategoryQuery = detectedCategory ?: state.lastCategoryQuery,
                    lastMaxPrice = budget.maxPrice
                )
            )
        }

        // Không nhận diện được ý định tìm sản phẩm cụ thể
        if (ranked.isEmpty()) {
            val categories = allProducts.map { it.category }.filter { it.isNotBlank() }.distinct().take(6)
            val catSummary = if (categories.isNotEmpty()) " (${categories.joinToString(", ")})" else ""
            return BotReply(
                text = "Mình chưa rõ sản phẩm bạn đang tìm. Bạn có thể hỏi theo danh mục$catSummary, ngân sách (vd: \"Laptop dưới 30 triệu\"), \"Sản phẩm đánh giá cao nhất\", hoặc \"Kiểm tra đơn hàng của tôi\" nhé!",
                nextState = state
            )
        }

        val topProducts = ranked.take(3).map { it.first }
        val summaryHeader = buildSearchHeader(
            detectedCategory = detectedCategory,
            budget = budget,
            wantsTopRated = wantsTopRated,
            wantsCheapest = wantsCheapest,
            wantsMostExpensive = wantsMostExpensive,
            count = topProducts.size
        )

        return BotReply(
            text = summaryHeader,
            products = topProducts,
            nextState = state.copy(
                lastSuggestedProductIds = topProducts.map { it.id },
                lastCategoryQuery = detectedCategory ?: topProducts.firstOrNull()?.category,
                lastMaxPrice = budget.maxPrice
            )
        )
    }

    private fun buildSearchHeader(
        detectedCategory: String?,
        budget: BudgetRange,
        wantsTopRated: Boolean,
        wantsCheapest: Boolean,
        wantsMostExpensive: Boolean,
        count: Int
    ): String {
        val parts = mutableListOf<String>()
        if (detectedCategory != null) parts.add("danh mục $detectedCategory")
        if (!budget.isEmpty) parts.add(formatBudgetLabel(budget))
        when {
            wantsTopRated -> parts.add("được đánh giá cao nhất")
            wantsCheapest -> parts.add("giá tiết kiệm nhất")
            wantsMostExpensive -> parts.add("phân khúc cao cấp nhất")
        }
        val criteria = if (parts.isNotEmpty()) " (${parts.joinToString(", ")})" else ""
        return "Mình tìm thấy $count gợi ý phù hợp$criteria. Bạn có thể bấm xem chi tiết hoặc thêm thẳng vào giỏ hàng bên dưới:"
    }

    private fun formatBudgetLabel(budget: BudgetRange): String = when {
        budget.minPrice != null && budget.maxPrice != null ->
            "từ ${formatVnd(budget.minPrice)} đến ${formatVnd(budget.maxPrice)}"
        budget.maxPrice != null -> "dưới ${formatVnd(budget.maxPrice)}"
        budget.minPrice != null -> "từ ${formatVnd(budget.minPrice)} trở lên"
        else -> ""
    }

    private fun detectCategory(q: String, products: List<Product>): String? {
        val availableCategories = products.map { it.category }.filter { it.isNotBlank() }.distinct()
        // Khớp trực tiếp tên danh mục thực tế trong Firestore
        availableCategories.firstOrNull { cat -> q.contains(normalize(cat)) }?.let { return it }

        val synonymToCategoryHints = listOf(
            listOf("dien thoai", "iphone", "samsung", "smartphone", "dt") to listOf("dien thoai", "phone"),
            listOf("laptop", "macbook", "may tinh xach tay", "notebook") to listOf("laptop"),
            listOf("tai nghe", "airpods", "headphone", "earbud") to listOf("tai nghe", "am thanh", "phu kien"),
            listOf("man hinh", "monitor") to listOf("man hinh"),
            listOf("ban phim", "keyboard") to listOf("ban phim", "phu kien"),
            listOf("chuot", "mouse") to listOf("chuot", "phu kien"),
            listOf("card man hinh", "vga", "gpu", "rtx") to listOf("gpu", "vga", "card"),
            listOf("chip", "cpu", "ryzen", "core i") to listOf("cpu"),
            listOf("ram") to listOf("ram"),
            listOf("ssd", "o cung") to listOf("ssd", "o cung"),
            listOf("nguon", "psu") to listOf("psu", "nguon"),
            listOf("mainboard", "bo mach") to listOf("mainboard")
        )

        for ((triggers, hints) in synonymToCategoryHints) {
            if (containsAny(q, triggers)) {
                val matched = availableCategories.firstOrNull { cat ->
                    val normCat = normalize(cat)
                    hints.any { normCat.contains(it) }
                }
                if (matched != null) return matched
            }
        }
        return null
    }

    private fun detectUseCaseKeywords(q: String): List<String> {
        val result = mutableListOf<String>()
        if (containsAny(q, listOf("gaming", "choi game", "game"))) {
            result.addAll(listOf("gaming", "rtx", "rx", "144hz", "165hz", "ryzen", "i7", "i9", "gpu"))
        }
        if (containsAny(q, listOf("lap trinh", "code", "dev", "sinh vien", "hoc tap"))) {
            result.addAll(listOf("laptop", "macbook", "16gb", "ssd", "i5", "i7", "m3", "pro"))
        }
        if (containsAny(q, listOf("do hoa", "thiet ke", "dung phim", "edit", "render"))) {
            result.addAll(listOf("rtx", "pro", "m3", "32gb", "16gb", "oled", "4k", "gpu"))
        }
        if (containsAny(q, listOf("van phong", "mong nhe", "pin trau"))) {
            result.addAll(listOf("air", "ultrabook", "van phong", "ssd", "i5", "pin"))
        }
        return result.distinct()
    }

    private fun findMentionedProducts(q: String, products: List<Product>): List<Product> {
        val scored = products.mapNotNull { product ->
            val normTitle = normalize(product.title)
            if (normTitle.isBlank()) return@mapNotNull null
            if (q.contains(normTitle)) {
                product to 100
            } else {
                val titleTokens = normTitle.split(" ").filter { it.length >= 2 }
                val hits = titleTokens.count { token -> q.contains(token) }
                if (hits >= 2 && hits * 100 / titleTokens.size >= 40) {
                    product to (hits * 10)
                } else {
                    null
                }
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }

    private fun extractContentTokens(q: String, detectedCategory: String?): List<String> {
        val stopWords = setOf(
            "toi", "minh", "ban", "muon", "mua", "tim", "goi", "y", "tu", "van", "cho", "giup",
            "san", "pham", "may", "cai", "con", "nao", "co", "khong", "duoi", "tren", "den",
            "tam", "khoang", "gia", "trieu", "tr", "cu", "nghin", "ngan", "k", "vnd", "dong",
            "re", "dat", "nhat", "tot", "cao", "cap", "danh", "sao", "nhieu", "de", "va", "voi",
            "cua", "o", "tai", "la", "gi", "xem", "hay", "mot", "vai", "nhung", "cac", "nhe", "a"
        )
        val catTokens = detectedCategory?.let { normalize(it).split(" ").toSet() } ?: emptySet()
        return q.split(Regex("[^a-z0-9]+"))
            .filter { token ->
                token.length >= 2 &&
                    token !in stopWords &&
                    token !in catTokens &&
                    !token.all { it.isDigit() }
            }
            .distinct()
    }

    private fun containsAny(text: String, phrases: List<String>): Boolean =
        phrases.any { text.contains(it) }
}
