package com.team.chatbot.domain.feedback.service

import com.team.chatbot.common.exception.ApiException
import com.team.chatbot.common.exception.ErrorCode
import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.port.ChatReader
import com.team.chatbot.domain.feedback.dto.FeedbackCreateRequest
import com.team.chatbot.domain.feedback.entity.Feedback
import com.team.chatbot.domain.feedback.entity.FeedbackStatus
import com.team.chatbot.domain.feedback.repository.FeedbackRepository
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class FeedbackService(
    private val feedbackRepository: FeedbackRepository,
    private val chatReader: ChatReader,
    private val userRepository: UserRepository
) {

    @Transactional
    fun createFeedback(auth: AuthContext, request: FeedbackCreateRequest): Feedback {
        val chat = chatReader.findChatById(request.chatId)

        if (!auth.isAdmin && chat.thread.user.id != auth.userId) {
            throw ApiException(ErrorCode.FEEDBACK_OWN_CHAT_ONLY)
        }

        if (feedbackRepository.existsByUserIdAndChatId(auth.userId, request.chatId)) {
            throw ApiException(ErrorCode.FEEDBACK_ALREADY_EXISTS)
        }

        val user = userRepository.findById(auth.userId)
            .orElseThrow { ApiException(ErrorCode.USER_NOT_FOUND) }

        return feedbackRepository.save(
            Feedback(
                user = user,
                chat = chat,
                isPositive = request.isPositive
            )
        )
    }

    fun getFeedbacks(
        auth: AuthContext,
        isPositive: Boolean?,
        pageable: Pageable
    ): Page<Feedback> {
        return when {
            auth.isAdmin && isPositive != null -> feedbackRepository.findByIsPositive(isPositive, pageable)
            auth.isAdmin -> feedbackRepository.findAll(pageable)
            isPositive != null -> feedbackRepository.findByUserIdAndIsPositive(auth.userId, isPositive, pageable)
            else -> feedbackRepository.findByUserId(auth.userId, pageable)
        }
    }

    @Transactional
    fun updateStatus(auth: AuthContext, feedbackId: UUID, status: String): Feedback {
        if (!auth.isAdmin) {
            throw ApiException(ErrorCode.FEEDBACK_UPDATE_ADMIN_ONLY)
        }

        val feedbackStatus = try {
            FeedbackStatus.valueOf(status)
        } catch (e: IllegalArgumentException) {
            throw ApiException(ErrorCode.INVALID_FEEDBACK_STATUS)
        }

        val feedback = feedbackRepository.findById(feedbackId)
            .orElseThrow { ApiException(ErrorCode.FEEDBACK_NOT_FOUND) }

        feedback.status = feedbackStatus
        return feedbackRepository.save(feedback)
    }
}
