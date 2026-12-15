package com.example.appbanhangdientu.model

data class AiProduct(
    val id: String,
    val name: String,
    val category: String, // Laptop, PC, Chuột, Bàn phím, Màn hình
    val price: Long,
    val specs: String,
    val tags: String // gaming, van-phong, do-hoa, mong-nhe
)
