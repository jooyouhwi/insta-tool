package com.instatool.service;

import com.instatool.model.Product;
import io.github.bonigarcia.wdm.WebDriverManager;
import okhttp3.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.File;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class KakaoStoryService {

    private static final Logger log = LoggerFactory.getLogger(KakaoStoryService.class);

    @Value("${app.image.save-path}")
    private String imageSavePath;

    private WebDriver driver;
    private OkHttpClient httpClient;

    private List<Product> productCache = new ArrayList<>();
    private boolean loggedIn = false;

    @PostConstruct
    public void init() {
        new File(imageSavePath).mkdirs();
        httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .build();
    }

    @PreDestroy
    public void destroy() {
        closeDriver();
    }

    // ─────────────────────────────────────────────────────────
    // 드라이버 초기화 / 종료
    // ─────────────────────────────────────────────────────────

    private void initDriver() {
        closeDriver();
        WebDriverManager.chromedriver().setup();

        ChromeOptions opts = new ChromeOptions();
        opts.addArguments("--no-sandbox");
        opts.addArguments("--disable-dev-shm-usage");
        opts.addArguments("--disable-blink-features=AutomationControlled");
        opts.addArguments("--start-maximized");
        opts.addArguments("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        opts.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
        opts.setExperimentalOption("useAutomationExtension", false);

        driver = new ChromeDriver(opts);
        log.info("Chrome 브라우저 실행 완료");
    }

    private void closeDriver() {
        if (driver != null) {
            try { driver.quit(); } catch (Exception ignored) {}
            driver = null;
        }
    }

    // 드라이버 세션이 살아있는지 확인
    private boolean isDriverAlive() {
        if (driver == null) return false;
        try {
            driver.getCurrentUrl();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────
    // 카카오 로그인
    // ─────────────────────────────────────────────────────────

    public boolean login(String kakaoId, String kakaoPw) {
        // 이미 로그인 상태이고 드라이버가 살아있으면 재로그인 생략
        if (loggedIn && driver != null) {
            try {
                driver.getCurrentUrl();
                log.info("이미 로그인 상태 - 재로그인 생략");
                return true;
            } catch (Exception e) {
                log.warn("드라이버 종료됨 - 재로그인 진행");
                loggedIn = false;
            }
        }

        try {
            initDriver();
            log.info("카카오 로그인 시도: {}", kakaoId);

            driver.get("https://accounts.kakao.com/login?continue=https%3A%2F%2Fstory.kakao.com%2F");

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

            // ID 입력
            WebElement idInput = wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector("input[name='loginId'], input[type='email'], input[type='text']")));
            idInput.clear();
            idInput.sendKeys(kakaoId);
            Thread.sleep(400);

            // 비밀번호 입력
            WebElement pwInput = wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector("input[type='password'], input[name='password']")));
            pwInput.clear();
            pwInput.sendKeys(kakaoPw);
            Thread.sleep(400);

            // 로그인 버튼
            WebElement loginBtn = driver.findElement(
                    By.cssSelector("button[type='submit'], .btn_g.highlight, .submit_btn, .btn_login"));
            loginBtn.click();

            // story.kakao.com 리다이렉트 대기 (2단계 인증 포함 최대 60초)
            log.info("로그인 처리 중... 2단계 인증이 있으면 브라우저에서 완료해주세요 (최대 60초 대기)");
            new WebDriverWait(driver, Duration.ofSeconds(60)).until(
                    d -> d.getCurrentUrl().startsWith("https://story.kakao.com"));

            Thread.sleep(2000);
            loggedIn = true;
            log.info("카카오 로그인 성공: {}", driver.getCurrentUrl());
            return true;

        } catch (Exception e) {
            log.error("카카오 로그인 실패: {}", e.getMessage());
            loggedIn = false;
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────
    // 카카오스토리 게시글 수집
    // ─────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    public List<Product> fetchStoryPosts(String storyUserId, int count) {
        // 드라이버 자체가 없으면 로그인 필요
        if (driver == null || !loggedIn) {
            loggedIn = false;
            log.warn("Chrome 드라이버 없음 → 재로그인 필요");
            throw new IllegalStateException("로그인이 필요합니다. 먼저 카카오 로그인을 해주세요.");
        }

        productCache.clear();
        try {
            String storyUrl = "https://story.kakao.com/" + storyUserId;
            log.info("스토리 수집 시작: {}", storyUrl);

            driver.get(storyUrl);
            Thread.sleep(4000);

            JavascriptExecutor js = (JavascriptExecutor) driver;

            // ① 무한스크롤: 게시글 추가 로드
            int scrolls = Math.max(3, count / 4);
            for (int i = 0; i < scrolls; i++) {
                js.executeScript("window.scrollTo(0, document.body.scrollHeight)");
                Thread.sleep(2500);
                log.debug("무한스크롤 {}회", i + 1);
            }

            // ② lazy load 이미지 강제 로드 (스크롤 위치 무관하게 전체 처리)
            js.executeScript(
                "document.querySelectorAll('img[data-src]').forEach(function(img){" +
                "  img.src = img.getAttribute('data-src');" +
                "});" +
                "document.querySelectorAll('img[data-original]').forEach(function(img){" +
                "  img.src = img.getAttribute('data-original');" +
                "});" +
                "document.querySelectorAll('img[data-lazy]').forEach(function(img){" +
                "  img.src = img.getAttribute('data-lazy');" +
                "});" +
                "document.querySelectorAll('img[data-lazy-src]').forEach(function(img){" +
                "  img.src = img.getAttribute('data-lazy-src');" +
                "});"
            );
            log.info("lazy load 이미지 강제 로드 완료");
            Thread.sleep(2000); // 이미지 실제 로드 대기

            // 실제 카카오스토리 DOM 구조 기반 추출
            // area_image = 게시글 이미지 컨테이너 클래스 (실제 확인)
            // story-img.kakaocdn.net = 실제 스토리 이미지 도메인
            String script =
                "var results = [];" +
                "var seenUrl = {};" +
                "function getImgSrc(img) {" +
                "  return img.src || img.getAttribute('data-src') || img.getAttribute('data-original') || '';" +
                "}" +
                "function isStoryImg(src) {" +
                "  return src && src.indexOf('story-img.kakaocdn.net') > -1;" +
                "}" +
                // .area_image 컨테이너 기준으로 게시글 묶기
                "var imgContainers = document.querySelectorAll('.area_image, .story_img');" +
                "imgContainers.forEach(function(container) {" +
                // 게시글 부모 컨테이너 탐색 (li 또는 scrollHeight 큰 div)
                "  var postEl = container;" +
                "  for (var i = 0; i < 8; i++) {" +
                "    if (!postEl.parentElement) break;" +
                "    postEl = postEl.parentElement;" +
                "    var tag = postEl.tagName.toLowerCase();" +
                "    if (tag === 'li' || (tag === 'div' && (postEl.scrollHeight || 0) > 200)) break;" +
                "  }" +
                // 게시글 내 실제 스토리 이미지만 수집
                "  var imgUrls = [];" +
                "  var seenInPost = {};" +
                "  postEl.querySelectorAll('.area_image img, .story_img img').forEach(function(img) {" +
                "    var src = getImgSrc(img);" +
                "    if (!src || !isStoryImg(src) || seenInPost[src]) return;" +
                "    seenInPost[src] = true;" +
                "    imgUrls.push(src);" +
                "  });" +
                "  if (imgUrls.length === 0 || seenUrl[imgUrls[0]]) return;" +
                "  seenUrl[imgUrls[0]] = true;" +
                // 게시글 텍스트 (p 태그 우선)
                "  var text = '';" +
                "  var pTags = postEl.querySelectorAll('p');" +
                "  if (pTags.length > 0) {" +
                "    pTags.forEach(function(p) { text += p.innerText + ' '; });" +
                "  }" +
                // 날짜
                "  var timeEl = postEl.querySelector('time');" +
                "  var dateStr = timeEl ? (timeEl.getAttribute('datetime') || timeEl.innerText || '') : '';" +
                "  results.push({text: text.trim().substring(0, 300), imgs: imgUrls, date: dateStr});" +
                "});" +
                "return results;";

            List<Map<String, Object>> postData = (List<Map<String, Object>>) js.executeScript(script);

            log.info("JS 추출 게시글 수: {}개", postData != null ? postData.size() : 0);

            if (postData == null || postData.isEmpty()) {
                log.warn("게시글 추출 실패 → 더미 데이터로 대체");
                return generateDummyProducts(count);
            }

            String today = new SimpleDateFormat("yyyy.MM.dd").format(new Date());
            Set<String> seenFirstImg = new HashSet<>();
            int idx = 0;
            for (Map<String, Object> post : postData) {
                if (idx >= count) break;

                List<String> imgUrls = (List<String>) post.get("imgs");
                if (imgUrls == null || imgUrls.isEmpty()) continue;

                // 첫 번째 이미지 URL 기준 중복 제거
                String firstImg = imgUrls.get(0);
                if (seenFirstImg.contains(firstImg)) continue;
                seenFirstImg.add(firstImg);

                String content = (String) post.getOrDefault("text", "");
                String dateRaw = (String) post.getOrDefault("date", "");
                String dateStr = dateRaw.length() >= 10
                        ? dateRaw.substring(0, 10).replace("-", ".") : today;

                String postId = "post_" + storyUserId + "_" + idx;
                String title = content.length() > 60 ? content.substring(0, 60) + "..." : content;
                if (title.isEmpty()) title = "이미지 " + imgUrls.size() + "장";

                productCache.add(new Product(postId, dateStr, title, content, imgUrls, storyUrl));
                idx++;
            }

            if (productCache.isEmpty()) {
                log.warn("이미지 게시글 없음 → 더미 데이터로 대체");
                return generateDummyProducts(count);
            }

            log.info("수집 완료: {}개 상품", productCache.size());

        } catch (org.openqa.selenium.WebDriverException e) {
            log.error("Chrome 세션 오류 (Chrome이 닫혔을 수 있음): {}", e.getMessage());
            loggedIn = false;
            driver = null;
            throw new IllegalStateException("Chrome 세션이 종료됐습니다. 다시 로그인해주세요.");
        } catch (Exception e) {
            log.error("스토리 수집 오류: {}", e.getMessage(), e);
            return generateDummyProducts(count);
        }

        return productCache;
    }

    // ─────────────────────────────────────────────────────────
    // 이미지 다운로드 (Selenium 쿠키 → OkHttp 헤더 전달)
    // ─────────────────────────────────────────────────────────

    public String downloadImages(List<String> productIds) {
        // 날짜 폴더 하나만 생성 (하위 폴더 없이 이미지 모두 한 곳에)
        String folderName = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String folderPath = imageSavePath + File.separator + folderName;
        new File(folderPath).mkdirs();

        String cookieHeader = buildCookieHeader();
        int totalDownloaded = 0;

        // 이미 저장된 파일 수 확인 → 이어서 번호 부여 (덮어쓰기 방지)
        File folder = new File(folderPath);
        String[] existing = folder.list((d, n) -> n.endsWith(".jpg"));
        int imgIdx = (existing != null ? existing.length : 0) + 1;

        for (String productId : productIds) {
            Product product = findById(productId);
            if (product == null) continue;

            List<String> localPaths = new ArrayList<>();

            for (String imgUrl : product.getImageUrls()) {
                try {
                    String localPath = folderPath + File.separator + "img_" + imgIdx + ".jpg";

                    Request req = new Request.Builder()
                            .url(imgUrl)
                            .header("Referer", "https://story.kakao.com")
                            .header("Cookie", cookieHeader)
                            .build();

                    Response response = httpClient.newCall(req).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        Files.write(Paths.get(localPath), response.body().bytes());
                        localPaths.add(localPath);
                        totalDownloaded++;
                        imgIdx++;
                    }
                    response.close();

                } catch (Exception e) {
                    log.error("이미지 다운로드 실패 ({}): {}", imgUrl, e.getMessage());
                }
            }
            product.setLocalImagePaths(localPaths);
        }

        log.info("이미지 다운로드 완료: {}장 → {}", totalDownloaded, folderPath);
        return folderPath;
    }

    // Selenium 세션 쿠키를 OkHttp Cookie 헤더 문자열로 변환
    private String buildCookieHeader() {
        if (driver == null) return "";
        try {
            StringBuilder sb = new StringBuilder();
            for (org.openqa.selenium.Cookie c : driver.manage().getCookies()) {
                if (sb.length() > 0) sb.append("; ");
                sb.append(c.getName()).append("=").append(c.getValue());
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // ─────────────────────────────────────────────────────────
    // 기타
    // ─────────────────────────────────────────────────────────

    public void markAsDone(String productId) {
        Product product = findById(productId);
        if (product != null) product.setDone(true);
    }

    public List<Product> getProductCache() { return productCache; }

    public boolean isLoggedIn() {
        if (!loggedIn || driver == null) return false;
        return true;
    }

    public void logout() {
        closeDriver();
        loggedIn = false;
        productCache.clear();
        log.info("로그아웃 완료");
    }

    private Product findById(String id) {
        for (Product p : productCache) {
            if (p.getId().equals(id)) return p;
        }
        return null;
    }

    // ─────────────────────────────────────────────────────────
    // 테스트용 더미 데이터 (실제 파싱 실패 시 fallback)
    // ─────────────────────────────────────────────────────────

    private List<Product> generateDummyProducts(int count) {
        String[] titles = {
            "린넨 와이드 팬츠 신상입고 편안하면서도 세련된 핏감으로 봄여름 내내 활용도 최고",
            "크롭 반팔 니트 가디건 세트 은은한 파스텔 컬러감 여리여리한 무드",
            "오버사이즈 스트라이프 셔츠 남녀공용 캐주얼하게 혹은 포멀하게",
            "플리츠 미니스커트 이너 세트 청순한 무드 완성 학생부터 직장인까지",
            "와플 반팔 티셔츠 기본템 7컬러 매일 입어도 질리지 않는 무지 반팔",
            "레이어드 원피스 시스루 겉감 슬립원피스 파티룩으로도 OK",
            "버뮤다 반바지 깔끔한 핏 여름 기본템으로 강추 색상 다양",
            "오픈숄더 리본 블라우스 여성스러운 디테일 데이트룩 추천"
        };

        List<Product> dummies = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd");
        Calendar cal = Calendar.getInstance();

        for (int i = 0; i < Math.min(count, titles.length); i++) {
            String dateStr = sdf.format(cal.getTime());
            if (i % 2 == 0) cal.add(Calendar.DAY_OF_MONTH, -1);

            List<String> imgUrls = new ArrayList<>();
            int imgCount = 3 + (i % 5);
            for (int j = 0; j < imgCount; j++) {
                imgUrls.add("https://picsum.photos/seed/" + (i * 10 + j) + "/400/400");
            }

            dummies.add(new Product(
                    "dummy_" + i, dateStr,
                    titles[i % titles.length],
                    titles[i % titles.length] + " 자세한 문의는 카카오톡으로 연락주세요.",
                    imgUrls,
                    "https://story.kakao.com/sample/" + i
            ));
        }
        productCache = dummies;
        return dummies;
    }
}
