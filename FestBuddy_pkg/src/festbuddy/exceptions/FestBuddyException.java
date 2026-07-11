package festbuddy.exceptions;

/**
 * Base custom exception for the whole FestBuddy application.
 * Every other custom exception extends this, so callers can catch
 * one type to handle any FestBuddy-specific failure.
 */
public class FestBuddyException extends Exception {

    public FestBuddyException(String message) {
        super(message);
    }

    public FestBuddyException(String message, Throwable cause) {
        super(message, cause);
    }
}
