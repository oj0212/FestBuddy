package festbuddy.core;

import festbuddy.assistants.Assistant;
import festbuddy.assistants.AssistantRouter;
import festbuddy.exceptions.ApiException;
import festbuddy.integrations.CalendarService;
import festbuddy.integrations.LocationService;
import festbuddy.integrations.NavigationService;
import festbuddy.integrations.RoutingService;
import festbuddy.llm.GroqClient;
import festbuddy.memory.ConversationManager;
import festbuddy.memory.MemoryStore;
import festbuddy.model.Document;
import festbuddy.model.Message;
import festbuddy.rag.Retriever;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The RAG pipeline in one class. For each user query it:
 *   1. retrieves the most relevant knowledge base documents
 *   2. routes the query to the right specialised assistant (polymorphism)
 *   3. builds a grounded system prompt from the retrieved context
 *   4. sends one request to the Groq LLM and returns the grounded answer
 *
 * It also handles two direct actions that do not need the LLM: setting a
 * reminder (simulated Calendar) and giving directions (simulated Maps).
 */
public class ResponseEngine {

    private static final int TOP_K = 4;

    private final Retriever retriever;
    private final AssistantRouter router;
    private final GroqClient groqClient;
    private final ConversationManager conversationManager;
    private final NavigationService navigationService;
    private final CalendarService calendarService;
    private final RoutingService routingService;
    private final LocationService locationService;

    public ResponseEngine(Retriever retriever,
                          AssistantRouter router,
                          GroqClient groqClient,
                          ConversationManager conversationManager,
                          NavigationService navigationService,
                          CalendarService calendarService,
                          RoutingService routingService,
                          LocationService locationService) {
        this.retriever = retriever;
        this.router = router;
        this.groqClient = groqClient;
        this.conversationManager = conversationManager;
        this.navigationService = navigationService;
        this.calendarService = calendarService;
        this.routingService = routingService;
        this.locationService = locationService;
    }

    /**
     * Produces a grounded answer to the user's query.
     *
     * @throws ApiException if the LLM call fails
     */
    public String answer(String query) throws ApiException {
        // resolve follow ups like "where is that?" using remembered topic
        String resolvedQuery = resolvePronouns(query);

        // 1. retrieve
        List<Retriever.ScoredDocument> scored = retriever.retrieve(resolvedQuery, TOP_K);
        List<Document> context = scored.stream()
                .map(Retriever.ScoredDocument::getDocument)
                .collect(Collectors.toList());

        // record the user turn and update the remembered topic
        conversationManager.recordUser(query, context);

        // 2a. direct action: shortest path routing (Dijkstra, Task 2)
        if (routingService.isRouteRequest(resolvedQuery)) {
            String reply = routingService.handleRoute(resolvedQuery);
            if (reply != null) {
                conversationManager.recordAssistant(reply);
                return reply;
            }
        }

        // 2b. direct action: location link request (Task 4)
        if (locationService.isLinkRequest(resolvedQuery)) {
            String reply = locationService.getLocationLink(resolvedQuery);
            if (reply != null) {
                conversationManager.recordAssistant(reply);
                return reply;
            }
        }

        // 2c. direct action: reminder request (simulated Calendar)
        if (isReminderRequest(query)) {
            String subject = conversationManager.getMemory().hasLastTopic()
                    ? conversationManager.getMemory().getLastTopic()
                    : resolvedQuery;
            String reply = calendarService.addReminder(subject);
            conversationManager.recordAssistant(reply);
            return reply;
        }

        // 3. route to the right assistant (base type reference: polymorphism)
        Assistant assistant = router.route(resolvedQuery);

        // optionally enrich context with simulated Maps directions
        String directions = navigationService.getDirections(resolvedQuery);
        List<Document> enriched = new ArrayList<>(context);
        if (directions != null) {
            enriched.add(new Document("navigation", "Directions", directions));
        }

        // 4. build grounded prompt and call the LLM
        String systemPrompt = assistant.buildSystemPrompt(enriched);
        String userPrompt = buildUserPrompt(resolvedQuery);

        String reply = groqClient.complete(systemPrompt, userPrompt);
        conversationManager.recordAssistant(reply);
        return reply;
    }

    /** Replaces "that/it/there" with the last topic if we have one. */
    private String resolvePronouns(String query) {
        MemoryStore memory = conversationManager.getMemory();
        if (!memory.hasLastTopic()) {
            return query;
        }
        String lower = query.toLowerCase();
        if (lower.contains(" that") || lower.contains(" it")
                || lower.contains(" there") || lower.startsWith("where is it")) {
            return query + " (referring to " + memory.getLastTopic() + ")";
        }
        return query;
    }

    /** Adds a short slice of recent conversation so the model has context. */
    private String buildUserPrompt(String query) {
        MemoryStore memory = conversationManager.getMemory();
        List<Message> recent = memory.getRecent(4);
        if (recent.size() <= 1) {
            return query;
        }
        StringBuilder sb = new StringBuilder("Recent conversation:\n");
        for (Message m : recent) {
            sb.append(m.getRole()).append(": ").append(m.getText()).append("\n");
        }
        sb.append("\nCurrent question: ").append(query);
        return sb.toString();
    }

    private boolean isReminderRequest(String query) {
        String lower = query.toLowerCase();
        return lower.contains("remind") || lower.contains("reminder");
    }
}
