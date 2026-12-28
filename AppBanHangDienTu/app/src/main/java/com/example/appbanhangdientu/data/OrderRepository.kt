
package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.CartItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object OrderRepository {

    private val db =
        FirebaseFirestore.getInstance()

    const val SHIPPING_FEE = 30000.0

    fun createOrder(
        customerName: String,
        customerPhone: String,
        address: String,
        cartItems: List<CartItem>,
        voucherCode: String? = null,
        discountAmount: Double = 0.0,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit,
        fromCart: Boolean = true
    ) {

        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid

        if (uid == null) {

            onError(
                Exception("Vui lòng đăng nhập")
            )

            return
        }

        if (customerName.isBlank()) {

            onError(
                Exception("Tên người nhận không hợp lệ")
            )

            return
        }

        if (!customerPhone.matches(
                Regex("^0[0-9]{9}$")
            )
        ) {

            onError(
                Exception("Số điện thoại không hợp lệ")
            )

            return
        }

        if (address.isBlank()) {

            onError(
                Exception("Địa chỉ không hợp lệ")
            )

            return
        }

        if (cartItems.isEmpty()) {

            onError(
                Exception("Không có sản phẩm đặt mua")
            )

            return
        }

        if (!fromCart &&
            (cartItems.size != 1 ||
                    cartItems.first().quantity != 1)
        ) {

            onError(
                Exception("Dữ liệu mua ngay không hợp lệ")
            )

            return
        }

        if (cartItems.any {
                it.quantity !in 1..99
            }
        ) {

            onError(
                Exception("Số lượng sản phẩm không hợp lệ")
            )

            return
        }

        if (cartItems.map { it.product.id }
                .distinct().size != cartItems.size
        ) {

            onError(
                Exception("Danh sách sản phẩm bị trùng")
            )

            return
        }

        val orderRef =
            db.collection("orders").document()

        val cartRef =
            db.collection("carts")
                .document(uid)
                .collection("items")

        db.runTransaction { transaction ->

            var subtotal = 0.0

            // ==================================
            // ĐỌC VÀ KIỂM TRA SẢN PHẨM
            // ==================================

            val orderItems = cartItems.map { item ->

                val productId = item.product.id

                var quantity = item.quantity

                // Chỉ kiểm tra giỏ hàng khi
                // khách hàng mua qua giỏ

                if (fromCart) {

                    val cartDocument =
                        transaction.get(
                            cartRef.document(
                                productId.toString()
                            )
                        )

                    quantity =
                        cartDocument.getLong("quantity")
                            ?.toInt()
                            ?: throw IllegalStateException(
                                "Giỏ hàng đã thay đổi"
                            )

                    if (quantity != item.quantity) {

                        throw IllegalStateException(
                            "Số lượng đã thay đổi. " +
                                    "Vui lòng tải lại giỏ hàng."
                        )
                    }
                }

                if (quantity !in 1..99) {

                    throw IllegalStateException(
                        "Số lượng không hợp lệ"
                    )
                }

                val productDocument =
                    transaction.get(
                        db.collection("products")
                            .document(
                                productId.toString()
                            )
                    )

                if (!productDocument.exists() ||
                    productDocument.getBoolean(
                        "active"
                    ) == false
                ) {

                    throw IllegalStateException(
                        "${item.product.title} " +
                                "không còn kinh doanh"
                    )
                }

                val price =
                    productDocument.getDouble("price")
                        ?: throw IllegalStateException(
                            "Giá sản phẩm không hợp lệ"
                        )

                if (!price.isFinite() || price <= 0) {

                    throw IllegalStateException(
                        "Giá sản phẩm không hợp lệ"
                    )
                }

                if (price != item.product.price) {

                    throw IllegalStateException(
                        "Giá ${item.product.title} " +
                                "đã thay đổi. Vui lòng tải lại."
                    )
                }

                subtotal += price * quantity

                hashMapOf(

                    "productId" to productId,

                    "title" to (
                            productDocument.getString("title")
                                ?: item.product.title
                            ),

                    "price" to price,

                    "quantity" to quantity
                )
            }

            // ==================================
            // TÍNH TỔNG TIỀN
            // ==================================

            val finalTotal = (subtotal + SHIPPING_FEE - discountAmount).coerceAtLeast(0.0)

            // ==================================
            // DỮ LIỆU ĐƠN HÀNG
            // ==================================

            val orderData = hashMapOf(

                "id" to orderRef.id,

                "userId" to uid,

                "customerName" to customerName.trim(),

                "customerPhone" to customerPhone,

                "address" to address.trim(),

                "subtotal" to subtotal,

                "shippingFee" to SHIPPING_FEE,

                "discountAmount" to discountAmount,

                "voucherCode" to (voucherCode ?: ""),

                "totalPrice" to finalTotal,

                "itemCount" to cartItems.sumOf {
                    it.quantity
                },

                "paymentMethod" to "COD",

                "paymentStatus" to "Chưa thanh toán",

                "status" to "Chờ xử lý",

                "createdAt" to
                        FieldValue.serverTimestamp(),

                "items" to orderItems
            )

            // ==================================
            // TẠO ĐƠN HÀNG
            // ==================================

            transaction.set(
                orderRef,
                orderData
            )

            // ==================================
            // XÓA SẢN PHẨM ĐÃ MUA KHỎI GIỎ
            // ==================================

            if (fromCart) {

                cartItems.forEach { item ->

                    transaction.delete(
                        cartRef.document(
                            item.product.id.toString()
                        )
                    )
                }
            }

            orderRef.id

        }.addOnSuccessListener { orderId ->

            onSuccess(orderId)

        }.addOnFailureListener { error ->

            onError(error)
        }
    }
}
