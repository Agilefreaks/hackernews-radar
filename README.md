# Hacker News Discussion Radar

A command-line tool that finds the Hacker News threads worth opening for a topic.
It fetches the newest matching stories, ranks them by number of comments,
removes duplicate submissions of the same article and shows the top 5.

## Architecture and principles

### Horizontal layered architecture

The code is organised in **horizontal layers**, one per technical responsibility.
Each layer only calls the layer below it:

```
controller  ->  service  ->  repository  ->  HN Search API
      \            |             /
       '------> domain <--------'
```

| Layer | Class | Responsibility |
|---|---|---|
| controller | `CliController` | Reads the topic, prints results and messages |
| service | `StoryRadarService`, `StoryRanker` | Business rules: ranking, de-duplication, top 5 |
| repository | `StoryRepository`, `HnApiStoryRepository` | Gets stories from the API (HTTP + JSON) |
| domain | `Story`, `validation/SearchException` | The model and the domain error |

`App` is the composition root: it builds the objects and connects the layers.

I chose horizontal layers over vertical slices because the tool has a single
feature. With one feature, slicing by feature would give one slice, so layers give
a clearer separation.

### OOP

- **Encapsulation**: fields are `private final` and are set only through constructors.
  `Story` is an immutable `record`.
- **Abstraction**: the service works with the `StoryRepository` interface and does not
  know that HTTP or JSON exist.
- **Polymorphism**: the same service runs with the real `HnApiStoryRepository` in
  production and with fake repositories (lambdas) in tests.

### SOLID

- **S (Single Responsibility)**: each class has one reason to change. Output format →
  controller, ranking rules → `StoryRanker`, API details → `HnApiStoryRepository`.
- **O (Open/Closed)**: a new data source, such as a cache or another API, or a new
  controller, such as a web endpoint, can be added without changing the service.
- **L (Liskov Substitution)**: any `StoryRepository` implementation can replace another.
  The tests rely on this.
- **I (Interface Segregation)**: `StoryRepository` has a single method, only what the
  service needs.
- **D (Dependency Inversion)**: the service depends on an abstraction (`StoryRepository`),
  not on a concrete class. Dependencies are passed through constructors.

### Design patterns

- **Repository**: `StoryRepository` hides where stories come from.
- **Dependency Injection** (constructor injection, wired manually in `App`, no framework).
- **Composition Root**: `App` is the only place where objects are created and connected.
- **Strategy**: the ranking order is a `Comparator` (`StoryRanker.RANKING`), so the
  ranking rule can be swapped independently of the de-duplication logic.
- **Static Factory Method**: `App.createController(...)` builds the whole application.
  The end-to-end tests reuse it with a different API URL.
- **Test doubles (fakes)**: a fake repository and a local fake HTTP server let the
  tests run without the real API.

## How to run

Requirements: Java 17+ and Maven.

```bash
mvn package
java -jar target/hackernews-radar.jar "AI agents"
```

If no topic is given, the tool asks for one.

Run the tests:

```bash
mvn test                   # unit + end-to-end tests (no internet needed)
mvn test -Dhn.live=true    # also calls the real Hacker News API
```

## Implementation decisions

- **Java 17**: the language I am most comfortable with. It has a built-in HTTP client
  and `record`s, so very few libraries are needed.
- **Jackson** for parsing JSON, because Java has no built-in JSON parser.
- **JUnit 5** for tests, **Maven** for building one runnable jar.
- **Command-line tool**: the simplest way to cover the requirements and easy to review.
- **API call**: `/search_by_date?tags=story&query=...` returns the newest stories first.
  I do not send `page` or `hitsPerPage`, so the API returns its first page with the
  default size.
- **Ranking**: comment count (highest first), then creation time (newest first).
  Java's `List.sort` is stable, so stories equal on both keep the API order.
- **Duplicates**: I rank first, then keep only the first story for each exact URL,
  which is always the highest-ranked one. Stories without a URL are never merged.
  Duplicates are removed *before* taking the top 5.
- **Structure**:
  - `controller`: reads input and prints output
  - `service`: ranking rules
  - `repository`: calls the API
  - `domain`: `Story`, plus `SearchException` in `domain/validation`

  The service depends on a `StoryRepository` interface, so it can be tested without
  the network.

## Challenges

- **Choosing the endpoint**: `/search` sorts by relevance, `/search_by_date` by date.
  The task asks for newest first, so I used `/search_by_date`.
- **Keeping API order on full ties**: solved by using a stable sort, and covered by a test.
- **Missing data**: `num_comments` and `url` can be `null`. They are treated as
  0 comments and "no external URL".
- **Errors**: network errors, timeouts, non-200 responses and invalid JSON all show
  one clear message: the search could not be completed.
- **Testing without depending on live data**: the end-to-end tests run the whole app
  against a local HTTP server that imitates the API.
- **Real results**: comment counts are low because the newest stories have not had
  time to get comments. Some results look off-topic because the API also matches
  the URL, author and story text, not only the title.
- **Writing an end-to-end test**: I wanted one test that runs the whole application
  (controller → service → repository → HTTP → JSON → console output), not only the
  separate classes. The problem was that real Hacker News data keeps changing (new stories are posted and comment counts grow all the time), so I could not check an exact output, and the test would fail without internet or when the API is down. I solved it by starting a small local HTTP server inside the test, using the `HttpServer` that comes with the JDK. It answers like the HN Search
  API with JSON I control. To point the app at it, I added
  `App.createController(apiBaseUrl, ...)`, which builds the app exactly like `main`
  but with a different API URL. This let me check the exact request the app sends
  (`/search_by_date?tags=story&query=...`), the exact printed output, and the error
  cases (HTTP 500, invalid JSON, server not reachable). I also kept one optional test
  against the real API, which only runs with `mvn test -Dhn.live=true`, as a final
  check that the real integration works.

## Use of AI

Yes. I used **Claude (Anthropic), model Claude Opus 5.5**, through the Claude app,
to help write the code, tests and this README. I reviewed, ran and tested the code myself.