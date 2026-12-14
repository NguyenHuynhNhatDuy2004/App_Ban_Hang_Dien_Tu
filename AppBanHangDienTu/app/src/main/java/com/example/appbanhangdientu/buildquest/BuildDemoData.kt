package com.example.appbanhangdientu.buildquest

import com.example.appbanhangdientu.model.PcBuild
import com.example.appbanhangdientu.model.Product
import java.text.NumberFormat
import java.util.Locale

object BuildDemoData {

    var products: List<Product> = emptyList()

    var builds: List<PcBuild> = emptyList()

    var selectedBuild: PcBuild? = null
        private set

    var budget: Long = 20000000L

    var purpose: String = "GENERAL"

    var priority: String = "BALANCED"

    var devices: List<String> = emptyList()

    fun clearResults() {

        products = emptyList()

        builds = emptyList()

        selectedBuild = null
    }

    fun selectBuild(index: Int): Boolean {

        val build = builds.getOrNull(index)
            ?: return false

        selectedBuild = build.copy(

            components = build.components.toList()
        )

        return true
    }

    fun replaceGpu(product: Product?): Boolean {

        val build = selectedBuild
            ?: return false

        if (product != null &&
            product.category != "GPU"
        ) {

            return false
        }

        val actualProduct = if (product != null) {

            products.firstOrNull {

                it.id == product.id &&
                        it.category == "GPU"

            } ?: return false

        } else {

            null
        }

        val components = build.components

            .filter { it.category != "GPU" }

            .toMutableList()

        if (actualProduct != null) {

            components.add(actualProduct)
        }

        val updated = build.copy(

            components = components,

            performance =

                BuildRecommendationEngine
                    .calculatePerformance(

                        components,

                        purpose
                    )
        )

        if (

            !updated.totalPrice.isFinite() ||

            updated.totalPrice > budget

        ) {

            return false
        }

        if (

            !CompatibilityChecker
                .isCompatible(updated)

        ) {

            return false
        }

        selectedBuild = updated

        return true
    }

    fun totalPrice(): Double {

        return selectedBuild?.totalPrice ?: 0.0
    }

    fun formatPrice(value: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(

                Locale.forLanguageTag("vi-VN")
            )

        formatter.maximumFractionDigits = 0

        return "${formatter.format(value)} VNĐ"
    }
}