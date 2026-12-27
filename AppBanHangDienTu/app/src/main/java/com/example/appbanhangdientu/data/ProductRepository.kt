package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.model.ProductSortOption
import com.example.appbanhangdientu.model.Category
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration

object ProductRepository {

    fun sortProducts(
        products: List<Product>,
        sortOption: ProductSortOption
    ): List<Product> {
        return when (sortOption) {
            ProductSortOption.DEFAULT -> products.sortedBy { it.id }
            ProductSortOption.PRICE_ASC ->
                products.sortedWith(compareBy<Product> { it.price }.thenBy { it.id })
            ProductSortOption.PRICE_DESC ->
                products.sortedWith(compareByDescending<Product> { it.price }.thenBy { it.id })
        }
    }

    private fun mapProduct(
        context: Context,
        document: DocumentSnapshot
    ): Product {

        val imageName =
            document.getStringSafe("imageName") ?: "intro_logo"

        val imageId = context.resources.getIdentifier(
            imageName,
            "drawable",
            context.packageName
        )

        val specifications =
            (document.get("specifications") as? Map<*, *>)
                ?.entries
                ?.associate {
                    it.key.toString() to it.value.toString()
                } ?: emptyMap()

        // Chỉ tính đánh giá thật: sản phẩm chưa có ratingTotal (số sao nhập sẵn) coi như chưa có đánh giá
        val ratingStats = ReviewRepository.readRatingStats(
            document.getLongSafe("ratingTotal"),
            document.getLongSafe("reviewCount")
        )

        return Product(
            id = document.getLongSafe("id")?.toInt()
                ?: document.id.toIntOrNull() ?: 0,

            title = document.getStringSafe("title") ?: "",

            description =
                document.getStringSafe("description") ?: "",

            price = document.getDoubleSafe("price") ?: 0.0,

            oldPrice = document.getDoubleSafe("oldPrice"),

            rating =
                ratingStats.average.toFloat(),

            reviewCount =
                ratingStats.reviewCount.toInt(),

            imageResId = if (imageId != 0) {
                imageId
            } else {
                R.drawable.intro_logo
            },

            category = document.getStringSafe("category") ?: "",

            specifications = specifications
        )
    }

    fun listenProducts(
        context: Context,
        onSuccess: (List<Product>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return FirebaseManager.products
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val products = snapshot?.documents
                    ?.filter {
                        it.getBooleanSafe("active") != false
                    }
                    ?.map {
                        mapProduct(context, it)
                    }
                    ?.sortedBy { it.id }
                    ?: emptyList()

                onSuccess(products)
            }
    }

    fun listenCategories(
        onSuccess: (List<Category>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return FirebaseManager.categories
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val categories = snapshot?.documents
                    ?.mapNotNull { document ->
                        val title = document.getStringSafe("title")?.trim().orEmpty()
                        if (title.isEmpty()) return@mapNotNull null

                        Category(
                            id = document.getLongSafe("id")?.toInt()
                                ?: document.id.toIntOrNull()
                                ?: 0,
                            title = title
                        )
                    }
                    ?.filterNot { it.title.equals("Tất cả", ignoreCase = true) }
                    ?.sortedBy { it.id }
                    ?: emptyList()

                val result = mutableListOf(
                    Category(1, "Tất cả")
                )

                result.addAll(categories)

                onSuccess(result)
            }
    }

    fun getProductById(
        context: Context,
        productId: Int,
        onSuccess: (Product?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        FirebaseManager.products
            .document(productId.toString())
            .get()
            .addOnSuccessListener { document ->

                if (document.exists() &&
                    document.getBooleanSafe("active") != false
                ) {
                    onSuccess(mapProduct(context, document))
                } else {
                    onSuccess(null)
                }

            }.addOnFailureListener {
                onError(it)
            }
    }
}
