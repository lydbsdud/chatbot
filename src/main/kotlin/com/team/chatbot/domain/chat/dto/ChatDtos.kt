package com.team.chatbot.domain.chat.dto

import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import jakarta.validation.constraints.NotBlank
import java.time.OffsetDateTime
import java.util.UUID

data class ChatCreateRequest(
    @field:NotBlank(message = "질문은 비어있을 수 없습니다.")
    val question: String,
    val isStreaming: Boolean = false,
    val model: String? = null
)

data class ChatResponse(
    val id: UUID,
    val threadId: UUID,
    val question: String,
    val answer: String,
    val model: String?,
    val createdAt: OffsetDateTime
) {
    companion object {
        fun from(chat: Chat) = ChatResponse(
            id = chat.id!!,
            threadId = chat.thread.id!!,
            question = chat.question,
            answer = chat.answer,
            model = chat.model,
            createdAt = chat.createdAt
        )
    }
}

data class ThreadResponse(
    val threadId: UUID,
    val createdAt: OffsetDateTime,
    val chats: List<ChatResponse>
) {
    companion object {
        fun from(thread: Thread, chats: List<Chat>) = ThreadResponse(
            threadId = thread.id!!,
            createdAt = thread.createdAt,
            chats = chats.map { ChatResponse.from(it) }
        )
    }
}
