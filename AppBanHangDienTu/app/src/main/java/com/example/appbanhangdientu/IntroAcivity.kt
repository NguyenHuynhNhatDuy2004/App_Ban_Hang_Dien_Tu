package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.getBooleanSafe
import com.example.appbanhangdientu.databinding.ActivityIntroBinding
import com.google.firebase.firestore.Source

class IntroAcivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = false

    private lateinit var binding: ActivityIntroBinding

    private var isChecking = false
    private var isNavigating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityIntroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    private fun setupListeners() {

        binding.startBtn.setOnClickListener {

            if (!isChecking && !isNavigating) {
                checkSession()
            }
        }

        binding.signInTxt.setOnClickListener {

            if (!isChecking && !isNavigating) {
                FirebaseManager.logout()
                openScreen(LoginActivity::class.java)
            }
        }
    }

    private fun checkSession() {

        val user = FirebaseManager.auth.currentUser

        if (user == null) {

            openScreen(LoginActivity::class.java)
            return
        }

        setLoading(true)

        FirebaseManager.users
            .document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                if (!isActivityValid()) {
                    return@addOnSuccessListener
                }

                setLoading(false)

                if (FirebaseManager.auth.currentUser?.uid != user.uid) {
                    openScreen(LoginActivity::class.java)
                    return@addOnSuccessListener
                }

                if (!document.exists()) {
                    FirebaseManager.logout()
                    showMessage("Không tìm thấy thông tin tài khoản")
                    openScreen(LoginActivity::class.java)
                    return@addOnSuccessListener
                }

                if (document.getBooleanSafe("isLocked") == true) {

                    FirebaseManager.logout()

                    showMessage("Tài khoản của bạn đã bị khóa")

                    openScreen(LoginActivity::class.java)

                    return@addOnSuccessListener
                }

                when (document.getString("role")) {

                    "customer" -> {
                        openScreen(MainActivity::class.java)
                    }

                    "admin" -> {
                        openScreen(AdminDashboardActivity::class.java)
                    }

                    else -> {
                        FirebaseManager.logout()
                        showMessage("Tài khoản không có quyền truy cập")
                        openScreen(LoginActivity::class.java)
                    }
                }

            }.addOnFailureListener {

                if (isActivityValid()) {

                    setLoading(false)

                    showMessage(
                        "Không thể kiểm tra tài khoản. " +
                                "Vui lòng kiểm tra kết nối mạng và thử lại."
                    )
                }
            }
    }

    private fun setLoading(loading: Boolean) {

        isChecking = loading

        binding.startBtn.isEnabled = !loading
        binding.signInTxt.isEnabled = !loading

        binding.startBtn.text = if (loading) {
            "Đang kiểm tra..."
        } else {
            getString(R.string.letgo)
        }
    }

    private fun openScreen(destination: Class<*>) {

        if (isNavigating || !isActivityValid()) {
            return
        }

        isNavigating = true

        val intent = Intent(this, destination)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
