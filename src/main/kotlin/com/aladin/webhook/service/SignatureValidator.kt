package com.aladin.webhook.service

import com.aladin.webhook.exception.InvalidSignatureException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Service
class SignatureValidator(
    @Value("\${webhook.secret}")
    private val webhookSecret: String
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun validate(payload: String, signature: String) {
        val expectedSignature = generateSignature(payload)

        if (!signature.equals(expectedSignature, ignoreCase = true)) {
            logger.warn("Signature validation failed. Expected: $expectedSignature, Got: $signature")
            throw InvalidSignatureException("Invalid signature")
        }

        logger.debug("Signature validation successful")
    }

    fun generateSignature(payload: String): String {
        val algorithm = "HmacSHA256"
        val mac = Mac.getInstance(algorithm)
        val secretKeySpec = SecretKeySpec(webhookSecret.toByteArray(), algorithm)
        mac.init(secretKeySpec)

        val hash = mac.doFinal(payload.toByteArray())
        return Base64.getEncoder().encodeToString(hash)
    }
}
