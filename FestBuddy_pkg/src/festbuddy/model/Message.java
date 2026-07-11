package festbuddy.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A single turn in a conversation (either from the user or the assistant).
 * Serializable so the whole conversation memory can be written to disk
 * with ObjectOutputStream and reloaded on the next run.
 */
public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Who sent the message. */
    public enum Role { USER, ASSISTANT }

    private final Role role;
    private final String text;
    private final LocalDateTime timestamp;

    public Message(Role role, String text) {
        this.role = role;
        this.text = text;
        this.timestamp = LocalDateTime.now();
    }

    public Role getRole() {
        return role;
    }

    public String getText() {
        return text;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return role + ": " + text;
    }
}
