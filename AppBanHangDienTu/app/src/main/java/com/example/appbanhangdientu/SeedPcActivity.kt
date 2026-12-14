
package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.appbanhangdientu.data.PcComponentSeeder

class SeedPcActivity : AdminBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(40, 80, 40, 40)
        }

        val title = TextView(this).apply {

            text = "KHỞI TẠO LINH KIỆN PC"

            textSize = 22f
        }

        val status = TextView(this).apply {

            text = "Thêm 27 sản phẩm và 10 danh mục"

            textSize = 16f
        }

        val seedButton = Button(this).apply {

            text = "Khởi tạo dữ liệu Firebase"
        }

        val backButton = Button(this).apply {

            text = "Quay lại"
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(seedButton)
        layout.addView(backButton)

        setContentView(layout)

        seedButton.setOnClickListener {

            seedButton.isEnabled = false

            status.text = "Đang thêm dữ liệu..."

            PcComponentSeeder.seed(

                onSuccess = {

                    status.text =
                        "Khởi tạo dữ liệu thành công!"

                    seedButton.isEnabled = true
                },

                onError = {

                    status.text =
                        "Lỗi: ${it.message}"

                    seedButton.isEnabled = true
                }
            )
        }

        backButton.setOnClickListener {

            finish()
        }
    }
}
