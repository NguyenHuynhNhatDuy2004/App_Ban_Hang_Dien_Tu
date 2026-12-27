
package com.example.appbanhangdientu.buildquest

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.appbanhangdientu.BaseActivity
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.CartActivity
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.model.PcBuild

class CompatibilityActivity : BaseActivity() {

    private lateinit var addButton: Button

    private var isAdding = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_compatibility)

        val build = BuildDemoData.selectedBuild

        if (build == null) {

            finish()

            return
        }

        val results =
            CompatibilityChecker.check(build)

        val compatible =
            results.all { it.passed }

        val txtTotal = findViewById<TextView>(
            R.id.txtCompatibilityTotal
        )

        val container =
            txtTotal.parent as LinearLayout

        val banner =
            container.getChildAt(1) as LinearLayout

        val bannerTitle =
            banner.getChildAt(0) as TextView

        val bannerDescription =
            banner.getChildAt(1) as TextView

        bannerTitle.text = if (compatible) {

            "✓ Tương thích cơ bản"

        } else {

            "Cấu hình chưa tương thích"
        }

        bannerTitle.setTextColor(
            Color.parseColor(
                if (compatible) "#16A34A"
                else "#DC2626"
            )
        )

        bannerDescription.text =

            "Đạt ${results.count { it.passed }}" +
                    "/${results.size} điều kiện kiểm tra\n\n" +

                    "Ngân sách: " +

                    BuildDemoData.formatPrice(
                        BuildDemoData.budget.toDouble()
                    ) +

                    "\nCòn lại: " +

                    BuildDemoData.formatPrice(

                        BuildDemoData.budget -
                                build.totalPrice
                    ) +

                    "\n\nKết quả chỉ đánh giá " +
                    "tính tương thích cơ bản."

        // Xóa các kết quả hardcode trong XML

        repeat(4) {

            container.removeViewAt(3)
        }

        // Hiển thị kết quả kiểm tra thực tế

        results.forEachIndexed { index, result ->

            val item = TextView(this).apply {

                text =
                    "${if (result.passed) "✓" else "✗"} " +
                            "${result.title}\n${result.message}"

                textSize = 16f

                setTextColor(
                    Color.parseColor(
                        if (result.passed) "#15803D"
                        else "#DC2626"
                    )
                )

                setPadding(35, 35, 35, 35)

                setBackgroundResource(
                    R.drawable.bg_build_option
                )
            }

            val params =
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

            params.topMargin = 20

            container.addView(
                item,
                3 + index,
                params
            )
        }

        txtTotal.text =
            "Tổng giá: " +
                    BuildDemoData.formatPrice(
                        build.totalPrice
                    )

        addButton = findViewById(
            R.id.btnAddBuildToCart
        )

        addButton.isEnabled =
            compatible &&
                    build.totalPrice <= BuildDemoData.budget

        addButton.setOnClickListener {

            if (!isAdding) {

                showConfirmDialog(build)
            }
        }

        findViewById<Button>(
            R.id.btnBackCompatibility
        ).setOnClickListener {

            if (!isAdding) {

                finish()
            }
        }
    }

    // ==========================================
    // XÁC NHẬN THÊM CẤU HÌNH
    // ==========================================

    private fun showConfirmDialog(build: PcBuild) {

        val message = buildString {

            append("Cấu hình: ${build.name}\n\n")

            build.components.forEach { product ->

                append("• ${product.title}\n")
            }

            append("\nSố linh kiện: ")

            append(build.components.size)

            append("\nTổng giá: ")

            append(
                BuildDemoData.formatPrice(
                    build.totalPrice
                )
            )

            append("\n\nChưa bao gồm phí vận chuyển.")
        }

        AlertDialog.Builder(this)

            .setTitle("Thêm cấu hình vào giỏ hàng")

            .setMessage(message)

            .setNegativeButton("Hủy", null)

            .setPositiveButton("Xác nhận") { _, _ ->

                addBuildToCart(build)
            }

            .show()
    }

    // ==========================================
    // THÊM CẤU HÌNH VÀO FIREBASE
    // ==========================================

    private fun addBuildToCart(build: PcBuild) {

        if (isAdding) {
            return
        }

        isAdding = true

        addButton.isEnabled = false

        addButton.text = "Đang thêm vào giỏ hàng..."

        CartRepository.addBuildToCart(

            build = build,

            budget = BuildDemoData.budget,

            onSuccess = {

                if (!isFinishing && !isDestroyed) {

                    isAdding = false

                    Toast.makeText(
                        this,
                        "Đã thêm toàn bộ cấu hình vào giỏ hàng",
                        Toast.LENGTH_LONG
                    ).show()

                    val intent = Intent(
                        this,
                        CartActivity::class.java
                    )

                    intent.flags =
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP

                    startActivity(intent)

                    finish()
                }
            },

            onError = { error ->

                if (!isFinishing && !isDestroyed) {

                    isAdding = false

                    addButton.isEnabled = true

                    addButton.text =
                        "Thêm cấu hình vào giỏ hàng"

                    AlertDialog.Builder(this)

                        .setTitle("Không thể thêm cấu hình")

                        .setMessage(
                            error.message
                                ?: "Đã xảy ra lỗi"
                        )

                        .setPositiveButton(
                            "Đóng",
                            null
                        )

                        .show()
                }
            }
        )
    }@Suppress("DEPRECATION")
    override fun onBackPressed() {

        if (isAdding) {

            Toast.makeText(

                this,

                "Đang thêm cấu hình, vui lòng chờ",

                Toast.LENGTH_SHORT

            ).show()

        } else {

            super.onBackPressed()
        }
    }
}
