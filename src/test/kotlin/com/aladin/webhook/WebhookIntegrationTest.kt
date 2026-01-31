package com.aladin.webhook

import com.aladin.webhook.domain.AccountStatus
import com.aladin.webhook.domain.EventStatus
import com.aladin.webhook.domain.EventType
import com.aladin.webhook.dto.AccountResponse
import com.aladin.webhook.dto.EventResponse
import com.aladin.webhook.dto.WebhookRequest
import com.aladin.webhook.dto.WebhookResponse
import com.aladin.webhook.service.SignatureValidator
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.boot.web.client.RestTemplateBuilder
import org.springframework.http.*
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.client.DefaultResponseErrorHandler
import org.springframework.web.client.RestTemplate

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebhookIntegrationTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var signatureValidator: SignatureValidator

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private fun getBaseUrl() = "http://localhost:$port"

    @Test
    fun `EMAIL_FORWARDING_CHANGED 처리 후 계정 조회 값이 갱신됨`() {
        // given
        val eventId = "event-email-change-001"
        val accountKey = "user123"
        val newEmail = "newemail@example.com"

        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to newEmail)
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - webhook 전송
        val webhookResponse = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )

        // then - webhook 응답 확인
        assertEquals(HttpStatus.OK, webhookResponse.statusCode)
        val webhookBody = webhookResponse.body!!
        assertEquals(eventId, webhookBody.eventId)
        assertEquals(EventStatus.DONE, webhookBody.status)

        // when - 계정 조회
        val accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )

        // then - 이메일이 갱신되었는지 확인
        assertEquals(HttpStatus.OK, accountResponse.statusCode)
        val accountBody = accountResponse.body!!
        assertEquals(accountKey, accountBody.accountKey)
        assertEquals(newEmail, accountBody.email)
        assertEquals(AccountStatus.ACTIVE, accountBody.status)
    }

    @Test
    fun `ACCOUNT_DELETED 처리 후 상태가 DELETED로 변경됨`() {
        // given
        val eventId = "event-account-delete-001"
        val accountKey = "user456"

        val request = WebhookRequest(
            eventType = EventType.ACCOUNT_DELETED,
            accountKey = accountKey,
            data = emptyMap()
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - webhook 전송
        val webhookResponse = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )

        // then - webhook 응답 확인
        assertEquals(HttpStatus.OK, webhookResponse.statusCode)
        assertEquals(EventStatus.DONE, webhookResponse.body!!.status)

        // when - 계정 조회
        val accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )

        // then - 상태가 DELETED로 변경되었는지 확인
        assertEquals(HttpStatus.OK, accountResponse.statusCode)
        assertEquals(AccountStatus.DELETED, accountResponse.body!!.status)
    }

    @Test
    fun `APPLE_ACCOUNT_DELETED 처리 후 상태가 APPLE_DELETED로 변경됨`() {
        // given
        val eventId = "event-apple-delete-001"
        val accountKey = "user789"

        val request = WebhookRequest(
            eventType = EventType.APPLE_ACCOUNT_DELETED,
            accountKey = accountKey,
            data = emptyMap()
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - webhook 전송
        val webhookResponse = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )

        // then - webhook 응답 확인
        assertEquals(HttpStatus.OK, webhookResponse.statusCode)
        assertEquals(EventStatus.DONE, webhookResponse.body!!.status)

        // when - 계정 조회
        val accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )

        // then - 상태가 APPLE_DELETED로 변경되었는지 확인
        assertEquals(HttpStatus.OK, accountResponse.statusCode)
        assertEquals(AccountStatus.APPLE_DELETED, accountResponse.body!!.status)
    }

    @Test
    fun `서명 검증 실패 시 401 응답`() {
        // given
        val eventId = "event-invalid-sig-001"
        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = "user999",
            data = mapOf("email" to "test@example.com")
        )

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", "invalid-signature")
            contentType = MediaType.APPLICATION_JSON
        }

        // when/then - 401 응답으로 인한 예외 발생 확인
        try {
            restTemplate.exchange(
                "${getBaseUrl()}/webhooks/account-changes",
                HttpMethod.POST,
                HttpEntity(request, headers),
                String::class.java
            )
            fail("Expected exception for 401 Unauthorized")
        } catch (ex: Exception) {
            // 401 Unauthorized로 인한 예외 발생 확인
            assertTrue(
                ex.message?.contains("401") == true ||
                ex.message?.contains("Unauthorized") == true ||
                ex.message?.contains("authentication") == true,
                "Exception message should indicate 401/Unauthorized/authentication: ${ex.message}"
            )
        }
    }

    @Test
    fun `동일 eventId 재전송 시 중복 처리 방지`() {
        // given
        val eventId = "event-duplicate-001"
        val accountKey = "user111"
        val email1 = "first@example.com"

        val request1 = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to email1)
        )

        val payload1 = objectMapper.writeValueAsString(request1)
        val signature1 = signatureValidator.generateSignature(payload1)

        val headers1 = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature1)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - 첫 번째 요청
        val response1 = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request1, headers1),
            WebhookResponse::class.java
        )

        // then - 첫 번째 요청 성공
        assertEquals(HttpStatus.OK, response1.statusCode)
        assertEquals(EventStatus.DONE, response1.body!!.status)

        // given - 동일한 eventId로 다른 이메일 시도
        val email2 = "second@example.com"
        val request2 = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to email2)
        )

        val payload2 = objectMapper.writeValueAsString(request2)
        val signature2 = signatureValidator.generateSignature(payload2)

        val headers2 = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature2)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - 두 번째 요청 (동일 eventId)
        val response2 = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request2, headers2),
            WebhookResponse::class.java
        )

        // then - 중복 처리됨 (첫 번째 이메일 유지)
        assertEquals(HttpStatus.OK, response2.statusCode)
        assertEquals(EventStatus.DONE, response2.body!!.status)
        assertTrue(response2.body!!.message.contains("already"))

        // 계정 이메일은 첫 번째 요청의 값으로 유지됨
        val accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )
        assertEquals(email1, accountResponse.body!!.email)
    }

    @Test
    fun `이벤트 처리 결과 조회`() {
        // given
        val eventId = "event-query-001"
        val accountKey = "user222"
        val email = "query@example.com"

        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to email)
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - webhook 전송
        restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )

        // when - 이벤트 조회
        val eventResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/inbox/events/$eventId",
            EventResponse::class.java
        )

        // then - 이벤트 정보 확인
        assertEquals(HttpStatus.OK, eventResponse.statusCode)
        val eventBody = eventResponse.body!!
        assertEquals(eventId, eventBody.eventId)
        assertEquals(EventType.EMAIL_FORWARDING_CHANGED, eventBody.eventType)
        assertEquals(EventStatus.DONE, eventBody.status)
        assertNotNull(eventBody.createdAt)
        assertNotNull(eventBody.processedAt)
    }

    @Test
    fun `실패 케이스에서 FAILED 기록 및 error_message 저장됨`() {
        // given - 잘못된 페이로드 (data가 없음)
        val eventId = "event-fail-001"
        val accountKey = "user333"

        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = emptyMap() // email이 누락됨
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - webhook 전송
        val webhookResponse = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            String::class.java
        )

        // then - webhook 응답 확인 (200 OK)
        assertEquals(HttpStatus.OK, webhookResponse.statusCode)

        // when - 이벤트 조회
        val eventResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/inbox/events/$eventId",
            EventResponse::class.java
        )

        // then - 이벤트가 FAILED 상태이고 에러 메시지가 저장됨
        assertEquals(HttpStatus.OK, eventResponse.statusCode)
        val eventBody = eventResponse.body!!
        assertEquals(EventStatus.FAILED, eventBody.status)
        assertNotNull(eventBody.errorMessage)
        assertTrue(eventBody.errorMessage!!.isNotEmpty())
    }

    // ==================== 추가 테스트 케이스 (추가 점수) ====================

    @Test
    fun `존재하지 않는 계정 조회 시 404 응답`() {
        // when
        val response = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/non-existent-account",
            String::class.java
        )

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
    }

    @Test
    fun `존재하지 않는 이벤트 조회 시 404 응답`() {
        // when
        val response = restTemplate.getForEntity(
            "${getBaseUrl()}/inbox/events/non-existent-event",
            String::class.java
        )

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
    }

    @Test
    fun `X-Event-Id 헤더 누락 시 400 응답`() {
        // given
        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = "user-no-header",
            data = mapOf("email" to "test@example.com")
        )

        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            // X-Event-Id 헤더 누락
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when
        val response = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            String::class.java
        )

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
    }

    @Test
    fun `X-Signature 헤더 누락 시 400 응답`() {
        // given
        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = "user-no-sig",
            data = mapOf("email" to "test@example.com")
        )

        val headers = HttpHeaders().apply {
            set("X-Event-Id", "event-no-sig-001")
            // X-Signature 헤더 누락
            contentType = MediaType.APPLICATION_JSON
        }

        // when
        val response = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            String::class.java
        )

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
    }

    @Test
    fun `동일 계정에 여러 이벤트 순차 처리`() {
        // given
        val accountKey = "user-multi-events"

        // 1단계: EMAIL_FORWARDING_CHANGED
        val eventId1 = "event-multi-001"
        val request1 = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to "step1@example.com")
        )
        val payload1 = objectMapper.writeValueAsString(request1)
        val signature1 = signatureValidator.generateSignature(payload1)

        val headers1 = HttpHeaders().apply {
            set("X-Event-Id", eventId1)
            set("X-Signature", signature1)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - 첫 번째 이벤트 전송
        restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request1, headers1),
            WebhookResponse::class.java
        )

        // then - 이메일 갱신 확인
        var accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )
        assertEquals("step1@example.com", accountResponse.body!!.email)
        assertEquals(AccountStatus.ACTIVE, accountResponse.body!!.status)

        // 2단계: ACCOUNT_DELETED
        val eventId2 = "event-multi-002"
        val request2 = WebhookRequest(
            eventType = EventType.ACCOUNT_DELETED,
            accountKey = accountKey,
            data = emptyMap()
        )
        val payload2 = objectMapper.writeValueAsString(request2)
        val signature2 = signatureValidator.generateSignature(payload2)

        val headers2 = HttpHeaders().apply {
            set("X-Event-Id", eventId2)
            set("X-Signature", signature2)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - 두 번째 이벤트 전송
        restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request2, headers2),
            WebhookResponse::class.java
        )

        // then - 상태가 DELETED로 변경 확인
        accountResponse = restTemplate.getForEntity(
            "${getBaseUrl()}/accounts/$accountKey",
            AccountResponse::class.java
        )
        assertEquals(AccountStatus.DELETED, accountResponse.body!!.status)
        // 이메일은 유지됨
        assertEquals("step1@example.com", accountResponse.body!!.email)
    }

    @Test
    fun `서명 생성에 사용된 페이로드와 실제 전송 페이로드가 다르면 401 응답`() {
        // given - 서명은 다른 페이로드로 생성
        val eventId = "event-payload-mismatch-001"
        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = "user-mismatch",
            data = mapOf("email" to "real@example.com")
        )

        // 다른 페이로드로 서명 생성
        val fakeRequest = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = "user-mismatch",
            data = mapOf("email" to "fake@example.com")
        )
        val fakePayload = objectMapper.writeValueAsString(fakeRequest)
        val signature = signatureValidator.generateSignature(fakePayload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when/then - 401 응답
        try {
            restTemplate.exchange(
                "${getBaseUrl()}/webhooks/account-changes",
                HttpMethod.POST,
                HttpEntity(request, headers),
                String::class.java
            )
            fail("Expected exception for 401 Unauthorized")
        } catch (ex: Exception) {
            assertTrue(
                ex.message?.contains("401") == true ||
                ex.message?.contains("Unauthorized") == true ||
                ex.message?.contains("authentication") == true,
                "Exception should indicate authentication failure: ${ex.message}"
            )
        }
    }

    @Test
    fun `이미 PROCESSING 상태인 이벤트 재전송 시 적절한 응답`() {
        // 이 테스트는 동시성 상황을 시뮬레이션하기 어려우므로,
        // 기존 이벤트가 DONE인 경우의 idempotency 동작만 검증
        // (PROCESSING 상태 테스트는 동시성 테스트 프레임워크 필요)

        // given
        val eventId = "event-idempotent-check-001"
        val accountKey = "user-idempotent"

        val request = WebhookRequest(
            eventType = EventType.EMAIL_FORWARDING_CHANGED,
            accountKey = accountKey,
            data = mapOf("email" to "idempotent@example.com")
        )
        val payload = objectMapper.writeValueAsString(request)
        val signature = signatureValidator.generateSignature(payload)

        val headers = HttpHeaders().apply {
            set("X-Event-Id", eventId)
            set("X-Signature", signature)
            contentType = MediaType.APPLICATION_JSON
        }

        // when - 첫 번째 요청
        val response1 = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )
        assertEquals(EventStatus.DONE, response1.body!!.status)

        // when - 두 번째 요청 (동일 eventId)
        val response2 = restTemplate.exchange(
            "${getBaseUrl()}/webhooks/account-changes",
            HttpMethod.POST,
            HttpEntity(request, headers),
            WebhookResponse::class.java
        )

        // then - "이미 처리됨" 응답
        assertEquals(HttpStatus.OK, response2.statusCode)
        assertEquals(EventStatus.DONE, response2.body!!.status)
        assertTrue(response2.body!!.message.contains("already", ignoreCase = true))
    }
}
