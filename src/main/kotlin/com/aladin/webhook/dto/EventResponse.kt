package com.aladin.webhook.dto

import com.aladin.webhook.domain.Event
import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.domain.EventType
import java.time.LocalDateTime

data class EventResponse(
    val eventId: String,
    val eventType: EventType,
    val status: EventStatus,
    val createdAt: LocalDateTime,
    val processedAt: LocalDateTime?,
    val errorMessage: String?
) {
    companion object {
        fun from(event: Event): EventResponse {
            return EventResponse(
                eventId = event.eventId,
                eventType = event.eventType,
                status = event.status,
                createdAt = event.createdAt,
                processedAt = event.processedAt,
                errorMessage = event.errorMessage
            )
        }
    }
}
