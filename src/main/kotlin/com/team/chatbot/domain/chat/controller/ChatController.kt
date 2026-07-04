package com.team.chatbot.domain.chat.controller

import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.dto.ChatCreateRequest
import com.team.chatbot.domain.chat.dto.ChatResponse
import com.team.chatbot.domain.chat.dto.ThreadResponse
import com.team.chatbot.domain.chat.service.ChatService
import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Flux
import java.util.UUID

@RestController
@RequestMapping("/api/chats")
class ChatController(private val chatService: ChatService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createChat(
        authentication: Authentication,
        @Valid @RequestBody request: ChatCreateRequest
    ): ChatResponse {
        val auth = AuthContext.from(authentication)
        val chat = chatService.createChat(auth.userId, request)
        return ChatResponse.from(chat)
    }

    @PostMapping("/stream", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun createChatStream(
        authentication: Authentication,
        @Valid @RequestBody request: ChatCreateRequest
    ): Flux<String> {
        val auth = AuthContext.from(authentication)
        return chatService.createChatStream(auth.userId, request.copy(isStreaming = true))
    }

    @GetMapping
    fun getChats(
        authentication: Authentication,
        @PageableDefault(size = 20, sort = ["createdAt"], direction = Sort.Direction.DESC)
        pageable: Pageable
    ): Page<ThreadResponse> {
        val auth = AuthContext.from(authentication)
        val threads = chatService.getChats(auth, pageable)
        return threads.map { ThreadResponse.from(it, it.chats) }
    }

    @DeleteMapping("/threads/{threadId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteThread(
        authentication: Authentication,
        @PathVariable threadId: UUID
    ) {
        val auth = AuthContext.from(authentication)
        chatService.deleteThread(auth, threadId)
    }
}
