package com.example.appbanhangdientu.service

import com.google.ai.client.generativeai.GenerativeModel
import com.google.gson.annotations.SerializedName

// Data class đại diện cho kết quả JSON trả về từ Gemini AI
data class AiRecommendationResponse(
    @SerializedName("selected_product_ids")
    val selectedProductIds: List<String> = emptyList(),

    @SerializedName("total_price")
    val totalPrice: Long = 0L,

    @SerializedName("reason")
    val reason: String = ""
)

class AiAdvisorService {

    companion object {
        private const val API_KEY = "AQ.Ab8RN6K9HY-jR4I9CTGQaa4zvRcO_NeiMoEiKteF9l2IYi-B1g"
        private const val MODEL_NAME = "gemini-1.5-flash"
    }

    private val generativeModel = GenerativeModel(
        modelName = MODEL_NAME,
        apiKey = API_KEY.trim()
    )

    /**
     * Tạo prompt chi tiết yêu cầu Gemini đóng vai chuyên gia tư vấn thiết bị điện tử.
     */
    fun createPrompt(budget: Long, preferences: String, productsJson: String): String {
        return """
            Bạn là một chuyên gia tư vấn mua sắm thiết bị điện tử chuyên nghiệp.
            
            Dưới đây là danh sách sản phẩm hiện có trong cửa hàng (dạng JSON):
            $productsJson

            YÊU CẦU CỦA KHÁCH HÀNG:
            - Ngân sách tối đa: $budget VNĐ
            - Nhu cầu & Sở thích: $preferences

            QUY TẮC BẮT BUỘC:
            1. Chỉ được chọn các sản phẩm có trong danh sách được cung cấp ở trên.
            2. Tổng giá trị các sản phẩm được chọn (total_price) KHÔNG ĐƯỢC VƯỢT QUÁ ngân sách tối đa ($budget VNĐ).
            3. Chọn combo các sản phẩm phù hợp nhất với nhu cầu & sở thích của khách hàng.
            4. Trả về duy nhất 1 chuỗi JSON theo đúng định dạng sau, KHÔNG kèm thêm văn bản dẫn dắt hay Markdown khác:
            {
              "selected_product_ids": ["id1", "id2"],
              "total_price": 0,
              "reason": "Lời giải thích ngắn gọn lý do tại sao lại chọn combo sản phẩm này."
            }
        """.trimIndent()
    }

    /**
     * Gọi Gemini API để nhận tư vấn cấu hình dạng chuỗi JSON.
     */
    suspend fun getAdvice(budget: Long, preferences: String, productsJson: String): String {
        val prompt = createPrompt(budget, preferences, productsJson)
        val rawText = try {
            val response = generativeModel.generateContent(prompt)
            response.text ?: ""
        } catch (e: Exception) {
            val fallbackModel = GenerativeModel(
                modelName = "gemini-2.0-flash",
                apiKey = API_KEY.trim()
            )
            val fallbackResponse = fallbackModel.generateContent(prompt)
            fallbackResponse.text ?: ""
        }
        return cleanJsonResponse(rawText)
    }

    private fun cleanJsonResponse(rawText: String): String {
        var text = rawText.trim()
        if (text.startsWith("```json")) {
            text = text.substringAfter("```json")
        } else if (text.startsWith("```")) {
            text = text.substringAfter("```")
        }
        if (text.endsWith("```")) {
            text = text.substringBeforeLast("```")
        }
        return text.trim()
    }
}
