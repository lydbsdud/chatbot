package com.team.chatbot.ai

data class AiRequest(
    val messages: List<AiMessage>,
    val model: String? = null,
    val isStreaming: Boolean = false
)
