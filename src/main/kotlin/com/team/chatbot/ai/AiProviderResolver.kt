package com.team.chatbot.ai

import org.springframework.stereotype.Component

@Component
class AiProviderResolver(
    private val providers: List<AiProvider>
) {
    fun resolve(model: String? = null): AiProvider {
        if (model == null) return providers.first()
        return providers.firstOrNull { model in it.supportedModels() }
            ?: providers.first()
    }
}
