package com.team.chatbot.domain.user.service

import com.team.chatbot.common.exception.ApiException
import com.team.chatbot.common.exception.ErrorCode
import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.user.dto.LoginRequest
import com.team.chatbot.domain.user.dto.LoginResponse
import com.team.chatbot.domain.user.dto.SignupRequest
import com.team.chatbot.domain.user.dto.UserResponse
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime

@Service
@Transactional(readOnly = true)
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtProvider: JwtProvider
) {

    @Transactional
    fun signup(request: SignupRequest): UserResponse {
        if (userRepository.existsByEmail(request.email)) {
            throw ApiException(ErrorCode.DUPLICATE_EMAIL)
        }

        val user = userRepository.save(
            User(
                email = request.email,
                password = passwordEncoder.encode(request.password)!!,
                name = request.name
            )
        )

        return UserResponse.from(user)
    }

    @Transactional
    fun login(request: LoginRequest): LoginResponse {
        val user = userRepository.findByEmail(request.email)
            ?: throw ApiException(ErrorCode.INVALID_CREDENTIALS)

        if (!passwordEncoder.matches(request.password, user.password)) {
            throw ApiException(ErrorCode.INVALID_CREDENTIALS)
        }

        user.lastLoginAt = OffsetDateTime.now()

        val token = jwtProvider.generateToken(user.id!!, user.email, user.role.name)
        return LoginResponse(token = token, user = UserResponse.from(user))
    }
}
