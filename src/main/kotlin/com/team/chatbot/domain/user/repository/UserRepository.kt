package com.team.chatbot.domain.user.repository

import com.team.chatbot.domain.user.entity.User
import org.springframework.data.jpa.repository.JpaRepository
import java.time.OffsetDateTime
import java.util.UUID

interface UserRepository : JpaRepository<User, UUID> {
    fun findByEmail(email: String): User?
    fun existsByEmail(email: String): Boolean
    fun countByCreatedAtAfter(since: OffsetDateTime): Long
    fun countByLastLoginAtAfter(since: OffsetDateTime): Long
}
