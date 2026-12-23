
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.data.ReviewRepository
import com.example.appbanhangdientu.databinding.ActivityDetailBinding
import com.example.appbanhangdientu.databinding.ViewholderReviewBinding
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.review.ReviewEditor
import com.example.appbanhangdientu.review.ReviewUi
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class DetailActivity : BaseActivity() {

    override fun chatContextProductId(): Int? = productId.takeIf { it > 0 }

    private lateinit var binding: ActivityDetailBinding

    private var currentProduct: Product? = null

    private var productId: Int = -1

    private var isProcessing = false

    private var isFavorite = false

    private var isTogglingFavorite = false

    private var favoriteListener: ListenerRegistration? = null

    private var reviewListener: ListenerRegistration? = null

    private var reviews: List<ProductReview> = emptyList()

    private lateinit var reviewEditor: ReviewEditor

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityDetailBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        setupListeners()

        reviewEditor = ReviewEditor(this)

        binding.favBtn.visibility = View.VISIBLE

        updateFavoriteIcon()

        binding.titleTxt.text = "Đang tải sản phẩm..."

        binding.priceTxt.text = ""

        binding.ratingTxt.text = ""

        binding.ratingBadge.visibility = View.GONE

        binding.descTxt.text = ""

        updateButtons()

        productId =
            intent.getIntExtra("PRODUCT_ID", -1)

        if (productId <= 0) {

            showMessage("Không tìm thấy sản phẩm")

            finish()

            return
        }

        loadProduct(productId)
    }

    override fun onStart() {
        super.onStart()

        if (productId > 0 && FirebaseManager.isLoggedIn()) {
            listenFavoriteState()
        }

        if (productId > 0) {
            listenReviews()
        }
    }

    override fun onStop() {
        favoriteListener?.remove()
        favoriteListener = null
        reviewListener?.remove()
        reviewListener = null
        super.onStop()
    }

    override fun onDestroy() {
        if (::reviewEditor.isInitialized) {
            reviewEditor.dismiss()
        }
        super.onDestroy()
    }

    // ==========================================
    // THIẾT LẬP SỰ KIỆN
    // ==========================================

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            if (!isProcessing) {
                finish()
            }
        }

        binding.favBtn.setOnClickListener {

            toggleFavorite()
        }

        binding.addToCartBtn.setOnClickListener {

            addProductToCart(false)
        }

        binding.buyNowBtn.setOnClickListener {

            addProductToCart(true)
        }

        binding.writeReviewBtn.setOnClickListener {

            val product = currentProduct ?: return@setOnClickListener

            reviewEditor.open(product.id, product.title)
        }

        binding.viewAllReviewsBtn.setOnClickListener {

            val product = currentProduct ?: return@setOnClickListener

            val intent = Intent(this, ReviewsActivity::class.java)
            intent.putExtra(ReviewsActivity.EXTRA_PRODUCT_ID, product.id)
            intent.putExtra(ReviewsActivity.EXTRA_PRODUCT_TITLE, product.title)
            startActivity(intent)
        }
    }

    // ==========================================
    // TẢI SẢN PHẨM FIREBASE
    // ==========================================

    private fun loadProduct(productId: Int) {

        ProductRepository.getProductById(

            context = this,

            productId = productId,

            onSuccess = { product ->

                if (!isFinishing && !isDestroyed) {

                    if (product == null) {

                        showMessage(
                            "Sản phẩm không còn kinh doanh"
                        )

                        finish()

                    } else {

                        currentProduct = product

                        displayProduct(product)

                        updateButtons()
                    }
                }
            },

            onError = { error ->

                if (!isFinishing && !isDestroyed) {

                    binding.titleTxt.text =
                        "Không thể tải sản phẩm"

                    showMessage(
                        "Lỗi: ${error.message}"
                    )

                    updateButtons()
                }
            }
        )
    }

    // ==========================================
    // HIỂN THỊ SẢN PHẨM
    // ==========================================

    private fun displayProduct(product: Product) {

        binding.productImg.setImageResource(
            product.imageResId
        )

        binding.titleTxt.text =
            product.title

        binding.priceTxt.text =
            formatter.format(product.price)

        if (reviews.isEmpty()) {
            updateRatingBadge(product.rating.toDouble(), product.reviewCount)
        }

        binding.descTxt.text = buildString {

            append(product.description)

            if (product.specifications.isNotEmpty()) {

                append("\n\nTHÔNG SỐ KỸ THUẬT\n\n")

                product.specifications.forEach {
                        (key, value) ->

                    if (key != "performance") {

                        append("• ")

                        append(formatSpecName(key))

                        append(": ")

                        append(formatSpecValue(key, value))

                        append("\n")
                    }
                }
            }
        }
    }

    // ==========================================
    // THÊM GIỎ HÀNG / MUA NGAY
    // ==========================================


    private fun addProductToCart(buyNow: Boolean) {

        val product = currentProduct ?: return

        if (isProcessing) return

        // MUA NGAY: Không thêm vào giỏ hàng

        if (buyNow) {

            val intent = Intent(
                this,
                CheckoutActivity::class.java
            )

            intent.putExtra(
                "BUY_NOW_PRODUCT_ID",
                product.id
            )

            startActivity(intent)

            return
        }

        // THÊM VÀO GIỎ HÀNG

        isProcessing = true

        updateButtons()

        CartRepository.addProduct(

            productId = product.id,

            onSuccess = {

                if (!isFinishing && !isDestroyed) {

                    isProcessing = false

                    updateButtons()

                    showMessage(
                        "Đã thêm ${product.title} vào giỏ hàng"
                    )

                    startActivity(
                        Intent(
                            this,
                            CartActivity::class.java
                        )
                    )
                }
            },

            onError = { error ->

                if (!isFinishing && !isDestroyed) {

                    isProcessing = false

                    updateButtons()

                    showMessage(
                        error.message
                            ?: "Không thể thêm sản phẩm"
                    )
                }
            }
        )
    }


    // ==========================================
    // TRẠNG THÁI NÚT BẤM
    // ==========================================

    private fun updateButtons() {

        val enabled =
            currentProduct != null && !isProcessing

        binding.addToCartBtn.isEnabled = enabled

        binding.buyNowBtn.isEnabled = enabled

        binding.favBtn.isEnabled =
            currentProduct != null && !isTogglingFavorite

        binding.favBtn.alpha =
            if (binding.favBtn.isEnabled) 1f else 0.45f

        binding.addToCartBtn.text =
            if (isProcessing) {

                "Đang xử lý..."

            } else {

                "Thêm giỏ hàng"
            }

        binding.buyNowBtn.text =
            "Mua ngay"
    }

    private fun listenFavoriteState() {

        favoriteListener?.remove()

        favoriteListener =
            FavoriteRepository.listenFavoriteIds(

                context = this,

                onSuccess = { ids ->

                    if (!isFinishing && !isDestroyed) {

                        isFavorite = ids.contains(productId)

                        updateFavoriteIcon()
                    }
                },

                onError = {}
            )
    }

    private fun toggleFavorite() {

        val product = currentProduct ?: return

        if (isTogglingFavorite) return

        if (!FirebaseManager.isLoggedIn()) {

            showMessage("Vui lòng đăng nhập để lưu sản phẩm yêu thích")

            startActivity(Intent(this, LoginActivity::class.java))

            return
        }

        val wasFavorite = isFavorite

        isTogglingFavorite = true

        isFavorite = !wasFavorite

        updateFavoriteIcon()

        updateButtons()

        FavoriteRepository.toggleFavorite(

            context = this,

            productId = product.id,

            onSuccess = { newFavoriteState ->

                if (!isFinishing && !isDestroyed) {

                    isTogglingFavorite = false

                    isFavorite = newFavoriteState

                    updateFavoriteIcon()

                    updateButtons()

                    showMessage(
                        if (newFavoriteState) {
                            "Đã thêm ${product.title} vào yêu thích"
                        } else {
                            "Đã bỏ ${product.title} khỏi yêu thích"
                        }
                    )
                }
            },

            onError = { error ->

                if (!isFinishing && !isDestroyed) {

                    isTogglingFavorite = false

                    isFavorite = wasFavorite

                    updateFavoriteIcon()

                    updateButtons()

                    showMessage(
                        error.message
                            ?: "Không thể cập nhật yêu thích"
                    )
                }
            }
        )
    }

    private fun updateFavoriteIcon() {

        binding.favBtn.setImageResource(
            if (isFavorite) R.drawable.ic_favorite_filled
            else R.drawable.ic_favorite_border
        )

        binding.favBtn.contentDescription =
            if (isFavorite) "Bỏ yêu thích" else "Thêm vào yêu thích"
    }

    // ==========================================
    // TÊN THÔNG SỐ KỸ THUẬT
    // ==========================================

    private fun formatSpecName(key: String): String {

        return when (key) {

            "socket" -> "Socket CPU"

            "cores" -> "Số nhân"

            "threads" -> "Số luồng"

            "power" -> "Công suất"

            "integratedGraphics" ->
                "Đồ họa tích hợp"

            "chipset" -> "Chipset"

            "ramType" -> "Chuẩn RAM"

            "formFactor" -> "Kích thước"

            "storageInterface" ->
                "Chuẩn lưu trữ hỗ trợ"

            "capacity" -> "Dung lượng"

            "speed" -> "Tốc độ"

            "vram" -> "Bộ nhớ đồ họa"

            "recommendedPsu" ->
                "Nguồn khuyến nghị"

            "interface" -> "Chuẩn kết nối"

            "wattage" -> "Công suất nguồn"

            "supportedPsu" ->
                "Chuẩn nguồn hỗ trợ"

            else -> key
        }
    }

    private fun formatSpecValue(
        key: String,
        value: String
    ): String {

        return when (key) {

            "power",
            "recommendedPsu",
            "wattage" -> {

                if (value.toDoubleOrNull() != null) {
                    "$value W"
                } else {
                    value
                }
            }

            "vram",
            "capacity" -> {

                if (value.toDoubleOrNull() != null) {
                    "$value GB"
                } else {
                    value
                }
            }

            "integratedGraphics" -> {

                when (value.lowercase()) {

                    "true", "yes" -> "Có"

                    "false", "no" -> "Không"

                    else -> value
                }
            }

            else -> value
        }
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    // ==========================================
    // ĐÁNH GIÁ SẢN PHẨM
    // ==========================================

    private fun listenReviews() {

        reviewListener?.remove()

        binding.reviewProgressBar.visibility = View.VISIBLE

        reviewListener =
            ReviewRepository.listenReviews(

                productId = productId,

                onSuccess = { items ->

                    if (!isFinishing && !isDestroyed) {

                        reviews = items

                        binding.reviewProgressBar.visibility = View.GONE

                        displayReviews()
                    }
                },

                onError = { error ->

                    if (!isFinishing && !isDestroyed) {

                        binding.reviewProgressBar.visibility = View.GONE

                        binding.reviewSummaryLayout.visibility = View.GONE

                        binding.reviewPreviewContainer.removeAllViews()

                        binding.viewAllReviewsBtn.visibility = View.GONE

                        binding.emptyReviewTxt.visibility = View.VISIBLE

                        binding.emptyReviewTxt.text =
                            ReviewRepository.friendlyErrorMessage(
                                error,
                                "Không thể tải đánh giá"
                            )
                    }
                }
            )
    }

    private fun displayReviews() {

        val summary = ReviewRepository.computeSummary(reviews)

        val myUid = FirebaseManager.currentUserId

        val hasMyReview = myUid != null && reviews.any { it.userId == myUid }

        updateRatingBadge(summary.average, summary.count)

        binding.writeReviewBtn.text =
            if (hasMyReview) "Sửa đánh giá của bạn" else "Viết đánh giá"

        if (summary.count == 0) {

            binding.reviewCountHeaderTxt.text = ""

            binding.reviewSummaryLayout.visibility = View.GONE

            binding.emptyReviewTxt.visibility = View.VISIBLE

            binding.emptyReviewTxt.text =
                "Chưa có đánh giá nào cho sản phẩm này.\n" +
                        "Hãy là người đầu tiên sau khi mua hàng!"

            binding.reviewPreviewContainer.removeAllViews()

            binding.viewAllReviewsBtn.visibility = View.GONE

            return
        }

        binding.reviewCountHeaderTxt.text = "${summary.count} đánh giá"

        binding.emptyReviewTxt.visibility = View.GONE

        binding.reviewSummaryLayout.visibility = View.VISIBLE

        binding.averageRatingTxt.text = ReviewUi.formatAverage(summary.average)

        binding.averageRatingBar.rating = summary.average.toFloat()

        binding.totalReviewsTxt.text = "${summary.count} đánh giá"

        ReviewUi.bindDistribution(binding.distributionContainer, summary)

        binding.reviewPreviewContainer.removeAllViews()

        reviews.take(3).forEach { review ->

            val itemBinding = ViewholderReviewBinding.inflate(
                layoutInflater,
                binding.reviewPreviewContainer,
                false
            )

            ReviewUi.bindReview(
                binding = itemBinding,
                review = review,
                isMine = review.userId == myUid,
                showDelete = false
            )

            binding.reviewPreviewContainer.addView(itemBinding.root)
        }

        binding.viewAllReviewsBtn.visibility = View.VISIBLE

        binding.viewAllReviewsBtn.text =
            "Xem tất cả ${summary.count} đánh giá"
    }

    private fun updateRatingBadge(average: Double, count: Int) {

        if (count <= 0) {

            binding.ratingBadge.visibility = View.GONE

            binding.ratingTxt.text = ""

            return
        }

        binding.ratingBadge.visibility = View.VISIBLE

        binding.ratingTxt.text =
            "${ReviewUi.formatAverage(average)} ($count đánh giá)"
    }
}
