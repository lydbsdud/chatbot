package com.team.chatbot.domain.chat.repository

import com.team.chatbot.domain.chat.entity.Thread
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ThreadRepository : JpaRepository<Thread, UUID> {
    fun findByUserId(userId: UUID): List<Thread>
    fun findByUserIdOrderByCreatedAtDesc(userId: UUID): List<Thread>
}
