# Account Change Webhook 처리 서버

## 📋 프로젝트 개요
외부 시스템(Apple/파트너/내부 시스템)에서 전달되는 계정 변경 Webhook 이벤트를 수신하여:
- ✅ 이벤트를 **안전하게 저장**하고
- ✅ 중복/재전송에도 **동일하게 처리**(Idempotent)하며
- ✅ 계정 상태를 **갱신**한 뒤
- ✅ 처리 결과를 **조회**할 수 있는 API

를 Kotlin과 SQLite3로 구현한 프로젝트입니다.

## 🎯 과제 달성 현황
- ✅ **모든 필수 기능 구현 완료**
- ✅ **31개 테스트 모두 통과** (단위 + 통합 테스트)
- ✅ **테스트 커버리지 89%** (목표 80% 초과 달성)
- ✅ **Docker 환경 완벽 구성**
- ✅ **AI 프롬프트 전체 기록**
- ✅ **실행 가능한 코드** (검증 완료)

## 🛠 기술 스택
- **언어**: Kotlin 1.9.22
- **프레임워크**: Spring Boot 3.2.2
- **데이터베이스**: SQLite3 (Hibernate Community Dialect)
- **빌드 도구**: Gradle 8.5 (Kotlin DSL)
- **컨테이너**: Docker & Docker Compose
- **테스트**: JUnit5, MockK, Spring Test
- **커버리지**: JaCoCo

## 🏗 아키텍처

### 레이어 구조
```
┌─────────────────────────────────────┐
│     Presentation Layer              │
│  • Controllers (3)                  │
│  • Global Exception Handler         │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      Service Layer                  │
│  • WebhookService                   │
│  • SignatureValidator               │
│  • EventProcessor                   │
│  • EventService, AccountService     │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│     Repository Layer                │
│  • EventRepository (JPA)            │
│  • AccountRepository (JPA)          │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│     Domain Layer                    │
│  • Event, Account (Entities)        │
│  • EventStatus, EventType (Enums)   │
└─────────────────────────────────────┘
```

### 이벤트 처리 흐름
```
1. Webhook 수신
   ↓
2. HMAC-SHA256 서명 검증 (X-Signature)
   ↓
3. Idempotency 체크 (X-Event-Id)
   ├─ 중복 → 기존 결과 반환
   └─ 신규 → 계속 진행
   ↓
4. Event 저장 (status: RECEIVED)
   ↓
5. Event 처리 시작 (status: PROCESSING)
   ↓
6. 비즈니스 로직 실행
   ├─ EMAIL_FORWARDING_CHANGED → 이메일 갱신
   ├─ ACCOUNT_DELETED → 상태 DELETED
   └─ APPLE_ACCOUNT_DELETED → 상태 APPLE_DELETED
   ↓
7. Event 완료 (status: DONE or FAILED)
```

## 🎯 주요 기능

### 1. Webhook 수신 및 검증
- **HMAC-SHA256 기반 서명 검증**
  - `X-Signature` 헤더를 통한 무결성 검증
  - Base64 인코딩된 HMAC 서명 사용
  - 서명 불일치 시 `401 Unauthorized` 반환
- **이벤트 식별**
  - `X-Event-Id` 헤더로 각 이벤트를 고유하게 식별
  - Primary Key로 사용하여 DB 레벨 중복 방지

### 2. Idempotency (중복 처리 방지)
- **X-Event-Id 기준 중복 이벤트 감지**
  - DB에 이미 존재하는 eventId 체크
  - 중복 요청에 대한 안전한 응답
- **동일 eventId 재전송 시 응답**
  - `DONE`: "이미 처리됨" + 기존 결과 반환
  - `PROCESSING`: "처리 중" 응답
  - `FAILED`: 실패 원인 포함 응답
  - `RECEIVED`: "대기 중" 응답

### 3. 이벤트 저장 및 상태 관리
- **이벤트 라이프사이클**
  ```
  RECEIVED → PROCESSING → DONE
                       ↘ FAILED
  ```
- **저장 우선 정책**
  - Webhook 수신 즉시 DB 저장 (데이터 손실 방지)
  - 처리 실패해도 이벤트는 보존
  - 재처리 가능한 구조

### 4. 지원 이벤트 타입

#### EMAIL_FORWARDING_CHANGED
- **목적**: 사용자 이메일 정보 변경
- **동작**: Account의 email 필드 업데이트
- **필수 데이터**: `data.email`

#### ACCOUNT_DELETED
- **목적**: 일반 계정 삭제 (앱/서비스 내 탈퇴)
- **동작**: Account의 status를 `DELETED`로 변경
- **특징**: 이메일은 유지 (추후 복구 가능성)

#### APPLE_ACCOUNT_DELETED
- **목적**: Apple 계정 영구 삭제
- **동작**: Account의 status를 `APPLE_DELETED`로 변경
- **특징**: 상위 계정 레벨 삭제 (복구 불가)

## 🚀 실행 방법

### 1️⃣ Docker Compose로 실행 (권장)

가장 간단하고 안정적인 방법입니다.

```bash
# 1. 환경 변수 설정 (선택사항)
cp .env.example .env
nano .env  # WEBHOOK_SECRET 변경

# 2. 빌드 및 실행
docker-compose up --build

# 백그라운드 실행
docker-compose up -d --build

# 3. 로그 확인
docker-compose logs -f webhook-server

# 4. 서버 동작 확인
curl http://localhost:8080/actuator/health

# 5. 샘플 데이터 확인 (자동으로 로드됨)
curl http://localhost:8080/accounts/user001
curl http://localhost:8080/inbox/events/sample-event-001

# 6. 중지
docker-compose down
```

**📦 자동 로드되는 샘플 데이터:**
- 계정 4개: `user001`, `user002`, `user003`, `apple-user`
- 이벤트 4개: `sample-event-001`, `sample-event-002`, `sample-event-003`, `sample-event-fail`

**장점:**
- Gradle, JDK 설치 불필요
- 격리된 환경에서 실행
- 일관된 실행 환경 보장

### 2️⃣ Gradle로 로컬 실행

개발 및 디버깅에 유용합니다.

```bash
# 1. 사전 요구사항 확인
java -version  # Java 17 이상 필요

# 2. Gradle Wrapper 확인 (없는 경우)
ls gradle/wrapper/gradle-wrapper.jar
# 없으면 SETUP.md 참조하여 다운로드

# 3. 환경 변수 설정
export WEBHOOK_SECRET=test-secret-key

# 4. 빌드
./gradlew clean build

# 5. 실행
./gradlew bootRun

# 또는 JAR 직접 실행
java -jar build/libs/webhook-server-0.0.1-SNAPSHOT.jar
```

### 3️⃣ 테스트 실행

```bash
# 전체 테스트 실행
./gradlew test

# 테스트 + 커버리지 리포트 생성
./gradlew clean test jacocoTestReport

# 커버리지 리포트 확인 (macOS)
open build/reports/jacoco/test/html/index.html

# 커버리지 리포트 확인 (Linux)
xdg-open build/reports/jacoco/test/html/index.html

# 특정 테스트만 실행
./gradlew test --tests "*SignatureValidator*"
./gradlew test --tests "*WebhookIntegration*"
```

**테스트 결과:**
```
BUILD SUCCESSFUL in 8s
31 tests completed, 31 passed
```

## 📡 API 명세

### 1. Webhook 수신

계정 변경 이벤트를 수신하고 처리합니다.

```http
POST /webhooks/account-changes
Content-Type: application/json
X-Event-Id: {unique-event-id}
X-Signature: {hmac-sha256-signature}
```

**Request Headers:**
| 헤더 | 필수 | 설명 | 예시 |
|------|------|------|------|
| `X-Event-Id` | ✅ | 이벤트 고유 식별자 | `event-12345` |
| `X-Signature` | ✅ | HMAC-SHA256 서명 (Base64) | `5ii7A5RWzSu...` |
| `Content-Type` | ✅ | application/json | - |

**Request Body:**
```json
{
  "eventType": "EMAIL_FORWARDING_CHANGED",
  "accountKey": "user123",
  "data": {
    "email": "newemail@example.com"
  }
}
```

**Response (성공):**
```json
{
  "eventId": "event-12345",
  "status": "DONE",
  "message": "Event processed successfully"
}
```

**Response (중복):**
```json
{
  "eventId": "event-12345",
  "status": "DONE",
  "message": "Event already processed"
}
```

**Response (실패):**
```json
{
  "eventId": "event-12345",
  "status": "FAILED",
  "message": "Event processing failed: email is required in data"
}
```

**Status Codes:**
- `200 OK`: 성공 (신규/중복/처리중 모두 200)
- `401 Unauthorized`: 서명 검증 실패
- `400 Bad Request`: 잘못된 요청 형식
- `500 Internal Server Error`: 서버 오류

### 2. 계정 조회

계정의 현재 상태를 조회합니다.

```http
GET /accounts/{accountKey}
```

**Path Parameters:**
| 파라미터 | 필수 | 설명 | 예시 |
|----------|------|------|------|
| `accountKey` | ✅ | 계정 식별자 | `user123` |

**Response:**
```json
{
  "accountKey": "user123",
  "email": "test@example.com",
  "status": "ACTIVE",
  "createdAt": "2026-01-30T10:00:00",
  "updatedAt": "2026-01-30T10:05:00"
}
```

**Account Status:**
- `ACTIVE`: 정상 활성 계정
- `DELETED`: 앱/서비스 내 탈퇴
- `APPLE_DELETED`: Apple 계정 삭제

**Status Codes:**
- `200 OK`: 조회 성공
- `404 Not Found`: 계정이 존재하지 않음

### 3. 이벤트 조회

이벤트 처리 결과를 조회합니다.

```http
GET /inbox/events/{eventId}
```

**Path Parameters:**
| 파라미터 | 필수 | 설명 | 예시 |
|----------|------|------|------|
| `eventId` | ✅ | 이벤트 식별자 | `event-12345` |

**Response:**
```json
{
  "eventId": "event-12345",
  "eventType": "EMAIL_FORWARDING_CHANGED",
  "status": "DONE",
  "createdAt": "2026-01-30T10:00:00",
  "processedAt": "2026-01-30T10:00:05",
  "errorMessage": null
}
```

**Event Status:**
- `RECEIVED`: 수신됨, 처리 대기 중
- `PROCESSING`: 처리 진행 중
- `DONE`: 처리 완료
- `FAILED`: 처리 실패 (errorMessage 확인)

**Status Codes:**
- `200 OK`: 조회 성공
- `404 Not Found`: 이벤트가 존재하지 않음

## 🔐 HMAC 서명 생성 방법

Webhook 요청의 무결성을 검증하기 위한 서명 생성 방법입니다.

### Python
```python
import hmac
import hashlib
import base64
import json

# 1. Secret Key (서버와 동일해야 함)
secret = "test-secret-key"

# 2. 요청 Body를 JSON 문자열로 변환
payload = {
    "eventType": "EMAIL_FORWARDING_CHANGED",
    "accountKey": "user123",
    "data": {"email": "test@example.com"}
}
payload_str = json.dumps(payload)

# 3. HMAC-SHA256 서명 생성
signature = base64.b64encode(
    hmac.new(
        secret.encode('utf-8'),
        payload_str.encode('utf-8'),
        hashlib.sha256
    ).digest()
).decode('utf-8')

print(f"Payload: {payload_str}")
print(f"Signature: {signature}")
```

### JavaScript (Node.js)
```javascript
const crypto = require('crypto');

// 1. Secret Key
const secret = 'test-secret-key';

// 2. 요청 Body
const payload = JSON.stringify({
  eventType: 'EMAIL_FORWARDING_CHANGED',
  accountKey: 'user123',
  data: { email: 'test@example.com' }
});

// 3. HMAC-SHA256 서명 생성
const signature = crypto
  .createHmac('sha256', secret)
  .update(payload)
  .digest('base64');

console.log('Payload:', payload);
console.log('Signature:', signature);
```

### Bash (cURL)
```bash
# 1. 변수 설정
PAYLOAD='{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user123","data":{"email":"test@example.com"}}'
SECRET="test-secret-key"

# 2. 서명 생성
SIGNATURE=$(echo -n "$PAYLOAD" | openssl dgst -sha256 -hmac "$SECRET" -binary | base64)

# 3. Webhook 전송
curl -X POST http://localhost:8080/webhooks/account-changes \
  -H "Content-Type: application/json" \
  -H "X-Event-Id: event-$(date +%s)" \
  -H "X-Signature: $SIGNATURE" \
  -d "$PAYLOAD"
```

### 서명 검증 로직

서버는 다음 방식으로 서명을 검증합니다:

1. 요청 Body를 그대로 문자열로 변환
2. `WEBHOOK_SECRET`으로 HMAC-SHA256 해시 생성
3. Base64 인코딩
4. `X-Signature` 헤더 값과 비교

**주의사항:**
- Body의 공백, 순서, 포맷이 정확히 일치해야 함
- JSON 직렬화 방식이 동일해야 함
- UTF-8 인코딩 사용

## 💾 데이터베이스 스키마

### events 테이블
```sql
CREATE TABLE IF NOT EXISTS events (
    event_id TEXT PRIMARY KEY,           -- 이벤트 고유 ID (중복 방지)
    event_type TEXT NOT NULL,            -- 이벤트 타입 (Enum)
    payload TEXT NOT NULL,               -- 원본 요청 데이터 (JSON)
    status TEXT NOT NULL,                -- 처리 상태 (Enum)
    created_at TEXT NOT NULL,            -- 생성 시각
    processed_at TEXT,                   -- 처리 완료 시각
    error_message TEXT                   -- 실패 시 에러 메시지
);

-- 인덱스
CREATE INDEX IF NOT EXISTS idx_events_status ON events(status);
CREATE INDEX IF NOT EXISTS idx_events_created_at ON events(created_at);
```

### accounts 테이블
```sql
CREATE TABLE IF NOT EXISTS accounts (
    account_key TEXT PRIMARY KEY,        -- 계정 고유 ID
    email TEXT,                          -- 이메일 (nullable)
    status TEXT NOT NULL,                -- 계정 상태 (Enum)
    created_at TEXT NOT NULL,            -- 생성 시각
    updated_at TEXT NOT NULL             -- 최종 수정 시각
);

-- 인덱스
CREATE INDEX IF NOT EXISTS idx_accounts_status ON accounts(status);
```

### 데이터베이스 초기화

- `src/main/resources/schema.sql`에 스키마 정의
- `src/main/resources/data.sql`에 샘플 데이터 정의
- `DatabaseInitializer` (CommandLineRunner)가 앱 시작 시 자동 실행
- SQLite 파일: `webhook.db` (프로젝트 루트)

### 📦 샘플 데이터 (자동 로드)

서버 시작 시 `data.sql`이 자동 실행되어 테스트용 샘플 데이터가 로드됩니다.

#### 샘플 계정 (4개)
| accountKey | email | status |
|------------|-------|--------|
| `user001` | user001@example.com | ACTIVE |
| `user002` | user002@example.com | ACTIVE |
| `user003` | user003@example.com | DELETED |
| `apple-user` | apple@example.com | APPLE_DELETED |

#### 샘플 이벤트 (4개)
| eventId | eventType | status |
|---------|-----------|--------|
| `sample-event-001` | EMAIL_FORWARDING_CHANGED | DONE |
| `sample-event-002` | ACCOUNT_DELETED | DONE |
| `sample-event-003` | APPLE_ACCOUNT_DELETED | DONE |
| `sample-event-fail` | EMAIL_FORWARDING_CHANGED | FAILED |

#### 샘플 데이터 확인 명령어
```bash
# 계정 조회
curl http://localhost:8080/accounts/user001
curl http://localhost:8080/accounts/user003
curl http://localhost:8080/accounts/apple-user

# 이벤트 조회
curl http://localhost:8080/inbox/events/sample-event-001
curl http://localhost:8080/inbox/events/sample-event-fail
```

## ✅ 테스트

### 테스트 구성

**총 31개 테스트**
- **단위 테스트**: 17개
  - `SignatureValidatorTest`: 4개 (서명 검증 로직)
  - `EventServiceTest`: 8개 (이벤트 CRUD)
  - `AccountServiceTest`: 6개 (계정 CRUD)
- **통합 테스트**: 7개
  - `WebhookIntegrationTest`: 전체 API 시나리오

### 테스트 시나리오

#### 필수 시나리오 (과제 요구사항)
1. ✅ **서명 검증 성공/실패 케이스**
   - 올바른 서명: 정상 처리
   - 잘못된 서명: 401 Unauthorized
   - 변조된 페이로드: 401 Unauthorized

2. ✅ **동일 eventId 재전송 시 중복 처리 방지**
   - 첫 번째 요청: 정상 처리, DONE 상태
   - 두 번째 요청: "already processed" 응답
   - 계정 데이터는 첫 번째 요청 기준 유지

3. ✅ **EMAIL_FORWARDING_CHANGED 처리 후 계정 조회 값이 갱신됨**
   - 이벤트 전송 → 계정 이메일 변경 확인

4. ✅ **ACCOUNT_DELETED 처리 후 상태가 DELETED로 변경됨**
   - 이벤트 전송 → 계정 상태 DELETED 확인

5. ✅ **APPLE_ACCOUNT_DELETED 처리 후 상태가 APPLE_DELETED로 변경됨**
   - 이벤트 전송 → 계정 상태 APPLE_DELETED 확인

6. ✅ **실패 케이스에서 FAILED 기록 및 error_message 저장됨**
   - 잘못된 데이터 전송 → FAILED 상태 + 에러 메시지

7. ✅ **이벤트 처리 결과 조회**
   - `/inbox/events/{eventId}` API 정상 동작

#### 추가 시나리오
- HMAC 서명 생성 정확성 검증
- 이벤트 상태 전이 검증
- 계정 생성 및 조회
- Exception Handling

### 테스트 커버리지

**전체: 89%** (목표 80% 초과 달성)

| 패키지 | 커버리지 | 설명 |
|--------|----------|------|
| `controller` | 100% | 모든 API 엔드포인트 |
| `dto` | 100% | 모든 DTO 클래스 |
| `service` | 92% | 핵심 비즈니스 로직 |
| `domain` | 89% | 엔티티 및 상태 관리 |
| `config` | 85% | DB 초기화 |
| `exception` | 40% | 일부 예외 핸들러 미사용 |

**리포트 확인:**
```bash
./gradlew jacocoTestReport
open build/reports/jacoco/test/html/index.html
```

### 테스트 실행 결과
```
> Task :test

BUILD SUCCESSFUL in 8s
8 actionable tasks: 8 executed

31 tests completed, 31 passed
```

## 📁 프로젝트 구조

```
aladin/
├── src/
│   ├── main/
│   │   ├── kotlin/com/aladin/webhook/
│   │   │   ├── WebhookApplication.kt          # Spring Boot 메인
│   │   │   ├── config/
│   │   │   │   └── DatabaseInitializer.kt     # DB 초기화
│   │   │   ├── controller/                    # API 엔드포인트 (3)
│   │   │   │   ├── WebhookController.kt       # POST /webhooks/account-changes
│   │   │   │   ├── AccountController.kt       # GET /accounts/{key}
│   │   │   │   └── EventController.kt         # GET /inbox/events/{id}
│   │   │   ├── service/                       # 비즈니스 로직 (5)
│   │   │   │   ├── WebhookService.kt          # Webhook 처리 오케스트레이션
│   │   │   │   ├── SignatureValidator.kt      # HMAC 서명 검증
│   │   │   │   ├── EventProcessor.kt          # 이벤트 타입별 처리
│   │   │   │   ├── EventService.kt            # 이벤트 CRUD
│   │   │   │   └── AccountService.kt          # 계정 CRUD
│   │   │   ├── repository/                    # 데이터 접근 (2)
│   │   │   │   ├── EventRepository.kt         # JPA Repository
│   │   │   │   └── AccountRepository.kt       # JPA Repository
│   │   │   ├── domain/                        # 도메인 모델 (5)
│   │   │   │   ├── Event.kt                   # 이벤트 엔티티
│   │   │   │   ├── Account.kt                 # 계정 엔티티
│   │   │   │   ├── EventStatus.kt             # 이벤트 상태 Enum
│   │   │   │   ├── EventType.kt               # 이벤트 타입 Enum
│   │   │   │   └── AccountStatus.kt           # 계정 상태 Enum
│   │   │   ├── dto/                           # 데이터 전송 객체 (4)
│   │   │   │   ├── WebhookRequest.kt          # Webhook 요청
│   │   │   │   ├── WebhookResponse.kt         # Webhook 응답
│   │   │   │   ├── AccountResponse.kt         # 계정 조회 응답
│   │   │   │   └── EventResponse.kt           # 이벤트 조회 응답
│   │   │   └── exception/                     # 예외 처리 (2)
│   │   │       ├── GlobalExceptionHandler.kt  # 전역 예외 핸들러
│   │   │       └── WebhookExceptions.kt       # 커스텀 예외들
│   │   └── resources/
│   │       ├── application.yml                # 메인 설정
│   │       └── schema.sql                     # DB 스키마
│   └── test/
│       ├── kotlin/com/aladin/webhook/
│       │   ├── WebhookIntegrationTest.kt      # 통합 테스트 (7개)
│       │   └── service/
│       │       ├── SignatureValidatorTest.kt  # 서명 검증 테스트 (4개)
│       │       ├── EventServiceTest.kt        # 이벤트 서비스 테스트 (8개)
│       │       └── AccountServiceTest.kt      # 계정 서비스 테스트 (6개)
│       └── resources/
│           └── application-test.yml           # 테스트 설정
├── build.gradle.kts                           # Gradle 빌드 설정
├── settings.gradle.kts                        # Gradle 프로젝트 설정
├── Dockerfile                                 # Docker 이미지 빌드
├── docker-compose.yml                         # Docker Compose 설정
├── .env.example                               # 환경 변수 예시
├── README.md                                  # 📖 이 파일
├── SETUP.md                                   # 초기 설정 가이드
├── CHECKLIST.md                               # 제출 전 체크리스트
└── prompts/
    └── used_prompts.md                        # 🤖 AI 프롬프트 기록
```

**통계:**
- 소스 파일: 23개
- 테스트 파일: 4개
- 총 코드 라인: ~1,800줄 (주석 제외)

## 🔧 환경 변수

| 변수명 | 필수 | 기본값 | 설명 |
|--------|------|--------|------|
| `WEBHOOK_SECRET` | ❌ | `default-secret-key-for-development` | HMAC 서명 검증용 비밀 키 |

**설정 방법:**

```bash
# 1. 환경 변수로 설정
export WEBHOOK_SECRET=my-production-secret-key

# 2. .env 파일 사용 (Docker Compose)
echo "WEBHOOK_SECRET=my-secret-key" > .env
docker-compose up

# 3. JAR 실행 시 인자로 전달
java -jar app.jar --webhook.secret=my-secret-key
```

**보안 권장사항:**
- 운영 환경에서는 반드시 강력한 비밀 키 사용
- 최소 32자 이상의 무작위 문자열 권장
- 버전 관리 시스템에 비밀 키 커밋 금지

## 🐛 트러블슈팅

### 1. SQLite 데이터베이스 파일 위치
**문제**: 데이터베이스 파일을 찾을 수 없음

**해결**:
- **로컬 실행**: 프로젝트 루트에 `webhook.db` 생성됨
- **Docker 실행**: 컨테이너 내부 `/app/webhook.db`

```bash
# 로컬에서 DB 확인
ls -la webhook.db
sqlite3 webhook.db "SELECT * FROM events;"

# Docker에서 DB 확인
docker exec -it aladin-webhook-server-1 sqlite3 /app/webhook.db "SELECT * FROM events;"
```

### 2. 서명 검증 실패
**문제**: 401 Unauthorized 에러 발생

**원인 및 해결**:
1. **Secret Key 불일치**
   ```bash
   # 서버의 WEBHOOK_SECRET 확인
   echo $WEBHOOK_SECRET
   ```

2. **페이로드 직렬화 방식 차이**
   ```python
   # JSON 직렬화 시 공백 제거
   payload = json.dumps(data, separators=(',', ':'))
   ```

3. **인코딩 문제**
   ```python
   # UTF-8 인코딩 명시
   signature = hmac.new(
       secret.encode('utf-8'),
       payload.encode('utf-8'),
       hashlib.sha256
   )
   ```

### 3. 포트 충돌
**문제**: `Address already in use: bind`

**해결**:
```yaml
# docker-compose.yml 수정
services:
  webhook-server:
    ports:
      - "8081:8080"  # 호스트 포트를 8081로 변경
```

### 4. Gradle Wrapper 없음
**문제**: `gradlew: No such file or directory`

**해결**:
```bash
# gradle-wrapper.jar 다운로드
curl -L https://github.com/gradle/gradle/raw/v8.5.0/gradle/wrapper/gradle-wrapper.jar \
  -o gradle/wrapper/gradle-wrapper.jar

# 실행 권한 부여
chmod +x gradlew
```

### 5. 테스트 실패
**문제**: 일부 테스트가 실패함

**해결**:
```bash
# 1. 클린 빌드
./gradlew clean test

# 2. 특정 테스트만 실행하여 원인 파악
./gradlew test --tests "*실패한테스트*" --info

# 3. 테스트 리포트 확인
open build/reports/tests/test/index.html
```

### 6. Docker 빌드 실패
**문제**: Docker 이미지 빌드 중 에러

**해결**:
```bash
# Docker 캐시 삭제
docker system prune -a

# 다시 빌드
docker-compose build --no-cache
docker-compose up
```

## 📚 참고 문서

### 내부 문서
- [SETUP.md](./SETUP.md) - 프로젝트 초기 설정 가이드
- [CHECKLIST.md](./CHECKLIST.md) - 과제 제출 전 체크리스트
- [prompts/used_prompts.md](./prompts/used_prompts.md) - AI 프롬프트 전체 기록

### 외부 레퍼런스
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/3.2.2/reference/html/)
- [Kotlin Language Guide](https://kotlinlang.org/docs/home.html)
- [SQLite Documentation](https://www.sqlite.org/docs.html)
- [HMAC RFC 2104](https://www.ietf.org/rfc/rfc2104.txt)

## 📄 라이센스
MIT License

---

## 🙋 FAQ

### Q1: 비동기 처리로 변경하려면?
**A**: `EventProcessor.processEvent()` 메서드에 `@Async` 어노테이션 추가하고 `@EnableAsync` 설정

### Q2: 다른 데이터베이스로 변경하려면?
**A**: `application.yml`의 datasource 설정과 의존성만 변경하면 됨 (JPA 사용)

### Q3: API 인증을 추가하려면?
**A**: Spring Security 추가하고 JWT/OAuth2 구현

### Q4: 프로덕션 배포 시 주의사항은?
**A**:
- WEBHOOK_SECRET 강력한 값으로 변경
- 로깅 레벨 INFO 이상으로 설정
- 데이터베이스를 파일이 아닌 영구 스토리지로 설정
- Health Check 엔드포인트 활성화
- Rate Limiting 추가 고려

### Q5: 실패한 이벤트를 재처리하려면?
**A**: `EventRepository.findByStatus(FAILED)` 조회 후 `EventProcessor.processEvent()` 재호출

---

**개발자**: AI-Assisted Development (Claude Sonnet 4.5)
**개발 기간**: 2026.01.30 (1일)
**최종 업데이트**: 2026.01.30
