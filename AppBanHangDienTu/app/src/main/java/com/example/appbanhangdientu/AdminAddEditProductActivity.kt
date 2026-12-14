
package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.data.AdminProductRepository
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityAdminAddEditProductBinding
import com.google.firebase.firestore.FirebaseFirestore

class AdminAddEditProductActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminAddEditProductBinding

    private var productId: Int? = null
    private var categories = emptyList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminAddEditProductBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        productId = intent.getIntExtra("PRODUCT_ID", -1)
            .takeIf { it != -1 }

        binding.backBtn.setOnClickListener { finish() }

        binding.saveBtn.isEnabled = false

        binding.saveBtn.setOnClickListener {
            saveProduct()
        }

        loadCategories()
    }

    private fun loadCategories() {

        FirebaseFirestore.getInstance()
            .collection("categories")
            .get()
            .addOnSuccessListener { snapshot ->

                categories = snapshot.documents
                    .mapNotNull { it.getString("title") }
                    .filter { it != "Tất cả" }

                loadProduct()

            }.addOnFailureListener {
                showMessage("Không thể tải danh mục")
            }
    }

    private fun loadProduct() {

        val id = productId

        if (id == null) {

            binding.formTitle.text = "Thêm sản phẩm mới"
            binding.saveBtn.isEnabled = true
            return
        }

        binding.formTitle.text = "Chỉnh sửa sản phẩm"

        ProductRepository.getProductById(
            context = this,
            productId = id,

            onSuccess = { product ->

                if (product == null) {
                    showMessage("Sản phẩm không tồn tại")
                    finish()
                } else {

                    binding.titleEdt.setText(product.title)
                    binding.categoryEdt.setText(product.category)
                    binding.priceEdt.setText(product.price.toString())
                    binding.descEdt.setText(product.description)

                    binding.saveBtn.isEnabled = true
                }
            },

            onError = {
                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    private fun saveProduct() {

        val title = binding.titleEdt.text.toString().trim()
        val category = binding.categoryEdt.text.toString().trim()
        val description = binding.descEdt.text.toString().trim()
        val price = binding.priceEdt.text.toString().toDoubleOrNull()

        if (title.isBlank()) {
            binding.titleEdt.error = "Nhập tên sản phẩm"
            return
        }

        if (category !in categories) {
            binding.categoryEdt.error =
                "Danh mục hợp lệ: ${categories.joinToString()}"
            return
        }

        if (price == null || !price.isFinite() || price <= 0) {
            binding.priceEdt.error = "Giá không hợp lệ"
            return
        }

        if (description.isBlank()) {
            binding.descEdt.error = "Nhập mô tả sản phẩm"
            return
        }

        binding.saveBtn.isEnabled = false

        AdminProductRepository.saveProduct(
            productId = productId,
            title = title,
            category = category,
            price = price,
            description = description,

            onSuccess = {
                showMessage("Lưu sản phẩm thành công")
                finish()
            },

            onError = {
                binding.saveBtn.isEnabled = true
                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
