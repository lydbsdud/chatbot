package com.team.chatbot.domain.chat.repository

import com.team.chatbot.domain.chat.entity.Chat
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.OffsetDateTime
import java.util.UUID

interface ChatRepository : JpaRepository<Chat, UUID> {

    fun findByThreadId(threadId: UUID): List<Chat>

    fun findByThreadIdOrderByCreatedAtAsc(threadId: UUID): List<Chat>

    @Query("SELECT c FROM Chat c WHERE c.thread.user.id = :userId")
    fun findByUserId(userId: UUID, pageable: Pageable): Page<Chat>

    override fun findAll(pageable: Pageable): Page<Chat>

    @Query(
        "SELECT c FROM Chat c WHERE c.thread.user.id = :userId ORDER BY c.createdAt DESC LIMIT 1"
    )
    fun findLatestByUserId(userId: UUID): Chat?

    @Query("SELECT COUNT(c) FROM Chat c WHERE c.createdAt > :since")
    fun countByCreatedAtAfter(since: OffsetDateTime): Long

    @Query("SELECT c FROM Chat c JOIN FETCH c.thread t JOIN FETCH t.user WHERE c.createdAt > :since ORDER BY c.createdAt ASC")
    fun findAllByCreatedAtAfter(since: OffsetDateTime): List<Chat>
}
