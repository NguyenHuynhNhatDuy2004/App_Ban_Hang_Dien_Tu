package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.Order
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Locale

object AdminOrderRepository {

    private val db = FirebaseFirestore.getInstance()
    private val orders = db.collection("orders")

    fun nextStatuses(status: String): List<String> {

        return when (status) {

            "Chờ xử lý" ->
                listOf("Đã xác nhận", "Đã hủy")

            "Đã xác nhận" ->
                listOf("Đang giao hàng", "Đã hủy")

            "Đang giao hàng" ->
                listOf("Hoàn thành")

            else -> emptyList()
        }
    }

    fun listenOrders(
        onSuccess: (List<Order>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return orders.addSnapshotListener { snapshot, error ->

            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }

            val formatter =
                SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

            val result = snapshot?.documents
                ?.sortedByDescending {
                    it.getTimestamp("createdAt")?.seconds ?: 0L
                }
                ?.map { document ->

                    Order(
                        id = document.id,

                        customerName =
                            document.getString("customerName") ?: "",

                        customerPhone =
                            document.getString("customerPhone") ?: "",

                        orderDate = document
                            .getTimestamp("createdAt")
                            ?.toDate()
                            ?.let { formatter.format(it) } ?: "",

                        totalPrice =
                            document.getDouble("totalPrice") ?: 0.0,

                        status =
                            document.getString("status") ?: "Chờ xử lý",

                        itemCount =
                            document.getLong("itemCount")?.toInt() ?: 0
                    )
                } ?: emptyList()

            onSuccess(result)
        }
    }

    fun updateStatus(
        orderId: String,
        newStatus: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        val ref = orders.document(orderId)

        db.runTransaction { transaction ->

            val document = transaction.get(ref)

            val oldStatus = document.getString("status")
                ?: error("Không tìm thấy đơn hàng")

            if (newStatus !in nextStatuses(oldStatus)) {
                error("Không thể chuyển sang trạng thái này")
            }

            val updates = mutableMapOf<String, Any>(
                "status" to newStatus
            )

            if (newStatus == "Hoàn thành") {
                updates["paymentStatus"] = "Đã thanh toán"
            }

            transaction.update(ref, updates)

            Unit

        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener {
            onError(it)
        }
    }
}
