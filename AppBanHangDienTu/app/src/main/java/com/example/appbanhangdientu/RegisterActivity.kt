
package com.example.appbanhangdientu

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityRegisterBinding
import com.google.firebase.firestore.FieldValue

class RegisterActivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = false

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.emailEdt.hint = "Email"

        binding.registerBtn.setOnClickListener {
            register()
        }

        binding.loginTxt.setOnClickListener {
            finish()
        }
    }

    private fun register() {

        val fullName = binding.nameEdt.text.toString().trim()
        val email = binding.emailEdt.text.toString().trim()
        val password = binding.passwordEdt.text.toString()

        if (fullName.isBlank()) {
            binding.nameEdt.error = "Vui lòng nhập họ tên"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailEdt.error = "Email không hợp lệ"
            return
        }

        if (password.length < 8) {
            binding.passwordEdt.error = "Mật khẩu phải có ít nhất 8 ký tự"
            return
        }

        setLoading(true)

        FirebaseManager.auth
            .createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->

                val user = result.user

                if (user == null) {
                    setLoading(false)
                    showMessage("Không thể tạo tài khoản")
                    return@addOnSuccessListener
                }

                val userData = hashMapOf(
                    "uid" to user.uid,
                    "fullName" to fullName,
                    "email" to email,
                    "phone" to "",
                    "address" to "",
                    "role" to "customer",
                    "createdAt" to FieldValue.serverTimestamp()
                )

                FirebaseManager.users
                    .document(user.uid)
                    .set(userData)
                    .addOnSuccessListener {

                        FirebaseManager.logout()

                        showMessage("Đăng ký thành công!")

                        finish()

                    }.addOnFailureListener {

                        user.delete().addOnCompleteListener { task ->

                            FirebaseManager.logout()
                            setLoading(false)

                            if (task.isSuccessful) {
                                showMessage("Không thể lưu hồ sơ. Vui lòng thử lại.")
                            } else {
                                showMessage("Tạo hồ sơ thất bại. Liên hệ quản trị viên.")
                            }
                        }
                    }

            }.addOnFailureListener {

                setLoading(false)
                showMessage("Đăng ký thất bại: ${it.localizedMessage}")
            }
    }

    private fun setLoading(loading: Boolean) {
        binding.registerBtn.isEnabled = !loading
        binding.loginTxt.isEnabled = !loading
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
