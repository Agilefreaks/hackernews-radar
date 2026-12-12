package com.hnradar;

import com.hnradar.controller.CliController;
import com.hnradar.repository.HnApiStoryRepository;
import com.hnradar.service.StoryRadarService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class App {

    private App() {
    }

    public static void main(String[] args) {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        CliController controller = createController(HnApiStoryRepository.DEFAULT_BASE_URL, in, System.out);

        System.exit(controller.run(args));
    }

    public static CliController createController(String apiBaseUrl, BufferedReader in, PrintStream out) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HnApiStoryRepository repository = new HnApiStoryRepository(httpClient, apiBaseUrl);
        StoryRadarService service = new StoryRadarService(repository);
        return new CliController(service, in, out);
    }
}