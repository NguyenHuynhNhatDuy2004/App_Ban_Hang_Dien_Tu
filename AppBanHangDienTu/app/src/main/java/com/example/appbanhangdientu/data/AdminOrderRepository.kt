package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.Order
import com.example.appbanhangdientu.model.AdminOrderItem
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Locale

object AdminOrderRepository {

    private val db =
        FirebaseFirestore.getInstance()

    private val orders =
        db.collection("orders")

    val statuses = listOf(

        "Chờ xử lý",

        "Đã xác nhận",

        "Đang giao hàng",

        "Hoàn thành",

        "Đã hủy"
    )

    // ==========================================
    // TRẠNG THÁI HỢP LỆ
    // ==========================================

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

    // ==========================================
    // CHUYỂN FIRESTORE SANG MODEL
    // ==========================================

    private fun mapOrder(
        document: DocumentSnapshot
    ): Order {

        val formatter =
            SimpleDateFormat(
                "dd/MM/yyyy HH:mm",
                Locale("vi", "VN")
            )

        val items =

            (document.get("items") as? List<*>)

                ?.mapNotNull { rawItem ->

                    val item = rawItem as? Map<*, *>
                        ?: return@mapNotNull null

                    AdminOrderItem(

                        productId =
                            (item["productId"] as? Number)
                                ?.toInt() ?: 0,

                        title =
                            item["title"]?.toString()
                                ?: "Sản phẩm",

                        price =
                            (item["price"] as? Number)
                                ?.toDouble() ?: 0.0,

                        quantity =
                            (item["quantity"] as? Number)
                                ?.toInt() ?: 0
                    )
                } ?: emptyList()

        return Order(

            id = document.id,

            userId =
                document.getString("userId") ?: "",

            customerName =
                document.getString("customerName") ?: "",

            customerPhone =
                document.getString("customerPhone") ?: "",

            address =
                document.getString("address") ?: "",

            orderDate =
                document.getTimestamp("createdAt")

                    ?.toDate()

                    ?.let { formatter.format(it) }

                    ?: "Chưa xác định",

            totalPrice =
                document.getDoubleSafe("totalPrice") ?: 0.0,

            subtotal =
                document.getDoubleSafe("subtotal") ?: 0.0,

            shippingFee =
                document.getDoubleSafe("shippingFee") ?: 0.0,

            status =
                document.getString("status")
                    ?: "Không xác định",

            paymentMethod =
                document.getString("paymentMethod")
                    ?: "COD",

            paymentStatus =
                document.getString("paymentStatus")
                    ?: "Chưa thanh toán",

            itemCount =
                document.getLongSafe("itemCount")
                    ?.toInt()
                    ?: items.sumOf { it.quantity },

            items = items,

            discountAmount =
                document.getDoubleSafe("discountAmount") ?: 0.0,

            voucherCode =
                document.getStringSafe("voucherCode") ?: ""
        )
    }

    // ==========================================
    // LẮNG NGHE DANH SÁCH ĐƠN HÀNG
    // ==========================================

    fun listenOrders(

        onSuccess: (List<Order>) -> Unit,

        onError: (Exception) -> Unit

    ): ListenerRegistration {

        return orders.addSnapshotListener {
                snapshot, error ->

            if (error != null) {

                onError(error)

                return@addSnapshotListener
            }

            val result = snapshot?.documents

                ?.sortedByDescending {

                    it.getTimestamp("createdAt")
                        ?.toDate()?.time ?: 0L
                }

                ?.map {

                    mapOrder(it)
                }

                ?: emptyList()

            onSuccess(result)
        }
    }    // ==========================================
    // CẬP NHẬT TRẠNG THÁI ĐƠN HÀNG
    // ==========================================

    fun updateStatus(

        orderId: String,

        newStatus: String,

        onSuccess: () -> Unit,

        onError: (Exception) -> Unit

    ) {

        if (orderId.isBlank() ||
            newStatus !in statuses
        ) {

            onError(
                IllegalArgumentException(
                    "Thông tin đơn hàng không hợp lệ"
                )
            )

            return
        }

        val ref = orders.document(orderId)

        db.runTransaction { transaction ->

            val document = transaction.get(ref)

            if (!document.exists()) {

                error("Đơn hàng không tồn tại")
            }

            val oldStatus =
                document.getString("status")
                    ?: error("Trạng thái không hợp lệ")

            if (newStatus !in nextStatuses(oldStatus)) {

                error(
                    "Trạng thái đơn hàng đã thay đổi " +
                            "hoặc không thể thực hiện thao tác này"
                )
            }

            val updates = mutableMapOf<String, Any>(

                "status" to newStatus
            )

            if (newStatus == "Hoàn thành") {

                val paymentMethod =
                    document.getString("paymentMethod")
                        ?: "COD"

                val paymentStatus =
                    document.getString("paymentStatus")
                        ?: "Chưa thanh toán"

                if (paymentMethod.equals(
                        "COD",
                        ignoreCase = true
                    )
                ) {

                    updates["paymentStatus"] =
                        "Đã thanh toán"

                } else if (
                    paymentStatus != "Đã thanh toán"
                ) {

                    error(
                        "Đơn hàng chưa được thanh toán"
                    )
                }
            }

            if (newStatus == "Đã hủy" &&

                document.getString("paymentStatus") ==
                "Đã thanh toán"

            ) {

                error(
                    "Không thể hủy đơn đã thanh toán " +
                            "khi chưa xử lý hoàn tiền"
                )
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