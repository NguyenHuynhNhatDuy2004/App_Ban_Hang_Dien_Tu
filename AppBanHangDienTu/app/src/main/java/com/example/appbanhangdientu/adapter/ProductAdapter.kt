package com.example.appbanhangdientu.adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.DetailActivity
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.databinding.ViewholderProductBinding
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.review.ReviewUi
import java.text.NumberFormat
import java.util.Locale

class ProductAdapter(
    private var items: List<Product>,
    private var favoriteIds: Set<Int> = emptySet(),
    private var busyFavoriteIds: Set<Int> = emptySet(),
    private val onFavoriteClick: ((Product) -> Unit)? = null
) : RecyclerView.Adapter<ProductAdapter.ViewHolder>() {

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale.Builder().setLanguage("vi").setRegion("VN").build()
        )

    class ViewHolder(val binding: ViewholderProductBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ViewholderProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val isFavorite = favoriteIds.contains(item.id)
        val isBusy = busyFavoriteIds.contains(item.id)

        holder.binding.pic.setImageResource(item.imageResId)
        holder.binding.titleTxt.text = item.title
        if (item.reviewCount > 0) {
            holder.binding.ratingBadge.visibility = android.view.View.VISIBLE
            holder.binding.scoreTxt.text = ReviewUi.formatAverage(item.rating.toDouble())
        } else {
            holder.binding.ratingBadge.visibility = android.view.View.GONE
        }
        holder.binding.priceTxt.text = formatter.format(item.price)

        holder.binding.favBtn.setImageResource(
            if (isFavorite) R.drawable.ic_favorite_filled
            else R.drawable.ic_favorite_border
        )
        holder.binding.favBtn.setBackgroundResource(
            if (isFavorite) R.drawable.bg_favorite_active
            else R.drawable.bg_category_chip
        )
        holder.binding.favBtn.contentDescription =
            if (isFavorite) "Bỏ yêu thích ${item.title}"
            else "Thêm ${item.title} vào yêu thích"
        holder.binding.favBtn.isEnabled = !isBusy
        holder.binding.favBtn.alpha = if (isBusy) 0.5f else 1f

        holder.binding.favBtn.setOnClickListener {
            if (!isBusy) {
                onFavoriteClick?.invoke(item)
            }
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, DetailActivity::class.java)
            intent.putExtra("PRODUCT_ID", item.id)
            holder.itemView.context.startActivity(intent)
        }
    }

    fun updateProducts(newItems: List<Product>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun updateFavoriteState(
        newFavoriteIds: Set<Int>,
        newBusyIds: Set<Int> = busyFavoriteIds
    ) {
        favoriteIds = newFavoriteIds
        busyFavoriteIds = newBusyIds
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size
}
