package festbuddy.memory;

import festbuddy.model.Document;
import festbuddy.model.Message;

import java.util.List;

/**
 * Writes every turn into the ACTIVE session's {@link MemoryStore}. It no
 * longer owns a single memory blob; instead it delegates to whichever
 * {@link ChatSession} the {@link SessionManager} currently has active, so
 * switching chats in the sidebar automatically switches which memory is
 * being read and written. Persistence is handled by the SessionManager.
 */
public class ConversationManager {

    private final SessionManager sessionManager;

    public ConversationManager(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    /** The memory of the currently active session. */
    public MemoryStore getMemory() {
        return sessionManager.getActive().getMemory();
    }

    /** Records a user turn and updates the "current topic" if one is found. */
    public void recordUser(String text, List<Document> retrieved) {
        sessionManager.titleFromFirstMessage(text);

        MemoryStore memory = getMemory();
        memory.addMessage(new Message(Message.Role.USER, text));
        if (retrieved != null && !retrieved.isEmpty()) {
            Document top = retrieved.get(0);
            if (top.getCategory().equals("event") || top.getCategory().equals("venue")) {
                memory.setLastTopic(top.getTitle());
            }
        }
    }

    public void recordAssistant(String text) {
        getMemory().addMessage(new Message(Message.Role.ASSISTANT, text));
    }

    /** Persists all sessions to disk. Called on shutdown. */
    public void save() {
        sessionManager.save();
    }
}
