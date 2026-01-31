package com.aladin.webhook.service

import com.aladin.webhook.domain.Event
import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.domain.EventType
import com.aladin.webhook.exception.EventNotFoundException
import com.aladin.webhook.repository.EventRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EventService(
    private val eventRepository: EventRepository,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun createEvent(eventId: String, eventType: EventType, payload: Any): Event {
        logger.info("Creating event: eventId=$eventId, eventType=$eventType")

        val payloadJson = objectMapper.writeValueAsString(payload)
        val event = Event(
            eventId = eventId,
            eventType = eventType,
            payload = payloadJson,
            status = EventStatus.RECEIVED
        )

        return eventRepository.save(event)
    }

    @Transactional(readOnly = true)
    fun existsByEventId(eventId: String): Boolean {
        return eventRepository.existsByEventId(eventId)
    }

    @Transactional(readOnly = true)
    fun findById(eventId: String): Event {
        return eventRepository.findById(eventId)
            .orElseThrow { EventNotFoundException(eventId) }
    }

    @Transactional
    fun updateStatus(eventId: String, status: EventStatus, errorMessage: String? = null): Event {
        val event = findById(eventId)

        when (status) {
            EventStatus.PROCESSING -> event.markAsProcessing()
            EventStatus.DONE -> event.markAsCompleted()
            EventStatus.FAILED -> event.markAsFailed(errorMessage ?: "Unknown error")
            EventStatus.RECEIVED -> {} // No-op
        }

        return eventRepository.save(event)
    }

    @Transactional(readOnly = true)
    fun findPendingEvents(): List<Event> {
        return eventRepository.findByStatus(EventStatus.RECEIVED)
    }
}
