package com.team.chatbot.domain.user

import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.feedback.repository.FeedbackRepository
import com.team.chatbot.domain.user.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthApiTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var feedbackRepository: FeedbackRepository
    @Autowired lateinit var chatRepository: ChatRepository
    @Autowired lateinit var threadRepository: ThreadRepository

    private fun cleanAll() {
        feedbackRepository.deleteAll()
        chatRepository.deleteAll()
        threadRepository.deleteAll()
        userRepository.deleteAll()
    }

    @BeforeAll
    fun setup() {
        cleanAll()
    }

    @AfterEach
    fun cleanup() {
        cleanAll()
    }

    // --- 회원가입 ---

    @Test
    fun `이메일 패스워드 이름으로 회원가입할 수 있다`() {
        mockMvc.perform(
            post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"test@example.com","password":"pass1234","name":"테스터"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.email").value("test@example.com"))
            .andExpect(jsonPath("$.name").value("테스터"))
            .andExpect(jsonPath("$.role").value("MEMBER"))
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.createdAt").exists())
    }

    @Test
    fun `중복 이메일로 가입 시 409 응답`() {
        mockMvc.perform(
            post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"dup@example.com","password":"pass1234","name":"유저1"}""")
        ).andExpect(status().isCreated)

        mockMvc.perform(
            post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"dup@example.com","password":"pass5678","name":"유저2"}""")
        ).andExpect(status().isConflict)
    }

    // --- 로그인 ---

    @Test
    fun `올바른 이메일과 패스워드로 로그인하면 JWT가 발급된다`() {
        mockMvc.perform(
            post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"login@example.com","password":"pass1234","name":"로그인유저"}""")
        )

        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"login@example.com","password":"pass1234"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").exists())
            .andExpect(jsonPath("$.user.email").value("login@example.com"))
    }

    @Test
    fun `잘못된 비밀번호로 로그인 시 401 응답`() {
        mockMvc.perform(
            post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"wrong@example.com","password":"correct1","name":"유저"}""")
        )

        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"wrong@example.com","password":"wrongpass"}""")
        ).andExpect(status().isUnauthorized)
    }

    // --- 인증 ---

    @Test
    fun `JWT 없이 인증 필요 API 호출 시 401 응답`() {
        mockMvc.perform(
            get("/api/chats")
        ).andExpect(status().isUnauthorized)
    }
}
