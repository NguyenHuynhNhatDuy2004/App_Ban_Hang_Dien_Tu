package com.example.appbanhangdientu.chatbot

import com.example.appbanhangdientu.model.ChatMessage

/**
 * Giữ lịch sử trò chuyện trong bộ nhớ theo từng tài khoản đang đăng nhập
 * để đóng/mở hộp thoại nổi trên nhiều màn hình mà không bị mất ngữ cảnh.
 */
object ChatSessionStore {

    private var ownerUid: String? = null
    private var nextId: Long = 1L
    private val messages = mutableListOf<ChatMessage>()
    var state: BotConversationState = BotConversationState()

    fun ensureOwner(uid: String?) {
        if (ownerUid != uid) {
            ownerUid = uid
            reset()
        }
    }

    fun getMessages(): List<ChatMessage> = messages.toList()

    fun isEmpty(): Boolean = messages.isEmpty()

    fun append(message: ChatMessage): ChatMessage {
        messages.add(message)
        return message
    }

    fun removeTypingIndicator() {
        messages.removeAll { it.isTyping }
    }

    fun nextMessageId(): Long = nextId++

    fun reset() {
        messages.clear()
        state = BotConversationState()
        nextId = 1L
    }
}

