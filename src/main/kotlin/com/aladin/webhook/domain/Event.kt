package com.aladin.webhook.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "events")
data class Event(
    @Id
    @Column(name = "event_id")
    val eventId: String,

    @Column(name = "event_type", nullable = false)
    @Enumerated(EnumType.STRING)
    val eventType: EventType,

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    val payload: String,

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    var status: EventStatus = EventStatus.RECEIVED,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "processed_at")
    var processedAt: LocalDateTime? = null,

    @Column(name = "error_message", columnDefinition = "TEXT")
    var errorMessage: String? = null
) {
    fun markAsProcessing() {
        this.status = EventStatus.PROCESSING
    }

    fun markAsCompleted() {
        this.status = EventStatus.DONE
        this.processedAt = LocalDateTime.now()
    }

    fun markAsFailed(errorMessage: String) {
        this.status = EventStatus.FAILED
        this.processedAt = LocalDateTime.now()
        this.errorMessage = errorMessage
    }
}
