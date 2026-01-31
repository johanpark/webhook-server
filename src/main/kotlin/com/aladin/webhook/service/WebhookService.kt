package com.aladin.webhook.service

import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.dto.WebhookRequest
import com.aladin.webhook.dto.WebhookResponse
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class WebhookService(
    private val eventService: EventService,
    private val eventProcessor: EventProcessor,
    private val signatureValidator: SignatureValidator,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun handleWebhook(
        eventId: String,
        signature: String,
        request: WebhookRequest
    ): WebhookResponse {
        logger.info("Handling webhook: eventId=$eventId, eventType=${request.eventType}")

        // 1. 서명 검증
        val payload = convertRequestToJson(request)
        signatureValidator.validate(payload, signature)

        // 2. Idempotency 체크
        if (eventService.existsByEventId(eventId)) {
            val existingEvent = eventService.findById(eventId)
            logger.info("Event already exists: eventId=$eventId, status=${existingEvent.status}")

            return when (existingEvent.status) {
                EventStatus.DONE -> WebhookResponse(
                    eventId = eventId,
                    status = EventStatus.DONE,
                    message = "Event already processed"
                )
                EventStatus.PROCESSING -> WebhookResponse(
                    eventId = eventId,
                    status = EventStatus.PROCESSING,
                    message = "Event is being processed"
                )
                EventStatus.FAILED -> WebhookResponse(
                    eventId = eventId,
                    status = EventStatus.FAILED,
                    message = "Event processing failed: ${existingEvent.errorMessage}"
                )
                EventStatus.RECEIVED -> WebhookResponse(
                    eventId = eventId,
                    status = EventStatus.RECEIVED,
                    message = "Event received and pending processing"
                )
            }
        }

        // 3. 이벤트 저장
        val event = eventService.createEvent(eventId, request.eventType, request)

        // 4. 즉시 처리 (요구사항에 따라 비동기로 변경 가능)
        try {
            eventProcessor.processEvent(eventId)
        } catch (e: Exception) {
            logger.error("Failed to process event immediately: eventId=$eventId", e)
            // 처리 실패해도 이벤트는 저장됨
        }

        val updatedEvent = eventService.findById(eventId)
        return WebhookResponse(
            eventId = eventId,
            status = updatedEvent.status,
            message = when (updatedEvent.status) {
                EventStatus.DONE -> "Event processed successfully"
                EventStatus.FAILED -> "Event processing failed: ${updatedEvent.errorMessage}"
                EventStatus.PROCESSING -> "Event is being processed"
                EventStatus.RECEIVED -> "Event received"
            }
        )
    }

    private fun convertRequestToJson(request: WebhookRequest): String {
        return objectMapper.writeValueAsString(request)
    }
}
