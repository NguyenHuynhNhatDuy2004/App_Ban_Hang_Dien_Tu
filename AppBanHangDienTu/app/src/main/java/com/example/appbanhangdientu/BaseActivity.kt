package com.example.appbanhangdientu

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.appbanhangdientu.chatbot.ChatbotBottomSheet
import com.example.appbanhangdientu.chatbot.FloatingChatBubbleHelper
import com.example.appbanhangdientu.data.FirebaseManager

open class BaseActivity : AppCompatActivity() {

    private var chatBubbleHelper: FloatingChatBubbleHelper? = null
    private var chatBottomSheet: ChatbotBottomSheet? = null

    protected open fun shouldShowChatBubble(): Boolean = true

    protected open fun chatContextProductId(): Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        applySystemBarInsets()
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        applySystemBarInsets()
    }

    override fun setContentView(view: View?, params: ViewGroup.LayoutParams?) {
        super.setContentView(view, params)
        applySystemBarInsets()
    }

    private fun applySystemBarInsets() {
        val contentParent = findViewById<ViewGroup>(android.R.id.content) ?: return
        val rootView = contentParent.getChildAt(0) ?: return

        val initialLeft = rootView.paddingLeft
        val initialTop = rootView.paddingTop
        val initialRight = rootView.paddingRight
        val initialBottom = rootView.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            view.setPadding(
                initialLeft + insets.left,
                initialTop + insets.top,
                initialRight + insets.right,
                initialBottom + insets.bottom
            )
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(rootView)
    }

    override fun onResume() {
        super.onResume()
        updateChatBubbleVisibility()
    }

    override fun onDestroy() {
        chatBottomSheet?.dismiss()
        chatBottomSheet = null
        chatBubbleHelper?.detach()
        chatBubbleHelper = null
        super.onDestroy()
    }

    private fun updateChatBubbleVisibility() {
        if (!shouldShowChatBubble() || !FirebaseManager.isLoggedIn()) {
            chatBubbleHelper?.setVisible(false)
            return
        }

        val helper = chatBubbleHelper ?: FloatingChatBubbleHelper(
            activity = this,
            onBubbleClick = { openChatbotSheet() }
        ).also { chatBubbleHelper = it }

        helper.attach()
        helper.setVisible(chatBottomSheet?.isShowing() != true)
        helper.syncPosition(animate = false)
    }

    private fun openChatbotSheet() {
        if (isFinishing || isDestroyed || chatBottomSheet?.isShowing() == true) return
        chatBubbleHelper?.setVisible(false)
        val sheet = ChatbotBottomSheet(
            activity = this,
            currentProductId = chatContextProductId(),
            onDismissed = {
                chatBottomSheet = null
                if (!isFinishing && !isDestroyed && shouldShowChatBubble() && FirebaseManager.isLoggedIn()) {
                    chatBubbleHelper?.setVisible(true)
                    chatBubbleHelper?.syncPosition(animate = false)
                }
            }
        )
        chatBottomSheet = sheet
        sheet.show()
    }
}
