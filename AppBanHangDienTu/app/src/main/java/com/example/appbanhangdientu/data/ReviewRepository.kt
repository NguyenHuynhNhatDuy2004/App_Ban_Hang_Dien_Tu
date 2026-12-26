package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.model.RatingStats
import com.example.appbanhangdientu.model.ReviewEligibility
import com.example.appbanhangdientu.model.ReviewSummary
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source

object ReviewRepository {

    const val COMPLETED_STATUS = "Hoàn thành"

    const val MAX_COMMENT_LENGTH = 500

    // ==========================================
    // HÀM THUẦN (UNIT TEST ĐƯỢC)
    // ==========================================

    fun validateReview(rating: Int, comment: String): String? {
        if (rating !in 1..5) return "Vui lòng chọn từ 1 đến 5 sao"
        if (comment.trim().length > MAX_COMMENT_LENGTH) {
            return "Bình luận tối đa $MAX_COMMENT_LENGTH ký tự"
        }
        return null
    }

    fun computeSummary(reviews: List<ProductReview>): ReviewSummary {
        val valid = reviews.filter { it.rating in 1..5 }
        if (valid.isEmpty()) return ReviewSummary()

        val starCounts = (1..5).associateWith { star ->
            valid.count { it.rating == star }
        }
        val average = Math.round(valid.sumOf { it.rating } * 10.0 / valid.size) / 10.0

        return ReviewSummary(
            average = average,
            count = valid.size,
            starCounts = starCounts
        )
    }

    /**
     * Tính lại thống kê số sao của sản phẩm khi một đánh giá được thêm / sửa / xoá.
     * oldRating = null nghĩa là trước đó chưa có đánh giá; newRating = null nghĩa là xoá.
     */
    fun applyRatingChange(
        current: RatingStats,
        oldRating: Int?,
        newRating: Int?
    ): RatingStats {
        var total = current.ratingTotal
        var count = current.reviewCount

        if (oldRating != null) {
            total -= oldRating
            count -= 1
        }
        if (newRating != null) {
            total += newRating
            count += 1
        }

        if (count <= 0L) return RatingStats(0L, 0L)
        return RatingStats(total.coerceAtLeast(0L), count)
    }

    /**
     * Đọc thống kê thật từ document sản phẩm. Sản phẩm cũ chưa có trường ratingTotal
     * (số sao nhập sẵn khi tạo dữ liệu mẫu) được coi như chưa có đánh giá nào.
     */
    fun readRatingStats(
        ratingTotal: Long?,
        reviewCount: Long?
    ): RatingStats {
        if (ratingTotal == null) return RatingStats(0L, 0L)
        return RatingStats(
            ratingTotal = ratingTotal.coerceAtLeast(0L),
            reviewCount = (reviewCount ?: 0L).coerceAtLeast(0L)
        )
    }

    fun sortNewestFirst(reviews: List<ProductReview>): List<ProductReview> {
        return reviews.sortedWith(
            compareByDescending<ProductReview> { maxOf(it.updatedAtMillis, it.createdAtMillis) }
                .thenBy { it.userId }
        )
    }

    fun friendlyErrorMessage(error: Exception, fallback: String): String {
        return error.message ?: fallback
    }

    // ==========================================
    // FIRESTORE
    // ==========================================

    private fun reviewsCollection(productId: Int) =
        FirebaseManager.products
            .document(productId.toString())
            .collection("reviews")

    private fun mapReview(productId: Int, document: DocumentSnapshot): ProductReview? {
        val rating = document.getLong("rating")?.toInt() ?: return null
        if (rating !in 1..5) return null

        return ProductReview(
            productId = productId,
            userId = document.getString("userId") ?: document.id,
            userName = document.getString("userName").orEmpty().ifBlank { "Khách hàng" },
            orderId = document.getString("orderId").orEmpty(),
            rating = rating,
            comment = document.getString("comment").orEmpty(),
            createdAtMillis = document.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
            updatedAtMillis = document.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        )
    }

    fun listenReviews(
        productId: Int,
        onSuccess: (List<ProductReview>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration? {
        if (productId <= 0) {
            onSuccess(emptyList())
            return null
        }

        return reviewsCollection(productId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val reviews = snapshot?.documents
                    ?.mapNotNull { mapReview(productId, it) }
                    ?: emptyList()

                onSuccess(sortNewestFirst(reviews))
            }
    }

    fun getMyReview(
        productId: Int,
        onSuccess: (ProductReview?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onSuccess(null)
            return
        }

        reviewsCollection(productId)
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                onSuccess(
                    if (document.exists()) mapReview(productId, document) else null
                )
            }
            .addOnFailureListener { onError(it) }
    }

    /**
     * Kiểm tra người dùng đã mua sản phẩm trong một đơn hàng "Hoàn thành" chưa.
     */
    fun checkEligibility(
        productId: Int,
        onResult: (ReviewEligibility) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onResult(ReviewEligibility(false, message = "Vui lòng đăng nhập để đánh giá"))
            return
        }

        FirebaseManager.orders
            .whereEqualTo("userId", uid)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                val completedOrder = snapshot.documents
                    .filter { it.getString("status") == COMPLETED_STATUS }
                    .sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }
                    .firstOrNull { order -> orderContainsProduct(order, productId) }

                if (completedOrder != null) {
                    onResult(ReviewEligibility(true, orderId = completedOrder.id))
                } else {
                    onResult(
                        ReviewEligibility(
                            false,
                            message = "Bạn cần mua sản phẩm này và nhận hàng thành công (đơn \"Hoàn thành\") để đánh giá"
                        )
                    )
                }
            }
            .addOnFailureListener { onError(it) }
    }

    private fun orderContainsProduct(order: DocumentSnapshot, productId: Int): Boolean {
        val items = order.get("items") as? List<*> ?: return false
        return items.any { raw ->
            val item = raw as? Map<*, *> ?: return@any false
            (item["productId"] as? Number)?.toInt() == productId
        }
    }

    fun submitReview(
        productId: Int,
        orderId: String,
        userName: String,
        rating: Int,
        comment: String,
        onSuccess: (isNew: Boolean) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onError(IllegalStateException("Vui lòng đăng nhập để đánh giá"))
            return
        }

        validateReview(rating, comment)?.let {
            onError(IllegalArgumentException(it))
            return
        }

        if (orderId.isBlank()) {
            onError(IllegalStateException("Không tìm thấy đơn hàng hợp lệ để đánh giá"))
            return
        }

        val productRef = FirebaseManager.products.document(productId.toString())
        val reviewRef = reviewsCollection(productId).document(uid)
        val cleanName = userName.trim().take(100).ifBlank { "Khách hàng" }
        val cleanComment = comment.trim()

        FirebaseManager.db.runTransaction { transaction ->
            val productDoc = transaction.get(productRef)
            if (!productDoc.exists()) {
                throw IllegalStateException("Sản phẩm không tồn tại")
            }

            val reviewDoc = transaction.get(reviewRef)
            val oldRating = if (reviewDoc.exists()) {
                reviewDoc.getLong("rating")?.toInt()?.takeIf { it in 1..5 }
            } else {
                null
            }

            val currentStats = readRatingStats(
                productDoc.getLong("ratingTotal"),
                productDoc.getLong("reviewCount")
            )
            val newStats = applyRatingChange(currentStats, oldRating, rating)

            val reviewData = hashMapOf<String, Any>(
                "userId" to uid,
                "userName" to cleanName,
                "productId" to productId,
                "orderId" to orderId,
                "rating" to rating,
                "comment" to cleanComment,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val createdAt = reviewDoc.getTimestamp("createdAt")
            reviewData["createdAt"] = if (reviewDoc.exists() && createdAt != null) {
                createdAt
            } else {
                FieldValue.serverTimestamp()
            }

            transaction.set(reviewRef, reviewData)
            transaction.update(
                productRef,
                mapOf(
                    "ratingTotal" to newStats.ratingTotal,
                    "reviewCount" to newStats.reviewCount,
                    "rating" to newStats.average
                )
            )

            !reviewDoc.exists()
        }.addOnSuccessListener { isNew ->
            onSuccess(isNew)
        }.addOnFailureListener { error ->
            onError(error)
        }
    }

    /**
     * Xoá đánh giá. reviewerUid = null nghĩa là xoá đánh giá của chính mình;
     * Admin truyền uid của người viết để xoá bình luận không phù hợp.
     */
    fun deleteReview(
        productId: Int,
        reviewerUid: String? = null,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = reviewerUid ?: FirebaseManager.currentUserId

        if (uid.isNullOrBlank()) {
            onError(IllegalStateException("Vui lòng đăng nhập"))
            return
        }

        val productRef = FirebaseManager.products.document(productId.toString())
        val reviewRef = reviewsCollection(productId).document(uid)

        FirebaseManager.db.runTransaction { transaction ->
            val productDoc = transaction.get(productRef)
            val reviewDoc = transaction.get(reviewRef)

            if (!reviewDoc.exists()) {
                throw IllegalStateException("Đánh giá không còn tồn tại")
            }

            val oldRating = reviewDoc.getLong("rating")?.toInt()?.takeIf { it in 1..5 }

            transaction.delete(reviewRef)

            if (productDoc.exists() && oldRating != null) {
                val currentStats = readRatingStats(
                    productDoc.getLong("ratingTotal"),
                    productDoc.getLong("reviewCount")
                )
                val newStats = applyRatingChange(currentStats, oldRating, null)
                transaction.update(
                    productRef,
                    mapOf(
                        "ratingTotal" to newStats.ratingTotal,
                        "reviewCount" to newStats.reviewCount,
                        "rating" to newStats.average
                    )
                )
            }

            Unit
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { error ->
            onError(error)
        }
    }

    fun loadCurrentUserName(onResult: (String) -> Unit) {
        val user = FirebaseManager.currentUser

        if (user == null) {
            onResult("Khách hàng")
            return
        }

        FirebaseManager.users
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                val name = document.getString("fullName").orEmpty().trim()
                onResult(
                    name.ifBlank { user.email?.substringBefore("@").orEmpty().ifBlank { "Khách hàng" } }
                )
            }
            .addOnFailureListener {
                onResult(user.email?.substringBefore("@").orEmpty().ifBlank { "Khách hàng" })
            }
    }
}
