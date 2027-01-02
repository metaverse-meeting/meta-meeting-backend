# 썸플 기능·API 명세서

구현 전 초안입니다. 계약이 바뀌면 이 문서를 코드와 같은 PR에서 수정합니다.

## 명세에 반영한 결정

- **음성:** LiveKit Cloud를 사용합니다. 무료 플랜 한도는 월 5,000분, 동시 접속 100명입니다([요금표](https://livekit.com/pricing), 2026-12-31 확인).
- **가입 대학:** 만 19세 이상 전국 대학생을 받습니다. 학교 이메일은 .ac.kr 또는 운영진이 등록한 예외 도메인을 허용합니다.
- **캠퍼스 방:** 대기방은 캠퍼스마다 하나이고, 4명이 차서 시작하면 새 대기방을 엽니다. 동시 진행은 캠퍼스당 3개, 전체 최대 84명입니다.

* **신청권:** 모든 회원에게 한국 시간 자정 기준으로 하루 3회 무료로 지급합니다. 1차에서는 유료 판매를 하지 않습니다.
* **중도 이탈:** 그룹 대화 중 30초 안에 재접속하지 않으면 그룹을 종료합니다. 남은 3명에게만 신청권을 돌려줍니다.
* **실시간 상태:** Redis에 저장합니다. 그룹 대화의 단계는 신청권 차감과 함께 취소할 수 있도록 MySQL에 저장합니다.
* **귓속말 신고:** 신고할 때만 신고자 화면에 남은 대화를 함께 제출합니다. 조작될 수 있어 참고 자료로만 씁니다.

- **신청·입장:** 신청은 외부 폼으로 받고 운영진이 참가자를 선정합니다. 선정된 사람은 초대 코드로 입장합니다.

## 2. 기능 명세서

기획서 본문과 화면 시안에 있는 규칙을 옮겼습니다. 기획서에 없어 새로 채운 규칙은 (제안)으로 표시했습니다.

### 2.1 회원·이벤트

| ID | 기능 | 규칙 |
| --- | --- | --- |
| U-01 | 학교 이메일 인증 | .ac.kr 또는 운영진이 DB에 등록한 예외 도메인 허용. 인증번호 6자리, 5분 유효 (제안) |
| U-02 | 회원가입 | 학교 이메일 확인 후 닉네임, 성별, 만 나이(19세 이상), 전공을 입력. 아바타 자동 선택. MBTI와 이상형은 선택. 인스타그램 ID는 M-04에서 입력 |
| U-03 | 로그인·로그아웃 | 학교 이메일 재인증 또는 쿠키로 복귀. 로그아웃한 세션의 소켓 종료 |
| U-04 | 내 정보 | 조회, 수정, 탈퇴 (제안) |
| E-01 | 사전 신청 | 외부 폼으로 접수하고 운영진이 수요와 성비를 보고 참가자 선정. 백엔드 개발 없음 |
| E-02 | 이벤트 운영 | 정해진 날 하루만 광장 입장 가능. 신청 인원에 따라 여는 캠퍼스 수 조절 |
| E-03 | 초대 코드 입장 | 초대 코드와 행사 시간이 맞아야 광장 입장. 코드는 1인당 1개이며 처음 등록한 계정에서만 사용 |

### 2.2 광장

| ID | 기능 | 규칙 |
| --- | --- | --- |
| P-01 | 이동 | PC는 방향키나 바닥 클릭, 휴대폰은 방향패드 |
| P-02 | 참가자 표시 | 닉네임과 아바타만 공개. 학교, 나이 등은 보내지 않음 |
| P-03 | 전체 채팅 | 광장 전원에게 표시. 내 캐릭터 위에 말풍선 표시 |
| P-04 | 답글 | 글마다 답글 가능. 답글을 받은 사람에게만 알림 |
| P-05 | 장소 현황 | 캠퍼스별 상태 표시: 대기방의 성별 남은 자리, 내 자리 마감, 진행 중, 오늘은 닫힘. ‘진행 중’은 방 3개가 모두 진행 중일 때 표시 |
| W-01 | 귓속말 요청 | 가까이 있는 사람에게만 가능. 상대가 수락해야 시작. 20초 무응답이면 만료. 거절당하면 같은 상대에게 5분 뒤 다시 요청 가능 |
| W-02 | 귓속말 대화 | 1:1 글 대화. 시간 제한 없음. 두 캐릭터 위에 ‘귓속말 중’ 표시. 내용은 저장하지 않음 |
| W-03 | 귓속말 종료 | 어느 쪽이든 언제든 종료. 서로 멀어지거나 한쪽이 광장을 떠나도 종료 |

### 2.3 그룹 대화

| ID | 기능 | 규칙 |
| --- | --- | --- |
| G-01 | 캠퍼스 입장 | 소속 학교와 무관하게 입장. 신청권 1회 이상 필요. 신청권은 성별 구분 없이 하루 3회 무료 지급. 대기방에 배정되며 성별마다 2자리 |
| G-02 | 대기 취소 | 시작 전에는 나갈 수 있고 신청권은 줄지 않음 (제안) |
| G-03 | 자동 시작 | 여자 2명, 남자 2명이 모이면 시작하고 새 대기방을 엶. 캠퍼스당 동시 진행은 3개까지이며, 다 차면 하나가 끝난 뒤 대기방을 엶. 시작할 때 신청권 1회 차감 (제안) |
| G-04 | 자기소개 2분 | 머리 위에 학교, 학과, 나이, MBTI, 한 줄 문구 표시 |
| G-05 | 밸런스 질문 | A, B 중 선택. 선택은 모두에게 표시되고, 고르지 않으면 ‘선택 안 함’ 표시 |
| G-06 | 먼저 말할 사람 | 서버가 한 명을 지정. 다른 사람에게 넘길 수 있음 |
| G-07 | 이어서 이야기할 질문 | 현재 질문에 딸린 추가 질문 보기 |
| G-08 | 대화 15분 | 5분씩 3회. 5분마다 다음 질문 또는 이어 가기 투표. 다수결이며 동률이면 이어 가기 |
| G-09 | 음성 | 마이크 켜기·끄기, 말하는 사람 표시 |

### 2.4 호감 선택과 1:1 대화

| ID | 기능 | 규칙 |
| --- | --- | --- |
| M-01 | 호감 선택 | 이성 2명 중 1명을 비공개로 선택하거나 선택하지 않음. 제한 시간 30초 (제안) |
| M-02 | 결과 안내 | 서로 고른 경우에만 상대 공개. 그 외에는 모두 같은 문구. 제출 순서로 추측할 수 없도록 마감 시각에 함께 발송 (제안) |
| M-03 | 1:1 대화 | 서로 고른 두 사람이 5분간 음성 대화 |
| M-04 | 연결 의사 선택 | 제한 시간 60초. 둘 다 원할 때만 인스타그램 ID 공개. 아니면 이유 없이 광장으로 이동 |
| M-05 | 연결 다시 보기 | 이벤트 종료 후 24시간까지 인스타그램 ID 확인 가능 |

### 2.5 안전

| ID | 기능 | 규칙 |
| --- | --- | --- |
| S-01 | 신고 | 전체 채팅 글, 귓속말, 그룹 대화, 1:1 대화에서 가능. 귓속말은 신고할 때 화면에 남은 대화를 함께 제출하며, 제출 전에 이를 안내 |
| S-02 | 문의 | 광장의 ‘신고·문의’ 버튼에서 접수 |
| S-03 | 연결 끊김 | 30초 안에 재접속하면 복귀. 그룹 대화에서 넘으면 그룹을 종료하고 남은 3명에게 신청권 반환. 나간 사람은 반환 없음 |

## 3. API 명세서: REST

상태를 바꾸고 성공 여부를 확인해야 하는 동작은 REST로, 위치·채팅처럼 자주 오가는 데이터는 STOMP로 보냅니다. 이 장과 4장의 경로와 형식은 모두 구현 전 초안입니다.

### 3.1 공통 규칙

- 기본 경로: `/api/v1`
- 인증: `Authorization: Bearer {accessToken}`. 리프레시 토큰은 HttpOnly 쿠키로 전달
- 시각: ISO 8601, 한국 시간(`+09:00`)
- 타이머: 서버가 `endsAt`을 보내고 화면은 남은 시간만 계산

```json
{
  "success": false,
  "data": null,
  "error": { "code": "CAMPUS_SIDE_FULL", "message": "내 자리가 마감되었어요." }
}
```

성공하면 `data`에 결과가 들어가고 `error`는 `null`입니다. 아래 응답 예시는 `data` 안쪽만 적었습니다.

### 3.2 회원·이벤트

| 메서드 | 경로 | 설명 | 인증 | 기능 ID |
| --- | --- | --- | --- | --- |
| GET | `/auth/email/schools?query=` | 등록된 학교 검색 | 불필요 | ENT-06 |
| POST | `/auth/email/code` | 인증번호 발송 | 불필요 | U-01 |
| POST | `/auth/email/verify` | 인증번호 확인, 가입용 토큰 발급 | 불필요 | U-01 |
| POST | `/auth/onboarding` | 학교 이메일로 가입·로그인과 초대 등록 | 가입용 토큰 | ENT-08~09 |
| POST | `/auth/signup` | 기존 비밀번호 회원가입 | 가입용 토큰 | U-02 |
| POST | `/auth/login` | 로그인 | 불필요 | U-03 |
| POST | `/auth/reissue` | 액세스 토큰 재발급 | 쿠키 | U-03 |
| POST | `/auth/logout` | 로그아웃 | 필요 | U-03 |
| GET | `/users/nickname-check?nickname=` | 닉네임 중복 확인 | 불필요 | U-02 |
| GET | `/users/me` | 내 정보와 남은 신청권 조회 | 필요 | U-04 |
| PATCH | `/users/me` | 내 정보 수정 | 필요 | U-04 |
| DELETE | `/users/me` | 탈퇴 | 필요 | U-04 |
| POST | `/invitations/verify` | 초대 코드 확인(가입 전) | 불필요 | E-03 |
| POST | `/events/current/entry` | 내 계정에 초대 코드 등록 | 필요 | E-03 |
| GET | `/events/current/entry` | 내 등록과 마이크 상태 복원 | 필요 | ENT-05 |
| PUT | `/events/current/entry/microphone` | 마이크 확인 결과 저장 | 필요 | ENT-10~11 |
| GET | `/events/current` | 진행 중이거나 다음에 열릴 이벤트 | 불필요 | E-02 |

**썸플 진입 순서**

- 로그인 상태라면 먼저 `GET /events/current/entry`를 호출합니다. 토큰이 만료되면 `POST /auth/reissue`로 갱신합니다. 이메일 인증을 다시 해야 하는 기존 참가자는 초대 코드 재검증을 건너뛰고 아래 복귀 절차를 사용합니다.
- 처음 방문하면 초대 코드를 확인하고 `OPEN`일 때 학교 인증을 시작합니다. `GET /auth/email/schools?query=한국`은 등록된 학교명에 검색어를 포함하는 `{ "name": "한국대학교", "domain": "university.ac.kr" }` 목록을 최대 30건 반환합니다. 검색 결과에 없는 학교는 이름을 직접 입력할 수 있습니다.
- 모든 경로는 `/api/v1` 기준입니다. 브라우저에서 쿠키를 사용하려면 자격 증명 전송을 활성화합니다. Swagger UI에서는 **Authorize**에 액세스 토큰만 붙여 넣습니다.

**POST /auth/email/code**

요청은 `{ "email": "student@university.ac.kr", "school": "한국대학교" }`이고 응답의 `data`는 `{ "expiresIn": 300, "expiresInMs": 300000, "resendInMs": 60000 }`입니다. 등록된 도메인은 학교명이 일치해야 합니다. 미등록 도메인은 `.ac.kr`만 허용합니다. 이 경우 학교명은 본인이 입력한 표시명이며 인증 대상은 학교 이메일입니다. 이름 생략 시 등록명 또는 도메인을 사용합니다. 인증번호는 이메일로만 보냅니다. 동일한 이메일로 60초 안에 재발송을 요청하면 `EMAIL_CODE_RATE_LIMITED`를 반환합니다.

**POST /auth/email/verify**

요청은 `{ "email": "student@university.ac.kr", "code": "012345" }`이고 응답의 `data`는 `{ "signupToken": "eyJ...", "school": "한국대학교", "profileRequired": true }`입니다. 인증번호는 5분 동안 한 번만 쓸 수 있고, 5회 틀리면 폐기합니다. 재발송 시 기존 번호는 폐기합니다. 가입용 토큰은 10분간 유효하며 인증한 이메일, 학교 도메인, 가입 용도를 담습니다. 등록된 학교명이 있으면 함께 담습니다.

**POST /auth/onboarding**

```json
{
  "signupToken": "eyJ...",
  "code": "THUMPLE",
  "profile": {
    "nickname": "봄 하늘",
    "gender": "women",
    "age": 22,
    "major": "경영학과",
    "avatar": "woman-bob",
    "mbti": "ENFP",
    "ideal": "말이 잘 통하는 사람"
  }
}
```

- 신규 회원은 `profile`과 초대 코드가 필요합니다. 만 나이는 19세 이상, 닉네임은 2~10자, 전공은 1~30자입니다. `GET /users/nickname-check?nickname=봄하늘&eventId=7`로 행사 내 중복을 미리 확인합니다. 브라우저는 쿼리 값을 URL 인코딩합니다.
- 성별은 `women` 또는 `men`입니다. 여성 아바타는 `woman-`에 wave, bun, bob(기본), straight, ponytail 중 하나를 붙입니다. 남성은 `man-`에 beanie, wolf, crop(기본), perm, comma 중 하나를 붙입니다. MBTI와 이상형(최대 50자)은 비워도 됩니다. 성별과 인증한 학교는 수정할 수 없습니다.
- 기존 회원은 새로 받은 가입용 토큰만 보내 현재 행사로 복귀합니다. 새 행사에 처음 참가하면 `code`도 보냅니다. 기존 프로필을 유지하며, 미등록 회원의 코드 없는 입장은 `403 NOT_INVITED`입니다.
- 성공하면 HTTP 200, 리프레시 쿠키와 `{ "accessToken": "eyJ...", "userId": 12, "eventId": 7, "microphone": null, "canJoinGroup": false }`를 반환합니다. 프로필은 `GET /users/me`에서 읽습니다. 실패하면 계정 생성과 토큰 사용, 초대 등록을 함께 롤백합니다.
- `PUT /events/current/entry/microphone`으로 `{ "result": "READY" }` 또는 `{ "result": "SKIPPED" }`를 보냅니다. 이 요청과 `GET /events/current/entry`는 `eventId`, `microphone`(미확인 시 null), `canJoinGroup`을 반환합니다. 마이크를 건너뛰어도 광장 입장이 가능합니다. 그룹 신청에는 마이크 확인과 신청 마감 전이라는 두 조건 외에 캠퍼스 개방·신청권 검사도 필요합니다.

**기존 비밀번호 가입 경로 · POST /auth/signup 요청**

```json
{
  "signupToken": "eyJ...",
  "password": "********",
  "nickname": "별이",
  "gender": "FEMALE",
  "birthDate": "2003-05-12",
  "major": "경영",
  "mbti": "ENFP",
  "introduction": null,
  "avatarCode": "bear"
}
```

학교는 인증한 이메일 도메인으로 서버가 정합니다. 등록된 학교명이 없으면 도메인을 학교 표시값으로 사용합니다. 성공하면 HTTP 201과 `{ "userId": 12 }`를 반환하며, 가입이 완료된 토큰은 다시 사용할 수 없습니다.

이 경로의 닉네임은 공백 없이 2~12자이며, `GET /users/nickname-check`는 `{ "available": true }`를 반환합니다. 비밀번호는 8~72자이며 UTF-8 기준 최대 72바이트입니다. 만 나이는 한국 시간의 오늘과 생년월일로 계산합니다.

**로그인·재발급·로그아웃**

`POST /auth/login`은 `email`과 `password`를 받고, `POST /auth/reissue`는 `refreshToken` 쿠키를 받습니다. 두 요청 모두 `{ "accessToken": "eyJ..." }`와 새 리프레시 쿠키를 반환합니다. 액세스 토큰은 15분, 리프레시 토큰은 발급 후 7일 동안 유효합니다. 재발급에 성공하면 이전 리프레시 토큰을 폐기합니다.

쿠키는 `HttpOnly`, `SameSite=Strict`, `Path=/api/v1/auth/reissue`를 사용하고 개발 서버에서는 `Secure`를 추가합니다. 브라우저는 로그인과 재발급 요청에 자격 증명 전송을 활성화합니다. 로그아웃은 현재 서버 세션을 폐기하고 쿠키를 만료시키며 같은 로그인으로 연 모든 탭의 WebSocket을 닫습니다. 탈퇴하면 계정과 모든 로그인 세션을 삭제하고 모든 기기의 소켓을 닫습니다.

**이벤트 조회와 초대 코드 등록**

`GET /events/current`는 진행 중인 이벤트를 먼저 반환합니다. 진행 중인 이벤트가 없으면 가장 가까운 예정 이벤트를 반환하며, 예정 이벤트도 없으면 `404 NOT_FOUND`를 반환합니다. 응답은 한국 시간으로 표시합니다.

```json
{
  "eventId": 7,
  "name": "썸플 모임",
  "startsAt": "2027-01-15T13:00:00+09:00",
  "entryClosesAt": "2027-01-15T17:30:00+09:00",
  "endsAt": "2027-01-15T18:00:00+09:00",
  "status": "UPCOMING",
  "openCampusKeys": ["erica", "hufs"]
}
```

시간은 시작 시각을 포함하고 종료 시각을 제외합니다. 시간이 겹치면 시작 시각이 가장 늦은 진행 이벤트를 사용합니다. 광장 `plaza`는 행사 시간 동안 열리고, 캠퍼스는 `openCampusKeys`에 있는 항목만 열립니다.

`POST /invitations/verify`와 `POST /events/current/entry`의 요청은 `{ "code": "ABCD1234" }`입니다. 코드는 영문과 숫자 6~32자이며 대소문자를 구별하지 않습니다. 확인 응답은 `{ "eventId": 7, "status": "UPCOMING", "opensInMs": 120000 }`, 등록 응답은 `{ "eventId": 7 }`입니다. 시작 전은 `UPCOMING`, 신규 입장 가능은 `OPEN`, 신규 입장 마감부터 행사 종료 전까지는 `CLOSED`입니다. 마감 후에도 기존 등록 계정은 광장에 복귀할 수 있습니다.

- 확인은 가입 전에 호출할 수 있으며, 종료되지 않은 이벤트의 미등록 코드를 확인합니다. 코드 사용 여부는 확인 요청으로 바뀌지 않습니다.
- 계정 등록은 로그인 후 진행 중인 이벤트에서만 가능합니다. 코드 하나를 한 계정에 등록하고, 계정마다 이벤트별로 하나만 등록할 수 있습니다. 같은 계정에서 같은 코드를 다시 등록하면 성공 응답을 반환합니다.
- 공간의 `/app/spaces/{spaceKey}/enter` 요청이 입장 조건을 충족하지 않으면 `/user/queue/errors`로 `ERROR`를 보냅니다. 행사 시간 밖은 `EVENT_NOT_OPEN`, 미등록 계정은 `NOT_INVITED`, 닫힌 캠퍼스는 `CAMPUS_NOT_AVAILABLE`입니다.

**GET /users/me 응답**

```json
{
  "userId": 12,
  "onboardingCompleted": true,
  "profile": {
    "nickname": "별이",
    "avatarCode": "bear",
    "university": "상명대",
    "major": "경영",
    "age": 23,
    "mbti": "ENFP",
    "introduction": null,
    "gender": "women",
    "ideal": null
  },
  "remainingTickets": 3
}
```

프론트는 광장 접속 전에 이 API로 `userId`, `onboardingCompleted`, `profile.nickname`, `profile.avatarCode`를 확인합니다. 가입이 완료되면 `onboardingCompleted`는 `true`입니다. `remainingTickets`는 한국 시간으로 오늘 남은 신청권입니다. 프로필 수정 응답에서도 같은 값을 반환합니다. 사용하지 않은 신청권은 다음 날로 이월되지 않습니다. 신청권 반환이 자정을 넘으면 원래 차감한 날짜에 반영됩니다.

`PATCH /users/me`는 `nickname`, `major`, `mbti`, `ideal`, `introduction`, `avatarCode` 중 변경할 필드만 받습니다. MBTI와 이상형, 한 줄 소개를 지울 때는 빈 문자열을 보냅니다. 응답 형식은 `GET /users/me`와 같습니다.

### 3.3 광장·귓속말

| 메서드 | 경로 | 설명 | 기능 ID |
| --- | --- | --- | --- |
| GET | `/plaza` | 참가자와 위치 조회(보조용). 입장할 때는 STOMP SNAPSHOT 사용 | P-01, P-02 |
| GET | `/plaza/messages?cursor=&size=30` | 이전 전체 채팅 조회 | P-03, P-04 |
| GET | `/campuses` | 캠퍼스 현황 | P-05 |
| POST | `/whispers` | 귓속말 요청 | W-01 |
| POST | `/whispers/{whisperId}/accept` | 수락 | W-01 |
| POST | `/whispers/{whisperId}/reject` | 거절 | W-01 |
| DELETE | `/whispers/{whisperId}` | 종료 | W-03 |

**GET /campuses 응답**

```json
[
  {
    "campusId": 7, "spaceKey": "erica",
    "name": "한양대 ERICA",
    "place": "호수공원",
    "status": "OPEN", "runningSessions": 1, "maxSessions": 3,
    "female": { "current": 1, "capacity": 2 },
    "male": { "current": 1, "capacity": 2 }
  }
]
```

`status`는 `OPEN`, `MY_SIDE_FULL`, `IN_PROGRESS`, `CLOSED` 중 하나입니다. `MY_SIDE_FULL`은 요청한 사람의 성별 기준입니다.

`female`과 `male`은 현재 대기방의 인원입니다. `IN_PROGRESS`는 `runningSessions`가 `maxSessions`에 도달해 대기방이 없는 상태입니다.

**POST /whispers 요청과 응답**

```json
{ "targetUserId": 34 }
```

```json
{ "whisperId": "w_81f2", "status": "PENDING", "expiresAt": "2026-12-31T15:21:30+09:00" }
```

### 3.4 그룹 대화

| 메서드 | 경로 | 설명 | 기능 ID |
| --- | --- | --- | --- |
| POST | `/campuses/{campusId}/entries` | 캠퍼스 입장 | G-01, G-03 |
| DELETE | `/campuses/{campusId}/entries/me` | 대기 취소 | G-02 |
| GET | `/group-sessions/{sessionId}` | 현재 단계 조회, 재접속 복구 | G-04, S-03 |
| POST | `/group-sessions/{sessionId}/voice-token` | 음성 방 입장 토큰 | G-09 |
| GET | `/questions/{questionId}` | 회차 알림의 질문 ID로 밸런스 질문 조회 | G-05, G-07 |
| PUT | `/group-sessions/{sessionId}/rounds/{round}/answer` | A, B 선택 | G-05 |
| POST | `/group-sessions/{sessionId}/rounds/{round}/pass` | 먼저 말할 차례 넘기기 | G-06 |
| PUT | `/group-sessions/{sessionId}/rounds/{round}/vote` | 다음 질문 또는 이어 가기 투표 | G-08 |
| PUT | `/group-sessions/{sessionId}/pick` | 호감 선택 제출 | M-01 |
| DELETE | `/group-sessions/{sessionId}/members/me` | 중도 퇴장 | S-03 |

**GET /questions/{questionId} 응답**

로그인이 필요합니다. 응답의 `data`는 아래 그룹 세션 응답의 `question`과 같은 형식입니다. `followUps`는 운영진이 정한 순서로 반환하며 후속 질문이 없으면 빈 배열입니다. 새 회차의 후보에서 제외한 질문도 이미 받은 ID로 다시 조회할 수 있습니다.

질문 ID는 양의 정수입니다. 잘못된 ID는 `400 INVALID_INPUT`, 존재하지 않는 질문은 `404 NOT_FOUND`를 반환합니다.

**POST /campuses/{campusId}/entries 응답**

```json
{ "campusId": 7, "status": "WAITING", "sessionId": null }
```

네 번째 사람이 들어오면 `status`는 `STARTED`가 되고 `sessionId`가 채워집니다. 먼저 기다리던 세 명은 `/user/queue/notifications`로 시작 알림을 받습니다.

**GET /group-sessions/{sessionId} 응답**

```json
{
  "sessionId": 501,
  "campus": { "campusId": 7, "name": "한양대 ERICA", "place": "호수공원" },
  "stage": "TALK",
  "round": 1,
  "stageEndsAt": "2026-12-31T15:32:00+09:00",
  "talkEndsAt": "2026-12-31T15:42:00+09:00",
  "question": {
    "questionId": 21,
    "title": "친구와 함께 여행을 간다면?",
    "optionA": "맛집과 관광지를 미리 찾아 알차게 여행하기",
    "optionB": "그날 기분에 따라 새로운 곳을 발견하기",
    "followUps": ["가장 기억에 남는 여행은?"]
  },
  "firstSpeakerId": 34,
  "members": [
    {
      "userId": 34,
      "nickname": "나무",
      "avatarCode": "cat",
      "university": "한양대 ERICA",
      "major": "컴퓨터",
      "age": 24,
      "mbti": "ISFJ",
      "introduction": "자기 이야기를 잘하는 사람",
      "answer": "A"
    }
  ]
}
```

`round`는 자기소개에서 0입니다. `campus.name`, `campus.place`, `talkEndsAt`, `question`, `firstSpeakerId`, `members[].answer`는 해당 기능을 구현할 때 추가합니다.

`stage`는 `INTRO`(2분), `TALK`(5분씩 3회), `PICK`, `ENDED` 순서로 바뀝니다. 시안의 진행 막대 5칸은 `INTRO`, `TALK` 1\~3회, `PICK`에 대응합니다.

이탈로 끝나면 서버는 `MEMBER_LEFT`에 이어 `STAGE_CHANGED`를 보냅니다. 이때 `stage`는 `ENDED`, `endReason`은 `MEMBER_LEFT`이고, 남은 3명의 신청권은 서버가 자동으로 돌려줍니다. 직접 퇴장한 경우에는 30초를 기다리지 않고 바로 종료합니다.

| 요청 | 본문 |
| --- | --- |
| `answer` | `{ "choice": "A" }` 또는 `"B"` |
| `vote` | `{ "choice": "NEXT" }` 또는 `"STAY"` |
| `pick` | `{ "targetUserId": 34 }`, 선택하지 않으면 `null` |

`pick` 응답은 접수 여부만 담습니다. 상대가 나를 골랐는지는 어떤 응답에도 넣지 않습니다.

**POST /group-sessions/{sessionId}/voice-token 응답**

```json
{ "serverUrl": "wss://{project}.livekit.cloud", "roomName": "group-501", "token": "eyJ..." }
```

화면은 이 값으로 LiveKit에 직접 접속합니다. 1:1 대화의 `voice-token`도 응답 형식이 같습니다.

### 3.5 1:1 대화·연결

| 메서드 | 경로 | 설명 | 기능 ID |
| --- | --- | --- | --- |
| GET | `/pair-sessions/{pairId}` | 1:1 대화 상태 조회 | M-03 |
| POST | `/pair-sessions/{pairId}/voice-token` | 음성 방 입장 토큰 | M-03 |
| PUT | `/pair-sessions/{pairId}/decision` | 연결 의사와 동의 시 본인 인스타그램 ID 제출 | M-04 |
| GET | `/connections` | 연결된 상대와 인스타그램 ID | M-05 |

**PUT /pair-sessions/{pairId}/decision 요청**

동의하면 `{ "connect": true, "instagramId": "namu_insta" }`를 보냅니다. ID는 영문, 숫자, 마침표, 밑줄로 1~30자이며 앞의 `@`는 제거해 저장합니다. 거절할 때는 `{ "connect": false }`를 보냅니다.

1:1 대화 종료 뒤 참가자마다 60초 안에 한 번 제출할 수 있습니다. 접수 응답의 `data`는 `null`입니다. 두 사람이 응답했거나 시간이 다 되면 결과를 본인 알림으로 보냅니다. 미참가자는 `403 NOT_SESSION_MEMBER`, 중복·시간 초과 제출은 `409 STAGE_CLOSED`입니다.

**GET /connections 응답**

서로 동의한 상대만 조회됩니다. `expiresAt`은 해당 행사의 종료 시각에 24시간을 더한 한국 시각이며, 이 시각이 되면 목록에서 빠집니다.

```json
[
  {
    "nickname": "나무",
    "avatarCode": "cat",
    "instagramId": "namu_insta",
    "expiresAt": "2027-01-01T23:59:59+09:00"
  }
]
```

### 3.6 신고·문의

| 메서드 | 경로 | 설명 | 기능 ID |
| --- | --- | --- | --- |
| POST | `/reports` | 신고 | S-01 |
| POST | `/inquiries` | 문의 | S-02 |

두 API 모두 로그인한 회원의 계정으로 접수합니다. 성공하면 HTTP `201`과 함께 `data`에 신고는 `{ "reportId": 123 }`, 문의는 `{ "inquiryId": 456 }`을 반환합니다.

**POST /reports 요청**

```json
{
  "targetUserId": 34,
  "context": "PLAZA_CHAT",
  "contextId": "9012",
  "reason": "HARASSMENT",
  "detail": "불쾌한 말을 반복했어요."
}
```

`targetUserId`는 본인을 제외한 회원 ID입니다. `context`는 `PLAZA_CHAT`, `WHISPER`, `GROUP`, `PAIR` 중 하나입니다. `contextId`에는 해당 채팅 글 또는 대화의 ID를 문자열로 보냅니다(최대 64자). `reason`은 필수이며 최대 50자, `detail`은 선택이며 최대 1,000자입니다. 존재하지 않는 대상은 `404 NOT_FOUND`, 자기 신고와 잘못된 입력은 `400 INVALID_INPUT`입니다.

`WHISPER` 신고에만 `transcript`가 필요합니다. 제출 전에 “현재 화면에 남은 귓속말이 신고와 함께 전송됩니다.”라고 안내합니다. 신고자와 대상의 메시지를 화면 순서대로 1~100개 보냅니다. 각 메시지에 발신자 ID, 본문(최대 300자), 시간대가 포함된 전송 시각을 담습니다. 운영진은 신고자가 제출한 대화를 참고 자료로 사용합니다.

```json
{
  "targetUserId": 34,
  "context": "WHISPER",
  "contextId": "w_81f2",
  "reason": "HARASSMENT",
  "detail": "불쾌한 말을 반복했어요.",
  "transcript": [
    { "senderId": 34, "content": "...", "sentAt": "2026-12-31T15:20:10+09:00" }
  ]
}
```

**POST /inquiries 요청**

```json
{ "content": "신청권 사용 내역을 확인하고 싶습니다." }
```

`content`에는 공백 외 문자를 포함해 최대 2,000자까지 입력할 수 있습니다.

### 3.7 주요 오류 코드

| HTTP | 코드 | 상황 |
| --- | --- | --- |
| 400 | `INVALID_INPUT` | 요청 형식이나 입력값이 잘못됨 (공통) |
| 403 | `FORBIDDEN` | 접근 권한 없음 (공통) |
| 404 | `NOT_FOUND` | 없는 경로나 정보 (공통) |
| 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 메서드 (공통) |
| 500 | `INTERNAL_SERVER_ERROR` | 서버 내부 오류 (공통) |
| 400 | `INVALID_EMAIL_DOMAIN` | .ac.kr이나 예외 도메인이 아닌 이메일 |
| 400 | `INVALID_VERIFICATION_CODE` | 인증번호 불일치 |
| 400 | `EMAIL_CODE_EXPIRED` | 만료되었거나 이미 소진한 번호 |
| 400 | `EMAIL_CODE_EXHAUSTED` | 다섯 번째 오입력 |
| 403 | `ENTRY_CLOSED` | 신규 입장 및 그룹 신청 마감 |
| 403 | `MICROPHONE_REQUIRED` | 그룹 신청 전 마이크 미확인 |
| 429 | `EMAIL_CODE_RATE_LIMITED` | 같은 이메일로 60초 이내 재발송 요청 |
| 503 | `EMAIL_DELIVERY_FAILED` | SMTP 서버에서 인증 메일 발송 실패 |
| 401 | `INVALID_TOKEN` | 토큰 없음 또는 만료 |
| 403 | `EVENT_NOT_OPEN` | 이벤트 시간이 아님 |
| 400 | `INVALID_INVITE_CODE` | 코드 없음, 만료, 사용 완료, 이벤트 불일치 또는 계정의 두 번째 코드 등록 |
| 403 | NOT\_INVITED | 초대 코드를 등록하지 않은 계정 |
| 403 | UNDERAGE | 만 19세 미만 |
| 403 | `NOT_SESSION_MEMBER` | 해당 대화의 참가자가 아님 |
| 409 | `NICKNAME_DUPLICATED` | 닉네임 중복 |
| 409 | `EMAIL_DUPLICATED` | 이미 가입한 이메일 |
| 401 | `INVALID_CREDENTIALS` | 로그인 이메일 또는 비밀번호 불일치 |
| 409 | `NO_TICKET` | 남은 신청권 없음 |
| 409 | `CAMPUS_SIDE_FULL` | 내 성별 자리 마감 |
| 409 | `CAMPUS_NOT_AVAILABLE` | 방 3개가 모두 진행 중이거나 닫힌 캠퍼스 |
| 409 | `ALREADY_IN_SESSION` | 이미 대기 또는 대화 중 |
| 409 | `WHISPER_TOO_FAR` | 상대가 가까이 있지 않음 |
| 409 | `WHISPER_BUSY` | 상대가 다른 귓속말 중 |
| 409 | `STAGE_CLOSED` | 제출 시간이 지남 |

## 4. API 명세서: WebSocket(STOMP)

공간 입장 검사가 성공하면 서버가 내부 메시지 헤더 `eventId`를 설정합니다. 캠퍼스는 신청 시 `EventAdmissions.requireGroupEntry(userId, campusKey)`가 반환한 행사 ID를 대기방에 저장하고 `GroupSessionStarter.startSession(eventId, campusId, userIds)`에 전달합니다. 그룹과 1:1은 그 ID를 유지해 `ConnectionStarter.startDecision`에 넘깁니다.

그룹 및 1:1 토픽은 구독 시점과 메시지를 전달하는 시점에 `ConversationMembership.includes`로 참가자를 확인합니다. 그룹은 진행 중인 방의 실제 참가자만 허용합니다. 1:1 토픽은 해당 도메인의 참가자 판정이 연결될 때까지 차단합니다. 소켓 종료 처리는 Spring 단일 브로커 인스턴스 기준입니다.

연결 주소는 `/ws`이고, `CONNECT` 헤더에 `Authorization: Bearer {accessToken}`을 넣습니다. 클라이언트는 `/app/` 경로로 보내고 `/topic/` 또는 `/user/queue/` 아래의 명시적인 경로를 구독합니다. 음성은 STOMP가 아니라 LiveKit(WebRTC)으로 오갑니다.

### 4.1 보내기

`{spaceKey}`는 `plaza`, `kangnam`, `khu`, `dongduk`, `inu`, `smu`, `hufs`, `erica` 중 하나입니다.

| 경로 | 설명 | 본문 |
| --- | --- | --- |
| `/app/spaces/{spaceKey}/enter` | 공간 입장. 이전 공간에서는 자동 퇴장 | `{}` |
| `/app/spaces/{spaceKey}/move` | 위치 전송. 초당 최대 15회 | `{ "x": 1408, "y": 1136, "dir": "LEFT", "moving": true }` |
| `/app/spaces/{spaceKey}/chat` | 채팅. 최대 300자, 초당 5건. 답글이면 `parentId` 포함 | `{ "content": "지금 갈게요", "parentId": 9012 }` |
| `/app/whispers/{whisperId}/message` | 귓속말. 최대 300자 | `{ "content": "안녕하세요!" }` |

`dir`은 `UP`, `DOWN`, `LEFT`, `RIGHT` 중 하나입니다.

### 4.2 받기

| 경로 | 받는 사람 | 이벤트 |
| --- | --- | --- |
| `/user/queue/space` | 본인 | `ENTERED` |
| `/user/queue/session` | 본인 | `SESSION_REPLACED`: 다른 탭에서 접속해 현재 연결 종료 |
| `/user/queue/errors` | 본인 | `ERROR`: `code`, `message` |
| `/topic/spaces/{spaceKey}/presence` | 공간 전원 | `SNAPSHOT`, `JOINED`, `LEFT`, `WHISPERING`, `WHISPER_ENDED` |
| `/topic/spaces/{spaceKey}/positions` | 공간 전원 | `POSITIONS`: 바뀐 위치를 묶어서 전송 |
| `/topic/spaces/{spaceKey}/chat` | 공간 전원 | `SPACE_MESSAGE` |
| `/topic/campuses` | 접속자 전원 | `CAMPUS_UPDATED` |
| `/topic/group-sessions/{sessionId}` | 그룹 4명 | `STAGE_CHANGED`, `ANSWER_UPDATED`, `SPEAKER_CHANGED`, `VOTE_RESULT`, `MEMBER_LEFT` |
| `/topic/pair-sessions/{pairId}` | 1:1 대화 2명 | `PAIR_STAGE_CHANGED`, `MEMBER_LEFT` |
| `/user/queue/whispers` | 본인 | `WHISPER_REQUESTED`, `WHISPER_ACCEPTED`, `WHISPER_CLOSED`, `WHISPER_MESSAGE` |
| `/user/queue/notifications` | 본인 | `REPLY_RECEIVED`, `GROUP_STARTED`, `PICK_RESULT`, `CONNECTION_RESULT` |

`/topic/campuses`는 모두에게 같은 내용을 보내므로 `MY_SIDE_FULL`을 담지 않습니다. 화면이 성별 인원으로 직접 판단합니다.

그룹과 1:1 대화 경로는 구독할 때 서버가 참가자인지 확인합니다.

### 4.3 메시지 예시

모든 이벤트는 `type`, `data`, `sentAt`으로 구성합니다. `sentAt`이 없으면 프론트가 메시지를 버리므로 반드시 넣습니다. 아래 `STAGE_CHANGED`와 `PICK_RESULT` 예시에서는 `sentAt`을 생략했습니다.

**ENTERED**

```json
{
  "type": "ENTERED",
  "data": { "spaceKey": "plaza", "mapCode": "plaza_02", "spawn": { "x": 1408, "y": 1136 } },
  "sentAt": "2026-12-31T15:20:00+09:00"
}
```

**SNAPSHOT**

```json
{
  "type": "SNAPSHOT",
  "data": {
    "players": [
      { "userId": 34, "nickname": "나무", "avatarCode": "cat", "x": 1452, "y": 1136, "dir": "DOWN" }
    ]
  },
  "sentAt": "2026-12-31T15:20:00+09:00"
}
```

`JOINED`는 `players` 항목에서 `dir`을 뺀 형식입니다. `LEFT`는 `userId`만 담습니다. `POSITIONS`의 `players` 항목은 `userId`, `x`, `y`, `dir`, `moving`입니다.

**SPACE\_MESSAGE**

```json
{
  "type": "SPACE_MESSAGE",
  "data": {
    "messageId": 9013,
    "parentId": 9012,
    "userId": 41,
    "nickname": "하루",
    "content": "지금 갈게요"
  },
  "sentAt": "2026-12-31T15:22:00+09:00"
}
```

**STAGE\_CHANGED**

```json
{
  "type": "STAGE_CHANGED",
  "data": {
    "stage": "TALK",
    "round": 2,
    "stageEndsAt": "2026-12-31T15:37:00+09:00",
    "questionId": 22,
    "firstSpeakerId": 12
  }
}
```

**PICK\_RESULT**: 서로 고른 경우

```json
{ "type": "PICK_RESULT", "data": { "matched": true, "pairId": 77, "partnerId": 34 } }
```

**PICK\_RESULT**: 그 외 모든 경우

```json
{ "type": "PICK_RESULT", "data": { "matched": false } }
```

**CONNECTION_RESULT**는 `/user/queue/notifications`로 두 참가자에게 각각 전송합니다. 서로 동의한 경우 `data`는 `{ "connected": true, "instagramId": "namu_insta", "expiresAt": "2027-01-01T23:59:59+09:00" }`처럼 상대의 ID를 담습니다. 이외의 경우 `data`는 `{ "connected": false }`입니다.

### 4.4 입장·공간 이동·복구 순서

1. `GET /users/me`로 온보딩 완료 여부를 확인하고 `/ws`에 연결합니다.
2. `/user/queue/space`, `/user/queue/session`, `/user/queue/errors`를 구독합니다.
3. `/app/spaces/plaza/enter`를 보내고 `ENTERED`를 받습니다.
4. 해당 공간의 `presence`, `positions`, `chat`을 구독합니다. `presence`를 구독하면 서버가 `SNAPSHOT`을 보냅니다.
5. 다른 공간으로 갈 때는 이전 공간 구독을 끊고 새 `spaceKey`로 3번부터 반복합니다.

공간 입장은 걸어서 들어가는 동작이고, 그룹 대기 신청은 `POST /campuses/{campusId}/entries`로 따로 합니다.

재접속하면 `GET /sessions/active`로 진행 중인 대화를 확인합니다. 대화가 있으면 해당 세션을 조회하고 `voice-token`을 다시 받습니다. 없으면 광장 입장부터 시작합니다. 끊긴 동안에도 `stageEndsAt`은 바뀌지 않습니다.

```json
{ "type": "GROUP", "sessionId": 501, "reconnectUntil": "2026-12-31T15:33:30+09:00" }
```

`type`은 `GROUP`, `PAIR`, `NONE` 중 하나입니다. `NONE`이면 나머지 값은 `null`입니다.

### 4.5 좌표계

프론트 레포의 `docs/ARCHITECTURE.md`와 `plazaMap.ts`, `spaces.ts`를 기준으로 합니다. 원점은 왼쪽 위, 오른쪽이 +X, 아래가 +Y입니다. 1px이 1단위이고 캐릭터의 발 위치가 좌표입니다.

| 항목 | 광장 | 캠퍼스 7곳 공통 |
| --- | --- | --- |
| 월드 크기 | 2816 × 1872 | 1440 × 810 |
| `mapCode` (제안) | `plaza_02` | `campus_01` |
| 기준 스폰 | (1408, 1136) | (720, 665) |
| 발 여유 | 9 | 9 |
| 포털 반경 | 70 | 62 |
| 광장 복귀 포털 | - | (720, 752) |
| 그룹 신청 지점 | - | (920, 625) |

| `spaceKey` | 광장의 포털 위치 |
| --- | --- |
| `kangnam` | (922, 92) |
| `khu` | (1410, 92) |
| `dongduk` | (1894, 92) |
| `inu` | (106, 936) |
| `smu` | (2714, 936) |
| `hufs` | (922, 1788) |
| `erica` | (1894, 1788) |

- **이동 검증 (제안):** 서버는 월드 경계와 발 여유, 전송 빈도만 검사합니다. 장애물 충돌은 1차에서 프론트가 처리합니다.
- **스폰 (제안):** 서버는 `plazaMap.ts`의 `START_POSITIONS` 16곳 중 비어 있는 곳을 배정합니다.
- **귓속말 거리 (제안):** 80 이하일 때 요청할 수 있습니다. 서버에 저장된 위치로 판정합니다.
- **프론트 변경 필요:** STOMP 모드는 현재 `plaza_01`(1152 × 768)만 허용합니다. 새 `mapCode`와 좌표를 받도록 함께 바꿔야 합니다.
