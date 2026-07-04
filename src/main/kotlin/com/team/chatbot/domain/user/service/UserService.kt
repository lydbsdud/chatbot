package com.team.chatbot.domain.user.service

import com.team.chatbot.common.exception.BadRequestException
import com.team.chatbot.common.exception.ConflictException
import com.team.chatbot.common.exception.UnauthorizedException
import com.team.chatbot.config.JwtProvider
import com.team.chatbot.domain.user.dto.*
import com.team.chatbot.domain.user.entity.User
import com.team.chatbot.domain.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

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
            throw ConflictException("이미 존재하는 이메일입니다.")
        }

        val user = userRepository.save(
            User(
                email = request.email,
                password = passwordEncoder.encode(request.password)!!,
                name = request.name
            )
        )

        return user.toResponse()
    }

    fun login(request: LoginRequest): LoginResponse {
        val user = userRepository.findByEmail(request.email)
            ?: throw UnauthorizedException("이메일 또는 비밀번호가 올바르지 않습니다.")

        if (!passwordEncoder.matches(request.password, user.password)) {
            throw UnauthorizedException("이메일 또는 비밀번호가 올바르지 않습니다.")
        }

        val token = jwtProvider.generateToken(user.id!!, user.email, user.role.name)
        return LoginResponse(token = token, user = user.toResponse())
    }

    private fun User.toResponse() = UserResponse(
        id = id!!,
        email = email,
        name = name,
        role = role.name,
        createdAt = createdAt
    )
}
