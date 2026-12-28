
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

        // Khởi tạo mã giảm giá (Voucher)
        val sampleVouchers = listOf(
            mapOf(
                "code" to "TECH2026",
                "description" to "Giảm 10% tối đa 500k cho đơn từ 1.000.000đ",
                "discountAmount" to 0.0,
                "discountPercent" to 10.0,
                "maxDiscount" to 500000.0,
                "minOrderValue" to 1000000.0,
                "active" to true
            ),
            mapOf(
                "code" to "FREESHIP",
                "description" to "Giảm 30.000đ phí vận chuyển cho đơn từ 200.000đ",
                "discountAmount" to 30000.0,
                "discountPercent" to 0.0,
                "maxDiscount" to 30000.0,
                "minOrderValue" to 200000.0,
                "active" to true
            ),
            mapOf(
                "code" to "GIAM50K",
                "description" to "Giảm trực tiếp 50.000đ cho đơn từ 500.000đ",
                "discountAmount" to 50000.0,
                "discountPercent" to 0.0,
                "maxDiscount" to 50000.0,
                "minOrderValue" to 500000.0,
                "active" to true
            )
        )

        sampleVouchers.forEach { voucherData ->
            val code = voucherData["code"] as String
            documents.add(
                db.collection("vouchers").document(code) to voucherData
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
