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
| `local` | 로컬 개발. `.env`를 읽고, 도메인 연결 인터페이스는 가짜 구현을 사용 |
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
