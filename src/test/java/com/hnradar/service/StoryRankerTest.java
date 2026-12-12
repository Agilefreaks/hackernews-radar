package com.hnradar.service;
import com.hnradar.domain.Story;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoryRankerTest {

    private static Story story(String id, String url, int comments, long createdAt) {
        return new Story(id, "Title " + id, url, comments, createdAt);
    }

    private static List<String> ids(List<Story> stories) {
        return stories.stream().map(Story::id).toList();
    }

    @Test
    void ranksByCommentCountHighestFirst() {
        List<Story> api = List.of(
                story("a", "https://a.com", 5, 100),
                story("b", "https://b.com", 50, 100),
                story("c", "https://c.com", 20, 100));

        assertEquals(List.of("b", "c", "a"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void breaksTiesWithNewerStoriesFirst() {
        List<Story> api = List.of(
                story("old", "https://old.com", 10, 100),
                story("new", "https://new.com", 10, 200));

        assertEquals(List.of("new", "old"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void keepsApiOrderWhenCommentsAndTimeAreEqual() {
        List<Story> api = List.of(
                story("first", "https://1.com", 10, 100),
                story("second", "https://2.com", 10, 100),
                story("third", "https://3.com", 10, 100));

        assertEquals(List.of("first", "second", "third"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void keepsOnlyHighestRankedSubmissionOfSameUrl() {
        // The example from the task: same article, 12 and 48 comments -> only the 48 one survives
        List<Story> api = List.of(
                story("low", "https://same-article.com", 12, 300),
                story("high", "https://same-article.com", 48, 100));

        assertEquals(List.of("high"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void duplicateRemovalHappensBeforeTheTopFiveCut() {
        List<Story> api = List.of(
                story("1", "https://dup.com", 100, 100),
                story("2", "https://dup.com", 90, 100),
                story("3", "https://dup.com", 80, 100),
                story("4", "https://four.com", 70, 100),
                story("5", "https://five.com", 60, 100),
                story("6", "https://six.com", 50, 100),
                story("7", "https://seven.com", 40, 100));

        assertEquals(List.of("1", "4", "5", "6", "7"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void urlsMustMatchExactlyToCountAsDuplicates() {
        List<Story> api = List.of(
                story("a", "https://example.com/post", 10, 100),
                story("b", "https://example.com/post/", 5, 100),
                story("c", "http://example.com/post", 3, 100));

        assertEquals(List.of("a", "b", "c"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void storiesWithoutUrlAreNeverDeduplicated() {
        List<Story> api = List.of(
                story("ask1", null, 10, 100),
                story("ask2", null, 10, 100),
                story("ask3", "", 10, 100));

        assertEquals(List.of("ask1", "ask2", "ask3"), ids(StoryRanker.topStories(api, 5)));
    }

    @Test
    void returnsAtMostLimitStories() {
        List<Story> api = List.of(
                story("1", "https://1.com", 1, 1), story("2", "https://2.com", 2, 1),
                story("3", "https://3.com", 3, 1), story("4", "https://4.com", 4, 1),
                story("5", "https://5.com", 5, 1), story("6", "https://6.com", 6, 1));

        assertEquals(5, StoryRanker.topStories(api, 5).size());
    }

    @Test
    void emptyInputGivesEmptyResult() {
        assertTrue(StoryRanker.topStories(List.of(), 5).isEmpty());
    }

    @Test
    void doesNotModifyTheInputList() {
        List<Story> api = new ArrayList<>(List.of(
                story("a", "https://a.com", 1, 1),
                story("b", "https://b.com", 9, 1)));

        StoryRanker.topStories(api, 5);
        assertEquals(List.of("a", "b"), ids(api));
    }
}
