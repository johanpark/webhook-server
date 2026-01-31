package com.aladin.webhook.service

import com.aladin.webhook.exception.InvalidSignatureException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SignatureValidatorTest {

    private val webhookSecret = "test-secret-key"
    private val validator = SignatureValidator(webhookSecret)

    @Test
    fun `서명 검증 성공`() {
        // given
        val payload = """{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user123"}"""
        val signature = validator.generateSignature(payload)

        // when & then
        assertDoesNotThrow {
            validator.validate(payload, signature)
        }
    }

    @Test
    fun `서명 검증 실패 - 잘못된 서명`() {
        // given
        val payload = """{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user123"}"""
        val invalidSignature = "invalid-signature"

        // when & then
        assertThrows<InvalidSignatureException> {
            validator.validate(payload, invalidSignature)
        }
    }

    @Test
    fun `서명 검증 실패 - 변조된 페이로드`() {
        // given
        val originalPayload = """{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user123"}"""
        val signature = validator.generateSignature(originalPayload)
        val tamperedPayload = """{"eventType":"ACCOUNT_DELETED","accountKey":"user123"}"""

        // when & then
        assertThrows<InvalidSignatureException> {
            validator.validate(tamperedPayload, signature)
        }
    }

    @Test
    fun `동일한 페이로드는 동일한 서명 생성`() {
        // given
        val payload = """{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user123"}"""

        // when
        val signature1 = validator.generateSignature(payload)
        val signature2 = validator.generateSignature(payload)

        // then
        assertEquals(signature1, signature2)
    }
}
