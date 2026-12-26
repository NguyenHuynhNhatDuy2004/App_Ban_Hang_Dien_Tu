package com.example.appbanhangdientu.model

data class PcBuild(
    val name: String,
    val components: List<Product>,
    val performance: Double = 0.0
) {

    val totalPrice: Double
        get() = components.sumOf { it.price }

    fun getComponent(category: String): Product? {

        return components.firstOrNull {
            it.category.equals(category, ignoreCase = true)
        }
    }
}