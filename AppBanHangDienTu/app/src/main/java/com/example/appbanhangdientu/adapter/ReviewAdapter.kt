package com.example.appbanhangdientu.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderReviewBinding
import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.review.ReviewUi

class ReviewAdapter(
    private val currentUid: String?,
    private val adminMode: Boolean,
    private val onDelete: (ProductReview) -> Unit = {}
) : RecyclerView.Adapter<ReviewAdapter.ViewHolder>() {

    private var items: List<ProductReview> = emptyList()

    private var busyUids: Set<String> = emptySet()

    class ViewHolder(val binding: ViewholderReviewBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ViewholderReviewBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val review = items[position]
        val isBusy = busyUids.contains(review.userId)

        ReviewUi.bindReview(
            binding = holder.binding,
            review = review,
            isMine = review.userId == currentUid,
            showDelete = adminMode,
            onDelete = { if (!isBusy) onDelete(it) }
        )

        holder.binding.deleteBtn.isEnabled = !isBusy
        holder.binding.deleteBtn.alpha = if (isBusy) 0.4f else 1f
    }

    fun submit(newItems: List<ProductReview>, newBusyUids: Set<String> = busyUids) {
        items = newItems
        busyUids = newBusyUids
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size
}

