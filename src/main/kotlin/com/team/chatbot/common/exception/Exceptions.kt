package com.team.chatbot.common.exception

import org.springframework.http.HttpStatus

enum class ErrorCode(val status: HttpStatus, val message: String) {
    // 인증
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 존재하는 이메일입니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),

    // 공통
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 접근할 수 있습니다."),

    // 대화/스레드
    THREAD_NOT_FOUND(HttpStatus.NOT_FOUND, "스레드를 찾을 수 없습니다."),
    THREAD_DELETE_FORBIDDEN(HttpStatus.FORBIDDEN, "자신의 스레드만 삭제할 수 있습니다."),

    // 피드백
    CHAT_NOT_FOUND(HttpStatus.NOT_FOUND, "대화를 찾을 수 없습니다."),
    FEEDBACK_NOT_FOUND(HttpStatus.NOT_FOUND, "피드백을 찾을 수 없습니다."),
    FEEDBACK_OWN_CHAT_ONLY(HttpStatus.FORBIDDEN, "자신의 대화에만 피드백을 생성할 수 있습니다."),
    FEEDBACK_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 해당 대화에 피드백을 생성했습니다."),
    FEEDBACK_UPDATE_ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 피드백 상태를 변경할 수 있습니다."),
    INVALID_FEEDBACK_STATUS(HttpStatus.BAD_REQUEST, "유효하지 않은 피드백 상태입니다."),

    // AI
    AI_EMPTY_RESPONSE(HttpStatus.INTERNAL_SERVER_ERROR, "AI 응답이 비어있습니다.");
}

class ApiException(
    val errorCode: ErrorCode
) : RuntimeException(errorCode.message) {
    val status: HttpStatus get() = errorCode.status
}
