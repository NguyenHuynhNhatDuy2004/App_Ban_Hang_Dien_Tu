
package com.example.appbanhangdientu.data

import android.content.Context

object FirebaseSeeder {

    fun seedData(
        context: Context,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseManager.db

        val documents = mutableListOf<
                Pair<com.google.firebase.firestore.DocumentReference,
                        Map<String, Any?>>>()

        // Khoi tao danh muc
        MockData.categories
            .filter { it.title != "Tất cả" }
            .forEach { category ->

                val data = hashMapOf<String, Any?>(
                    "id" to category.id,
                    "title" to category.title
                )

                documents.add(
                    FirebaseManager.categories
                        .document(category.id.toString()) to data
                )
            }

        // Khoi tao san pham
        MockData.products.forEach { product ->

            val imageName = runCatching {
                context.resources.getResourceEntryName(
                    product.imageResId
                )
            }.getOrDefault("intro_logo")

            val data = hashMapOf<String, Any?>(
                "id" to product.id,
                "title" to product.title,
                "description" to product.description,
                "price" to product.price,
                "oldPrice" to product.oldPrice,
                "rating" to product.rating.toDouble(),
                "reviewCount" to product.reviewCount,
                "imageName" to imageName,
                "category" to product.category,
                "specifications" to product.specifications,
                "stock" to 50,
                "active" to true
            )

            documents.add(
                FirebaseManager.products
                    .document(product.id.toString()) to data
            )
        }

        // Chi tao du lieu chua ton tai
        db.runTransaction { transaction ->

            val missing = documents.filter {
                !transaction.get(it.first).exists()
            }

            missing.forEach {
                transaction.set(it.first, it.second)
            }

            Unit

        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener {
            onError(it)
        }
    }
}
