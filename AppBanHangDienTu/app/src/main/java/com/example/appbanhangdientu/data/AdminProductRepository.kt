package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.model.AdminProduct
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.UUID

object AdminProductRepository {

    private val db =
        FirebaseFirestore.getInstance()

    private val products =
        db.collection("products")

    private fun mapProduct(
        context: Context,
        document: DocumentSnapshot
    ): AdminProduct? {

        val id =
            document.getLongSafe("id")?.toInt()
                ?: document.id.toIntOrNull()
                ?: return null

        val imageName =
            document.getString("imageName")
                ?: "intro_logo"

        val imageResId =
            context.resources.getIdentifier(
                imageName,
                "drawable",
                context.packageName
            ).takeIf { it != 0 }
                ?: R.drawable.intro_logo

        val specifications =
            (document.get("specifications") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { entry ->

                    val key = entry.key as? String
                        ?: return@mapNotNull null

                    key to entry.value.toString()

                }?.toMap()
                ?: emptyMap()

        return AdminProduct(

            id = id,

            title =
                document.getString("title") ?: "",

            category =
                document.getString("category") ?: "",

            price =
                document.getDoubleSafe("price") ?: 0.0,

            description =
                document.getStringSafe("description") ?: "",

            imageName = imageName,

            imageResId = imageResId,

            active =
                document.getBooleanSafe("active") != false,

            specifications = specifications
        )
    }

    // ==========================================
    // DANH SÁCH TẤT CẢ SẢN PHẨM
    // ==========================================

    fun listenProducts(

        context: Context,

        onSuccess: (List<AdminProduct>) -> Unit,

        onError: (Exception) -> Unit

    ): ListenerRegistration {

        return products.addSnapshotListener {
                snapshot, error ->

            if (error != null) {

                onError(error)

                return@addSnapshotListener
            }

            val items = snapshot?.documents

                ?.mapNotNull {
                    mapProduct(context, it)
                }

                ?.sortedBy { it.id }

                ?: emptyList()

            onSuccess(items)
        }
    }

    // ==========================================
    // CHI TIẾT SẢN PHẨM
    // ==========================================

    fun getProductById(

        context: Context,

        productId: Int,

        onSuccess: (AdminProduct?) -> Unit,

        onError: (Exception) -> Unit

    ) {

        products.document(productId.toString())

            .get()

            .addOnSuccessListener { document ->

                val product =
                    if (document.exists()) {

                        mapProduct(context, document)

                    } else {

                        null
                    }

                onSuccess(product)
            }

            .addOnFailureListener {

                onError(it)
            }
    }    // ==========================================
    // LƯU SẢN PHẨM
    // ==========================================

    fun saveProduct(

        productId: Int?,

        title: String,

        category: String,

        price: Double,

        description: String,

        imageName: String,

        specifications: Map<String, String>,

        onSuccess: () -> Unit,

        onError: (Exception) -> Unit

    ) {

        if (title.isBlank() ||
            category.isBlank() ||
            description.isBlank() ||
            imageName.isBlank() ||
            !price.isFinite() ||
            price <= 0
        ) {

            onError(
                IllegalArgumentException(
                    "Thông tin sản phẩm không hợp lệ"
                )
            )

            return
        }

        val data = hashMapOf<String, Any>(

            "title" to title.trim(),

            "category" to category,

            "price" to price,

            "description" to description.trim(),

            "imageName" to imageName,

            "specifications" to specifications,

            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (productId != null) {

            products.document(productId.toString())

                .update(data)

                .addOnSuccessListener {

                    onSuccess()
                }

                .addOnFailureListener {

                    onError(it)
                }

        } else {

            val newId =
                UUID.randomUUID().hashCode()
                    .and(Int.MAX_VALUE)
                    .coerceAtLeast(1)

            val ref =
                products.document(newId.toString())

            data["id"] = newId

            data["rating"] = 0.0

            data["reviewCount"] = 0

            data["ratingTotal"] = 0

            data["active"] = true

            data["createdAt"] =
                FieldValue.serverTimestamp()

            db.runTransaction { transaction ->

                if (transaction.get(ref).exists()) {

                    error(
                        "Trùng mã sản phẩm. Vui lòng thử lại."
                    )
                }

                transaction.set(ref, data)

                Unit

            }.addOnSuccessListener {

                onSuccess()

            }.addOnFailureListener {

                onError(it)
            }
        }
    }

    // ==========================================
    // THAY ĐỔI TRẠNG THÁI KINH DOANH
    // ==========================================

    fun updateProductStatus(

        productId: Int,

        active: Boolean,

        onSuccess: () -> Unit,

        onError: (Exception) -> Unit

    ) {

        products.document(productId.toString())

            .update(

                mapOf(

                    "active" to active,

                    "updatedAt" to
                            FieldValue.serverTimestamp()
                )
            )

            .addOnSuccessListener {

                onSuccess()
            }

            .addOnFailureListener {

                onError(it)
            }
    }

    fun deleteProduct(

        productId: Int,

        onSuccess: () -> Unit,

        onError: (Exception) -> Unit

    ) {

        updateProductStatus(

            productId = productId,

            active = false,

            onSuccess = onSuccess,

            onError = onError
        )
    }
}