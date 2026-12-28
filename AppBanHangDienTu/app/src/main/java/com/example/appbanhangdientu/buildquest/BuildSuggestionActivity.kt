package com.example.appbanhangdientu.buildquest

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.appbanhangdientu.BaseActivity
import com.example.appbanhangdientu.R
import com.example.appbanhangdientu.data.BuildQuestRepository
import com.example.appbanhangdientu.model.PcBuild

class BuildSuggestionActivity : BaseActivity() {

    private lateinit var buttons: List<Button>

    private var worker: Thread? = null

    private var isLoading = false

    private var isNavigating = false

    private var activeDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(
            R.layout.activity_build_suggestion
        )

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

        findViewById<Button>(
            R.id.btnBackSuggestion
        ).setOnClickListener {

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

    override fun onResume() {

        super.onResume()

        isNavigating = false
    }

    override fun onDestroy() {

        worker?.interrupt()

        worker = null

        activeDialog?.dismiss()

        activeDialog = null

        super.onDestroy()
    }

    private fun loadBuilds() {

        if (isLoading || !isActivityValid()) return

        isLoading = true

        BuildDemoData.clearResults()

        buttons.forEach { button ->

            button.isEnabled = false

            (button.parent as LinearLayout)
                .visibility = View.GONE
        }

        Toast.makeText(

            this,

            "Đang tải và phân tích linh kiện...",

            Toast.LENGTH_SHORT

        ).show()

        val budget = BuildDemoData.budget

        val purpose = BuildDemoData.purpose

        val priority = BuildDemoData.priority

        val devices = BuildDemoData.devices.toList()

        BuildQuestRepository.loadComponents(

            context = this,

            onSuccess = { products ->

                if (!isActivityValid()) {

                    return@loadComponents
                }

                BuildDemoData.products = products

                worker = Thread {

                    try {

                        val builds =

                            BuildRecommendationEngine
                                .recommend(

                                    products = products,

                                    budget = budget,

                                    purpose = purpose,

                                    priority = priority,

                                    devices = devices
                                )

                        if (
                            !Thread.currentThread()
                                .isInterrupted
                        ) {

                            runOnUiThread {

                                if (isActivityValid()) {

                                    isLoading = false

                                    BuildDemoData.builds =
                                        builds

                                    displayBuilds(builds)
                                }
                            }
                        }

                    } catch (error: Exception) {

                        runOnUiThread {

                            if (isActivityValid()) {

                                isLoading = false

                                showError(

                                    error.message
                                        ?: "Không thể tạo cấu hình"
                                )
                            }
                        }
                    }
                }

                worker?.start()
            },

            onError = { error ->

                if (isActivityValid()) {

                    isLoading = false

                    showError(

                        error.message
                            ?: "Không thể tải linh kiện"
                    )
                }
            }
        )
    }    private fun displayBuilds(
        builds: List<PcBuild>
    ) {

        if (builds.isEmpty()) {

            activeDialog = AlertDialog.Builder(this)

                .setTitle(
                    "Không tìm thấy cấu hình"
                )

                .setMessage(

                    "Chưa có cấu hình phù hợp với " +
                            "ngân sách và dữ liệu linh kiện.\n\n" +
                            "Bạn có thể tăng ngân sách, " +
                            "bỏ bớt thiết bị ngoại vi hoặc " +
                            "chọn lại nhu cầu sử dụng."
                )

                .setPositiveButton(
                    "Điều chỉnh"
                ) { _, _ ->

                    finish()
                }

                .setNegativeButton(
                    "Tải lại"
                ) { _, _ ->

                    loadBuilds()
                }

                .show()

            return
        }

        buttons.forEachIndexed { index, button ->

            val card =
                button.parent as LinearLayout

            val build =
                builds.getOrNull(index)

            if (build == null) {

                card.visibility = View.GONE

                button.isEnabled = false

            } else {

                card.visibility = View.VISIBLE

                updateCard(
                    card,
                    build,
                    index
                )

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

        fun setText(
            position: Int,
            value: String
        ) {

            (card.getChildAt(position) as? TextView)
                ?.text = value
        }

        setText(

            0,

            if (index == 0) {

                "★ CẤU HÌNH ĐỀ XUẤT"

            } else {

                build.name.uppercase()
            }
        )

        setText(
            1,
            build.name
        )

        setText(

            2,

            BuildDemoData.formatPrice(
                build.totalPrice
            )
        )

        setText(

            3,

            "CPU: ${cpu?.title ?: "Chưa có"}"
        )

        setText(

            4,

            "GPU: ${gpu?.title ?: "Đồ họa tích hợp"}"
        )

        setText(

            5,

            "RAM: ${ram?.title ?: "Chưa có"}"
        )

        setText(

            6,

            "SSD: ${ssd?.title ?: "Chưa có"}"
        )
    }

    private fun openDetail(index: Int) {

        if (

            isLoading ||

            isNavigating ||

            !isActivityValid()

        ) return

        if (!BuildDemoData.selectBuild(index)) {

            return
        }

        isNavigating = true

        startActivity(

            Intent(

                this,

                BuildDetailActivity::class.java
            )
        )
    }

    private fun showError(message: String) {

        activeDialog?.dismiss()

        activeDialog = AlertDialog.Builder(this)

            .setTitle("Không thể tải cấu hình")

            .setMessage(message)

            .setPositiveButton(
                "Thử lại"
            ) { _, _ ->

                loadBuilds()
            }

            .setNegativeButton(
                "Quay lại"
            ) { _, _ ->

                finish()
            }

            .show()
    }

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }
}