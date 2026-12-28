package com.example.appbanhangdientu.chatbot

import android.content.Context

data class BubblePlacement(
    val x: Float,
    val y: Float,
    val snappedRight: Boolean,
    val yRatio: Float
)

object ChatbotBubblePrefs {

    private const val PREF_NAME = "techstore_chatbot_bubble"
    private const val KEY_SNAPPED_RIGHT = "snapped_right"
    private const val KEY_Y_RATIO = "y_ratio"

    fun isSnappedRight(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SNAPPED_RIGHT, true)
    }

    fun getYRatio(context: Context): Float {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_Y_RATIO, 0.5f).coerceIn(0f, 1f)
    }

    fun savePosition(context: Context, snappedRight: Boolean, yRatio: Float) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SNAPPED_RIGHT, snappedRight)
            .putFloat(KEY_Y_RATIO, yRatio.coerceIn(0f, 1f))
            .apply()
    }

    /**
     * Tính vị trí hút sát mép trái hoặc mép phải gần nhất và kẹp gọn trong vùng hiển thị an toàn.
     */
    fun computeSnappedPosition(
        rawX: Float,
        rawY: Float,
        parentWidth: Int,
        parentHeight: Int,
        bubbleWidth: Int,
        bubbleHeight: Int,
        edgeMarginPx: Float,
        topSafeInsetPx: Float,
        bottomSafeInsetPx: Float
    ): BubblePlacement {
        val centerX = rawX + bubbleWidth / 2f
        val snappedRight = centerX >= parentWidth / 2f
        val minY = topSafeInsetPx + edgeMarginPx
        val maxY = (parentHeight - bottomSafeInsetPx - bubbleHeight - edgeMarginPx).coerceAtLeast(minY)
        val clampedY = rawY.coerceIn(minY, maxY)
        val spanY = (maxY - minY).coerceAtLeast(1f)
        val yRatio = ((clampedY - minY) / spanY).coerceIn(0f, 1f)
        val targetX = if (snappedRight) {
            (parentWidth - bubbleWidth - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }
        return BubblePlacement(
            x = targetX,
            y = clampedY,
            snappedRight = snappedRight,
            yRatio = yRatio
        )
    }

    fun resolveSavedPosition(
        snappedRight: Boolean,
        yRatio: Float,
        parentWidth: Int,
        parentHeight: Int,
        bubbleWidth: Int,
        bubbleHeight: Int,
        edgeMarginPx: Float,
        topSafeInsetPx: Float,
        bottomSafeInsetPx: Float
    ): BubblePlacement {
        val minY = topSafeInsetPx + edgeMarginPx
        val maxY = (parentHeight - bottomSafeInsetPx - bubbleHeight - edgeMarginPx).coerceAtLeast(minY)
        val clampedRatio = yRatio.coerceIn(0f, 1f)
        val targetY = minY + (maxY - minY) * clampedRatio
        val targetX = if (snappedRight) {
            (parentWidth - bubbleWidth - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }
        return BubblePlacement(
            x = targetX,
            y = targetY,
            snappedRight = snappedRight,
            yRatio = clampedRatio
        )
    }
}

