package com.team.chatbot.ai.openai

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenAiChatResponse(
    val id: String,
    val model: String,
    val choices: List<Choice>,
    val usage: Usage?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class Choice(
    val index: Int,
    val message: Message
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class Message(
    val role: String,
    val content: String
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class Usage(
    @JsonProperty("prompt_tokens") val promptTokens: Int,
    @JsonProperty("completion_tokens") val completionTokens: Int,
    @JsonProperty("total_tokens") val totalTokens: Int
)
