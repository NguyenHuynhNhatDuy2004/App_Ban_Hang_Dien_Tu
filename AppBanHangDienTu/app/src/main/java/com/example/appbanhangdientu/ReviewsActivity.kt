package com.example.appbanhangdientu

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.ReviewAdapter
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ReviewRepository
import com.example.appbanhangdientu.databinding.ActivityReviewsBinding
import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.review.ReviewEditor
import com.example.appbanhangdientu.review.ReviewUi
import com.google.firebase.firestore.ListenerRegistration

class ReviewsActivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = !adminMode

    override fun chatContextProductId(): Int? = productId.takeIf { it > 0 }

    companion object {
        const val EXTRA_PRODUCT_ID = "PRODUCT_ID"
        const val EXTRA_PRODUCT_TITLE = "PRODUCT_TITLE"
        const val EXTRA_ADMIN_MODE = "ADMIN_MODE"
    }

    private lateinit var binding: ActivityReviewsBinding

    private lateinit var adapter: ReviewAdapter

    private lateinit var reviewEditor: ReviewEditor

    private var reviewListener: ListenerRegistration? = null

    private var productId = -1

    private var productTitle = ""

    private var adminMode = false

    private var allReviews: List<ProductReview> = emptyList()

    /** 0 = tất cả, 1..5 = lọc theo số sao */
    private var selectedStar = 0

    private val busyUids = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityReviewsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        productId = intent.getIntExtra(EXTRA_PRODUCT_ID, -1)
        productTitle = intent.getStringExtra(EXTRA_PRODUCT_TITLE).orEmpty()
        adminMode = intent.getBooleanExtra(EXTRA_ADMIN_MODE, false)
        selectedStar = savedInstanceState?.getInt("STAR") ?: 0

        if (productId <= 0) {
            Toast.makeText(this, "Không tìm thấy sản phẩm", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        reviewEditor = ReviewEditor(this)

        binding.screenTitleTxt.text =
            if (adminMode) "Quản lý đánh giá" else "Đánh giá sản phẩm"
        binding.productTitleTxt.text = productTitle
        binding.adminHintTxt.visibility = if (adminMode) View.VISIBLE else View.GONE
        binding.writeReviewBtn.visibility = if (adminMode) View.GONE else View.VISIBLE

        adapter = ReviewAdapter(
            currentUid = FirebaseManager.currentUserId,
            adminMode = adminMode,
            onDelete = { review -> confirmAdminDelete(review) }
        )
        binding.reviewView.layoutManager = LinearLayoutManager(this)
        binding.reviewView.adapter = adapter

        binding.backBtn.setOnClickListener { finish() }
        binding.retryBtn.setOnClickListener { listenReviews() }
        binding.writeReviewBtn.setOnClickListener {
            reviewEditor.open(productId, productTitle)
        }

        renderFilters()
    }

    override fun onStart() {
        super.onStart()
        if (productId > 0) listenReviews()
    }

    override fun onStop() {
        reviewListener?.remove()
        reviewListener = null
        super.onStop()
    }

    override fun onDestroy() {
        if (::reviewEditor.isInitialized) reviewEditor.dismiss()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("STAR", selectedStar)
        super.onSaveInstanceState(outState)
    }

    private fun listenReviews() {
        reviewListener?.remove()

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyLayout.visibility = View.GONE
        binding.retryBtn.visibility = View.GONE

        reviewListener = ReviewRepository.listenReviews(
            productId = productId,
            onSuccess = { reviews ->
                if (!isActivityValid()) return@listenReviews
                allReviews = reviews
                binding.progressBar.visibility = View.GONE
                render()
            },
            onError = { error ->
                if (!isActivityValid()) return@listenReviews
                binding.progressBar.visibility = View.GONE
                binding.summaryLayout.visibility = View.GONE
                binding.reviewView.visibility = View.GONE
                binding.emptyLayout.visibility = View.VISIBLE
                binding.emptyTxt.text =
                    ReviewRepository.friendlyErrorMessage(error, "Không thể tải đánh giá")
                binding.retryBtn.visibility = View.VISIBLE
            }
        )
    }

    private fun render() {
        val summary = ReviewRepository.computeSummary(allReviews)
        val myUid = FirebaseManager.currentUserId

        binding.writeReviewBtn.text =
            if (myUid != null && allReviews.any { it.userId == myUid }) {
                "Sửa đánh giá của bạn"
            } else {
                "Viết đánh giá"
            }

        if (summary.count > 0) {
            binding.summaryLayout.visibility = View.VISIBLE
            binding.averageRatingTxt.text = ReviewUi.formatAverage(summary.average)
            binding.averageRatingBar.rating = summary.average.toFloat()
            binding.totalReviewsTxt.text = "${summary.count} đánh giá"
            ReviewUi.bindDistribution(binding.distributionContainer, summary)
        } else {
            binding.summaryLayout.visibility = View.GONE
        }

        renderFilters()

        val filtered = if (selectedStar == 0) {
            allReviews
        } else {
            allReviews.filter { it.rating == selectedStar }
        }

        adapter.submit(filtered, busyUids.toSet())

        val isEmpty = filtered.isEmpty()
        binding.reviewView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.emptyLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.retryBtn.visibility = View.GONE
        binding.emptyTxt.text = when {
            allReviews.isEmpty() -> "Chưa có đánh giá nào cho sản phẩm này."
            else -> "Chưa có đánh giá $selectedStar sao."
        }
    }

    private fun renderFilters() {
        val container = binding.filterContainer
        container.removeAllViews()
        val density = resources.displayMetrics.density

        val options = listOf(0, 5, 4, 3, 2, 1)
        options.forEach { star ->
            val count = if (star == 0) {
                allReviews.size
            } else {
                allReviews.count { it.rating == star }
            }
            val selected = star == selectedStar

            val chip = TextView(this).apply {
                text = if (star == 0) "Tất cả ($count)" else "$star★ ($count)"
                textSize = 13f
                setTextColor(Color.parseColor(if (selected) "#FFFFFF" else "#625DE8"))
                setPadding(
                    (14 * density).toInt(),
                    (8 * density).toInt(),
                    (14 * density).toInt(),
                    (8 * density).toInt()
                )
                minHeight = (40 * density).toInt()
                gravity = android.view.Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = 18 * density
                    setColor(Color.parseColor(if (selected) "#625DE8" else "#EDEBFC"))
                }
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (8 * density).toInt() }
                setOnClickListener {
                    if (selectedStar != star) {
                        selectedStar = star
                        render()
                    }
                }
            }
            container.addView(chip)
        }
    }

    private fun confirmAdminDelete(review: ProductReview) {
        if (!adminMode || busyUids.contains(review.userId)) return

        AlertDialog.Builder(this)
            .setTitle("Xoá bình luận")
            .setMessage(
                "Xoá đánh giá ${review.rating}★ của \"${review.userName}\"?\n" +
                    "Điểm trung bình của sản phẩm sẽ được tính lại."
            )
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xoá") { _, _ -> deleteAsAdmin(review) }
            .show()
    }

    private fun deleteAsAdmin(review: ProductReview) {
        busyUids.add(review.userId)
        adapter.submit(currentFiltered(), busyUids.toSet())

        ReviewRepository.deleteReview(
            productId = productId,
            reviewerUid = review.userId,
            onSuccess = {
                if (!isActivityValid()) return@deleteReview
                busyUids.remove(review.userId)
                Toast.makeText(this, "Đã xoá bình luận", Toast.LENGTH_SHORT).show()
                render()
            },
            onError = { error ->
                if (!isActivityValid()) return@deleteReview
                busyUids.remove(review.userId)
                adapter.submit(currentFiltered(), busyUids.toSet())
                Toast.makeText(
                    this,
                    ReviewRepository.friendlyErrorMessage(error, "Không thể xoá bình luận"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun currentFiltered(): List<ProductReview> =
        if (selectedStar == 0) allReviews else allReviews.filter { it.rating == selectedStar }

    private fun isActivityValid(): Boolean = !isFinishing && !isDestroyed
}

