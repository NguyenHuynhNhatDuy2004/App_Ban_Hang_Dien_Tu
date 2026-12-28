package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ItemAdminVoucherBinding
import com.example.appbanhangdientu.model.Voucher
import java.text.NumberFormat
import java.util.Locale

class AdminVoucherAdapter(
    private val onEditClick: (Voucher) -> Unit,
    private val onToggleStatusClick: (Voucher) -> Unit
) : ListAdapter<Voucher, AdminVoucherAdapter.ViewHolder>(DiffCallback()) {

    private val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminVoucherBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemAdminVoucherBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(voucher: Voucher) {
            binding.voucherCodeTxt.text = voucher.code
            binding.voucherDescTxt.text = voucher.description

            val discountText = when {
                voucher.discountPercent > 0 -> "Giảm ${voucher.discountPercent}%" + (if (voucher.maxDiscount > 0) " (Tối đa ${formatter.format(voucher.maxDiscount)})" else "")
                voucher.discountAmount > 0 -> "Giảm ${formatter.format(voucher.discountAmount)}"
                else -> ""
            }

            val minOrderText = if (voucher.minOrderValue > 0) "Đơn từ ${formatter.format(voucher.minOrderValue)}" else "Không giới hạn đơn tối thiểu"
            binding.voucherConditionTxt.text = "$discountText • $minOrderText"

            if (voucher.active) {
                binding.voucherStatusTxt.text = "Đang hoạt động"
                binding.voucherStatusTxt.setTextColor(Color.parseColor("#16A34A"))
                binding.voucherStatusTxt.setBackgroundColor(Color.parseColor("#DCFCE7"))
                binding.toggleStatusBtn.text = "Tạm dừng"
            } else {
                binding.voucherStatusTxt.text = "Tạm dừng"
                binding.voucherStatusTxt.setTextColor(Color.parseColor("#DC2626"))
                binding.voucherStatusTxt.setBackgroundColor(Color.parseColor("#FEE2E2"))
                binding.toggleStatusBtn.text = "Kích hoạt"
            }

            binding.editVoucherBtn.setOnClickListener {
                onEditClick(voucher)
            }

            binding.toggleStatusBtn.setOnClickListener {
                onToggleStatusClick(voucher)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Voucher>() {
        override fun areItemsTheSame(oldItem: Voucher, newItem: Voucher): Boolean {
            return oldItem.code == newItem.code
        }

        override fun areContentsTheSame(oldItem: Voucher, newItem: Voucher): Boolean {
            return oldItem == newItem
        }
    }
}
