package com.example.appbanhangdientu.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ItemSuggestedProductBinding
import com.example.appbanhangdientu.model.AiProduct
import java.text.DecimalFormat

class SuggestedProductAdapter(
    private var products: List<AiProduct> = emptyList()
) : RecyclerView.Adapter<SuggestedProductAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemSuggestedProductBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSuggestedProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = products[position]
        val formatter = DecimalFormat("#,###")

        with(holder.binding) {
            tvProductName.text = product.name
            tvProductCategory.text = product.category
            tvProductSpecs.text = "Specs: ${product.specs}"
            tvProductPrice.text = "${formatter.format(product.price)} VNĐ"
        }
    }

    override fun getItemCount(): Int = products.size

    fun updateData(newProducts: List<AiProduct>) {
        products = newProducts
        notifyDataSetChanged()
    }
}
