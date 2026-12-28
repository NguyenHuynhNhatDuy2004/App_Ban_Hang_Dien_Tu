package com.example.appbanhangdientu.model

data class Voucher(
    val code: String = "",
    val description: String = "",
    val discountAmount: Double = 0.0,
    val discountPercent: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val minOrderValue: Double = 0.0,
    val active: Boolean = true
)
