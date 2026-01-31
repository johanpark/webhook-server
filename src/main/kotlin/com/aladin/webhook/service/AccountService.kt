package com.aladin.webhook.service

import com.aladin.webhook.domain.Account
import com.aladin.webhook.domain.AccountStatus
import com.aladin.webhook.exception.AccountNotFoundException
import com.aladin.webhook.repository.AccountRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AccountService(
    private val accountRepository: AccountRepository
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun findOrCreateAccount(accountKey: String): Account {
        return accountRepository.findById(accountKey).orElseGet {
            logger.info("Creating new account: $accountKey")
            accountRepository.save(Account(accountKey = accountKey))
        }
    }

    @Transactional(readOnly = true)
    fun findById(accountKey: String): Account {
        return accountRepository.findById(accountKey)
            .orElseThrow { AccountNotFoundException(accountKey) }
    }

    @Transactional
    fun updateEmail(accountKey: String, email: String): Account {
        logger.info("Updating email for account: $accountKey")
        val account = findOrCreateAccount(accountKey)
        account.updateEmail(email)
        return accountRepository.save(account)
    }

    @Transactional
    fun deleteAccount(accountKey: String): Account {
        logger.info("Deleting account: $accountKey")
        val account = findOrCreateAccount(accountKey)
        account.delete()
        return accountRepository.save(account)
    }

    @Transactional
    fun appleDeleteAccount(accountKey: String): Account {
        logger.info("Apple deleting account: $accountKey")
        val account = findOrCreateAccount(accountKey)
        account.appleDelete()
        return accountRepository.save(account)
    }
}
