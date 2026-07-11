package festbuddy.memory;

import festbuddy.model.ChatSession;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Owns every {@link ChatSession} and the notion of which one is active.
 * Loads and saves the whole list to disk so the sidebar's chat history
 * survives restarts. This replaces the single fixed memory blob with a
 * proper multi conversation store.
 */
public class SessionManager {

    /** Wrapper that gets serialized: the session list plus a counter. */
    private static class Store implements Serializable {
        private static final long serialVersionUID = 1L;
        List<ChatSession> sessions = new ArrayList<>();
        int counter = 0;
    }

    private final Path saveFile;
    private final Store store;
    private ChatSession active;

    public SessionManager(String saveFilePath) {
        this.saveFile = Path.of(saveFilePath);
        this.store = loadOrCreate();
        // start on the most recent session, or make a fresh one
        if (store.sessions.isEmpty()) {
            active = newSession();
        } else {
            active = store.sessions.get(store.sessions.size() - 1);
        }
    }

    /** Creates a new empty chat, makes it active, and returns it. */
    public ChatSession newSession() {
        // reuse an existing empty session instead of stacking blanks
        for (ChatSession s : store.sessions) {
            if (s.isEmpty()) {
                active = s;
                return s;
            }
        }
        store.counter++;
        ChatSession session = new ChatSession(
                "chat-" + store.counter, "New Chat");
        store.sessions.add(session);
        active = session;
        return session;
    }

    public ChatSession getActive() {
        return active;
    }

    /** Switches to an existing session by id. */
    public void setActive(String sessionId) {
        for (ChatSession s : store.sessions) {
            if (s.getId().equals(sessionId)) {
                active = s;
                return;
            }
        }
    }

    /** All sessions, newest last. */
    public List<ChatSession> getSessions() {
        return new ArrayList<>(store.sessions);
    }

    /**
     * Titles a session from its first user message (trimmed), so the
     * sidebar shows something meaningful instead of "New Chat".
     */
    public void titleFromFirstMessage(String firstMessage) {
        if (active.getTitle().equals("New Chat")) {
            String title = firstMessage.length() > 32
                    ? firstMessage.substring(0, 32) + "..."
                    : firstMessage;
            active.setTitle(title);
        }
    }

    @SuppressWarnings("unchecked")
    private Store loadOrCreate() {
        if (!Files.exists(saveFile)) {
            return new Store();
        }
        try (ObjectInputStream in =
                     new ObjectInputStream(new FileInputStream(saveFile.toFile()))) {
            return (Store) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            return new Store();   // corrupted save: start clean
        }
    }

    /** Persists all sessions to disk. */
    public void save() {
        try (ObjectOutputStream out =
                     new ObjectOutputStream(new FileOutputStream(saveFile.toFile()))) {
            out.writeObject(store);
        } catch (IOException e) {
            System.err.println("Warning: could not save sessions: " + e.getMessage());
        }
    }
}
