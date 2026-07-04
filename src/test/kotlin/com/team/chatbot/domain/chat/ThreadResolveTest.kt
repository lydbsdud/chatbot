package com.team.chatbot.domain.chat

import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.chat.entity.Chat
import com.team.chatbot.domain.chat.entity.Thread
import com.team.chatbot.domain.chat.repository.ChatRepository
import com.team.chatbot.domain.chat.repository.ThreadRepository
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import java.time.OffsetDateTime

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ThreadResolveTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var threadRepository: ThreadRepository
    @Autowired lateinit var chatRepository: ChatRepository
    @Autowired lateinit var jwtProvider: JwtProvider

    private lateinit var user: User
    private lateinit var token: String

    @BeforeAll
    fun setup() {
        chatRepository.deleteAll()
        threadRepository.deleteAll()
        userRepository.deleteAll()

        user = userRepository.save(User(email = "thread-test@test.com", password = "encoded", name = "Tester"))
        token = jwtProvider.generateToken(user.id!!, user.email, user.role.name)
    }

    @AfterEach
    fun cleanup() {
        chatRepository.deleteAll()
        threadRepository.deleteAll()
    }

    @Test
    fun `첫 질문 시 새 스레드가 생성된다`() {
        val threadsBefore = threadRepository.findByUserId(user.id!!)
        assertEquals(0, threadsBefore.size)

        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"첫 질문입니다"}""")
        ).andExpect(status().isCreated)

        val threadsAfter = threadRepository.findByUserId(user.id!!)
        assertEquals(1, threadsAfter.size)
    }

    @Test
    fun `30분 이내 재질문 시 기존 스레드가 유지된다`() {
        // 첫 질문
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"첫 질문"}""")
        ).andExpect(status().isCreated)

        val threadsAfterFirst = threadRepository.findByUserId(user.id!!)
        assertEquals(1, threadsAfterFirst.size)
        val firstThreadId = threadsAfterFirst[0].id

        // 바로 두 번째 질문 (30분 이내)
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"두 번째 질문"}""")
        ).andExpect(status().isCreated)

        val threadsAfterSecond = threadRepository.findByUserId(user.id!!)
        assertEquals(1, threadsAfterSecond.size)
        assertEquals(firstThreadId, threadsAfterSecond[0].id)

        // 같은 스레드에 대화 2개
        val chats = chatRepository.findByThreadIdOrderByCreatedAtAsc(firstThreadId!!)
        assertEquals(2, chats.size)
    }

    @Test
    fun `30분 경과 후 질문 시 새 스레드가 생성된다`() {
        // 31분 전 시각으로 스레드와 대화를 직접 생성
        val oldThread = threadRepository.save(Thread(user = user))
        val oldTime = OffsetDateTime.now().minusMinutes(31)
        val oldChat = Chat(
            thread = oldThread,
            question = "오래된 질문",
            answer = "오래된 답변",
            createdAt = oldTime
        )
        chatRepository.save(oldChat)

        val threadsBefore = threadRepository.findByUserId(user.id!!)
        assertEquals(1, threadsBefore.size)

        // 새 질문 → 30분 경과이므로 새 스레드 생성
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"새로운 질문"}""")
        ).andExpect(status().isCreated)

        val threadsAfter = threadRepository.findByUserId(user.id!!)
        assertEquals(2, threadsAfter.size)

        // 새 대화는 새 스레드에 속함
        val newThread = threadsAfter.first { it.id != oldThread.id }
        val newChats = chatRepository.findByThreadIdOrderByCreatedAtAsc(newThread.id!!)
        assertEquals(1, newChats.size)
        assertEquals("새로운 질문", newChats[0].question)
    }

    @Test
    fun `서로 다른 사용자는 각각 독립적인 스레드를 가진다`() {
        val otherUser = userRepository.save(User(email = "other-thread@test.com", password = "encoded", name = "Other"))
        val otherToken = jwtProvider.generateToken(otherUser.id!!, otherUser.email, otherUser.role.name)

        // user 질문
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"유저1 질문"}""")
        ).andExpect(status().isCreated)

        // otherUser 질문
        mockMvc.perform(
            post("/api/chats")
                .header("Authorization", "Bearer $otherToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"question":"유저2 질문"}""")
        ).andExpect(status().isCreated)

        val userThreads = threadRepository.findByUserId(user.id!!)
        val otherThreads = threadRepository.findByUserId(otherUser.id!!)

        assertEquals(1, userThreads.size)
        assertEquals(1, otherThreads.size)
        assertNotEquals(userThreads[0].id, otherThreads[0].id)
    }
}
