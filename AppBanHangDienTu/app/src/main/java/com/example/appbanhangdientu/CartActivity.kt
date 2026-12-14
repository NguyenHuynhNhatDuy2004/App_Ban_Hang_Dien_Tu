
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.CartAdapter
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityCartBinding
import com.example.appbanhangdientu.model.CartItem
import java.text.NumberFormat
import java.util.Locale

class CartActivity : BaseActivity() {

    private lateinit var binding: ActivityCartBinding

    private var cartItems: List<CartItem> =
        emptyList()

    private var cartAdapter: CartAdapter? = null

    private var isLoading = false

    private var hasLoadError = false

    private var isNavigating = false

    private val shippingFee = 30000.0

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityCartBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()

            return
        }

        binding.cartView.layoutManager =
            LinearLayoutManager(this)

        binding.cartView.adapter =
            CartAdapter(emptyList())

        binding.checkoutBtn.isEnabled = false

        setupListeners()

        setupBottomNavigation()
    }

    override fun onResume() {

        super.onResume()

        isNavigating = false

        if (!isFinishing &&
            FirebaseManager.isLoggedIn()
        ) {

            loadCart()
        }
    }

    // ==========================================
    // TẢI GIỎ HÀNG
    // ==========================================

    private fun loadCart() {

        if (isLoading) return

        hasLoadError = false

        binding.emptyLayout.visibility =
            View.GONE

        binding.cartView.visibility =
            View.VISIBLE

        setLoading(true)

        CartRepository.loadCart(

            context = this,

            onSuccess = { items ->

                if (isActivityValid()) {

                    cartItems = items

                    hasLoadError = false

                    displayCart()

                    setLoading(false)
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    hasLoadError = true

                    cartItems = emptyList()

                    displayCart()

                    binding.emptyLayout.visibility =
                        View.VISIBLE

                    binding.emptyTxt.text =
                        "Không thể tải giỏ hàng"

                    binding.emptyDescTxt.text =
                        error.message
                            ?: "Vui lòng kiểm tra kết nối mạng"

                    binding.continueShoppingBtn.text =
                        "Thử lại"

                    binding.cartCountTxt.text =
                        "Không thể tải dữ liệu"

                    binding.subtotalTxt.text = "—"

                    binding.shippingTxt.text = "—"

                    binding.totalTxt.text = "—"

                    setLoading(false)
                }
            }
        )
    }

    // ==========================================
    // HIỂN THỊ GIỎ HÀNG
    // ==========================================

    private fun displayCart() {

        cartAdapter = CartAdapter(

            items = cartItems,

            onIncrease = { item ->

                updateQuantity(item, 1)
            },

            onDecrease = { item ->

                updateQuantity(item, -1)
            },

            onDelete = { item ->

                confirmDelete(item)
            },

            onProductClick = { item ->

                if (!isLoading && !isNavigating) {

                    isNavigating = true

                    val intent = Intent(
                        this,
                        DetailActivity::class.java
                    )

                    intent.putExtra(
                        "PRODUCT_ID",
                        item.product.id
                    )

                    startActivity(intent)
                }
            }
        )

        binding.cartView.adapter =
            cartAdapter

        val isEmpty = cartItems.isEmpty()

        binding.cartView.visibility =
            if (isEmpty) View.GONE
            else View.VISIBLE

        binding.emptyLayout.visibility =
            if (isEmpty) View.VISIBLE
            else View.GONE

        binding.emptyTxt.text =
            "Giỏ hàng đang trống"

        binding.emptyDescTxt.text =
            "Khám phá các sản phẩm tại TechStore"

        binding.continueShoppingBtn.text =
            "Tiếp tục mua sắm"

        val totalQuantity =
            cartItems.sumOf { it.quantity }

        binding.cartCountTxt.text =
            "${cartItems.size} loại sản phẩm • " +
                    "$totalQuantity sản phẩm"

        updateSummary()
    }

    // ==========================================
    // TÍNH TỔNG TIỀN
    // ==========================================

    private fun updateSummary() {

        val subtotal =
            cartItems.sumOf { item ->

                item.product.price * item.quantity
            }

        val shipping =
            if (cartItems.isEmpty()) {
                0.0
            } else {
                shippingFee
            }

        val total = subtotal + shipping

        binding.subtotalTxt.text =
            formatter.format(subtotal)

        binding.shippingTxt.text =
            formatter.format(shipping)

        binding.totalTxt.text =
            formatter.format(total)
    }

    // ==========================================
    // TĂNG GIẢM SỐ LƯỢNG
    // ==========================================

    private fun updateQuantity(
        item: CartItem,
        change: Int
    ) {

        if (isLoading || hasLoadError) return

        val newQuantity =
            item.quantity + change

        if (newQuantity !in 1..99) {

            showMessage(
                "Số lượng phải từ 1 đến 99"
            )

            return
        }

        setLoading(true)

        CartRepository.changeQuantity(

            productId = item.product.id,

            change = change,

            onSuccess = {

                if (isActivityValid()) {

                    isLoading = false

                    loadCart()
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    showMessage(
                        error.message
                            ?: "Không thể cập nhật số lượng"
                    )

                    isLoading = false

                    loadCart()
                }
            }
        )
    }

    // ==========================================
    // XÁC NHẬN XÓA SẢN PHẨM
    // ==========================================

    private fun confirmDelete(item: CartItem) {

        if (isLoading || hasLoadError) return

        AlertDialog.Builder(this)

            .setTitle("Xóa sản phẩm")

            .setMessage(
                "Bạn có muốn xóa " +
                        "${item.product.title} khỏi giỏ hàng?"
            )

            .setNegativeButton("Hủy", null)

            .setPositiveButton("Xóa") { _, _ ->

                deleteProduct(item)
            }

            .show()
    }

    private fun deleteProduct(item: CartItem) {

        if (isLoading || hasLoadError) return

        setLoading(true)

        CartRepository.removeProduct(

            productId = item.product.id,

            onSuccess = {

                if (isActivityValid()) {

                    showMessage("Đã xóa sản phẩm")

                    isLoading = false

                    loadCart()
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    showMessage(
                        error.message
                            ?: "Không thể xóa sản phẩm"
                    )

                    isLoading = false

                    loadCart()
                }
            }
        )
    }

    // ==========================================
    // TRẠNG THÁI ĐANG XỬ LÝ
    // ==========================================

    private fun setLoading(loading: Boolean) {

        isLoading = loading

        binding.progressBar.visibility =
            if (loading) View.VISIBLE
            else View.GONE

        cartAdapter?.setBusy(loading)

        binding.checkoutBtn.isEnabled =
            !loading &&
                    !hasLoadError &&
                    !isNavigating &&
                    cartItems.isNotEmpty()

        binding.checkoutBtn.alpha =
            if (binding.checkoutBtn.isEnabled) {
                1f
            } else {
                0.5f
            }

        binding.checkoutBtn.text =
            if (loading) {

                "Đang xử lý..."

            } else {

                "Thanh toán (" +
                        cartItems.sumOf { it.quantity } +
                        ")"
            }

        binding.continueShoppingBtn.isEnabled =
            !loading
    }

    // ==========================================
    // CÁC NÚT CHỨC NĂNG
    // ==========================================

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            if (!isLoading) {

                finish()
            }
        }

        binding.checkoutBtn.setOnClickListener {

            if (isLoading ||
                hasLoadError ||
                isNavigating
            ) {
                return@setOnClickListener
            }

            if (cartItems.isEmpty()) {

                showMessage("Giỏ hàng đang trống")

                return@setOnClickListener
            }

            isNavigating = true

            binding.checkoutBtn.isEnabled = false

            startActivity(
                Intent(
                    this,
                    CheckoutActivity::class.java
                )
            )
        }

        binding.continueShoppingBtn
            .setOnClickListener {

                if (hasLoadError) {

                    loadCart()

                } else {

                    openHome()
                }
            }
    }

    // ==========================================
    // ĐIỀU HƯỚNG
    // ==========================================

    private fun setupBottomNavigation() {

        binding.homeNav.setOnClickListener {

            openHome()
        }

        binding.cartNav.setOnClickListener {

            if (!isLoading) {

                loadCart()
            }
        }

        binding.bellNav.setOnClickListener {

            if (!isLoading && !isNavigating) {

                isNavigating = true

                startActivity(
                    Intent(
                        this,
                        NotificationActivity::class.java
                    )
                )

                finish()
            }
        }

        binding.profileNav.setOnClickListener {

            if (!isLoading && !isNavigating) {

                isNavigating = true

                startActivity(
                    Intent(
                        this,
                        ProfileActivity::class.java
                    )
                )

                finish()
            }
        }
    }

    private fun openHome() {

        if (isLoading || isNavigating) return

        isNavigating = true

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP

        startActivity(intent)

        finish()
    }

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
