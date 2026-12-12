package com.hnradar.repository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class HnApiStoryRepository implements StoryRepository {

    public static final String DEFAULT_BASE_URL = "https://hn.algolia.com/api/v1";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final HttpClient httpClient;
    private final String baseUrl;
    public HnApiStoryRepository() {
        this(HttpClient.newBuilder().connectTimeout(TIMEOUT).build(), DEFAULT_BASE_URL);
    }
    public HnApiStoryRepository(HttpClient httpClient, String baseUrl) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
    }
    @Override
    public List<Story> findNewestStories(String topic) throws SearchException {
        HttpRequest request = HttpRequest.newBuilder(buildUri(topic))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new SearchException("Network error: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SearchException("Search was interrupted", e);
        }
        if (response.statusCode() != 200) {
            throw new SearchException("Unexpected HTTP status " + response.statusCode());
        }
        return parseStories(response.body());
    }
    URI buildUri(String topic) {
        String query = URLEncoder.encode(topic.trim(), StandardCharsets.UTF_8);
        return URI.create(baseUrl + "/search_by_date?tags=story&query=" + query);
    }
    static List<Story> parseStories(String json) throws SearchException {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            throw new SearchException("Invalid JSON in API response", e);
        }
        JsonNode hits = root == null ? null : root.get("hits");
        if (hits == null || !hits.isArray()) {
            throw new SearchException("API response has no 'hits' array");
        }
        List<Story> stories = new ArrayList<>();
        for (JsonNode hit : hits) {
            String id = text(hit, "objectID");
            if (id == null) {
                continue;
            }
            String title = text(hit, "title");
            stories.add(new Story(
                    id,
                    title == null ? "(untitled)" : title,
                    text(hit, "url"),
                    hit.path("num_comments").asInt(0),
                    hit.path("created_at_i").asLong(0)));
        }
        return stories;
    }
    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}
