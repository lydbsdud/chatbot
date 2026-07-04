package com.team.chatbot.domain.chat.service

import com.team.chatbot.common.exception.ForbiddenException
import com.team.chatbot.common.exception.NotFoundException
import com.team.chatbot.config.AuthContext
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.entity.User
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime
import java.util.UUID

@Service
@Transactional(readOnly = true)
class ThreadService(
    private val threadRepository: ThreadRepository,
    private val chatRepository: ChatRepository
) {

    companion object {
        private const val THREAD_TIMEOUT_MINUTES = 30L
    }

    @Transactional
    fun resolveThread(userId: UUID, user: User): Thread {
        val latestChat = chatRepository.findLatestByUserId(userId)

        if (latestChat == null || latestChat.createdAt.isBefore(
                OffsetDateTime.now().minusMinutes(THREAD_TIMEOUT_MINUTES)
            )
        ) {
            return threadRepository.save(Thread(user = user))
        }

        return latestChat.thread
    }

    @Transactional
    fun deleteThread(auth: AuthContext, threadId: UUID) {
        val thread = threadRepository.findById(threadId)
            .orElseThrow { NotFoundException("스레드를 찾을 수 없습니다.") }

        if (!auth.isAdmin && thread.user.id != auth.userId) {
            throw ForbiddenException("자신의 스레드만 삭제할 수 있습니다.")
        }

        threadRepository.delete(thread)
    }
}
