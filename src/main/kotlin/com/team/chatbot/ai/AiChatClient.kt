package com.team.chatbot.ai

import reactor.core.publisher.Flux

interface AiChatClient {

    fun chat(
        messages: List<AiMessage>,
        model: String? = null,
        isStreaming: Boolean = false
    ): AiResponse

    fun chatStream(
        messages: List<AiMessage>,
        model: String? = null
    ): Flux<String>
}
