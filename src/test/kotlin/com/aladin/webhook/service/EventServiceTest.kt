package com.aladin.webhook.service

import com.aladin.webhook.domain.Event
import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.domain.EventType
import com.aladin.webhook.exception.EventNotFoundException
import com.aladin.webhook.repository.EventRepository
import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*

class EventServiceTest {

    private lateinit var eventRepository: EventRepository
    private lateinit var objectMapper: ObjectMapper
    private lateinit var eventService: EventService

    @BeforeEach
    fun setup() {
        eventRepository = mockk()
        objectMapper = ObjectMapper()
        eventService = EventService(eventRepository, objectMapper)
    }

    @Test
    fun `이벤트 생성 성공`() {
        // given
        val eventId = "event-123"
        val eventType = EventType.EMAIL_FORWARDING_CHANGED
        val payload = mapOf("accountKey" to "user123", "data" to mapOf("email" to "test@example.com"))

        every { eventRepository.save(any()) } answers { firstArg() }

        // when
        val event = eventService.createEvent(eventId, eventType, payload)

        // then
        assertEquals(eventId, event.eventId)
        assertEquals(eventType, event.eventType)
        assertEquals(EventStatus.RECEIVED, event.status)
        verify { eventRepository.save(any()) }
    }

    @Test
    fun `이벤트 존재 여부 확인`() {
        // given
        val eventId = "event-123"
        every { eventRepository.existsByEventId(eventId) } returns true

        // when
        val exists = eventService.existsByEventId(eventId)

        // then
        assertTrue(exists)
        verify { eventRepository.existsByEventId(eventId) }
    }

    @Test
    fun `이벤트 조회 성공`() {
        // given
        val eventId = "event-123"
        val event = Event(
            eventId = eventId,
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            payload = """{"test":"data"}""",
            status = EventStatus.RECEIVED
        )
        every { eventRepository.findById(eventId) } returns Optional.of(event)

        // when
        val found = eventService.findById(eventId)

        // then
        assertEquals(eventId, found.eventId)
        verify { eventRepository.findById(eventId) }
    }

    @Test
    fun `이벤트 조회 실패 - 존재하지 않는 이벤트`() {
        // given
        val eventId = "non-existent"
        every { eventRepository.findById(eventId) } returns Optional.empty()

        // when & then
        assertThrows<EventNotFoundException> {
            eventService.findById(eventId)
        }
    }

    @Test
    fun `이벤트 상태 업데이트 - PROCESSING`() {
        // given
        val eventId = "event-123"
        val event = Event(
            eventId = eventId,
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            payload = """{"test":"data"}""",
            status = EventStatus.RECEIVED
        )
        every { eventRepository.findById(eventId) } returns Optional.of(event)
        every { eventRepository.save(any()) } answers { firstArg() }

        // when
        val updated = eventService.updateStatus(eventId, EventStatus.PROCESSING)

        // then
        assertEquals(EventStatus.PROCESSING, updated.status)
        verify { eventRepository.save(any()) }
    }

    @Test
    fun `이벤트 상태 업데이트 - DONE`() {
        // given
        val eventId = "event-123"
        val event = Event(
            eventId = eventId,
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            payload = """{"test":"data"}""",
            status = EventStatus.PROCESSING
        )
        every { eventRepository.findById(eventId) } returns Optional.of(event)
        every { eventRepository.save(any()) } answers { firstArg() }

        // when
        val updated = eventService.updateStatus(eventId, EventStatus.DONE)

        // then
        assertEquals(EventStatus.DONE, updated.status)
        assertNotNull(updated.processedAt)
        verify { eventRepository.save(any()) }
    }

    @Test
    fun `이벤트 상태 업데이트 - FAILED`() {
        // given
        val eventId = "event-123"
        val errorMessage = "Processing failed"
        val event = Event(
            eventId = eventId,
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            payload = """{"test":"data"}""",
            status = EventStatus.PROCESSING
        )
        every { eventRepository.findById(eventId) } returns Optional.of(event)
        every { eventRepository.save(any()) } answers { firstArg() }

        // when
        val updated = eventService.updateStatus(eventId, EventStatus.FAILED, errorMessage)

        // then
        assertEquals(EventStatus.FAILED, updated.status)
        assertEquals(errorMessage, updated.errorMessage)
        assertNotNull(updated.processedAt)
        verify { eventRepository.save(any()) }
    }
}
