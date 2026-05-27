package com.instatool.model;

import java.util.List;

public class Product {
    private String id;
    private String date;
    private String title;
    private String content;
    private List<String> imageUrls;
    private List<String> localImagePaths;
    private String storyUrl;
    private boolean selected;
    private boolean done;

    public Product() {}

    public Product(String id, String date, String title, String content,
                   List<String> imageUrls, String storyUrl) {
        this.id = id;
        this.date = date;
        this.title = title;
        this.content = content;
        this.imageUrls = imageUrls;
        this.storyUrl = storyUrl;
        this.selected = false;
        this.done = false;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public List<String> getLocalImagePaths() { return localImagePaths; }
    public void setLocalImagePaths(List<String> localImagePaths) { this.localImagePaths = localImagePaths; }

    public String getStoryUrl() { return storyUrl; }
    public void setStoryUrl(String storyUrl) { this.storyUrl = storyUrl; }

    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }

    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }

    public int getImageCount() {
        return imageUrls != null ? imageUrls.size() : 0;
    }
}
