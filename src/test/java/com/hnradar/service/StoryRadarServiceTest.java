package com.hnradar.service;
import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StoryRadarServiceTest {

    @Test
    void passesTopicToRepositoryAndReturnsRankedTopFive() throws Exception {
        List<String> askedTopics = new ArrayList<>();
        List<Story> apiStories = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            apiStories.add(new Story(String.valueOf(i), "T" + i, "https://" + i + ".com", i, 100));
        }

        StoryRadarService service = new StoryRadarService(topic -> {
            askedTopics.add(topic);
            return apiStories;
        });

        List<Story> top = service.findTopDiscussions("AI agents");

        assertEquals(List.of("AI agents"), askedTopics);
        assertEquals(List.of("8", "7", "6", "5", "4"), top.stream().map(Story::id).toList());
    }

    @Test
    void propagatesRepositoryFailure() {
        StoryRadarService service = new StoryRadarService(topic -> {
            throw new SearchException("down");
        });

        assertThrows(SearchException.class, () -> service.findTopDiscussions("AI agents"));
    }
}
