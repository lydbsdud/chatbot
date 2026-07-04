package com.team.chatbot.ai.mock

import com.team.chatbot.ai.AiChatClient
import com.team.chatbot.ai.AiMessage
import com.team.chatbot.ai.AiResponse
import com.team.chatbot.ai.AiRole
import com.team.chatbot.ai.TokenUsage
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import reactor.core.publisher.Flux
import java.time.Duration

@Component
@Profile("!openai")
class MockAiChatClient : AiChatClient {

    override fun chat(messages: List<AiMessage>, model: String?, isStreaming: Boolean): AiResponse {
        val lastQuestion = messages.lastOrNull { it.role == AiRole.USER }?.content ?: ""
        val answer = generateMockAnswer(lastQuestion)

        return AiResponse(
            content = answer,
            model = model ?: "mock-model",
            usage = TokenUsage(
                promptTokens = lastQuestion.length,
                completionTokens = answer.length,
                totalTokens = lastQuestion.length + answer.length
            )
        )
    }

    override fun chatStream(messages: List<AiMessage>, model: String?): Flux<String> {
        val lastQuestion = messages.lastOrNull { it.role == AiRole.USER }?.content ?: ""
        val answer = generateMockAnswer(lastQuestion)
        val words = answer.split(" ")

        return Flux.fromIterable(words)
            .delayElements(Duration.ofMillis(50))
            .map { "$it " }
    }

    private fun generateMockAnswer(question: String): String =
        "[Mock AI] 질문을 받았습니다: \"$question\". 이것은 API 키 없이 동작하는 Mock 응답입니다. 실제 OpenAI 연동 시 'openai' 프로파일을 활성화하세요."
}
