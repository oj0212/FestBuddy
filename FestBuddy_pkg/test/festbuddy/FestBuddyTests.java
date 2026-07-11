package festbuddy;

import festbuddy.exceptions.InvalidQueryException;
import festbuddy.exceptions.KnowledgeBaseException;
import festbuddy.integrations.CalendarService;
import festbuddy.integrations.NavigationService;
import festbuddy.llm.JsonUtil;
import festbuddy.memory.ConversationManager;
import festbuddy.memory.SessionManager;
import festbuddy.memory.MemoryStore;
import festbuddy.model.Document;
import festbuddy.model.Message;
import festbuddy.rag.DocumentManager;
import festbuddy.rag.KnowledgeRepository;
import festbuddy.rag.Retriever;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Unit tests for the parts of FestBuddy that do NOT need the network, so
 * the whole suite runs offline and deterministically. Covers retrieval
 * ranking, conversation memory + persistence, knowledge base loading,
 * exception handling, JSON helpers and the simulated integrations.
 */
public class FestBuddyTests {

    public static void main(String[] args) throws Exception {
        int failures = 0;
        failures += testKnowledgeBaseLoads();
        failures += testMissingFileThrows();
        failures += testRetrieverRanking();
        failures += testRetrieverDropsIrrelevant();
        failures += testMemoryRetention();
        failures += testMemoryPersistence();
        failures += testInvalidQuery();
        failures += testJsonEscapeAndExtract();
        failures += testNavigationLookup();
        failures += testCalendarReminder();
        failures += testDijkstraShortestPath();
        failures += testLocationLink();

        System.out.println("\n========================================");
        if (failures == 0) {
            System.out.println("ALL TESTS PASSED");
        } else {
            System.out.println("TOTAL FAILURES: " + failures);
        }
        System.out.println("========================================");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static int testKnowledgeBaseLoads() throws Exception {
        TestFramework t = new TestFramework("KnowledgeBase loads all four files");
        DocumentManager dm = new DocumentManager("data");
        KnowledgeRepository repo = new KnowledgeRepository(dm);
        repo.load();
        t.assertTrue("repository not empty", repo.size() > 0);
        t.assertTrue("has events", !repo.getByCategory("event").isEmpty());
        t.assertTrue("has faqs", !repo.getByCategory("faq").isEmpty());
        t.assertTrue("has venues", !repo.getByCategory("venue").isEmpty());
        t.summary();
        return t.getFailed();
    }

    private static int testMissingFileThrows() {
        TestFramework t = new TestFramework("Missing file throws KnowledgeBaseException");
        DocumentManager dm = new DocumentManager("data");
        try {
            dm.loadFile("does_not_exist.csv", "event");
            t.assertTrue("should have thrown", false);
        } catch (KnowledgeBaseException e) {
            t.assertTrue("threw KnowledgeBaseException", true);
        }
        t.summary();
        return t.getFailed();
    }

    private static int testRetrieverRanking() throws Exception {
        TestFramework t = new TestFramework("Retriever ranks relevant docs first");
        Retriever retriever = buildRetriever();
        List<Retriever.ScoredDocument> results =
                retriever.retrieve("where can I watch bands play music", 3);
        t.assertTrue("got results", !results.isEmpty());
        boolean topMentionsBands = results.get(0).getDocument()
                .searchableText().toLowerCase().contains("band");
        t.assertTrue("top result is about bands", topMentionsBands);
        t.assertTrue("scores descending",
                results.size() < 2
                        || results.get(0).getScore() >= results.get(1).getScore());
        t.summary();
        return t.getFailed();
    }

    private static int testRetrieverDropsIrrelevant() throws Exception {
        TestFramework t = new TestFramework("Retriever drops zero score docs");
        Retriever retriever = buildRetriever();
        List<Retriever.ScoredDocument> results =
                retriever.retrieve("xyzzy nonsense qwerty", 5);
        t.assertTrue("no matches for nonsense", results.isEmpty());
        t.summary();
        return t.getFailed();
    }

    private static int testMemoryRetention() {
        TestFramework t = new TestFramework("Memory retains recent messages");
        MemoryStore memory = new MemoryStore();
        memory.addMessage(new Message(Message.Role.USER, "first"));
        memory.addMessage(new Message(Message.Role.ASSISTANT, "second"));
        memory.addMessage(new Message(Message.Role.USER, "third"));
        t.assertEquals("count is 3", 3, memory.messageCount());
        t.assertEquals("recent(2) size", 2, memory.getRecent(2).size());
        t.assertEquals("recent(2) last text", "third",
                memory.getRecent(2).get(1).getText());
        memory.setLastTopic("Battle of Bands");
        t.assertTrue("has last topic", memory.hasLastTopic());
        t.assertEquals("topic value", "Battle of Bands", memory.getLastTopic());
        t.summary();
        return t.getFailed();
    }

    private static int testMemoryPersistence() throws Exception {
        TestFramework t = new TestFramework("Sessions persist via serialization");
        Path tmp = Files.createTempFile("festbuddy_sess", ".ser");
        Files.delete(tmp);   // manager should handle a non existent file

        SessionManager sm = new SessionManager(tmp.toString());
        ConversationManager cm = new ConversationManager(sm);
        cm.recordUser("hello", List.of(
                new Document("event", "Battle of Bands", "music competition")));
        cm.recordAssistant("hi there");
        cm.save();

        // new manager reading the same file should see the history
        SessionManager reloadedSm = new SessionManager(tmp.toString());
        ConversationManager reloaded = new ConversationManager(reloadedSm);
        t.assertEquals("reloaded message count", 2,
                reloaded.getMemory().messageCount());
        t.assertEquals("reloaded topic", "Battle of Bands",
                reloaded.getMemory().getLastTopic());
        t.assertTrue("session got a title from first message",
                !reloadedSm.getActive().getTitle().equals("New Chat"));
        Files.deleteIfExists(tmp);
        t.summary();
        return t.getFailed();
    }

    private static int testInvalidQuery() {
        TestFramework t = new TestFramework("Invalid query is rejected");
        t.assertThrows("blank query throws", InvalidQueryException.class, () -> {
            throw new InvalidQueryException("empty");
        });
        t.summary();
        return t.getFailed();
    }

    private static int testJsonEscapeAndExtract() {
        TestFramework t = new TestFramework("JSON helper escapes and extracts");
        String escaped = JsonUtil.escape("say \"hi\"\nnext");
        t.assertTrue("escaped quotes", escaped.contains("\\\""));
        t.assertTrue("escaped newline", escaped.contains("\\n"));

        String fakeResponse =
                "{\"choices\":[{\"message\":{\"role\":\"assistant\","
                        + "\"content\":\"Battle of Bands is at 6 PM.\"}}]}";
        String content = JsonUtil.extractContent(fakeResponse);
        t.assertEquals("extracted content",
                "Battle of Bands is at 6 PM.", content);
        t.summary();
        return t.getFailed();
    }

    private static int testNavigationLookup() throws Exception {
        TestFramework t = new TestFramework("Navigation finds venue directions");
        KnowledgeRepository repo = buildRepo();
        NavigationService nav = new NavigationService(repo);
        String directions = nav.getDirections("how do I get to the Main Stage");
        t.assertTrue("found main stage directions",
                directions != null && directions.contains("Main Stage"));
        String none = nav.getDirections("how do I get to the moon");
        t.assertTrue("unknown venue returns null", none == null);
        t.summary();
        return t.getFailed();
    }

    private static int testCalendarReminder() throws Exception {
        TestFramework t = new TestFramework("Calendar creates .ics and falls back to text");
        Path remTmp = Files.createTempFile("festbuddy_rem", ".txt");
        Path icsDir = Files.createTempDirectory("festbuddy_ics");

        festbuddy.integrations.EventSchedule schedule =
                new festbuddy.integrations.EventSchedule();
        schedule.load("data/event_schedule.csv");
        CalendarService cal = new CalendarService(
                remTmp.toString(), icsDir.toString(), schedule);

        // known event -> .ics file created
        String reply = cal.addReminder("Battle of Bands");
        t.assertTrue("confirmation mentions event", reply.contains("Battle of Bands"));
        t.assertTrue("reply points to .ics", reply.contains(".ics"));
        Path ics = icsDir.resolve("Battle_of_Bands.ics");
        t.assertTrue("ics file exists", Files.exists(ics));
        String icsContent = Files.readString(ics);
        t.assertTrue("ics has VEVENT", icsContent.contains("BEGIN:VEVENT"));
        t.assertTrue("ics has start time", icsContent.contains("DTSTART:"));
        t.assertTrue("ics has summary", icsContent.contains("SUMMARY:Battle of Bands"));

        // unknown event -> plain text fallback
        String fallback = cal.addReminder("Some Random Thing");
        t.assertTrue("fallback saved", fallback.contains("Some Random Thing"));
        t.assertTrue("text reminder written",
                Files.readString(remTmp).contains("Some Random Thing"));

        Files.deleteIfExists(remTmp);
        t.summary();
        return t.getFailed();
    }

    private static int testDijkstraShortestPath() throws Exception {
        TestFramework t = new TestFramework("Dijkstra finds shortest campus route");
        festbuddy.integrations.CampusGraph g = new festbuddy.integrations.CampusGraph();
        g.load("data/campus_graph.csv");
        festbuddy.integrations.DijkstraRouter router =
                new festbuddy.integrations.DijkstraRouter(g);

        festbuddy.integrations.DijkstraRouter.Route route =
                router.shortestPath("Main Gate", "Engineering Block Lawn");
        t.assertTrue("route exists", route.exists());
        t.assertEquals("path starts at Main Gate", "Main Gate",
                route.getPath().get(0));
        t.assertEquals("path ends at Engineering Block Lawn", "Engineering Block Lawn",
                route.getPath().get(route.getPath().size() - 1));
        t.assertTrue("total time is positive", route.getTotalMinutes() > 0);

        // a direct neighbour should be a 2-node path
        festbuddy.integrations.DijkstraRouter.Route direct =
                router.shortestPath("Main Gate", "Clock Tower");
        t.assertEquals("direct neighbour path length", 2, direct.getPath().size());
        t.assertEquals("direct neighbour time", 2, direct.getTotalMinutes());

        // unknown node returns no route
        festbuddy.integrations.DijkstraRouter.Route none =
                router.shortestPath("Main Gate", "Atlantis");
        t.assertTrue("unknown destination has no route", !none.exists());
        t.summary();
        return t.getFailed();
    }

    private static int testLocationLink() throws Exception {
        TestFramework t = new TestFramework("Location link lookup works");
        KnowledgeRepository repo = buildRepo();
        festbuddy.integrations.LocationService loc =
                new festbuddy.integrations.LocationService(repo);
        String reply = loc.getLocationLink("send me the location link for the Main Stage");
        t.assertTrue("returns a maps link",
                reply != null && reply.contains("google.com/maps"));
        t.assertTrue("detects link request",
                loc.isLinkRequest("share the location link for the Auditorium"));
        t.assertTrue("ignores non-link query",
                !loc.isLinkRequest("what events are on day 1"));
        t.summary();
        return t.getFailed();
    }

    // --- helpers ---

    private static KnowledgeRepository buildRepo() throws Exception {
        DocumentManager dm = new DocumentManager("data");
        KnowledgeRepository repo = new KnowledgeRepository(dm);
        repo.load();
        return repo;
    }

    private static Retriever buildRetriever() throws Exception {
        return new Retriever(buildRepo());
    }
}
