package com.aladin.webhook.controller

import com.aladin.webhook.dto.EventResponse
import com.aladin.webhook.service.EventService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/inbox/events")
class EventController(
    private val eventService: EventService
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @GetMapping("/{eventId}")
    fun getEvent(@PathVariable eventId: String): ResponseEntity<EventResponse> {
        logger.info("Getting event: $eventId")

        val event = eventService.findById(eventId)
        val response = EventResponse.from(event)

        return ResponseEntity.ok(response)
    }
}
