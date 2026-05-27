# 인스타 판매 보조툴 - 실행 가이드

## 폴더 구조
```
insta-tool/
├── pom.xml
├── src/main/java/com/instatool/
│   ├── InstaToolApplication.java       ← 메인 실행 파일
│   ├── controller/MainController.java  ← API 라우터
│   ├── service/
│   │   ├── KakaoStoryService.java      ← 카카오스토리 수집
│   │   └── CaptionService.java         ← AI 캡션 생성
│   └── model/
│       ├── Product.java
│       └── CaptionRequest.java
└── src/main/resources/
    ├── application.properties          ← 설정파일
    └── templates/index.html            ← 화면
```

---

## 실행 방법

### 1. 사전 준비
- Java 8 이상 설치 확인: `java -version`
- Maven 설치 확인: `mvn -version`
  - 없으면: https://maven.apache.org/download.cgi

### 2. Claude API 키 설정 (AI 캡션 사용 시)
`src/main/resources/application.properties` 파일에서:
```
app.claude.api-key=YOUR_CLAUDE_API_KEY_HERE
```
→ https://console.anthropic.com 에서 API 키 발급 후 교체
※ API 키 없어도 기본 캡션 생성은 동작합니다

### 3. 빌드 & 실행
```bash
# 프로젝트 폴더로 이동
cd insta-tool

# 빌드 및 실행 (한 번에)
mvn spring-boot:run
```

### 4. 브라우저 접속
```
http://localhost:8080
```

---

## 사용 방법

1. **카카오 아이디/비번** 입력
2. **도매상인 스토리 아이디** 입력 (story.kakao.com/뒷부분)
3. **상품 불러오기** 클릭
4. 올릴 상품 **카드 클릭**해서 선택
5. **캡션 생성** 클릭 → AI가 캡션+해시태그 자동 생성
6. 캡션 수정 후 **전체 복사**
7. **이미지 저장** 클릭 → `./images/` 폴더에 저장됨
8. 인스타 앱에서 이미지 업로드 + 캡션 붙여넣기
9. **업로드 완료** 클릭 → 완료 처리

---

## 이미지 저장 위치
기본값: 프로젝트 폴더 내 `./images/`
변경하려면 `application.properties`에서:
```
app.image.save-path=C:/Users/본인이름/Desktop/판매이미지
```

---

## 문제 해결

| 증상 | 해결 방법 |
|------|-----------|
| `mvn` 명령어 없음 | Maven 설치 필요 |
| 포트 충돌 | application.properties에서 `server.port=8090`으로 변경 |
| 카카오 로그인 실패 | 더미 데이터로 테스트 가능 (로그인 없이도 UI 확인) |
| 이미지 안 보임 | 카카오스토리 로그인 세션 필요 |
