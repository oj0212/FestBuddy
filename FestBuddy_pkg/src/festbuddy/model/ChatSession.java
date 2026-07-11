package festbuddy.model;

import festbuddy.memory.MemoryStore;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * One named chat session shown in the sidebar. Each session has its own
 * {@link MemoryStore} (its conversation) plus a title and a creation
 * time, so the user can switch between past chats and reload them.
 * Serializable so all sessions persist to disk between runs.
 */
public class ChatSession implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private String title;
    private final LocalDateTime createdAt;
    private final MemoryStore memory;

    public ChatSession(String id, String title) {
        this.id = id;
        this.title = title;
        this.createdAt = LocalDateTime.now();
        this.memory = new MemoryStore();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public MemoryStore getMemory() {
        return memory;
    }

    /**
     * True if no messages have been exchanged yet. Used so a brand new
     * empty chat can be reused instead of piling up blank sessions.
     */
    public boolean isEmpty() {
        return memory.messageCount() == 0;
    }
}
