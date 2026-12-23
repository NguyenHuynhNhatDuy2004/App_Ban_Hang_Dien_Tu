
package com.example.appbanhangdientu.buildquest

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.appbanhangdientu.BaseActivity
import com.example.appbanhangdientu.R

class BuildDetailActivity : BaseActivity() {

    private lateinit var txtBuildName: TextView
    private lateinit var txtBuildTotal: TextView
    private lateinit var layoutComponents: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_build_detail)

        txtBuildName = findViewById(R.id.txtBuildName)

        txtBuildTotal = findViewById(R.id.txtBuildTotal)

        layoutComponents =
            findViewById(R.id.layoutComponents)

        findViewById<Button>(R.id.btnCheckCompatibility)
            .setOnClickListener {

                startActivity(
                    Intent(
                        this,
                        CompatibilityActivity::class.java
                    )
                )
            }

        findViewById<Button>(R.id.btnBackDetail)
            .setOnClickListener {

                finish()
            }
    }

    override fun onResume() {

        super.onResume()

        updateUI()
    }

    private fun dp(value: Int): Int {

        return (value * resources.displayMetrics.density)
            .toInt()
    }

    private fun updateUI() {

        val build = BuildDemoData.selectedBuild

        if (build == null) {

            Toast.makeText(
                this,
                "Vui lòng chọn lại cấu hình",
                Toast.LENGTH_SHORT
            ).show()

            finish()

            return
        }

        txtBuildName.text = build.name

        txtBuildTotal.text =
            "Tổng cộng: " +
                    BuildDemoData.formatPrice(build.totalPrice)

        layoutComponents.removeAllViews()

        val categories = listOf(
            "CPU",
            "Mainboard",
            "RAM",
            "GPU",
            "SSD",
            "PSU",
            "Case",
            "Màn hình",
            "Bàn phím",
            "Chuột"
        )

        categories.forEach { category ->

            val product = build.getComponent(category)

            if (product != null || category == "GPU") {

                val textView = TextView(this).apply {

                    text = if (product != null) {

                        "$category - ${product.title}\n" +
                                BuildDemoData.formatPrice(product.price)

                    } else {

                        "GPU - Đồ họa tích hợp"
                    }

                    textSize = 16f

                    setTextColor(
                        android.graphics.Color.parseColor(
                            "#172033"
                        )
                    )

                    setPadding(
                        dp(18), dp(18),
                        dp(18), dp(18)
                    )

                    setBackgroundResource(
                        R.drawable.bg_build_option
                    )
                }

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                params.topMargin = dp(10)

                layoutComponents.addView(
                    textView,
                    params
                )

                if (category == "GPU") {

                    val changeButton = Button(this).apply {

                        text = "Thay đổi card đồ họa"

                        isAllCaps = false

                        backgroundTintList =
                            android.content.res.ColorStateList
                                .valueOf(
                                    android.graphics.Color
                                        .parseColor("#625DE8")
                                )

                        setTextColor(
                            android.graphics.Color.WHITE
                        )

                        setOnClickListener {

                            startActivity(
                                Intent(
                                    this@BuildDetailActivity,
                                    ChangeComponentActivity::class.java
                                )
                            )
                        }
                    }

                    layoutComponents.addView(
                        changeButton,
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(48)
                        )
                    )
                }
            }
        }
    }
}
