package com.aladin.webhook.exception

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {
    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(MissingRequestHeaderException::class)
    fun handleMissingRequestHeader(e: MissingRequestHeaderException): ResponseEntity<ErrorResponse> {
        logger.warn("Missing required header: {}", e.headerName)
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("MISSING_HEADER", "Required header '${e.headerName}' is missing"))
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResourceFound(e: NoResourceFoundException): ResponseEntity<ErrorResponse> {
        // favicon.ico 등 정적 리소스 요청은 조용히 404 반환
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("NOT_FOUND", "Resource not found: ${e.resourcePath}"))
    }

    @ExceptionHandler(InvalidSignatureException::class)
    fun handleInvalidSignature(e: InvalidSignatureException): ResponseEntity<ErrorResponse> {
        logger.warn("Invalid signature: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse("INVALID_SIGNATURE", e.message ?: "Invalid signature"))
    }

    @ExceptionHandler(EventNotFoundException::class)
    fun handleEventNotFound(e: EventNotFoundException): ResponseEntity<ErrorResponse> {
        logger.warn("Event not found: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("EVENT_NOT_FOUND", e.message ?: "Event not found"))
    }

    @ExceptionHandler(AccountNotFoundException::class)
    fun handleAccountNotFound(e: AccountNotFoundException): ResponseEntity<ErrorResponse> {
        logger.warn("Account not found: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("ACCOUNT_NOT_FOUND", e.message ?: "Account not found"))
    }

    @ExceptionHandler(DuplicateEventException::class)
    fun handleDuplicateEvent(e: DuplicateEventException): ResponseEntity<ErrorResponse> {
        logger.info("Duplicate event: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(ErrorResponse("DUPLICATE_EVENT", e.message ?: "Event already processed"))
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(e: Exception): ResponseEntity<ErrorResponse> {
        logger.error("Unexpected error", e)
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred"))
    }

    data class ErrorResponse(
        val code: String,
        val message: String
    )
}
