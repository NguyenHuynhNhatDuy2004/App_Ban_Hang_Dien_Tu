package com.example.appbanhangdientu.model

data class AdminProduct(

    val id: Int,

    val title: String,

    val category: String,

    val price: Double,

    val description: String,

    val imageName: String = "intro_logo",

    val imageResId: Int,

    val active: Boolean = true,

    val specifications: Map<String, String> =
        emptyMap()
)