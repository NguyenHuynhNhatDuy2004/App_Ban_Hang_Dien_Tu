
package com.example.appbanhangdientu.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import java.util.UUID

object AdminProductRepository {

    private val db = FirebaseFirestore.getInstance()
    private val products = db.collection("products")

    fun saveProduct(
        productId: Int?,
        title: String,
        category: String,
        price: Double,
        description: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        if (productId != null) {

            products.document(productId.toString())
                .update(
                    mapOf(
                        "title" to title,
                        "category" to category,
                        "price" to price,
                        "description" to description,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .addOnSuccessListener { onSuccess() }
                .addOnFailureListener { onError(it) }

        } else {

            val newId = UUID.randomUUID().hashCode()
                .and(Int.MAX_VALUE)

            val ref = products.document(newId.toString())

            db.runTransaction { transaction ->

                if (transaction.get(ref).exists()) {
                    error("Trùng mã sản phẩm. Vui lòng thử lại.")
                }

                transaction.set(
                    ref,
                    hashMapOf(
                        "id" to newId,
                        "title" to title,
                        "category" to category,
                        "price" to price,
                        "description" to description,
                        "imageName" to "intro_logo",
                        "rating" to 0.0,
                        "reviewCount" to 0,
                        "active" to true,
                        "specifications" to emptyMap<String, String>(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                Unit

            }.addOnSuccessListener {
                onSuccess()
            }.addOnFailureListener {
                onError(it)
            }
        }
    }

    fun deleteProduct(
        productId: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        products.document(productId.toString())
            .update("active", false)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it) }
    }
}
