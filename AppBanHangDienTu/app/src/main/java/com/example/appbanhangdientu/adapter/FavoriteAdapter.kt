package com.example.appbanhangdientu.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderFavoriteBinding
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.review.ReviewUi
import java.text.NumberFormat
import java.util.Locale

class FavoriteAdapter(
    private var items: List<Product> = emptyList(),
    private var busyIds: Set<Int> = emptySet(),
    private val onProductClick: (Product) -> Unit = {},
    private val onRemoveFavorite: (Product) -> Unit = {},
    private val onAddToCart: (Product) -> Unit = {}
) : RecyclerView.Adapter<FavoriteAdapter.ViewHolder>() {

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale.Builder().setLanguage("vi").setRegion("VN").build()
        )

    class ViewHolder(val binding: ViewholderFavoriteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ViewholderFavoriteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = items[position]
        val isBusy = busyIds.contains(product.id)
        val binding = holder.binding

        binding.pic.setImageResource(product.imageResId)
        binding.titleTxt.text = product.title
        binding.categoryTxt.text = product.category.ifBlank { "Sản phẩm" }
        if (product.reviewCount > 0) {
            binding.ratingRow.visibility = android.view.View.VISIBLE
            binding.ratingTxt.text =
                "${ReviewUi.formatAverage(product.rating.toDouble())} (${product.reviewCount} đánh giá)"
        } else {
            binding.ratingRow.visibility = android.view.View.GONE
        }
        binding.priceTxt.text = formatter.format(product.price)

        binding.favBtn.isEnabled = !isBusy
        binding.addToCartBtn.isEnabled = !isBusy
        binding.viewDetailBtn.isEnabled = !isBusy
        binding.favBtn.alpha = if (isBusy) 0.5f else 1f
        binding.addToCartBtn.alpha = if (isBusy) 0.5f else 1f

        binding.favBtn.setOnClickListener {
            if (!isBusy) onRemoveFavorite(product)
        }

        binding.addToCartBtn.setOnClickListener {
            if (!isBusy) onAddToCart(product)
        }

        binding.viewDetailBtn.setOnClickListener {
            if (!isBusy) onProductClick(product)
        }

        holder.itemView.setOnClickListener {
            if (!isBusy) onProductClick(product)
        }
    }

    fun updateData(newItems: List<Product>, newBusyIds: Set<Int>) {
        items = newItems
        busyIds = newBusyIds
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size
}

