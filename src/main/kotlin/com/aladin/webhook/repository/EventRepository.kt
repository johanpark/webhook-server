package com.aladin.webhook.repository

import com.aladin.webhook.domain.Event
import com.aladin.webhook.domain.EventStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface EventRepository : JpaRepository<Event, String> {
    fun existsByEventId(eventId: String): Boolean
    fun findByStatus(status: EventStatus): List<Event>
}
