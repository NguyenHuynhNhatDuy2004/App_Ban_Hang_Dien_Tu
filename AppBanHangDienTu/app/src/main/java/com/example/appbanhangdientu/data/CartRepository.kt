package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.model.CartItem
import com.google.firebase.firestore.FieldValue

object CartRepository {

    private fun itemsCollection() =
        FirebaseManager.carts
            .document(
                FirebaseManager.currentUserId
                    ?: error("Chưa đăng nhập")
            )
            .collection("items")

    fun addProduct(
        productId: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        changeQuantity(productId, 1, onSuccess, onError)
    }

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
                    "updatedAt" to FieldValue.serverTimestamp()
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

                val cartItems = mutableListOf<CartItem>()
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
                                    CartItem(product, quantity)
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
