
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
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

    private var cartItems: List<CartItem> = emptyList()

    private var isLoading = false

    private val shippingFee = 30000.0

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding.cartView.layoutManager =
            LinearLayoutManager(this)

        binding.cartView.adapter =
            CartAdapter(emptyList())

        binding.checkoutBtn.isEnabled = false

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.checkoutBtn.setOnClickListener {

            if (cartItems.isEmpty()) {

                showMessage("Giỏ hàng đang trống")

            } else {

                startActivity(
                    Intent(this, CheckoutActivity::class.java)
                )
            }
        }

        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()

        if (FirebaseManager.isLoggedIn()) {
            loadCart()
        }
    }

    private fun loadCart() {

        isLoading = true
        binding.checkoutBtn.isEnabled = false

        CartRepository.loadCart(
            context = this,

            onSuccess = { items ->

                cartItems = items
                isLoading = false

                displayCart()
            },

            onError = {

                isLoading = false

                showMessage(
                    "Lỗi tải giỏ hàng: ${it.message}"
                )
            }
        )
    }

    private fun displayCart() {

        binding.cartView.adapter = CartAdapter(
            items = cartItems,

            onIncrease = { item ->
                updateQuantity(item, 1)
            },

            onDecrease = { item ->
                updateQuantity(item, -1)
            },

            onDelete = { item ->
                deleteProduct(item)
            }
        )

        val subtotal = cartItems.sumOf {
            it.product.price * it.quantity
        }

        val shipping = if (cartItems.isEmpty()) {
            0.0
        } else {
            shippingFee
        }

        val total = subtotal + shipping

        binding.totalTxt.text =
            formatter.format(total)

        binding.checkoutBtn.isEnabled =
            cartItems.isNotEmpty()
    }

    private fun updateQuantity(
        item: CartItem,
        change: Int
    ) {

        if (isLoading) return

        isLoading = true
        binding.checkoutBtn.isEnabled = false

        CartRepository.changeQuantity(
            productId = item.product.id,
            change = change,

            onSuccess = {
                loadCart()
            },

            onError = {

                isLoading = false

                binding.checkoutBtn.isEnabled =
                    cartItems.isNotEmpty()

                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    private fun deleteProduct(item: CartItem) {

        if (isLoading) return

        isLoading = true
        binding.checkoutBtn.isEnabled = false

        CartRepository.removeProduct(
            productId = item.product.id,

            onSuccess = {

                showMessage("Đã xóa sản phẩm")
                loadCart()
            },

            onError = {

                isLoading = false

                binding.checkoutBtn.isEnabled =
                    cartItems.isNotEmpty()

                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    private fun setupBottomNavigation() {

        binding.homeNav.setOnClickListener {

            val intent =
                Intent(this, MainActivity::class.java)

            intent.flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            startActivity(intent)
            finish()
        }

        binding.cartNav.setOnClickListener {
            loadCart()
        }

        binding.bellNav.setOnClickListener {

            startActivity(
                Intent(this, NotificationActivity::class.java)
            )

            finish()
        }

        binding.profileNav.setOnClickListener {

            startActivity(
                Intent(this, ProfileActivity::class.java)
            )

            finish()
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
