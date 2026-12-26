package com.example.appbanhangdientu.model

data class ProductReview(
    val productId: Int = 0,
    val userId: String = "",
    val userName: String = "",
    val orderId: String = "",
    val rating: Int = 0,
    val comment: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class ReviewSummary(
    val average: Double = 0.0,
    val count: Int = 0,
    val starCounts: Map<Int, Int> = (1..5).associateWith { 0 }
) {
    fun percentOf(star: Int): Int {
        if (count <= 0) return 0
        return ((starCounts[star] ?: 0) * 100.0 / count).toInt()
    }
}

data class RatingStats(
    val ratingTotal: Long = 0L,
    val reviewCount: Long = 0L
) {
    val average: Double
        get() = if (reviewCount <= 0L) {
            0.0
        } else {
            Math.round(ratingTotal * 10.0 / reviewCount) / 10.0
        }
}

/**
 * Trạng thái người dùng hiện tại đối với việc đánh giá một sản phẩm.
 */
data class ReviewEligibility(
    val canReview: Boolean,
    val orderId: String? = null,
    val message: String = ""
)

