
package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.databinding.ViewholderCategoryBinding
import com.example.appbanhangdientu.model.Category

class CategoryAdapter(
    private val items: List<Category>,
    private val onItemClick: (Category) -> Unit = {}
) : RecyclerView.Adapter<CategoryAdapter.ViewHolder>() {

    private var selectedCategory = "Tất cả"

    class ViewHolder(
        val binding: ViewholderCategoryBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        val binding =
            ViewholderCategoryBinding.inflate(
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

        val selected =
            item.title.equals(
                selectedCategory,
                ignoreCase = true
            )

        holder.binding.titleTxt.text =
            item.title

        holder.binding.titleTxt.setTextColor(
            Color.parseColor(
                if (selected) "#FFFFFF"
                else "#625DE8"
            )
        )

        holder.itemView.isSelected = selected

        holder.itemView.background =
            GradientDrawable().apply {

                cornerRadius =
                    12f * holder.itemView.resources
                        .displayMetrics.density

                setColor(
                    Color.parseColor(
                        if (selected) "#625DE8"
                        else "#EDEBFC"
                    )
                )
            }

        holder.itemView.setOnClickListener {

            setSelectedCategory(item.title)

            onItemClick(item)
        }
    }

    fun setSelectedCategory(category: String) {

        if (selectedCategory == category) return

        selectedCategory = category

        notifyDataSetChanged()
    }

    override fun getItemCount(): Int =
        items.size
}
