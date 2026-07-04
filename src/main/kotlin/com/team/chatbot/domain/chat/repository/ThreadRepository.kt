package com.team.chatbot.domain.chat.repository

import com.team.chatbot.domain.chat.entity.Thread
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ThreadRepository : JpaRepository<Thread, UUID> {
    fun findByUserId(userId: UUID): List<Thread>
    fun findByUserId(userId: UUID, pageable: Pageable): Page<Thread>
    fun findByUserIdOrderByCreatedAtDesc(userId: UUID): List<Thread>

    @EntityGraph(attributePaths = ["chats"])
    fun findWithChatsByUserId(userId: UUID, pageable: Pageable): Page<Thread>

    @EntityGraph(attributePaths = ["chats"])
    fun findAllWithChatsBy(pageable: Pageable): Page<Thread>
}
