package com.example.appbanhangdientu.adapter

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.appbanhangdientu.chatbot.TechStoreBotEngine
import com.example.appbanhangdientu.databinding.ItemChatBotBinding
import com.example.appbanhangdientu.databinding.ItemChatProductBinding
import com.example.appbanhangdientu.databinding.ItemChatUserBinding
import com.example.appbanhangdientu.model.ChatAction
import com.example.appbanhangdientu.model.ChatMessage
import com.example.appbanhangdientu.model.Product
import java.util.Locale

class ChatAdapter(
    private val onProductDetailClick: (Product) -> Unit,
    private val onAddToCartClick: (Product) -> Unit,
    private val onActionClick: (ChatAction) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_USER = 1
        private const val TYPE_BOT = 2
    }

    private var items: List<ChatMessage> = emptyList()

    fun submitMessages(messages: List<ChatMessage>) {
        items = messages
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (items[position].isUser) TYPE_USER else TYPE_BOT

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_USER) {
            UserHolder(ItemChatUserBinding.inflate(inflater, parent, false))
        } else {
            BotHolder(ItemChatBotBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = items[position]
        when (holder) {
            is UserHolder -> holder.binding.messageTxt.text = message.text
            is BotHolder -> bindBotMessage(holder.binding, message)
        }
    }

    private fun bindBotMessage(binding: ItemChatBotBinding, message: ChatMessage) {
        binding.messageTxt.text = if (message.isTyping) "Đang tìm gợi ý..." else message.text
        binding.messageTxt.setTypeface(null, if (message.isTyping) Typeface.ITALIC else Typeface.NORMAL)
        binding.messageTxt.setTextColor(
            Color.parseColor(if (message.isTyping) "#64748B" else "#1E293B")
        )

        bindProducts(binding, message.products)
        bindActions(binding, message.actions)
    }

    private fun bindProducts(binding: ItemChatBotBinding, products: List<Product>) {
        binding.productsContainer.removeAllViews()
        if (products.isEmpty()) {
            binding.productsContainer.visibility = View.GONE
            return
        }

        binding.productsContainer.visibility = View.VISIBLE
        val inflater = LayoutInflater.from(binding.root.context)

        for (product in products) {
            val card = ItemChatProductBinding.inflate(inflater, binding.productsContainer, false)
            card.productImg.setImageResource(product.imageResId)
            card.productTitleTxt.text = product.title
            card.productPriceTxt.text = TechStoreBotEngine.formatVnd(product.price)

            if (product.reviewCount > 0) {
                card.productRatingTxt.visibility = View.VISIBLE
                card.productRatingTxt.text =
                    "★ ${String.format(Locale.US, "%.1f", product.rating)} (${product.reviewCount})"
            } else {
                card.productRatingTxt.visibility = View.GONE
            }

            card.detailBtn.setOnClickListener { onProductDetailClick(product) }
            card.addCartBtn.setOnClickListener { onAddToCartClick(product) }
            binding.productsContainer.addView(card.root)
        }
    }

    private fun bindActions(binding: ItemChatBotBinding, actions: List<ChatAction>) {
        binding.actionsContainer.removeAllViews()
        if (actions.isEmpty()) {
            binding.actionsScroll.visibility = View.GONE
            return
        }

        binding.actionsScroll.visibility = View.VISIBLE
        val context = binding.root.context
        val density = context.resources.displayMetrics.density

        for (action in actions) {
            val chip = TextView(context).apply {
                text = action.label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#625DE8"))
                setPadding(
                    (12 * density).toInt(),
                    (7 * density).toInt(),
                    (12 * density).toInt(),
                    (7 * density).toInt()
                )
                background = GradientDrawable().apply {
                    cornerRadius = 16f * density
                    setColor(Color.parseColor("#EDEBFC"))
                    setStroke((1 * density).toInt(), Color.parseColor("#D1C4E9"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                setOnClickListener { onActionClick(action) }
            }
            binding.actionsContainer.addView(chip)
        }
    }

    private class UserHolder(val binding: ItemChatUserBinding) : RecyclerView.ViewHolder(binding.root)
    private class BotHolder(val binding: ItemChatBotBinding) : RecyclerView.ViewHolder(binding.root)
}

