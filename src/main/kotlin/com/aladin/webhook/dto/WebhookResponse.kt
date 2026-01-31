package com.aladin.webhook.dto

import com.aladin.webhook.domain.EventStatus

data class WebhookResponse(
    val eventId: String,
    val status: EventStatus,
    val message: String
)
