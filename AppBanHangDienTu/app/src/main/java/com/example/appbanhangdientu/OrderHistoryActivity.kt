package com.example.appbanhangdientu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import com.example.appbanhangdientu.data.CustomerOrderRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityOrderHistoryBinding
import com.example.appbanhangdientu.databinding.ItemCustomerOrderBinding
import com.example.appbanhangdientu.model.CustomerOrder
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class OrderHistoryActivity : BaseActivity() {

    private lateinit var binding:
            ActivityOrderHistoryBinding

    private var orderListener:
            ListenerRegistration? = null

    private var allOrders:
            List<CustomerOrder> = emptyList()

    private var isLoading = true

    private var hasError = false

    private val statuses = listOf(
        "Tất cả trạng thái",
        "Chờ xử lý",
        "Đã xác nhận",
        "Đang giao hàng",
        "Hoàn thành",
        "Đã hủy"
    )

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityOrderHistoryBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()

            return
        }

        setupFilter()

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.retryBtn.setOnClickListener {
            loadOrders()
        }
    }

    override fun onStart() {

        super.onStart()

        if (!isFinishing) {
            loadOrders()
        }
    }

    override fun onStop() {

        orderListener?.remove()

        orderListener = null

        super.onStop()
    }

    private fun setupFilter() {

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statuses
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding.statusSpinner.adapter = adapter

        binding.statusSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    filterOrders()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }
    }

    private fun loadOrders() {

        orderListener?.remove()

        isLoading = true

        hasError = false

        allOrders = emptyList()

        binding.progressBar.visibility = View.VISIBLE

        binding.emptyTxt.visibility = View.GONE

        binding.retryBtn.visibility = View.GONE

        binding.orderContainer.removeAllViews()

        binding.orderCountTxt.text = "Đang tải..."

        orderListener =
            CustomerOrderRepository.listenOrders(

                onSuccess = { orders ->

                    if (!isFinishing && !isDestroyed) {

                        allOrders = orders

                        isLoading = false

                        hasError = false

                        binding.progressBar.visibility =
                            View.GONE

                        binding.retryBtn.visibility =
                            View.GONE

                        filterOrders()
                    }
                },

                onError = { error ->

                    if (!isFinishing && !isDestroyed) {

                        isLoading = false

                        hasError = true

                        binding.progressBar.visibility =
                            View.GONE

                        binding.orderContainer.removeAllViews()

                        binding.orderCountTxt.text =
                            "Không thể tải đơn hàng"

                        binding.emptyTxt.visibility =
                            View.VISIBLE

                        binding.emptyTxt.text =
                            error.message
                                ?: "Không thể tải dữ liệu"

                        binding.retryBtn.visibility =
                            View.VISIBLE
                    }
                }
            )
    }

    private fun filterOrders() {

        if (isLoading || hasError) return

        val position =
            binding.statusSpinner.selectedItemPosition

        val status =
            statuses.getOrElse(position) {
                statuses.first()
            }

        val filteredOrders =
            if (position <= 0) {

                allOrders

            } else {

                allOrders.filter {
                    it.status == status
                }
            }

        displayOrders(filteredOrders)
    }

    private fun displayOrders(
        orders: List<CustomerOrder>
    ) {

        binding.orderContainer.removeAllViews()

        binding.orderCountTxt.text =
            "${orders.size} đơn hàng"

        if (orders.isEmpty()) {

            binding.emptyTxt.visibility =
                View.VISIBLE

            binding.emptyTxt.text =
                "Không có đơn hàng phù hợp"

            return
        }

        binding.emptyTxt.visibility = View.GONE

        orders.forEach { order ->

            val itemBinding =
                ItemCustomerOrderBinding.inflate(
                    layoutInflater,
                    binding.orderContainer,
                    false
                )

            itemBinding.orderIdTxt.text =
                "Đơn #${order.id.takeLast(8).uppercase(Locale.ROOT)}"

            itemBinding.orderDateTxt.text =
                "Ngày đặt: ${order.orderDate}"

            itemBinding.statusTxt.text =
                order.status

            itemBinding.statusTxt.setTextColor(
                getStatusColor(order.status)
            )

            val firstProduct =
                order.items.firstOrNull()?.title
                    ?: "Đơn hàng"

            val remaining = order.items.size - 1

            itemBinding.productNameTxt.text =
                if (remaining > 0) {

                    "$firstProduct và $remaining mặt hàng khác"

                } else {

                    firstProduct
                }

            itemBinding.itemCountTxt.text =
                "${order.itemCount} sản phẩm"

            itemBinding.paymentStatusTxt.text =
                "${order.paymentMethod} • ${order.paymentStatus}"

            itemBinding.totalTxt.text =
                "Tổng tiền: ${formatter.format(order.totalPrice)}"

            itemBinding.detailBtn.setOnClickListener {

                openOrderDetail(order.id)
            }

            binding.orderContainer.addView(
                itemBinding.root
            )
        }
    }

    private fun openOrderDetail(orderId: String) {

        val intent = Intent(
            this,
            OrderDetailActivity::class.java
        )

        intent.putExtra("ORDER_ID", orderId)

        startActivity(intent)
    }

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
}