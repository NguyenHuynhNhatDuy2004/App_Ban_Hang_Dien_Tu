
package com.example.appbanhangdientu.buildquest

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import com.example.appbanhangdientu.BaseActivity
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.model.Product

class ChangeComponentActivity : BaseActivity() {

    private val options =
        mutableMapOf<Int, Product?>()

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(
            R.layout.activity_change_component
        )

        val build = BuildDemoData.selectedBuild

        if (build == null) {

            finish()

            return
        }

        val rgGPU = findViewById<RadioGroup>(R.id.rgGPU)

        rgGPU.removeAllViews()

        val currentGpu = build.getComponent("GPU")

        val cpu = build.getComponent("CPU")

        val gpuProducts = BuildDemoData.products
            .filter { it.category == "GPU" }
            .sortedBy { it.price }

        fun addOption(product: Product?) {

            val radioButton = RadioButton(this).apply {

                id = View.generateViewId()

                text = if (product == null) {

                    "Sử dụng đồ họa tích hợp"

                } else {

                    "${product.title}\n" +
                            BuildDemoData.formatPrice(product.price)
                }

                textSize = 16f

                setPadding(30, 30, 30, 30)

                setBackgroundResource(
                    R.drawable.bg_build_option
                )
            }

            val params = RadioGroup.LayoutParams(
                RadioGroup.LayoutParams.MATCH_PARENT,
                RadioGroup.LayoutParams.WRAP_CONTENT
            )

            params.bottomMargin = 20

            rgGPU.addView(radioButton, params)

            options[radioButton.id] = product

            if (currentGpu?.id == product?.id) {

                rgGPU.check(radioButton.id)
            }
        }

        if (cpu?.specifications
                ?.get("integratedGraphics") == "true"
        ) {

            addOption(null)
        }

        gpuProducts.forEach {

            addOption(it)
        }

        findViewById<Button>(R.id.btnConfirmComponent)
            .setOnClickListener {

                val selectedId = rgGPU.checkedRadioButtonId

                if (!options.containsKey(selectedId)) {

                    Toast.makeText(
                        this,
                        "Vui lòng chọn linh kiện",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }

                val selectedGpu = options[selectedId]

                val success =
                    BuildDemoData.replaceGpu(selectedGpu)

                if (success) {

                    Toast.makeText(
                        this,
                        "Đã cập nhật card đồ họa",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } else {

                    Toast.makeText(
                        this,
                        "GPU không tương thích hoặc vượt ngân sách",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

        findViewById<Button>(R.id.btnBackComponent)
            .setOnClickListener {

                finish()
            }
    }
}
