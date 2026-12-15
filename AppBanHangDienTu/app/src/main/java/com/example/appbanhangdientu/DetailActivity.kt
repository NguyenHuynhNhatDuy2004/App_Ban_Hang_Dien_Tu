
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityDetailBinding
import com.example.appbanhangdientu.model.Product
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class DetailActivity : BaseActivity() {

    private lateinit var binding: ActivityDetailBinding

    private var currentProduct: Product? = null

    private var productId: Int = -1

    private var isProcessing = false

    private var isFavorite = false

    private var isTogglingFavorite = false

    private var favoriteListener: ListenerRegistration? = null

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

        binding.favBtn.visibility = View.VISIBLE

        updateFavoriteIcon()

        binding.titleTxt.text = "Đang tải sản phẩm..."

        binding.priceTxt.text = ""

        binding.ratingTxt.text = ""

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
    }

    override fun onStop() {
        favoriteListener?.remove()
        favoriteListener = null
        super.onStop()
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

        binding.ratingTxt.text =
            if (product.reviewCount > 0) {

                "${product.rating} / 5 " +
                        "(${product.reviewCount} đánh giá)"

            } else {

                "Chưa có đánh giá"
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
}
