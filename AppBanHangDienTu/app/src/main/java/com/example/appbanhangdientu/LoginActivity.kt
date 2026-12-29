package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.getBooleanSafe
import com.example.appbanhangdientu.databinding.ActivityLoginBinding
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import java.util.Locale

class LoginActivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = false

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.emailEdt.hint = "Email"

        binding.loginBtn.setOnClickListener {
            login("customer")
        }

        binding.adminLoginBtn.setOnClickListener {
            login("admin")
        }

        binding.registerTxt.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login(expectedRole: String) {
        val email = binding.emailEdt.text.toString().trim()
        val password = binding.passwordEdt.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailEdt.error = "Email không hợp lệ"
            return
        }

        if (password.isBlank()) {
            binding.passwordEdt.error = "Vui lòng nhập mật khẩu"
            return
        }

        setLoading(true)

        FirebaseManager.auth
            .signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                val uid = result.user?.uid

                if (uid == null) {
                    FirebaseManager.logout()
                    setLoading(false)
                    showMessage("Không tìm thấy tài khoản")
                    return@addOnSuccessListener
                }

                FirebaseManager.users.document(uid)
                    .get(Source.SERVER)
                    .addOnSuccessListener { document ->
                        if (isFinishing || isDestroyed) return@addOnSuccessListener

                        // 1. Kiểm tra tài khoản bị khóa
                        if (document.exists() && document.getBooleanSafe("isLocked") == true) {
                            FirebaseManager.logout()
                            setLoading(false)
                            showMessage("Tài khoản của bạn đã bị khóa")
                            return@addOnSuccessListener
                        }

                        // 2. Nếu chưa có hồ sơ Firestore: chỉ khởi tạo khi đăng nhập đúng cổng Khách hàng
                        if (!document.exists()) {
                            if (expectedRole != "customer") {
                                FirebaseManager.logout()
                                setLoading(false)
                                showMessage("Tài khoản không có quyền đăng nhập tại đây")
                                return@addOnSuccessListener
                            }

                            val displayName = result.user?.displayName?.trim()
                            val name = if (displayName != null && displayName.length in 2..100) {
                                displayName
                            } else {
                                "Khách hàng"
                            }
                            val normalizedEmail =
                                result.user?.email ?: email.lowercase(Locale.ROOT)
                            val newUserData = hashMapOf(
                                "uid" to uid,
                                "fullName" to name,
                                "email" to normalizedEmail,
                                "phone" to "",
                                "address" to "",
                                "role" to "customer",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            FirebaseManager.users.document(uid)
                                .set(newUserData)
                                .addOnSuccessListener {
                                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                                    showMessage("Đăng nhập thành công!")
                                    navigateToHome(MainActivity::class.java)
                                }
                                .addOnFailureListener { error ->
                                    if (isFinishing || isDestroyed) return@addOnFailureListener
                                    FirebaseManager.logout()
                                    setLoading(false)
                                    showMessage(
                                        "Không thể khởi tạo hồ sơ: ${error.message ?: "Vui lòng thử lại"}"
                                    )
                                }
                            return@addOnSuccessListener
                        }

                        // 3. Kiểm tra đúng vai trò của nút đăng nhập
                        val role = document.getString("role")
                        if (role != expectedRole) {
                            FirebaseManager.logout()
                            setLoading(false)
                            showMessage("Tài khoản không có quyền đăng nhập tại đây")
                            return@addOnSuccessListener
                        }

                        val target = if (role == "admin") {
                            AdminDashboardActivity::class.java
                        } else {
                            MainActivity::class.java
                        }

                        showMessage("Đăng nhập thành công!")
                        navigateToHome(target)

                    }.addOnFailureListener { error ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        FirebaseManager.logout()
                        setLoading(false)
                        showMessage(
                            "Không thể kiểm tra quyền tài khoản: ${error.message ?: "Vui lòng thử lại"}"
                        )
                    }

            }.addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                showMessage("Đăng nhập thất bại: ${it.localizedMessage}")
            }
    }

    private fun navigateToHome(target: Class<*>) {
        val intent = Intent(this, target)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun setLoading(loading: Boolean) {
        binding.loginBtn.isEnabled = !loading
        binding.adminLoginBtn.isEnabled = !loading
        binding.registerTxt.isEnabled = !loading
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
