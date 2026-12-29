package com.example.appbanhangdientu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.example.appbanhangdientu.data.CustomerOrderRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ReviewRepository
import com.example.appbanhangdientu.databinding.ActivityOrderDetailBinding
import com.example.appbanhangdientu.model.CustomerOrder
import com.example.appbanhangdientu.review.ReviewEditor
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class OrderDetailActivity : BaseActivity() {

    private lateinit var binding:
            ActivityOrderDetailBinding

    private var orderListener:
            ListenerRegistration? = null

    private var orderId = ""

    private lateinit var reviewEditor: ReviewEditor

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityOrderDetailBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()

            return
        }

        orderId =
            intent.getStringExtra("ORDER_ID") ?: ""

        reviewEditor = ReviewEditor(this)

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.retryBtn.setOnClickListener {
            loadOrderDetail()
        }

        binding.continueShoppingBtn.setOnClickListener {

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
    }

    override fun onStart() {

        super.onStart()

        if (!isFinishing) {
            loadOrderDetail()
        }
    }

    override fun onStop() {

        orderListener?.remove()

        orderListener = null

        super.onStop()
    }

    override fun onDestroy() {

        if (::reviewEditor.isInitialized) {
            reviewEditor.dismiss()
        }

        super.onDestroy()
    }

    private fun loadOrderDetail() {

        orderListener?.remove()

        binding.progressBar.visibility =
            View.VISIBLE

        binding.contentScroll.visibility =
            View.GONE

        binding.errorTxt.visibility =
            View.GONE

        binding.retryBtn.visibility =
            View.GONE

        orderListener =
            CustomerOrderRepository.listenOrderDetail(

                orderId = orderId,

                onSuccess = { order ->

                    if (!isFinishing && !isDestroyed) {

                        binding.progressBar.visibility =
                            View.GONE

                        binding.contentScroll.visibility =
                            View.VISIBLE

                        binding.errorTxt.visibility =
                            View.GONE

                        binding.retryBtn.visibility =
                            View.GONE

                        displayOrder(order)
                    }
                },

                onError = { error ->

                    if (!isFinishing && !isDestroyed) {

                        binding.progressBar.visibility =
                            View.GONE

                        binding.contentScroll.visibility =
                            View.GONE

                        binding.errorTxt.visibility =
                            View.VISIBLE

                        binding.errorTxt.text =
                            error.message
                                ?: "Không thể tải đơn hàng"

                        binding.retryBtn.visibility =
                            View.VISIBLE
                    }
                }
            )
    }

    private fun displayOrder(order: CustomerOrder) {

        binding.statusTxt.text =
            order.status

        binding.orderIdTxt.text =
            "Mã đơn: ${order.id}"

        binding.orderDateTxt.text =
            "Ngày đặt: ${order.orderDate}"

        binding.statusPanel.setBackgroundColor(
            getStatusColor(order.status)
        )

        binding.customerNameTxt.text =
            order.customerName

        binding.phoneTxt.text =
            "SĐT: ${order.customerPhone}"

        binding.addressTxt.text =
            "Địa chỉ: ${order.address}"

        binding.paymentMethodTxt.text =
            if (order.paymentMethod == "COD") {

                "Thanh toán khi nhận hàng (COD)"

            } else {

                order.paymentMethod
            }

        binding.paymentStatusTxt.text =
            order.paymentStatus

        binding.paymentStatusTxt.setTextColor(

            Color.parseColor(

                if (order.paymentStatus == "Đã thanh toán") {

                    "#16A34A"

                } else {

                    "#D97706"
                }
            )
        )

        binding.subtotalTxt.text =
            "Tiền hàng: ${formatter.format(order.subtotal)}"

        binding.shippingTxt.text =
            "Phí vận chuyển: ${formatter.format(order.shippingFee)}"

        if (order.discountAmount > 0) {
            val codeSuffix =
                if (order.voucherCode.isNotBlank()) " (${order.voucherCode})" else ""
            binding.discountTxt.text =
                "Giảm giá$codeSuffix: -${formatter.format(order.discountAmount)}"
            binding.discountTxt.visibility = View.VISIBLE
        } else {
            binding.discountTxt.visibility = View.GONE
        }

        binding.totalTxt.text =
            "Tổng tiền: ${formatter.format(order.totalPrice)}"

        displayProducts(order)
    }

    private fun displayProducts(order: CustomerOrder) {

        binding.productContainer.removeAllViews()

        order.items.forEach { item ->

            val title = TextView(this).apply {

                text = item.title

                textSize = 16f

                setTextColor(
                    Color.parseColor("#172033")
                )

                setTypeface(
                    typeface,
                    android.graphics.Typeface.BOLD
                )
            }

            val description = TextView(this).apply {

                text =
                    "Đơn giá: ${formatter.format(item.price)}\n" +
                            "Số lượng: ${item.quantity}\n" +
                            "Thành tiền: ${formatter.format(item.totalPrice)}"

                textSize = 14f

                setTextColor(
                    Color.parseColor("#64748B")
                )

                setPadding(
                    0,
                    dp(8),
                    0,
                    dp(16)
                )
            }

            binding.productContainer.addView(title)

            binding.productContainer.addView(description)

            if (order.status == ReviewRepository.COMPLETED_STATUS &&
                item.productId > 0
            ) {

                val reviewBtn =
                    androidx.appcompat.widget.AppCompatButton(this).apply {

                        text = "⭐ Đánh giá sản phẩm"

                        isAllCaps = false

                        textSize = 14f

                        setTextColor(Color.parseColor("#625DE8"))

                        setBackgroundResource(R.drawable.bg_category_chip)

                        layoutParams =
                            android.widget.LinearLayout.LayoutParams(
                                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(44)
                            ).apply {
                                bottomMargin = dp(14)
                            }

                        setOnClickListener {
                            reviewEditor.open(item.productId, item.title)
                        }
                    }

                binding.productContainer.addView(reviewBtn)
            }

            val divider = View(this).apply {

                layoutParams =
                    android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                    ).apply {
                        bottomMargin = dp(12)
                    }

                setBackgroundColor(
                    Color.parseColor("#EEEEEE")
                )
            }

            binding.productContainer.addView(divider)
        }
    }

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    private fun getStatusColor(status: String): Int {

        return Color.parseColor(

            when (status) {

                "Chờ xử lý" -> "#B45309"

                "Đã xác nhận" -> "#2563EB"

                "Đang giao hàng" -> "#7C3AED"

                "Hoàn thành" -> "#15803D"

                "Đã hủy" -> "#DC2626"

                else -> "#625DE8"
            }
        )
    }
}