package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityLoginBinding
import com.google.firebase.firestore.FieldValue

class LoginActivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = false

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.emailEdt.hint = "Email"

        binding.loginBtn.setOnClickListener {
            login()
        }

        binding.adminLoginBtn.setOnClickListener {
            login()
        }

        binding.registerTxt.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login() {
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
                val uid = result.user?.uid

                if (uid == null) {
                    FirebaseManager.logout()
                    setLoading(false)
                    showMessage("Không tìm thấy tài khoản")
                    return@addOnSuccessListener
                }

                FirebaseManager.users.document(uid)
                    .get()
                    .addOnSuccessListener { document ->

                        // 1. Kiểm tra tài khoản bị khóa
                        if (document.exists() && document.getBoolean("isLocked") == true) {
                            FirebaseManager.logout()
                            setLoading(false)
                            showMessage("Tài khoản của bạn đã bị khóa")
                            return@addOnSuccessListener
                        }

                        // 2. Tự động khởi tạo dữ liệu Firestore nếu thiếu
                        if (!document.exists()) {
                            val displayName = result.user?.displayName
                            val name = if (!displayName.isNullOrEmpty()) displayName else "Khách hàng"
                            val newUserData = hashMapOf(
                                "uid" to uid,
                                "fullName" to name,
                                "email" to email,
                                "phone" to "",
                                "address" to "",
                                "role" to "customer",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            FirebaseManager.users.document(uid)
                                .set(newUserData)
                                .addOnSuccessListener {
                                    showMessage("Đăng nhập thành công!")
                                    val intent = Intent(this, MainActivity::class.java)
                                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    startActivity(intent)
                                    finish()
                                }
                                .addOnFailureListener {
                                    // Vẫn cho vào MainActivity kể cả nếu tạo doc thất bại
                                    showMessage("Đăng nhập thành công!")
                                    val intent = Intent(this, MainActivity::class.java)
                                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    startActivity(intent)
                                    finish()
                                }
                            return@addOnSuccessListener
                        }

                        // 3. Tự động chuyển màn hình theo Role trong Firestore
                        val role = document.getString("role") ?: "customer"
                        val target = if (role == "admin") {
                            AdminDashboardActivity::class.java
                        } else {
                            MainActivity::class.java
                        }

                        showMessage("Đăng nhập thành công!")

                        val intent = Intent(this, target)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()

                    }.addOnFailureListener {
                        // Kể cả khi không đọc được Firestore (do quy tắc Security Rules hoặc lỗi mạng),
                        // chỉ cần Auth đăng nhập thành công là cho vào thẳng MainActivity!
                        setLoading(false)
                        showMessage("Đăng nhập thành công!")
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }

            }.addOnFailureListener {
                setLoading(false)
                showMessage("Đăng nhập thất bại: ${it.localizedMessage}")
            }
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
