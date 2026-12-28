package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.AdminDashboardRepository
import com.example.appbanhangdientu.databinding.ActivityAdminDashboardBinding
import com.example.appbanhangdientu.model.AdminDashboardStats
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class AdminDashboardActivity : AdminBaseActivity() {

    private lateinit var binding:
            ActivityAdminDashboardBinding

    private var dashboardListeners:
            List<ListenerRegistration> = emptyList()

    private var isNavigating = false

    private var isLoading = false

    private var isActiveScreen = false

    private var loadVersion = 0

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityAdminDashboardBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        setupListeners()
    }

    override fun onStart() {

        super.onStart()

        isActiveScreen = true

        if (FirebaseManager.isLoggedIn() && !isFinishing) {

            loadAdminInfo()

            loadDashboard()
        }
    }

    override fun onResume() {

        super.onResume()

        isNavigating = false
    }

    override fun onStop() {

        isActiveScreen = false

        loadVersion++

        removeDashboardListeners()

        isLoading = false

        super.onStop()
    }

    // ==========================================
    // THÔNG TIN ADMIN
    // ==========================================

    private fun loadAdminInfo() {

        val uid =
            FirebaseManager.currentUserId ?: return

        FirebaseManager.users
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (isActivityValid() &&
                    FirebaseManager.currentUserId == uid
                ) {

                    val fullName =
                        document.getString("fullName")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Admin"

                    binding.adminNameTxt.text =
                        "Xin chào, $fullName"
                }
            }
    }

    // ==========================================
    // TẢI DỮ LIỆU DASHBOARD
    // ==========================================

    private fun loadDashboard() {

        removeDashboardListeners()

        val version = ++loadVersion

        isLoading = true

        binding.progressBar.visibility =
            View.VISIBLE

        binding.statusTxt.visibility =
            View.GONE

        binding.retryBtn.visibility =
            View.GONE

        resetStats()

        dashboardListeners =
            AdminDashboardRepository.listenStats(

                onSuccess = { stats ->

                    if (isActivityValid() &&
                        version == loadVersion
                    ) {

                        isLoading = false

                        binding.progressBar.visibility =
                            View.GONE

                        binding.statusTxt.visibility =
                            View.GONE

                        binding.retryBtn.visibility =
                            View.GONE

                        displayStats(stats)
                    }
                },

                onError = { error ->

                    if (isActivityValid() &&
                        version == loadVersion
                    ) {

                        isLoading = false

                        binding.progressBar.visibility =
                            View.GONE

                        binding.statusTxt.visibility =
                            View.VISIBLE

                        binding.statusTxt.text =
                            "Không thể tải thống kê.\n" +
                                    (error.message ?: "")

                        binding.retryBtn.visibility =
                            View.VISIBLE

                        resetStats()
                    }
                }
            )
    }

    // ==========================================
    // HIỂN THỊ THỐNG KÊ
    // ==========================================

    private fun displayStats(
        stats: AdminDashboardStats
    ) {

        binding.totalRevenueTxt.text =
            formatter.format(stats.totalRevenue)

        binding.totalProductsTxt.text =
            stats.totalProducts.toString()

        binding.totalOrdersTxt.text =
            stats.totalOrders.toString()

        binding.pendingOrdersTxt.text =
            stats.pendingOrders.toString()

        binding.totalCustomersTxt.text =
            stats.totalCustomers.toString()

        binding.completedOrdersTxt.text =
            "Đơn hoàn thành: ${stats.completedOrders}"

        binding.cancelledOrdersTxt.text =
            "Đơn đã hủy: ${stats.cancelledOrders}"

        binding.lockedCustomersTxt.text =
            "Khách hàng bị khóa: ${stats.lockedCustomers}"
    }

    private fun resetStats() {

        binding.totalRevenueTxt.text = "--"

        binding.totalProductsTxt.text = "--"

        binding.totalOrdersTxt.text = "--"

        binding.pendingOrdersTxt.text = "--"

        binding.totalCustomersTxt.text = "--"

        binding.completedOrdersTxt.text =
            "Đơn hoàn thành: --"

        binding.cancelledOrdersTxt.text =
            "Đơn đã hủy: --"

        binding.lockedCustomersTxt.text =
            "Khách hàng bị khóa: --"
    }

    private fun removeDashboardListeners() {

        dashboardListeners.forEach {

            it.remove()
        }

        dashboardListeners = emptyList()
    }    // ==========================================
    // SỰ KIỆN NÚT BẤM
    // ==========================================

    private fun setupListeners() {

        binding.productMgmtBtn.setOnClickListener {

            navigateTo(
                AdminProductListActivity::class.java
            )
        }

        binding.orderMgmtBtn.setOnClickListener {

            navigateTo(
                AdminOrderListActivity::class.java
            )
        }

        binding.userMgmtBtn.setOnClickListener {

            navigateTo(
                AdminUserListActivity::class.java
            )
        }

        binding.voucherMgmtBtn.setOnClickListener {

            navigateTo(
                AdminVoucherListActivity::class.java
            )
        }

        binding.revenueBtn.setOnClickListener {

            navigateTo(
                AdminRevenueActivity::class.java
            )
        }

        binding.logoutBtn.setOnClickListener {

            confirmLogout()
        }

        binding.retryBtn.setOnClickListener {

            if (!isLoading) {

                loadDashboard()
            }
        }
    }

    // ==========================================
    // ĐIỀU HƯỚNG
    // ==========================================

    private fun navigateTo(activity: Class<*>) {

        if (isNavigating ||
            !isActivityValid()
        ) return

        isNavigating = true

        startActivity(
            Intent(this, activity)
        )
    }

    // ==========================================
    // XÁC NHẬN ĐĂNG XUẤT
    // ==========================================

    private fun confirmLogout() {

        if (isNavigating) return

        AlertDialog.Builder(this)

            .setTitle("Đăng xuất quản trị")

            .setMessage(
                "Bạn có muốn đăng xuất khỏi " +
                        "hệ thống quản trị TechStore?"
            )

            .setNegativeButton("Hủy", null)

            .setPositiveButton("Đăng xuất") { _, _ ->

                logout()
            }

            .show()
    }

    private fun logout() {

        if (isNavigating) return

        isNavigating = true

        loadVersion++

        removeDashboardListeners()

        FirebaseManager.logout()

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    private fun isActivityValid(): Boolean {

        return isActiveScreen &&
                !isFinishing &&
                !isDestroyed
    }
}