package com.team.chatbot.domain.feedback.controller

import com.team.chatbot.config.AuthContext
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
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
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
        val auth = AuthContext.from(authentication)
        val feedback = feedbackService.createFeedback(auth, request)
        return FeedbackResponse.from(feedback)
    }

    @GetMapping
    fun getFeedbacks(
        authentication: Authentication,
        @RequestParam(required = false) isPositive: Boolean?,
        @PageableDefault(size = 20, sort = ["createdAt"], direction = Sort.Direction.DESC)
        pageable: Pageable
    ): Page<FeedbackResponse> {
        val auth = AuthContext.from(authentication)
        val feedbacks = feedbackService.getFeedbacks(auth, isPositive, pageable)
        return feedbacks.map { FeedbackResponse.from(it) }
    }

    @PatchMapping("/{feedbackId}/status")
    fun updateStatus(
        authentication: Authentication,
        @PathVariable feedbackId: UUID,
        @RequestBody request: FeedbackStatusUpdateRequest
    ): FeedbackResponse {
        val auth = AuthContext.from(authentication)
        val feedback = feedbackService.updateStatus(auth, feedbackId, request.status)
        return FeedbackResponse.from(feedback)
    }
}
