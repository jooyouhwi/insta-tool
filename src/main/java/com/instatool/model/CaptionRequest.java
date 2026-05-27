package com.instatool.model;

import java.util.List;

public class CaptionRequest {
    private List<String> productIds;
    private String tone;           // friendly, clean, luxury
    private String kakaoContact;
    private String instaId;
    private String fixedText;
    private boolean useEmoji;
    private boolean useHashtag;
    private boolean useInquiry;

    public List<String> getProductIds() { return productIds; }
    public void setProductIds(List<String> productIds) { this.productIds = productIds; }

    public String getTone() { return tone; }
    public void setTone(String tone) { this.tone = tone; }

    public String getKakaoContact() { return kakaoContact; }
    public void setKakaoContact(String kakaoContact) { this.kakaoContact = kakaoContact; }

    public String getInstaId() { return instaId; }
    public void setInstaId(String instaId) { this.instaId = instaId; }

    public String getFixedText() { return fixedText; }
    public void setFixedText(String fixedText) { this.fixedText = fixedText; }

    public boolean isUseEmoji() { return useEmoji; }
    public void setUseEmoji(boolean useEmoji) { this.useEmoji = useEmoji; }

    public boolean isUseHashtag() { return useHashtag; }
    public void setUseHashtag(boolean useHashtag) { this.useHashtag = useHashtag; }

    public boolean isUseInquiry() { return useInquiry; }
    public void setUseInquiry(boolean useInquiry) { this.useInquiry = useInquiry; }
}
