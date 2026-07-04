package com.team.chatbot.domain.feedback

import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.feedback.entity.FeedbackStatus
import com.team.chatbot.domain.feedback.repository.FeedbackRepository
import com.team.chatbot.domain.user.entity.Role
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FeedbackApiTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var threadRepository: ThreadRepository
    @Autowired lateinit var chatRepository: ChatRepository
    @Autowired lateinit var feedbackRepository: FeedbackRepository
    @Autowired lateinit var jwtProvider: JwtProvider

    private lateinit var memberToken: String
    private lateinit var adminToken: String
    private lateinit var member: User
    private lateinit var admin: User
    private lateinit var chat: Chat
    private lateinit var otherMemberChat: Chat

    @BeforeAll
    fun setup() {
        feedbackRepository.deleteAll()
        chatRepository.deleteAll()
        threadRepository.deleteAll()
        userRepository.deleteAll()

        member = userRepository.save(User(email = "member@test.com", password = "encoded", name = "Member"))
        admin = userRepository.save(User(email = "admin@test.com", password = "encoded", name = "Admin", role = Role.ADMIN))
        val otherMember = userRepository.save(User(email = "other@test.com", password = "encoded", name = "Other"))

        val thread = threadRepository.save(Thread(user = member))
        chat = chatRepository.save(Chat(thread = thread, question = "Q1", answer = "A1"))

        val otherThread = threadRepository.save(Thread(user = otherMember))
        otherMemberChat = chatRepository.save(Chat(thread = otherThread, question = "Q2", answer = "A2"))

        memberToken = jwtProvider.generateToken(member.id!!, member.email, member.role.name)
        adminToken = jwtProvider.generateToken(admin.id!!, admin.email, admin.role.name)
    }

    @AfterEach
    fun cleanFeedback() {
        feedbackRepository.deleteAll()
    }

    // --- 피드백 생성 ---

    @Test
    fun `자신의 대화에 피드백을 생성할 수 있다`() {
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.isPositive").value(true))
            .andExpect(jsonPath("$.status").value("PENDING"))
    }

    @Test
    fun `관리자는 모든 대화에 피드백을 생성할 수 있다`() {
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $adminToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${otherMemberChat.id}","isPositive":false}""")
        )
            .andExpect(status().isCreated)
    }

    @Test
    fun `다른 사용자의 대화에는 피드백을 생성할 수 없다`() {
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${otherMemberChat.id}","isPositive":true}""")
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `같은 대화에 중복 피드백을 생성할 수 없다`() {
        // 첫 번째 생성
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
            .andExpect(status().isCreated)

        // 중복 생성 시도
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":false}""")
        )
            .andExpect(status().isConflict)
    }

    // --- 피드백 목록 조회 ---

    @Test
    fun `일반 사용자는 자신의 피드백만 조회할 수 있다`() {
        // member 피드백 생성
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
        // admin 피드백 생성
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $adminToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":false}""")
        )

        mockMvc.perform(
            get("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
    }

    @Test
    fun `관리자는 모든 피드백을 조회할 수 있다`() {
        // member 피드백 생성
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
        // admin 피드백 생성
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $adminToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":false}""")
        )

        mockMvc.perform(
            get("/api/feedbacks")
                .header("Authorization", "Bearer $adminToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(2))
    }

    @Test
    fun `긍정 부정으로 필터링할 수 있다`() {
        mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )

        mockMvc.perform(
            get("/api/feedbacks?isPositive=false")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(0))

        mockMvc.perform(
            get("/api/feedbacks?isPositive=true")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
    }

    // --- 피드백 상태 변경 ---

    @Test
    fun `관리자는 피드백 상태를 변경할 수 있다`() {
        val result = mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
            .andExpect(status().isCreated)
            .andReturn()

        val feedbackId = Regex(""""id"\s*:\s*"([^"]+)"""").find(result.response.contentAsString)!!.groupValues[1]

        mockMvc.perform(
            patch("/api/feedbacks/$feedbackId/status")
                .header("Authorization", "Bearer $adminToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"status":"RESOLVED"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("RESOLVED"))
    }

    @Test
    fun `일반 사용자는 피드백 상태를 변경할 수 없다`() {
        val result = mockMvc.perform(
            post("/api/feedbacks")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"chatId":"${chat.id}","isPositive":true}""")
        )
            .andExpect(status().isCreated)
            .andReturn()

        val feedbackId = Regex(""""id"\s*:\s*"([^"]+)"""").find(result.response.contentAsString)!!.groupValues[1]

        mockMvc.perform(
            patch("/api/feedbacks/$feedbackId/status")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"status":"RESOLVED"}""")
        )
            .andExpect(status().isForbidden)
    }
}
