package com.team.chatbot.domain.report

import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.entity.Role
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReportApiTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var threadRepository: ThreadRepository
    @Autowired lateinit var chatRepository: ChatRepository
    @Autowired lateinit var jwtProvider: JwtProvider

    private lateinit var adminToken: String
    private lateinit var memberToken: String

    private fun cleanAll() {
        chatRepository.deleteAll()
        threadRepository.deleteAll()
        userRepository.deleteAll()
    }

    @BeforeAll
    fun setup() {
        cleanAll()

        val member = userRepository.save(User(email = "report-member@test.com", password = "encoded", name = "Member"))
        val admin = userRepository.save(User(email = "report-admin@test.com", password = "encoded", name = "Admin", role = Role.ADMIN))

        val thread = threadRepository.save(Thread(user = member))
        chatRepository.save(Chat(thread = thread, question = "Hello", answer = "Hi there"))
        chatRepository.save(Chat(thread = thread, question = "How?", answer = "Fine"))

        memberToken = jwtProvider.generateToken(member.id!!, member.email, member.role.name)
        adminToken = jwtProvider.generateToken(admin.id!!, admin.email, admin.role.name)
    }

    @AfterAll
    fun cleanup() {
        cleanAll()
    }

    // --- 사용자 활동 기록 ---

    @Test
    fun `관리자는 사용자 활동 기록을 조회할 수 있다`() {
        mockMvc.perform(
            get("/api/reports/activity")
                .header("Authorization", "Bearer $adminToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.signupCount").isNumber)
            .andExpect(jsonPath("$.loginCount").isNumber)
            .andExpect(jsonPath("$.chatCount").isNumber)
    }

    @Test
    fun `일반 사용자는 활동 기록을 조회할 수 없다`() {
        mockMvc.perform(
            get("/api/reports/activity")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isForbidden)
    }

    // --- CSV 보고서 ---

    @Test
    fun `관리자는 CSV 보고서를 다운로드할 수 있다`() {
        val result = mockMvc.perform(
            get("/api/reports/csv")
                .header("Authorization", "Bearer $adminToken")
        )
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Type", "text/csv"))
            .andReturn()

        val csv = result.response.contentAsString
        // CSV 헤더 확인
        assert(csv.contains("user_email"))
        assert(csv.contains("question"))
        assert(csv.contains("answer"))
        // 데이터 행 존재 확인
        assert(csv.contains("report-member@test.com"))
        assert(csv.contains("Hello"))
    }

    @Test
    fun `일반 사용자는 CSV 보고서를 다운로드할 수 없다`() {
        mockMvc.perform(
            get("/api/reports/csv")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isForbidden)
    }
}
