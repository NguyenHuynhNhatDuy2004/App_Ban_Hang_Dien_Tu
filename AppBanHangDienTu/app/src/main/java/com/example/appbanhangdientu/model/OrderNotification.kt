package com.example.appbanhangdientu.model

data class OrderNotification(
    val orderId: String,
    val title: String,
    val message: String,
    val status: String,
    val orderDate: String,
    val totalPrice: Double
)