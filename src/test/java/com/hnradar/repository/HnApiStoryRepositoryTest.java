package com.hnradar.repository;
import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HnApiStoryRepositoryTest {

    @Test
    void buildsNewestFirstStoryQueryWithoutPagingParameters() {
        HnApiStoryRepository repository = new HnApiStoryRepository();
        String uri = repository.buildUri("  AI agents ").toString();

        assertEquals("https://hn.algolia.com/api/v1/search_by_date?tags=story&query=AI+agents", uri);
    }

    @Test
    void parsesHitsInApiOrder() throws Exception {
        String json = """
                {"hits":[
                  {"objectID":"111","title":"First","url":"https://a.com","num_comments":48,"created_at_i":1700000000},
                  {"objectID":"222","title":"Ask HN: something","url":null,"num_comments":null,"created_at_i":1700000100}
                ],"nbHits":2,"page":0,"hitsPerPage":20}
                """;

        List<Story> stories = HnApiStoryRepository.parseStories(json);

        assertEquals(2, stories.size());
        Story first = stories.get(0);
        assertEquals("111", first.id());
        assertEquals("First", first.title());
        assertEquals("https://a.com", first.url());
        assertEquals(48, first.commentCount());
        assertEquals(1700000000L, first.createdAt());
        assertEquals("https://news.ycombinator.com/item?id=111", first.discussionUrl());

        Story second = stories.get(1);
        assertNull(second.url());
        assertEquals(0, second.commentCount());
    }

    @Test
    void emptyHitsGivesEmptyList() throws Exception {
        assertTrue(HnApiStoryRepository.parseStories("{\"hits\":[]}").isEmpty());
    }

    @Test
    void invalidJsonIsASearchFailure() {
        assertThrows(SearchException.class, () -> HnApiStoryRepository.parseStories("<html>error</html>"));
    }

    @Test
    void missingHitsIsASearchFailure() {
        assertThrows(SearchException.class, () -> HnApiStoryRepository.parseStories("{\"message\":\"oops\"}"));
    }
}
