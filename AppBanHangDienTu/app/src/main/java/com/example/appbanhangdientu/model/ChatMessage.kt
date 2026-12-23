package com.example.appbanhangdientu.model

enum class ChatActionType {
    OPEN_BUILD_QUEST,
    OPEN_CART,
    OPEN_ORDERS,
    OPEN_FAVORITES,
    OPEN_PROFILE
}

data class ChatAction(
    val label: String,
    val type: ChatActionType
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val products: List<Product> = emptyList(),
    val actions: List<ChatAction> = emptyList(),
    val isTyping: Boolean = false
)

