package com.hnradar.service;

import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;
import com.hnradar.repository.StoryRepository;

import java.util.List;

public class StoryRadarService {
    public static final int MAX_RESULTS = 5;
    private final StoryRepository repository;
    public StoryRadarService(StoryRepository repository) {
        this.repository = repository;
    }
    public List<Story> findTopDiscussions(String topic) throws SearchException {
        List<Story> newest = repository.findNewestStories(topic);
        return StoryRanker.topStories(newest, MAX_RESULTS);
    }
}
