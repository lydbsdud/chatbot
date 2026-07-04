package com.team.chatbot.domain.user.controller

import com.team.chatbot.domain.user.dto.LoginRequest
import com.team.chatbot.domain.user.dto.LoginResponse
import com.team.chatbot.domain.user.dto.SignupRequest
import com.team.chatbot.domain.user.dto.UserResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import com.team.chatbot.domain.user.service.UserService

@RestController
@RequestMapping("/api/auth")
class AuthController(private val userService: UserService) {

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    fun signup(@Valid @RequestBody request: SignupRequest): UserResponse =
        userService.signup(request)

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): LoginResponse =
        userService.login(request)
}
