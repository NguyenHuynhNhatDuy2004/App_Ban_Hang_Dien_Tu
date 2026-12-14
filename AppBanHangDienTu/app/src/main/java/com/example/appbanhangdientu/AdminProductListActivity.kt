
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.AdminProductAdapter
import com.example.appbanhangdientu.data.AdminProductRepository
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityAdminProductListBinding
import com.example.appbanhangdientu.model.Product
import com.google.firebase.firestore.ListenerRegistration

class AdminProductListActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminProductListBinding

    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminProductListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.productRecyclerView.layoutManager =
            LinearLayoutManager(this)

        binding.backBtn.setOnClickListener { finish() }

        binding.addProductBtn.setOnClickListener {
            startActivity(
                Intent(this, AdminAddEditProductActivity::class.java)
            )
        }
    }

    override fun onStart() {
        super.onStart()

        listener = ProductRepository.listenProducts(
            context = this,

            onSuccess = { products ->

                binding.productRecyclerView.adapter =
                    AdminProductAdapter(
                        items = products.toMutableList(),

                        onEditClick = { product ->

                            val intent = Intent(
                                this,
                                AdminAddEditProductActivity::class.java
                            )

                            intent.putExtra("PRODUCT_ID", product.id)
                            startActivity(intent)
                        },

                        onDeleteClick = { product ->
                            confirmDelete(product)
                        }
                    )
            },

            onError = {
                showMessage("Lỗi: ${it.message}")
            }
        )
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    private fun confirmDelete(product: Product) {

        AlertDialog.Builder(this)
            .setTitle("Ngừng kinh doanh sản phẩm")
            .setMessage("Bạn muốn ẩn ${product.title}?")
            .setPositiveButton("Đồng ý") { _, _ ->

                AdminProductRepository.deleteProduct(
                    productId = product.id,

                    onSuccess = {
                        showMessage("Đã ẩn sản phẩm")
                    },

                    onError = {
                        showMessage("Lỗi: ${it.message}")
                    }
                )
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
