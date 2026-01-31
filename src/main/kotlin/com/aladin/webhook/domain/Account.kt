package com.aladin.webhook.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "accounts")
data class Account(
    @Id
    @Column(name = "account_key")
    val accountKey: String,

    @Column(name = "email")
    var email: String? = null,

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    var status: AccountStatus = AccountStatus.ACTIVE,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
) {
    fun updateEmail(newEmail: String) {
        this.email = newEmail
        this.updatedAt = LocalDateTime.now()
    }

    fun delete() {
        this.status = AccountStatus.DELETED
        this.updatedAt = LocalDateTime.now()
    }

    fun appleDelete() {
        this.status = AccountStatus.APPLE_DELETED
        this.updatedAt = LocalDateTime.now()
    }
}
