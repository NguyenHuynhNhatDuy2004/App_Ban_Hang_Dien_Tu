package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.AdminDashboardStats
import com.google.firebase.firestore.ListenerRegistration

object AdminDashboardRepository {

    fun listenStats(

        onSuccess: (AdminDashboardStats) -> Unit,

        onError: (Exception) -> Unit

    ): List<ListenerRegistration> {

        var stats = AdminDashboardStats()

        var productsLoaded = false

        var ordersLoaded = false

        var usersLoaded = false

        var hasError = false

        fun publishStats() {

            if (productsLoaded &&
                ordersLoaded &&
                usersLoaded &&
                !hasError
            ) {

                onSuccess(stats)
            }
        }

        fun reportError(error: Exception) {

            if (!hasError) {

                hasError = true

                onError(error)
            }
        }

        // ==========================================
        // THỐNG KÊ SẢN PHẨM
        // ==========================================

        val productListener =
            FirebaseManager.products
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {

                        reportError(error)

                        return@addSnapshotListener
                    }

                    val products =
                        snapshot?.documents ?: emptyList()

                    val activeProducts =
                        products.count {

                            it.getBoolean("active") != false
                        }

                    stats = stats.copy(

                        totalProducts = activeProducts
                    )

                    productsLoaded = true

                    publishStats()
                }

        // ==========================================
        // THỐNG KÊ ĐƠN HÀNG VÀ DOANH THU
        // ==========================================

        val orderListener =
            FirebaseManager.orders
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {

                        reportError(error)

                        return@addSnapshotListener
                    }

                    val orders =
                        snapshot?.documents ?: emptyList()

                    val pendingOrders =
                        orders.count {

                            it.getString("status") ==
                                    "Chờ xử lý"
                        }

                    val completedOrders =
                        orders.count {

                            it.getString("status") ==
                                    "Hoàn thành"
                        }

                    val cancelledOrders =
                        orders.count {

                            it.getString("status") ==
                                    "Đã hủy"
                        }

                    val revenue =
                        orders.filter {

                            it.getString("status") ==
                                    "Hoàn thành" &&

                                    it.getString("paymentStatus") ==
                                    "Đã thanh toán"

                        }.sumOf {

                            it.getDouble("totalPrice") ?: 0.0
                        }

                    stats = stats.copy(

                        totalOrders = orders.size,

                        pendingOrders = pendingOrders,

                        completedOrders = completedOrders,

                        cancelledOrders = cancelledOrders,

                        totalRevenue = revenue
                    )

                    ordersLoaded = true

                    publishStats()
                }

        // ==========================================
        // THỐNG KÊ KHÁCH HÀNG
        // ==========================================

        val userListener =
            FirebaseManager.users
                .whereEqualTo("role", "customer")
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {

                        reportError(error)

                        return@addSnapshotListener
                    }

                    val customers =
                        snapshot?.documents ?: emptyList()

                    val lockedCustomers =
                        customers.count {

                            it.getBoolean("isLocked") == true
                        }

                    stats = stats.copy(

                        totalCustomers = customers.size,

                        lockedCustomers = lockedCustomers
                    )

                    usersLoaded = true

                    publishStats()
                }

        return listOf(

            productListener,

            orderListener,

            userListener
        )
    }
}