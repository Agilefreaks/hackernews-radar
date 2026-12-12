package com.hnradar.controller;
import com.hnradar.domain.validation.SearchException;
import com.hnradar.domain.Story;
import com.hnradar.service.StoryRadarService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;

public class CliController {
    private final StoryRadarService service;
    private final BufferedReader in;
    private final PrintStream out;
    public CliController(StoryRadarService service, BufferedReader in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
    }
    public int run(String[] args) {
        String topic = String.join(" ", args).trim();
        while (topic.isEmpty()) {
            out.print("Please enter a search topic: ");
            out.flush();
            String line = readLine();
            if (line == null) {
                out.println();
                out.println("No topic given. Exiting.");
                return 1;
            }
            topic = line.trim();
        }
        List<Story> top;
        try {
            top = service.findTopDiscussions(topic);
        } catch (SearchException e) {
            out.println("Sorry, the search could not be completed. Please try again later.");
            out.println("(Details: " + e.getMessage() + ")");
            return 1;
        }
        if (top.isEmpty()) {
            out.println("No stories found for \"" + topic + "\".");
            return 0;
        }
        printStories(topic, top);
        return 0;
    }
    private void printStories(String topic, List<Story> stories) {
        out.println("Top Hacker News discussions for \"" + topic + "\":");
        out.println();
        for (int i = 0; i < stories.size(); i++) {
            Story s = stories.get(i);
            out.printf("%d. %s%n", i + 1, s.title());
            out.printf("   %d %s%n", s.commentCount(), s.commentCount() == 1 ? "comment" : "comments");
            out.printf("   %s%n", s.discussionUrl());
            out.println();
        }
    }
    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            return null;
        }
    }
}
