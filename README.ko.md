# SleepLab for ResMed myAir

![ResMed myAir 대시보드 스크린샷](src/main/resources/static/image/screenshot.png)

ResMed myAir 치료 데이터를 확인하기 위한 웹 대시보드입니다.

운영 사이트: [https://myair.maxjang.com](https://myair.maxjang.com)

Java 17, Spring Boot, Gradle, Thymeleaf, Chart.js로 만들었습니다. ResMed 계정으로 myAir Okta 로그인 흐름을 거친 뒤 GraphQL 데이터를 기준으로 AHI, 누출, 마스크 착탈, 사용시간, myAir 수면 점수, 점수 구성, 기기 정보, 기기 이미지를 보여줍니다.

## 기능

- myAir Okta 로그인 흐름 사용
- 직접 붙여넣는 bearer 토큰 없음
- 개요, 추세, 기록 섹션
- 일별 치료 요약과 추세 그래프
- sleep, usage, AHI, mask, leak score 필드를 활용한 myAir 점수 구성 그래프
- myAir 장비 데이터 기반 ResMed 기기 모델과 기기 이미지
- 다크 운영 콘솔 UI
- 접고 펼칠 수 있는 사이드바와 스켈레톤 로딩 상태
- 영어, 한국어 UI
- 이메일만 저장하는 선택 기능
- 빌드 결과 이름: `myair-dashboard.jar`

## 테스트 범위

이 구현은 한국 myAir 계정과 APAC myAir 서비스 흐름을 기준으로 테스트했습니다. 대시보드에서 사용하는 히스토리 데이터에는 `sleepScore`, `usageScore`, `ahiScore`, `maskScore`, `leakScore`, `maskPairCount`가 포함되어 있습니다.

## 요구사항

- Java 17
- 유효한 myAir 계정
- ResMed myAir 서비스에 접속 가능한 네트워크

## 실행

로컬 개발에서는 비공개 `.env` 파일을 만들거나 셸에서 환경변수를 설정하세요. 실제 secret은 커밋하지 않습니다.

```bash
export MYAIR_API_KEY="..."
./gradlew bootRun
```

브라우저에서 아래 주소를 엽니다.

[http://localhost:8080/auth/login](http://localhost:8080/auth/login)

## 빌드

```bash
./gradlew clean bootJar
```

결과 파일:

```text
build/libs/myair-dashboard.jar
```

실행:

```bash
java -jar build/libs/myair-dashboard.jar
```

## 설정

myAir 데이터 요청에는 서로 다른 두 종류의 자격 정보가 사용됩니다.

- 사용자 자격 정보: 사용자는 myAir 이메일과 비밀번호로 로그인합니다. 서버는 ResMed Okta에서 access token을 받아 서버 HTTP 세션에만 보관합니다.
- 애플리케이션 자격 정보: myAir GraphQL 요청에는 앱 단위 `x-api-key`도 필요합니다. 이 값은 사용자별 값이 아니며, 최종 사용자가 입력하는 값이 아니라 서버 운영자가 설정해야 하는 값입니다.

호스팅 배포에서는 서버에 `MYAIR_API_KEY`를 설정합니다. 최종 사용자는 myAir 로그인 화면만 보면 됩니다.

공개 GitHub 저장소에는 실제 `MYAIR_API_KEY`를 하드코딩하거나 커밋하지 마세요. 배포 secret, 로컬 `.env`, 호스팅 제공자의 secret manager에 보관하세요.

필수 설정:

```bash
export MYAIR_API_KEY="..."
```

handset id, handset model, country, language, app version, user agent 같은 모바일 앱 호환 설정은 `src/main/resources/application.yml`에 있으며 환경변수로 덮어쓸 수 있습니다.

다국어 파일은 Spring 표준 메시지 번들 형식인 `.properties`를 사용합니다.

## 개인정보와 보안

- 사용자는 Spring Boot 서버를 통해 ResMed 계정으로 로그인합니다
- 비밀번호는 ResMed Okta 로그인 엔드포인트로 전송됩니다
- 이 앱은 비밀번호를 저장하지 않습니다
- myAir access token은 서버 HTTP 세션에 보관됩니다
- myAir 앱 키는 서버에만 있어야 하며 프론트엔드 JavaScript, HTML, 스크린샷, 로그, 공개 커밋에 노출하면 안 됩니다
- "이메일 저장"은 브라우저에 이메일 주소만 저장합니다
- CSRF 보호, no-store 응답, SameSite 세션 쿠키, 기본 브라우저 보안 헤더를 적용합니다

외부에 공개 배포하려면 HTTPS, 배포 secret, 엄격한 로그 정책, 의존성 취약점 점검, 일반적인 운영 보안 강화를 적용하세요. 이 앱은 건강 관련 치료 데이터를 다루므로 로그, 세션, 데이터베이스 스냅샷, 백업도 민감정보로 취급해야 합니다.

## 의료정보와 책임

이 프로젝트는 개인용 대시보드 뷰어입니다. 의료기기, 진단 도구, 치료 지침, 전문 의료진의 판단을 대체하는 도구가 아닙니다.

이 앱에 표시되는 모든 의료정보와 치료 데이터는 ResMed myAir 서비스에서 가져옵니다. 이 앱은 데이터를 직접 측정, 검증, 수정, 인증하거나 의학적으로 해석하지 않습니다.

이 프로젝트는 있는 그대로 제공됩니다. 작성자와 관리자는 데이터 정확성, 누락된 데이터, API 변경, 서비스 중단, 의학적 해석, 치료 판단, 기기 설정, 이 대시보드 사용으로 발생한 어떤 결과에 대해서도 책임지지 않습니다.

앱 사용, 데이터 해석, 그에 따른 모든 판단과 행동은 전적으로 사용자 책임입니다. 의료 관련 질문이 있거나 데이터가 예상과 다르면 공식 myAir 서비스를 확인하고 자격 있는 의료진에게 문의하세요.

## 관계

이 프로젝트는 독립 프로젝트입니다. ResMed와 제휴, 보증, 인증, 지원 관계가 아닙니다.
