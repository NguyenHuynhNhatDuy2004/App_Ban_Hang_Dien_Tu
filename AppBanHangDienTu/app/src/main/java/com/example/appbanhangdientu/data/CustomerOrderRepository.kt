package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.CustomerOrder
import com.example.appbanhangdientu.model.CustomerOrderItem
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Locale

object CustomerOrderRepository {

    private fun mapOrder(
        document: DocumentSnapshot
    ): CustomerOrder {

        val rawItems =
            document.get("items") as? List<*>
                ?: emptyList<Any>()

        val items = rawItems.mapNotNull { raw ->

            val item = raw as? Map<*, *>
                ?: return@mapNotNull null

            CustomerOrderItem(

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
        }

        val createdAt =
            document.getTimestamp("createdAt")
                ?.toDate()

        val formatter = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale("vi", "VN")
        )

        return CustomerOrder(

            id = document.id,

            userId =
                document.getString("userId") ?: "",

            customerName =
                document.getString("customerName") ?: "",

            customerPhone =
                document.getString("customerPhone") ?: "",

            address =
                document.getString("address") ?: "",

            subtotal =
                document.getDoubleSafe("subtotal") ?: 0.0,

            shippingFee =
                document.getDoubleSafe("shippingFee") ?: 0.0,

            totalPrice =
                document.getDoubleSafe("totalPrice") ?: 0.0,

            itemCount =
                document.getLongSafe("itemCount")?.toInt()
                    ?: items.sumOf { it.quantity },

            status =
                document.getString("status")
                    ?: "Chờ xử lý",

            paymentMethod =
                document.getString("paymentMethod")
                    ?: "COD",

            paymentStatus =
                document.getString("paymentStatus")
                    ?: "Chưa thanh toán",

            orderDate =
                createdAt?.let {
                    formatter.format(it)
                } ?: "Đang cập nhật",

            createdAtMillis =
                createdAt?.time ?: 0L,

            items = items,

            discountAmount =
                document.getDoubleSafe("discountAmount") ?: 0.0,

            voucherCode =
                document.getStringSafe("voucherCode") ?: ""
        )
    }

    // DANH SÁCH ĐƠN HÀNG

    fun listenOrders(

        onSuccess: (List<CustomerOrder>) -> Unit,

        onError: (Exception) -> Unit

    ): ListenerRegistration? {

        val uid = FirebaseManager.currentUserId

        if (uid == null) {

            onError(
                IllegalStateException(
                    "Vui lòng đăng nhập"
                )
            )

            return null
        }

        return FirebaseManager.orders
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    onError(error)

                    return@addSnapshotListener
                }

                val orders = snapshot?.documents
                    ?.map { mapOrder(it) }
                    ?.sortedByDescending {
                        it.createdAtMillis
                    }
                    ?: emptyList()

                onSuccess(orders)
            }
    }

    // CHI TIẾT ĐƠN HÀNG

    fun listenOrderDetail(

        orderId: String,

        onSuccess: (CustomerOrder) -> Unit,

        onError: (Exception) -> Unit

    ): ListenerRegistration? {

        val uid = FirebaseManager.currentUserId

        if (uid == null || orderId.isBlank()) {

            onError(
                IllegalStateException(
                    "Thông tin đơn hàng không hợp lệ"
                )
            )

            return null
        }

        return FirebaseManager.orders
            .document(orderId)
            .addSnapshotListener { document, error ->

                if (error != null) {

                    onError(error)

                    return@addSnapshotListener
                }

                if (document == null ||
                    !document.exists()
                ) {

                    onError(
                        IllegalStateException(
                            "Không tìm thấy đơn hàng"
                        )
                    )

                    return@addSnapshotListener
                }

                if (document.getString("userId") != uid) {

                    onError(
                        SecurityException(
                            "Bạn không có quyền xem đơn hàng này"
                        )
                    )

                    return@addSnapshotListener
                }

                onSuccess(mapOrder(document))
            }
    }
}