# 프로젝트 초기 설정 가이드

## Gradle Wrapper 설정

이 프로젝트는 Gradle Wrapper를 사용합니다. 하지만 `gradle-wrapper.jar` 파일은 바이너리이므로 Git에 포함되지 않습니다.

### 초기 설정 방법

#### 방법 1: Docker 사용 (권장)
```bash
# Gradle wrapper 없이도 Docker로 바로 실행 가능
docker-compose up --build
```

Docker를 사용하면 Gradle이 자동으로 다운로드되고 빌드가 진행됩니다.

#### 방법 2: Gradle 설치 후 Wrapper 생성
```bash
# Gradle 설치 (macOS)
brew install gradle

# 또는 SDKMAN 사용
curl -s "https://get.sdkman.io" | bash
sdk install gradle 8.5

# Wrapper 파일 생성
gradle wrapper --gradle-version 8.5

# 이제 gradlew 사용 가능
./gradlew build
```

#### 방법 3: gradle-wrapper.jar 다운로드
```bash
# gradle-wrapper.jar 다운로드
curl -L https://github.com/gradle/gradle/raw/v8.5.0/gradle/wrapper/gradle-wrapper.jar \
  -o gradle/wrapper/gradle-wrapper.jar

# 실행 권한 확인
chmod +x gradlew

# 빌드 실행
./gradlew build
```

## 빠른 시작

### Docker로 실행
```bash
# 1. 환경 변수 설정
cp .env.example .env

# 2. Docker Compose로 실행
docker-compose up --build

# 3. 서버 접속
curl http://localhost:8080/actuator/health
```

### 로컬에서 실행
```bash
# 1. Gradle Wrapper 설정 (위 방법 중 하나 사용)

# 2. 빌드
./gradlew build

# 3. 실행
./gradlew bootRun

# 또는
java -jar build/libs/webhook-server-0.0.1-SNAPSHOT.jar
```

## 테스트

```bash
# 테스트 실행
./gradlew test

# 커버리지 리포트 생성
./gradlew jacocoTestReport

# 리포트 확인
open build/reports/jacoco/test/html/index.html
```

## 환경 변수 설정

### WEBHOOK_SECRET 설정
```bash
# .env 파일 생성
cp .env.example .env

# .env 파일 편집
# WEBHOOK_SECRET=your-secret-key-here
```

### 환경 변수 우선순위
1. 시스템 환경 변수
2. `.env` 파일 (docker-compose 사용 시)
3. `application.yml`의 기본값 (`default-secret-key-for-development`)

### 테스트 환경
- 테스트는 별도의 `application-test.yml` 사용
- In-memory SQLite 사용 (`:memory:`)
- 고정된 WEBHOOK_SECRET: `test-secret-key`

## 문제 해결

### 1. "gradle-wrapper.jar not found" 오류
**증상:**
```
Error: Could not find or load main class org.gradle.wrapper.GradleWrapperMain
```

**해결 방법:**
```bash
# gradle-wrapper.jar 다운로드
curl -L https://github.com/gradle/gradle/raw/v8.5.0/gradle/wrapper/gradle-wrapper.jar \
  -o gradle/wrapper/gradle-wrapper.jar
```

### 2. "Permission denied" 오류
**증상:**
```
bash: ./gradlew: Permission denied
```

**해결 방법:**
```bash
chmod +x gradlew
```

### 3. Docker 빌드 실패
**증상:**
```
ERROR [internal] load metadata for docker.io/library/eclipse-temurin:17-jdk
```

**해결 방법:**
```bash
# Docker 캐시 삭제 후 재빌드
docker-compose down
docker system prune -f
docker-compose up --build
```

### 4. YAML 파싱 에러 (테스트 실행 시)
**증상:**
```
org.yaml.snakeyaml.scanner.ScannerException: mapping values are not allowed here
  url: jdbc:sqlite::memory:
                          ^
```

**원인:**
- YAML에서 콜론(`:`)이 여러 개 있으면 파서가 key-value 구분자로 혼동

**해결 방법:**
```yaml
# ❌ 잘못된 형식
url: jdbc:sqlite::memory:

# ✅ 올바른 형식
url: "jdbc:sqlite::memory:"
```

### 5. SQLite 데이터베이스 잠금 에러
**증상:**
```
org.sqlite.SQLiteException: [SQLITE_BUSY] The database file is locked
```

**원인:**
- 다른 프로세스가 `webhook.db` 파일을 사용 중

**해결 방법:**
```bash
# 실행 중인 애플리케이션 종료
pkill -f webhook-server

# 또는 데이터베이스 파일 삭제 후 재시작
rm webhook.db webhook.db-journal
./gradlew bootRun
```

### 6. 포트 충돌 (8080 포트 사용 중)
**증상:**
```
Web server failed to start. Port 8080 was already in use.
```

**해결 방법 1: 포트 변경**
```yaml
# application.yml에 추가
server:
  port: 8081
```

**해결 방법 2: 기존 프로세스 종료**
```bash
# 8080 포트 사용 프로세스 확인 (macOS/Linux)
lsof -i :8080

# 프로세스 종료
kill -9 <PID>

# Windows의 경우
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

### 7. 테스트 실패 문제
**증상:**
```
Expected: 200 OK
Actual: 500 Internal Server Error
```

**디버깅 방법:**
```bash
# 상세 로그와 함께 테스트 실행
./gradlew test --info

# 특정 테스트만 실행
./gradlew test --tests "WebhookIntegrationTest.서명 검증 실패 시 401 응답"

# 로그 레벨 변경
# application-test.yml에 추가:
logging:
  level:
    com.aladin.webhook: DEBUG
```

**일반적인 원인:**
1. 서명 생성 오류 → `SignatureValidator.generateSignature()` 확인
2. 페이로드 직렬화 문제 → `ObjectMapper` 설정 확인
3. 데이터베이스 스키마 불일치 → `schema.sql` 확인

### 8. JaCoCo 커버리지 리포트 생성 실패
**증상:**
```
Task :jacocoTestReport FAILED
```

**원인:**
- 테스트가 실행되지 않음

**해결 방법:**
```bash
# 테스트 먼저 실행 후 리포트 생성
./gradlew clean test jacocoTestReport
```

### 9. Gradle 의존성 다운로드 실패
**증상:**
```
Could not resolve all dependencies for configuration ':compileClasspath'.
```

**해결 방법:**
```bash
# Gradle 캐시 삭제
rm -rf ~/.gradle/caches

# 의존성 재다운로드
./gradlew build --refresh-dependencies
```

### 10. Docker Compose 환경 변수 인식 실패
**증상:**
```
Using default WEBHOOK_SECRET even though .env file exists
```

**원인:**
- `.env` 파일 형식 오류 또는 위치 문제

**해결 방법:**
```bash
# .env 파일이 docker-compose.yml과 같은 디렉토리에 있는지 확인
ls -la .env

# .env 파일 형식 확인 (등호 앞뒤 공백 없어야 함)
cat .env
# ✅ WEBHOOK_SECRET=my-secret
# ❌ WEBHOOK_SECRET = my-secret

# Docker Compose 재시작
docker-compose down
docker-compose up --build
```

## IDE 설정 가이드

### IntelliJ IDEA (권장)
```bash
# 1. 프로젝트 열기
File → Open → 프로젝트 디렉토리 선택

# 2. Gradle 프로젝트로 인식되면 자동으로 의존성 다운로드

# 3. Kotlin 플러그인 활성화 확인
File → Settings → Plugins → Kotlin (설치 및 활성화)

# 4. JDK 설정 확인
File → Project Structure → Project → SDK: 17 이상

# 5. Run Configuration 생성
Run → Edit Configurations → + → Spring Boot
Main class: com.aladin.webhook.WebhookApplicationKt
```

### VS Code
```bash
# 1. 필수 Extensions 설치
- Language Support for Java(TM) by Red Hat
- Kotlin Language
- Spring Boot Extension Pack
- Gradle for Java

# 2. Java 경로 설정
# settings.json에 추가:
{
  "java.configuration.runtimes": [
    {
      "name": "JavaSE-17",
      "path": "/path/to/jdk-17"
    }
  ]
}

# 3. 터미널에서 실행
./gradlew bootRun
```

### Eclipse
```bash
# 1. Gradle Buildship Plugin 설치
Help → Eclipse Marketplace → "Buildship Gradle Integration" 검색 및 설치

# 2. Kotlin Plugin 설치
Help → Eclipse Marketplace → "Kotlin" 검색 및 설치

# 3. 프로젝트 Import
File → Import → Gradle → Existing Gradle Project

# 4. JDK 설정
Window → Preferences → Java → Installed JREs → JDK 17 추가
```

## 개발 환경 요구사항

### 필수 요구사항
- **JDK**: 17 이상
  - Oracle JDK, OpenJDK, Eclipse Temurin 모두 호환
  - 설치 확인: `java -version`

- **Gradle**: 8.5 (Wrapper 사용 시 자동 다운로드)
  - Gradle Wrapper 권장
  - 직접 설치 시: `gradle -version`

### 선택 요구사항 (Docker 사용 시)
- **Docker**: 20.10 이상
  - 설치 확인: `docker --version`
  - Docker Desktop (macOS/Windows) 또는 Docker Engine (Linux)

- **Docker Compose**: 2.0 이상
  - 설치 확인: `docker-compose --version`
  - Docker Desktop에 포함됨

### 권장 도구
- **cURL**: API 테스트용
- **Postman** 또는 **HTTPie**: API 테스트용
- **Git**: 버전 관리
- **IDE**: IntelliJ IDEA Community/Ultimate (권장), VS Code, Eclipse

## 프로젝트 구조 이해하기

```
aladin/
├── src/
│   ├── main/
│   │   ├── kotlin/com/aladin/webhook/    # 메인 소스 코드
│   │   │   ├── WebhookApplication.kt     # Spring Boot 진입점
│   │   │   ├── config/                   # 설정 (DB 초기화)
│   │   │   ├── controller/               # REST API 엔드포인트
│   │   │   ├── domain/                   # 엔티티 및 Enum
│   │   │   ├── dto/                      # Request/Response DTO
│   │   │   ├── exception/                # 예외 클래스
│   │   │   ├── repository/               # JPA Repository
│   │   │   └── service/                  # 비즈니스 로직
│   │   └── resources/
│   │       ├── application.yml           # 메인 설정 (파일 기반 SQLite)
│   │       └── schema.sql                # DB 스키마 (테이블, 인덱스)
│   └── test/
│       ├── kotlin/com/aladin/webhook/    # 테스트 코드
│       │   └── service/                  # 단위 테스트
│       │   └── WebhookIntegrationTest.kt # 통합 테스트
│       └── resources/
│           └── application-test.yml      # 테스트 설정 (In-memory SQLite)
├── build.gradle.kts                      # Gradle 빌드 설정
├── settings.gradle.kts                   # Gradle 프로젝트 이름
├── Dockerfile                            # Docker 이미지 빌드
├── docker-compose.yml                    # Docker Compose 설정
├── .env.example                          # 환경 변수 템플릿
├── README.md                             # 프로젝트 문서 (783줄)
├── SETUP.md                              # 초기 설정 가이드 (이 파일)
├── CHECKLIST.md                          # 제출 전 체크리스트
└── prompts/used_prompts.md               # AI 프롬프트 기록 (500+줄)
```

## 개발 워크플로우

### 1. 새로운 기능 추가하기
```bash
# 1. 도메인 모델 수정 (필요 시)
# src/main/kotlin/.../domain/

# 2. Repository 메서드 추가 (필요 시)
# src/main/kotlin/.../repository/

# 3. Service 로직 구현
# src/main/kotlin/.../service/

# 4. Controller 엔드포인트 추가
# src/main/kotlin/.../controller/

# 5. 테스트 작성
# src/test/kotlin/...

# 6. 테스트 실행
./gradlew test

# 7. 커버리지 확인
./gradlew jacocoTestReport
open build/reports/jacoco/test/html/index.html
```

### 2. 데이터베이스 스키마 변경하기
```bash
# 1. schema.sql 수정
# src/main/resources/schema.sql

# 2. 기존 DB 삭제 (개발 환경)
rm webhook.db webhook.db-journal

# 3. 애플리케이션 재시작 (스키마 자동 적용)
./gradlew bootRun

# 4. 스키마 확인
sqlite3 webhook.db ".schema"
```

### 3. API 테스트하기

#### 샘플 데이터로 빠른 테스트
서버 시작 시 샘플 데이터가 자동 로드됩니다.
```bash
# 서버 실행
./gradlew bootRun

# 샘플 계정 조회 (바로 테스트 가능!)
curl http://localhost:8080/accounts/user001
curl http://localhost:8080/accounts/user003
curl http://localhost:8080/accounts/apple-user

# 샘플 이벤트 조회
curl http://localhost:8080/inbox/events/sample-event-001
curl http://localhost:8080/inbox/events/sample-event-fail
```

#### 새 Webhook 전송 테스트
```bash
# 1. 서버 실행
./gradlew bootRun

# 2. Python으로 서명 생성
python3 << 'EOF'
import hmac, hashlib, base64, json
secret = "default-secret-key-for-development"
payload = {"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user001","data":{"email":"test@example.com"}}
payload_str = json.dumps(payload, separators=(',', ':'))
signature = base64.b64encode(hmac.new(secret.encode(), payload_str.encode(), hashlib.sha256).digest()).decode()
print(f"Signature: {signature}")
print(f"Payload: {payload_str}")
EOF

# 3. Webhook 전송
curl -X POST http://localhost:8080/webhooks/account-changes \
  -H "Content-Type: application/json" \
  -H "X-Event-Id: test-$(date +%s)" \
  -H "X-Signature: <위에서 생성된 시그니처>" \
  -d '<위에서 생성된 페이로드>'

# 4. 계정 조회
curl http://localhost:8080/accounts/user001 | jq

# 5. 이벤트 조회
curl http://localhost:8080/inbox/events/test-<타임스탬프> | jq
```

## 성능 최적화 팁

### 1. SQLite 최적화
```sql
-- PRAGMA 설정 (application.yml에서 JDBC URL에 추가)
jdbc:sqlite:webhook.db?journal_mode=WAL&synchronous=NORMAL

-- 인덱스 확인
sqlite3 webhook.db "SELECT * FROM sqlite_master WHERE type='index';"

-- 쿼리 성능 분석
sqlite3 webhook.db "EXPLAIN QUERY PLAN SELECT * FROM events WHERE status='RECEIVED';"
```

### 2. JVM 튜닝
```bash
# 힙 메모리 조정
./gradlew bootRun -Dspring-boot.run.jvmArguments="-Xmx512m -Xms256m"

# 또는 환경 변수
export JAVA_OPTS="-Xmx512m -Xms256m"
./gradlew bootRun
```

### 3. Spring Boot Actuator 추가 (모니터링)
```kotlin
// build.gradle.kts에 추가
implementation("org.springframework.boot:spring-boot-starter-actuator")

// application.yml에 추가
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
```

## 보안 고려사항

### 1. WEBHOOK_SECRET 관리
```bash
# ❌ 나쁜 예: 코드에 하드코딩
val secret = "my-secret-key"

# ✅ 좋은 예: 환경 변수 사용
@Value("\${webhook.secret}")
private lateinit var webhookSecret: String

# 프로덕션 환경에서는 AWS Secrets Manager, HashiCorp Vault 등 사용 권장
```

### 2. HTTPS 사용 (프로덕션)
```yaml
# application.yml (프로덕션)
server:
  ssl:
    enabled: true
    key-store: classpath:keystore.p12
    key-store-password: ${KEYSTORE_PASSWORD}
    key-store-type: PKCS12
```

### 3. Rate Limiting 추가 (선택)
```kotlin
// Bucket4j 라이브러리 사용
// build.gradle.kts에 추가
implementation("com.github.vladimir-bukhtoyarov:bucket4j-core:7.6.0")
```

## 다음 단계

프로젝트가 정상적으로 실행되면:
1. ✅ `README.md` - 전체 프로젝트 개요 및 API 명세 확인
2. ✅ `CHECKLIST.md` - 제출 전 체크리스트 확인
3. ✅ API 테스트 - cURL, Postman, HTTPie로 실제 요청 테스트
4. ✅ 커버리지 확인 - JaCoCo 리포트에서 89% 커버리지 확인
5. ✅ Docker 실행 - `docker-compose up --build`로 최종 검증

## 참고 자료

### 공식 문서
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Kotlin Documentation](https://kotlinlang.org/docs/home.html)
- [SQLite Documentation](https://www.sqlite.org/docs.html)
- [Gradle User Guide](https://docs.gradle.org/current/userguide/userguide.html)

### 관련 기술
- [JPA/Hibernate](https://hibernate.org/orm/documentation/)
- [JaCoCo Code Coverage](https://www.jacoco.org/jacoco/trunk/doc/)
- [MockK Testing Framework](https://mockk.io/)
- [Docker Documentation](https://docs.docker.com/)

### Webhook 모범 사례
- [GitHub Webhooks](https://docs.github.com/en/developers/webhooks-and-events/webhooks)
- [Stripe Webhooks](https://stripe.com/docs/webhooks)
- [Webhook Security Best Practices](https://webhooks.fyi/security/)
