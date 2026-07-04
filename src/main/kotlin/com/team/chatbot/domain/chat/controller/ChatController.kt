package com.team.chatbot.domain.chat.controller

import com.team.chatbot.domain.chat.dto.ChatCreateRequest
import com.team.chatbot.domain.chat.dto.ChatResponse
import com.team.chatbot.domain.chat.dto.ThreadResponse
import com.team.chatbot.domain.chat.service.ChatService
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux
import java.util.UUID

@RestController
@RequestMapping("/api/chats")
class ChatController(private val chatService: ChatService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createChat(
        authentication: Authentication,
        @RequestBody request: ChatCreateRequest
    ): ChatResponse {
        val userId = authentication.principal as UUID
        return chatService.createChat(userId, request)
    }

    @PostMapping("/stream", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun createChatStream(
        authentication: Authentication,
        @RequestBody request: ChatCreateRequest
    ): Flux<String> {
        val userId = authentication.principal as UUID
        return chatService.createChatStream(userId, request.copy(isStreaming = true))
    }

    @GetMapping
    fun getChats(
        authentication: Authentication,
        @PageableDefault(size = 20, sort = ["createdAt"], direction = Sort.Direction.DESC)
        pageable: Pageable
    ): Page<ThreadResponse> {
        val userId = authentication.principal as UUID
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        return chatService.getChats(userId, role, pageable)
    }

    @DeleteMapping("/threads/{threadId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteThread(
        authentication: Authentication,
        @PathVariable threadId: UUID
    ) {
        val userId = authentication.principal as UUID
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        chatService.deleteThread(userId, role, threadId)
    }
}
