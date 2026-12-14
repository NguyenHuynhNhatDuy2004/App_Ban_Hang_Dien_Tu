
package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.model.CartItem
import com.example.appbanhangdientu.model.PcBuild
import com.example.appbanhangdientu.buildquest.CompatibilityChecker
import com.google.firebase.firestore.FieldValue

object CartRepository {

    private fun itemsCollection() =
        FirebaseManager.carts
            .document(
                FirebaseManager.currentUserId
                    ?: error("Chưa đăng nhập")
            )
            .collection("items")

    // ==========================================
    // THÊM MỘT SẢN PHẨM
    // ==========================================

    fun addProduct(
        productId: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        changeQuantity(
            productId,
            1,
            onSuccess,
            onError
        )
    }

    // ==========================================
    // THÊM TOÀN BỘ CẤU HÌNH PC
    // ==========================================

    fun addBuildToCart(
        build: PcBuild,
        budget: Long,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (!FirebaseManager.isLoggedIn()) {
            onError(Exception("Vui lòng đăng nhập"))
            return
        }

        if (build.components.isEmpty()) {
            onError(Exception("Cấu hình không có linh kiện"))
            return
        }

        if (!CompatibilityChecker.isCompatible(build)) {
            onError(Exception("Cấu hình chưa tương thích"))
            return
        }

        if (build.totalPrice > budget) {
            onError(Exception("Cấu hình vượt ngân sách"))
            return
        }

        val quantities = build.components
            .groupingBy { it.id }
            .eachCount()

        val expectedProducts = build.components
            .associateBy { it.id }

        val cartCollection = itemsCollection()

        FirebaseManager.db.runTransaction { transaction ->

            val newQuantities =
                mutableMapOf<Int, Int>()

            var currentTotal = 0.0

            // Đọc toàn bộ dữ liệu trước khi ghi

            quantities.forEach { (productId, quantity) ->

                val productRef =
                    FirebaseManager.products
                        .document(productId.toString())

                val productDoc =
                    transaction.get(productRef)

                val expected =
                    expectedProducts.getValue(productId)

                if (!productDoc.exists() ||
                    productDoc.getBoolean("active") == false
                ) {
                    throw IllegalStateException(
                        "${expected.title} không còn kinh doanh"
                    )
                }

                val currentPrice =
                    productDoc.getDouble("price")
                        ?: throw IllegalStateException(
                            "Không tìm thấy giá sản phẩm"
                        )

                if (!currentPrice.isFinite() ||
                    currentPrice <= 0
                ) {
                    throw IllegalStateException(
                        "Giá sản phẩm không hợp lệ"
                    )
                }

                if (currentPrice != expected.price) {
                    throw IllegalStateException(
                        "Giá ${expected.title} đã thay đổi. " +
                                "Vui lòng tạo lại cấu hình."
                    )
                }

                val currentSpecs =
                    (productDoc.get("specifications")
                            as? Map<*, *>)
                        ?.entries
                        ?.associate {
                            it.key.toString() to
                                    it.value.toString()
                        } ?: emptyMap()

                if (currentSpecs != expected.specifications ||
                    productDoc.getString("category") !=
                    expected.category
                ) {
                    throw IllegalStateException(
                        "Thông số ${expected.title} đã thay đổi. " +
                                "Vui lòng tạo lại cấu hình."
                    )
                }

                currentTotal += currentPrice * quantity

                val cartRef =
                    cartCollection.document(
                        productId.toString()
                    )

                val cartDoc =
                    transaction.get(cartRef)

                val oldQuantity =
                    cartDoc.getLong("quantity") ?: 0L

                val newQuantity =
                    oldQuantity + quantity

                if (newQuantity !in 1L..99L) {

                    throw IllegalArgumentException(
                        "${expected.title}: " +
                                "số lượng tối đa là 99"
                    )
                }

                newQuantities[productId] =
                    newQuantity.toInt()
            }

            if (currentTotal > budget) {

                throw IllegalStateException(
                    "Tổng giá cấu hình vượt ngân sách"
                )
            }

            // Ghi tất cả linh kiện vào giỏ hàng

            newQuantities.forEach {
                    (productId, quantity) ->

                val cartRef =
                    cartCollection.document(
                        productId.toString()
                    )

                val data = hashMapOf(
                    "productId" to productId,
                    "quantity" to quantity,
                    "updatedAt" to
                            FieldValue.serverTimestamp()
                )

                transaction.set(cartRef, data)
            }

            Unit

        }.addOnSuccessListener {

            onSuccess()

        }.addOnFailureListener {

            onError(it)
        }
    }

    // ==========================================
    // THAY ĐỔI SỐ LƯỢNG
    // ==========================================

    fun changeQuantity(
        productId: Int,
        change: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (!FirebaseManager.isLoggedIn()) {
            onError(Exception("Vui lòng đăng nhập"))
            return
        }

        val ref = itemsCollection()
            .document(productId.toString())

        FirebaseManager.db.runTransaction { transaction ->

            val document = transaction.get(ref)

            val oldQuantity =
                document.getLong("quantity")?.toInt() ?: 0

            val newQuantity = oldQuantity + change

            if (newQuantity <= 0) {

                transaction.delete(ref)

            } else {

                if (newQuantity > 99) {
                    throw IllegalArgumentException(
                        "Số lượng tối đa là 99"
                    )
                }

                val data = hashMapOf(
                    "productId" to productId,
                    "quantity" to newQuantity,
                    "updatedAt" to
                            FieldValue.serverTimestamp()
                )

                transaction.set(ref, data)
            }

            Unit

        }.addOnSuccessListener {

            onSuccess()

        }.addOnFailureListener {

            onError(it)
        }
    }

    // ==========================================
    // XÓA SẢN PHẨM
    // ==========================================

    fun removeProduct(
        productId: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (!FirebaseManager.isLoggedIn()) {
            onError(Exception("Vui lòng đăng nhập"))
            return
        }

        itemsCollection()
            .document(productId.toString())
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener {
                onError(it)
            }
    }

    // ==========================================
    // TẢI DANH SÁCH GIỎ HÀNG
    // ==========================================

    fun loadCart(
        context: Context,
        onSuccess: (List<CartItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (!FirebaseManager.isLoggedIn()) {
            onError(Exception("Vui lòng đăng nhập"))
            return
        }

        itemsCollection().get()
            .addOnSuccessListener { snapshot ->

                val documents = snapshot.documents

                if (documents.isEmpty()) {
                    onSuccess(emptyList())
                    return@addOnSuccessListener
                }

                val cartItems =
                    mutableListOf<CartItem>()

                var remaining = documents.size
                var failed = false

                fun complete() {

                    remaining--

                    if (remaining == 0 && !failed) {

                        onSuccess(
                            cartItems.sortedBy {
                                it.product.id
                            }
                        )
                    }
                }

                documents.forEach { document ->

                    val productId =
                        document.getLong("productId")
                            ?.toInt() ?: 0

                    val quantity =
                        document.getLong("quantity")
                            ?.toInt() ?: 1

                    ProductRepository.getProductById(
                        context = context,
                        productId = productId,

                        onSuccess = { product ->

                            if (product != null) {

                                cartItems.add(
                                    CartItem(
                                        product,
                                        quantity
                                    )
                                )
                            }

                            complete()
                        },

                        onError = { error ->

                            if (!failed) {

                                failed = true

                                onError(error)
                            }

                            complete()
                        }
                    )
                }

            }.addOnFailureListener {

                onError(it)
            }
    }
}
