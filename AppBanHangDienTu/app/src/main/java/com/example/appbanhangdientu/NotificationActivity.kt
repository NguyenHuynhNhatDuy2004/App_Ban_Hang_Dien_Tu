
package com.example.appbanhangdientu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.NotificationRepository
import com.example.appbanhangdientu.databinding.ActivityNotificationBinding
import com.example.appbanhangdientu.databinding.ItemOrderNotificationBinding
import com.example.appbanhangdientu.model.OrderNotification
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class NotificationActivity : BaseActivity() {

    private lateinit var binding:
            ActivityNotificationBinding

    private var notificationListener:
            ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityNotificationBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        setupBottomNavigation()
    }

    override fun onStart() {

        super.onStart()

        loadNotifications()
    }

    override fun onStop() {

        notificationListener?.remove()

        notificationListener = null

        super.onStop()
    }

    // ==========================================
    // TẢI THÔNG BÁO FIREBASE
    // ==========================================

    private fun loadNotifications() {

        notificationListener?.remove()

        binding.progressBar.visibility =
            View.VISIBLE

        binding.emptyTxt.visibility =
            View.GONE

        binding.notificationContainer.removeAllViews()

        notificationListener =
            NotificationRepository.listenNotifications(

                onSuccess = { notifications ->

                    binding.progressBar.visibility =
                        View.GONE

                    displayNotifications(notifications)
                },

                onError = { error ->

                    binding.progressBar.visibility =
                        View.GONE

                    binding.notificationContainer
                        .removeAllViews()

                    binding.emptyTxt.visibility =
                        View.VISIBLE

                    binding.emptyTxt.text =
                        "Không thể tải thông báo.\n" +
                                (error.message ?: "")
                }
            )
    }

    // ==========================================
    // HIỂN THỊ THÔNG BÁO
    // ==========================================

    private fun displayNotifications(
        notifications: List<OrderNotification>
    ) {

        binding.notificationContainer.removeAllViews()

        if (notifications.isEmpty()) {

            binding.emptyTxt.visibility =
                View.VISIBLE

            binding.emptyTxt.text =
                "Bạn chưa có thông báo nào"

            return
        }

        binding.emptyTxt.visibility = View.GONE

        notifications.forEach { notification ->

            val itemBinding =
                ItemOrderNotificationBinding.inflate(
                    layoutInflater,
                    binding.notificationContainer,
                    false
                )

            itemBinding.notificationTitle.text =
                notification.title

            itemBinding.notificationMessage.text =
                notification.message

            itemBinding.notificationStatus.text =
                notification.status

            itemBinding.notificationTime.text =
                "Ngày đặt: ${notification.orderDate}"

            val statusColor = when (
                notification.status
            ) {

                "Chờ xử lý" ->
                    "#D97706"

                "Đã xác nhận" ->
                    "#2563EB"

                "Đang giao hàng" ->
                    "#7C3AED"

                "Hoàn thành" ->
                    "#16A34A"

                "Đã hủy" ->
                    "#DC2626"

                else ->
                    "#757575"
            }

            itemBinding.notificationStatus.setTextColor(
                Color.parseColor(statusColor)
            )

            itemBinding.notificationIcon
                .setColorFilter(
                    Color.parseColor(statusColor)
                )

            itemBinding.root.setOnClickListener {

                showNotificationDetail(notification)
            }

            binding.notificationContainer.addView(
                itemBinding.root
            )
        }
    }

    // ==========================================
    // CHI TIẾT THÔNG BÁO
    // ==========================================

    private fun showNotificationDetail(
        notification: OrderNotification
    ) {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale("vi", "VN")
            )

        formatter.maximumFractionDigits = 0

        val total =
            formatter.format(
                notification.totalPrice
            )

        val message = buildString {

            append(notification.message)

            append("\n\nMã đơn hàng:\n")

            append(notification.orderId)

            append("\n\nNgày đặt: ")

            append(notification.orderDate)

            append("\n\nTrạng thái: ")

            append(notification.status)

            append("\n\nTổng thanh toán: ")

            append("$total VNĐ")
        }

        AlertDialog.Builder(this)

            .setTitle(notification.title)

            .setMessage(message)

            .setNegativeButton("Đóng", null)

            .setPositiveButton("Lịch sử đơn hàng") { _, _ ->

                startActivity(
                    Intent(
                        this,
                        ProfileActivity::class.java
                    )
                )

                finish()
            }

            .show()
    }

    // ==========================================
    // BOTTOM NAVIGATION
    // ==========================================

    private fun setupBottomNavigation() {

        binding.homeNav.setOnClickListener {

            val intent = Intent(
                this,
                MainActivity::class.java
            )

            intent.flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            startActivity(intent)

            finish()
        }

        binding.cartNav.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    CartActivity::class.java
                )
            )

            finish()
        }

        binding.bellNav.setOnClickListener {

            // Đang ở màn hình thông báo
        }

        binding.profileNav.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )

            finish()
        }
    }
}
