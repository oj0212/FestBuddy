package festbuddy.exceptions;

/**
 * Thrown when the user query is empty, blank, or otherwise invalid
 * (slide 8: "Invalid user inputs"). Unchecked so the GUI layer can
 * choose to validate early without try/catch clutter.
 */
public class InvalidQueryException extends RuntimeException {

    public InvalidQueryException(String message) {
        super(message);
    }
}
