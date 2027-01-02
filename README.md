# 썸플 (Backend)

대학생들이 온라인 광장에서 만나 그룹 대화와 1:1 대화를 나누는 서비스

- Java 21
- Spring Boot 4.2
- Spring Data JPA, MySQL, Flyway
- Redis
- WebSocket(STOMP), LiveKit
- Gradle

API 계약은 [docs/API-SPEC.md](docs/API-SPEC.md)에 있습니다.

## 🏃 빠른 시작

### 사전 요구사항

- Java 21
- Docker

### 환경변수

```bash
cp .env.example .env
```

`.env`의 `DB_PASSWORD`와 `DB_ROOT_PASSWORD`를 채웁니다. `.env` 파일은 Git에 포함하지 않습니다.

학교 이메일 인증을 실행하려면 SMTP 접속 정보와 발신 주소(`MAIL_FROM`)를 설정합니다. 로컬 SMTP 수신기로 테스트할 때는 수신기의 호스트와 포트를 지정합니다. 개발 서버에는 Base64로 인코딩한 32바이트 이상의 `SIGNUP_TOKEN_SECRET`을 모든 인스턴스에 동일하게 설정합니다. `local`에서 비워 두면 앱을 재시작할 때 서명키가 바뀝니다.

로그인용 JWT에는 가입용 서명키와 다른 `ACCESS_TOKEN_SECRET`을 사용합니다. 개발 서버의 모든 인스턴스에 동일한 32바이트 이상의 Base64 서명키를 설정합니다. `local`에서 생략하면 앱을 재시작할 때 키가 바뀝니다. 리프레시 쿠키는 HTTPS가 기본이며 `local`에서는 HTTP 테스트를 지원합니다.

학교 도메인과 학교명은 소문자 도메인을 키로 `university_email_domains`에 등록합니다. `.ac.kr`은 등록 없이 인증할 수 있으며, 다른 도메인은 등록된 경우에만 허용합니다.

### 썸플 온보딩 실행

1. [Swagger UI](http://localhost:8080/swagger-ui/index.html)에서 `POST /invitations/verify`로 행사 상태를 확인합니다.
2. `POST /auth/email/code`로 학교 이메일에 번호를 보내고 `POST /auth/email/verify`로 확인합니다. 아래 경로의 기본 접두사는 `/api/v1`입니다.
3. `POST /auth/onboarding`에 인증 결과와 초대 코드, 신규 회원 프로필을 보냅니다. [요청 예시](docs/API-SPEC.md#32-회원이벤트)를 참고하세요.
4. Swagger의 **Authorize**에 응답의 `accessToken` 값만 넣습니다. `PUT /events/current/entry/microphone`으로 확인 결과를 저장하고 `GET /events/current/entry`로 복귀 상태를 확인합니다.

### 이벤트 일정과 초대 코드 등록

운영진이 행사 시간, 개방 캠퍼스, 선정된 참가자에게 전달할 코드를 등록합니다. 행사 시작·신규 입장 마감·종료 시각은 DB 접속 세션의 시간대와 관계없이 한국 시간으로 입력합니다.

```sql
START TRANSACTION;
INSERT INTO events (name, starts_at, entry_closes_at, ends_at)
VALUES ('썸플 모임', '2027-01-15 13:00:00', '2027-01-15 17:30:00', '2027-01-15 18:00:00');
SET @event_id = LAST_INSERT_ID();
INSERT INTO event_open_campuses (event_id, campus_key)
VALUES (@event_id, 'hufs'), (@event_id, 'erica');
INSERT INTO event_invitation_codes (event_id, code_hash)
VALUES (@event_id, SHA2(UPPER('ABCD1234'), 256));
COMMIT;
```

선택 항목인 `entry_closes_at`을 생략하면 행사 종료 시각까지 신규 입장을 받습니다. 마감 후에도 등록 계정은 행사 종료 전까지 광장에 복귀할 수 있습니다.

캠퍼스 키는 `kangnam`, `khu`, `dongduk`, `inu`, `smu`, `hufs`, `erica`입니다. 실제 운영에서는 참가자마다 고유한 코드를 발급합니다. DB에는 코드 해시를 보관하며 원문은 참가자에게 전달할 때 사용합니다.

### 밸런스 질문 등록

초기 질문 세 개는 Flyway로 등록됩니다. 운영진은 제목과 A·B 선택지를 `balance_questions`에, 후속 질문을 `balance_question_follow_ups`에 등록합니다. 후속 질문은 `display_order`가 작은 것부터 표시합니다.

```sql
START TRANSACTION;
INSERT INTO balance_questions (title, option_a, option_b)
VALUES ('함께 저녁을 먹는다면?', '익숙한 단골집 가기', '처음 가보는 곳 도전하기');
SET @question_id = LAST_INSERT_ID();
INSERT INTO balance_question_follow_ups (question_id, display_order, prompt)
VALUES (@question_id, 1, '다시 가고 싶은 식당은 어디인가요?');
COMMIT;
```

새 회차에서 사용하지 않을 질문은 `selectable`을 `FALSE`로 변경합니다. 기존 회차에서 받은 질문 ID로는 내용을 계속 조회할 수 있습니다.

### 실행

```bash
docker compose up -d --wait
./gradlew bootRun --args='--spring.profiles.active=local'
```

- 서버: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- 헬스체크: http://localhost:8080/actuator/health

### 테스트

MySQL과 Redis를 Testcontainers로 띄우므로 Docker가 켜져 있어야 합니다.

```bash
./gradlew test
```

### 프로필

| 프로필 | 용도 |
| --- | --- |
| `local` | 로컬 개발. `.env`를 읽고, 아직 구현되지 않은 도메인 연결 인터페이스는 가짜 구현을 사용 |
| `dev` | 개발 서버. 접속 정보를 모두 환경변수로 받음 |
| `test` | 자동 테스트. 가짜 구현을 사용 |

## 📁 디렉터리 구조

도메인 중심 패키지 구조를 사용합니다.

```text
src/main/java/com/sseomple/
├── global/
│   ├── config/         # 공통 설정, BaseTimeEntity
│   ├── security/       # 인증 및 인가
│   ├── response/       # 공통 응답
│   ├── exception/      # 오류 코드, 전역 예외 처리
│   └── websocket/      # STOMP 설정, 공통 이벤트
└── domain/
    ├── user/           # 회원
    ├── event/          # 이벤트, 초대 코드
    ├── ticket/         # 신청권
    ├── report/         # 신고, 문의
    ├── connection/     # 연결 의사 확인
    ├── question/       # 밸런스 질문
    ├── space/          # 광장, 위치, 채팅
    ├── whisper/        # 귓속말
    ├── campus/         # 캠퍼스 대기방
    ├── group/          # 그룹 대화
    └── pair/           # 1:1 대화
```

도메인 안은 `controller`, `service`, `repository`, `entity`, `dto`로 나눕니다. 패키지는 필요할 때 만듭니다.

## 🧩 도메인과 담당 영역

기능 ID는 [docs/API-SPEC.md](docs/API-SPEC.md)를 따릅니다. 자세한 역할은 각 도메인의 `package-info.java`에 있습니다.

| 영역 | 도메인 | 맡는 일 | 기능 ID | 담당자 |
| --- | --- | --- | --- | --- |
| A 회원 | `user` | 이메일 인증, 회원가입, 로그인, 내 정보 | U-01 ~ U-04 | 미정 |
| A 회원 | `event` | 이벤트 운영 시간, 초대 코드 | E-01 ~ E-03 | 미정 |
| A 회원 | `ticket` | 신청권 지급, 차감, 반환 | - | 미정 |
| A 회원 | `question` | 밸런스 질문 내용 관리 | - | 미정 |
| A 회원 | `connection` | 연결 의사 확인, 연결 다시 보기 | M-04, M-05 | 미정 |
| A 회원 | `report` | 신고, 문의 | S-01, S-02 | 미정 |
| B 광장 | `space` | 입장, 이동, 참가자 표시, 전체 채팅 | P-01 ~ P-04 | shlee811 |
| B 광장 | `whisper` | 귓속말 요청, 대화, 종료 | W-01 ~ W-03 | shlee811 |
| B 광장 | `campus` | 캠퍼스 현황, 대기방, 자동 시작 | P-05, G-01 ~ G-03 | shlee811 |
| C 그룹 대화 | `group` | 그룹 대화 진행, 호감 선택, 이탈 처리 | G-04 ~ G-09, M-01, M-02, S-03 | 미정 |
| C 그룹 대화 | `pair` | 1:1 음성 대화 | M-03 | 미정 |

## 🔗 도메인 연결

다른 도메인의 기능은 아래 인터페이스로만 부릅니다. 호출하는 코드는 각 기능을 구현할 때 추가합니다.

| 언제 | 부르는 도메인 | 인터페이스 | 제공하는 도메인 |
| --- | --- | --- | --- |
| 대기방에 4명이 모였을 때 | `campus` | `GroupSessionStarter.startSession(eventId, campusId, userIds)` | `group` |
| 캠퍼스 대기방에 들어가기 전 | `campus` | `TicketService.remainingTickets(userId)` | `ticket` |
| 그룹이 시작되어 `sessionId`를 받았을 때, 4명 각각 | `campus` | `TicketService.useTicket(userId, sessionId)` | `ticket` |
| 그룹 회차에 쓸 질문 후보와 내용을 읽을 때 | `group` | `QuestionCatalog.selectableQuestionIds()`, `QuestionCatalog.getQuestion(questionId)` | `question` |
| 중도 이탈로 그룹이 끝났을 때, 남은 3명 각각 | `group` | `TicketService.refundTicket(userId, sessionId)` | `ticket` |
| 그룹 대화가 끝났을 때 (이탈 포함) | `group` | `CampusRoomReleaser.releaseRoom(campusId, sessionId)` | `campus` |
| 1:1 대화가 끝났을 때 | `pair` | `ConnectionStarter.startDecision(pairId, eventId, userId, otherUserId)` | `connection` |
| 그룹 참가자의 프로필을 보여줄 때 | `group` | `UserAccounts.profiles(userIds)` | `user` |

연결 의사 확인을 시작하면 반환된 한국 시간 마감 시각을 1:1 대화 상태에 사용합니다. 같은 대화로 호출을 재시도하면 처음 등록한 마감 시각을 반환합니다.

신청권은 한국 시간 자정에 3회로 갱신됩니다. `useTicket`과 `refundTicket`은 사용자와 세션 조합마다 한 번씩 처리합니다. `releaseRoom`도 같은 세션으로 여러 번 호출해도 한 번만 처리합니다.

## 🌿 Git 협업 전략

- `main` : 배포용 브랜치
- `dev` : 개발 메인 브랜치
- `이슈번호-타입-제목` : 작업 브랜치 (예: `11-feat-시큐리티-구현`)

타입은 아래 Commit Message Convention의 Tag를 사용합니다.

### 작업 순서

1. 이슈를 생성합니다.
2. `dev`에서 `이슈번호-타입-제목` 형식으로 작업 브랜치를 생성합니다.
3. 작업 브랜치에서 기능을 개발합니다.
4. 작업 완료 후 `dev` 대상으로 Pull Request를 생성하고, 본문에 이슈 번호를 연결합니다.
5. 코드 리뷰 후 `dev`에 병합합니다.
6. 배포 시 `dev` → `main` Pull Request를 생성합니다.

## 📋 Commit Message Convention

커밋 메시지는 `타입: 한글 설명` 형식으로 작성하고, 이모지는 넣지 않습니다.

| Gitmoji | Tag | Description |
|:---:|:---:|---|
| ✨ | `feat` | 새로운 기능 추가 |
| 🐛 | `fix` | 버그 수정 |
| 📝 | `docs` | 문서 추가, 수정, 삭제 |
| ✅ | `test` | 테스트 코드 추가, 수정, 삭제 |
| 💄 | `style` | 코드 형식 변경 |
| ♻️ | `refactor` | 코드 리팩토링 |
| ⚡ | `perf` | 성능 개선 |
| 💚 | `ci` | CI 관련 설정 수정 |
| 🚀 | `chore` | 기타 변경사항 |
| 🔥 | `remove` | 코드 및 파일 제거 |

### 예시

```text
feat: 회원가입 API 구현
fix: 초대 코드 확인 오류 수정
docs: README 수정
refactor: 캠퍼스 입장 로직 리팩터링
test: 귓속말 서비스 테스트 추가
chore: 프로젝트 환경 설정
```
