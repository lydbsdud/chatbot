package com.team.chatbot.domain.feedback.dto

import java.time.OffsetDateTime
import java.util.UUID

data class FeedbackCreateRequest(
    val chatId: UUID,
    val isPositive: Boolean
)

data class FeedbackStatusUpdateRequest(
    val status: String
)

data class FeedbackResponse(
    val id: UUID,
    val userId: UUID,
    val chatId: UUID,
    val isPositive: Boolean,
    val status: String,
    val createdAt: OffsetDateTime
)
