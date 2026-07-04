package com.team.chatbot.domain.chat.service

import com.team.chatbot.ai.*
import com.team.chatbot.common.exception.ForbiddenException
import com.team.chatbot.common.exception.NotFoundException
import com.team.chatbot.domain.chat.dto.ChatCreateRequest
import com.team.chatbot.domain.chat.dto.ChatResponse
import com.team.chatbot.domain.chat.dto.ThreadResponse
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.entity.Role
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import reactor.core.publisher.Flux
import java.time.OffsetDateTime
import java.util.UUID

@Service
@Transactional(readOnly = true)
class ChatService(
    private val chatRepository: ChatRepository,
    private val threadRepository: ThreadRepository,
    private val userRepository: UserRepository,
    private val aiProviderResolver: AiProviderResolver
) {

    companion object {
        private const val THREAD_TIMEOUT_MINUTES = 30L
    }

    @Transactional
    fun createChat(userId: UUID, request: ChatCreateRequest): ChatResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("사용자를 찾을 수 없습니다.") }

        val thread = resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)
        val provider = aiProviderResolver.resolve(request.model)
        val aiResponse = provider.generate(
            AiRequest(messages = messages, model = request.model)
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

        val thread = resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)
        val provider = aiProviderResolver.resolve(request.model)

        val chunks = mutableListOf<String>()

        return provider.generateStream(
            AiRequest(messages = messages, model = request.model, isStreaming = true)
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

    fun getChats(userId: UUID, role: String, pageable: Pageable): Page<ThreadResponse> {
        val isAdmin = role == Role.ADMIN.name
        val threads = if (isAdmin) {
            threadRepository.findAll(pageable)
        } else {
            threadRepository.findByUserId(userId, pageable)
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
    fun deleteThread(userId: UUID, role: String, threadId: UUID) {
        val thread = threadRepository.findById(threadId)
            .orElseThrow { NotFoundException("스레드를 찾을 수 없습니다.") }

        if (role != Role.ADMIN.name && thread.user.id != userId) {
            throw ForbiddenException("자신의 스레드만 삭제할 수 있습니다.")
        }

        val chats = chatRepository.findByThreadId(threadId)
        chatRepository.deleteAll(chats)
        threadRepository.delete(thread)
    }

    private fun resolveThread(userId: UUID, user: com.team.chatbot.domain.user.entity.User): Thread {
        val latestChat = chatRepository.findLatestByUserId(userId)

        if (latestChat == null || latestChat.createdAt.isBefore(
                OffsetDateTime.now().minusMinutes(THREAD_TIMEOUT_MINUTES)
            )
        ) {
            return threadRepository.save(Thread(user = user))
        }

        return latestChat.thread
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
