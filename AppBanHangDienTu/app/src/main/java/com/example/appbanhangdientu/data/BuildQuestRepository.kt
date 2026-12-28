
package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.model.Product
import com.google.firebase.firestore.Source

object BuildQuestRepository {

    private val componentCategories = setOf(
        "CPU",
        "Mainboard",
        "RAM",
        "GPU",
        "SSD",
        "PSU",
        "Case",
        "Màn hình",
        "Bàn phím",
        "Chuột"
    )

    fun loadComponents(
        context: Context,
        onSuccess: (List<Product>) -> Unit,
        onError: (Exception) -> Unit
    ) {

        FirebaseManager.products
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->

                val products = snapshot.documents

                    .filter { document ->

                        document.getBoolean("active") != false &&
                                document.getString("category") in
                                componentCategories
                    }

                    .mapNotNull { document ->

                        val id = document.getLongSafe("id")
                            ?.toInt()
                            ?: document.id.toIntOrNull()
                            ?: return@mapNotNull null

                        val price = document.getDoubleSafe("price")
                            ?: return@mapNotNull null

                        if (!price.isFinite() || price <= 0) {
                            return@mapNotNull null
                        }

                        val imageName =
                            document.getString("imageName")
                                ?: "intro_logo"

                        val imageId =
                            context.resources.getIdentifier(
                                imageName,
                                "drawable",
                                context.packageName
                            )

                        val specs =
                            (document.get("specifications")
                                    as? Map<*, *>)
                                ?.entries
                                ?.associate {
                                    it.key.toString() to
                                            it.value.toString()
                                } ?: emptyMap()

                        Product(
                            id = id,

                            title =
                                document.getString("title") ?: "",

                            description =
                                document.getString("description")
                                    ?: "",

                            price = price,

                            oldPrice =
                                document.getDoubleSafe("oldPrice"),

                            rating =
                                ReviewRepository.readRatingStats(
                                    document.getLongSafe("ratingTotal"),
                                    document.getLongSafe("reviewCount")
                                ).average.toFloat(),

                            reviewCount =
                                ReviewRepository.readRatingStats(
                                    document.getLongSafe("ratingTotal"),
                                    document.getLongSafe("reviewCount")
                                ).reviewCount.toInt(),

                            imageResId = if (imageId != 0) {
                                imageId
                            } else {
                                R.drawable.intro_logo
                            },

                            category =
                                document.getString("category")
                                    ?: "",

                            specifications = specs
                        )
                    }

                onSuccess(products)

            }.addOnFailureListener {

                onError(it)
            }
    }
}
