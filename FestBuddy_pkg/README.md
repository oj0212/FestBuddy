# FestBuddy

A context-aware RAG (Retrieval-Augmented Generation) assistant for a college cultural festival, built in Java for CS F213 (OOP). Students ask questions in plain language about events, venues, timings, and logistics; FestBuddy retrieves the relevant festival facts from a local knowledge base and grounds an LLM's answer in them, so replies are accurate and specific rather than made up.

This project implements **Track 2 (Computational Algorithms in AI)** from the project handout: a retrieval-augmented generation pipeline using a local vector-style retriever and a local LLM API.

## What it does

- **Event discovery and FAQ answering** grounded in a real knowledge base
- **Conversational memory** so follow-up questions ("where is *that*?") work
- **Shortest-path campus routing** using Dijkstra's algorithm across a venue graph
- **Real Google Maps location links** shared on request for any venue
- **Calendar file (.ics) generation** so events can be added to Google, Apple, or Outlook Calendar with one click
- **Graceful error handling** for missing data, bad input, and API/network failures

## How the RAG pipeline works

```
User question
   -> Retriever         (TF-IDF cosine similarity over the knowledge base)
   -> AssistantRouter   (picks Event / Navigation / Schedule assistant)
   -> ResponseEngine    (builds a grounded prompt from retrieved facts)
   -> GroqClient        (one HTTP call to the Groq LLM API)
   -> grounded answer   (shown in the GUI, saved to memory)
```

The retrieval is done entirely in Java. The LLM only generates the final wording, and it is instructed to use **only** the retrieved festival facts. That is genuine RAG.

## Setup (3 steps)

1. **Get a free Groq API key** at <https://console.groq.com>. Sign up with Google or GitHub. No credit card required.
2. **Add your key.** Copy `config.properties.example` to `config.properties` and paste your key:
   ```
   groq.api.key=gsk_your_real_key_here
   ```
3. **Build and run:**
   ```bash
   ./build.sh          # compiles everything into out/
   ./run.sh            # launches the Swing GUI
   ./run.sh --console  # or run in text mode
   ```

Requires JDK 17 or newer (developed on JDK 21). No external libraries, no Maven or Gradle. Plain `javac` and `java`.

## Running the tests

```bash
./build.sh
./test.sh
```

The test suite runs fully offline (no key or network needed) and covers retrieval ranking, memory persistence, knowledge-base loading, exception handling, JSON parsing, and the simulated integrations.

## Project structure

```
src/festbuddy/
  Main.java                 entry point (GUI or console)
  core/                     Config, FestBuddyEngine, ResponseEngine
  rag/                      DocumentManager, KnowledgeRepository, Retriever
  memory/                   MemoryStore, ConversationManager
  assistants/               Assistant (abstract) + 3 subclasses + router
  integrations/             NavigationService, CalendarService (simulated)
  llm/                      GroqClient, JsonUtil
  model/                    Message, Document
  exceptions/               custom exception hierarchy
  ui/                       FestBuddyGUI (Swing)
data/                       knowledge base CSVs (edit these to change content)
test/                       offline unit tests
```

## Editing the knowledge base

The CSV files in `data/` are the festival's knowledge. Add a row to `announcements.csv` and FestBuddy will answer about it on the next run, with no code changes. This is how the "live updates" feature works. The `venues.csv` file has a `maps_link` column with real Google Maps URLs (currently BITS Pilani placeholder coordinates you can swap for your fest's exact pins), and `campus_graph.csv` defines the walking-time graph the Dijkstra router uses for shortest-path directions.

## Java concepts demonstrated

| Concept | Where |
|---|---|
| Inheritance, polymorphism, abstraction | `Assistant` base class + `Event/Navigation/Schedule` subclasses, routed by base-type reference |
| Encapsulation | private fields with accessors throughout `model/` and `memory/` |
| Collections framework | `Map<String,List<Document>>` in `KnowledgeRepository`, lists in memory |
| Data structures & algorithms | Dijkstra shortest-path with `PriorityQueue` in `DijkstraRouter`, graph adjacency in `CampusGraph` |
| Generics | typed collections across the codebase |
| Custom exceptions | `FestBuddyException` hierarchy: `KnowledgeBaseException`, `ApiException`, `InvalidQueryException` |
| File I/O | `BufferedReader` / `Files` in `DocumentManager` and `CalendarService`, try-with-resources |
| Serialization | `MemoryStore` persisted with `ObjectOutputStream` between runs |
| Inner classes | `Retriever.ScoredDocument`, `Message.Role` |
| Multithreading | `SwingWorker` in the GUI keeps the network call off the Event Dispatch Thread |
| Lambdas | comparators for ranking, Swing action listeners |
| GUI | Swing: `JFrame`, `JTextArea`, `JTextField`, `JButton`, listeners |
| Modern API integration | Groq LLM over `HttpURLConnection` |

## Notes on design choices

- **Maps and Calendar are simulated locally** rather than calling the real Google APIs, because the real APIs require OAuth consent and billing setup that add fragility without teaching anything extra. The user-facing behaviour is identical.
- **The API key is never committed.** It lives only in `config.properties`, which is gitignored.
- **No external dependencies** keeps the build reproducible and easy for evaluators to run.
