package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.CartItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object OrderRepository {

    private val db = FirebaseFirestore.getInstance()

    fun createOrder(
        customerName: String,
        customerPhone: String,
        address: String,
        cartItems: List<CartItem>,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {

        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            onError(Exception("Vui lòng đăng nhập"))
            return
        }

        if (cartItems.isEmpty()) {
            onError(Exception("Giỏ hàng đang trống"))
            return
        }

        val orderRef = db.collection("orders").document()

        val cartRef = db.collection("carts")
            .document(uid)
            .collection("items")

        db.runTransaction { transaction ->

            val orderItems = cartItems.map { item ->

                val productId = item.product.id

                val cartDocument = transaction.get(
                    cartRef.document(productId.toString())
                )

                val quantity = cartDocument
                    .getLong("quantity")?.toInt()
                    ?: throw IllegalStateException(
                        "Giỏ hàng đã thay đổi"
                    )

                if (quantity != item.quantity) {
                    throw IllegalStateException(
                        "Số lượng đã thay đổi. Vui lòng tải lại giỏ hàng."
                    )
                }

                val productDocument = transaction.get(
                    db.collection("products")
                        .document(productId.toString())
                )

                if (!productDocument.exists() ||
                    productDocument.getBoolean("active") == false
                ) {
                    throw IllegalStateException(
                        "Sản phẩm không còn khả dụng"
                    )
                }

                val price = productDocument.getDouble("price")
                    ?: throw IllegalStateException(
                        "Giá sản phẩm không hợp lệ"
                    )

                if (price != item.product.price || price < 0) {
                    throw IllegalStateException(
                        "Giá sản phẩm đã thay đổi. Vui lòng tải lại."
                    )
                }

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

            val subtotal = cartItems.sumOf {
                it.product.price * it.quantity
            }

            val shippingFee = 30000.0

            val totalPrice = subtotal + shippingFee

            val orderData = hashMapOf(
                "id" to orderRef.id,
                "userId" to uid,
                "customerName" to customerName,
                "customerPhone" to customerPhone,
                "address" to address,
                "subtotal" to subtotal,
                "shippingFee" to shippingFee,
                "totalPrice" to totalPrice,
                "itemCount" to cartItems.sumOf {
                    it.quantity
                },
                "paymentMethod" to "COD",
                "paymentStatus" to "Chưa thanh toán",
                "status" to "Chờ xử lý",
                "createdAt" to FieldValue.serverTimestamp(),
                "items" to orderItems
            )

            transaction.set(orderRef, orderData)

            cartItems.forEach { item ->

                transaction.delete(
                    cartRef.document(
                        item.product.id.toString()
                    )
                )
            }

            orderRef.id

        }.addOnSuccessListener { orderId ->

            onSuccess(orderId)

        }.addOnFailureListener {

            onError(it)
        }
    }
}