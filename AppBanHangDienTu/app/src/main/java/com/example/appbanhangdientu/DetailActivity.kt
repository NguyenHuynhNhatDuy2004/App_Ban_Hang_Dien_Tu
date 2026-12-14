package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityDetailBinding
import com.example.appbanhangdientu.model.Product
import java.text.NumberFormat
import java.util.Locale
import com.example.appbanhangdientu.data.CartRepository

class DetailActivity : BaseActivity() {

    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.addToCartBtn.isEnabled = false
        binding.buyNowBtn.isEnabled = false

        val productId =
            intent.getIntExtra("PRODUCT_ID", -1)

        if (productId == -1) {
            showMessage("Không tìm thấy sản phẩm")
            finish()
            return
        }

        loadProduct(productId)
    }

    private fun loadProduct(productId: Int) {

        ProductRepository.getProductById(
            context = this,
            productId = productId,

            onSuccess = { product ->

                if (product != null) {
                    displayProduct(product)
                } else {
                    showMessage("Sản phẩm không tồn tại")
                    finish()
                }
            },

            onError = {
                showMessage(
                    "Lỗi tải sản phẩm: ${it.message}"
                )
            }
        )
    }

    private fun displayProduct(product: Product) {

        val formatter = NumberFormat.getCurrencyInstance(
            Locale.Builder()
                .setLanguage("vi")
                .setRegion("VN")
                .build()
        )

        binding.productImg.setImageResource(
            product.imageResId
        )

        binding.titleTxt.text = product.title

        binding.priceTxt.text =
            formatter.format(product.price)

        binding.ratingTxt.text =
            "${product.rating} (${product.reviewCount} đánh giá)"

        binding.descTxt.text = product.description


        binding.addToCartBtn.setOnClickListener {

            binding.addToCartBtn.isEnabled = false

            CartRepository.addProduct(
                productId = product.id,

                onSuccess = {

                    binding.addToCartBtn.isEnabled = true

                    showMessage(
                        "Đã thêm ${product.title} vào giỏ hàng!"
                    )

                    startActivity(
                        Intent(this, CartActivity::class.java)
                    )
                },

                onError = {

                    binding.addToCartBtn.isEnabled = true

                    showMessage("Lỗi: ${it.message}")
                }
            )
        }

        binding.buyNowBtn.setOnClickListener {

            binding.buyNowBtn.isEnabled = false

            CartRepository.addProduct(
                productId = product.id,

                onSuccess = {

                    binding.buyNowBtn.isEnabled = true

                    startActivity(
                        Intent(this, CartActivity::class.java)
                    )
                },

                onError = {

                    binding.buyNowBtn.isEnabled = true

                    showMessage("Lỗi: ${it.message}")
                }
            )
        }


        binding.addToCartBtn.setOnClickListener {

            showMessage("Giỏ hàng chưa được kết nối database")

            startActivity(
                Intent(this, CartActivity::class.java)
            )
        }

        binding.buyNowBtn.setOnClickListener {

            binding.buyNowBtn.isEnabled = false

            CartRepository.addProduct(
                productId = product.id,

                onSuccess = {

                    binding.buyNowBtn.isEnabled = true

                    startActivity(
                        Intent(this, CheckoutActivity::class.java)
                    )
                },

                onError = {

                    binding.buyNowBtn.isEnabled = true

                    showMessage("Lỗi: ${it.message}")
                }
            )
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
