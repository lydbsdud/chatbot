package com.team.chatbot.domain.report.dto

data class ActivityResponse(
    val signupCount: Long,
    val loginCount: Long,
    val chatCount: Long
)
