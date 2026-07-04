package com.team.chatbot.domain.report.service

import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.report.dto.ActivityResponse
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime

@Service
@Transactional(readOnly = true)
class ReportService(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository
) {

    fun getActivity(): ActivityResponse {
        val since = OffsetDateTime.now().minusDays(1)
        return ActivityResponse(
            signupCount = userRepository.countByCreatedAtAfter(since),
            loginCount = 0, // 로그인 이벤트 로깅은 별도 구현 필요
            chatCount = chatRepository.countByCreatedAtAfter(since)
        )
    }

    fun generateCsvReport(): String {
        val since = OffsetDateTime.now().minusDays(1)
        val sb = StringBuilder()
        sb.appendLine("user_email,user_name,thread_id,chat_id,question,answer,created_at")

        val chats = chatRepository.findAllByCreatedAtAfter(since)
        chats.forEach { chat ->
            val user = chat.thread.user
            sb.appendLine(
                "${escapeCsv(user.email)},${escapeCsv(user.name)},${chat.thread.id},${chat.id}," +
                    "${escapeCsv(chat.question)},${escapeCsv(chat.answer)},${chat.createdAt}"
            )
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"${value.replace("\"", "\"\"")}\""
        }
        return value
    }
}
