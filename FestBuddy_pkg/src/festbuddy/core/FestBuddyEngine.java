package festbuddy.core;

import festbuddy.assistants.AssistantRouter;
import festbuddy.exceptions.ApiException;
import festbuddy.exceptions.FestBuddyException;
import festbuddy.exceptions.InvalidQueryException;
import festbuddy.integrations.CalendarService;
import festbuddy.integrations.CampusGraph;
import festbuddy.integrations.EventSchedule;
import festbuddy.integrations.LocationService;
import festbuddy.integrations.NavigationService;
import festbuddy.integrations.RoutingService;
import festbuddy.llm.GroqClient;
import festbuddy.memory.ConversationManager;
import festbuddy.memory.SessionManager;
import festbuddy.model.ChatSession;
import festbuddy.rag.DocumentManager;
import festbuddy.rag.KnowledgeRepository;
import festbuddy.rag.Retriever;

import java.util.List;

/**
 * Top level facade that assembles the whole FestBuddy pipeline and exposes
 * a single {@link #ask(String)} method to the UI, plus session management
 * for the sidebar chat history.
 */
public class FestBuddyEngine {

    private final ResponseEngine responseEngine;
    private final ConversationManager conversationManager;
    private final SessionManager sessionManager;
    private final KnowledgeRepository repository;

    public FestBuddyEngine(Config config) throws FestBuddyException {
        // 1. knowledge base
        DocumentManager documentManager = new DocumentManager(config.getDataDir());
        this.repository = new KnowledgeRepository(documentManager);
        repository.load();

        // 2. retrieval
        Retriever retriever = new Retriever(repository);

        // 3. multi session memory (persisted to disk between runs)
        this.sessionManager = new SessionManager("data/sessions.ser");
        this.conversationManager = new ConversationManager(sessionManager);

        // 4. assistants + simulated integrations
        AssistantRouter router = new AssistantRouter();
        NavigationService navigation = new NavigationService(repository);
        EventSchedule schedule = new EventSchedule();
        schedule.load("data/event_schedule.csv");
        CalendarService calendar = new CalendarService(
                "data/reminders.txt", "data/calendar", schedule);
        LocationService location = new LocationService(repository);

        // campus graph + Dijkstra routing (Task 2)
        CampusGraph campusGraph = new CampusGraph();
        campusGraph.load("data/campus_graph.csv");
        RoutingService routing = new RoutingService(campusGraph, repository);

        // 5. LLM client
        GroqClient groqClient = new GroqClient(config.getApiKey(), config.getModel());

        // 6. the pipeline
        this.responseEngine = new ResponseEngine(
                retriever, router, groqClient, conversationManager,
                navigation, calendar, routing, location);
    }

    /**
     * Answers a user question. Validates input, then runs the RAG pipeline.
     *
     * @throws InvalidQueryException if the query is empty or blank
     * @throws ApiException          if the LLM call fails
     */
    public String ask(String query) throws ApiException {
        if (query == null || query.isBlank()) {
            throw new InvalidQueryException("Please type a question first.");
        }
        return responseEngine.answer(query.trim());
    }

    public int knowledgeBaseSize() {
        return repository.size();
    }

    // --- session management for the sidebar ---

    public List<ChatSession> getSessions() {
        return sessionManager.getSessions();
    }

    public ChatSession getActiveSession() {
        return sessionManager.getActive();
    }

    public ChatSession newSession() {
        return sessionManager.newSession();
    }

    public void switchSession(String sessionId) {
        sessionManager.setActive(sessionId);
    }

    /** Persists all sessions. Call on shutdown. */
    public void shutdown() {
        conversationManager.save();
    }
}
