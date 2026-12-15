
package com.example.appbanhangdientu

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.CategoryAdapter
import com.example.appbanhangdientu.adapter.ProductAdapter
import com.example.appbanhangdientu.buildquest.BuildQuestActivity
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.ActivityMainBinding
import com.example.appbanhangdientu.model.Product
import com.example.appbanhangdientu.model.ProductSortOption
import com.google.firebase.firestore.ListenerRegistration
import java.text.Normalizer
import java.util.Locale
import com.example.appbanhangdientu.data.NotificationRepository
import com.example.appbanhangdientu.data.NotificationReadStore
import com.example.appbanhangdientu.model.OrderNotification
class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding

    private var allProducts: List<Product> =
        emptyList()

    private var selectedCategory = "Tất cả"

    private var selectedSort = ProductSortOption.DEFAULT

    private var categoryAdapter: CategoryAdapter? =
        null

    private lateinit var productAdapter: ProductAdapter

    private var favoriteIds: Set<Int> = emptySet()

    private val busyFavoriteIds = mutableSetOf<Int>()

    private var productListener: ListenerRegistration? =
        null
    private var favoriteListener: ListenerRegistration? =
        null
    private var notificationListener:
            ListenerRegistration? = null

    private var latestNotifications:
            List<OrderNotification> = emptyList()
    private var categoryListener: ListenerRegistration? =
        null

    private var isLoading = true

    private var loadError: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        selectedCategory =
            savedInstanceState?.getString("CATEGORY")
                ?: "Tất cả"

        selectedSort =
            savedInstanceState?.getString("SORT")
                ?.let { runCatching { ProductSortOption.valueOf(it) }.getOrNull() }
                ?: ProductSortOption.DEFAULT

        binding.searchEdt.setText(
            savedInstanceState?.getString("SEARCH") ?: ""
        )

        initRecyclerViews()

        updateSortButtons()

        initListeners()

        initSearch()
    }

    override fun onStart() {

        super.onStart()

        loadFirebaseData()
        listenFavorites()
        listenUnreadNotifications()
    }

    override fun onStop() {

        productListener?.remove()

        categoryListener?.remove()

        favoriteListener?.remove()

        productListener = null

        categoryListener = null

        favoriteListener = null
        notificationListener?.remove()

        notificationListener = null

        super.onStop()
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        outState.putString(
            "CATEGORY",
            selectedCategory
        )

        outState.putString(
            "SORT",
            selectedSort.name
        )

        outState.putString(
            "SEARCH",
            binding.searchEdt.text.toString()
        )

        super.onSaveInstanceState(outState)
    }

    // ==========================================
    // RECYCLERVIEW
    // ==========================================

    private fun initRecyclerViews() {

        binding.categoryView.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.HORIZONTAL,
                false
            )

        binding.productView.layoutManager =
            GridLayoutManager(this, 2)

        productAdapter = ProductAdapter(
            items = emptyList(),
            favoriteIds = favoriteIds,
            busyFavoriteIds = busyFavoriteIds,
            onFavoriteClick = { product ->
                toggleFavorite(product)
            }
        )

        binding.productView.adapter =
            productAdapter

        binding.productView.isNestedScrollingEnabled =
            false
    }

    // ==========================================
    // FIREBASE
    // ==========================================

    private fun loadFirebaseData() {

        productListener?.remove()

        categoryListener?.remove()

        isLoading = true

        loadError = null

        filterProducts()

        categoryListener =
            ProductRepository.listenCategories(

                onSuccess = { categories ->

                    if (categories.none {
                            it.title.equals(
                                selectedCategory,
                                ignoreCase = true
                            )
                        }) {

                        selectedCategory = "Tất cả"
                    }

                    categoryAdapter =
                        CategoryAdapter(categories) {
                                category ->

                            selectedCategory =
                                category.title

                            filterProducts()
                        }

                    categoryAdapter
                        ?.setSelectedCategory(
                            selectedCategory
                        )

                    binding.categoryView.adapter =
                        categoryAdapter

                    filterProducts()
                },

                onError = { error ->

                    showMessage(
                        "Lỗi tải danh mục: ${error.message}"
                    )
                }
            )

        productListener =
            ProductRepository.listenProducts(

                context = this,

                onSuccess = { products ->

                    allProducts = products

                    isLoading = false

                    loadError = null

                    filterProducts()
                },

                onError = { error ->

                    isLoading = false

                    loadError =
                        error.message
                            ?: "Không thể tải sản phẩm"

                    filterProducts()
                }
            )
    }

    // ==========================================
    // TÌM KIẾM KHÔNG DẤU
    // ==========================================

    private fun normalizeText(value: String): String {

        return Normalizer.normalize(
            value.lowercase(Locale.ROOT),
            Normalizer.Form.NFD
        )
            .replace("\\p{M}+".toRegex(), "")
            .replace('đ', 'd')
            .trim()
    }

    // ==========================================
    // LỌC SẢN PHẨM
    // ==========================================

    private fun filterProducts() {

        val searchText =
            binding.searchEdt.text.toString()

        val query =
            normalizeText(searchText)

        binding.clearSearchBtn.visibility =
            if (searchText.isNotEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.productTitleTxt.text =
            if (selectedCategory == "Tất cả") {

                "Tất cả sản phẩm"

            } else {

                selectedCategory
            }

        binding.progressBar.visibility =
            if (isLoading) View.VISIBLE
            else View.GONE

        if (isLoading) {

            binding.productView.visibility =
                View.GONE

            binding.emptyLayout.visibility =
                View.GONE

            binding.productCountTxt.text =
                "Đang tải..."

            return
        }

        if (loadError != null) {

            binding.productView.visibility =
                View.GONE

            binding.emptyLayout.visibility =
                View.VISIBLE

            binding.productCountTxt.text = ""

            binding.emptyTxt.text =
                "Không thể tải sản phẩm.\n" +
                        "Vui lòng kiểm tra kết nối mạng."

            binding.resetFilterBtn.text =
                "Thử lại"

            return
        }

        val filteredList =
            ProductRepository.sortProducts(
                allProducts.filter { product ->

                    val matchCategory =
                        selectedCategory == "Tất cả" ||
                                product.category.equals(
                                    selectedCategory,
                                    ignoreCase = true
                                )

                    val searchableText =
                        normalizeText(
                            product.title + " " +
                                    product.category + " " +
                                    product.description + " " +
                                    product.specifications.values
                                        .joinToString(" ")
                        )

                    val matchSearch =
                        query.split(Regex("\\s+"))
                            .all { word ->
                                searchableText.contains(word)
                            }

                    matchCategory && matchSearch
                },
                selectedSort
            )

        binding.productCountTxt.text =
            "${filteredList.size} sản phẩm"

        productAdapter.updateProducts(filteredList)

        binding.productView.visibility =
            if (filteredList.isEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }

        binding.emptyLayout.visibility =
            if (filteredList.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.emptyTxt.text =
            if (allProducts.isEmpty()) {

                "Cửa hàng chưa có sản phẩm"

            } else {

                "Không tìm thấy sản phẩm phù hợp"
            }

        binding.resetFilterBtn.text =
            "Xem tất cả sản phẩm"
    }

    // ==========================================
    // ĐẶT LẠI BỘ LỌC
    // ==========================================

    private fun resetFilters() {

        selectedCategory = "Tất cả"

        selectedSort = ProductSortOption.DEFAULT

        categoryAdapter
            ?.setSelectedCategory("Tất cả")

        updateSortButtons()

        binding.categoryView.scrollToPosition(0)

        binding.searchEdt.setText("")

        binding.searchEdt.clearFocus()

        hideKeyboard()

        filterProducts()
    }

    // ==========================================
    // SỰ KIỆN NÚT BẤM
    // ==========================================
    override fun onResume() {

        super.onResume()

        updateNotificationBadge()
    }
    private fun initListeners() {

        binding.cartBtn.setOnClickListener {

            openScreen(CartActivity::class.java)
        }

        binding.bellBtn.setOnClickListener {

            openScreen(NotificationActivity::class.java)
        }

        binding.homeNav.setOnClickListener {

            resetFilters()
        }

        binding.cartNav.setOnClickListener {

            openScreen(CartActivity::class.java)
        }

        binding.bellNav.setOnClickListener {

            openScreen(NotificationActivity::class.java)
        }

        binding.profileNav.setOnClickListener {

            openScreen(ProfileActivity::class.java)
        }

        binding.btnBuildQuest.setOnClickListener {

            openScreen(BuildQuestActivity::class.java)
        }

        binding.clearSearchBtn.setOnClickListener {

            binding.searchEdt.setText("")
        }

        binding.sortDefaultBtn.setOnClickListener {
            selectSort(ProductSortOption.DEFAULT)
        }

        binding.sortPriceAscBtn.setOnClickListener {
            selectSort(ProductSortOption.PRICE_ASC)
        }

        binding.sortPriceDescBtn.setOnClickListener {
            selectSort(ProductSortOption.PRICE_DESC)
        }

        binding.resetFilterBtn.setOnClickListener {

            if (loadError != null) {

                loadFirebaseData()

            } else {

                resetFilters()
            }
        }
    }

    private fun selectSort(option: ProductSortOption) {
        if (selectedSort == option) return
        selectedSort = option
        updateSortButtons()
        filterProducts()
    }

    private fun updateSortButtons() {
        val density = resources.displayMetrics.density
        val buttons = listOf(
            binding.sortDefaultBtn to ProductSortOption.DEFAULT,
            binding.sortPriceAscBtn to ProductSortOption.PRICE_ASC,
            binding.sortPriceDescBtn to ProductSortOption.PRICE_DESC
        )
        for ((button, option) in buttons) {
            val selected = option == selectedSort
            button.isSelected = selected
            button.setTextColor(Color.parseColor(if (selected) "#FFFFFF" else "#625DE8"))
            button.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            button.background = GradientDrawable().apply {
                cornerRadius = 18f * density
                setColor(Color.parseColor(if (selected) "#625DE8" else "#EDEBFC"))
            }
        }
    }

    // ==========================================
    // SEARCH
    // ==========================================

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

        binding.searchEdt.setOnEditorActionListener {
                _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                hideKeyboard()

                binding.searchEdt.clearFocus()

                filterProducts()

                true

            } else {

                false
            }
        }
    }

    // ==========================================
    // ĐIỀU HƯỚNG
    // ==========================================

    private fun openScreen(destination: Class<*>) {

        hideKeyboard()

        startActivity(
            Intent(this, destination)
        )
    }

    private fun hideKeyboard() {

        val manager =
            getSystemService(
                Context.INPUT_METHOD_SERVICE
            ) as InputMethodManager

        manager.hideSoftInputFromWindow(
            binding.searchEdt.windowToken,
            0
        )
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
    private fun listenUnreadNotifications() {

        notificationListener?.remove()

        binding.notificationBadge.visibility =
            View.GONE

        latestNotifications = emptyList()

        notificationListener =
            NotificationRepository.listenNotifications(

                onSuccess = { notifications ->

                    if (!isFinishing && !isDestroyed) {

                        latestNotifications = notifications

                        updateNotificationBadge()
                    }
                },

                onError = {

                    if (!isFinishing && !isDestroyed) {

                        latestNotifications = emptyList()

                        binding.notificationBadge.visibility =
                            View.GONE
                    }
                }
            )
    }

    private fun updateNotificationBadge() {

        val count =
            NotificationReadStore.countUnread(
                this,
                latestNotifications
            )

        binding.notificationBadge.visibility =
            if (count > 0) View.VISIBLE
            else View.GONE

        binding.notificationBadge.text =
            if (count > 99) {
                "99+"
            } else {
                count.toString()
            }

        binding.bellBtn.contentDescription =
            "Thông báo, $count chưa đọc"
    }

    // ==========================================
    // YÊU THÍCH
    // ==========================================

    private fun listenFavorites() {

        favoriteListener?.remove()

        favoriteListener =
            FavoriteRepository.listenFavoriteIds(

                context = this,

                onSuccess = { ids ->

                    if (!isFinishing && !isDestroyed) {

                        favoriteIds = ids

                        productAdapter.updateFavoriteState(
                            newFavoriteIds = favoriteIds,
                            newBusyIds = busyFavoriteIds.toSet()
                        )
                    }
                },

                onError = {
                    // Không làm gián đoạn màn hình chính nếu người dùng chưa có quyền đọc favorites
                }
            )
    }

    private fun toggleFavorite(product: Product) {

        if (!FirebaseManager.isLoggedIn()) {

            showMessage("Vui lòng đăng nhập để lưu sản phẩm yêu thích")

            startActivity(Intent(this, LoginActivity::class.java))

            return
        }

        if (busyFavoriteIds.contains(product.id)) return

        val wasFavorite = favoriteIds.contains(product.id)

        val optimisticIds =
            if (wasFavorite) {
                favoriteIds - product.id
            } else {
                favoriteIds + product.id
            }

        busyFavoriteIds.add(product.id)

        favoriteIds = optimisticIds

        productAdapter.updateFavoriteState(
            newFavoriteIds = favoriteIds,
            newBusyIds = busyFavoriteIds.toSet()
        )

        FavoriteRepository.toggleFavorite(

            context = this,

            productId = product.id,

            onSuccess = { isFavorite ->

                if (!isFinishing && !isDestroyed) {

                    busyFavoriteIds.remove(product.id)

                    favoriteIds =
                        if (isFavorite) {
                            favoriteIds + product.id
                        } else {
                            favoriteIds - product.id
                        }

                    productAdapter.updateFavoriteState(
                        newFavoriteIds = favoriteIds,
                        newBusyIds = busyFavoriteIds.toSet()
                    )

                    showMessage(
                        if (isFavorite) {
                            "Đã thêm ${product.title} vào yêu thích"
                        } else {
                            "Đã bỏ ${product.title} khỏi yêu thích"
                        }
                    )
                }
            },

            onError = { error ->

                if (!isFinishing && !isDestroyed) {

                    busyFavoriteIds.remove(product.id)

                    favoriteIds =
                        if (wasFavorite) {
                            favoriteIds + product.id
                        } else {
                            favoriteIds - product.id
                        }

                    productAdapter.updateFavoriteState(
                        newFavoriteIds = favoriteIds,
                        newBusyIds = busyFavoriteIds.toSet()
                    )

                    showMessage(
                        error.message
                            ?: "Không thể cập nhật yêu thích"
                    )
                }
            }
        )
    }
}
