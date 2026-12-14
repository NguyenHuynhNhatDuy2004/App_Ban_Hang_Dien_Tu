
package com.example.appbanhangdientu.buildquest

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.data.BuildQuestRepository
import com.example.appbanhangdientu.model.PcBuild

class BuildSuggestionActivity : Activity() {

    private lateinit var buttons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_build_suggestion)

        buttons = listOf(
            findViewById(R.id.btnDetailBudget),
            findViewById(R.id.btnDetailBalanced),
            findViewById(R.id.btnDetailPerformance)
        )

        buttons.forEachIndexed { index, button ->

            button.isEnabled = false

            val card = button.parent as LinearLayout
            card.visibility = View.GONE

            button.setOnClickListener {

                openDetail(index)
            }
        }

        findViewById<Button>(R.id.btnBackSuggestion)
            .setOnClickListener {

                finish()
            }

        BuildDemoData.budget =
            intent.getLongExtra(
                "BUDGET",
                20000000L
            )

        BuildDemoData.purpose =
            intent.getStringExtra("PURPOSE")
                ?: "GENERAL"

        BuildDemoData.priority =
            intent.getStringExtra("PRIORITY")
                ?: "BALANCED"

        BuildDemoData.devices =
            intent.getStringArrayListExtra("DEVICES")
                ?: emptyList()

        loadBuilds()
    }

    private fun loadBuilds() {

        BuildDemoData.builds = emptyList()

        Toast.makeText(
            this,
            "Đang tải linh kiện từ Firebase...",
            Toast.LENGTH_SHORT
        ).show()

        BuildQuestRepository.loadComponents(

            context = this,

            onSuccess = { products ->

                if (isFinishing || isDestroyed) {
                    return@loadComponents
                }

                BuildDemoData.products = products

                Thread {

                    val builds =
                        BuildRecommendationEngine.recommend(
                            products = products,
                            budget = BuildDemoData.budget,
                            purpose = BuildDemoData.purpose,
                            priority = BuildDemoData.priority,
                            devices = BuildDemoData.devices
                        )

                    runOnUiThread {

                        if (!isFinishing && !isDestroyed) {

                            BuildDemoData.builds = builds

                            displayBuilds(builds)
                        }
                    }

                }.start()
            },

            onError = {

                if (!isFinishing && !isDestroyed) {

                    Toast.makeText(
                        this,
                        "Không thể tải linh kiện: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun displayBuilds(builds: List<PcBuild>) {

        if (builds.isEmpty()) {

            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Không tìm thấy cấu hình")
                .setMessage(
                    "Không có cấu hình phù hợp với ngân sách " +
                            "hoặc thông số linh kiện hiện tại. " +
                            "Vui lòng điều chỉnh ngân sách."
                )
                .setPositiveButton("Quay lại") { _, _ ->
                    finish()
                }
                .show()

            return
        }

        buttons.forEachIndexed { index, button ->

            val card = button.parent as LinearLayout

            val build = builds.getOrNull(index)

            if (build == null) {

                card.visibility = View.GONE

            } else {

                card.visibility = View.VISIBLE

                updateCard(card, build, index)

                button.isEnabled = true
            }
        }
    }

    private fun updateCard(
        card: LinearLayout,
        build: PcBuild,
        index: Int
    ) {

        val cpu = build.getComponent("CPU")
        val gpu = build.getComponent("GPU")
        val ram = build.getComponent("RAM")
        val ssd = build.getComponent("SSD")

        (card.getChildAt(0) as TextView).text =
            if (index == 0) {
                "★ CẤU HÌNH ĐỀ XUẤT"
            } else {
                build.name.uppercase()
            }

        (card.getChildAt(1) as TextView).text =
            build.name

        (card.getChildAt(2) as TextView).text =
            BuildDemoData.formatPrice(build.totalPrice)

        (card.getChildAt(3) as TextView).text =
            "CPU: ${cpu?.title ?: "Chưa có"}"

        (card.getChildAt(4) as TextView).text =
            "GPU: ${gpu?.title ?: "Đồ họa tích hợp"}"

        (card.getChildAt(5) as TextView).text =
            "RAM: ${ram?.title ?: "Chưa có"}"

        (card.getChildAt(6) as TextView).text =
            "SSD: ${ssd?.title ?: "Chưa có"}"
    }

    private fun openDetail(index: Int) {

        if (!BuildDemoData.selectBuild(index)) {
            return
        }

        val intent = Intent(
            this,
            BuildDetailActivity::class.java
        )

        startActivity(intent)
    }
}
