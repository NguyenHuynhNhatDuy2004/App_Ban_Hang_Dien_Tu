
package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.AdminOrderAdapter
import com.example.appbanhangdientu.data.AdminOrderRepository
import com.example.appbanhangdientu.databinding.ActivityAdminOrderListBinding
import com.example.appbanhangdientu.model.Order
import com.google.firebase.firestore.ListenerRegistration

class AdminOrderListActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminOrderListBinding
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminOrderListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backBtn.setOnClickListener { finish() }

        binding.orderRecyclerView.layoutManager =
            LinearLayoutManager(this)
    }

    override fun onStart() {
        super.onStart()

        listener = AdminOrderRepository.listenOrders(

            onSuccess = { orders ->

                binding.orderRecyclerView.adapter =
                    AdminOrderAdapter(
                        items = orders,
                        onChangeStatusClick = { order ->
                            changeStatus(order)
                        }
                    )
            },

            onError = {
                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    private fun changeStatus(order: Order) {

        val options = AdminOrderRepository
            .nextStatuses(order.status)
            .toTypedArray()

        if (options.isEmpty()) {
            showMessage("Đơn hàng đã kết thúc")
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Cập nhật trạng thái")
            .setItems(options) { _, position ->

                val status = options[position]

                AlertDialog.Builder(this)
                    .setTitle("Xác nhận")
                    .setMessage(
                        if (status == "Hoàn thành") {
                            "Xác nhận đã giao hàng và thu đủ tiền COD?"
                        } else {
                            "Chuyển đơn hàng sang $status?"
                        }
                    )
                    .setPositiveButton("Đồng ý") { _, _ ->

                        AdminOrderRepository.updateStatus(
                            orderId = order.id,
                            newStatus = status,

                            onSuccess = {
                                showMessage("Cập nhật thành công")
                            },

                            onError = {
                                showMessage("Lỗi: ${it.message}")
                            }
                        )
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
