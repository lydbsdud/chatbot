package com.team.chatbot.domain.feedback.service

import com.team.chatbot.common.exception.*
import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.feedback.dto.FeedbackCreateRequest
import com.team.chatbot.domain.feedback.dto.FeedbackResponse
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
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository
) {

    @Transactional
    fun createFeedback(auth: AuthContext, request: FeedbackCreateRequest): FeedbackResponse {
        val chat = chatRepository.findById(request.chatId)
            .orElseThrow { NotFoundException("대화를 찾을 수 없습니다.") }

        if (!auth.isAdmin && chat.thread.user.id != auth.userId) {
            throw ForbiddenException("자신의 대화에만 피드백을 생성할 수 있습니다.")
        }

        if (feedbackRepository.existsByUserIdAndChatId(auth.userId, request.chatId)) {
            throw ConflictException("이미 해당 대화에 피드백을 생성했습니다.")
        }

        val user = userRepository.findById(auth.userId)
            .orElseThrow { NotFoundException("사용자를 찾을 수 없습니다.") }

        val feedback = feedbackRepository.save(
            Feedback(
                user = user,
                chat = chat,
                isPositive = request.isPositive
            )
        )

        return feedback.toResponse()
    }

    fun getFeedbacks(
        auth: AuthContext,
        isPositive: Boolean?,
        pageable: Pageable
    ): Page<FeedbackResponse> {
        val page = when {
            auth.isAdmin && isPositive != null -> feedbackRepository.findByIsPositive(isPositive, pageable)
            auth.isAdmin -> feedbackRepository.findAll(pageable)
            isPositive != null -> feedbackRepository.findByUserIdAndIsPositive(auth.userId, isPositive, pageable)
            else -> feedbackRepository.findByUserId(auth.userId, pageable)
        }

        return page.map { it.toResponse() }
    }

    @Transactional
    fun updateStatus(auth: AuthContext, feedbackId: UUID, status: String): FeedbackResponse {
        if (!auth.isAdmin) {
            throw ForbiddenException("관리자만 피드백 상태를 변경할 수 있습니다.")
        }

        val feedbackStatus = try {
            FeedbackStatus.valueOf(status)
        } catch (e: IllegalArgumentException) {
            throw BadRequestException("유효하지 않은 상태입니다: $status")
        }

        val feedback = feedbackRepository.findById(feedbackId)
            .orElseThrow { NotFoundException("피드백을 찾을 수 없습니다.") }

        feedback.status = feedbackStatus
        return feedbackRepository.save(feedback).toResponse()
    }

    private fun Feedback.toResponse() = FeedbackResponse(
        id = id!!,
        userId = user.id!!,
        chatId = chat.id!!,
        isPositive = isPositive,
        status = status.name,
        createdAt = createdAt
    )
}
