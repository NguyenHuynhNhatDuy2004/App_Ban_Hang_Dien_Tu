
package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.OrderNotification
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Locale

object NotificationRepository {

    fun listenNotifications(
        onSuccess: (List<OrderNotification>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration? {

        val uid = FirebaseManager.currentUserId

        if (uid == null) {

            onError(Exception("Vui lòng đăng nhập"))

            return null
        }

        return FirebaseManager.orders
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    onError(error)

                    return@addSnapshotListener
                }

                val formatter = SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale("vi", "VN")
                )

                val notifications = snapshot?.documents
                    ?.sortedByDescending {

                        it.getTimestamp("createdAt")
                            ?.seconds ?: 0L
                    }
                    ?.map { document ->

                        val orderId = document.id

                        val status =
                            document.getString("status")
                                ?: "Chờ xử lý"

                        val shortId =
                            orderId.takeLast(8).uppercase()

                        val title = when (status) {

                            "Chờ xử lý" ->
                                "Đặt hàng thành công"

                            "Đã xác nhận" ->
                                "Đơn hàng đã được xác nhận"

                            "Đang giao hàng" ->
                                "Đơn hàng đang giao"

                            "Hoàn thành" ->
                                "Giao hàng thành công"

                            "Đã hủy" ->
                                "Đơn hàng đã bị hủy"

                            else ->
                                "Cập nhật đơn hàng"
                        }

                        val message = when (status) {

                            "Chờ xử lý" ->
                                "Đơn hàng #$shortId đã được tạo " +
                                        "và đang chờ người bán xác nhận."

                            "Đã xác nhận" ->
                                "Đơn hàng #$shortId đã được " +
                                        "xác nhận và đang chuẩn bị hàng."

                            "Đang giao hàng" ->
                                "Đơn hàng #$shortId đang được " +
                                        "vận chuyển đến địa chỉ của bạn."

                            "Hoàn thành" ->
                                "Đơn hàng #$shortId đã hoàn thành. " +
                                        "Cảm ơn bạn đã mua sắm tại TechStore!"

                            "Đã hủy" ->
                                "Đơn hàng #$shortId đã bị hủy. " +
                                        "Vui lòng liên hệ cửa hàng nếu cần hỗ trợ."

                            else ->
                                "Đơn hàng #$shortId có trạng thái: $status"
                        }

                        val orderDate = document
                            .getTimestamp("createdAt")
                            ?.toDate()
                            ?.let { formatter.format(it) }
                            ?: ""

                        OrderNotification(
                            orderId = orderId,
                            title = title,
                            message = message,
                            status = status,
                            orderDate = orderDate,
                            totalPrice =
                                document.getDouble("totalPrice")
                                    ?: 0.0
                        )

                    } ?: emptyList()

                onSuccess(notifications)
            }
    }
}
