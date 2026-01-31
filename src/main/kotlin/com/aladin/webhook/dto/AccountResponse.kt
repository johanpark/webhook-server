package com.aladin.webhook.dto

import com.aladin.webhook.domain.Account
import com.aladin.webhook.domain.AccountStatus
import java.time.LocalDateTime

data class AccountResponse(
    val accountKey: String,
    val email: String?,
    val status: AccountStatus,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(account: Account): AccountResponse {
            return AccountResponse(
                accountKey = account.accountKey,
                email = account.email,
                status = account.status,
                createdAt = account.createdAt,
                updatedAt = account.updatedAt
            )
        }
    }
}
