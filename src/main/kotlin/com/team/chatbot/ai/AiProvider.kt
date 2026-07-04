package com.team.chatbot.ai

import reactor.core.publisher.Flux

interface AiProvider {

    val name: String

    fun supportedModels(): List<String>

    fun generate(request: AiRequest): AiResponse

    fun generateStream(request: AiRequest): Flux<String>
}
