package com.instatool.controller;

import com.instatool.model.CaptionRequest;
import com.instatool.model.Product;
import com.instatool.service.CaptionService;
import com.instatool.service.KakaoStoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.*;

@Controller
public class MainController {

    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    @Autowired
    private KakaoStoryService kakaoStoryService;

    @Autowired
    private CaptionService captionService;

    // ─────────────────────────────────────────
    // 메인 페이지
    // ─────────────────────────────────────────
    @GetMapping("/")
    public String index() {
        return "index";
    }

    // ─────────────────────────────────────────
    // 카카오 로그인
    // ─────────────────────────────────────────
    @PostMapping("/api/login")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        Map<String, Object> result = new HashMap<>();
        String kakaoId = body.get("kakaoId");
        String kakaoPw = body.get("kakaoPw");

        if (kakaoId == null || kakaoId.isEmpty() || kakaoPw == null || kakaoPw.isEmpty()) {
            result.put("success", false);
            result.put("message", "아이디와 비밀번호를 입력해주세요");
            return ResponseEntity.badRequest().body(result);
        }

        boolean success = kakaoStoryService.login(kakaoId, kakaoPw);
        result.put("success", success);
        result.put("message", success ? "로그인 성공" : "로그인 실패. 아이디/비번을 확인해주세요");
        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 로그아웃
    // ─────────────────────────────────────────
    @PostMapping("/api/logout")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> logout() {
        kakaoStoryService.logout();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 스토리 게시글 수집
    // ─────────────────────────────────────────
    @PostMapping("/api/fetch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> fetchStory(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        String storyId = (String) body.get("storyId");
        int count = body.get("count") != null ? (Integer) body.get("count") : 20;

        if (storyId == null || storyId.isEmpty()) {
            result.put("success", false);
            result.put("message", "스토리 아이디를 입력해주세요");
            return ResponseEntity.badRequest().body(result);
        }

        try {
            List<Product> products = kakaoStoryService.fetchStoryPosts(storyId, count);
            result.put("success", true);
            result.put("products", products);
            result.put("count", products.size());
            result.put("message", products.size() + "개 상품을 불러왔습니다");
        } catch (Exception e) {
            log.error("스토리 수집 오류", e);
            result.put("success", false);
            result.put("message", "수집 중 오류: " + e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 캡션 생성
    // ─────────────────────────────────────────
    @PostMapping("/api/caption")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> generateCaption(@RequestBody CaptionRequest request) {
        Map<String, Object> result = new HashMap<>();

        if (request.getProductIds() == null || request.getProductIds().isEmpty()) {
            result.put("success", false);
            result.put("message", "상품을 선택해주세요");
            return ResponseEntity.badRequest().body(result);
        }

        // 선택된 상품 필터링
        List<Product> allProducts = kakaoStoryService.getProductCache();
        List<Product> selected = new ArrayList<>();
        for (Product p : allProducts) {
            if (request.getProductIds().contains(p.getId())) {
                selected.add(p);
            }
        }

        try {
            Map<String, Object> captionResult = captionService.generateCaption(request, selected);
            result.put("success", true);
            result.putAll(captionResult);
        } catch (Exception e) {
            log.error("캡션 생성 오류", e);
            result.put("success", false);
            result.put("message", "캡션 생성 오류: " + e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 이미지 다운로드
    // ─────────────────────────────────────────
    @PostMapping("/api/download")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> downloadImages(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<String> productIds = (List<String>) body.get("productIds");

        if (productIds == null || productIds.isEmpty()) {
            result.put("success", false);
            result.put("message", "상품을 선택해주세요");
            return ResponseEntity.badRequest().body(result);
        }

        try {
            String folderPath = kakaoStoryService.downloadImages(productIds);
            result.put("success", true);
            result.put("folderPath", folderPath);
            result.put("message", "이미지가 저장되었습니다: " + folderPath);
        } catch (Exception e) {
            log.error("이미지 다운로드 오류", e);
            result.put("success", false);
            result.put("message", "다운로드 오류: " + e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 폴더 열기 (탐색기)
    // ─────────────────────────────────────────
    @PostMapping("/api/open-folder")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> openFolder(@RequestBody Map<String, String> body) {
        Map<String, Object> result = new HashMap<>();
        String folderPath = body.get("folderPath");
        try {
            File folder = new File(folderPath);
            if (!folder.exists()) {
                result.put("success", false);
                result.put("message", "폴더가 존재하지 않습니다: " + folderPath);
                return ResponseEntity.ok(result);
            }
            // Windows 탐색기 직접 실행
            new ProcessBuilder("explorer.exe", folder.getAbsolutePath()).start();
            result.put("success", true);
        } catch (Exception e) {
            log.error("폴더 열기 실패: {}", e.getMessage());
            result.put("success", false);
            result.put("message", "폴더 열기 실패: " + e.getMessage());
        }
        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 완료 처리
    // ─────────────────────────────────────────
    @PostMapping("/api/done")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> markDone(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<String> productIds = (List<String>) body.get("productIds");

        if (productIds != null) {
            for (String id : productIds) {
                kakaoStoryService.markAsDone(id);
            }
        }

        result.put("success", true);
        result.put("message", "완료 처리되었습니다");
        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────
    // 상태 확인
    // ─────────────────────────────────────────
    @GetMapping("/api/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> result = new HashMap<>();
        result.put("loggedIn", kakaoStoryService.isLoggedIn());
        result.put("productCount", kakaoStoryService.getProductCache().size());
        return ResponseEntity.ok(result);
    }
}
