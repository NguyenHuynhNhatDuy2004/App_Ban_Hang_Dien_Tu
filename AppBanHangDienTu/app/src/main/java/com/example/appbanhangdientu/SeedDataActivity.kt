package com.example.appbanhangdientu

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.text.InputType
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.FirebaseSeeder

class SeedDataActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 80, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Khởi tạo Firebase Database"
            textSize = 24f
        }

        val email = EditText(this).apply {
            setText("admin@techstore.com")
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        val password = EditText(this).apply {
            hint = "Mật khẩu Admin"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val button = Button(this).apply {
            text = "Khởi tạo dữ liệu"
        }

        val status = TextView(this).apply {
            text = "Chưa khởi tạo"
            textSize = 16f
        }

        layout.addView(title)
        layout.addView(email)
        layout.addView(password)
        layout.addView(button)
        layout.addView(status)

        setContentView(layout)

        button.setOnClickListener {

            if (password.text.isBlank()) {
                password.error = "Nhập mật khẩu"
                return@setOnClickListener
            }

            button.isEnabled = false
            status.text = "Đang đăng nhập..."

            FirebaseManager.auth.signInWithEmailAndPassword(
                email.text.toString().trim(),
                password.text.toString()
            ).addOnSuccessListener {

                status.text = "Đang khởi tạo dữ liệu..."

                FirebaseSeeder.seedData(
                    context = this,
                    onSuccess = {
                        status.text =
                            "Khởi tạo dữ liệu thành công!"
                        FirebaseManager.logout()
                        button.isEnabled = true
                    },
                    onError = { error ->
                        status.text = "Lỗi: ${error.message}"
                        FirebaseManager.logout()
                        button.isEnabled = true
                    }
                )

            }.addOnFailureListener {
                status.text = "Lỗi đăng nhập: ${it.message}"
                button.isEnabled = true
            }
        }
    }
}
