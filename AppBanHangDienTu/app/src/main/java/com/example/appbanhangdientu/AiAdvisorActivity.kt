package com.example.appbanhangdientu

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.SuggestedProductAdapter
import com.example.appbanhangdientu.data.MockProductData
import com.example.appbanhangdientu.databinding.ActivityAiAdvisorBinding
import com.example.appbanhangdientu.service.AiAdvisorService
import com.example.appbanhangdientu.service.AiRecommendationResponse
import com.google.android.material.chip.Chip
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat

class AiAdvisorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiAdvisorBinding
    private val adapter = SuggestedProductAdapter()
    private val aiAdvisorService = AiAdvisorService()
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiAdvisorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
    }

    private fun setupRecyclerView() {
        binding.rvSuggestedProducts.apply {
            layoutManager = LinearLayoutManager(this@AiAdvisorActivity)
            adapter = this@AiAdvisorActivity.adapter
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnConsult.setOnClickListener {
            handleConsultRequest()
        }
    }

    private fun handleConsultRequest() {
        val budgetStr = binding.edtBudget.text.toString().trim()
        if (budgetStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập ngân sách của bạn!", Toast.LENGTH_SHORT).show()
            return
        }

        val budget = budgetStr.toLongOrNull() ?: 0L
        val minPrice = MockProductData.products.minOfOrNull { it.price } ?: 500000L

        if (budget < minPrice) {
            val formatter = DecimalFormat("#,###")
            Toast.makeText(
                this,
                "Ngân sách quá ít! Tối thiểu ${formatter.format(minPrice)} VNĐ để tư vấn sản phẩm.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // 1. Lấy danh sách các Chip nhu cầu được chọn
        val selectedTags = mutableListOf<String>()
        for (i in 0 until binding.chipGroupTags.childCount) {
            val chip = binding.chipGroupTags.getChildAt(i) as? Chip
            if (chip != null && chip.isChecked) {
                selectedTags.add(chip.text.toString())
            }
        }

        // 2. Lấy nội dung sở thích tự do nhập
        val customPref = binding.edtCustomPreferences.text.toString().trim()

        // 3. Gộp thành chuỗi sở thích hoàn chỉnh
        val preferencesList = mutableListOf<String>()
        if (selectedTags.isNotEmpty()) {
            preferencesList.add("Nhu cầu: " + selectedTags.joinToString(", "))
        }
        if (customPref.isNotEmpty()) {
            preferencesList.add("Yêu cầu thêm: $customPref")
        }
        val preferencesStr = if (preferencesList.isNotEmpty()) {
            preferencesList.joinToString(" | ")
        } else {
            "Phù hợp nhất với ngân sách"
        }

        // 4. Chuyển dữ liệu MockProductData thành chuỗi JSON
        val productsJson = gson.toJson(MockProductData.products)

        // 5. Hiển thị ProgressBar & ẩn màn kết quả cũ
        binding.progressBarAi.visibility = View.VISIBLE
        binding.btnConsult.isEnabled = false
        binding.layoutResultContainer.visibility = View.GONE

        // 6. Gọi Gemini API bất đồng bộ bằng Coroutines
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val responseJson = aiAdvisorService.getAdvice(budget, preferencesStr, productsJson)

                // Parse kết quả JSON từ Gemini
                val aiResponse = try {
                    val cleanJson = if (responseJson.contains("{") && responseJson.contains("}")) {
                        val start = responseJson.indexOf("{")
                        val end = responseJson.lastIndexOf("}")
                        responseJson.substring(start, end + 1)
                    } else {
                        responseJson
                    }
                    gson.fromJson(cleanJson, AiRecommendationResponse::class.java)
                } catch (e: Exception) {
                    null
                }

                withContext(Dispatchers.Main) {
                    binding.progressBarAi.visibility = View.GONE
                    binding.btnConsult.isEnabled = true

                    if (aiResponse != null && aiResponse.selectedProductIds.isNotEmpty()) {
                        // Lọc ra các sản phẩm trong MockProductData trùng khớp với ID từ AI
                        val recommendedProducts = MockProductData.products.filter {
                            aiResponse.selectedProductIds.contains(it.id)
                        }

                        if (recommendedProducts.isNotEmpty()) {
                            // Cập nhật giao diện
                            adapter.updateData(recommendedProducts)
                            binding.tvAiReason.text = aiResponse.reason

                            val totalPrice = if (aiResponse.totalPrice > 0) {
                                aiResponse.totalPrice
                            } else {
                                recommendedProducts.sumOf { it.price }
                            }

                            val formatter = DecimalFormat("#,###")
                            binding.tvTotalPrice.text = "${formatter.format(totalPrice)} VNĐ"
                            binding.layoutResultContainer.visibility = View.VISIBLE
                        } else {
                            Toast.makeText(
                                this@AiAdvisorActivity,
                                "AI trả về danh sách ID không tìm thấy trong kho!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this@AiAdvisorActivity,
                            "AI chưa thể đưa ra cấu hình phù hợp. Vui lòng tăng ngân sách hoặc điều chỉnh sở thích!",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBarAi.visibility = View.GONE
                    binding.btnConsult.isEnabled = true
                    val errorText = e.localizedMessage ?: ""
                    if (errorText.contains("API key", ignoreCase = true) || errorText.contains("Unexpected Response", ignoreCase = true)) {
                        Toast.makeText(
                            this@AiAdvisorActivity,
                            "Lỗi API Key không hợp lệ! Vui lòng lấy khóa API chuẩn từ https://aistudio.google.com/ và dán vào AiAdvisorService.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            this@AiAdvisorActivity,
                            "Lỗi kết nối AI: $errorText",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }
}
