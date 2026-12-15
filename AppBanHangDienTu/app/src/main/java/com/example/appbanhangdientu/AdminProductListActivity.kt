package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.AdminProductAdapter
import com.example.appbanhangdientu.data.AdminProductRepository
import com.example.appbanhangdientu.databinding.ActivityAdminProductListBinding
import com.example.appbanhangdientu.model.AdminProduct
import com.google.firebase.firestore.ListenerRegistration

class AdminProductListActivity : AdminBaseActivity() {

    private lateinit var binding:
            ActivityAdminProductListBinding

    private lateinit var productAdapter:
            AdminProductAdapter

    private var listener:
            ListenerRegistration? = null

    private var allProducts:
            List<AdminProduct> = emptyList()

    private var categories =
        listOf("Tất cả danh mục")

    private val statuses = listOf(

        "Mọi trạng thái",

        "Đang kinh doanh",

        "Ngừng kinh doanh"
    )

    private var isLoading = false

    private var hasError = false

    private var isUpdating = false

    private var isNavigating = false

    private var isActiveScreen = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding =
            ActivityAdminProductListBinding.inflate(
                layoutInflater
            )

        setContentView(binding.root)

        setupRecyclerView()

        setupFilters()

        setupListeners()
    }

    override fun onStart() {

        super.onStart()

        isActiveScreen = true

        if (!isFinishing) {

            loadProducts()
        }
    }

    override fun onResume() {

        super.onResume()

        isNavigating = false
    }

    override fun onStop() {

        isActiveScreen = false

        listener?.remove()

        listener = null

        super.onStop()
    }

    private fun setupRecyclerView() {

        productAdapter = AdminProductAdapter(

            onEditClick = { product ->

                openProductForm(product.id)
            },

            onStatusClick = { product ->

                confirmStatusChange(product)
            },

            onReviewsClick = { product ->

                val intent = android.content.Intent(
                    this,
                    ReviewsActivity::class.java
                )

                intent.putExtra(ReviewsActivity.EXTRA_PRODUCT_ID, product.id)

                intent.putExtra(ReviewsActivity.EXTRA_PRODUCT_TITLE, product.title)

                intent.putExtra(ReviewsActivity.EXTRA_ADMIN_MODE, true)

                startActivity(intent)
            }
        )

        binding.productRecyclerView.layoutManager =
            LinearLayoutManager(this)

        binding.productRecyclerView.adapter =
            productAdapter
    }

    private fun setupFilters() {

        updateCategorySpinner()

        binding.statusSpinner.adapter =
            createSpinnerAdapter(statuses)

        val selectionListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(

                    parent: AdapterView<*>?,

                    view: View?,

                    position: Int,

                    id: Long

                ) {

                    filterProducts()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }

        binding.categorySpinner.onItemSelectedListener =
            selectionListener

        binding.statusSpinner.onItemSelectedListener =
            selectionListener

        binding.searchEdt.doAfterTextChanged {

            filterProducts()
        }
    }

    private fun createSpinnerAdapter(
        items: List<String>
    ): ArrayAdapter<String> {

        return ArrayAdapter(

            this,

            android.R.layout.simple_spinner_item,

            items

        ).apply {

            setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun updateCategorySpinner() {

        val previous =
            binding.categorySpinner.selectedItem
                ?.toString()

        categories =
            listOf("Tất cả danh mục") +

                    allProducts.map { it.category }

                        .filter { it.isNotBlank() }

                        .distinct()

                        .sorted()

        binding.categorySpinner.adapter =
            createSpinnerAdapter(categories)

        val position =
            categories.indexOf(previous)
                .coerceAtLeast(0)

        binding.categorySpinner.setSelection(position)
    }

    private fun filterProducts() {

        if (isLoading || hasError) return

        val query =
            binding.searchEdt.text.toString().trim()

        val category =
            binding.categorySpinner.selectedItem
                ?.toString()
                ?: "Tất cả danh mục"

        val status =
            binding.statusSpinner.selectedItemPosition

        val filtered = allProducts.filter { product ->

            val matchSearch =

                product.title.contains(
                    query,
                    ignoreCase = true
                ) ||

                        product.id.toString().contains(query) ||

                        "SP${product.id}".contains(
                            query,
                            ignoreCase = true
                        )

            val matchCategory =

                category == "Tất cả danh mục" ||

                        product.category == category

            val matchStatus = when (status) {

                1 -> product.active

                2 -> !product.active

                else -> true
            }

            matchSearch &&
                    matchCategory &&
                    matchStatus
        }

        productAdapter.submitList(filtered)

        binding.productCountTxt.text =
            "${filtered.size}/${allProducts.size} sản phẩm"

        binding.emptyTxt.visibility =
            if (filtered.isEmpty()) View.VISIBLE
            else View.GONE

        binding.emptyTxt.text =
            "Không tìm thấy sản phẩm phù hợp"
    }    private fun loadProducts() {

        listener?.remove()

        isLoading = true

        hasError = false

        binding.progressBar.visibility = View.VISIBLE

        binding.emptyTxt.visibility = View.GONE

        binding.retryBtn.visibility = View.GONE

        binding.productCountTxt.text =
            "Đang tải sản phẩm..."

        productAdapter.submitList(emptyList())

        listener =
            AdminProductRepository.listenProducts(

                context = this,

                onSuccess = { products ->

                    if (isActivityValid()) {

                        allProducts = products

                        isLoading = false

                        hasError = false

                        binding.progressBar.visibility =
                            View.GONE

                        updateCategorySpinner()

                        filterProducts()
                    }
                },

                onError = { error ->

                    if (isActivityValid()) {

                        isLoading = false

                        hasError = true

                        binding.progressBar.visibility =
                            View.GONE

                        binding.emptyTxt.visibility =
                            View.VISIBLE

                        binding.emptyTxt.text =
                            "Không thể tải sản phẩm.\n" +
                                    (error.message ?: "")

                        binding.retryBtn.visibility =
                            View.VISIBLE

                        binding.productCountTxt.text =
                            "Không thể tải dữ liệu"

                        productAdapter.submitList(
                            emptyList()
                        )
                    }
                }
            )
    }

    private fun confirmStatusChange(
        product: AdminProduct
    ) {

        if (isUpdating || isNavigating) return

        val newStatus = !product.active

        val action =
            if (newStatus) {

                "Khôi phục kinh doanh"

            } else {

                "Ngừng kinh doanh"
            }

        AlertDialog.Builder(this)

            .setTitle(action)

            .setMessage(
                "$action sản phẩm ${product.title}?"
            )

            .setNegativeButton("Hủy", null)

            .setPositiveButton("Xác nhận") { _, _ ->

                if (!isUpdating) {

                    updateProductStatus(
                        product,
                        newStatus
                    )
                }
            }

            .show()
    }

    private fun updateProductStatus(

        product: AdminProduct,

        active: Boolean

    ) {

        isUpdating = true

        AdminProductRepository.updateProductStatus(

            productId = product.id,

            active = active,

            onSuccess = {

                isUpdating = false

                if (isActivityValid()) {

                    showMessage(
                        "Cập nhật trạng thái thành công"
                    )
                }
            },

            onError = { error ->

                isUpdating = false

                if (isActivityValid()) {

                    showMessage(
                        "Lỗi: ${error.message}"
                    )
                }
            }
        )
    }

    private fun openProductForm(
        productId: Int? = null
    ) {

        if (isNavigating || isUpdating) return

        isNavigating = true

        val intent = Intent(

            this,

            AdminAddEditProductActivity::class.java
        )

        productId?.let {

            intent.putExtra("PRODUCT_ID", it)
        }

        startActivity(intent)
    }

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            finish()
        }

        binding.addProductBtn.setOnClickListener {

            openProductForm()
        }

        binding.retryBtn.setOnClickListener {

            if (!isLoading) {

                loadProducts()
            }
        }
    }

    private fun isActivityValid(): Boolean {

        return isActiveScreen &&
                !isFinishing &&
                !isDestroyed
    }

    private fun showMessage(message: String) {

        Toast.makeText(

            this,

            message,

            Toast.LENGTH_SHORT

        ).show()
    }
}