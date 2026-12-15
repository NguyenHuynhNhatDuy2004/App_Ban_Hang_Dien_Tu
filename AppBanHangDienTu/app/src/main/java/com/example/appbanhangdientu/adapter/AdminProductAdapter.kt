package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderAdminProductBinding
import com.example.appbanhangdientu.model.AdminProduct
import java.text.NumberFormat
import java.util.Locale

class AdminProductAdapter(

    private val onEditClick: (AdminProduct) -> Unit,

    private val onStatusClick: (AdminProduct) -> Unit,

    private val onReviewsClick: (AdminProduct) -> Unit = {}

) : RecyclerView.Adapter<AdminProductAdapter.ViewHolder>() {

    private var items:
            List<AdminProduct> = emptyList()

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    class ViewHolder(
        val binding: ViewholderAdminProductBinding
    ) : RecyclerView.ViewHolder(binding.root)

    fun submitList(products: List<AdminProduct>) {

        items = products.toList()

        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(

        parent: ViewGroup,

        viewType: Int

    ): ViewHolder {

        val binding =
            ViewholderAdminProductBinding.inflate(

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

        val product = items[position]

        with(holder.binding) {

            pic.setImageResource(product.imageResId)

            titleTxt.text = product.title

            categoryTxt.text =
                "${product.category} • SP${product.id}"

            priceTxt.text =
                formatter.format(product.price)

            statusTxt.text =
                if (product.active) {

                    "Đang kinh doanh"

                } else {

                    "Ngừng kinh doanh"
                }

            statusTxt.setTextColor(

                Color.parseColor(

                    if (product.active) "#16A34A"
                    else "#DC2626"
                )
            )

            deleteBtn.text =
                if (product.active) {

                    "Ngừng bán"

                } else {

                    "Khôi phục"
                }

            deleteBtn.setTextColor(

                Color.parseColor(

                    if (product.active) "#DC2626"
                    else "#16A34A"
                )
            )

            editBtn.setOnClickListener {

                onEditClick(product)
            }

            deleteBtn.setOnClickListener {

                onStatusClick(product)
            }

            reviewsBtn.setOnClickListener {

                onReviewsClick(product)
            }
        }
    }

    override fun getItemCount(): Int {

        return items.size
    }
}