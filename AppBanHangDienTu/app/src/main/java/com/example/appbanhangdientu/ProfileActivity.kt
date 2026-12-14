
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.databinding.ActivityProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Locale

class ProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityProfileBinding

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (auth.currentUser == null) {
            logout()
            return
        }

        binding.adminDashboardBtn.visibility =
            android.view.View.GONE

        binding.editProfileBtn.setOnClickListener {
            editProfile()
        }

        binding.orderHistoryBtn.setOnClickListener {
            showOrderHistory()
        }

        binding.logoutBtn.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có muốn đăng xuất?")
                .setPositiveButton("Đăng xuất") { _, _ ->
                    logout()
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        binding.homeNav.setOnClickListener {

            val intent = Intent(this, MainActivity::class.java)

            intent.flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            startActivity(intent)
            finish()
        }

        binding.cartNav.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
            finish()
        }

        binding.bellNav.setOnClickListener {
            startActivity(Intent(this, NotificationActivity::class.java))
            finish()
        }
    }

    private fun editProfile() {

        val uid = auth.currentUser?.uid ?: return

        val ref = db.collection("users").document(uid)

        ref.get()
            .addOnSuccessListener { document ->

                val layout = LinearLayout(this)

                layout.orientation = LinearLayout.VERTICAL
                layout.setPadding(48, 16, 48, 16)

                val name = EditText(this)
                name.hint = "Họ và tên"
                name.setText(document.getString("fullName") ?: "")

                val phone = EditText(this)
                phone.hint = "Số điện thoại"
                phone.inputType = android.text.InputType.TYPE_CLASS_PHONE
                phone.setText(document.getString("phone") ?: "")

                val address = EditText(this)
                address.hint = "Địa chỉ"
                address.setText(document.getString("address") ?: "")

                layout.addView(name)
                layout.addView(phone)
                layout.addView(address)

                val dialog = AlertDialog.Builder(this)
                    .setTitle("Chỉnh sửa hồ sơ")
                    .setView(layout)
                    .setPositiveButton("Lưu", null)
                    .setNegativeButton("Hủy", null)
                    .create()

                dialog.show()

                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener {

                        val fullName = name.text.toString().trim()
                        val phoneNumber = phone.text.toString().trim()

                        if (fullName.isBlank()) {
                            name.error = "Nhập họ tên"
                            return@setOnClickListener
                        }

                        if (
                            phoneNumber.isNotBlank() &&
                            !phoneNumber.matches(Regex("^0[0-9]{9}$"))
                        ) {
                            phone.error = "Số điện thoại không hợp lệ"
                            return@setOnClickListener
                        }

                        ref.update(
                            mapOf(
                                "fullName" to fullName,
                                "phone" to phoneNumber,
                                "address" to address.text.toString().trim()
                            )
                        ).addOnSuccessListener {

                            showMessage("Đã cập nhật hồ sơ")
                            dialog.dismiss()

                        }.addOnFailureListener {

                            showMessage("Lỗi: ${it.message}")
                        }
                    }

            }.addOnFailureListener {
                showMessage("Lỗi: ${it.message}")
            }
    }

    private fun showOrderHistory() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("orders")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { snapshot ->

                val orders = snapshot.documents
                    .sortedByDescending {
                        it.getTimestamp("createdAt")?.seconds ?: 0L
                    }

                if (orders.isEmpty()) {
                    showMessage("Bạn chưa có đơn hàng")
                    return@addOnSuccessListener
                }

                val formatter = NumberFormat.getCurrencyInstance(
                    Locale("vi", "VN")
                )

                val labels = orders.map {

                    "${it.id}\n" +
                            "${it.getString("status")}\n" +
                            formatter.format(it.getDouble("totalPrice") ?: 0.0)

                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Lịch sử đơn hàng")
                    .setItems(labels) { _, position ->

                        val order = orders[position]

                        val items = order.get("items") as? List<*>
                            ?: emptyList<Any>()

                        val details = items.mapNotNull { item ->

                            val data = item as? Map<*, *>
                                ?: return@mapNotNull null

                            "${data["title"]} x${data["quantity"]}"

                        }.joinToString("\n")

                        AlertDialog.Builder(this)
                            .setTitle("Chi tiết đơn hàng")
                            .setMessage(
                                "Mã đơn: ${order.id}\n\n" +
                                        "$details\n\n" +
                                        "Địa chỉ: ${order.getString("address")}\n" +
                                        "Trạng thái: ${order.getString("status")}\n" +
                                        "Thanh toán: ${order.getString("paymentStatus")}\n" +
                                        "Tổng tiền: " +
                                        formatter.format(
                                            order.getDouble("totalPrice") ?: 0.0
                                        )
                            )
                            .setPositiveButton("Đóng", null)
                            .show()
                    }
                    .setNegativeButton("Đóng", null)
                    .show()

            }.addOnFailureListener {
                showMessage("Lỗi: ${it.message}")
            }
    }

    private fun logout() {

        auth.signOut()

        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
