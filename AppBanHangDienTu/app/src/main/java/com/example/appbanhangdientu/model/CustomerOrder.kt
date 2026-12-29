package com.example.appbanhangdientu.model

data class CustomerOrderItem(
    val productId: Int = 0,
    val title: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0
) {
    val totalPrice: Double
        get() = price * quantity
}

data class CustomerOrder(
    val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    val subtotal: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalPrice: Double = 0.0,
    val itemCount: Int = 0,
    val status: String = "",
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val orderDate: String = "",
    val createdAtMillis: Long = 0L,
    val items: List<CustomerOrderItem> = emptyList(),
    val discountAmount: Double = 0.0,
    val voucherCode: String = ""
)