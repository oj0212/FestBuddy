package festbuddy.exceptions;

/**
 * Thrown when the knowledge base cannot be loaded or a data file
 * is missing or corrupted (slide 8: "Missing or corrupted data").
 */
public class KnowledgeBaseException extends FestBuddyException {

    public KnowledgeBaseException(String message) {
        super(message);
    }

    public KnowledgeBaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
