package com.team.chatbot.domain.chat.service

import com.team.chatbot.ai.AiChatClient
import com.team.chatbot.ai.AiMessage
import com.team.chatbot.ai.AiRole
import com.team.chatbot.common.exception.ApiException
import com.team.chatbot.common.exception.ErrorCode
import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.dto.ChatCreateRequest
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.port.ChatReader
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import reactor.core.publisher.Flux
import java.util.UUID

@Service
@Transactional(readOnly = true)
class ChatService(
    private val chatRepository: ChatRepository,
    private val threadRepository: ThreadRepository,
    private val userRepository: UserRepository,
    private val threadService: ThreadService,
    private val aiChatClient: AiChatClient,
    transactionManager: PlatformTransactionManager
) : ChatReader {

    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional
    fun createChat(userId: UUID, request: ChatCreateRequest): Chat {
        val user = userRepository.findById(userId)
            .orElseThrow { ApiException(ErrorCode.USER_NOT_FOUND) }

        val thread = threadService.resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)
        val aiResponse = aiChatClient.chat(
            messages = messages,
            model = request.model,
            isStreaming = request.isStreaming
        )

        return chatRepository.save(
            Chat(
                thread = thread,
                question = request.question,
                answer = aiResponse.content,
                model = aiResponse.model
            )
        )
    }

    fun createChatStream(userId: UUID, request: ChatCreateRequest): Flux<String> {
        val user = userRepository.findById(userId)
            .orElseThrow { ApiException(ErrorCode.USER_NOT_FOUND) }

        val thread = threadService.resolveThread(userId, user)
        val previousChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(thread.id!!)

        val messages = buildMessages(previousChats, request.question)

        val chunks = mutableListOf<String>()

        return aiChatClient.chatStream(
            messages = messages,
            model = request.model
        ).doOnNext { chunks.add(it) }
            .doOnComplete {
                transactionTemplate.executeWithoutResult {
                    chatRepository.save(
                        Chat(
                            thread = thread,
                            question = request.question,
                            answer = chunks.joinToString(""),
                            model = request.model
                        )
                    )
                }
            }
    }

    fun getChats(auth: AuthContext, pageable: Pageable): Page<Thread> {
        return if (auth.isAdmin) {
            threadRepository.findAllWithChatsBy(pageable)
        } else {
            threadRepository.findWithChatsByUserId(auth.userId, pageable)
        }
    }

    override fun findChatById(chatId: UUID): Chat {
        return chatRepository.findById(chatId)
            .orElseThrow { ApiException(ErrorCode.CHAT_NOT_FOUND) }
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
}
