package festbuddy.memory;

import festbuddy.model.Message;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds the conversation so the assistant is context aware (slide 4).
 * Serializable so the entire memory can be saved to disk between runs
 * with ObjectOutputStream (slide 8: "User memory persistence").
 *
 * Also remembers the last event or venue the user talked about, so
 * follow ups like "where is that?" can be resolved.
 */
public class MemoryStore implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<Message> history = new ArrayList<>();

    // the most recently discussed subject, e.g. "Battle of Bands"
    private String lastTopic = null;

    public void addMessage(Message message) {
        history.add(message);
    }

    /** Full conversation history, read only. */
    public List<Message> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * The most recent {@code n} messages, oldest first. Used to give the
     * LLM a short window of context without sending the entire history.
     */
    public List<Message> getRecent(int n) {
        int from = Math.max(0, history.size() - n);
        return new ArrayList<>(history.subList(from, history.size()));
    }

    public void setLastTopic(String topic) {
        this.lastTopic = topic;
    }

    public String getLastTopic() {
        return lastTopic;
    }

    public boolean hasLastTopic() {
        return lastTopic != null && !lastTopic.isBlank();
    }

    public int messageCount() {
        return history.size();
    }
}
