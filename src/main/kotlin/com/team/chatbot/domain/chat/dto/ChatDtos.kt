package com.team.chatbot.domain.chat.dto

import java.time.OffsetDateTime
import java.util.UUID

data class ChatCreateRequest(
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
)

data class ThreadResponse(
    val threadId: UUID,
    val createdAt: OffsetDateTime,
    val chats: List<ChatResponse>
)
