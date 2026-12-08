# Hacker News Discussion Radar

## Overview

Your team is about to discuss AI agents. Build a tool that helps everyone find the Hacker News threads worth opening.

## Input

Accept a search topic such as `AI agents`. If the topic is blank, ask for a topic.

Fetch only the first page of matching stories from the Hacker News Search API. Request the newest stories first and use the API’s default page size.

## Output

Rank the stories by comment count, highest first. Break ties by placing newer stories first. If both values are equal, keep the API’s order.

The same article can be submitted several times. If stories have the exact same external URL, keep only the highest-ranked submission. Keep each story without an external URL as a separate entry.

After removing duplicates, show up to five results. Include each story’s title, comment count, and link to its Hacker News discussion.

Show a clear message when the search returns no stories. If the API request fails, tell the user the search could not be completed.

## Example

Say two results for `AI agents` link to the same article. One has 48 comments and the other has 12. Only the submission with 48 comments is eligible for the top five.

## API help

- Base URL `https://hn.algolia.com/api/v1`
- [Hacker News Search API documentation](https://hn.algolia.com/api)

## Submission

Use any programming language, framework, or libraries. A command-line tool or a small web app is fine.

Submit your source code with a README that covers the following:

- How to run the tool.
- Your main implementation decisions and why you made them, including your choice of language and any libraries or frameworks you used.
- The main challenges you encountered and how you handled them.
- Whether you used AI during implementation. If you did, list the tools and models you used.
