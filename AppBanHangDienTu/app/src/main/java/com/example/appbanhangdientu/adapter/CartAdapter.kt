
package com.example.appbanhangdientu.adapter
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderCartBinding
import com.example.appbanhangdientu.model.CartItem
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val items: List<CartItem>,
    private val onIncrease: (CartItem) -> Unit = {},
    private val onDecrease: (CartItem) -> Unit = {},
    private val onDelete: (CartItem) -> Unit = {}
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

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

        val formatter = NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

        holder.binding.pic.setImageResource(
            item.product.imageResId
        )

        holder.binding.titleTxt.text =
            item.product.title

        holder.binding.feeEachItem.text =
            formatter.format(item.product.price)

        holder.binding.numberItemTxt.text =
            "Số lượng: ${item.quantity} (Nhấn để sửa)"

        holder.itemView.setOnClickListener {

            val options = arrayOf(
                "Tăng số lượng (+1)",
                "Giảm số lượng (-1)",
                "Xóa sản phẩm"
            )

            AlertDialog.Builder(holder.itemView.context)
                .setTitle(item.product.title)
                .setItems(options) { _, which ->

                    when (which) {
                        0 -> onIncrease(item)
                        1 -> onDecrease(item)
                        2 -> {

                            AlertDialog.Builder(
                                holder.itemView.context
                            )
                                .setTitle("Xóa sản phẩm")
                                .setMessage(
                                    "Bạn có muốn xóa sản phẩm này?"
                                )
                                .setPositiveButton("Xóa") { _, _ ->
                                    onDelete(item)
                                }
                                .setNegativeButton("Hủy", null)
                                .show()
                        }
                    }
                }
                .setNegativeButton("Đóng", null)
                .show()
        }
    }

    override fun getItemCount(): Int = items.size
}
