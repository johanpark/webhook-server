package com.aladin.webhook.service

import com.aladin.webhook.domain.Event
import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.domain.EventType
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EventProcessor(
    private val eventService: EventService,
    private val accountService: AccountService,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun processEvent(eventId: String) {
        val event = eventService.findById(eventId)

        try {
            logger.info("Processing event: eventId=$eventId, type=${event.eventType}")

            // 이벤트 상태를 PROCESSING으로 변경
            eventService.updateStatus(eventId, EventStatus.PROCESSING)

            // 페이로드 파싱
            val payload = objectMapper.readValue(event.payload, Map::class.java) as Map<String, Any>
            val accountKey = payload["accountKey"] as? String
                ?: throw IllegalArgumentException("accountKey is required in payload")

            // 이벤트 타입에 따른 처리
            when (event.eventType) {
                EventType.EMAIL_FORWARDING_CHANGED -> handleEmailForwardingChanged(accountKey, payload)
                EventType.ACCOUNT_DELETED -> handleAccountDeleted(accountKey)
                EventType.APPLE_ACCOUNT_DELETED -> handleAppleAccountDeleted(accountKey)
            }

            // 이벤트 완료 처리
            eventService.updateStatus(eventId, EventStatus.DONE)
            logger.info("Event processed successfully: eventId=$eventId")

        } catch (e: Exception) {
            logger.error("Failed to process event: eventId=$eventId", e)
            eventService.updateStatus(eventId, EventStatus.FAILED, e.message)
            // 예외를 던지지 않음 - 이미 이벤트 상태를 FAILED로 저장했음
        }
    }

    private fun handleEmailForwardingChanged(accountKey: String, payload: Map<String, Any>) {
        val data = payload["data"] as? Map<String, Any>
            ?: throw IllegalArgumentException("data is required for EMAIL_FORWARDING_CHANGED")

        val email = data["email"] as? String
            ?: throw IllegalArgumentException("email is required in data")

        logger.info("Updating email for account: $accountKey to $email")
        accountService.updateEmail(accountKey, email)
    }

    private fun handleAccountDeleted(accountKey: String) {
        logger.info("Deleting account: $accountKey")
        accountService.deleteAccount(accountKey)
    }

    private fun handleAppleAccountDeleted(accountKey: String) {
        logger.info("Apple deleting account: $accountKey")
        accountService.appleDeleteAccount(accountKey)
    }
}
