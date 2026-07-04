package com.team.chatbot.domain.report.controller

import com.team.chatbot.common.exception.ForbiddenException
import com.team.chatbot.domain.report.dto.ActivityResponse
import com.team.chatbot.domain.report.service.ReportService
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/reports")
class ReportController(private val reportService: ReportService) {

    @GetMapping("/activity")
    fun getActivity(authentication: Authentication): ActivityResponse {
        requireAdmin(authentication)
        return reportService.getActivity()
    }

    @GetMapping("/csv")
    fun getCsvReport(authentication: Authentication): ResponseEntity<ByteArray> {
        requireAdmin(authentication)
        val csv = reportService.generateCsvReport()
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, "text/csv")
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=report.csv")
            .body(csv.toByteArray())
    }

    private fun requireAdmin(authentication: Authentication) {
        val role = authentication.authorities.first().authority?.removePrefix("ROLE_") ?: "MEMBER"
        if (role != "ADMIN") {
            throw ForbiddenException("관리자만 접근할 수 있습니다.")
        }
    }
}
