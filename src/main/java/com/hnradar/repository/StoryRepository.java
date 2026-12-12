package com.hnradar.repository;

import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;

import java.util.List;

public interface StoryRepository {
    List<Story> findNewestStories(String topic) throws SearchException;
}