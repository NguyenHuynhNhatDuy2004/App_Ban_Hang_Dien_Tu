
package com.example.appbanhangdientu.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderCartBinding
import com.example.appbanhangdientu.model.CartItem
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val items: List<CartItem>,
    private val onIncrease: (CartItem) -> Unit = {},
    private val onDecrease: (CartItem) -> Unit = {},
    private val onDelete: (CartItem) -> Unit = {},
    private val onProductClick: (CartItem) -> Unit = {}
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    private var isBusy = false

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    class ViewHolder(
        val binding: ViewholderCartBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        val binding = ViewholderCartBinding.inflate(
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

        val item = items[position]

        val binding = holder.binding

        binding.pic.setImageResource(
            item.product.imageResId
        )

        binding.titleTxt.text =
            item.product.title

        binding.feeEachItem.text =
            formatter.format(item.product.price)

        binding.numberItemTxt.text =
            item.quantity.toString()

        binding.itemTotalTxt.text =
            formatter.format(
                item.product.price * item.quantity
            )

        // Trạng thái nút tăng giảm

        binding.minusBtn.isEnabled =
            !isBusy && item.quantity > 1

        binding.plusBtn.isEnabled =
            !isBusy && item.quantity < 99

        binding.deleteBtn.isEnabled =
            !isBusy

        binding.minusBtn.alpha =
            if (binding.minusBtn.isEnabled) {
                1f
            } else {
                0.35f
            }

        binding.plusBtn.alpha =
            if (binding.plusBtn.isEnabled) {
                1f
            } else {
                0.35f
            }

        binding.deleteBtn.alpha =
            if (isBusy) 0.35f else 1f

        // Tăng số lượng

        binding.plusBtn.setOnClickListener {

            if (!isBusy && item.quantity < 99) {

                onIncrease(item)
            }
        }

        // Giảm số lượng

        binding.minusBtn.setOnClickListener {

            if (!isBusy && item.quantity > 1) {

                onDecrease(item)
            }
        }

        // Xóa sản phẩm

        binding.deleteBtn.setOnClickListener {

            if (!isBusy) {

                onDelete(item)
            }
        }

        // Xem chi tiết sản phẩm

        binding.pic.setOnClickListener {

            if (!isBusy) {

                onProductClick(item)
            }
        }

        binding.titleTxt.setOnClickListener {

            if (!isBusy) {

                onProductClick(item)
            }
        }
    }

    fun setBusy(busy: Boolean) {

        if (isBusy == busy) return

        isBusy = busy

        notifyDataSetChanged()
    }

    override fun getItemCount(): Int =
        items.size
}
