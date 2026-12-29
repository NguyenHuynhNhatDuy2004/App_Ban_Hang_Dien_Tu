package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.OrderRepository
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityCheckoutBinding
import com.example.appbanhangdientu.databinding.ItemCheckoutProductBinding
import com.example.appbanhangdientu.data.VoucherRepository
import com.example.appbanhangdientu.model.CartItem
import com.example.appbanhangdientu.model.Voucher
import java.text.NumberFormat
import java.util.Locale

class CheckoutActivity : BaseActivity() {

    private lateinit var binding: ActivityCheckoutBinding

    private var orderItems: List<CartItem> = emptyList()

    private var appliedVoucher: Voucher? = null

    private var discountAmount: Double = 0.0

    private var buyNowProductId = -1

    private var isBuyNow = false

    private var isLoading = false

    private var isApplyingVoucher = false

    private var isSubmitting = false

    private var isConfirming = false

    private var orderCompleted = false

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityCheckoutBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()
            return
        }

        buyNowProductId =
            intent.getIntExtra(
                "BUY_NOW_PRODUCT_ID",
                -1
            )

        isBuyNow = buyNowProductId > 0

        binding.orderModeTxt.text =
            if (isBuyNow) {
                "Sản phẩm mua ngay"
            } else {
                "Sản phẩm trong giỏ hàng"
            }

        binding.confirmOrderBtn.isEnabled = false

        setupListeners()

        setupBackNavigation()

        loadCustomerInfo()

        loadOrderItems()
    }

    // ==========================================
    // THÔNG TIN KHÁCH HÀNG
    // ==========================================

    private fun loadCustomerInfo() {

        val uid =
            FirebaseManager.currentUserId ?: return

        FirebaseManager.users
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (isActivityValid()) {

                    if (binding.nameEdt.text.isNullOrBlank()) {

                        binding.nameEdt.setText(
                            document.getString("fullName") ?: ""
                        )
                    }

                    if (binding.phoneEdt.text.isNullOrBlank()) {

                        binding.phoneEdt.setText(
                            document.getString("phone") ?: ""
                        )
                    }

                    if (binding.addressEdt.text.isNullOrBlank()) {

                        binding.addressEdt.setText(
                            document.getString("address") ?: ""
                        )
                    }
                }
            }
            .addOnFailureListener {

                if (isActivityValid()) {

                    showMessage(
                        "Không thể tải thông tin cá nhân. " +
                                "Bạn có thể nhập thủ công."
                    )
                }
            }
    }

    // ==========================================
    // TẢI SẢN PHẨM ĐẶT MUA
    // ==========================================

    private fun loadOrderItems() {

        if (isLoading ||
            isSubmitting ||
            orderCompleted
        ) return

        orderItems = emptyList()

        binding.orderItemsContainer.removeAllViews()

        binding.retryBtn.visibility = View.GONE

        binding.loadStatusTxt.visibility = View.GONE

        calculateTotal()

        setLoading(true)

        if (isBuyNow) {

            loadBuyNowProduct()

        } else {

            loadCartProducts()
        }
    }

    // ==========================================
    // MUA NGAY
    // ==========================================

    private fun loadBuyNowProduct() {

        ProductRepository.getProductById(

            context = this,

            productId = buyNowProductId,

            onSuccess = { product ->

                if (isActivityValid()) {

                    if (product == null) {

                        showLoadError(
                            "Sản phẩm không còn kinh doanh"
                        )

                    } else {

                        orderItems = listOf(
                            CartItem(product, 1)
                        )

                        displayOrderItems()

                        setLoading(false)
                    }
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    showLoadError(
                        error.message
                            ?: "Không thể tải sản phẩm"
                    )
                }
            }
        )
    }

    // ==========================================
    // THANH TOÁN GIỎ HÀNG
    // ==========================================

    private fun loadCartProducts() {

        CartRepository.loadCart(

            context = this,

            onSuccess = { items ->

                if (isActivityValid()) {

                    orderItems = items

                    displayOrderItems()

                    setLoading(false)
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    showLoadError(
                        error.message
                            ?: "Không thể tải giỏ hàng"
                    )
                }
            }
        )
    }

    // ==========================================
    // HIỂN THỊ DANH SÁCH SẢN PHẨM
    // ==========================================

    private fun displayOrderItems() {

        binding.orderItemsContainer.removeAllViews()

        if (orderItems.isEmpty()) {

            binding.loadStatusTxt.text =
                "Không có sản phẩm để thanh toán"

            binding.loadStatusTxt.visibility =
                View.VISIBLE

        } else {

            binding.loadStatusTxt.visibility =
                View.GONE
        }

        orderItems.forEach { item ->

            val itemBinding =
                ItemCheckoutProductBinding.inflate(
                    layoutInflater,
                    binding.orderItemsContainer,
                    false
                )

            itemBinding.productImg.setImageResource(
                item.product.imageResId
            )

            itemBinding.productNameTxt.text =
                item.product.title

            itemBinding.productQuantityTxt.text =
                "${formatter.format(item.product.price)}" +
                        " × ${item.quantity}"

            itemBinding.productTotalTxt.text =
                formatter.format(
                    item.product.price * item.quantity
                )

            binding.orderItemsContainer.addView(
                itemBinding.root
            )
        }

        calculateTotal()
    }

    // ==========================================
    // MÃ GIẢM GIÁ / VOUCHER
    // ==========================================

    private fun clearAppliedVoucher(clearInput: Boolean = false) {
        appliedVoucher = null
        discountAmount = 0.0
        binding.voucherDescTxt.visibility = View.GONE
        binding.voucherDescTxt.text = ""
        if (clearInput) {
            binding.voucherEdt.setText("")
        }
        calculateTotal()
        updateButtons()
    }

    private fun applyVoucher() {
        if (isLoading || isSubmitting || isConfirming || orderCompleted || isApplyingVoucher) {
            return
        }

        val code = binding.voucherEdt.text.toString().trim()
        val currentApplied = appliedVoucher

        if (currentApplied != null &&
            (code.isEmpty() || code.equals(currentApplied.code, ignoreCase = true))
        ) {
            clearAppliedVoucher(clearInput = true)
            showMessage("Đã gỡ mã giảm giá")
            return
        }

        if (code.isEmpty()) {
            showMessage("Vui lòng nhập mã giảm giá")
            return
        }

        val subtotal = orderItems.sumOf { it.product.price * it.quantity }
        if (subtotal <= 0) {
            showMessage("Chưa có sản phẩm để áp dụng mã giảm giá")
            return
        }

        isApplyingVoucher = true
        updateButtons()

        VoucherRepository.getVoucherByCode(
            code = code,
            onSuccess = { voucher ->
                if (!isActivityValid()) return@getVoucherByCode
                isApplyingVoucher = false

                if (voucher == null) {
                    updateButtons()
                    showMessage("Mã giảm giá '$code' không tồn tại")
                    return@getVoucherByCode
                }

                val errorMsg = VoucherRepository.validateVoucher(voucher, subtotal)
                if (errorMsg != null) {
                    updateButtons()
                    showMessage(errorMsg)
                    return@getVoucherByCode
                }

                appliedVoucher = voucher
                discountAmount = VoucherRepository.calculateDiscount(voucher, subtotal)
                binding.voucherEdt.setText(voucher.code)
                binding.voucherEdt.setSelection(voucher.code.length)

                calculateTotal()
                updateButtons()
                showMessage("Đã áp dụng mã giảm giá thành công!")
            },
            onError = { error ->
                if (!isActivityValid()) return@getVoucherByCode
                isApplyingVoucher = false
                updateButtons()
                showMessage("Lỗi kiểm tra mã giảm giá: ${error.message}")
            }
        )
    }

    // ==========================================
    // TÍNH TỔNG TIỀN
    // ==========================================

    private fun calculateTotal() {

        val subtotal =
            orderItems.sumOf { item ->
                item.product.price * item.quantity
            }

        val shipping =
            if (orderItems.isEmpty()) {
                0.0
            } else {
                OrderRepository.SHIPPING_FEE
            }

        val activeVoucher = appliedVoucher
        if (activeVoucher != null) {
            val errorMsg = VoucherRepository.validateVoucher(activeVoucher, subtotal)
            if (errorMsg != null) {
                appliedVoucher = null
                discountAmount = 0.0
                binding.voucherDescTxt.visibility = View.GONE
            } else {
                discountAmount = VoucherRepository.calculateDiscount(activeVoucher, subtotal)
                binding.voucherDescTxt.visibility = View.VISIBLE
                binding.voucherDescTxt.text =
                    "✓ ${activeVoucher.description} (-${formatter.format(discountAmount)}) • Chạm để gỡ"
            }
        } else {
            discountAmount = 0.0
            binding.voucherDescTxt.visibility = View.GONE
        }

        val total = (subtotal + shipping - discountAmount).coerceAtLeast(0.0)

        binding.subtotalTxt.text =
            formatter.format(subtotal)

        binding.shippingTxt.text =
            formatter.format(shipping)

        if (discountAmount > 0) {
            binding.discountRow.visibility = View.VISIBLE
            binding.discountTxt.text = "-${formatter.format(discountAmount)}"
        } else {
            binding.discountRow.visibility = View.GONE
        }

        binding.totalTxt.text =
            formatter.format(total)

        binding.barTotalTxt.text =
            formatter.format(total)
    }    // ==========================================
    // KIỂM TRA THÔNG TIN
    // ==========================================

    private fun confirmOrder() {

        if (isLoading ||
            isSubmitting ||
            isConfirming ||
            orderCompleted
        ) return

        if (orderItems.isEmpty()) {

            showMessage(
                "Không có sản phẩm để đặt hàng"
            )

            return
        }

        val name =
            binding.nameEdt.text.toString().trim()

        val phone =
            binding.phoneEdt.text.toString().trim()

        val address =
            binding.addressEdt.text.toString().trim()

        binding.nameEdt.error = null

        binding.phoneEdt.error = null

        binding.addressEdt.error = null

        if (name.length < 2) {

            binding.nameEdt.error =
                "Vui lòng nhập họ tên hợp lệ"

            binding.nameEdt.requestFocus()

            return
        }

        if (!phone.matches(
                Regex("^0[0-9]{9}$")
            )
        ) {

            binding.phoneEdt.error =
                "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0"

            binding.phoneEdt.requestFocus()

            return
        }

        if (address.length < 5) {

            binding.addressEdt.error =
                "Vui lòng nhập địa chỉ giao hàng chi tiết"

            binding.addressEdt.requestFocus()

            return
        }

        isConfirming = true

        updateButtons()

        val totalQuantity =
            orderItems.sumOf { it.quantity }

        val voucherLine = if (discountAmount > 0 && appliedVoucher != null) {
            "Mã giảm giá: ${appliedVoucher!!.code} (-${formatter.format(discountAmount)})\n\n"
        } else {
            ""
        }

        val dialog = AlertDialog.Builder(this)

            .setTitle("Xác nhận đặt hàng")

            .setMessage(

                "Người nhận: $name\n\n" +

                        "Số điện thoại: $phone\n\n" +

                        "Địa chỉ: $address\n\n" +

                        "Số lượng: $totalQuantity sản phẩm\n\n" +

                        "Thanh toán: COD\n\n" +

                        voucherLine +

                        "Tổng tiền: ${binding.totalTxt.text}"
            )

            .setNegativeButton(
                "Kiểm tra lại",
                null
            )

            .setPositiveButton("Đặt hàng") { _, _ ->

                submitOrder(
                    name,
                    phone,
                    address
                )
            }

            .create()

        dialog.setOnDismissListener {

            isConfirming = false

            updateButtons()
        }

        dialog.show()
    }

    // ==========================================
    // TẠO ĐƠN HÀNG FIREBASE
    // ==========================================

    private fun submitOrder(

        name: String,

        phone: String,

        address: String

    ) {

        if (isSubmitting ||
            isLoading ||
            orderCompleted
        ) return

        isSubmitting = true

        updateButtons()

        OrderRepository.createOrder(

            customerName = name,

            customerPhone = phone,

            address = address,

            cartItems = orderItems,

            voucherCode = appliedVoucher?.code,

            discountAmount = discountAmount,

            fromCart = !isBuyNow,

            onSuccess = { orderId ->

                if (isActivityValid()) {

                    orderCompleted = true

                    isSubmitting = false

                    updateButtons()

                    showSuccessDialog(orderId)
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    isSubmitting = false

                    showMessage(
                        "Đặt hàng thất bại: " +
                                (error.message
                                    ?: "Vui lòng thử lại")
                    )

                    loadOrderItems()
                }
            }
        )
    }

    // ==========================================
    // ĐẶT HÀNG THÀNH CÔNG
    // ==========================================

    private fun showSuccessDialog(orderId: String) {

        AlertDialog.Builder(this)

            .setTitle("Đặt hàng thành công!")

            .setMessage(

                "Mã đơn hàng:\n$orderId\n\n" +

                        "Trạng thái: Chờ xử lý\n\n" +

                        "Thanh toán khi nhận hàng (COD)\n\n" +

                        "Cảm ơn bạn đã mua sắm tại TechStore!"
            )

            .setPositiveButton("Về trang chủ") { _, _ ->

                openHome()
            }

            .setNegativeButton("Xem đơn hàng") { _, _ ->

                openOrderDetail(orderId)
            }

            .setCancelable(false)

            .show()
    }

    // ==========================================
    // TRẠNG THÁI TẢI DỮ LIỆU
    // ==========================================

    private fun setLoading(loading: Boolean) {

        isLoading = loading

        binding.progressBar.visibility =
            if (loading) View.VISIBLE
            else View.GONE

        updateButtons()
    }

    private fun showLoadError(message: String) {

        orderItems = emptyList()

        binding.orderItemsContainer.removeAllViews()

        binding.loadStatusTxt.text = message

        binding.loadStatusTxt.visibility =
            View.VISIBLE

        binding.retryBtn.visibility =
            View.VISIBLE

        calculateTotal()

        setLoading(false)
    }

    private fun updateButtons() {

        val enabled =
            !isLoading &&
                    !isApplyingVoucher &&
                    !isSubmitting &&
                    !isConfirming &&
                    !orderCompleted &&
                    orderItems.isNotEmpty()

        binding.confirmOrderBtn.isEnabled =
            enabled

        binding.confirmOrderBtn.alpha =
            if (enabled) 1f else 0.5f

        binding.confirmOrderBtn.text =
            when {

                orderCompleted ->
                    "Đã đặt hàng"

                isSubmitting ->
                    "Đang đặt hàng..."

                isLoading ->
                    "Đang tải..."

                else ->
                    "Đặt hàng"
            }

        val canEdit =
            !isSubmitting &&
                    !isConfirming &&
                    !orderCompleted

        binding.nameEdt.isEnabled = canEdit

        binding.phoneEdt.isEnabled = canEdit

        binding.addressEdt.isEnabled = canEdit

        val canEditVoucher = canEdit && !isLoading && !isApplyingVoucher && orderItems.isNotEmpty()
        binding.voucherEdt.isEnabled = canEditVoucher
        binding.applyVoucherBtn.isEnabled = canEditVoucher
        val currentCode = binding.voucherEdt.text?.toString()?.trim().orEmpty()
        val isShowingRemove = appliedVoucher != null &&
                (currentCode.isEmpty() || currentCode.equals(appliedVoucher!!.code, ignoreCase = true))
        binding.applyVoucherBtn.text = when {
            isApplyingVoucher -> "..."
            isShowingRemove -> "Gỡ mã"
            else -> "Áp dụng"
        }

        binding.retryBtn.isEnabled =
            !isLoading && !isSubmitting
    }    // ==========================================
    // SỰ KIỆN NÚT BẤM
    // ==========================================

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            handleBack()
        }

        binding.applyVoucherBtn.setOnClickListener {

            applyVoucher()
        }

        binding.voucherDescTxt.setOnClickListener {
            if (!isLoading && !isSubmitting && !isConfirming && !orderCompleted && appliedVoucher != null) {
                clearAppliedVoucher(clearInput = true)
                showMessage("Đã gỡ mã giảm giá")
            }
        }

        binding.voucherEdt.doAfterTextChanged {
            if (!isApplyingVoucher) {
                updateButtons()
            }
        }

        binding.confirmOrderBtn.setOnClickListener {

            confirmOrder()
        }

        binding.retryBtn.setOnClickListener {

            loadOrderItems()
        }
    }

    private fun setupBackNavigation() {

        onBackPressedDispatcher.addCallback(

            this,

            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    handleBack()
                }
            }
        )
    }

    private fun handleBack() {

        if (isSubmitting) {

            showMessage(
                "Đang tạo đơn hàng, vui lòng chờ"
            )

        } else if (orderCompleted) {

            openHome()

        } else {

            finish()
        }
    }

    // ==========================================
    // VỀ TRANG CHỦ
    // ==========================================

    private fun openHome() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    // ==========================================
    // MỞ CHI TIẾT ĐƠN HÀNG
    // ==========================================

    private fun openOrderDetail(orderId: String) {

        val homeIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val detailIntent = Intent(
            this,
            OrderDetailActivity::class.java
        ).apply {

            putExtra("ORDER_ID", orderId)
        }

        startActivities(
            arrayOf(
                homeIntent,
                detailIntent
            )
        )

        finish()
    }

    // ==========================================
    // KIỂM TRA VÒNG ĐỜI ACTIVITY
    // ==========================================

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }

    // ==========================================
    // HIỂN THỊ THÔNG BÁO
    // ==========================================

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}