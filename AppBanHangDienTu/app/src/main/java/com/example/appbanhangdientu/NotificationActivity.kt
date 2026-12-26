package com.example.appbanhangdientu

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.NotificationReadStore
import com.example.appbanhangdientu.data.NotificationRepository
import com.example.appbanhangdientu.databinding.ActivityNotificationBinding
import com.example.appbanhangdientu.databinding.ItemOrderNotificationBinding
import com.example.appbanhangdientu.model.OrderNotification
import com.google.firebase.firestore.ListenerRegistration

class NotificationActivity : BaseActivity() {

    private lateinit var binding:
            ActivityNotificationBinding

    private var notificationListener:
            ListenerRegistration? = null

    private var allNotifications:
            List<OrderNotification> = emptyList()

    private var isNavigating = false

    private var isLoading = false

    private var hasError = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityNotificationBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()
            return
        }

        setupListeners()

        setupBottomNavigation()
    }

    override fun onStart() {

        super.onStart()

        if (!isFinishing) {
            loadNotifications()
        }
    }

    override fun onResume() {

        super.onResume()

        isNavigating = false

        if (!isLoading && !hasError && !isFinishing) {
            displayNotifications()
        }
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

        isLoading = true

        hasError = false

        binding.progressBar.visibility = View.VISIBLE

        binding.emptyTxt.visibility = View.GONE

        binding.retryBtn.visibility = View.GONE

        binding.markAllReadBtn.isEnabled = false

        binding.unreadCountTxt.text =
            "Đang tải thông báo..."

        binding.notificationContainer.removeAllViews()

        notificationListener =
            NotificationRepository.listenNotifications(

                onSuccess = { notifications ->

                    if (isActivityValid()) {

                        isLoading = false

                        hasError = false

                        allNotifications = notifications

                        binding.progressBar.visibility =
                            View.GONE

                        binding.retryBtn.visibility =
                            View.GONE

                        displayNotifications()
                    }
                },

                onError = { error ->

                    if (isActivityValid()) {

                        isLoading = false

                        hasError = true

                        allNotifications = emptyList()

                        binding.progressBar.visibility =
                            View.GONE

                        binding.notificationContainer
                            .removeAllViews()

                        binding.emptyTxt.visibility =
                            View.VISIBLE

                        binding.emptyTxt.text =
                            "Không thể tải thông báo.\n" +
                                    (error.message ?: "")

                        binding.unreadCountTxt.text =
                            "Không thể tải dữ liệu"

                        binding.retryBtn.visibility =
                            View.VISIBLE

                        binding.markAllReadBtn.isEnabled =
                            false
                    }
                }
            )
    }

    // ==========================================
    // HIỂN THỊ THÔNG BÁO
    // ==========================================

    private fun displayNotifications() {

        if (isLoading || hasError) return

        binding.notificationContainer.removeAllViews()

        updateUnreadCount()

        if (allNotifications.isEmpty()) {

            binding.emptyTxt.visibility = View.VISIBLE

            binding.emptyTxt.text =
                "Bạn chưa có thông báo nào"

            return
        }

        binding.emptyTxt.visibility = View.GONE

        allNotifications.forEach { notification ->

            val itemBinding =
                ItemOrderNotificationBinding.inflate(
                    layoutInflater,
                    binding.notificationContainer,
                    false
                )

            val isRead =
                NotificationReadStore.isRead(
                    this,
                    notification
                )

            itemBinding.notificationTitle.text =
                notification.title

            itemBinding.notificationMessage.text =
                notification.message

            itemBinding.notificationStatus.text =
                notification.status

            itemBinding.notificationTime.text =
                "Ngày đặt: ${notification.orderDate}"

            val statusColor =
                getStatusColor(notification.status)

            itemBinding.notificationStatus
                .setTextColor(statusColor)

            itemBinding.notificationIcon
                .setColorFilter(statusColor)

            itemBinding.root.setBackgroundColor(

                Color.parseColor(

                    if (isRead) {
                        "#FFFFFF"
                    } else {
                        "#EEECFF"
                    }
                )
            )

            itemBinding.unreadDot.visibility =
                if (isRead) View.GONE
                else View.VISIBLE

            itemBinding.readStatusTxt.text =
                if (isRead) {
                    "Đã đọc"
                } else {
                    "Chưa đọc"
                }

            itemBinding.readStatusTxt.setTextColor(

                Color.parseColor(

                    if (isRead) {
                        "#757575"
                    } else {
                        "#625DE8"
                    }
                )
            )

            itemBinding.notificationTitle.setTypeface(

                itemBinding.notificationTitle.typeface,

                if (isRead) {
                    Typeface.NORMAL
                } else {
                    Typeface.BOLD
                }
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
    // ĐẾM THÔNG BÁO CHƯA ĐỌC
    // ==========================================

    private fun updateUnreadCount() {

        val count =
            NotificationReadStore.countUnread(
                this,
                allNotifications
            )

        binding.unreadCountTxt.text =
            "$count thông báo chưa đọc"

        binding.markAllReadBtn.isEnabled =
            count > 0

        binding.markAllReadBtn.alpha =
            if (count > 0) 1f else 0.5f
    }    // ==========================================
    // ĐÁNH DẤU TẤT CẢ ĐÃ ĐỌC
    // ==========================================

    private fun markAllAsRead() {

        if (isLoading || hasError) return

        val unreadNotifications =
            allNotifications.filter {

                !NotificationReadStore.isRead(
                    this,
                    it
                )
            }

        if (unreadNotifications.isEmpty()) return

        AlertDialog.Builder(this)

            .setTitle("Đọc tất cả thông báo")

            .setMessage(
                "Đánh dấu ${unreadNotifications.size} " +
                        "thông báo là đã đọc?"
            )

            .setNegativeButton("Hủy", null)

            .setPositiveButton("Xác nhận") { _, _ ->

                NotificationReadStore.markAllAsRead(
                    this,
                    unreadNotifications
                )

                displayNotifications()
            }

            .show()
    }

    // ==========================================
    // MỞ CHI TIẾT ĐƠN HÀNG
    // ==========================================

    private fun showNotificationDetail(
        notification: OrderNotification
    ) {

        if (isNavigating ||
            notification.orderId.isBlank()
        ) return

        isNavigating = true

        NotificationReadStore.markAsRead(
            this,
            notification
        )

        displayNotifications()

        val intent = Intent(
            this,
            OrderDetailActivity::class.java
        )

        intent.putExtra(
            "ORDER_ID",
            notification.orderId
        )

        startActivity(intent)
    }

    // ==========================================
    // MÀU TRẠNG THÁI
    // ==========================================

    private fun getStatusColor(status: String): Int {

        return Color.parseColor(

            when (status) {

                "Chờ xử lý" -> "#D97706"

                "Đã xác nhận" -> "#2563EB"

                "Đang giao hàng" -> "#7C3AED"

                "Hoàn thành" -> "#16A34A"

                "Đã hủy" -> "#DC2626"

                else -> "#757575"
            }
        )
    }

    // ==========================================
    // CÁC NÚT CHỨC NĂNG
    // ==========================================

    private fun setupListeners() {

        binding.markAllReadBtn.setOnClickListener {

            markAllAsRead()
        }

        binding.retryBtn.setOnClickListener {

            loadNotifications()
        }
    }

    // ==========================================
    // BOTTOM NAVIGATION
    // ==========================================

    private fun setupBottomNavigation() {

        binding.homeNav.setOnClickListener {

            navigateTo(MainActivity::class.java)
        }

        binding.cartNav.setOnClickListener {

            navigateTo(CartActivity::class.java)
        }

        binding.bellNav.setOnClickListener {

            if (!isLoading) {
                loadNotifications()
            }
        }

        binding.profileNav.setOnClickListener {

            navigateTo(ProfileActivity::class.java)
        }
    }

    private fun navigateTo(activity: Class<*>) {

        if (isNavigating) return

        isNavigating = true

        val intent = Intent(this, activity)

        intent.flags =
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP

        startActivity(intent)

        finish()
    }

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }
}