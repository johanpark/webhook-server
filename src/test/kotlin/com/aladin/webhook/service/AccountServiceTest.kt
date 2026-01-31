package com.aladin.webhook.service

import com.aladin.webhook.domain.Account
import com.aladin.webhook.domain.AccountStatus
import com.aladin.webhook.exception.AccountNotFoundException
import com.aladin.webhook.repository.AccountRepository
import io.mockk.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*

class AccountServiceTest {

    private lateinit var accountRepository: AccountRepository
    private lateinit var accountService: AccountService

    @BeforeEach
    fun setup() {
        accountRepository = mockk()
        accountService = AccountService(accountRepository)
    }

    @Test
    fun `계정 조회 성공`() {
        // given
        val accountKey = "user123"
        val account = Account(accountKey = accountKey, email = "test@example.com", status = AccountStatus.ACTIVE)
        every { accountRepository.findById(accountKey) } returns Optional.of(account)

        // when
        val found = accountService.findById(accountKey)

        // then
        assertEquals(accountKey, found.accountKey)
        assertEquals("test@example.com", found.email)
        verify { accountRepository.findById(accountKey) }
    }

    @Test
    fun `계정 조회 실패 - 존재하지 않는 계정`() {
        // given
        val accountKey = "non-existent"
        every { accountRepository.findById(accountKey) } returns Optional.empty()

        // when & then
        assertThrows<AccountNotFoundException> {
            accountService.findById(accountKey)
        }
    }

    @Test
    fun `계정 생성 - 존재하지 않는 경우`() {
        // given
        val accountKey = "user123"
        every { accountRepository.findById(accountKey) } returns Optional.empty()
        every { accountRepository.save(any()) } answers { firstArg() }

        // when
        val account = accountService.findOrCreateAccount(accountKey)

        // then
        assertEquals(accountKey, account.accountKey)
        assertEquals(AccountStatus.ACTIVE, account.status)
        verify { accountRepository.save(any()) }
    }

    @Test
    fun `이메일 업데이트`() {
        // given
        val accountKey = "user123"
        val newEmail = "new@example.com"
        val account = Account(accountKey = accountKey, status = AccountStatus.ACTIVE)
        every { accountRepository.findById(accountKey) } returns Optional.of(account)
        every { accountRepository.save(any()) } answers { firstArg() }

        // when
        val updated = accountService.updateEmail(accountKey, newEmail)

        // then
        assertEquals(newEmail, updated.email)
        verify { accountRepository.save(any()) }
    }

    @Test
    fun `계정 삭제`() {
        // given
        val accountKey = "user123"
        val account = Account(accountKey = accountKey, status = AccountStatus.ACTIVE)
        every { accountRepository.findById(accountKey) } returns Optional.of(account)
        every { accountRepository.save(any()) } answers { firstArg() }

        // when
        val deleted = accountService.deleteAccount(accountKey)

        // then
        assertEquals(AccountStatus.DELETED, deleted.status)
        verify { accountRepository.save(any()) }
    }

    @Test
    fun `Apple 계정 삭제`() {
        // given
        val accountKey = "user123"
        val account = Account(accountKey = accountKey, status = AccountStatus.ACTIVE)
        every { accountRepository.findById(accountKey) } returns Optional.of(account)
        every { accountRepository.save(any()) } answers { firstArg() }

        // when
        val deleted = accountService.appleDeleteAccount(accountKey)

        // then
        assertEquals(AccountStatus.APPLE_DELETED, deleted.status)
        verify { accountRepository.save(any()) }
    }
}
