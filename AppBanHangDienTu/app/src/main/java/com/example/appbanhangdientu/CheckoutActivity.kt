
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.OrderRepository
import com.example.appbanhangdientu.databinding.ActivityCheckoutBinding
import com.example.appbanhangdientu.model.CartItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Locale

class CheckoutActivity : BaseActivity() {

    private lateinit var binding: ActivityCheckoutBinding

    private var cartItems: List<CartItem> = emptyList()

    private var isSubmitting = false

    private val shippingFee = 30000.0

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (FirebaseAuth.getInstance().currentUser == null) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()
            return
        }

        binding.confirmOrderBtn.isEnabled = false

        setupPaymentMethods()
        setupListeners()
        loadCustomerInfo()
        loadCart()
    }

    private fun setupPaymentMethods() {

        binding.paymentRadioGroup.clearCheck()

        val unavailableMethods = setOf(
            R.id.radioMomo,
            R.id.radioBanking,
            R.id.radioZaloPay
        )

        for (i in 0 until binding.paymentRadioGroup.childCount) {

            val view =
                binding.paymentRadioGroup.getChildAt(i)

            if (view is RadioButton) {

                if (view.id in unavailableMethods) {

                    view.isEnabled = false
                    view.text = "${view.text} (Chưa hỗ trợ)"

                } else {

                    binding.paymentRadioGroup.check(view.id)
                }
            }
        }
    }

    private fun loadCustomerInfo() {

        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid ?: return

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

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

    private fun loadCart() {

        binding.confirmOrderBtn.isEnabled = false

        CartRepository.loadCart(
            context = this,

            onSuccess = { items ->

                cartItems = items

                calculateTotal()

                binding.confirmOrderBtn.isEnabled =
                    cartItems.isNotEmpty()

                if (cartItems.isEmpty()) {
                    showMessage("Giỏ hàng đang trống")
                }
            },

            onError = {

                showMessage(
                    "Lỗi tải giỏ hàng: ${it.message}"
                )
            }
        )
    }

    private fun calculateTotal() {

        val subtotal = cartItems.sumOf {
            it.product.price * it.quantity
        }

        val shipping = if (cartItems.isEmpty()) {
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

        binding.barTotalTxt.text =
            formatter.format(total)
    }

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            if (!isSubmitting) {
                finish()
            }
        }

        binding.confirmOrderBtn.setOnClickListener {

            if (!isSubmitting) {
                confirmOrder()
            }
        }
    }

    private fun confirmOrder() {

        val name =
            binding.nameEdt.text.toString().trim()

        val phone =
            binding.phoneEdt.text.toString().trim()

        val address =
            binding.addressEdt.text.toString().trim()

        if (name.isBlank()) {

            binding.nameEdt.error =
                "Vui lòng nhập tên người nhận"

            return
        }

        if (!phone.matches(Regex("^0[0-9]{9}$"))) {

            binding.phoneEdt.error =
                "Số điện thoại phải gồm 10 chữ số"

            return
        }

        if (address.isBlank()) {

            binding.addressEdt.error =
                "Vui lòng nhập địa chỉ giao hàng"

            return
        }

        if (cartItems.isEmpty()) {

            showMessage("Giỏ hàng đang trống")
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Xác nhận đặt hàng")
            .setMessage(
                "Người nhận: $name\n" +
                        "Số điện thoại: $phone\n" +
                        "Địa chỉ: $address\n" +
                        "Thanh toán: COD\n" +
                        "Tổng tiền: ${binding.totalTxt.text}"
            )
            .setPositiveButton("Đặt hàng") { _, _ ->

                submitOrder(name, phone, address)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun submitOrder(
        name: String,
        phone: String,
        address: String
    ) {

        if (isSubmitting) return

        isSubmitting = true

        binding.confirmOrderBtn.isEnabled = false

        binding.confirmOrderBtn.text = "Đang đặt hàng..."

        OrderRepository.createOrder(
            customerName = name,
            customerPhone = phone,
            address = address,
            cartItems = cartItems,

            onSuccess = { orderId ->

                cartItems = emptyList()

                showSuccessDialog(orderId)
            },

            onError = {

                isSubmitting = false

                binding.confirmOrderBtn.text =
                    "Xác nhận đặt hàng"

                showMessage(
                    "Đặt hàng thất bại: ${it.message}"
                )

                loadCart()
            }
        )
    }

    private fun showSuccessDialog(orderId: String) {

        AlertDialog.Builder(this)
            .setTitle("Đặt hàng thành công!")
            .setMessage(
                "Mã đơn hàng: $orderId\n\n" +
                        "Trạng thái: Chờ xử lý\n" +
                        "Thanh toán khi nhận hàng (COD)\n\n" +
                        "Cảm ơn bạn đã mua sắm tại Tech Store!"
            )
            .setPositiveButton("Về trang chủ") { _, _ ->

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
            .setCancelable(false)
            .show()
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
