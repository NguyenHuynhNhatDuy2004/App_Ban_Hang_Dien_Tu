package com.example.appbanhangdientu

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.AdminOrderAdapter
import com.example.appbanhangdientu.data.AdminOrderRepository
import com.example.appbanhangdientu.databinding.ActivityAdminOrderListBinding
import com.example.appbanhangdientu.model.Order
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class AdminOrderListActivity : AdminBaseActivity() {

    private lateinit var binding:
            ActivityAdminOrderListBinding

    private lateinit var orderAdapter:
            AdminOrderAdapter

    private var listener:
            ListenerRegistration? = null

    private var allOrders:
            List<Order> = emptyList()

    private var isLoading = false

    private var hasError = false

    private var isUpdating = false

    private var isActiveScreen = false

    private var activeDialog: AlertDialog? = null

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    private val statuses =
        listOf("Tất cả trạng thái") +
                AdminOrderRepository.statuses

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding =
            ActivityAdminOrderListBinding.inflate(
                layoutInflater
            )

        setContentView(binding.root)

        setupRecyclerView()

        setupFilters()

        setupListeners()
    }

    override fun onStart() {

        super.onStart()

        isActiveScreen = true

        if (!isFinishing) {

            loadOrders()
        }
    }

    override fun onStop() {

        isActiveScreen = false

        listener?.remove()

        listener = null

        activeDialog?.dismiss()

        activeDialog = null

        super.onStop()
    }

    private fun setupRecyclerView() {

        orderAdapter = AdminOrderAdapter(

            onDetailClick = { order ->

                showOrderDetail(order)
            },

            onChangeStatusClick = { order ->

                changeStatus(order)
            }
        )

        binding.orderRecyclerView.layoutManager =
            LinearLayoutManager(this)

        binding.orderRecyclerView.adapter =
            orderAdapter
    }

    private fun setupFilters() {

        binding.statusSpinner.adapter =

            ArrayAdapter(

                this,

                android.R.layout.simple_spinner_item,

                statuses

            ).apply {

                setDropDownViewResource(

                    android.R.layout
                        .simple_spinner_dropdown_item
                )
            }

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
                ) {
                }
            }

        binding.searchEdt.doAfterTextChanged {

            filterOrders()
        }
    }

    // ==========================================
    // TÌM KIẾM VÀ LỌC ĐƠN HÀNG
    // ==========================================

    private fun filterOrders() {

        if (isLoading || hasError) return

        val query =
            binding.searchEdt.text.toString().trim()

        val selectedStatus =
            binding.statusSpinner.selectedItem
                ?.toString()
                ?: "Tất cả trạng thái"

        val filtered = allOrders.filter { order ->

            val matchSearch =

                order.id.contains(
                    query,
                    ignoreCase = true
                ) ||

                        order.customerName.contains(
                            query,
                            ignoreCase = true
                        ) ||

                        order.customerPhone.contains(query) ||

                        "#${order.id.takeLast(8)}".contains(
                            query,
                            ignoreCase = true
                        )

            val matchStatus =

                selectedStatus == "Tất cả trạng thái" ||

                        order.status == selectedStatus

            matchSearch && matchStatus
        }

        orderAdapter.submitList(filtered)

        binding.orderCountTxt.text =
            "${filtered.size}/${allOrders.size} đơn hàng"

        binding.emptyTxt.visibility =

            if (filtered.isEmpty()) View.VISIBLE
            else View.GONE

        binding.emptyTxt.text =
            "Không tìm thấy đơn hàng phù hợp"
    }

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            finish()
        }

        binding.retryBtn.setOnClickListener {

            if (!isLoading) {

                loadOrders()
            }
        }
    }    // ==========================================
    // TẢI DANH SÁCH ĐƠN HÀNG
    // ==========================================

    private fun loadOrders() {

        listener?.remove()

        isLoading = true

        hasError = false

        binding.progressBar.visibility = View.VISIBLE

        binding.emptyTxt.visibility = View.GONE

        binding.retryBtn.visibility = View.GONE

        binding.totalOrdersTxt.text = "--"

        binding.pendingOrdersTxt.text = "--"

        binding.orderCountTxt.text =
            "Đang tải đơn hàng..."

        orderAdapter.submitList(emptyList())

        listener =
            AdminOrderRepository.listenOrders(

                onSuccess = { orders ->

                    if (isActivityValid()) {

                        allOrders = orders

                        isLoading = false

                        hasError = false

                        binding.progressBar.visibility =
                            View.GONE

                        binding.retryBtn.visibility =
                            View.GONE

                        displayStatistics()

                        filterOrders()
                    }
                },

                onError = { error ->

                    if (isActivityValid()) {

                        isLoading = false

                        hasError = true

                        binding.progressBar.visibility =
                            View.GONE

                        binding.emptyTxt.visibility =
                            View.VISIBLE

                        binding.emptyTxt.text =
                            "Không thể tải đơn hàng.\n" +
                                    (error.message ?: "")

                        binding.retryBtn.visibility =
                            View.VISIBLE

                        binding.orderCountTxt.text =
                            "Không thể tải dữ liệu"

                        binding.totalOrdersTxt.text = "--"

                        binding.pendingOrdersTxt.text = "--"

                        orderAdapter.submitList(
                            emptyList()
                        )
                    }
                }
            )
    }

    private fun displayStatistics() {

        binding.totalOrdersTxt.text =
            allOrders.size.toString()

        binding.pendingOrdersTxt.text =

            allOrders.count {

                it.status == "Chờ xử lý"

            }.toString()
    }

    // ==========================================
    // CHI TIẾT ĐƠN HÀNG
    // ==========================================

    private fun showOrderDetail(order: Order) {

        if (!isActivityValid() ||
            isUpdating ||
            activeDialog?.isShowing == true
        ) return

        val currentOrder =
            allOrders.firstOrNull {

                it.id == order.id

            } ?: return

        val message = buildString {

            append("MÃ ĐƠN HÀNG\n")

            append(currentOrder.id)

            append("\n\nNgày đặt: ")

            append(currentOrder.orderDate)

            append("\nTrạng thái: ")

            append(currentOrder.status)

            append("\n\nTHÔNG TIN NGƯỜI NHẬN\n")

            append("Họ tên: ")

            append(currentOrder.customerName)

            append("\nSố điện thoại: ")

            append(currentOrder.customerPhone)

            append("\nĐịa chỉ: ")

            append(
                currentOrder.address.ifBlank {
                    "Chưa có thông tin"
                }
            )

            append("\n\nDANH SÁCH SẢN PHẨM\n")

            if (currentOrder.items.isEmpty()) {

                append("Chưa có dữ liệu chi tiết\n")

            } else {

                currentOrder.items.forEachIndexed { index, item ->

                    append("\n${index + 1}. ${item.title}")

                    append("\nMã SP: ${item.productId}")

                    append("\nSố lượng: ${item.quantity}")

                    append("\nĐơn giá: ")

                    append(formatter.format(item.price))

                    append("\nThành tiền: ")

                    append(
                        formatter.format(item.totalPrice)
                    )

                    append("\n")
                }
            }

            append("\nTHÔNG TIN THANH TOÁN\n")

            append("Tạm tính: ")

            append(
                formatter.format(currentOrder.subtotal)
            )

            append("\nPhí vận chuyển: ")

            append(
                formatter.format(currentOrder.shippingFee)
            )

            if (currentOrder.discountAmount > 0) {
                val codeSuffix =
                    if (currentOrder.voucherCode.isNotBlank()) {
                        " (${currentOrder.voucherCode})"
                    } else {
                        ""
                    }
                append("\nGiảm giá$codeSuffix: -")
                append(formatter.format(currentOrder.discountAmount))
            }

            append("\nTổng thanh toán: ")

            append(
                formatter.format(currentOrder.totalPrice)
            )

            append("\n\nPhương thức: ")

            append(currentOrder.paymentMethod)

            append("\nThanh toán: ")

            append(currentOrder.paymentStatus)
        }

        val builder = AlertDialog.Builder(this)

            .setTitle("Chi tiết đơn hàng")

            .setMessage(message)

            .setNegativeButton("Đóng", null)

        if (

            AdminOrderRepository
                .nextStatuses(currentOrder.status)
                .isNotEmpty()

        ) {

            builder.setPositiveButton(
                "Cập nhật"
            ) { _, _ ->

                activeDialog = null

                changeStatus(currentOrder)
            }
        }

        activeDialog = builder.show()
    }    // ==========================================
    // CHỌN TRẠNG THÁI MỚI
    // ==========================================

    private fun changeStatus(order: Order) {

        if (!isActivityValid() ||
            isUpdating ||
            activeDialog?.isShowing == true
        ) return

        val currentOrder =
            allOrders.firstOrNull {

                it.id == order.id

            } ?: return

        val options =
            AdminOrderRepository
                .nextStatuses(currentOrder.status)
                .toTypedArray()

        if (options.isEmpty()) {

            showMessage("Đơn hàng đã kết thúc")

            return
        }

        activeDialog = AlertDialog.Builder(this)

            .setTitle("Cập nhật trạng thái")

            .setItems(options) { _, position ->

                activeDialog = null

                confirmStatus(

                    currentOrder,

                    options[position]
                )
            }

            .setNegativeButton("Đóng", null)

            .show()
    }

    // ==========================================
    // XÁC NHẬN THAO TÁC
    // ==========================================

    private fun confirmStatus(

        order: Order,

        newStatus: String

    ) {

        if (!isActivityValid() || isUpdating) return

        val message = when (newStatus) {

            "Đã xác nhận" ->

                "Bạn xác nhận tiếp nhận và xử lý " +
                        "đơn hàng này?"

            "Đang giao hàng" ->

                "Bạn xác nhận đơn hàng đã được " +
                        "chuyển cho đơn vị giao hàng?"

            "Hoàn thành" ->

                if (order.paymentMethod.equals(
                        "COD",
                        ignoreCase = true
                    )
                ) {

                    "Xác nhận khách hàng đã nhận hàng " +
                            "và đã thu đủ số tiền " +
                            formatter.format(order.totalPrice) +
                            "?\n\nĐơn hàng sẽ được ghi nhận " +
                            "vào doanh thu."

                } else {

                    "Xác nhận đơn hàng đã giao thành công?"
                }

            "Đã hủy" ->

                "Bạn có chắc chắn muốn hủy đơn hàng?\n\n" +
                        "Đơn đã hủy không thể khôi phục."

            else ->

                "Chuyển đơn hàng sang $newStatus?"
        }

        activeDialog = AlertDialog.Builder(this)

            .setTitle(newStatus)

            .setMessage(message)

            .setNegativeButton("Quay lại", null)

            .setPositiveButton("Xác nhận") { _, _ ->

                activeDialog = null

                updateStatus(order.id, newStatus)
            }

            .show()
    }

    // ==========================================
    // LƯU TRẠNG THÁI FIREBASE
    // ==========================================

    private fun updateStatus(

        orderId: String,

        newStatus: String

    ) {

        if (isUpdating) return

        isUpdating = true

        orderAdapter.setUpdatingOrder(orderId)

        AdminOrderRepository.updateStatus(

            orderId = orderId,

            newStatus = newStatus,

            onSuccess = {

                isUpdating = false

                if (!isDestroyed) {

                    orderAdapter.setUpdatingOrder(null)
                }

                if (isActivityValid()) {

                    showMessage(
                        "Cập nhật đơn hàng thành công"
                    )
                }
            },

            onError = { error ->

                isUpdating = false

                if (!isDestroyed) {

                    orderAdapter.setUpdatingOrder(null)
                }

                if (isActivityValid()) {

                    showMessage(

                        error.message
                            ?: "Cập nhật đơn hàng thất bại"
                    )
                }
            }
        )
    }

    private fun isActivityValid(): Boolean {

        return isActiveScreen &&
                !isFinishing &&
                !isDestroyed
    }

    private fun showMessage(message: String) {

        Toast.makeText(

            this,

            message,

            Toast.LENGTH_LONG

        ).show()
    }
}
