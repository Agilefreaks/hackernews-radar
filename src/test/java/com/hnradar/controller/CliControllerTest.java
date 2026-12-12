package com.hnradar.controller;
import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;
import com.hnradar.repository.StoryRepository;
import com.hnradar.service.StoryRadarService;
import org.junit.jupiter.api.Test;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CliControllerTest {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final List<String> askedTopics = new ArrayList<>();

    private StoryRepository returning(List<Story> stories) {
        return topic -> {
            askedTopics.add(topic);
            return stories;
        };
    }

    private StoryRepository failing() {
        return topic -> {
            throw new SearchException("boom");
        };
    }

    private int run(StoryRepository repository, String stdin, String... args) {
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        BufferedReader in = new BufferedReader(new StringReader(stdin));
        return new CliController(new StoryRadarService(repository), in, out).run(args);
    }

    private String output() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void asksForTopicWhenBlank() {
        int code = run(returning(List.of()), "   \nAI agents\n");

        assertEquals(0, code);
        assertEquals(List.of("AI agents"), askedTopics);
        assertTrue(output().contains("Please enter a search topic"));
    }

    @Test
    void exitsWhenNoTopicIsEverGiven() {
        int code = run(returning(List.of()), "");

        assertEquals(1, code);
        assertTrue(output().contains("No topic given"));
    }

    @Test
    void joinsMultipleArgumentsIntoOneTopic() {
        run(returning(List.of()), "", "AI", "agents");

        assertEquals(List.of("AI agents"), askedTopics);
    }

    @Test
    void showsMessageWhenNoStories() {
        int code = run(returning(List.of()), "", "AI agents");

        assertEquals(0, code);
        assertTrue(output().contains("No stories found for \"AI agents\""));
    }

    @Test
    void showsMessageWhenSearchFails() {
        int code = run(failing(), "", "AI agents");

        assertEquals(1, code);
        assertTrue(output().contains("the search could not be completed"));
    }

    @Test
    void printsTitleCommentsAndDiscussionLink() {
        List<Story> stories = List.of(
                new Story("1", "Small", "https://x.com", 12, 200),
                new Story("2", "Big", "https://x.com", 48, 100));

        run(returning(stories), "", "AI agents");

        String out = output();
        assertTrue(out.contains("1. Big"));
        assertTrue(out.contains("48 comments"));
        assertTrue(out.contains("https://news.ycombinator.com/item?id=2"));
        assertFalse(out.contains("Small"));
    }
}
