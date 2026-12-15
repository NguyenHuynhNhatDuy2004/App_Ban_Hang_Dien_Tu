package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.FavoriteAdapter
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityFavoritesBinding
import com.example.appbanhangdientu.model.Product
import com.google.firebase.firestore.ListenerRegistration

class FavoritesActivity : BaseActivity() {

    private lateinit var binding: ActivityFavoritesBinding

    private lateinit var adapter: FavoriteAdapter

    private var favoriteProducts: List<Product> = emptyList()

    private val busyIds = mutableSetOf<Int>()

    private var listeners: List<ListenerRegistration> = emptyList()

    private var isLoading = true

    private var hasError = false

    private var isNavigating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupRecyclerView()
        setupListeners()
    }

    override fun onStart() {
        super.onStart()
        isNavigating = false

        if (!isFinishing && FirebaseManager.isLoggedIn()) {
            loadFavorites()
        }
    }

    override fun onStop() {
        removeListeners()
        super.onStop()
    }

    private fun setupRecyclerView() {
        adapter = FavoriteAdapter(
            onProductClick = { product -> openProductDetail(product) },
            onRemoveFavorite = { product -> removeFavorite(product) },
            onAddToCart = { product -> addToCart(product) }
        )

        binding.favoriteView.layoutManager = LinearLayoutManager(this)
        binding.favoriteView.adapter = adapter
    }

    private fun setupListeners() {
        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.actionBtn.setOnClickListener {
            if (hasError) {
                loadFavorites()
            } else {
                val intent = Intent(this, MainActivity::class.java)
                intent.flags =
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                startActivity(intent)
                finish()
            }
        }
    }

    private fun loadFavorites() {
        removeListeners()

        isLoading = true
        hasError = false
        renderState()

        listeners = FavoriteRepository.listenFavoriteProducts(
            context = this,
            onSuccess = { products ->
                if (isActivityValid()) {
                    favoriteProducts = products
                    isLoading = false
                    hasError = false
                    renderState()
                }
            },
            onError = { error ->
                if (isActivityValid()) {
                    favoriteProducts = emptyList()
                    isLoading = false
                    hasError = true
                    renderState(error.message)
                }
            }
        )
    }

    private fun renderState(errorMessage: String? = null) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE

        if (isLoading) {
            binding.favoriteCountTxt.text = "Đang tải..."
            binding.favoriteView.visibility = View.GONE
            binding.emptyLayout.visibility = View.GONE
            return
        }

        if (hasError) {
            binding.favoriteCountTxt.text = "Không thể tải danh sách"
            binding.favoriteView.visibility = View.GONE
            binding.emptyLayout.visibility = View.VISIBLE
            binding.emptyTxt.text = "Không thể tải sản phẩm yêu thích"
            binding.emptyDescTxt.text =
                errorMessage ?: "Vui lòng kiểm tra kết nối mạng và thử lại."
            binding.actionBtn.text = "Thử lại"
            return
        }

        binding.favoriteCountTxt.text = "${favoriteProducts.size} sản phẩm"
        adapter.updateData(favoriteProducts, busyIds.toSet())

        val isEmpty = favoriteProducts.isEmpty()
        binding.favoriteView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.emptyLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE

        if (isEmpty) {
            binding.emptyTxt.text = "Chưa có sản phẩm yêu thích"
            binding.emptyDescTxt.text =
                "Hãy bấm vào biểu tượng trái tim trên sản phẩm bạn thích để lưu lại."
            binding.actionBtn.text = "Khám phá sản phẩm"
        }
    }

    private fun removeFavorite(product: Product) {
        if (busyIds.contains(product.id)) return

        busyIds.add(product.id)
        adapter.updateData(favoriteProducts, busyIds.toSet())

        FavoriteRepository.removeFavorite(
            context = this,
            productId = product.id,
            onSuccess = {
                if (isActivityValid()) {
                    busyIds.remove(product.id)
                    favoriteProducts = favoriteProducts.filterNot { it.id == product.id }
                    renderState()
                    showMessage("Đã bỏ ${product.title} khỏi yêu thích")
                }
            },
            onError = { error ->
                if (isActivityValid()) {
                    busyIds.remove(product.id)
                    adapter.updateData(favoriteProducts, busyIds.toSet())
                    showMessage(error.message ?: "Không thể bỏ yêu thích")
                }
            }
        )
    }

    private fun addToCart(product: Product) {
        if (busyIds.contains(product.id)) return

        busyIds.add(product.id)
        adapter.updateData(favoriteProducts, busyIds.toSet())

        CartRepository.addProduct(
            productId = product.id,
            onSuccess = {
                if (isActivityValid()) {
                    busyIds.remove(product.id)
                    adapter.updateData(favoriteProducts, busyIds.toSet())
                    showMessage("Đã thêm ${product.title} vào giỏ hàng")
                }
            },
            onError = { error ->
                if (isActivityValid()) {
                    busyIds.remove(product.id)
                    adapter.updateData(favoriteProducts, busyIds.toSet())
                    showMessage(error.message ?: "Không thể thêm vào giỏ hàng")
                }
            }
        )
    }

    private fun openProductDetail(product: Product) {
        if (isNavigating) return
        isNavigating = true

        val intent = Intent(this, DetailActivity::class.java)
        intent.putExtra("PRODUCT_ID", product.id)
        startActivity(intent)
    }

    private fun removeListeners() {
        listeners.forEach { it.remove() }
        listeners = emptyList()
    }

    private fun isActivityValid(): Boolean = !isFinishing && !isDestroyed

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

