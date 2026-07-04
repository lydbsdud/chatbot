package com.team.chatbot.ai.openai

import com.team.chatbot.ai.AiChatClient
import com.team.chatbot.ai.AiMessage
import com.team.chatbot.ai.AiResponse
import com.team.chatbot.ai.TokenUsage
import com.team.chatbot.common.exception.ApiException
import com.team.chatbot.common.exception.ErrorCode
import tools.jackson.databind.ObjectMapper
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Profile
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Flux

@Component
@Profile("openai")
@EnableConfigurationProperties(OpenAiProperties::class)
class OpenAiChatClient(
    private val properties: OpenAiProperties,
    private val objectMapper: ObjectMapper
) : AiChatClient {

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

    override fun chat(messages: List<AiMessage>, model: String?, isStreaming: Boolean): AiResponse {
        val resolvedModel = model ?: properties.defaultModel
        val body = buildRequestBody(messages, resolvedModel, stream = false)

        val response = restClient.post()
            .uri("/chat/completions")
            .body(body)
            .retrieve()
            .body(OpenAiChatResponse::class.java)
            ?: throw ApiException(ErrorCode.AI_EMPTY_RESPONSE)

        return AiResponse(
            content = response.choices.first().message.content,
            model = response.model,
            usage = response.usage?.let {
                TokenUsage(it.promptTokens, it.completionTokens, it.totalTokens)
            }
        )
    }

    override fun chatStream(messages: List<AiMessage>, model: String?): Flux<String> {
        val resolvedModel = model ?: properties.defaultModel
        val body = buildRequestBody(messages, resolvedModel, stream = true)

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
                    val node = objectMapper.readTree(cleaned)
                    val content = node.path("choices").path(0)
                        .path("delta").path("content").asText(null)
                    content?.takeIf { it.isNotEmpty() }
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
