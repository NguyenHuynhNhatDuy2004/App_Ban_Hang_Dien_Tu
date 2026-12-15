package com.example.appbanhangdientu

import com.example.appbanhangdientu.data.ReviewRepository
import com.example.appbanhangdientu.model.ProductReview
import com.example.appbanhangdientu.model.RatingStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewRepositoryTest {

    private fun review(uid: String, rating: Int, updated: Long = 0L) = ProductReview(
        productId = 1,
        userId = uid,
        userName = "User $uid",
        rating = rating,
        createdAtMillis = updated,
        updatedAtMillis = updated
    )

    @Test
    fun readRatingStats_ignoresSeededFakeNumbersWithoutRatingTotal() {
        val stats = ReviewRepository.readRatingStats(ratingTotal = null, reviewCount = 250L)

        assertEquals(RatingStats(0L, 0L), stats)
        assertEquals(0.0, stats.average, 0.0)
    }

    @Test
    fun applyRatingChange_createUpdateDelete() {
        val empty = RatingStats(0L, 0L)

        val afterFirst = ReviewRepository.applyRatingChange(empty, oldRating = null, newRating = 4)
        assertEquals(RatingStats(4L, 1L), afterFirst)
        assertEquals(4.0, afterFirst.average, 0.0)

        val afterSecond = ReviewRepository.applyRatingChange(afterFirst, oldRating = null, newRating = 5)
        assertEquals(RatingStats(9L, 2L), afterSecond)
        assertEquals(4.5, afterSecond.average, 0.0)

        val afterEdit = ReviewRepository.applyRatingChange(afterSecond, oldRating = 5, newRating = 2)
        assertEquals(RatingStats(6L, 2L), afterEdit)
        assertEquals(3.0, afterEdit.average, 0.0)

        val afterDelete = ReviewRepository.applyRatingChange(afterEdit, oldRating = 4, newRating = null)
        assertEquals(RatingStats(2L, 1L), afterDelete)

        val afterLastDelete = ReviewRepository.applyRatingChange(afterDelete, oldRating = 2, newRating = null)
        assertEquals(RatingStats(0L, 0L), afterLastDelete)
        assertEquals(0.0, afterLastDelete.average, 0.0)
    }

    @Test
    fun ratingStatsAverage_roundsToOneDecimal() {
        assertEquals(4.3, RatingStats(13L, 3L).average, 0.0)
        assertEquals(3.7, RatingStats(11L, 3L).average, 0.0)
    }

    @Test
    fun computeSummary_countsStarsAndAverage() {
        val summary = ReviewRepository.computeSummary(
            listOf(review("a", 5), review("b", 4), review("c", 4), review("d", 1), review("e", 9))
        )

        assertEquals(4, summary.count)
        assertEquals(3.5, summary.average, 0.0)
        assertEquals(1, summary.starCounts[5])
        assertEquals(2, summary.starCounts[4])
        assertEquals(0, summary.starCounts[3])
        assertEquals(1, summary.starCounts[1])
        assertEquals(50, summary.percentOf(4))
    }

    @Test
    fun computeSummary_emptyListHasNoRating() {
        val summary = ReviewRepository.computeSummary(emptyList())

        assertEquals(0, summary.count)
        assertEquals(0.0, summary.average, 0.0)
        assertEquals(0, summary.percentOf(5))
    }

    @Test
    fun validateReview_checksStarsAndCommentLength() {
        assertNull(ReviewRepository.validateReview(5, "Rất tốt"))
        assertNull(ReviewRepository.validateReview(1, ""))
        assertNotNull(ReviewRepository.validateReview(0, "Thiếu sao"))
        assertNotNull(ReviewRepository.validateReview(6, ""))
        assertNotNull(ReviewRepository.validateReview(3, "a".repeat(501)))
        assertNull(ReviewRepository.validateReview(3, "a".repeat(500)))
    }

    @Test
    fun sortNewestFirst_ordersByLatestUpdate() {
        val sorted = ReviewRepository.sortNewestFirst(
            listOf(review("old", 3, 100L), review("new", 5, 300L), review("mid", 4, 200L))
        )

        assertEquals(listOf("new", "mid", "old"), sorted.map { it.userId })
    }
}

