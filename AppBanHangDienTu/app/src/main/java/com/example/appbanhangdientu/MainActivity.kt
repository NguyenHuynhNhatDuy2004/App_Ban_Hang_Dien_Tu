
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.CategoryAdapter
import com.example.appbanhangdientu.adapter.ProductAdapter
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityMainBinding
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.buildquest.BuildQuestActivity
import com.google.firebase.firestore.ListenerRegistration

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding

    private var allProducts: List<Product> = emptyList()

    private var selectedCategory = "Tất cả"

    private var productListener: ListenerRegistration? = null

    private var categoryListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initCategories()
        initProducts()
        initListeners()
        initSearch()
    }

    override fun onStart() {
        super.onStart()
        loadFirebaseData()
    }

    override fun onStop() {
        productListener?.remove()
        categoryListener?.remove()

        productListener = null
        categoryListener = null

        super.onStop()
    }

    private fun initCategories() {

        binding.categoryView.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.HORIZONTAL,
                false
            )
    }

    private fun initProducts() {

        binding.productView.layoutManager =
            GridLayoutManager(this, 2)

        binding.productView.adapter =
            ProductAdapter(emptyList())
    }

    private fun loadFirebaseData() {

        categoryListener =
            ProductRepository.listenCategories(
                onSuccess = { categories ->

                    if (categories.none {
                            it.title == selectedCategory
                        }) {
                        selectedCategory = "Tất cả"
                    }

                    binding.categoryView.adapter =
                        CategoryAdapter(categories) { category ->

                            selectedCategory = category.title
                            filterProducts()
                        }

                    filterProducts()
                },

                onError = {
                    showMessage(
                        "Lỗi tải danh mục: ${it.message}"
                    )
                }
            )

        productListener =
            ProductRepository.listenProducts(
                context = this,

                onSuccess = { products ->

                    allProducts = products
                    filterProducts()
                },

                onError = {
                    showMessage(
                        "Lỗi tải sản phẩm: ${it.message}"
                    )
                }
            )
    }

    private fun filterProducts() {

        val query =
            binding.searchEdt.text.toString().trim()

        val filteredList = allProducts.filter { product ->

            val matchCategory =
                selectedCategory == "Tất cả" ||
                        product.category.equals(
                            selectedCategory,
                            ignoreCase = true
                        )

            val matchSearch =
                product.title.contains(
                    query,
                    ignoreCase = true
                ) ||
                        product.category.contains(
                            query,
                            ignoreCase = true
                        )

            matchCategory && matchSearch
        }

        binding.productView.adapter =
            ProductAdapter(filteredList)
    }

    private fun initListeners() {

        binding.cartBtn.setOnClickListener {
            startActivity(
                Intent(this, CartActivity::class.java)
            )
        }

        binding.bellBtn.setOnClickListener {
            startActivity(
                Intent(this, NotificationActivity::class.java)
            )
        }

        binding.homeNav.setOnClickListener {
            selectedCategory = "Tất cả"
            binding.searchEdt.setText("")
            filterProducts()
        }

        binding.cartNav.setOnClickListener {
            startActivity(
                Intent(this, CartActivity::class.java)
            )
        }

        binding.bellNav.setOnClickListener {
            startActivity(
                Intent(this, NotificationActivity::class.java)
            )
        }

        binding.profileNav.setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }

        binding.btnBuildQuest.setOnClickListener {
            startActivity(
                Intent(this, BuildQuestActivity::class.java)
            )
        }
    }

    private fun initSearch() {

        binding.searchEdt.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    filterProducts()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
