package com.team.chatbot.domain.feedback.controller

import com.team.chatbot.domain.feedback.dto.FeedbackCreateRequest
import com.team.chatbot.domain.feedback.dto.FeedbackResponse
import com.team.chatbot.domain.feedback.dto.FeedbackStatusUpdateRequest
import com.team.chatbot.domain.feedback.service.FeedbackService
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/feedbacks")
class FeedbackController(private val feedbackService: FeedbackService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createFeedback(
        authentication: Authentication,
        @RequestBody request: FeedbackCreateRequest
    ): FeedbackResponse {
        val userId = authentication.principal as UUID
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        return feedbackService.createFeedback(userId, role, request)
    }

    @GetMapping
    fun getFeedbacks(
        authentication: Authentication,
        @RequestParam(required = false) isPositive: Boolean?,
        @PageableDefault(size = 20, sort = ["createdAt"], direction = Sort.Direction.DESC)
        pageable: Pageable
    ): Page<FeedbackResponse> {
        val userId = authentication.principal as UUID
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        return feedbackService.getFeedbacks(userId, role, isPositive, pageable)
    }

    @PatchMapping("/{feedbackId}/status")
    fun updateStatus(
        authentication: Authentication,
        @PathVariable feedbackId: UUID,
        @RequestBody request: FeedbackStatusUpdateRequest
    ): FeedbackResponse {
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        return feedbackService.updateStatus(role, feedbackId, request.status)
    }
}
