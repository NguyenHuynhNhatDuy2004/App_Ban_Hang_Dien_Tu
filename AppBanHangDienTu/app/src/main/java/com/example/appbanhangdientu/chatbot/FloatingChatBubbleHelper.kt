package com.example.appbanhangdientu.chatbot

import android.annotation.SuppressLint
import android.app.Activity
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.appbanhangdientu.R
import kotlin.math.abs

/**
 * Gắn bong bóng chat nổi có thể kéo thả tự do và tự hút sát mép trái/phải gần nhất
 * lên vùng nội dung của Activity.
 */
class FloatingChatBubbleHelper(
    private val activity: Activity,
    private val onBubbleClick: () -> Unit
) {

    private var bubbleView: View? = null
    private var parentContainer: ViewGroup? = null
    private val touchSlop = ViewConfiguration.get(activity).scaledTouchSlop
    private val edgeMarginPx = 10f * activity.resources.displayMetrics.density

    private var downRawX = 0f
    private var downRawY = 0f
    private var startViewX = 0f
    private var startViewY = 0f
    private var isDragging = false

    private val layoutListener = View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
        if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
            syncPosition(animate = false)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attach() {
        val contentParent = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (bubbleView != null && bubbleView?.parent === contentParent) {
            bubbleView?.bringToFront()
            syncPosition(animate = false)
            return
        }

        detach()

        val sizePx = (58f * activity.resources.displayMetrics.density).toInt()
        val view = LayoutInflater.from(activity)
            .inflate(R.layout.view_chat_bubble, contentParent, false)

        val params = FrameLayout.LayoutParams(sizePx, sizePx).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        contentParent.addView(view, params)
        contentParent.addOnLayoutChangeListener(layoutListener)

        bubbleView = view
        parentContainer = contentParent

        view.setOnTouchListener { v, event ->
            handleTouch(v, event)
        }

        view.post {
            syncPosition(animate = false)
        }
    }

    fun syncPosition(animate: Boolean = false) {
        val view = bubbleView ?: return
        val parent = parentContainer ?: return
        if (parent.width == 0 || parent.height == 0 || view.width == 0 || view.height == 0) return

        val (topInset, bottomInset) = readSafeInsets(parent)
        val placement = ChatbotBubblePrefs.resolveSavedPosition(
            snappedRight = ChatbotBubblePrefs.isSnappedRight(activity),
            yRatio = ChatbotBubblePrefs.getYRatio(activity),
            parentWidth = parent.width,
            parentHeight = parent.height,
            bubbleWidth = view.width,
            bubbleHeight = view.height,
            edgeMarginPx = edgeMarginPx,
            topSafeInsetPx = topInset,
            bottomSafeInsetPx = bottomInset
        )

        if (animate) {
            view.animate()
                .x(placement.x)
                .y(placement.y)
                .setDuration(200L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            view.animate().cancel()
            view.x = placement.x
            view.y = placement.y
        }
    }

    fun setVisible(visible: Boolean) {
        bubbleView?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun detach() {
        parentContainer?.removeOnLayoutChangeListener(layoutListener)
        bubbleView?.let { view ->
            view.animate().cancel()
            (view.parent as? ViewGroup)?.removeView(view)
        }
        bubbleView = null
        parentContainer = null
    }

    private fun handleTouch(view: View, event: MotionEvent): Boolean {
        val parent = parentContainer ?: return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                view.animate().cancel()
                downRawX = event.rawX
                downRawY = event.rawY
                startViewX = view.x
                startViewY = view.y
                isDragging = false
                view.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90L).start()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY

                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                }

                if (isDragging) {
                    val (topInset, bottomInset) = readSafeInsets(parent)
                    val maxX = (parent.width - view.width).toFloat().coerceAtLeast(0f)
                    val minY = topInset + edgeMarginPx
                    val maxY = (parent.height - bottomInset - view.height - edgeMarginPx)
                        .coerceAtLeast(minY)

                    view.x = (startViewX + dx).coerceIn(0f, maxX)
                    view.y = (startViewY + dy).coerceIn(minY, maxY)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                view.animate().scaleX(1f).scaleY(1f).setDuration(100L).start()

                if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                    view.performClick()
                    onBubbleClick()
                } else {
                    snapToNearestEdge(view, parent)
                }
                isDragging = false
                return true
            }
        }
        return false
    }

    private fun snapToNearestEdge(view: View, parent: ViewGroup) {
        val (topInset, bottomInset) = readSafeInsets(parent)
        val placement = ChatbotBubblePrefs.computeSnappedPosition(
            rawX = view.x,
            rawY = view.y,
            parentWidth = parent.width,
            parentHeight = parent.height,
            bubbleWidth = view.width,
            bubbleHeight = view.height,
            edgeMarginPx = edgeMarginPx,
            topSafeInsetPx = topInset,
            bottomSafeInsetPx = bottomInset
        )

        ChatbotBubblePrefs.savePosition(activity, placement.snappedRight, placement.yRatio)

        view.animate()
            .x(placement.x)
            .y(placement.y)
            .setDuration(220L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun readSafeInsets(parent: ViewGroup): Pair<Float, Float> {
        val insets = ViewCompat.getRootWindowInsets(parent)
            ?.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
        val top = (insets?.top ?: 0).toFloat()
        val bottom = (insets?.bottom ?: 0).toFloat()
        return top to bottom
    }
}

