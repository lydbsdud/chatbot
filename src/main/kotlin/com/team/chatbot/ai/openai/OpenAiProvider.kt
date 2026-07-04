package com.team.chatbot.ai.openai

import com.team.chatbot.ai.*
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Flux

@Component
@EnableConfigurationProperties(OpenAiProperties::class)
class OpenAiProvider(
    private val properties: OpenAiProperties
) : AiProvider {

    override val name: String = "openai"

    private val restClient = RestClient.builder()
        .baseUrl(properties.baseUrl)
        .defaultHeader("Authorization", "Bearer ${properties.apiKey}")
        .defaultHeader("Content-Type", "application/json")
        .build()

    private val webClient = WebClient.builder()
        .baseUrl(properties.baseUrl)
        .defaultHeader("Authorization", "Bearer ${properties.apiKey}")
        .defaultHeader("Content-Type", "application/json")
        .build()

    override fun supportedModels(): List<String> =
        listOf("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-3.5-turbo")

    override fun generate(request: AiRequest): AiResponse {
        val model = request.model ?: properties.defaultModel
        val body = buildRequestBody(request.messages, model, stream = false)

        val response = restClient.post()
            .uri("/chat/completions")
            .body(body)
            .retrieve()
            .body(OpenAiChatResponse::class.java)
            ?: throw RuntimeException("Empty response from OpenAI")

        return AiResponse(
            content = response.choices.first().message.content,
            model = response.model,
            usage = response.usage?.let {
                TokenUsage(it.promptTokens, it.completionTokens, it.totalTokens)
            }
        )
    }

    override fun generateStream(request: AiRequest): Flux<String> {
        val model = request.model ?: properties.defaultModel
        val body = buildRequestBody(request.messages, model, stream = true)

        return webClient.post()
            .uri("/chat/completions")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body)
            .retrieve()
            .bodyToFlux(String::class.java)
            .filter { it != "[DONE]" }
            .mapNotNull { line ->
                try {
                    val cleaned = line.removePrefix("data: ").trim()
                    if (cleaned.isEmpty() || cleaned == "[DONE]") return@mapNotNull null
                    // 간단한 JSON 파싱 — delta.content 추출
                    val contentMatch = Regex(""""content"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(cleaned)
                    contentMatch?.groupValues?.get(1)
                        ?.replace("\\n", "\n")
                        ?.replace("\\\"", "\"")
                        ?.replace("\\\\", "\\")
                } catch (e: Exception) {
                    null
                }
            }
    }

    private fun buildRequestBody(
        messages: List<AiMessage>,
        model: String,
        stream: Boolean
    ): Map<String, Any> = mapOf(
        "model" to model,
        "messages" to messages.map { msg ->
            mapOf(
                "role" to msg.role.name.lowercase(),
                "content" to msg.content
            )
        },
        "stream" to stream
    )
}
