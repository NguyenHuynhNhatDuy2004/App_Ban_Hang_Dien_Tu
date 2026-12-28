package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.databinding.ActivityIntroBinding
import com.google.firebase.firestore.FieldValue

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
            .get()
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
                    val newUserData = hashMapOf(
                        "uid" to user.uid,
                        "fullName" to (user.displayName ?: "Khách hàng"),
                        "email" to (user.email ?: ""),
                        "phone" to "",
                        "address" to "",
                        "role" to "customer",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    FirebaseManager.users.document(user.uid).set(newUserData)
                        .addOnSuccessListener {
                            if (isActivityValid()) openScreen(MainActivity::class.java)
                        }
                        .addOnFailureListener {
                            if (isActivityValid()) openScreen(MainActivity::class.java)
                        }
                    return@addOnSuccessListener
                }

                if (document.getBoolean("isLocked") == true) {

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

                        openScreen(MainActivity::class.java)
                    }
                }

            }.addOnFailureListener {

                if (isActivityValid()) {

                    setLoading(false)

                    // Kể cả nếu Firestore lỗi/mạng chập chờn, đã có user đăng nhập Auth thì vẫn vào thẳng MainActivity
                    openScreen(MainActivity::class.java)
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
