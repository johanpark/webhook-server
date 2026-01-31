package com.aladin.webhook.dto

import com.aladin.webhook.domain.EventType

data class WebhookRequest(
    val eventType: EventType,
    val accountKey: String,
    val data: Map<String, Any>
)
