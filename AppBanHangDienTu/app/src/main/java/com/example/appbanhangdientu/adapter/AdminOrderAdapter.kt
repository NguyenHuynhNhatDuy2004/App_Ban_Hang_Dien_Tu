package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.data.AdminOrderRepository
import com.example.appbanhangdientu.databinding.ViewholderAdminOrderBinding
import com.example.appbanhangdientu.model.Order
import java.text.NumberFormat
import java.util.Locale

class AdminOrderAdapter(

    private val onDetailClick: (Order) -> Unit,

    private val onChangeStatusClick: (Order) -> Unit

) : RecyclerView.Adapter<AdminOrderAdapter.ViewHolder>() {

    private var items: List<Order> = emptyList()

    private var updatingOrderId: String? = null

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    class ViewHolder(

        val binding: ViewholderAdminOrderBinding

    ) : RecyclerView.ViewHolder(binding.root)

    fun submitList(orders: List<Order>) {

        items = orders.toList()

        notifyDataSetChanged()
    }

    fun setUpdatingOrder(orderId: String?) {

        updatingOrderId = orderId

        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(

        parent: ViewGroup,

        viewType: Int

    ): ViewHolder {

        val binding =
            ViewholderAdminOrderBinding.inflate(

                LayoutInflater.from(parent.context),

                parent,

                false
            )

        return ViewHolder(binding)
    }

    override fun onBindViewHolder(

        holder: ViewHolder,

        position: Int

    ) {

        val order = items[position]

        with(holder.binding) {

            orderIdTxt.text =
                "#${order.id.takeLast(8).uppercase()}"

            orderDateTxt.text =
                order.orderDate

            orderStatusTxt.text =
                order.status

            customerNameTxt.text =
                order.customerName

            customerPhoneTxt.text =
                "SĐT: ${order.customerPhone}"

            itemCountTxt.text =
                "${order.itemCount} sản phẩm"

            paymentStatusTxt.text =
                "${order.paymentMethod} • " +
                        order.paymentStatus

            orderTotalTxt.text =
                "Tổng: ${formatter.format(order.totalPrice)}"

            val statusColor = when (order.status) {

                "Chờ xử lý" -> "#D97706"

                "Đã xác nhận" -> "#2563EB"

                "Đang giao hàng" -> "#7C3AED"

                "Hoàn thành" -> "#16A34A"

                "Đã hủy" -> "#DC2626"

                else -> "#757575"
            }

            orderStatusTxt.setTextColor(
                Color.parseColor(statusColor)
            )

            paymentStatusTxt.setTextColor(

                Color.parseColor(

                    if (
                        order.paymentStatus ==
                        "Đã thanh toán"
                    ) {

                        "#16A34A"

                    } else {

                        "#D97706"
                    }
                )
            )

            val canUpdate =
                AdminOrderRepository
                    .nextStatuses(order.status)
                    .isNotEmpty()

            changeStatusBtn.visibility =

                if (canUpdate) View.VISIBLE

                else View.GONE

            changeStatusBtn.isEnabled =
                updatingOrderId == null

            changeStatusBtn.text =

                if (updatingOrderId == order.id) {

                    "Đang xử lý..."

                } else {

                    when (order.status) {

                        "Chờ xử lý" -> "Xử lý đơn"

                        "Đã xác nhận" -> "Giao hàng"

                        "Đang giao hàng" -> "Hoàn thành"

                        else -> "Cập nhật"
                    }
                }

            detailBtn.setOnClickListener {

                onDetailClick(order)
            }

            changeStatusBtn.setOnClickListener {

                if (updatingOrderId == null) {

                    onChangeStatusClick(order)
                }
            }
        }
    }

    override fun getItemCount(): Int {

        return items.size
    }
}