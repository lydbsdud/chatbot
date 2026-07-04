package com.team.chatbot.ai

enum class AiRole {
    SYSTEM, USER, ASSISTANT
}

data class AiMessage(
    val role: AiRole,
    val content: String
)
