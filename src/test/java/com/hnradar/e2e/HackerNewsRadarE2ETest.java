package com.hnradar.e2e;

import com.hnradar.App;
import com.hnradar.repository.HnApiStoryRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HackerNewsRadarE2ETest {
    private HttpServer server;
    private String baseUrl;
    private int responseStatus = 200;
    private String responseBody = "{\"hits\":[]}";
    private final List<String> receivedRequests = new ArrayList<>();
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    
    @BeforeEach
    void startFakeApi() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            receivedRequests.add(exchange.getRequestURI().getPath() + "?"
                    + URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1";
    }

    @AfterEach
    void stopFakeApi() {
        server.stop(0);
    }

    private int runApp(String apiBaseUrl, String stdin, String... args) {
        PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
        BufferedReader in = new BufferedReader(new StringReader(stdin));
        return App.createController(apiBaseUrl, in, out).run(args);
    }

    private String output() {
        return output.toString(StandardCharsets.UTF_8);
    }

    private static String hit(String id, String title, String url, Integer comments, long createdAt) {
        return String.format(
                "{\"objectID\":\"%s\",\"title\":\"%s\",\"url\":%s,\"num_comments\":%s,\"created_at_i\":%d}",
                id, title, url == null ? "null" : "\"" + url + "\"", comments, createdAt);
    }

    @Test
    void fullFlowRanksDeduplicatesAndPrintsTopFive() {
        responseBody = "{\"hits\":["
                + hit("1", "Same article, small thread", "https://same.com/post", 12, 900) + ","
                + hit("2", "Ask HN: no url A", null, 30, 800) + ","
                + hit("3", "Same article, big thread", "https://same.com/post", 48, 700) + ","
                + hit("4", "Tie newer", "https://tie-new.com", 20, 600) + ","
                + hit("5", "Tie older", "https://tie-old.com", 20, 500) + ","
                + hit("6", "Ask HN: no url B", null, 5, 400) + ","
                + hit("7", "Null comments", "https://nulls.com", null, 300)
                + "],\"hitsPerPage\":20,\"page\":0}";

        int exitCode = runApp(baseUrl, "", "AI agents");
        assertEquals(0, exitCode);
        assertEquals(List.of("/api/v1/search_by_date?tags=story&query=AI agents"), receivedRequests);

        String expected = String.join(System.lineSeparator(),
                "Top Hacker News discussions for \"AI agents\":",
                "",
                "1. Same article, big thread",
                "   48 comments",
                "   https://news.ycombinator.com/item?id=3",
                "",
                "2. Ask HN: no url A",
                "   30 comments",
                "   https://news.ycombinator.com/item?id=2",
                "",
                "3. Tie newer",
                "   20 comments",
                "   https://news.ycombinator.com/item?id=4",
                "",
                "4. Tie older",
                "   20 comments",
                "   https://news.ycombinator.com/item?id=5",
                "",
                "5. Ask HN: no url B",
                "   5 comments",
                "   https://news.ycombinator.com/item?id=6",
                "",
                "");
        assertEquals(expected, output());
        assertFalse(output().contains("small thread"), "duplicate with fewer comments must be removed");
    }

    @Test
    void blankTopicAsksAgainThenSearches() {
        responseBody = "{\"hits\":[" + hit("1", "Only story", "https://a.com", 1, 100) + "]}";
        int exitCode = runApp(baseUrl, "\n   \nAI agents\n");
        assertEquals(0, exitCode);
        assertTrue(output().contains("Please enter a search topic"));
        assertTrue(output().contains("1. Only story"));
        assertEquals(1, receivedRequests.size(), "no request may be sent for a blank topic");
    }

    @Test
    void noStoriesShowsClearMessage() {
        responseBody = "{\"hits\":[],\"nbHits\":0}";
        int exitCode = runApp(baseUrl, "", "something nobody wrote about");
        assertEquals(0, exitCode);
        assertTrue(output().contains("No stories found for \"something nobody wrote about\"."));
    }

    @Test
    void serverErrorShowsSearchCouldNotBeCompleted() {
        responseStatus = 500;
        responseBody = "{\"message\":\"internal error\"}";
        int exitCode = runApp(baseUrl, "", "AI agents");
        assertEquals(1, exitCode);
        assertTrue(output().contains("the search could not be completed"));
    }

    @Test
    void invalidJsonShowsSearchCouldNotBeCompleted() {
        responseBody = "<html>not json</html>";
        int exitCode = runApp(baseUrl, "", "AI agents");
        assertEquals(1, exitCode);
        assertTrue(output().contains("the search could not be completed"));
    }

    @Test
    void unreachableServerShowsSearchCouldNotBeCompleted() {
        server.stop(0); 
        int exitCode = runApp(baseUrl, "", "AI agents");
        assertEquals(1, exitCode);
        assertTrue(output().contains("the search could not be completed"));
    }
    @Test
    @EnabledIfSystemProperty(named = "hn.live", matches = "true")
    void liveApiSmokeTest() {
        int exitCode = runApp(HnApiStoryRepository.DEFAULT_BASE_URL, "", "AI agents");

        assertEquals(0, exitCode, output());
        assertTrue(output().contains("Top Hacker News discussions") || output().contains("No stories found"),
                output());
    }
}