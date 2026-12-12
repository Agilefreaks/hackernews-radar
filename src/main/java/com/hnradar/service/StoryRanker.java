package com.hnradar.service;
import com.hnradar.domain.Story;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StoryRanker {
    static final Comparator<Story> RANKING = Comparator
            .comparingInt(Story::commentCount).reversed()
            .thenComparing(Comparator.comparingLong(Story::createdAt).reversed());
    private StoryRanker() {}
    public static List<Story> topStories(List<Story> apiOrder, int limit) {
        List<Story> ranked = new ArrayList<>(apiOrder);
        ranked.sort(RANKING);
        Set<String> seenUrls = new HashSet<>();
        List<Story> result = new ArrayList<>();
        for (Story story : ranked) {
            if (result.size() == limit) {
                break;
            }
            if (story.hasExternalUrl() && !seenUrls.add(story.url())) {
                continue;
            }
            result.add(story);
        }
        return result;
    }
}
