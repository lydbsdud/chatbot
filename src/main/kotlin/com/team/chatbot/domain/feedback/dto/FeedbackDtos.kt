package com.team.chatbot.domain.feedback.dto

import com.team.chatbot.domain.feedback.entity.Feedback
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
) {
    companion object {
        fun from(feedback: Feedback) = FeedbackResponse(
            id = feedback.id!!,
            userId = feedback.user.id!!,
            chatId = feedback.chat.id!!,
            isPositive = feedback.isPositive,
            status = feedback.status.name,
            createdAt = feedback.createdAt
        )
    }
}
