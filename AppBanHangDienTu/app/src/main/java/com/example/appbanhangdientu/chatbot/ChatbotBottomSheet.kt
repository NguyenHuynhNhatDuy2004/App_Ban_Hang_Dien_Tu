package com.example.appbanhangdientu.chatbot

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.CartActivity
import com.example.appbanhangdientu.DetailActivity
import com.example.appbanhangdientu.FavoritesActivity
import com.example.appbanhangdientu.OrderHistoryActivity
import com.example.appbanhangdientu.ProfileActivity
import com.example.appbanhangdientu.adapter.ChatAdapter
import com.example.appbanhangdientu.buildquest.BuildQuestActivity
import com.example.appbanhangdientu.data.CartRepository
import com.example.appbanhangdientu.data.CustomerOrderRepository
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ProductRepository
import com.example.appbanhangdientu.databinding.DialogChatbotBinding
import com.example.appbanhangdientu.model.CartItem
import com.example.appbanhangdientu.model.ChatAction
import com.example.appbanhangdientu.model.ChatActionType
import com.example.appbanhangdientu.model.ChatMessage
import com.example.appbanhangdientu.model.CustomerOrder
import com.example.appbanhangdientu.model.Product
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.firestore.ListenerRegistration

/**
 * Hộp thoại nổi Chatbot chiếm ~75% màn hình, đè lên trang hiện tại
 * và kết nối trực tiếp dữ liệu thật từ Firestore / Repository của cửa hàng.
 */
class ChatbotBottomSheet(
    private val activity: Activity,
    private val currentProductId: Int? = null,
    private val onDismissed: () -> Unit = {}
) {

    private var dialog: BottomSheetDialog? = null
    private var binding: DialogChatbotBinding? = null
    private lateinit var chatAdapter: ChatAdapter

    private val handler = Handler(Looper.getMainLooper())
    private var pendingReplyRunnable: Runnable? = null

    private var productListener: ListenerRegistration? = null
    private var orderListener: ListenerRegistration? = null
    private var favoriteListener: ListenerRegistration? = null

    private var products: List<Product> = emptyList()
    private var orders: List<CustomerOrder> = emptyList()
    private var cartItems: List<CartItem> = emptyList()
    private var favoriteIds: Set<Int> = emptySet()

    private val busyCartProductIds = mutableSetOf<Int>()

    fun isShowing(): Boolean = dialog?.isShowing == true

    fun show() {
        if (activity.isFinishing || activity.isDestroyed || isShowing()) return

        ChatSessionStore.ensureOwner(FirebaseManager.currentUserId)

        val sheetDialog = BottomSheetDialog(activity)
        val sheetBinding = DialogChatbotBinding.inflate(activity.layoutInflater)
        sheetDialog.setContentView(sheetBinding.root)
        sheetDialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        dialog = sheetDialog
        binding = sheetBinding

        setupSheetDimensions(sheetDialog, sheetBinding)
        setupRecyclerView(sheetBinding)
        setupControls(sheetBinding, sheetDialog)
        renderQuickPrompts(sheetBinding)

        sheetDialog.setOnDismissListener {
            cleanup()
            onDismissed()
        }

        if (ChatSessionStore.isEmpty()) {
            val welcome = TechStoreBotEngine.buildWelcomeMessage(currentSnapshot())
            ChatSessionStore.append(
                ChatMessage(
                    id = ChatSessionStore.nextMessageId(),
                    isUser = false,
                    text = welcome.text
                )
            )
        }
        renderMessages(scrollToBottom = true)

        sheetDialog.show()
        subscribeLiveStoreData()
    }

    fun dismiss() {
        dialog?.dismiss()
    }

    private fun setupSheetDimensions(
        sheetDialog: BottomSheetDialog,
        sheetBinding: DialogChatbotBinding
    ) {
        val targetHeight = (activity.resources.displayMetrics.heightPixels * 0.75f).toInt()
        sheetBinding.root.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            targetHeight
        )

        sheetDialog.setOnShowListener {
            val bottomSheet = sheetDialog.findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return@setOnShowListener

            bottomSheet.setBackgroundColor(Color.TRANSPARENT)
            bottomSheet.layoutParams = bottomSheet.layoutParams.apply {
                height = targetHeight
            }

            BottomSheetBehavior.from(bottomSheet).apply {
                peekHeight = targetHeight
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
                isDraggable = true
            }
        }
    }

    private fun setupRecyclerView(sheetBinding: DialogChatbotBinding) {
        chatAdapter = ChatAdapter(
            onProductDetailClick = { product -> openProductDetail(product) },
            onAddToCartClick = { product -> addProductToCart(product) },
            onActionClick = { action -> handleChatAction(action) }
        )

        val layoutManager = LinearLayoutManager(activity).apply {
            stackFromEnd = true
        }
        sheetBinding.chatRecyclerView.layoutManager = layoutManager
        sheetBinding.chatRecyclerView.adapter = chatAdapter
    }

    private fun setupControls(
        sheetBinding: DialogChatbotBinding,
        sheetDialog: BottomSheetDialog
    ) {
        sheetBinding.closeChatBtn.setOnClickListener {
            sheetDialog.dismiss()
        }

        sheetBinding.resetChatBtn.setOnClickListener {
            cancelPendingReply()
            ChatSessionStore.reset()
            val welcome = TechStoreBotEngine.buildWelcomeMessage(currentSnapshot())
            ChatSessionStore.append(
                ChatMessage(
                    id = ChatSessionStore.nextMessageId(),
                    isUser = false,
                    text = welcome.text
                )
            )
            renderMessages(scrollToBottom = true)
        }

        sheetBinding.sendBtn.setOnClickListener {
            sendCurrentInput()
        }

        sheetBinding.messageEdt.setOnEditorActionListener { _, actionId, event ->
            val isEnter = event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (actionId == EditorInfo.IME_ACTION_SEND || isEnter) {
                sendCurrentInput()
                true
            } else {
                false
            }
        }
    }

    private fun renderQuickPrompts(sheetBinding: DialogChatbotBinding) {
        sheetBinding.quickPromptsContainer.removeAllViews()
        val currentProduct = currentProductId?.let { id -> products.firstOrNull { it.id == id } }

        val prompts = buildList {
            if (currentProduct != null) {
                add("Tư vấn về máy này" to "Thông số và đánh giá máy này")
                add("Máy rẻ hơn máy này" to "Tìm máy rẻ hơn máy này")
            }
            add("Laptop dưới 35 triệu" to "Laptop dưới 35 triệu")
            add("Đánh giá cao nhất" to "Sản phẩm đánh giá cao nhất")
            add("Máy chơi game" to "Gợi ý máy chơi game")
            add("Đơn hàng của tôi" to "Kiểm tra đơn hàng của tôi")
            add("Sản phẩm yêu thích" to "Xem danh sách yêu thích")
            add("Build PC" to "Tư vấn Build PC")
        }

        val density = activity.resources.displayMetrics.density
        for ((label, prompt) in prompts) {
            val chip = TextView(activity).apply {
                text = label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#625DE8"))
                setPadding(
                    (12 * density).toInt(),
                    (7 * density).toInt(),
                    (12 * density).toInt(),
                    (7 * density).toInt()
                )
                background = GradientDrawable().apply {
                    cornerRadius = 16f * density
                    setColor(Color.parseColor("#EDEBFC"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                setOnClickListener { sendMessage(prompt) }
            }
            sheetBinding.quickPromptsContainer.addView(chip)
        }
    }

    private fun subscribeLiveStoreData() {
        productListener = ProductRepository.listenProducts(
            context = activity,
            onSuccess = { list ->
                products = list
                binding?.let { b ->
                    b.botSubtitleTxt.text = "${list.size} sản phẩm • Dữ liệu cửa hàng trực tuyến"
                    renderQuickPrompts(b)
                }
            },
            onError = {}
        )

        if (FirebaseManager.isLoggedIn()) {
            orderListener = CustomerOrderRepository.listenOrders(
                onSuccess = { list -> orders = list },
                onError = {}
            )
            favoriteListener = FavoriteRepository.listenFavoriteIds(
                context = activity,
                onSuccess = { ids -> favoriteIds = ids },
                onError = {}
            )
            refreshCartSnapshot()
        }
    }

    private fun refreshCartSnapshot() {
        if (!FirebaseManager.isLoggedIn()) return
        CartRepository.loadCart(
            context = activity,
            onSuccess = { items -> cartItems = items },
            onError = {}
        )
    }

    private fun currentSnapshot(): BotStoreSnapshot = BotStoreSnapshot(
        products = products,
        orders = orders,
        cartItems = cartItems,
        favoriteIds = favoriteIds,
        currentProductId = currentProductId
    )

    private fun sendCurrentInput() {
        val input = binding?.messageEdt?.text?.toString()?.trim().orEmpty()
        if (input.isBlank()) return
        binding?.messageEdt?.setText("")
        sendMessage(input)
    }

    private fun sendMessage(text: String) {
        cancelPendingReply()
        ChatSessionStore.removeTypingIndicator()

        ChatSessionStore.append(
            ChatMessage(
                id = ChatSessionStore.nextMessageId(),
                isUser = true,
                text = text
            )
        )
        ChatSessionStore.append(
            ChatMessage(
                id = ChatSessionStore.nextMessageId(),
                isUser = false,
                text = "",
                isTyping = true
            )
        )
        renderMessages(scrollToBottom = true)

        val runnable = Runnable {
            pendingReplyRunnable = null
            if (!isShowing() || activity.isFinishing || activity.isDestroyed) return@Runnable

            val reply = TechStoreBotEngine.reply(
                userMessage = text,
                snapshot = currentSnapshot(),
                state = ChatSessionStore.state
            )
            ChatSessionStore.state = reply.nextState
            ChatSessionStore.removeTypingIndicator()
            ChatSessionStore.append(
                ChatMessage(
                    id = ChatSessionStore.nextMessageId(),
                    isUser = false,
                    text = reply.text,
                    products = reply.products,
                    actions = reply.actions
                )
            )
            renderMessages(scrollToBottom = true)
        }

        pendingReplyRunnable = runnable
        handler.postDelayed(runnable, 320L)
    }

    private fun renderMessages(scrollToBottom: Boolean) {
        val currentMessages = ChatSessionStore.getMessages()
        chatAdapter.submitMessages(currentMessages)
        if (scrollToBottom && currentMessages.isNotEmpty()) {
            binding?.chatRecyclerView?.scrollToPosition(currentMessages.lastIndex)
        }
    }

    private fun openProductDetail(product: Product) {
        if (currentProductId == product.id && activity is DetailActivity) {
            dismiss()
            return
        }
        dismiss()
        val intent = Intent(activity, DetailActivity::class.java).apply {
            putExtra("PRODUCT_ID", product.id)
        }
        activity.startActivity(intent)
    }

    private fun addProductToCart(product: Product) {
        if (product.id in busyCartProductIds) return
        busyCartProductIds.add(product.id)

        CartRepository.addProduct(
            productId = product.id,
            onSuccess = {
                busyCartProductIds.remove(product.id)
                refreshCartSnapshot()
                if (!activity.isFinishing && !activity.isDestroyed) {
                    Toast.makeText(
                        activity,
                        "Đã thêm ${product.title} vào giỏ hàng",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onError = { error ->
                busyCartProductIds.remove(product.id)
                if (!activity.isFinishing && !activity.isDestroyed) {
                    Toast.makeText(
                        activity,
                        error.message ?: "Không thể thêm vào giỏ hàng",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun handleChatAction(action: ChatAction) {
        val target = when (action.type) {
            ChatActionType.OPEN_BUILD_QUEST -> BuildQuestActivity::class.java
            ChatActionType.OPEN_CART -> CartActivity::class.java
            ChatActionType.OPEN_ORDERS -> OrderHistoryActivity::class.java
            ChatActionType.OPEN_FAVORITES -> FavoritesActivity::class.java
            ChatActionType.OPEN_PROFILE -> ProfileActivity::class.java
        }
        dismiss()
        if (activity::class.java != target) {
            activity.startActivity(Intent(activity, target))
        }
    }

    private fun cancelPendingReply() {
        pendingReplyRunnable?.let { handler.removeCallbacks(it) }
        pendingReplyRunnable = null
    }

    private fun cleanup() {
        cancelPendingReply()
        ChatSessionStore.removeTypingIndicator()
        productListener?.remove()
        orderListener?.remove()
        favoriteListener?.remove()
        productListener = null
        orderListener = null
        favoriteListener = null
        binding = null
        dialog = null
    }
}

