package com.hnradar.domain;

public record Story(String id, String title, String url, int commentCount, long createdAt) {

    private static final String DISCUSSION_BASE = "https://news.ycombinator.com/item?id=";

    public boolean hasExternalUrl() {
        return url != null && !url.isBlank();
    }

    public String discussionUrl() {
        return DISCUSSION_BASE + id;
    }
}