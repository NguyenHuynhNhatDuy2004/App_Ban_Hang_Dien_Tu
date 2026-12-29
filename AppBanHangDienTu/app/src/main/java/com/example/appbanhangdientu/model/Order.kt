package com.example.appbanhangdientu.model

data class AdminOrderItem(

    val productId: Int,

    val title: String,

    val price: Double,

    val quantity: Int

) {

    val totalPrice: Double

        get() = price * quantity
}

data class Order(

    val id: String,

    val customerName: String,

    val customerPhone: String,

    val orderDate: String,

    val totalPrice: Double,

    var status: String,

    val itemCount: Int,

    val userId: String = "",

    val address: String = "",

    val subtotal: Double = 0.0,

    val shippingFee: Double = 0.0,

    val paymentMethod: String = "COD",

    val paymentStatus: String = "Chưa thanh toán",

    val items: List<AdminOrderItem> = emptyList(),

    val discountAmount: Double = 0.0,

    val voucherCode: String = ""
)