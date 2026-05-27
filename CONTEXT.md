# 인스타 판매 보조툴 - 프로젝트 컨텍스트

## 프로젝트 개요
인스타그램 의류 판매 반자동화 보조툴
카카오스토리에서 도매상인 게시글을 수집해서 인스타 업로드용 캡션+이미지를 자동 준비해주는 툴

---

## 현재 진행 상황
- [x] UI 프로토타입 완성 (HTML 대시보드)
- [x] Spring Boot 프로젝트 전체 구조 생성 완료
- [x] 이클립스 Import 완료 (D:\wownet\insta-tool\program)
- [ ] 카카오스토리 실제 로그인/수집 연동 테스트
- [ ] Claude API 캡션 생성 연동
- [ ] 이미지 다운로드 기능 테스트

---

## 기술 스택
- Java 8
- Spring Boot 2.7.18
- Thymeleaf (템플릿)
- Jsoup (카카오스토리 스크래핑)
- OkHttp (HTTP 클라이언트)
- 로컬 PC 실행 (localhost:8080)

---

## 프로젝트 구조
```
D:\wownet\insta-tool\program\
├── pom.xml
├── src/main/java/com/instatool/
│   ├── InstaToolApplication.java
│   ├── controller/MainController.java
│   ├── service/
│   │   ├── KakaoStoryService.java   ← 카카오스토리 수집
│   │   └── CaptionService.java      ← AI 캡션 생성
│   └── model/
│       ├── Product.java
│       └── CaptionRequest.java
└── src/main/resources/
    ├── application.properties
    └── templates/index.html
```

---

## 주요 API 엔드포인트
- POST /api/login       ← 카카오 로그인
- POST /api/fetch       ← 스토리 게시글 수집
- POST /api/caption     ← AI 캡션 생성
- POST /api/download    ← 이미지 다운로드
- POST /api/done        ← 업로드 완료 처리
- GET  /api/status      ← 연결 상태 확인

---

## 사용자 요구사항
- 카카오스토리: 도매상인 친구공개 게시글 (story.kakao.com/아이디)
- 카카오 로그인: 아이디/비밀번호 일반 로그인
- 판매 카테고리: 의류
- 가격/상품정보: 미노출 (카카오톡 문의 유도)
- 인스타 업로드: 반자동 (이미지+캡션 준비 후 직접 업로드)
- 상담: 카카오톡
- 결제: 무통장 입금

---

## application.properties 설정 필요 항목
```properties
app.claude.api-key=여기에_Claude_API_키_입력
app.image.save-path=./images
server.port=8080
```

---

## Claude Code에서 이어할 작업 요청 방법
이 파일을 Claude Code에 붙여넣고 아래처럼 말하면 됩니다:

"위 컨텍스트 확인했어. 이제 [작업내용] 해줘"

예시:
- "카카오스토리 실제 로그인 테스트 코드 작성해줘"
- "KakaoStoryService.java 수정해줘"
- "실행 오류 해결해줘"
