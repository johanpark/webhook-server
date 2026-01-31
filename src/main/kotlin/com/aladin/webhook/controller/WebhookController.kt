package com.aladin.webhook.controller

import com.aladin.webhook.dto.WebhookRequest
import com.aladin.webhook.dto.WebhookResponse
import com.aladin.webhook.service.WebhookService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/webhooks")
class WebhookController(
    private val webhookService: WebhookService
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @PostMapping("/account-changes")
    fun handleAccountChanges(
        @RequestHeader("X-Event-Id") eventId: String,
        @RequestHeader("X-Signature") signature: String,
        @RequestBody request: WebhookRequest
    ): ResponseEntity<WebhookResponse> {
        logger.info("Received webhook: eventId=$eventId, eventType=${request.eventType}")

        val response = webhookService.handleWebhook(eventId, signature, request)

        return ResponseEntity.ok(response)
    }
}
