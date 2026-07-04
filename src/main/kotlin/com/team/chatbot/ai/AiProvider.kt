package com.team.chatbot.ai

import reactor.core.publisher.Flux

interface AiProvider {

    val name: String

    fun supportedModels(): List<String>

    fun generate(request: AiRequest): AiResponse

    fun generateStream(request: AiRequest): Flux<String>
}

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
