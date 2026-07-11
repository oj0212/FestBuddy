package festbuddy.exceptions;

/**
 * Thrown when the call to the Groq LLM API fails: bad key, network
 * down, rate limit hit, or a non-200 HTTP response
 * (slide 8: "API failures", "Connectivity issues").
 */
public class ApiException extends FestBuddyException {

    public ApiException(String message) {
        super(message);
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
