package com.aladin.webhook.controller

import com.aladin.webhook.dto.AccountResponse
import com.aladin.webhook.service.AccountService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/accounts")
class AccountController(
    private val accountService: AccountService
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @GetMapping("/{accountKey}")
    fun getAccount(@PathVariable accountKey: String): ResponseEntity<AccountResponse> {
        logger.info("Getting account: $accountKey")

        val account = accountService.findById(accountKey)
        val response = AccountResponse.from(account)

        return ResponseEntity.ok(response)
    }
}
