package com.example.appbanhangdientu.model

data class AdminDashboardStats(

    val totalRevenue: Double = 0.0,

    val totalProducts: Int = 0,

    val totalOrders: Int = 0,

    val pendingOrders: Int = 0,

    val totalCustomers: Int = 0,

    val completedOrders: Int = 0,

    val cancelledOrders: Int = 0,

    val lockedCustomers: Int = 0
)