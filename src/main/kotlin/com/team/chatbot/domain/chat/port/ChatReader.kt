package com.team.chatbot.domain.chat.port

import com.team.chatbot.domain.chat.entity.Chat
import java.util.UUID

interface ChatReader {
    fun findChatById(chatId: UUID): Chat
}
