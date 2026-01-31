package com.aladin.webhook.exception

class InvalidSignatureException(message: String) : RuntimeException(message)

class EventNotFoundException(eventId: String) : RuntimeException("Event not found: $eventId")

class AccountNotFoundException(accountKey: String) : RuntimeException("Account not found: $accountKey")

class DuplicateEventException(eventId: String) : RuntimeException("Event already exists: $eventId")
