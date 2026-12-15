package com.example.appbanhangdientu.review

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.example.appbanhangdientu.databinding.ViewholderReviewBinding
import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.model.ReviewSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReviewUi {

    private val dateFormatter =
        SimpleDateFormat("dd/MM/yyyy", Locale.Builder().setLanguage("vi").setRegion("VN").build())

    fun ratingLabel(rating: Int): String {
        return when (rating) {
            1 -> "Rất tệ"
            2 -> "Không hài lòng"
            3 -> "Bình thường"
            4 -> "Hài lòng"
            5 -> "Tuyệt vời"
            else -> "Chạm để chọn số sao"
        }
    }

    fun formatAverage(value: Double): String =
        String.format(Locale.US, "%.1f", value)

    fun bindReview(
        binding: ViewholderReviewBinding,
        review: ProductReview,
        isMine: Boolean,
        showDelete: Boolean,
        onDelete: (ProductReview) -> Unit = {}
    ) {
        val name = review.userName.ifBlank { "Khách hàng" }

        binding.avatarTxt.text = name.trim()
            .split(Regex("\\s+"))
            .lastOrNull()
            ?.firstOrNull()
            ?.uppercaseChar()
            ?.toString()
            ?: "K"

        binding.userNameTxt.text = name
        binding.mineTagTxt.visibility = if (isMine) View.VISIBLE else View.GONE
        binding.ratingBar.rating = review.rating.toFloat()

        val timeMillis = maxOf(review.updatedAtMillis, review.createdAtMillis)
        val isEdited = review.updatedAtMillis > 0L &&
            review.createdAtMillis > 0L &&
            review.updatedAtMillis - review.createdAtMillis > 60_000L
        binding.dateTxt.text = when {
            timeMillis <= 0L -> "Vừa xong"
            isEdited -> "${dateFormatter.format(Date(timeMillis))} • đã chỉnh sửa"
            else -> dateFormatter.format(Date(timeMillis))
        }

        binding.commentTxt.text = review.comment.ifBlank { "Khách hàng không để lại bình luận." }
        binding.commentTxt.setTextColor(
            Color.parseColor(if (review.comment.isBlank()) "#94A3B8" else "#424242")
        )

        binding.verifiedTxt.visibility =
            if (review.orderId.isNotBlank()) View.VISIBLE else View.GONE

        binding.deleteBtn.visibility = if (showDelete) View.VISIBLE else View.GONE
        binding.deleteBtn.setOnClickListener {
            onDelete(review)
        }
    }

    /**
     * Vẽ 5 dòng tỉ lệ sao (5★ → 1★) vào container.
     */
    fun bindDistribution(container: LinearLayout, summary: ReviewSummary) {
        container.removeAllViews()
        val context = container.context
        val density = context.resources.displayMetrics.density

        (5 downTo 1).forEach { star ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (4 * density).toInt() }
            }

            val label = TextView(context).apply {
                text = "$star★"
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(
                    (30 * density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val bar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = summary.percentOf(star)
                progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#FFB300"))
                progressBackgroundTintList =
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#E5E7EB"))
                layoutParams = LinearLayout.LayoutParams(0, (8 * density).toInt(), 1f)
            }

            val count = TextView(context).apply {
                text = (summary.starCounts[star] ?: 0).toString()
                textSize = 12f
                gravity = Gravity.END
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(
                    (28 * density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            row.addView(label)
            row.addView(bar)
            row.addView(count)
            container.addView(row)
        }
    }
}

