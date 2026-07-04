package com.team.chatbot.domain.chat

import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.entity.Role
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ChatApiTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var threadRepository: ThreadRepository
    @Autowired lateinit var chatRepository: ChatRepository
    @Autowired lateinit var jwtProvider: JwtProvider

    private lateinit var member: User
    private lateinit var otherMember: User
    private lateinit var admin: User
    private lateinit var memberToken: String
    private lateinit var otherMemberToken: String
    private lateinit var adminToken: String

    @BeforeAll
    fun setup() {
        chatRepository.deleteAll()
        threadRepository.deleteAll()
        userRepository.deleteAll()

        member = userRepository.save(User(email = "chat-member@test.com", password = "encoded", name = "Member"))
        otherMember = userRepository.save(User(email = "chat-other@test.com", password = "encoded", name = "Other"))
        admin = userRepository.save(User(email = "chat-admin@test.com", password = "encoded", name = "Admin", role = Role.ADMIN))

        memberToken = jwtProvider.generateToken(member.id!!, member.email, member.role.name)
        otherMemberToken = jwtProvider.generateToken(otherMember.id!!, otherMember.email, otherMember.role.name)
        adminToken = jwtProvider.generateToken(admin.id!!, admin.email, admin.role.name)
    }

    @AfterEach
    fun cleanup() {
        chatRepository.deleteAll()
        threadRepository.deleteAll()
    }

    // --- 대화 생성 ---

    @Test
    fun `질문을 보내면 답변이 포함된 대화가 생성된다`() {
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"안녕하세요"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.question").value("안녕하세요"))
            .andExpect(jsonPath("$.answer").isNotEmpty)
            .andExpect(jsonPath("$.threadId").exists())
            .andExpect(jsonPath("$.createdAt").exists())
    }

    // --- 대화 목록 조회 ---

    @Test
    fun `일반 유저는 자신의 대화만 조회할 수 있다`() {
        // member 대화 생성
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"멤버 질문"}""")
        )
        // otherMember 대화 생성
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $otherMemberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"다른 멤버 질문"}""")
        )

        mockMvc.perform(
            get("/api/chats")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].chats[0].question").value("멤버 질문"))
    }

    @Test
    fun `관리자는 모든 대화를 조회할 수 있다`() {
        // 두 사용자 각각 대화 생성
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"멤버 질문"}""")
        )
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $otherMemberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"다른 멤버 질문"}""")
        )

        mockMvc.perform(
            get("/api/chats")
                .header("Authorization", "Bearer $adminToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(2))
    }

    @Test
    fun `대화 목록은 스레드 단위로 그룹화되어 응답된다`() {
        // 같은 유저가 연속 2개 질문 → 같은 스레드에 그룹화
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"첫 번째"}""")
        )
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $memberToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"두 번째"}""")
        )

        mockMvc.perform(
            get("/api/chats")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].threadId").exists())
            .andExpect(jsonPath("$.content[0].chats.length()").value(2))
    }

    @Test
    fun `대화 목록은 페이지네이션을 지원한다`() {
        // 여러 스레드를 생성하기 위해 시간차를 시뮬레이션
        // 직접 스레드/대화를 2개 생성
        val thread1 = threadRepository.save(Thread(user = member))
        chatRepository.save(Chat(thread = thread1, question = "Q1", answer = "A1"))
        val thread2 = threadRepository.save(Thread(user = member))
        chatRepository.save(Chat(thread = thread2, question = "Q2", answer = "A2"))

        mockMvc.perform(
            get("/api/chats?page=0&size=1")
                .header("Authorization", "Bearer $memberToken")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2))
    }

    // --- 스레드 삭제 ---

    @Test
    fun `자신의 스레드를 삭제할 수 있다`() {
        val thread = threadRepository.save(Thread(user = member))
        chatRepository.save(Chat(thread = thread, question = "Q", answer = "A"))

        mockMvc.perform(
            delete("/api/chats/threads/${thread.id}")
                .header("Authorization", "Bearer $memberToken")
        ).andExpect(status().isNoContent)

        assertFalse(threadRepository.findById(thread.id!!).isPresent)
        assertEquals(0, chatRepository.findByThreadId(thread.id!!).size)
    }

    @Test
    fun `다른 사용자의 스레드는 삭제할 수 없다`() {
        val otherThread = threadRepository.save(Thread(user = otherMember))
        chatRepository.save(Chat(thread = otherThread, question = "Q", answer = "A"))

        mockMvc.perform(
            delete("/api/chats/threads/${otherThread.id}")
                .header("Authorization", "Bearer $memberToken")
        ).andExpect(status().isForbidden)

        // 삭제되지 않았는지 확인
        assertTrue(threadRepository.findById(otherThread.id!!).isPresent)
    }
}
