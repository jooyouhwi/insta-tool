package com.instatool.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.instatool.model.CaptionRequest;
import com.instatool.model.Product;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CaptionService {

    private static final Logger log = LoggerFactory.getLogger(CaptionService.class);

    @Value("${app.claude.api-key}")
    private String claudeApiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OkHttpClient httpClient = new OkHttpClient();

    private static final List<String> FASHION_HASHTAGS = Arrays.asList(
        "#의류", "#패션", "#코디", "#옷스타그램", "#데일리룩",
        "#여성의류", "#신상", "#감성룩", "#봄코디", "#여름코디",
        "#쇼핑", "#패션스타그램", "#ootd", "#fashion", "#style",
        "#한국패션", "#트렌드", "#stylish", "#outfit", "#데일리패션",
        "#신상입고", "#여성패션", "#패션피플", "#코디추천", "#옷추천"
    );

    /**
     * Claude API로 캡션 생성
     */
    public Map<String, Object> generateCaption(CaptionRequest request, List<Product> products) {
        Map<String, Object> result = new HashMap<>();

        // 선택된 상품 내용 조합
        StringBuilder productInfo = new StringBuilder();
        for (Product p : products) {
            productInfo.append("- ").append(p.getTitle()).append("\n");
        }

        String toneDesc;
        switch (request.getTone()) {
            case "friendly": toneDesc = "친근하고 활발한 톤으로, 이모지를 적절히 사용해서"; break;
            case "luxury":   toneDesc = "고급스럽고 세련된 톤으로, 간결하고 품격있게"; break;
            default:         toneDesc = "깔끔하고 심플한 톤으로, 군더더기 없이"; break;
        }

        String prompt = String.format(
            "당신은 인스타그램 의류 판매 계정의 마케터입니다.\n" +
            "아래 의류 상품들에 대한 인스타그램 게시글 캡션을 작성해주세요.\n\n" +
            "상품 목록:\n%s\n" +
            "작성 조건:\n" +
            "- %s 작성\n" +
            "- 가격은 절대 언급하지 말 것\n" +
            "- 문의는 카카오톡으로 유도 (카카오톡 아이디: %s)\n" +
            "- 이모지 사용: %s\n" +
            "- 3~5줄 이내로 간결하게\n" +
            "- 캡션만 출력 (설명 없이)\n\n" +
            "추가 고정 문구: %s",
            productInfo.toString(),
            toneDesc,
            request.getKakaoContact() != null ? request.getKakaoContact() : "문의 주세요",
            request.isUseEmoji() ? "적절히 사용" : "사용 안 함",
            request.getFixedText() != null ? request.getFixedText() : "없음"
        );

        String caption;

        // 기본 캡션 생성 (Claude API 미사용)
        caption = generateFallbackCaption(request, products);

        // 해시태그 생성
        List<String> hashtags = new ArrayList<>(FASHION_HASHTAGS);
        Collections.shuffle(hashtags);
        List<String> selectedTags = hashtags.subList(0, Math.min(15, hashtags.size()));

        result.put("caption", caption);
        result.put("hashtags", selectedTags);
        result.put("full", caption + "\n\n" + String.join(" ", selectedTags));

        return result;
    }

    /**
     * Claude API 실제 호출
     */
    private String callClaudeApi(String prompt) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", "claude-3-5-sonnet-20241022");
            body.put("max_tokens", 500);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);
            messages.add(message);
            body.put("messages", messages);

            String jsonBody = objectMapper.writeValueAsString(body);

            Request request = new Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                .header("x-api-key", claudeApiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .build();

            Response response = httpClient.newCall(request).execute();
            String responseBody = response.body().string();
            int httpCode = response.code();
            response.close();

            log.error("Claude API 응답 코드: {}, 응답 본문: {}", httpCode, responseBody);

            JsonNode node = objectMapper.readTree(responseBody);

            // API 오류 응답 처리 (error 필드 존재 시)
            if (node.has("error")) {
                String errType = node.path("error").path("type").asText();
                String errMsg  = node.path("error").path("message").asText();
                log.error("Claude API 오류 - type: {}, message: {}", errType, errMsg);
                return "Claude API 오류: " + errMsg;
            }

            // 정상 응답 파싱
            JsonNode contentArr = node.path("content");
            if (contentArr.isMissingNode() || !contentArr.isArray() || contentArr.size() == 0) {
                log.error("Claude API 응답 형식 오류: {}", responseBody);
                return "캡션 생성 실패 (응답 형식 오류)";
            }

            JsonNode firstContent = contentArr.get(0);
            if (firstContent == null) {
                log.error("Claude API content[0] is null. 전체 응답: {}", responseBody);
                return "캡션 생성 실패 (content[0] null)";
            }
            return firstContent.path("text").asText("캡션 생성 실패 (text 없음)");

        } catch (Exception e) {
            log.error("Claude API 호출 오류: {}", e.getMessage());
            return "캡션 생성 중 오류가 발생했습니다. API 키를 확인해주세요.";
        }
    }

    /**
     * 기본 캡션 (빈 상태로 반환 - 직접 입력용)
     */
    private String generateFallbackCaption(CaptionRequest request, List<Product> products) {
        return "";
    }
}
