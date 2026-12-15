package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ItemOrderHistoryBinding
import com.example.appbanhangdientu.model.Order
import java.text.DecimalFormat

class OrderHistoryAdapter(
    private val orders: List<Order>,
    private val onItemClick: (Order) -> Unit = {}
) : RecyclerView.Adapter<OrderHistoryAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemOrderHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        val formatter = DecimalFormat("#,###")

        with(holder.binding) {
            tvOrderId.text = "Mã đơn: ${order.id}"
            tvOrderDate.text = "Ngày đặt: ${order.orderDate}"
            tvItemCount.text = "Số lượng: ${order.itemCount} sản phẩm"
            tvTotalPrice.text = "${formatter.format(order.totalPrice)} VNĐ"
            tvOrderStatus.text = order.status

            // Style status badge colors
            when (order.status) {
                "Chờ xử lý" -> {
                    tvOrderStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                    tvOrderStatus.setTextColor(Color.parseColor("#E65100"))
                }
                "Đang giao" -> {
                    tvOrderStatus.setBackgroundColor(Color.parseColor("#E3F2FD"))
                    tvOrderStatus.setTextColor(Color.parseColor("#1565C0"))
                }
                "Đã hoàn thành" -> {
                    tvOrderStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
                    tvOrderStatus.setTextColor(Color.parseColor("#2E7D32"))
                }
                else -> {
                    tvOrderStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
                    tvOrderStatus.setTextColor(Color.parseColor("#C62828"))
                }
            }

            root.setOnClickListener { onItemClick(order) }
        }
    }

    override fun getItemCount(): Int = orders.size
}
