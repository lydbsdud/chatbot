package com.team.chatbot.config

import org.springframework.security.core.Authentication
import java.util.UUID

data class AuthContext(
    val userId: UUID,
    val role: String
) {
    val isAdmin: Boolean get() = role == "ADMIN"

    companion object {
        fun from(authentication: Authentication): AuthContext {
            val userId = authentication.principal as UUID
            val role = authentication.authorities.firstOrNull()?.authority
                ?.removePrefix("ROLE_") ?: "MEMBER"
            return AuthContext(userId, role)
        }
    }
}
