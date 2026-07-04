package com.team.chatbot.domain.chat.service

import com.team.chatbot.ai.*
import com.team.chatbot.common.exception.NotFoundException
import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.dto.ChatCreateRequest
import com.team.chatbot.domain.chat.dto.ChatResponse
import com.team.chatbot.domain.chat.dto.ThreadResponse
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import reactor.core.publisher.Flux
import java.util.UUID

@Service
@Transactional(readOnly = true)
class ChatService(
    private val chatRepository: ChatRepository,
    private val threadRepository: ThreadRepository,
    private val userRepository: UserRepository,
    private val threadService: ThreadService,
    private val aiChatClient: AiChatClient
) {

    @Transactional
    fun createChat(userId: UUID, request: ChatCreateRequest): ChatResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("사용자를 찾을 수 없습니다.") }

        val thread = threadService.resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)
        val aiResponse = aiChatClient.chat(
            messages = messages,
            model = request.model,
            isStreaming = request.isStreaming
        )

        val chat = chatRepository.save(
            Chat(
                thread = thread,
                question = request.question,
                answer = aiResponse.content,
                model = aiResponse.model
            )
        )

        return chat.toResponse()
    }

    fun createChatStream(userId: UUID, request: ChatCreateRequest): Flux<String> {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("사용자를 찾을 수 없습니다.") }

        val thread = threadService.resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)

        val chunks = mutableListOf<String>()

        return aiChatClient.chatStream(
            messages = messages,
            model = request.model
        ).doOnNext { chunks.add(it) }
            .doOnComplete {
                val fullAnswer = chunks.joinToString("")
                chatRepository.save(
                    Chat(
                        thread = thread,
                        question = request.question,
                        answer = fullAnswer,
                        model = request.model
                    )
                )
            }
    }

    fun getChats(auth: AuthContext, pageable: Pageable): Page<ThreadResponse> {
        val threads = if (auth.isAdmin) {
            threadRepository.findAll(pageable)
        } else {
            threadRepository.findByUserId(auth.userId, pageable)
        }

        return threads.map { thread ->
            val tid = thread.id!!
            val chats = chatRepository.findByThreadIdOrderByCreatedAtAsc(tid)
            ThreadResponse(
                threadId = tid,
                createdAt = thread.createdAt,
                chats = chats.map { it.toResponse() }
            )
        }
    }

    @Transactional
    fun deleteThread(auth: AuthContext, threadId: UUID) {
        threadService.deleteThread(auth, threadId)
    }

    private fun buildMessages(previousChats: List<Chat>, newQuestion: String): List<AiMessage> {
        val messages = mutableListOf(
            AiMessage(AiRole.SYSTEM, "You are a helpful AI assistant.")
        )

        previousChats.forEach { chat ->
            messages.add(AiMessage(AiRole.USER, chat.question))
            messages.add(AiMessage(AiRole.ASSISTANT, chat.answer))
        }

        messages.add(AiMessage(AiRole.USER, newQuestion))
        return messages
    }

    private fun Chat.toResponse() = ChatResponse(
        id = id!!,
        threadId = thread.id!!,
        question = question,
        answer = answer,
        model = model,
        createdAt = createdAt
    )
}
