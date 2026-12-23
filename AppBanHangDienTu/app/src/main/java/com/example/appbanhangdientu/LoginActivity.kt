package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityLoginBinding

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

                        val role = document.getString("role")
                        if (document.getBoolean("isLocked") == true) {

                            FirebaseManager.logout()

                            setLoading(false)

                            showMessage("Tài khoản của bạn đã bị khóa")

                            return@addOnSuccessListener
                        }

                        if (!document.exists() || role != expectedRole) {

                            FirebaseManager.logout()
                            setLoading(false)

                            showMessage(
                                "Tài khoản không có quyền đăng nhập tại đây"
                            )

                        } else {

                            val target = if (role == "admin") {
                                AdminDashboardActivity::class.java
                            } else {
                                MainActivity::class.java
                            }

                            showMessage("Đăng nhập thành công!")

                            val intent = Intent(this, target)
                            intent.flags =
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK

                            startActivity(intent)
                            finish()
                        }

                    }.addOnFailureListener {

                        FirebaseManager.logout()
                        setLoading(false)
                        showMessage("Không thể kiểm tra quyền tài khoản")
                    }

            }.addOnFailureListener {

                setLoading(false)
                showMessage("Đăng nhập thất bại. Kiểm tra email, mật khẩu và kết nối mạng.")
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
